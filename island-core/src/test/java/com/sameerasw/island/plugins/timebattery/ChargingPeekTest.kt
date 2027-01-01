package com.sameerasw.island.plugins.timebattery

import androidx.compose.ui.graphics.Color
import com.sameerasw.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChargingPeekTest {
    private fun cells(style: String) = chargingPeekCells(style, 52, false, Color.Green, false)

    @Test fun compactAndExpandedUseTheUsualPeek() {
        assertNull(cells(IslandSettings.ISLAND_CHARGING_STYLE_COMPACT))
        assertNull(cells(IslandSettings.ISLAND_CHARGING_STYLE_EXPANDED))
    }

    @Test fun minimalShowsIconAndLevel() {
        val expected = listOf("battery.charging.icon", "battery.charging.level")
        assertEquals(expected, cells(IslandSettings.ISLAND_CHARGING_STYLE_MINIMAL)?.map { it.key })
    }
}
