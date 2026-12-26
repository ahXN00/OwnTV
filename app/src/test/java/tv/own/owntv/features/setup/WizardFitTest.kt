package tv.own.owntv.features.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.theme.UiZoom

class WizardFitTest {
    private fun designHeight(heightPx: Int, dpi: Int, zoom: Int): Float {
        val density = WizardFit.density(dpi / 160f * UiZoom.factor(zoom), heightPx)
        return heightPx / density * 1.8f
    }

    @Test
    fun `a short car screen at the largest zoom keeps the least height`() {
        assertEquals(864f, designHeight(720, 160, 150), 0.5f)
        assertEquals(640f, designHeight(720, 240, 150), 0.5f)
        assertEquals(640f, designHeight(720, 320, 150), 0.5f)
    }

    @Test
    fun `a TV is drawn exactly as its zoom says`() {
        assertEquals(1080f, designHeight(1080, 320, 90), 0.5f)
        assertEquals(1080f, designHeight(2160, 640, 90), 0.5f)
        assertEquals(648f, designHeight(1080, 320, 150), 0.5f)
        assertEquals(1f, WizardFit.roominess(1080f), 0f)
    }

    @Test
    fun `the panel keeps room for a row between the title and the buttons`() {
        assertEquals(0f, WizardFit.roominess(640f), 0f)
        // Gaps 96 + 64; buttons 8 + 50 + 24; title and one line of text at 140 % 24 + 71 + 10 + 41 + 18.
        val scrolling = 640 - (96 + 64) - (8 + 50 + 24)
        assertTrue(scrolling - (24 + 71 + 10 + 41 + 18) >= 84)
    }

    @Test
    fun `the zoom step stops where the wizard stops growing`() {
        assertEquals(100, WizardFit.maxZoom(2f, 720))
        assertEquals(135, WizardFit.maxZoom(1.5f, 720))
        assertEquals(150, WizardFit.maxZoom(1f, 720))
        assertEquals(150, WizardFit.maxZoom(2f, 1080))
        assertEquals(150, WizardFit.maxZoom(4f, 2160))
    }
}
