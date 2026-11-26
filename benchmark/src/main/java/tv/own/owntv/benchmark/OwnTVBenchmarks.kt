// CompilationMode.Ignore() is marked experimental; it is the only mode that never reinstalls the app.
@file:OptIn(androidx.benchmark.macro.ExperimentalMacrobenchmarkApi::class)

package tv.own.owntv.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * OwnTV's performance baseline: cold start, search latency and Live list D-pad smoothness.
 *
 * **The device must already be set up with the fixture catalog** (see `docs/perf-baseline.md`):
 * a fresh install opens the setup wizard and every journey here would measure that instead.
 *
 * Do not run these through `connectedCheck` on a device holding real data: Gradle uninstalls the
 * target app after a test-only module's run, which wipes the catalog and the user's profiles.
 * Install both APKs with `adb install -r` and start them with `am instrument` (the doc has the commands).
 *
 * Every test uses `CompilationMode.Ignore()`. Any other mode resets the app's compiled code first,
 * and below Android 14 that reset **reinstalls the app, wiping its data for every Android user** —
 * that is how the first run on a real TV lost its setup. The installed APK's own baseline profile
 * (installed by profileinstaller on first launch) is what gets measured instead.
 *
 * Search queries come from the instrumentation argument `owntvQueries` (comma-separated), so the
 * same test measures a broad, a single-hit and a no-hit query for whatever fixture is loaded.
 */
@RunWith(AndroidJUnit4::class)
class OwnTVBenchmarks {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.Ignore(),
        startupMode = StartupMode.COLD,
        iterations = STARTUP_ITERATIONS,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }

    /** Time inside the app's `OwnTV.search` section (query in → results out) per typed query. */
    @OptIn(ExperimentalMetricApi::class)
    @Test
    fun searchLatency() {
        for (query in queries()) {
            rule.measureRepeated(
                packageName = PACKAGE,
                metrics = listOf(
                    TraceSectionMetric(SEARCH_SECTION, TraceSectionMetric.Mode.Sum),
                    FrameTimingMetric(),
                ),
                compilationMode = CompilationMode.Ignore(),
                startupMode = StartupMode.WARM,
                iterations = SEARCH_ITERATIONS,
                setupBlock = {
                    pressHome()
                    startActivityAndWait()
                    settle()
                    openSearchField()
                },
            ) {
                // `input text` cannot carry spaces; %s is its escape for one.
                device.executeShellCommand("input text ${query.replace(" ", "%s")}")
                // Debounce (300 ms) plus the query itself; results or "no results" land inside this.
                Thread.sleep(SEARCH_WAIT_MS)
                device.waitForIdle()
            }
        }
    }

    /** Jank while holding ▼ through the Live channel list, like a user skimming channels. */
    @Test
    fun liveListScroll() = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Ignore(),
        startupMode = StartupMode.WARM,
        iterations = SCROLL_ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            settle()
            openRailItem(LIVE_RAIL_INDEX)
        },
    ) {
        repeat(SCROLL_PRESSES) { device.pressDPadDown() }
        device.waitForIdle()
        repeat(SCROLL_PRESSES) { device.pressDPadUp() }
        device.waitForIdle()
    }

    /** Search is the first rail item; OK on its field opens the text editor. */
    private fun MacrobenchmarkScope.openSearchField() {
        openRailItem(0)
        val field = device.wait(Until.findObject(By.clazz(EDIT_TEXT)), FIND_TIMEOUT_MS)
            ?: run {
                // The pill is focused but not yet editing: OK starts editing, which exposes the field.
                device.pressDPadCenter()
                device.wait(Until.findObject(By.clazz(EDIT_TEXT)), FIND_TIMEOUT_MS)
            }
            ?: error("Search field not found — is the app set up past the wizard?")
        field.click()
        settle()
    }

    /**
     * Into the rail and onto item [index]: ◀ until the rail has focus, ▲ to the top (Search),
     * then ▼ [index] times and OK. Pure D-pad so it works in any UI language.
     */
    private fun MacrobenchmarkScope.openRailItem(index: Int) {
        repeat(RAIL_EDGE_PRESSES) { device.pressDPadLeft() }
        repeat(RAIL_EDGE_PRESSES) { device.pressDPadUp() }
        repeat(index) { device.pressDPadDown() }
        device.pressDPadCenter()
        settle()
        device.pressDPadRight()
        settle()
    }

    private fun MacrobenchmarkScope.settle() {
        device.waitForIdle()
        Thread.sleep(SETTLE_MS)
    }

    private fun queries(): List<String> =
        (InstrumentationRegistry.getArguments().getString("owntvQueries") ?: DEFAULT_QUERIES)
            .split(',').map { it.trim() }.filter { it.length >= 2 }

    private companion object {
        const val PACKAGE = "tv.own.owntv"
        const val SEARCH_SECTION = "OwnTV.search"
        const val EDIT_TEXT = "android.widget.EditText"
        /** Broad (matches thousands), single hit, no hit — for the fixture in tools/bench. */
        const val DEFAULT_QUERIES = "kanal,bench unique 4242,zzqxv"
        const val LIVE_RAIL_INDEX = 2
        const val STARTUP_ITERATIONS = 10
        const val SEARCH_ITERATIONS = 5
        const val SCROLL_ITERATIONS = 5
        const val SCROLL_PRESSES = 40
        const val RAIL_EDGE_PRESSES = 8
        const val SEARCH_WAIT_MS = 2_500L
        const val SETTLE_MS = 600L
        const val FIND_TIMEOUT_MS = 3_000L
    }
}
