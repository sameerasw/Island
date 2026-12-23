package com.sameerasw.island.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandLinksTest {
    private fun app(vararg path: String) = IslandLinks.parse("island", "open", path.toList())

    private fun web(vararg path: String, host: String = "sameerasw.com") =
        IslandLinks.parse("https", host, listOf("island", "open") + path)

    @Test
    fun copiedLinksOpenTheSameSetting() {
        val path = listOf("visuals", "shadow", "shadow_blur")
        assertEquals("https://sameerasw.com/island/open/visuals/shadow/shadow_blur", IslandLinks.url(path))
        assertEquals(IslandLink.Setting(path), web(*path.toTypedArray()))
        assertEquals(IslandLink.Setting(path), web(*path.toTypedArray(), host = "www.sameerasw.com"))
        assertEquals(IslandLink.Setting(path), app(*path.toTypedArray()))
    }

    @Test
    fun pluginKeysAlwaysMakeAValidLink() {
        val path = listOf("plugins", "com.example.app", IslandLinks.segmentOf("option_show/all things"))
        assertEquals(IslandLink.Setting(path), app(*path.toTypedArray()))
    }

    @Test
    fun placesAreUnique() {
        assertEquals(LinkPlace.entries.size, LinkPlace.entries.map { it.slug }.toSet().size)
        IslandTab.entries.forEach { assertEquals(it, LinkPlace.of(it).tab) }
    }

    @Test
    fun oldPlacementLinksOpenTheNewPages() {
        assertEquals(IslandLink.Setting(listOf("secondary_bubbles", "live_order")), web("placement", "live_order"))
        assertEquals(IslandLink.Setting(listOf("notch", "always_bond")), app("placement", "always_bond"))
        assertEquals(IslandLink.Setting(listOf("placement", "keep_on_landscape")), app("placement", "keep_on_landscape"))
        assertEquals(IslandLink.Setting(listOf("placement")), app("placement"))
    }

    @Test
    fun readsConfigLinks() {
        assertEquals(IslandLink.Config("kney-duo-24"), app("config", "kney-duo-24"))
        assertEquals(IslandLink.Config("kney-duo-24"), web("config", "kney-duo-24"))
        assertNull(app("config"))
        assertNull(app("config", "../index"))
        assertNull(app("config", "Kney"))
        assertNull(app("config", "a".repeat(65)))
        assertNull(app("config", "a", "b"))
    }

    @Test
    fun ignoresAnythingElse() {
        assertEquals(IslandLink.App, app())
        assertNull(app("nowhere"))
        assertNull(app("visuals", "a b"))
        assertNull(app("visuals", "1", "2", "3", "4", "5"))
        assertNull(IslandLinks.parse("https", "example.com", listOf("island", "open", "visuals")))
        assertNull(IslandLinks.parse("https", "sameerasw.com", listOf("essentials", "open", "island")))
        assertNull(IslandLinks.parse("http", "sameerasw.com", listOf("island", "open", "visuals")))
        assertNull(IslandLinks.parse(null, null, emptyList()))
    }
}
