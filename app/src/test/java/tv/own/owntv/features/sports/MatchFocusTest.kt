package tv.own.owntv.features.sports

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchFocusTest {
    @Test fun watchTakesPriorityOnlyWhenFindIsEnabled() {
        assertEquals(MatchFocus.WATCH, initialMatchFocus(canFind = true, remembered = true))
        assertEquals(MatchFocus.FIND, initialMatchFocus(canFind = true, remembered = false))
        assertEquals(MatchFocus.TIMELINE, initialMatchFocus(canFind = false, remembered = true))
        assertEquals(MatchFocus.TIMELINE, initialMatchFocus(canFind = false, remembered = false))
    }
}
