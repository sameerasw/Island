package com.sameerasw.island.ui.navigation

import com.sameerasw.island.data.config.ConfigGallery
import com.sameerasw.island.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_NOTCH_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_SECONDARY_BUBBLES_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_STATUSBAR_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_VISUALS_FEATURE_ID

// Shared links use these names, so they can't change
enum class LinkPlace(val slug: String, val tab: IslandTab, val route: IslandRoute? = null) {
    PLUGINS("plugins", IslandTab.PLUGINS),
    BRIEF("brief", IslandTab.PLUGINS, IslandRoute.Page(ISLAND_BRIEF_FEATURE_ID)),
    NOTIFICATIONS("notifications", IslandTab.PLUGINS, IslandRoute.Page(ISLAND_NOTIFICATIONS_FEATURE_ID)),
    MEDIA("media", IslandTab.PLUGINS, IslandRoute.Page(ISLAND_MEDIA_FEATURE_ID)),
    PAGES("pages", IslandTab.BEHAVIOR),
    PLACEMENT("placement", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_PLACEMENT_FEATURE_ID)),
    STATUSBAR("statusbar", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_STATUSBAR_FEATURE_ID)),
    SECONDARY_BUBBLES("secondary_bubbles", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_SECONDARY_BUBBLES_FEATURE_ID)),
    NOTCH("notch", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_NOTCH_FEATURE_ID)),
    VISUALS("visuals", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_VISUALS_FEATURE_ID)),
    DURATION("duration", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_DURATION_FEATURE_ID)),
    BEHAVIOR("behavior", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_BEHAVIOR_FEATURE_ID)),
    INTERACTIONS("interactions", IslandTab.BEHAVIOR, IslandRoute.Page(ISLAND_INTERACTIONS_FEATURE_ID)),
    DUO("duo", IslandTab.DUO),
    SETTINGS("settings", IslandTab.SETTINGS),
    PERMISSIONS("permissions", IslandTab.SETTINGS, IslandRoute.Permissions),
    ;

    val path = listOf(slug)

    companion object {
        fun from(slug: String?): LinkPlace? = entries.firstOrNull { it.slug == slug }

        fun of(route: IslandRoute): LinkPlace? = entries.firstOrNull { it.route == route }

        fun of(tab: IslandTab): LinkPlace = entries.first { it.tab == tab && it.route == null }
    }
}

sealed interface IslandLink {
    data object App : IslandLink

    data class Config(val id: String) : IslandLink

    // The place, then the setting, and the option inside its sheet if there is one
    data class Setting(val path: List<String>) : IslandLink
}

object IslandLinks {
    private const val SCHEME = "island"
    private const val HOST = "open"
    private const val WEB_HOST = "sameerasw.com"
    private const val CONFIG = "config"
    private const val MAX_DEPTH = 5
    private val webPrefix = listOf("island", "open")
    private const val MAX_SEGMENT = 120
    private val segment = Regex("[A-Za-z0-9_.-]{1,$MAX_SEGMENT}")
    private val unsafe = Regex("[^A-Za-z0-9_.-]")

    // Settings that left the Placement page, so links shared before that still open them
    private val movedFromPlacement =
        listOf("secondary_bubble", "secondary_bubble_side", "secondary_bubbles_count", "move_live_activities", "live_order")
            .associateWith { LinkPlace.SECONDARY_BUBBLES.slug } +
            listOf("bond_edge", "bond_scale", "always_bond", "bond_keep_gap").associateWith { LinkPlace.NOTCH.slug } +
            listOf(
                "statusbar_replicate",
                "statusbar_replicate_time_side",
                "statusbar_replicate_theme",
                "statusbar_replicate_items",
                "statusbar_replicate_group_apps",
                "statusbar_replicate_chat_icons",
                "statusbar_replicate_max_icons",
                "statusbar_replicate_icon_size",
                "statusbar_replicate_overflow",
                "statusbar_replicate_switch_sides",
                "statusbar_replicate_system_notifications",
                "statusbar_replicate_push_ends",
            ).associateWith { LinkPlace.STATUSBAR.slug }

    fun segmentOf(key: String): String = key.replace(unsafe, "-").take(MAX_SEGMENT)

    fun url(path: List<String>): String = (listOf("https:/", WEB_HOST) + webPrefix + path).joinToString("/")

    fun parse(scheme: String?, host: String?, segments: List<String>): IslandLink? {
        val path = when {
            scheme.equals(SCHEME, ignoreCase = true) && host.equals(HOST, ignoreCase = true) -> segments
            scheme.equals("https", ignoreCase = true) && host?.lowercase()?.removePrefix("www.") == WEB_HOST &&
                segments.take(webPrefix.size) == webPrefix -> segments.drop(webPrefix.size)
            else -> return null
        }.filter { it.isNotEmpty() }
        if (path.isEmpty()) return IslandLink.App
        if (path[0] == CONFIG) return path.getOrNull(1)?.takeIf { path.size == 2 && ConfigGallery.isValidId(it) }?.let(IslandLink::Config)
        if (LinkPlace.from(path[0]) == null || path.size > MAX_DEPTH || !path.all(segment::matches)) return null
        val moved = path.getOrNull(1)?.takeIf { path[0] == LinkPlace.PLACEMENT.slug }?.let(movedFromPlacement::get)
        return IslandLink.Setting(if (moved != null) listOf(moved) + path.drop(1) else path)
    }
}
