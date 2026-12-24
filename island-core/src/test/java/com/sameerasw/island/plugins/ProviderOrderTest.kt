package com.sameerasw.island.plugins

import com.sameerasw.island.model.IslandPriorityEntries
import com.sameerasw.island.remote.KnownProviders
import com.sameerasw.island.remote.PayloadValidator
import com.sameerasw.island.sdk.DecodedPayload
import com.sameerasw.island.sdk.IslandCellPayload
import com.sameerasw.island.sdk.IslandItemPayload
import com.sameerasw.island.sdk.IslandPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderOrderTest {
    private val weather = IslandPriorityEntries.providerEntry("com.example.weather", 58)

    @Test
    fun aNewAppJoinsTheSavedOrder() {
        val order = IslandPriorityEntries.normalize(listOf("media", "time"), listOf(weather))
        assertTrue(weather.id in order)
        assertEquals("media", order.first { it == "media" || it == "time" })
    }

    @Test
    fun anAppThatWasTurnedOffLeavesTheOrder() {
        assertFalse(weather.id in IslandPriorityEntries.normalize(listOf(weather.id, "media")))
    }

    @Test
    fun onlyGooglePlayAppsAreSuggested() {
        assertTrue(KnownProviders.onPlay.all { it.installUrl == "https://play.google.com/store/apps/details?id=${it.packageName}" })
    }

    @Test
    fun appsCannotFloodTheIsland() {
        val items = (1..20).map { IslandItemPayload(key = "item$it", compact = listOf(IslandCellPayload(key = "cell$it", text = "x".repeat(100)))) }
        val clean = PayloadValidator.sanitize(DecodedPayload(IslandPayload(items = items), emptyMap())).payload
        assertEquals(6, clean.items.size)
        assertTrue(clean.items.all { item -> item.compact.all { it.text.orEmpty().length <= 32 } })
    }
}
