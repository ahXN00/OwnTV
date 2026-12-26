package tv.own.owntv.core.i18n

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RtlKeysTest {
    @Test
    fun `left is start in LTR`() {
        assertEquals(HorizontalDirection.START, Key.DirectionLeft.horizontalDirection(LayoutDirection.Ltr))
    }

    @Test
    fun `right is end in LTR`() {
        assertEquals(HorizontalDirection.END, Key.DirectionRight.horizontalDirection(LayoutDirection.Ltr))
    }

    @Test
    fun `left is end in RTL`() {
        assertEquals(HorizontalDirection.END, Key.DirectionLeft.horizontalDirection(LayoutDirection.Rtl))
    }

    @Test
    fun `right is start in RTL`() {
        assertEquals(HorizontalDirection.START, Key.DirectionRight.horizontalDirection(LayoutDirection.Rtl))
    }

    @Test
    fun `non-horizontal key has no logical direction`() {
        assertNull(Key.DirectionUp.horizontalDirection(LayoutDirection.Ltr))
    }

    @Test
    fun `the arrow in a key hint is the key that moves that way`() {
        assertEquals("◀", HorizontalDirection.START.arrow(LayoutDirection.Ltr))
        assertEquals("▶", HorizontalDirection.END.arrow(LayoutDirection.Ltr))
        assertEquals("▶", HorizontalDirection.START.arrow(LayoutDirection.Rtl))
        assertEquals("◀", HorizontalDirection.END.arrow(LayoutDirection.Rtl))
    }

    @Test
    fun `a stepper follows the side its plus is drawn on`() {
        assertEquals(1, Key.DirectionRight.stepDirection(LayoutDirection.Ltr))
        assertEquals(-1, Key.DirectionRight.stepDirection(LayoutDirection.Rtl))
        assertEquals(1, Key.DirectionLeft.stepDirection(LayoutDirection.Rtl))
        assertEquals(0, Key.DirectionUp.stepDirection(LayoutDirection.Rtl))
    }
}
