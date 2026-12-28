#!/usr/bin/env bash
set -euo pipefail

package=tv.own.owntv
# The emulator is shut down as soon as this script returns.
trap 'adb logcat -b all -d > "$RUNNER_TEMP/start.log" || true' EXIT
adb install "${X86_SRC:?}"
adb logcat -b crash -c
launch=$(adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$package/.MainActivity")
echo "$launch"
grep -q '^Status: ok' <<< "$launch"
sleep 20
crash=$(adb logcat -b crash -d)
if grep -Fq -e "$package" -e VerifyError <<< "$crash"; then
    echo "$crash" >&2
    exit 1
fi
adb shell pidof "$package"
