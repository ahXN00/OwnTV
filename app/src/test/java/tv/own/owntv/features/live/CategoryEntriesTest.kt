package tv.own.owntv.features.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.own.owntv.core.live.LiveKey
import tv.own.owntv.features.shell.components.buildVodCategoryEntries

class CategoryEntriesTest {

    private fun live(vararg groups: String): Pair<List<LiveCategoryEntry>, String?> {
        val rail = listOf(LiveRailItem(LiveKey.All)) + groups.mapIndexed { i, t -> LiveRailItem(LiveKey.Folder(i + 1L), title = t) }
        return buildLiveCategoryEntries(rail, listOf("All channels") + groups, mapOf(LiveKey.All to 9, LiveKey.Folder(1) to 4))
    }

    @Test
    fun `one shared country goes to the heading and off the labels`() {
        val (entries, country) = live("DE| Sport", "DE| Kino ᴴᴰ")
        assertEquals("DE", country)
        assertEquals(listOf("All channels", "Sport", "Kino"), entries.map { it.label })
        assertEquals(listOf("HD"), entries[2].name?.tags)
        assertEquals(listOf(9, 4, null), entries.map { it.count })
    }

    @Test
    fun `mixed countries stay on the labels`() {
        val (entries, country) = live("UK| Sky", "US| Sky")
        assertNull(country)
        assertEquals(listOf("All channels", "UK| Sky", "US| Sky"), entries.map { it.label })
    }

    @Test
    fun `a sealed folder shows no count`() {
        val rail = listOf(LiveRailItem(LiveKey.Folder(1), title = "X", locked = true, sealed = true))
        assertNull(buildLiveCategoryEntries(rail, listOf("X"), mapOf(LiveKey.Folder(1) to 3)).first.single().count)
        assertNull(buildVodCategoryEntries(rail, listOf("X"), mapOf(LiveKey.Folder(1) to 3), emptyMap(), series = false).single().count)
    }

    @Test
    fun `movies and series keep the country on the label`() {
        val rail = listOf(LiveRailItem(LiveKey.Folder(1), title = "UK| Drama"))
        assertEquals("UK| Drama", buildVodCategoryEntries(rail, listOf("UK| Drama"), emptyMap(), emptyMap(), series = true).single().label)
    }
}
