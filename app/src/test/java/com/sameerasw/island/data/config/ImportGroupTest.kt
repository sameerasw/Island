package com.sameerasw.island.data.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportGroupTest {
    private val fromEssentials = ConfigReadResult.Success(
        mapOf("island_max_width" to 320f, "island_media_player_style" to "wavy", "duo_ring_radius" to 1.2f),
        replacesAll = true,
        fromEssentials = true,
    )

    @Test
    fun settingsBelongToTheirFeature() {
        assertEquals(setOf(ImportGroup.PLACEMENT), ImportGroup.of("island_camera_size@1080x2400@portrait"))
        assertEquals(setOf(ImportGroup.PLUGINS), ImportGroup.of("island_brief_only_calendar"))
        assertEquals(setOf(ImportGroup.BRIEF), ImportGroup.of("island_brief_enabled"))
        assertEquals(setOf(ImportGroup.DUO), ImportGroup.of("duo_battery_charging_animation_loop"))
        assertEquals(setOf(ImportGroup.PLUGINS, ImportGroup.DUO), ImportGroup.of("duo_battery_low_color"))
        assertEquals(setOf(ImportGroup.PLUGINS), ImportGroup.of("island_show_timers"))
    }

    @Test
    fun onlyChosenFeaturesChange() {
        val current = setOf("island_max_width", "island_cutout_gap", "island_media_show_like", "duo_dot_size")
        val changes = IslandConfigFile.changes(fromEssentials, current, setOf(ImportGroup.PLACEMENT))

        assertEquals(mapOf("island_max_width" to 320f), changes.values)
        assertEquals(setOf("island_cutout_gap"), changes.removed)
    }

    @Test
    fun essentialsImportKeepsWhatOnlyIslandHas() {
        val current = setOf("toolbar_labels", "default_tab", "onboarding_done", "island_enabled", "duo_enabled", "island_max_items")
        val changes = IslandConfigFile.changes(fromEssentials, current, groups = null)

        assertEquals(setOf("island_max_items"), changes.removed)
    }

    @Test
    fun essentialsImportKeepsTheLiveUpdatesFilter() {
        val filter = setOf("island_live_updates_filter_apps", "island_live_updates_selected_apps")
        assertEquals(emptySet<String>(), IslandConfigFile.changes(fromEssentials, filter, groups = null).removed)
        assertEquals(filter, IslandConfigFile.changes(fromEssentials.copy(fromEssentials = false), filter, groups = null).removed)
        filter.forEach { assertEquals(setOf(ImportGroup.NOTIFICATIONS), ImportGroup.of(it)) }
    }

    @Test
    fun essentialsImportKeepsMotionBlur() {
        assertEquals(emptySet<String>(), IslandConfigFile.changes(fromEssentials, setOf("island_motion_blur"), groups = null).removed)
        assertEquals(setOf(ImportGroup.VISUALS), ImportGroup.of("island_motion_blur"))
    }

    @Test
    fun importingDuoShowsItsTab() {
        assertTrue("show_duo" in IslandConfigFile.changes(fromEssentials, emptySet(), groups = null).values)
        assertTrue("show_duo" in IslandConfigFile.changes(fromEssentials, emptySet(), setOf(ImportGroup.DUO)).values)
        assertFalse("show_duo" in IslandConfigFile.changes(fromEssentials, emptySet(), setOf(ImportGroup.MEDIA)).values)
    }

    @Test
    fun sharedDuoConfigOnlySplitsOffPlacement() {
        val config = ConfigReadResult.Success(
            mapOf("duo_battery_low_color" to "#FFEB3B", "duo_ring_radius" to 1.2f, "duo_camera_size" to 0.4f),
            replacesAll = false,
        )
        assertEquals(listOf(ImportGroup.PLACEMENT, ImportGroup.DUO), config.groups)

        val changes = IslandConfigFile.changes(config, emptySet(), setOf(ImportGroup.DUO))
        assertEquals(setOf("duo_battery_low_color", "duo_ring_radius", "show_duo"), changes.values.keys)
    }

    @Test
    fun sharedIslandConfigLeavesTheDuoTabAlone() {
        val config = ConfigReadResult.Success(mapOf("island_max_width" to 320f), replacesAll = false)
        assertFalse("show_duo" in IslandConfigFile.changes(config, emptySet(), groups = null).values)
    }

    @Test
    fun sharedBatteryColoursAloneAreNotDuo() {
        val config = fromEssentials.copy(values = mapOf("duo_battery_low_color" to "#FFEB3B"))
        assertEquals(listOf(ImportGroup.PLUGINS), config.groups)
    }
}
