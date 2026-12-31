package com.sameerasw.island.data.config

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.island.R

// The features settings can be imported for one by one
enum class ImportGroup(@StringRes val title: Int, @DrawableRes val icon: Int) {
    PLUGINS(R.string.tab_plugins, R.drawable.ic_island_24),
    NOTIFICATIONS(R.string.island_section_notifications, R.drawable.rounded_notifications_unread_24),
    MEDIA(R.string.duo_show_media_title, R.drawable.rounded_motion_play_24),
    BRIEF(R.string.island_brief_title, R.drawable.rounded_grid_view_24),
    PLACEMENT(R.string.island_section_placement, R.drawable.rounded_center_focus_strong_24),
    VISUALS(R.string.island_section_visuals, R.drawable.rounded_palette_24),
    TIMING(R.string.island_section_duration, R.drawable.rounded_timer_24),
    BEHAVIOR(R.string.island_section_behavior, R.drawable.rounded_settings_motion_mode_24),
    INTERACTIONS(R.string.island_section_interactions, R.drawable.rounded_touch_app_24),
    DUO(R.string.duo_title, R.drawable.rounded_duo_24),
    CUSTOMIZATIONS(R.string.settings_section_customizations, R.drawable.rounded_tune_24),
    ;

    companion object {
        // Anything not listed is about an item on the island
        fun of(key: String): Set<ImportGroup> {
            val base = key.substringBefore('@')
            if (SHARED_BATTERY.any(base::startsWith)) return setOf(PLUGINS, DUO)
            exact[base]?.let { return setOf(it) }
            return setOf(prefixes.firstOrNull { base.startsWith(it.first) }?.second ?: PLUGINS)
        }

        // A shared Duo config is all about Duo, but where the ring sits may not fit another phone
        fun ofShared(key: String): Set<ImportGroup> = when {
            key in DUO_PLACEMENT -> setOf(PLACEMENT)
            key.startsWith("duo_") -> setOf(DUO)
            else -> of(key)
        }

        private val DUO_PLACEMENT = setOf(
            "duo_use_auto_detect", "duo_camera_offset_x", "duo_camera_offset_y", "duo_camera_size", "duo_orientation_profiles",
            "duo_hide_portrait", "duo_hide_landscape",
        )

        // Both the island's battery and Duo's ring use these
        private val SHARED_BATTERY = listOf(
            "duo_battery_charging_color", "duo_battery_power_save_color", "duo_battery_low_", "duo_battery_critical_",
        )

        private val prefixes = listOf(
            "duo_" to DUO,
            "show_duo" to DUO,
            "island_brief_only_" to PLUGINS,
            "island_brief_" to BRIEF,
            "island_provider_card_shapes_" to BRIEF,
            "island_notif_" to NOTIFICATIONS,
            "island_otp_" to NOTIFICATIONS,
            "island_media_" to MEDIA,
            "island_camera_" to PLACEMENT,
            "island_hide_portrait" to PLACEMENT,
            "island_hide_landscape" to PLACEMENT,
            "island_statusbar_" to PLACEMENT,
            "island_glow_" to VISUALS,
            "island_icon_" to VISUALS,
            "island_themed_" to VISUALS,
            "island_neural_" to VISUALS,
            "island_transparency" to VISUALS,
            "island_backdrop_blur" to VISUALS,
            "island_border_outline_" to VISUALS,
            "island_shadow" to VISUALS,
            "island_pulse_shadow_" to VISUALS,
            "island_catch_up_" to TIMING,
            "island_hide_icons" to BEHAVIOR,
            "island_bond_" to BEHAVIOR,
            "island_secondary_bubble" to BEHAVIOR,
            "island_slide_" to INTERACTIONS,
            "island_always_gestures" to INTERACTIONS,
            "island_dismiss" to INTERACTIONS,
            "app_color_" to CUSTOMIZATIONS,
            "app_haptics_" to CUSTOMIZATIONS,
            "motion_blur" to CUSTOMIZATIONS,
        )

        private val exact = mapOf(
            NOTIFICATIONS to listOf(
                "island_show_notifications", "island_suppress_system_heads_up", "island_hide_live_updates", "island_live_updates_expanded",
                "island_live_updates_filter_apps", "island_live_updates_selected_apps",
            ),
            MEDIA to listOf("island_show_media", "island_attachments"),
            BRIEF to listOf("island_shade_theme"),
            PLACEMENT to listOf(
                "island_use_auto_detect", "island_max_width", "island_peek_width", "island_cutout_gap", "island_padding_around",
                "island_orientation_profiles", "island_keep_on_landscape", "island_landscape_top_spacing", "island_expanded_width",
                "island_expanded_offset_y",
            ),
            VISUALS to listOf(
                "island_show_glow", "island_expanded_roundness", "island_expanded_padding", "island_expanded_top_padding",
                "island_expanded_bottom_padding", "island_expanded_scale", "island_carousel_scale", "island_font_scale", "island_progressive_blur", "island_motion_blur",
                "island_animation_speed", "island_close_bounce",
            ),
            TIMING to listOf("island_timeout_ms", "island_timeout_after_marquee", "island_expanded_timeout_ms", "island_peek_duration_ms"),
            BEHAVIOR to listOf(
                "island_enabled", "island_dynamic_hide_status_bar", "island_compact_hide_status_bar", "island_hide_status_bar_insets",
                "island_hide_when_screen_off", "island_show_when", "island_prefer_still", "island_never_still", "island_still_hide_media_icon", "island_hide_in_owner_app",
                "island_hide_media_in_owner_app", "island_hide_on_shade", "island_keep_in_fullscreen", "island_always_bond", "island_balance_compact",
                "island_persistent_order", "island_line_stage_enabled", "island_inline_peek", "island_live_order", "island_max_items",
            ),
            INTERACTIONS to listOf(
                "island_disable_interactions_in_fullscreen", "island_long_press_action", "island_like_while_playing", "island_gesture_hints",
                "island_swipe_switch_bubbles", "island_tap_to_open_expanded",
            ),
            CUSTOMIZATIONS to listOf(
                "use_blur", "use_ripple", "seasonal_effects", "pitch_black_theme_enabled", "ui_design", "swipe_tabs", "toolbar_labels", "default_tab",
                "use_system_font", "marquee_speed",
            ),
        ).flatMap { (group, keys) -> keys.map { it to group } }.toMap()
    }
}
