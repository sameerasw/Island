package com.sameerasw.island.data.config

import com.google.gson.JsonParser
import com.sameerasw.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EssentialsConfigCompatibilityTest {
    private val islandKeys = IslandSettings::class.java.declaredFields
        .filter { it.name.startsWith("KEY_") }
        .map {
            it.isAccessible = true
            it.get(null) as String
        }

    private fun success(json: String) = IslandConfigFile.read(json) as ConfigReadResult.Success

    private fun failure(json: String) = (IslandConfigFile.read(json) as ConfigReadResult.Failure).error

    private fun shared(data: String, feature: String = "Island", schema: Int = 1) =
        """{"format":"essentials-config","schema":$schema,"feature":"$feature","appVersionName":"1","appVersionCode":1,"data":{$data}}"""

    @Test
    fun everyEssentialsIslandKeyStillExists() {
        val essentialsKeys = checkNotNull(javaClass.classLoader?.getResource("essentials_island_keys.txt")).readText().lines().filter { it.isNotBlank() }
        assertTrue(essentialsKeys.isNotEmpty())
        val missing = essentialsKeys - islandKeys.toSet()
        assertTrue("Renamed or removed, so Essentials configs would lose them: $missing", missing.isEmpty())
    }

    @Test
    fun everyIslandSettingIsRestoredFromAnEssentialsBackup() {
        val local = setOf(
            "onboarding_done", "developer_mode", "toolbar_labels", "default_tab", "show_duo", "mac_battery_level", "mac_battery_is_charging", "airsync_mac_connected",
            "island_preview_ring", "island_preview_stage",
        )
        val ignored = islandKeys.filter { !IslandConfigFile.acceptsFromEssentials(it) && it !in local }
        assertTrue("Not restored: $ignored", ignored.isEmpty())
    }

    @Test
    fun readsEssentialsBackup() {
        val result = success(
            """{"essentials_prefs":{
                "island_enabled":{"type":"Boolean","value":false},
                "island_max_width":{"type":"Float","value":320.5},
                "island_max_items":{"type":"Int","value":3},
                "island_timeout_ms":{"type":"Long","value":5000},
                "island_camera_size@1080x2400@portrait":{"type":"Float","value":1.0},
                "island_calendar_hidden_events":{"type":"StringSet","value":["a","b"]},
                "island_statusbar_aware_width":{"type":"Boolean","value":true},
                "marquee_speed":{"type":"String","value":"slow"},
                "app_lock_enabled":{"type":"Boolean","value":true},
                "duo_enabled":{"type":"Boolean","value":true},
                "duo_known_display_profiles":{"type":"StringSet","value":["1080x2400"]},
                "duo_ring_radius":{"type":"Float","value":1.25},
                "duo_tap_action":{"type":"String","value":"{}"}
            },"link_prefs":{},"diy_automations_prefs":{}}""",
        )
        assertTrue(result.replacesAll)
        assertEquals(
            mapOf(
                "island_max_width" to 320.5f,
                "island_max_items" to 3,
                "island_timeout_ms" to 5000L,
                "island_camera_size@1080x2400@portrait" to 1f,
                "island_calendar_hidden_events" to setOf("a", "b"),
                "marquee_speed" to "slow",
                "duo_ring_radius" to 1.25f,
                "duo_tap_action" to "{}",
            ),
            result.values,
        )
    }

    @Test
    fun readsSharedEssentialsConfig() {
        val result = success(
            shared(
                """"island_show_media":{"type":"Boolean","value":true},
                "island_max_items":{"type":"Int","value":99},
                "island_camera_size@1080x2400":{"type":"Float","value":1.0},
                "island_enabled":{"type":"Boolean","value":true},
                "island_time_format":{"type":"String","value":"nope"}""",
            ),
        )
        assertFalse(result.replacesAll)
        assertEquals(mapOf("island_show_media" to true, "island_max_items" to 6), result.values)
    }

    @Test
    fun readsSharedDuoConfig() {
        val result = success(
            shared(
                """"duo_ring_radius":{"type":"Float","value":9.0},
                "duo_show_time":{"type":"Boolean","value":true},
                "duo_enabled":{"type":"Boolean","value":true},
                "duo_tap_action":{"type":"String","value":"{}"},
                "duo_camera_size@1080x2400":{"type":"Float","value":1.0},
                "island_show_media":{"type":"Boolean","value":true}""",
                feature = "Duo",
            ),
        )
        assertFalse(result.replacesAll)
        assertEquals(mapOf("duo_ring_radius" to 1.6f, "duo_show_time" to true), result.values)
    }

    @Test
    fun rejectsOtherFiles() {
        val media = """"island_show_media":{"type":"Boolean","value":true}"""
        assertEquals(ConfigError.INVALID, failure("not json"))
        assertEquals(ConfigError.INVALID, failure("{}"))
        assertEquals(ConfigError.WRONG_FEATURE, failure(shared(media, feature = "Statusbar icons")))
        assertEquals(ConfigError.NEWER_SCHEMA, failure(shared(media, schema = 2)))
        assertEquals(ConfigError.EMPTY, failure(shared("")))
        assertEquals(ConfigError.EMPTY, failure("""{"essentials_prefs":{"app_lock_enabled":{"type":"Boolean","value":true}}}"""))
    }

    @Test
    fun exportKeepsEveryTypeAndLeavesOutLocalState() {
        val values = mapOf(
            "island_enabled" to true,
            "island_max_items" to 3,
            "island_timeout_ms" to 9_007_199_254_740_993L,
            "island_max_width" to 320.5f,
            "island_time_format" to "24h",
            "island_calendar_hidden_events" to setOf("a"),
        )
        val json = IslandConfigFile.write(values + ("onboarding_done" to true), "1.0", 1)
        assertEquals(ConfigReadResult.Success(values, replacesAll = true), IslandConfigFile.read(json))
    }

    @Test
    fun exportIsAlsoASharedEssentialsConfig() {
        val json = IslandConfigFile.write(
            mapOf("island_enabled" to true, "island_max_items" to 3, "island_media_excluded_apps" to "[]", "duo_ring_radius" to 1f),
            "1.0",
            1,
        )
        val root = JsonParser.parseString(json).asJsonObject
        assertEquals("essentials-config", root.get("format").asString)
        assertEquals(1, root.get("schema").asInt)
        assertEquals("Island", root.get("feature").asString)
        assertEquals(setOf("island_max_items"), root.getAsJsonObject("data").keySet())
    }
}
