package com.sameerasw.island.plugins.soundmode

import com.sameerasw.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundModePeekTest {
    private fun cells(style: String, chips: Boolean, inlinePeek: Boolean = true) =
        soundModePeekCells(style, chips, inlinePeek, icon = 0, label = "Vibrate")

    @Test fun compactUsesChipsOnlyWhenShowInChipIsOn() {
        val style = IslandSettings.ISLAND_SOUND_MODE_STYLE_COMPACT
        assertNull(cells(style, chips = false))
        assertEquals(
            listOf("sound_mode.icon" to true, "sound_mode.inline.text" to true),
            cells(style, chips = true)?.map { it.key to it.chip },
        )
    }

    @Test fun compactStaysALineWhenInlinePeekIsOff() {
        assertNull(cells(IslandSettings.ISLAND_SOUND_MODE_STYLE_COMPACT, chips = true, inlinePeek = false))
    }

    @Test fun minimalShowsTheIconAndACheckInChipsOnlyWhenAsked() {
        listOf(true, false).forEach { chips ->
            val cells = cells(IslandSettings.ISLAND_SOUND_MODE_STYLE_MINIMAL, chips, inlinePeek = false).orEmpty()
            assertEquals(listOf("sound_mode.icon" to chips, "sound_mode.check" to chips), cells.map { it.key to it.chip })
        }
    }

    @Test fun minimalShowsTheNameOfASystemMode() {
        val cells = soundModePeekCells(IslandSettings.ISLAND_SOUND_MODE_STYLE_MINIMAL, false, false, icon = 0, label = "Bedtime", systemMode = true)
        assertEquals(listOf("sound_mode.icon", "sound_mode.inline.text"), cells?.map { it.key })
    }
}
