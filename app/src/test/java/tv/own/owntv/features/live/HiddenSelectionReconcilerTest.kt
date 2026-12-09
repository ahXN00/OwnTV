package tv.own.owntv.features.live

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.core.live.LiveBuiltIns
import tv.own.owntv.core.live.LiveKey

/**
 * The selection move when All or Catch-up is hidden. No view model — the flows are the inputs.
 */
class HiddenSelectionReconcilerTest {

    private val folder = LiveRailItem(LiveKey.Folder(1), title = "News")

    private suspend fun await(what: String, condition: () -> Boolean) {
        try {
            withTimeout(2_000) {
                while (!condition()) delay(10)
            }
        } catch (_: TimeoutCancellationException) {
            throw AssertionError("timed out waiting for $what")
        }
    }

    private fun rail(showAll: Boolean, showCatchup: Boolean = true, hasCatchup: Boolean = false, withFolder: Boolean = true) =
        LiveViewModel.railWithCatchup(hasCatchup, LiveBuiltIns(showAll, showCatchup)).let { if (withFolder) it + folder else it }

    /** The rail input as the view model builds it: the built-in lists with the rail they made. */
    private fun built(showAll: Boolean, showCatchup: Boolean = true, hasCatchup: Boolean = false, withFolder: Boolean = true) =
        LiveBuiltIns(showAll, showCatchup) to rail(showAll, showCatchup, hasCatchup, withFolder)

    @Test
    fun `hiding All moves to the first folder and unhiding does not jump back`() = runBlocking {
        val rail = MutableStateFlow<Pair<LiveBuiltIns, List<LiveRailItem>>?>(built(showAll = false))
        val selected = MutableStateFlow<LiveKey>(LiveKey.All)
        val job = launch { reconcileHiddenSelection(rail, selected) { false } }
        await("folder") { selected.value == LiveKey.Folder(1) }
        rail.value = built(showAll = true)
        delay(40)
        assertEquals(LiveKey.Folder(1), selected.value)
        job.cancel()
    }

    @Test
    fun `hiding All with no folder falls back to Favorites`() = runBlocking {
        val selected = MutableStateFlow<LiveKey>(LiveKey.All)
        val job = launch { reconcileHiddenSelection(MutableStateFlow(built(showAll = false, withFolder = false)), selected) { false } }
        await("favorites") { selected.value == LiveKey.Favorites }
        job.cancel()
    }

    @Test
    fun `hiding Catch-up moves to All when All is shown`() = runBlocking {
        val rail = MutableStateFlow<Pair<LiveBuiltIns, List<LiveRailItem>>?>(built(showAll = true, hasCatchup = true))
        val selected = MutableStateFlow<LiveKey>(LiveKey.Catchup)
        val job = launch { reconcileHiddenSelection(rail, selected) { false } }
        delay(40)
        assertEquals(LiveKey.Catchup, selected.value)
        rail.value = built(showAll = true, showCatchup = false, hasCatchup = true)
        await("all") { selected.value == LiveKey.All }
        job.cancel()
    }

    @Test
    fun `no rail built for the playlists in use yet is ignored until one arrives`() = runBlocking {
        val rail = MutableStateFlow<Pair<LiveBuiltIns, List<LiveRailItem>>?>(null)
        val selected = MutableStateFlow<LiveKey>(LiveKey.All)
        val job = launch { reconcileHiddenSelection(rail, selected) { false } }
        delay(40)
        assertEquals(LiveKey.All, selected.value)
        rail.value = built(showAll = false)
        await("folder") { selected.value == LiveKey.Folder(1) }
        job.cancel()
    }

    @Test
    fun `a playlist switch never lands on a folder of the previous playlist`() = runBlocking {
        // All hidden on the old playlist; the new one keeps All because it has channels with no category.
        val rail = MutableStateFlow<Pair<LiveBuiltIns, List<LiveRailItem>>?>(built(showAll = false))
        val selected = MutableStateFlow<LiveKey>(LiveKey.Folder(1))
        val job = launch { reconcileHiddenSelection(rail, selected) { false } }
        delay(40)
        // The switch: the old rail is no longer the current one, and the gone folder falls back to All.
        rail.value = null
        selected.value = LiveKey.All
        delay(40)
        assertEquals(LiveKey.All, selected.value)
        rail.value = LiveBuiltIns(showAll = true) to (LiveViewModel.railWithCatchup(false) + LiveRailItem(LiveKey.Folder(7), title = "New"))
        delay(40)
        assertEquals(LiveKey.All, selected.value)
        job.cancel()
    }

    @Test
    fun `a lock leaves a hidden All selected`() = runBlocking {
        val selected = MutableStateFlow<LiveKey>(LiveKey.All)
        val job = launch { reconcileHiddenSelection(MutableStateFlow(built(showAll = false)), selected) { true } }
        delay(40)
        assertEquals(LiveKey.All, selected.value)
        job.cancel()
    }

    @Test
    fun `a selected folder is never changed`() = runBlocking {
        val selected = MutableStateFlow<LiveKey>(LiveKey.Folder(1))
        val rail = MutableStateFlow<Pair<LiveBuiltIns, List<LiveRailItem>>?>(built(showAll = false, showCatchup = false))
        val job = launch { reconcileHiddenSelection(rail, selected) { false } }
        delay(40)
        rail.value = built(showAll = true, showCatchup = false)
        delay(40)
        assertEquals(LiveKey.Folder(1), selected.value)
        job.cancel()
    }

    @Test
    fun `a switch waits for a rail without the stale folder then lands on the new first folder`() = runBlocking {
        val placeholder = LiveViewModel.defaultRail
        val rail = MutableStateFlow(LiveViewModel.railWithCatchup(false, LiveBuiltIns(showAll = false)) + LiveRailItem(LiveKey.Folder(1), title = "Old"))
        val deferred = async { fallbackAfterSwitch(rail, placeholder, LiveKey.Folder(1)) }
        delay(40)
        assertEquals(false, deferred.isCompleted)
        rail.value = LiveViewModel.railWithCatchup(false, LiveBuiltIns(showAll = false)) + LiveRailItem(LiveKey.Folder(7), title = "New")
        await("folder 7") { deferred.isCompleted }
        assertEquals(LiveKey.Folder(7), deferred.await())
    }

    @Test
    fun `a switch with All shown lands on All`() = runBlocking {
        val rail = MutableStateFlow(LiveViewModel.railWithCatchup(false) + LiveRailItem(LiveKey.Folder(7), title = "New"))
        assertEquals(LiveKey.All, fallbackAfterSwitch(rail, LiveViewModel.defaultRail, LiveKey.Folder(1)))
    }

    @Test
    fun `the placeholder is ignored and a timeout returns All`() = runBlocking {
        val placeholder = LiveViewModel.defaultRail
        val rail = MutableStateFlow(placeholder)
        assertEquals(LiveKey.All, fallbackAfterSwitch(rail, placeholder, LiveKey.Folder(1), timeoutMs = 100))
    }

    @Test
    fun `a switch with All hidden and no folders lands on Favorites`() = runBlocking {
        val rail = MutableStateFlow(rail(showAll = false, withFolder = false))
        assertEquals(LiveKey.Favorites, fallbackAfterSwitch(rail, LiveViewModel.defaultRail, LiveKey.Folder(1)))
    }
}
