package tv.own.owntv.features.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeBringIntoViewTest {

    @Test
    fun fullyVisibleRowWithReserveStaysPut() {
        assertEquals(0f, homeScrollDistance(offset = 160f, size = 329f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun rowPinnedToBottomScrollsForTheReserve() {
        val offset = 1080f - 329f
        assertEquals(24f, homeScrollDistance(offset = offset, size = 329f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun rowJustInsideBottomScrollsEnoughToKeepReserve() {
        // Bottom is 1 px above the edge, so the lift would still clip; scroll 23 to leave 24 px.
        assertEquals(23f, homeScrollDistance(offset = 750f, size = 329f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun rowPartiallyBelowBottomScrollsToBottomPlusReserve() {
        assertEquals(73f, homeScrollDistance(offset = 800f, size = 329f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun rowReachedFromBelowKeepsItsHeading() {
        assertEquals(-180f, homeScrollDistance(offset = -20f, size = 329f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
        assertEquals(-60f, homeScrollDistance(offset = 100f, size = 329f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun headingNeverPushesTheRowOutAtTheBottom() {
        // 47 px are left on this screen, not 160.
        assertEquals(-67f, homeScrollDistance(offset = -20f, size = 329f, containerSize = 400f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun oversizedRowAlignsTop() {
        assertEquals(30f, homeScrollDistance(offset = 30f, size = 1100f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun rowThatCannotFitWithReserveAlignsTop() {
        // 1070 + 24 > 1080: there is no way to keep the full reserve, so align the top instead of
        // scrolling past it.
        assertEquals(5f, homeScrollDistance(offset = 5f, size = 1070f, containerSize = 1080f, bottomReserve = 24f, topReserve = 160f), 0f)
    }

    @Test
    fun zeroReserveMatchesThePreviousBehaviour() {
        assertEquals(0f, homeScrollDistance(offset = 800f, size = 200f, containerSize = 1080f, bottomReserve = 0f, topReserve = 0f), 0f)
        assertEquals(20f, homeScrollDistance(offset = 900f, size = 200f, containerSize = 1080f, bottomReserve = 0f, topReserve = 0f), 0f)
        assertEquals(-10f, homeScrollDistance(offset = -10f, size = 200f, containerSize = 1080f, bottomReserve = 0f, topReserve = 0f), 0f)
    }
}
