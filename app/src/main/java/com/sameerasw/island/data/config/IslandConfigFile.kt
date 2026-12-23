package com.sameerasw.island.data.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class ConfigError { INVALID, WRONG_FEATURE, NEWER_SCHEMA, EMPTY }

class ConfigChanges(val values: Map<String, Any>, val removed: Set<String>)

sealed interface ConfigReadResult {
    data class Success(
        val values: Map<String, Any>,
        val replacesAll: Boolean,
        val fromEssentials: Boolean = false,
    ) : ConfigReadResult {
        val groups: List<ImportGroup> get() = values.keys.mapTo(HashSet()) { groupsOf(it).first() }.sorted()

        fun groupsOf(key: String): Set<ImportGroup> = if (replacesAll) ImportGroup.of(key) else ImportGroup.ofShared(key)
    }

    data class Failure(val error: ConfigError) : ConfigReadResult
}

// These formats are shared with Essentials, so files must stay readable in both apps
object IslandConfigFile {
    const val ESSENTIALS_SECTION = "essentials_prefs"
    const val SHARED_FORMAT = "essentials-config"
    const val SHARED_SCHEMA = 1
    const val SHARED_FEATURE = "Island"

    // Features on the website this app has, and what their settings start with
    private val sharedFeatures = mapOf(SHARED_FEATURE to "island_", "Duo" to "duo_")

    private val gson = GsonBuilder().setPrettyPrinting().create()

    private val deviceState = setOf(
        IslandSettings.KEY_ONBOARDING_DONE,
        IslandSettings.KEY_DEVELOPER_MODE,
        IslandSettings.KEY_MAC_BATTERY_LEVEL,
        IslandSettings.KEY_MAC_BATTERY_IS_CHARGING,
        IslandSettings.KEY_AIRSYNC_MAC_CONNECTED,
        IslandSettings.KEY_ISLAND_PREVIEW_RING,
        IslandSettings.KEY_ISLAND_PREVIEW_STAGE,
    )

    private val retired = setOf("island_statusbar_aware_width", "island_statusbar_aware_width_reset_v1", "duo_known_display_profiles")

    // Usually turned off in Essentials once this app takes over
    private val switches = setOf(IslandSettings.KEY_ISLAND_ENABLED, IslandSettings.KEY_DUO_ENABLED)

    private val islandOnly = setOf(
        IslandSettings.KEY_ISLAND_LIVE_UPDATES_FILTER_APPS,
        IslandSettings.KEY_ISLAND_LIVE_UPDATES_SELECTED_APPS,
        IslandSettings.KEY_ISLAND_MOTION_BLUR,
    )

    fun isPortable(key: String): Boolean = key !in deviceState

    fun acceptsFromEssentials(key: String): Boolean {
        val base = key.substringBefore('@')
        return isPortable(base) && base !in retired && IslandBridgeContract.isIslandSetting(base)
    }

    fun write(values: Map<String, Any?>, versionName: String, versionCode: Int): String {
        val portable = values.toSortedMap().filterKeys(::isPortable)
        val entries = portable.mapNotNull { (key, value) -> value?.let(::entryOf)?.let { key to it } }.toMap()
        val shared = portable.filterKeys { it.startsWith(sharedFeatures.getValue(SHARED_FEATURE)) }.mapNotNull { (key, value) ->
            SharedSettingSchema.clean(key, gson.toJsonTree(value))?.let(::entryOf)?.let { key to it }
        }.toMap()
        return gson.toJson(
            linkedMapOf(
                "format" to SHARED_FORMAT,
                "schema" to SHARED_SCHEMA,
                "feature" to SHARED_FEATURE,
                "appVersionName" to versionName,
                "appVersionCode" to versionCode,
                "createdAt" to Instant.now().truncatedTo(ChronoUnit.SECONDS).toString(),
                "data" to shared,
                IslandSettings.PREFS_NAME to entries,
            ),
        )
    }

    fun read(json: String): ConfigReadResult {
        val root = runCatching { JsonParser.parseString(json) as? JsonObject }.getOrNull()
            ?: return ConfigReadResult.Failure(ConfigError.INVALID)
        root.section(IslandSettings.PREFS_NAME)?.let { return backup(it, ::isPortable) }
        root.section(ESSENTIALS_SECTION)?.let { section ->
            return when (val result = backup(section) { it !in switches && acceptsFromEssentials(it) }) {
                is ConfigReadResult.Success -> result.copy(fromEssentials = true)
                is ConfigReadResult.Failure -> result
            }
        }
        return shared(root)
    }

    // What importing changes. Only the chosen features are touched, and all of them when groups is null
    fun changes(config: ConfigReadResult.Success, current: Set<String>, groups: Set<ImportGroup>?): ConfigChanges {
        fun chosen(key: String) = groups == null || config.groupsOf(key).any { it in groups }
        val values = config.values.filterKeys(::chosen)
        val removed: Set<String> = if (!config.replacesAll) {
            emptySet()
        } else {
            current.filterTo(HashSet()) { key ->
                // Settings Essentials doesn't have can't be missing from its file
                key !in values && key !in switches && chosen(key) && if (config.fromEssentials) key !in islandOnly && acceptsFromEssentials(key) else isPortable(key)
            }
        }
        val showDuo = (config.fromEssentials || !config.replacesAll) && ImportGroup.DUO in config.groups && (groups == null || ImportGroup.DUO in groups)
        return ConfigChanges(if (showDuo) values + (IslandSettings.KEY_SHOW_DUO to true) else values, removed)
    }

    private fun backup(section: JsonObject, accepts: (String) -> Boolean): ConfigReadResult {
        val values = section.entrySet().filter { accepts(it.key) }.mapNotNull { (key, element) ->
            runCatching { valueOf(element.asJsonObject) }.getOrNull()?.let { key to it }
        }.toMap()
        if (values.isEmpty()) return ConfigReadResult.Failure(ConfigError.EMPTY)
        return ConfigReadResult.Success(values, replacesAll = true)
    }

    private fun shared(root: JsonObject): ConfigReadResult {
        if (root.text("format") != SHARED_FORMAT) return ConfigReadResult.Failure(ConfigError.INVALID)
        val schema = runCatching { root.get("schema").asInt }.getOrNull()
            ?: return ConfigReadResult.Failure(ConfigError.INVALID)
        if (schema > SHARED_SCHEMA) return ConfigReadResult.Failure(ConfigError.NEWER_SCHEMA)
        val prefix = sharedFeatures[root.text("feature")] ?: return ConfigReadResult.Failure(ConfigError.WRONG_FEATURE)
        val data = root.section("data") ?: return ConfigReadResult.Failure(ConfigError.INVALID)
        // Per-display values belong to the phone that shared them
        val values = data.entrySet().filter { '@' !in it.key && it.key.startsWith(prefix) && it.key !in switches && acceptsFromEssentials(it.key) }.mapNotNull { (key, element) ->
            (element as? JsonObject)?.get("value")?.let { SharedSettingSchema.clean(key, it) }?.let { key to it }
        }.toMap()
        if (values.isEmpty()) return ConfigReadResult.Failure(ConfigError.EMPTY)
        return ConfigReadResult.Success(values, replacesAll = false)
    }

    private fun entryOf(value: Any): Map<String, Any>? {
        val type = when (value) {
            is Boolean -> "Boolean"
            is Int -> "Int"
            is Long -> "Long"
            is Float -> "Float"
            is String -> "String"
            is Set<*> -> "StringSet"
            else -> return null
        }
        return linkedMapOf("type" to type, "value" to value)
    }

    private fun valueOf(entry: JsonObject): Any? {
        val value = entry.get("value")
        return when (entry.get("type").asString) {
            "Boolean" -> value.asBoolean
            "Int" -> value.asInt
            "Long" -> value.asLong
            "Float" -> value.asFloat
            "String" -> value.asString
            "StringSet" -> value.asJsonArray.map { it.asString }.toSet()
            else -> null
        }
    }

    private fun JsonObject.section(name: String): JsonObject? = get(name) as? JsonObject

    private fun JsonObject.text(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString
}
