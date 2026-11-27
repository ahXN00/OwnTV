package tv.own.owntv.features.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.util.Pin

/**
 * The profile gate's PIN dialog enters as soon as the right PIN is typed. [typeDigits] replays the
 * dialog's field logic key by key, checking each PIN the way the gate does (ProfileManager.verifyPin
 * is Pin.verify against the profile's stored hash).
 */
class PinAutoSubmitTest {

    /** Types [keys] one by one into the PIN field; returns every PIN the dialog submitted. */
    private fun typeDigits(keys: String, accepts: ((String) -> Boolean)?): List<String> {
        var pin = ""
        var submitted = false
        val submits = mutableListOf<String>()
        for (key in keys) {
            val next = pin + key
            if (!pinFieldAccepts(next)) continue
            pin = next
            if (shouldAutoSubmitPin(pin, submitted, accepts)) {
                submitted = true
                submits += pin
            }
        }
        return submits
    }

    private fun gateCheck(pin: String): (String) -> Boolean {
        val stored = Pin.hash(pin)
        return { entered -> Pin.verify(entered, stored) }
    }

    @Test fun `right 4-digit PIN enters on its last digit`() {
        assertEquals(listOf("1234"), typeDigits("1234", gateCheck("1234")))
    }

    @Test fun `right 6-digit PIN enters on its sixth digit, not on its first four`() {
        val checked = mutableListOf<String>()
        val check = gateCheck("123456")
        val submits = typeDigits("123456") { checked += it; check(it) }
        assertEquals(listOf("123456"), submits)
        assertEquals(listOf("1234", "12345", "123456"), checked) // nothing checked below 4 digits
    }

    @Test fun `5-digit PIN enters on its fifth digit`() {
        assertEquals(listOf("98765"), typeDigits("98765", gateCheck("98765")))
    }

    @Test fun `wrong PIN never enters on its own`() {
        assertEquals(emptyList<String>(), typeDigits("123456", gateCheck("4321")))
    }

    @Test fun `short PIN is never checked`() {
        var calls = 0
        assertEquals(emptyList<String>(), typeDigits("123") { calls++; true })
        assertEquals(0, calls)
    }

    @Test fun `enters only once even if more keys follow`() {
        // A held or repeated key after the match must not submit a second time, even while the
        // check would still say yes.
        assertEquals(listOf("1234"), typeDigits("123456") { true })
    }

    @Test fun `without a check the dialog waits for OK as before`() {
        assertEquals(emptyList<String>(), typeDigits("1234", accepts = null))
    }

    @Test fun `field takes digits only, at most six`() {
        assertTrue(pinFieldAccepts(""))
        assertTrue(pinFieldAccepts("123456"))
        assertFalse(pinFieldAccepts("1234567"))
        assertFalse(pinFieldAccepts("12a4"))
        assertFalse(pinFieldAccepts("12 4"))
    }

    @Test fun `letters typed between digits are dropped and the PIN still enters`() {
        assertEquals(listOf("1234"), typeDigits("12x34", gateCheck("1234")))
    }
}
