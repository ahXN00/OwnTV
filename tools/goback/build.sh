#!/usr/bin/env bash
# Builds the release before this one again, with a version code just above this one's, so that Android
# installs it over this release: the files behind "Go back to the previous version". A release that does
# not know the way back itself gets it from tools/goback/<tag>/app.patch and core.patch.
# Needs GITHUB_REF_NAME, VERSION_CODE (the main release's), the main APKs already built, and all tags.
set +x
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"
tag=${GITHUB_REF_NAME:?Set GITHUB_REF_NAME to the release tag}
[[ $tag =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Not a release tag: $tag" >&2; exit 1; }
[[ $(git rev-parse --is-shallow-repository) == false ]] || { echo "Full tag history required" >&2; exit 1; }
# A newer tag may already exist when a release is rebuilt.
prev=$(git tag --list 'v*' --sort=version:refname | awk -v tag="$tag" '
    $0 == tag { print prev; found=1; next }
    !found && /^v[0-9]+\.[0-9]+\.[0-9]+$/ { prev=$0 }
    END { if (!found) exit 1 }
')
if [[ -z $prev ]]; then
    echo "No release before $tag"
    exit 0
fi

export VERSION_NAME=${prev#v}
VERSION_CODE=$(( ${VERSION_CODE:?Set VERSION_CODE to the main release code} + 5 ))
export VERSION_CODE
if [[ -n ${OWNTV_EDGE_MASTER:-} ]]; then
    OWNTV_EDGE_KEY=$(printf '%s' "$VERSION_NAME" | openssl dgst -sha256 -hmac "$OWNTV_EDGE_MASTER" -hex | awk '{print $NF}')
    export OWNTV_EDGE_KEY
fi
unset OWNTV_EDGE_MASTER
if [[ -n ${GITHUB_ACTIONS:-} && -n ${OWNTV_EDGE_KEY:-} ]]; then
    echo "::add-mask::$OWNTV_EDGE_KEY"
fi

tmp=$(mktemp -d "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/goback.XXXXXXXX")
cleanup() {
    git worktree remove --force "$tmp/app" || true
    rm -rf -- "$tmp"
}
trap cleanup EXIT
git worktree add --detach "$tmp/app" "refs/tags/$prev"
patches="$PWD/tools/goback/$prev"
# Empty: the published core it is pinned to, also where a local build is set to use core's source.
core=
if [[ -d $patches ]]; then
    pin=$(sed -n 's/^owntvCore = "\([0-9.]*\)"[[:space:]]*$/\1/p' "$tmp/app/gradle/libs.versions.toml")
    [[ -n $pin ]] || { echo "$prev pins no core version" >&2; exit 1; }
    core="$tmp/core"
    git clone --depth 1 --branch "core-$pin" https://github.com/ahXN00/OwnTV_Core.git "$core"
    git -C "$tmp/app" apply --check "$patches/app.patch"
    git -C "$core" apply --check "$patches/core.patch"
    git -C "$tmp/app" apply "$patches/app.patch"
    git -C "$core" apply "$patches/core.patch"
    if command -v cygpath >/dev/null; then core=$(cygpath -m "$core"); fi
fi

# The main build's Gradle and Kotlin processes still hold their memory. A second pair beside them is
# more than the CI machine has, and it shuts down in the middle of the build.
if [[ -n ${GITHUB_ACTIONS:-} ]]; then
    ./gradlew --stop
    pkill -f KotlinCompileDaemon || true
fi

variant=release
if [[ -z ${KEYSTORE_FILE:-} ]]; then variant=debug; fi
(
    cd "$tmp/app"
    chmod +x ./gradlew
    if [[ $variant == release ]]; then
        ./gradlew assembleRelease --stacktrace "-Powntv.corePath=$core"
    else
        ./gradlew assembleDebug "-Powntv.corePath=$core"
    fi
)

sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}
tools=$(ls -d "$sdk"/build-tools/* | sort -V | tail -n1)
signer="$tools/apksigner"
if [[ -f $signer.bat ]]; then signer+=.bat; fi
certificate() {
    # "Signer #1 certificate ..." up to build tools 36, "V2 Signer: certificate ..." from 37 on.
    "$signer" verify --print-certs "$1" | grep -oE 'certificate SHA-256 digest: [0-9a-f]{64}' | sort -u
}

mkdir -p dist
for flavor in standard x86_64; do
    main=("$PWD"/app/build/outputs/apk/"$flavor/$variant"/*.apk)
    old=("$tmp/app"/app/build/outputs/apk/"$flavor/$variant"/*.apk)
    [[ ${#main[@]} == 1 && ${#old[@]} == 1 ]] || { echo "Not exactly one $flavor APK" >&2; exit 1; }
    package=$("$tools/aapt2" dump badging "${old[0]}" | sed -n '/^package: /p')
    [[ $package == "package: name='tv.own.owntv' versionCode='$VERSION_CODE' versionName='$VERSION_NAME'"* ]] ||
        { echo "Unexpected $flavor APK: $package" >&2; exit 1; }
    expected=$(certificate "${main[0]}")
    actual=$(certificate "${old[0]}")
    [[ $actual == "$expected" ]] || { echo "Wrong $flavor signing certificate" >&2; exit 1; }
    suffix=
    if [[ $flavor == x86_64 ]]; then suffix=-x86_64; fi
    # Older updaters may install the first .apk they see.
    cp "${old[0]}" "dist/OwnTV-goback$suffix-$prev.bin"
done
if [[ -n ${GITHUB_OUTPUT:-} ]]; then echo "previous=$prev" >> "$GITHUB_OUTPUT"; fi
