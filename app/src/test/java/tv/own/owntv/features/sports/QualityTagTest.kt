package tv.own.owntv.features.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QualityTagTest {
    @Test fun everyCatalogRankHasATag() {
        assertNull(qualityTag(0))
        assertEquals("SD", qualityTag(1))
        assertEquals("HD", qualityTag(2))
        assertEquals("FHD", qualityTag(3))
        assertEquals("4K", qualityTag(4))
        assertEquals("8K", qualityTag(5))
    }
}
