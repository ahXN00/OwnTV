# Performance baseline

`:benchmark` measures three journeys on a real box, against a known synthetic catalog, so a change to
search, the database or the lists can be shown faster or slower instead of guessed.

| Test | Metric | What it answers |
| --- | --- | --- |
| `coldStartup` | `timeToInitialDisplayMs`, `timeToFullDisplayMs` | Launcher → first frame |
| `searchLatency` | `OwnTV.searchSumMs` per query, frame timing | Query in → results out (excludes the 300 ms debounce) |
| `liveListScroll` | `frameDurationCpuMs`, `frameOverrunMs` (P50/P90/P99) | Jank while skimming the Live list with ▼/▲ |

`OwnTV.search` is an async trace section around `SearchReader.search` in `SearchViewModel`.

## 1. Fixture

```bash
python3 tools/bench/make_m3u.py 10000 > /tmp/bench-10k.m3u
python3 tools/bench/make_m3u.py 100000 > /tmp/bench-100k.m3u
cd /tmp && python3 -m http.server 8000
```

In OwnTV on the box, add an M3U playlist `http://<computer's LAN IP>:8000/bench-10k.m3u` and wait for the
sync to finish. Default queries: `kanal` (every row), `bench unique 4242` (one row), `zzqxv` (none).
Use a box or a separate Android user **without real data**: the benchmark build replaces the installed app.

## 2. Build and install (never `connectedCheck`)

**Never switch the tests to `CompilationMode.Partial()`/`None()`/`Full()`:** below Android 14 those
reset compilation by reinstalling the app, which deletes its data for every Android user on the box.

Gradle's connected run for a test-only module **uninstalls the app afterwards**, wiping the catalog and
every profile. Install and run by hand instead:

```bash
./gradlew :app:assembleStandardBenchmarkRelease :benchmark:assembleBenchmarkRelease
adb install -r app/build/outputs/apk/standard/benchmarkRelease/app-standard-benchmarkRelease.apk
adb install -r benchmark/build/outputs/apk/benchmarkRelease/benchmark-benchmarkRelease.apk
```

`-Powntv.benchmarkAbi=x86_64` (and the `x86_64` app APK) for an emulator.

## 3. Run

```bash
adb shell am instrument -w \
  -e class tv.own.owntv.benchmark.OwnTVBenchmarks \
  -e androidx.benchmark.suppressErrors EMULATOR,DEBUGGABLE,UNLOCKED \
  -e owntvQueries "kanal,bench unique 4242,zzqxv" \
  tv.own.owntv.benchmark/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/media/tv.own.owntv.benchmark/ build/bench-results/
```

`-e class tv.own.owntv.benchmark.OwnTVBenchmarks#searchLatency` runs one test.

## 4. Record every run

Copy this block per run; compare only runs with the same device, fixture and cache state.

```
Date / commit:
Device / Android / ABI:
Fixture: 10k | 100k     Cache: cold (fresh sync) | warm
coldStartup  TTID P50 / P90:
search kanal / unique / zzqxv  P50 ms:
liveListScroll frameOverrun P50 / P90 / P99:
Notes:
```

## Results

_No runs recorded yet._
