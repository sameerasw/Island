package com.sameerasw.island.plugins.timebattery

import androidx.compose.ui.graphics.Color
import com.sameerasw.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargingPeekTest {
    private fun cells(style: String, chips: Boolean, inlinePeek: Boolean = true) =
        chargingPeekCells(style, chips, inlinePeek, 52, "Charging", false, Color.Green, null) {}

    @Test fun compactUsesChipsOnlyWhenShowInChipIsOn() {
        val style = IslandSettings.ISLAND_CHARGING_STYLE_COMPACT
        assertNull(cells(style, chips = false))
        val chipped = cells(style, chips = true).orEmpty()
        assertEquals(listOf("battery", "battery.inline.text"), chipped.map { it.key })
        assertTrue(chipped.all { it.chip && it.chipColor == Color.Green })
    }

    @Test fun compactStaysALineWhenInlinePeekIsOff() {
        assertNull(cells(IslandSettings.ISLAND_CHARGING_STYLE_COMPACT, chips = true, inlinePeek = false))
    }

    @Test fun minimalAlwaysUsesItsOwnChips() {
        val style = IslandSettings.ISLAND_CHARGING_STYLE_MINIMAL
        val expected = listOf("battery.charging.icon", "battery.charging.level")
        assertEquals(expected, cells(style, chips = false)?.map { it.key })
        assertEquals(expected, cells(style, chips = true, inlinePeek = false)?.map { it.key })
    }
}
