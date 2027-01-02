package com.sameerasw.island.data

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.view.Display
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sameerasw.island.IslandHost
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.config.ConfigError
import com.sameerasw.island.data.config.ConfigReadResult
import com.sameerasw.island.data.config.ImportGroup
import com.sameerasw.island.data.config.IslandConfigFile
import com.sameerasw.island.domain.model.AppSelection
import com.sameerasw.island.domain.model.NotificationFilter
import com.sameerasw.island.domain.model.NetworkType
import com.sameerasw.island.link.AppProcess
import com.sameerasw.island.model.IslandPriorityEntries
import com.sameerasw.island.model.QueueOverflow
import com.sameerasw.island.remote.ProviderTrustStore
import com.sameerasw.island.utils.DeviceUtils
import com.sameerasw.island.utils.DuoBatteryLevels

class IslandSettings(
    private val context: Context,
) {
    private val prefs: SharedPreferences =
        AppProcess.preferences(context)
    private val gson = sharedGson

    companion object {
        private val sharedGson = Gson()

        const val PREFS_NAME = "island_prefs"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_DEVELOPER_MODE = "developer_mode"
        const val KEY_USE_BLUR = "use_blur"
        const val KEY_USE_RIPPLE = "use_ripple"
        const val KEY_MOTION_BLUR = "motion_blur"
        const val KEY_MOTION_BLUR_SCALE = "motion_blur_scale"
        const val KEY_SEASONAL_EFFECTS = "seasonal_effects"
        const val KEY_PITCH_BLACK_THEME_ENABLED = "pitch_black_theme_enabled"
        const val KEY_APP_COLOR_SEED = "app_color_seed"
        const val KEY_APP_COLOR_STYLE = "app_color_style"
        const val KEY_APP_COLOR_VARIANT = "app_color_variant"
        const val KEY_UI_DESIGN = "ui_design"
        const val KEY_SWIPE_TABS = "swipe_tabs"
        const val KEY_TOOLBAR_LABELS = "toolbar_labels"
        const val KEY_DEFAULT_TAB = "default_tab"

        const val KEY_FREEZE_SELECTED_APPS = "freeze_selected_apps"
        const val KEY_USE_SYSTEM_FONT = "use_system_font"
        const val KEY_AIRSYNC_CONNECTION_ENABLED = "airsync_connection_enabled"
        const val KEY_MAC_BATTERY_LEVEL = "mac_battery_level"
        const val KEY_MAC_BATTERY_IS_CHARGING = "mac_battery_is_charging"
        const val KEY_AIRSYNC_MAC_CONNECTED = "airsync_mac_connected"

        const val KEY_SHOW_BLUETOOTH_DEVICES = "show_bluetooth_devices"
        const val KEY_BATTERY_SEPARATE_CHANNELS = "battery_separate_channels"
        const val KEY_BATTERY_SHOW_PERCENTAGE = "battery_show_percentage"
        const val KEY_BATTERY_WIDGET_MAX_DEVICES = "battery_widget_max_devices"
        const val KEY_MARQUEE_SPEED = "marquee_speed"
        const val KEY_SHOW_DUO = "show_duo"
        const val KEY_DUO_ENABLED = "duo_enabled"
        const val KEY_DUO_ISLAND_COMBINED = "duo_island_combined"
        const val KEY_DUO_ISLAND_COMBINED_MODE = "duo_island_combined_mode"
        const val DUO_ISLAND_COMBINED_MODE_SINGLE = "single"
        const val DUO_ISLAND_COMBINED_MODE_DYNAMIC = "dynamic"
        const val KEY_DUO_TAP_FOR_BRIEF = "duo_tap_for_brief"
        const val KEY_DUO_HIDE_ON_SHADE = "duo_hide_on_shade"
        const val KEY_DUO_SHOW_WHEN_ISLAND_DISMISSED = "duo_show_when_island_dismissed"
        const val KEY_DUO_KEEP_IN_FULLSCREEN = "duo_keep_in_fullscreen"
        const val KEY_DUO_DISABLE_INTERACTIONS_IN_FULLSCREEN = "duo_disable_interactions_in_fullscreen"
        const val KEY_DUO_USE_AUTO_DETECT = "duo_use_auto_detect"
        const val KEY_DUO_CAMERA_OFFSET_X = "duo_camera_offset_x"
        const val KEY_DUO_CAMERA_OFFSET_Y = "duo_camera_offset_y"
        const val KEY_DUO_CAMERA_SIZE = "duo_camera_size"
        const val KEY_DUO_ORIENTATION_PROFILES = "duo_orientation_profiles"
        const val KEY_DUO_HIDE_PORTRAIT = "duo_hide_portrait"
        const val KEY_DUO_HIDE_LANDSCAPE = "duo_hide_landscape"
        const val KEY_DUO_ARC_THICKNESS = "duo_arc_thickness"
        const val KEY_DUO_DOT_SIZE = "duo_dot_size"
        const val KEY_DUO_OUTLINE_ENABLED = "duo_outline_enabled"
        const val KEY_DUO_OUTLINE_THICKNESS = "duo_outline_thickness"
        const val KEY_DUO_OUTLINE_OPACITY = "duo_outline_opacity"
        const val KEY_DUO_SHADOW = "duo_shadow"
        const val KEY_DUO_THEME = "duo_theme"
        const val DUO_THEME_AUTO = "auto"
        const val DUO_THEME_LIGHT = "light"
        const val DUO_THEME_DARK = "dark"
        const val KEY_DUO_OUTLINE_COLOR_MODE = "duo_outline_color_mode"
        const val DUO_OUTLINE_AUTO = 0
        const val DUO_OUTLINE_DARK = 1
        const val DUO_OUTLINE_LIGHT = 2
        const val KEY_DUO_RING_RADIUS = "duo_ring_radius"
        const val KEY_DUO_TIME_TEXT_SCALE = "duo_time_text_scale"
        const val KEY_DUO_SHOW_BATTERY = "duo_show_battery"
        const val KEY_DUO_SHOW_BATTERY_PERCENTAGE = "duo_show_battery_percentage"
        const val KEY_DUO_BATTERY_PERCENTAGE_ONLY_COLORED = "duo_battery_percentage_only_colored"
        const val KEY_DUO_BATTERY_CHARGING_ANIMATION_LOOP = "duo_battery_charging_animation_loop"
        const val KEY_DUO_SHOW_NETWORKS = "duo_show_networks"
        const val KEY_DUO_DIFFERENTIATE_WIFI = "duo_differentiate_wifi"
        const val KEY_DUO_SHOW_TIME = "duo_show_time"
        const val KEY_DUO_HIDE_TIME_ON_LAUNCHER = "duo_hide_time_on_launcher"
        const val KEY_DUO_SHOW_MEDIA = "duo_show_media"
        const val KEY_DUO_ROTATE_ALBUM_ART = "duo_rotate_album_art"
        const val KEY_DUO_SHOW_PROGRESS = "duo_show_progress"
        const val KEY_DUO_SHOW_FLASHLIGHT = "duo_show_flashlight"
        const val KEY_DUO_HIDE_WHEN_LOCKED = "duo_hide_when_locked"
        const val KEY_DUO_HIDE_WHEN_SCREEN_OFF = "duo_hide_when_screen_off"
        const val KEY_DUO_HIDE_WHEN_SCREEN_OFF_ONLY_IDLE = "duo_hide_when_screen_off_only_idle"
        const val KEY_DUO_USE_MATERIAL_YOU = "duo_use_material_you"
        const val KEY_DUO_MATCH_ISLAND_COLORS = "duo_match_island_colors"
        const val KEY_DUO_ADAPTIVE_CONTRAST = "duo_adaptive_contrast"
        const val KEY_DUO_MATCH_OUTLINE_COLORS = "duo_match_outline_colors"
        const val KEY_DUO_CUSTOM_COLOR = "duo_custom_color"
        const val KEY_DUO_SLIDE_MODE = "duo_slide_mode"
        const val KEY_DUO_SLIDE_TRACK = "duo_slide_track"
        const val KEY_DUO_SLIDE_INVERT_DIRECTION = "duo_slide_invert_direction"

        const val KEY_DUO_BATTERY_CHARGING_COLOR_ENABLED = "duo_battery_charging_color_enabled"
        const val KEY_DUO_BATTERY_CHARGING_COLOR = "duo_battery_charging_color"
        const val KEY_DUO_BATTERY_POWER_SAVE_COLOR_ENABLED = "duo_battery_power_save_color_enabled"
        const val KEY_DUO_BATTERY_POWER_SAVE_COLOR = "duo_battery_power_save_color"
        const val KEY_DUO_BATTERY_LOW_COLOR_ENABLED = "duo_battery_low_color_enabled"
        const val KEY_DUO_BATTERY_LOW_COLOR = "duo_battery_low_color"
        const val KEY_ISLAND_BATTERY_IDLE_COLOR_ENABLED = "island_battery_idle_color_enabled"
        const val KEY_ISLAND_BATTERY_IDLE_COLOR = "island_battery_idle_color"
        const val KEY_DUO_BATTERY_CRITICAL_COLOR_ENABLED = "duo_battery_critical_color_enabled"
        const val KEY_DUO_BATTERY_CRITICAL_COLOR = "duo_battery_critical_color"
        const val KEY_DUO_BATTERY_LOW_LEVEL = "duo_battery_low_level"
        const val KEY_DUO_BATTERY_CRITICAL_LEVEL = "duo_battery_critical_level"
        // Island
        const val KEY_ISLAND_ENABLED = "island_enabled"
        const val KEY_ISLAND_USE_AUTO_DETECT = "island_use_auto_detect"
        const val KEY_ISLAND_CAMERA_OFFSET_X = "island_camera_offset_x"
        const val KEY_ISLAND_CAMERA_OFFSET_Y = "island_camera_offset_y"
        const val KEY_ISLAND_CAMERA_SIZE = "island_camera_size"
        const val KEY_ISLAND_MAX_WIDTH = "island_max_width"
        const val KEY_ISLAND_PEEK_WIDTH = "island_peek_width"
        const val KEY_ISLAND_CUTOUT_GAP = "island_cutout_gap"
        const val KEY_ISLAND_CAMERA_GAP_ENABLED = "island_camera_gap_enabled"
        const val KEY_ISLAND_PADDING_AROUND = "island_padding_around"
        const val KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP = "island_suppress_system_heads_up"
        const val KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR = "island_dynamic_hide_status_bar"
        const val KEY_ISLAND_COMPACT_HIDE_STATUS_BAR = "island_compact_hide_status_bar"
        const val KEY_ISLAND_HIDE_ICONS_ENABLED = "island_hide_icons_enabled"
        const val KEY_ISLAND_HIDE_ICONS = "island_hide_icons"
        const val ISLAND_HIDE_ICON_SYSTEM = "system"
        const val ISLAND_HIDE_ICON_NOTIFICATIONS = "notifications"
        const val ISLAND_HIDE_ICON_CLOCK = "clock"
        const val KEY_ISLAND_HIDE_WHEN_SCREEN_OFF = "island_hide_when_screen_off"
        const val KEY_ISLAND_SHOW_WHEN = "island_show_when"
        const val KEY_ISLAND_DISMISS_DIRECTION = "island_dismiss_direction"
        const val ISLAND_DISMISS_HORIZONTAL = "horizontal"
        const val ISLAND_DISMISS_DOWN = "down"
        const val ISLAND_SHOW_WHEN_UNLOCKED = "unlocked"
        const val ISLAND_SHOW_WHEN_SCREEN_ON = "screen_on"
        const val ISLAND_SHOW_WHEN_ALWAYS = "always"
        const val KEY_ISLAND_NOTIF_CONCEAL_LOCKED = "island_notif_conceal_locked"
        const val KEY_ISLAND_NOTIF_DISABLE_LOCKED = "island_notif_disable_locked"
        const val KEY_ISLAND_NOTIF_CONCEAL_CHAT_PICTURES = "island_notif_conceal_chat_pictures"
        const val KEY_ISLAND_CALENDAR_HIDE_LOCKED = "island_calendar_hide_locked"
        const val KEY_ISLAND_CALENDAR_COMPACT_TIME = "island_calendar_compact_time"
        const val KEY_ISLAND_CALENDAR_ICON_ONLY = "island_calendar_icon_only"
        const val KEY_ISLAND_CALENDAR_HIDE_NOW = "island_calendar_hide_now"
        const val KEY_ISLAND_CALENDAR_SHOW_ONGOING = "island_calendar_show_ongoing"
        const val KEY_ISLAND_CALENDAR_HIDDEN_EVENTS = "island_calendar_hidden_events"
        const val KEY_ISLAND_TIME_HIDE_LOCKED = "island_time_hide_locked"
        const val KEY_ISLAND_BATTERY_HIDE_LOCKED = "island_battery_hide_locked"
        const val KEY_ISLAND_TIMEOUT_MS = "island_timeout_ms"
        const val KEY_ISLAND_TIMEOUT_AFTER_MARQUEE = "island_timeout_after_marquee"
        const val KEY_ISLAND_SHOW_GLOW = "island_show_glow"
        const val KEY_ISLAND_GLOW_INTENSITY = "island_glow_intensity"
        const val KEY_ISLAND_GLOW_SIZE = "island_glow_size"
        const val KEY_ISLAND_GLOW_DYNAMIC = "island_glow_dynamic"
        const val KEY_ISLAND_GLOW_COLOR = "island_glow_color"
        const val KEY_ISLAND_EXPANDED_DARK_NOTICE_DISMISSED = "island_expanded_dark_notice_dismissed"
        const val ISLAND_GLOW_DEFAULT_COLOR = "#FFFFFF"
        const val KEY_ISLAND_PREFER_STILL = "island_prefer_still"
        const val KEY_ISLAND_NEVER_STILL = "island_never_still"
        const val ISLAND_STILL_AUTO = "auto"
        const val ISLAND_STILL_OFF = "off"
        const val ISLAND_STILL_ALWAYS = "always"
        const val KEY_ISLAND_STILL_HIDE_MEDIA_ICON = "island_still_hide_media_icon"
        const val KEY_ISLAND_NOTIF_THEMED_BUBBLE = "island_notif_themed_bubble"
        const val KEY_ISLAND_EXPANDED_WIDTH = "island_expanded_width"
        const val KEY_ISLAND_EXPANDED_ROUNDNESS = "island_expanded_roundness"
        const val KEY_ISLAND_EXPANDED_PADDING = "island_expanded_padding"
        const val KEY_ISLAND_EXPANDED_TOP_PADDING = "island_expanded_top_padding"
        const val KEY_ISLAND_EXPANDED_OFFSET_Y = "island_expanded_offset_y"
        const val KEY_ISLAND_EXPANDED_BOTTOM_PADDING = "island_expanded_bottom_padding"
        const val KEY_ISLAND_EXPANDED_TIMEOUT_MS = "island_expanded_timeout_ms"
        const val KEY_ISLAND_CATCH_UP_ENABLED = "island_catch_up_enabled"
        const val KEY_ISLAND_CATCH_UP_TIMEOUT_MS = "island_catch_up_timeout_ms"
        const val KEY_ISLAND_SHOW_MEDIA = "island_show_media"
        const val KEY_ISLAND_MEDIA_EXCLUDED_APPS = "island_media_excluded_apps"
        const val KEY_ISLAND_SHOW_CALENDAR = "island_show_calendar"
        const val KEY_ISLAND_SHOW_CONSCIOUS_GATE = "island_show_conscious_gate"
        const val KEY_ISLAND_SHOW_TIME_BATTERY = "island_show_time_battery"
        const val KEY_ISLAND_TIME_SHOW_SECONDS = "island_time_show_seconds"
        const val KEY_ISLAND_THEMED_TEXT = "island_themed_text"
        const val KEY_ISLAND_THEMED_APP_ICONS = "island_themed_app_icons"
        const val KEY_ISLAND_CHIPS = "island_chips"
        const val KEY_ISLAND_TIME_CHIP = "island_time_chip"
        const val KEY_ISLAND_ICON_COLOR_MODE = "island_icon_color_mode"
        const val KEY_ISLAND_ICON_COLOR_CUSTOM = "island_icon_color_custom"
        const val KEY_ISLAND_ICON_MATERIAL_YOU = "island_icon_material_you"
        const val ISLAND_ICON_COLOR_DYNAMIC = "dynamic"
        const val ISLAND_ICON_COLOR_CUSTOM = "custom"
        const val KEY_ISLAND_TIME_FORMAT = "island_time_format"
        const val KEY_ISLAND_TIME_PERIOD = "island_time_period"
        const val KEY_ISLAND_TIME_LEADING_ZERO = "island_time_leading_zero"
        const val KEY_ISLAND_TIME_DAY_SUFFIX = "island_time_day_suffix"
        const val KEY_ISLAND_TIME_TAP_OPENS_CLOCK = "island_time_tap_opens_clock"
        const val ISLAND_TIME_FORMAT_SYSTEM = "system"
        const val ISLAND_TIME_FORMAT_12H = "12h"
        const val ISLAND_TIME_FORMAT_24H = "24h"
        const val ISLAND_TIME_PERIOD_NONE = "none"
        const val ISLAND_TIME_PERIOD_AM_PM = "am_pm"
        const val KEY_ISLAND_SHOW_BATTERY = "island_show_battery"
        const val KEY_ISLAND_SHOW_FLASHLIGHT = "island_show_flashlight"
        const val KEY_ISLAND_BATTERY_STYLE = "island_battery_style"
        const val KEY_ISLAND_DEVICES_BATTERY_STYLE = "island_devices_battery_style"
        const val ISLAND_BATTERY_STYLE_RING = "ring"
        const val ISLAND_BATTERY_STYLE_ICON = "icon"
        const val KEY_ISLAND_BATTERY_PERCENTAGE = "island_battery_percentage"
        const val KEY_ISLAND_LONG_PRESS_ACTION = "island_long_press_action"
        const val KEY_ISLAND_SLIDE_MODE = "island_slide_mode"
        const val KEY_ISLAND_SLIDE_TRACK = "island_slide_track"
        const val KEY_ISLAND_LIKE_WHILE_PLAYING = "island_like_while_playing"
        const val KEY_ISLAND_SLIDE_INVERT_DIRECTION = "island_slide_invert_direction"
        const val KEY_ISLAND_BATTERY_PERCENTAGE_CONDITIONAL = "island_battery_percentage_conditional"
        const val KEY_ISLAND_BATTERY_STATUS_ICON = "island_battery_status_icon"
        const val KEY_ISLAND_BATTERY_CHARGING_THEME = "island_battery_charging_theme"
        const val KEY_ISLAND_BATTERY_ESSENTIALS_PAGE = "island_battery_essentials_page"
        const val KEY_ISLAND_BATTERY_ICON_CONDITIONAL = "island_battery_icon_conditional"
        const val KEY_ISLAND_BATTERY_ONLY_LOW = "island_battery_only_low"
        const val KEY_ISLAND_BATTERY_PEEK_ALERTS = "island_battery_peek_alerts"
        const val KEY_ISLAND_BATTERY_CHARGING_STYLE = "island_battery_charging_style"
        const val ISLAND_CHARGING_STYLE_MINIMAL = "minimal"
        const val ISLAND_CHARGING_STYLE_COMPACT = "compact"
        const val ISLAND_CHARGING_STYLE_EXPANDED = "expanded"
        const val KEY_ISLAND_DEVICES_BATTERY_ONLY_LOW = "island_devices_battery_only_low"
        const val KEY_ISLAND_EXPANDED_SCALE = "island_expanded_scale"
        const val KEY_ISLAND_CAROUSEL_SCALE = "island_carousel_scale"
        const val KEY_ISLAND_NOTIF_MAX_HEIGHT = "island_notif_max_height"
        const val KEY_ISLAND_CALENDAR_MAX_HEIGHT = "island_calendar_max_height"
        const val KEY_ISLAND_FONT_SCALE = "island_font_scale"
        const val KEY_ISLAND_ANIMATION_SPEED = "island_animation_speed"
        const val KEY_ISLAND_CLOSE_BOUNCE = "island_close_bounce"
        const val KEY_ISLAND_HIDE_IN_OWNER_APP = "island_hide_in_owner_app"
        const val KEY_ISLAND_HIDE_MEDIA_IN_OWNER_APP = "island_hide_media_in_owner_app"
        const val KEY_ISLAND_HIDE_ON_SHADE = "island_hide_on_shade"
        const val KEY_ISLAND_KEEP_ON_LANDSCAPE = "island_keep_on_landscape"
        const val KEY_ISLAND_KEEP_IN_FULLSCREEN = "island_keep_in_fullscreen"
        const val KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN = "island_disable_interactions_in_fullscreen"
        const val KEY_ISLAND_LANDSCAPE_TOP_SPACING = "island_landscape_top_spacing"
        const val KEY_ISLAND_BOND_EDGE = "island_bond_edge"
        const val KEY_ISLAND_BOND_SCALE = "island_bond_scale"
        const val KEY_ISLAND_ALWAYS_BOND = "island_always_bond"
        const val KEY_ISLAND_BOND_KEEP_GAP = "island_bond_keep_gap"
        const val KEY_ISLAND_BALANCE_COMPACT = "island_balance_compact"
        const val KEY_ISLAND_PERSISTENT_ORDER = "island_persistent_order"
        const val KEY_ISLAND_NEURAL_EXPRESSIVE = "island_neural_expressive"
        const val KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS = "island_neural_expressive_always"
        const val KEY_ISLAND_TRANSPARENCY = "island_transparency"
        const val KEY_ISLAND_TRANSPARENCY_INTENSITY = "island_transparency_intensity"
        const val KEY_ISLAND_BACKDROP_BLUR = "island_backdrop_blur"
        const val KEY_ISLAND_BACKDROP_BLUR_RADIUS = "island_backdrop_blur_radius"
        const val KEY_ISLAND_PROGRESSIVE_BLUR = "island_progressive_blur"
        const val KEY_ISLAND_MOTION_BLUR = "island_motion_blur"
        const val KEY_ISLAND_STATUSBAR_AWARE_WIDTH = "island_statusbar_aware_width_v2"
        const val KEY_ISLAND_STATUSBAR_REPLICATE = "island_statusbar_replicate"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_TIME_SIDE = "island_statusbar_replicate_time_side"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_THEME = "island_statusbar_replicate_theme"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_PUSH_ENDS = "island_statusbar_replicate_push_ends"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_ITEMS = "island_statusbar_replicate_items"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_SYSTEM_NOTIFICATIONS = "island_statusbar_replicate_system_notifications"
        const val ISLAND_STATUSBAR_ITEM_TIME = "time"
        const val ISLAND_STATUSBAR_ITEM_BATTERY = "battery"
        const val ISLAND_STATUSBAR_ITEM_NETWORK = "network"
        const val ISLAND_STATUSBAR_ITEM_NOTIFICATIONS = "notifications"
        const val ISLAND_STATUSBAR_ITEMS_DEFAULT = "time,battery,network"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_OVERFLOW = "island_statusbar_replicate_overflow"
        const val ISLAND_STATUSBAR_OVERFLOW_NUMBER = "number"
        const val ISLAND_STATUSBAR_OVERFLOW_DOT = "dot"
        const val ISLAND_STATUSBAR_OVERFLOW_NONE = "none"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_SWITCH_SIDES = "island_statusbar_replicate_switch_sides"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_MAX_ICONS = "island_statusbar_replicate_max_icons"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_ICON_SIZE = "island_statusbar_replicate_icon_size"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_GROUP_APPS = "island_statusbar_replicate_group_apps"
        const val KEY_ISLAND_STATUSBAR_REPLICATE_CHAT_ICONS = "island_statusbar_replicate_chat_icons"
        const val ISLAND_STATUSBAR_REPLICATE_THEME_DYNAMIC = "dynamic"
        const val ISLAND_STATUSBAR_REPLICATE_THEME_SYSTEM = "system"
        const val ISLAND_STATUSBAR_REPLICATE_THEME_LIGHT = "light"
        const val ISLAND_STATUSBAR_REPLICATE_THEME_DARK = "dark"
        const val KEY_ISLAND_STATUSBAR_IGNORE_NOTIFICATIONS = "island_statusbar_ignore_notifications"
        const val KEY_ISLAND_SECONDARY_BUBBLE = "island_secondary_bubble"
        const val KEY_ISLAND_MAX_ITEMS = "island_max_items"
        const val KEY_ISLAND_ALWAYS_GESTURES = "island_always_gestures"
        const val KEY_ISLAND_ALWAYS_GESTURES_PORTRAIT_ONLY = "island_always_gestures_portrait_only"
        const val KEY_ISLAND_DISMISSIBLE = "island_dismissible"
        const val KEY_ISLAND_DISMISS_ON_OUTSIDE = "island_dismiss_on_outside"
        const val KEY_ISLAND_BRIEF_APP_SEARCH = "island_brief_app_search"
        const val KEY_ISLAND_BRIEF_APP_SEARCH_BUBBLES = "island_brief_app_search_bubbles"
        const val KEY_ISLAND_GESTURE_HINTS = "island_gesture_hints"
        const val KEY_ISLAND_HIDE_LIVE_UPDATES = "island_hide_live_updates"
        const val KEY_ISLAND_HIDE_STATUS_BAR_INSETS = "island_hide_status_bar_insets"
        const val KEY_ISLAND_CAMERA_POSITION = "island_camera_position"
        const val KEY_ISLAND_ORIENTATION_PROFILES = "island_orientation_profiles"
        const val KEY_ISLAND_HIDE_PORTRAIT = "island_hide_portrait"
        const val KEY_ISLAND_HIDE_LANDSCAPE = "island_hide_landscape"
        const val KEY_ISLAND_PREVIEW_RING = "island_preview_ring"
        const val KEY_ISLAND_PREVIEW_STAGE = "island_preview_stage"
        const val ISLAND_PREVIEW_STAGE_AUTO = "auto"
        const val ISLAND_PREVIEW_STAGE_PEEK = "peek"
        const val ISLAND_PREVIEW_STAGE_EXPANDED = "expanded"
        const val KEY_ISLAND_SHOW_CALLS = "island_show_calls"
        const val KEY_ISLAND_CALL_SHOW_MODE = "island_call_show_mode"
        const val KEY_ISLAND_CALL_STICKY = "island_call_sticky"
        const val KEY_ISLAND_CALL_RING_SHAKE = "island_call_ring_shake"
        const val KEY_ISLAND_SOUND_MODE_VIBRATE_SHAKE = "island_sound_mode_vibrate_shake"
        const val KEY_ISLAND_BATTERY_CHARGING_ANIM = "island_battery_charging_anim"
        const val KEY_ISLAND_BATTERY_CRITICAL_ANIM = "island_battery_critical_anim"
        const val ISLAND_CALL_SHOW_EXPANDED = "expanded"
        const val ISLAND_CALL_SHOW_PEEK = "peek"
        const val ISLAND_CALL_SHOW_COMPACT = "compact"
        const val KEY_ISLAND_SHOW_TIMERS = "island_show_timers"
        const val KEY_ISLAND_PROVIDERS = "island_providers"
        const val KEY_ISLAND_PROVIDERS_HIDDEN = "island_providers_hidden"
        const val KEY_ISLAND_PROVIDERS_LAUNCHER_ONLY = "island_providers_launcher_only"
        const val KEY_ISLAND_PROVIDERS_HIDE_LOCKED = "island_providers_hide_locked"
        const val KEY_ISLAND_PROVIDERS_CHIP = "island_providers_chip"
        const val KEY_ISLAND_PROVIDERS_ATTACHMENTS_BLOCKED = "island_providers_attachments_blocked"
        const val KEY_ISLAND_PROVIDERS_ON_UPDATE = "island_providers_on_update"

        const val KEY_ISLAND_CALENDAR_ICONS = "island_calendar_icons"
        const val KEY_ISLAND_TIMERS_SHOW_SCREEN_RECORDER = "island_timers_show_screen_recorder"
        const val KEY_ISLAND_TIMERS_FILTER_APPS = "island_timers_filter_apps"
        const val KEY_ISLAND_TIMERS_SELECTED_APPS = "island_timers_selected_apps"
        const val KEY_ISLAND_SHOW_NETWORK = "island_show_network"
        const val KEY_ISLAND_SHOW_SIGNAL = "island_show_signal"
        const val KEY_ISLAND_NETWORK_ACTIVITY = "island_network_activity"
        const val KEY_ISLAND_NETWORK_VPN = "island_network_vpn"
        const val KEY_ISLAND_SIGNAL_WIFI = "island_signal_wifi"
        const val KEY_ISLAND_PRIORITY_ORDER = "island_priority_order"
        const val KEY_ISLAND_HIDDEN_ENTRIES = "island_hidden_entries"
        val DEFAULT_ISLAND_HIDDEN_ENTRIES = setOf("starlink")
        const val KEY_ISLAND_SIGNAL_LOW_ONLY = "island_signal_low_only"
        const val KEY_ISLAND_SIGNAL_NETWORK_TYPES = "island_signal_network_modes"
        const val KEY_ISLAND_SIGNAL_SHOW_MODE = "island_signal_show_mode"
        const val KEY_ISLAND_SHOW_SOUND_MODE = "island_show_sound_mode"
        const val KEY_ISLAND_SOUND_MODE_KEEP_ICON = "island_sound_mode_keep_icon"
        const val KEY_ISLAND_SOUND_MODE_ONLY_MODES = "island_sound_mode_only_modes"
        const val KEY_ISLAND_SOUND_MODE_STYLE = "island_sound_mode_style"
        const val ISLAND_SOUND_MODE_STYLE_MINIMAL = "minimal"
        const val ISLAND_SOUND_MODE_STYLE_COMPACT = "compact"
        const val KEY_ISLAND_SHOW_ALARM = "island_show_alarm"
        const val KEY_ISLAND_TIME_BATTERY_LAUNCHER_ONLY = "island_time_battery_launcher_only"
        const val KEY_ISLAND_CALENDAR_LAUNCHER_ONLY = "island_calendar_launcher_only"
        const val KEY_ISLAND_ALARM_LAUNCHER_ONLY = "island_alarm_launcher_only"
        const val KEY_ISLAND_LAUNCHER_MODE_PREFIX = "island_launcher_mode_"
        const val KEY_ISLAND_ROTATION_MODE_PREFIX = "island_rotation_mode_"
        const val KEY_ISLAND_LOCK_MODE_PREFIX = "island_lock_mode_"
        const val ISLAND_LOCK_ALWAYS = "always"
        const val ISLAND_LOCK_UNLOCKED = "unlocked"
        const val ISLAND_LOCK_UNLOCKED_KEYGUARD = "unlocked_keyguard"
        const val ISLAND_LOCK_LOCKED = "locked"
        const val KEY_ISLAND_CHIP_PREFIX = "island_chip_"
        const val KEY_ISLAND_BRIEF_ONLY_PREFIX = "island_brief_only_"
        const val KEY_ISLAND_BUBBLE_PREFIX = "island_bubble_"
        const val KEY_ISLAND_SWIPE_SWITCH_BUBBLES = "island_swipe_switch_bubbles"
        const val ISLAND_LAUNCHER_DEFAULT = "default"
        const val ISLAND_LAUNCHER_HIDE = "hide"
        const val ISLAND_LAUNCHER_ONLY = "only"
        const val ISLAND_ROTATION_DEFAULT = "default"
        const val ISLAND_ROTATION_PORTRAIT = "portrait"
        const val ISLAND_ROTATION_LANDSCAPE = "landscape"
        const val KEY_ISLAND_ALARM_WINDOW_HOURS = "island_alarm_window_hours"
        const val KEY_ISLAND_ALARM_HIDE_TIME = "island_alarm_hide_time"
        const val KEY_ISLAND_ALARM_SHOW_REMAINING = "island_alarm_show_remaining"
        const val KEY_ISLAND_SHOW_TRAVEL = "island_show_travel"
        const val KEY_ISLAND_SHOW_CAFFEINATE = "island_show_caffeinate"
        const val KEY_ISLAND_CAFFEINATE_SHOW_TIME = "island_caffeinate_show_time"
        const val KEY_ISLAND_SHOW_DEVICES = "island_show_devices"
        const val KEY_ISLAND_SHOW_NAVIGATION = "island_show_navigation"
        const val KEY_ISLAND_NAVIGATION_ON_NEW = "island_navigation_on_new"
        const val KEY_ISLAND_NAVIGATION_PEEK_AFTER_EXPAND = "island_navigation_peek_after_expand"
        const val KEY_ISLAND_NAVIGATION_HIDE_WHILE_DRIVING = "island_navigation_hide_while_driving"
        const val KEY_ISLAND_NAVIGATION_HIDE_IN_APP = "island_navigation_hide_in_app"
        const val ISLAND_NAVIGATION_ON_NEW_EXPAND = "expand"
        const val ISLAND_NAVIGATION_ON_NEW_PEEK = "peek"
        const val ISLAND_NAVIGATION_ON_NEW_OFF = "off"
        const val KEY_ISLAND_NAVIGATION_EXPAND_DISTANCE = "island_navigation_expand_distance"
        const val KEY_ISLAND_SHOW_HOTSPOT = "island_show_hotspot"
        const val KEY_ISLAND_SHOW_DEVICE_STATE = "island_show_device_state"
        const val KEY_ISLAND_DEVICE_STATE_KEEP_UNTIL_DISMISS = "island_device_state_keep_until_dismiss"
        const val KEY_ISLAND_SHOW_STARLINK = "island_show_starlink"
        const val KEY_ISLAND_STARLINK_COMPACT = "island_starlink_compact"
        const val KEY_ISLAND_STARLINK_SPEEDS = "island_starlink_speeds"
        const val KEY_ISLAND_STARLINK_SPEED_MODE = "island_starlink_speed_mode"
        const val KEY_ISLAND_STARLINK_SPEED_UNIT = "island_starlink_speed_unit"
        const val KEY_ISLAND_STARLINK_HIDE_UNIT = "island_starlink_hide_unit"
        const val KEY_ISLAND_STARLINK_HIDE_ARROW = "island_starlink_hide_arrow"
        const val KEY_ISLAND_STARLINK_CHIP = "island_starlink_chip"
        const val KEY_ISLAND_STARLINK_STATUS_COLOR = "island_starlink_status_color"
        const val KEY_ISLAND_BRIEF_ENABLED = "island_brief_enabled"
        const val KEY_ISLAND_BRIEF_SHOW_ALARM = "island_brief_show_alarm"
        const val KEY_ISLAND_BRIEF_SHOW_SECONDS = "island_brief_show_seconds"
        const val KEY_ISLAND_BRIEF_CARD_SHAPES = "island_brief_card_shapes"
        const val KEY_ISLAND_BRIEF_TRANSLUCENT_CARDS = "island_brief_translucent_cards"
        const val KEY_ISLAND_BRIEF_KEEP_EXPANDED = "island_brief_keep_expanded"
        const val KEY_ISLAND_DEVICES_ALERTS_MUTED = "island_devices_alerts_muted"
        const val KEY_ISLAND_DEVICES_ALERTS_KNOWN = "island_devices_alerts_known"
        const val KEY_ISLAND_DEVICES_ALERTS_NEW = "island_devices_alerts_new"
        const val KEY_ISLAND_APPS_EXPANDED = "island_apps_expanded"
        const val KEY_ISLAND_APPS_SEEN = "island_apps_seen"
        const val KEY_ISLAND_TIMERS_PEEK_ON_START = "island_timers_peek_on_start"
        const val KEY_ISLAND_TIMERS_STACK = "island_timers_stack"
        const val KEY_ISLAND_BRIEF_RECENT_APPS = "island_brief_recent_apps"
        const val KEY_ISLAND_NOTIF_PEEK_ON_LANDSCAPE = "island_notif_peek_on_landscape"
        const val KEY_ISLAND_BRIEF_WIDE_FONT = "island_brief_wide_font"
        const val KEY_ISLAND_PROVIDER_CARD_SHAPES_PREFIX = "island_provider_card_shapes_"
        const val KEY_ISLAND_BRIEF_EVENT_COUNT = "island_brief_event_count"
        const val KEY_ISLAND_BRIEF_SECTION_ORDER = "island_brief_section_order"
        const val KEY_ISLAND_BRIEF_HIDDEN_SECTIONS = "island_brief_hidden_sections"
        const val KEY_ISLAND_BRIEF_PHONE_BATTERY = "island_brief_phone_battery"
        const val KEY_ISLAND_BRIEF_WIFI_NAME = "island_brief_wifi_name"
        const val KEY_ISLAND_BRIEF_CAROUSEL_PREFERS = "island_brief_carousel_prefers"
        const val KEY_ISLAND_SHADE_THEME = "island_shade_theme"
        const val ISLAND_SHADE_THEME_AUTO = "auto"
        const val ISLAND_SHADE_THEME_LIGHT = "light"
        const val ISLAND_SHADE_THEME_DARK = "dark"
        const val KEY_ISLAND_BRIEF_CAROUSEL_LAST_HIDDEN = "island_brief_carousel_last_hidden"
        const val ISLAND_BRIEF_CAROUSEL_LAST = "last"
        const val ISLAND_BRIEF_CAROUSEL_NOTIFICATIONS = "notifications"
        const val ISLAND_BRIEF_CAROUSEL_HIDDEN = "hidden"
        const val KEY_ISLAND_DEVICES_BATTERY_ORDER = "island_devices_battery_order"
        const val ISLAND_CAMERA_POSITION_LEFT = "left"
        const val ISLAND_CAMERA_POSITION_CENTER = "center"
        const val ISLAND_CAMERA_POSITION_RIGHT = "right"
        const val KEY_ISLAND_LINE_STAGE_ENABLED = "island_line_stage_enabled"
        const val KEY_ISLAND_PEEK_DURATION_MS = "island_peek_duration_ms"
        const val KEY_ISLAND_INLINE_PEEK = "island_inline_peek"
        const val KEY_ISLAND_MEDIA_PEEK_SONG_CHANGE = "island_media_peek_song_change"
        const val KEY_ISLAND_MEDIA_KEEP_WHEN_PAUSED = "island_media_keep_when_paused"
        const val KEY_ISLAND_MEDIA_SHOW_PREVIOUS = "island_media_show_previous"
        const val KEY_ISLAND_MEDIA_USE_ART_COLOR = "island_media_use_art_color"
        const val KEY_ISLAND_MEDIA_BUBBLE = "island_media_bubble"
        const val KEY_ISLAND_ATTACHMENTS = "island_attachments"
        const val KEY_ISLAND_MEDIA_BUBBLE_FILL_ART = "island_media_bubble_fill_art"
        const val KEY_ISLAND_MEDIA_WIDE_PILL = "island_media_wide_pill"
        const val KEY_ISLAND_MEDIA_KEEP_EXPANDED = "island_media_keep_expanded"
        const val KEY_ISLAND_MEDIA_PLAYER_STYLE = "island_media_player_style"
        const val KEY_ISLAND_MEDIA_SHOW_LIKE = "island_media_show_like"
        const val KEY_ISLAND_NOTIF_CONDENSED_INFO = "island_notif_condensed_info"
        const val KEY_ISLAND_NOTIF_PEEK_STYLE = "island_notif_peek_style"
        const val ISLAND_NOTIF_PEEK_STYLE_FULL = "full"
        const val ISLAND_NOTIF_PEEK_STYLE_COMPACT = "compact"
        const val ISLAND_NOTIF_PEEK_STYLE_MINIMAL = "minimal"
        const val ISLAND_NOTIF_PEEK_STYLE_EXPANDED = "expanded"
        const val KEY_ISLAND_NOTIF_KEEP_PROGRESS = "island_notif_keep_progress"
        const val KEY_ISLAND_LIVE_UPDATES_EXPANDED = "island_live_updates_expanded"
        const val KEY_ISLAND_LIVE_UPDATES_FILTER_APPS = "island_live_updates_filter_apps"
        const val KEY_ISLAND_LIVE_UPDATES_SELECTED_APPS = "island_live_updates_selected_apps"
        const val KEY_ISLAND_NOTIF_QUEUE = "island_notif_queue"
        const val KEY_ISLAND_SECONDARY_BUBBLE_SIDE = "island_secondary_bubble_side"
        const val KEY_ISLAND_SECONDARY_BUBBLE_SPLIT = "island_secondary_bubble_split"
        const val KEY_ISLAND_LIVE_ORDER = "island_live_order"
        const val ISLAND_LIVE_ORDER_RECENT = "recent"
        const val ISLAND_LIVE_ORDER_PRIORITY = "priority"
        const val KEY_ISLAND_NOTIF_SKIP_SILENT = "island_notif_skip_silent"
        const val KEY_ISLAND_NOTIF_SHOW_TIME = "island_notif_show_time"
        const val KEY_ISLAND_NOTIF_FOLLOW_DND = "island_notif_follow_dnd"
        const val KEY_ISLAND_NOTIF_FILTER_APPS = "island_notif_filter_apps"
        const val KEY_ISLAND_NOTIF_FILTER_APPS_LIST = "island_notif_filter_apps_list"
        const val KEY_ISLAND_NOTIF_FILTER_MODE = "island_notif_filter_mode"
        const val ISLAND_NOTIF_FILTER_MODE_INCLUDE = "include"
        const val ISLAND_NOTIF_FILTER_MODE_SKIP = "skip"
        const val KEY_ISLAND_NOTIF_FILTER_CATEGORIES = "island_notif_filter_categories"
        const val KEY_ISLAND_NOTIF_EXPAND_APPS_LIST = "island_notif_expand_apps_list"
        const val KEY_ISLAND_NOTIF_SKIP_CHAT_PICTURE_APPS_LIST = "island_notif_skip_chat_picture_apps_list"
        const val KEY_ISLAND_SHOW_NOTIFICATIONS = "island_show_notifications"
        const val KEY_ISLAND_NOTIF_HUB = "island_notif_hub"
        const val KEY_ISLAND_NOTIF_HUB_ICONS = "island_notif_hub_icons"
        const val KEY_ISLAND_NOTIF_HUB_CHAT_PICTURES = "island_notif_hub_chat_pictures"
        const val KEY_ISLAND_NOTIF_HUB_ORDER = "island_notif_hub_order"
        const val KEY_ISLAND_NOTIF_HUB_OVERFLOW = "island_notif_hub_overflow"
        const val KEY_ISLAND_NOTIF_HUB_SILENT = "island_notif_hub_silent"
        const val KEY_ISLAND_NOTIF_HUB_GROUP = "island_notif_hub_group"
        const val KEY_ISLAND_NOTIF_SUMMARIES = "island_notif_summaries"
        const val KEY_ISLAND_NOTIF_TAP_TO_EXPAND = "island_notif_tap_to_expand"
        const val KEY_ISLAND_NOTIF_BUBBLE = "island_notif_bubble"
        const val KEY_ISLAND_NOTIF_BUBBLE_GESTURE = "island_notif_bubble_gesture"
        const val ISLAND_NOTIF_BUBBLE_NEVER = "never"
        const val ISLAND_NOTIF_BUBBLE_LONG_PRESS = "long_press"
        const val ISLAND_NOTIF_BUBBLE_TAP = "tap"
        const val KEY_ISLAND_NOTIF_DISMISSAL_UNDO = "island_notif_dismissal_undo"
        const val KEY_ISLAND_NOTIF_DISMISS_ELASTICITY = "island_notif_dismiss_elasticity"
        const val KEY_ISLAND_NOTIF_PREVIEW_LINES = "island_notif_preview_lines"
        const val KEY_ISLAND_NOTIF_FORCE_DISMISS_ON_OPEN = "island_notif_force_dismiss_on_open"
        const val ISLAND_NOTIF_HUB_ORDER_DYNAMIC = "dynamic"
        const val ISLAND_NOTIF_HUB_ORDER_PRIORITY = "priority"
        const val ISLAND_NOTIF_HUB_ORDER_RECENT = "recent"
        const val KEY_ISLAND_NOTIF_TAP_TO_OPEN = "island_notif_tap_to_open"
        const val KEY_ISLAND_TAP_TO_OPEN_EXPANDED = "island_tap_to_open_expanded"
        const val KEY_ISLAND_OTP_ENABLED = "island_otp_enabled"
        const val KEY_ISLAND_OTP_TAP_TO_COPY = "island_otp_tap_to_copy"
        const val KEY_ISLAND_OTP_DISMISS_AFTER_COPY = "island_otp_dismiss_after_copy"
        const val KEY_ISLAND_OTP_BYPASS_FILTER = "island_otp_bypass_filter"
        const val KEY_ISLAND_OTP_TIMEOUT_MS = "island_otp_timeout_ms"
        const val KEY_ISLAND_BORDER_OUTLINE_ENABLED = "island_border_outline_enabled"
        const val KEY_ISLAND_BORDER_OUTLINE_COLOR = "island_border_outline_color"
        const val KEY_ISLAND_BORDER_OUTLINE_DYNAMIC = "island_border_outline_dynamic"
        const val KEY_ISLAND_BORDER_OUTLINE_THICKNESS = "island_border_outline_thickness"
        const val KEY_ISLAND_BORDER_OUTLINE_HIDE_EXPANDED = "island_border_outline_hide_expanded"
        const val KEY_ISLAND_SHADOW = "island_shadow"
        const val KEY_ISLAND_SHADOW_BLUR = "island_shadow_blur"
        const val KEY_ISLAND_SHADOW_SPREAD = "island_shadow_spread"
        const val KEY_ISLAND_SHADOW_OFFSET_Y = "island_shadow_offset_y"
        const val KEY_ISLAND_SHADOW_OPACITY = "island_shadow_opacity"
        const val KEY_ISLAND_SHADOW_DYNAMIC = "island_shadow_dynamic"
        const val KEY_ISLAND_SHADOW_WHEN = "island_shadow_when"
        const val KEY_ISLAND_SHADOW_INVERT_DARK = "island_shadow_invert_dark"
        const val ISLAND_SHADOW_WHEN_ALWAYS = "always"
        const val ISLAND_SHADOW_WHEN_COMPACT = "compact"
        const val ISLAND_SHADOW_WHEN_EXPANDED = "expanded"
        const val KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION = "island_pulse_shadow_on_notification"
        const val KEY_ISLAND_PULSE_SHADOW_BLUR = "island_pulse_shadow_blur"
        const val KEY_ISLAND_PULSE_SHADOW_SPREAD_DP = "island_pulse_shadow_spread_dp"
        const val KEY_ISLAND_PULSE_SHADOW_OFFSET_Y = "island_pulse_shadow_offset_y"
        const val KEY_ISLAND_PULSE_SHADOW_OPACITY = "island_pulse_shadow_opacity"
        const val KEY_ISLAND_PULSE_SHADOW_DURATION_MS = "island_pulse_shadow_duration_ms"
        const val ISLAND_BORDER_OUTLINE_DEFAULT_COLOR = "#202020"

        const val KEY_STATUS_GLANCE_CALENDAR_TIMEFRAME = "status_glance_calendar_timeframe"
        const val KEY_ISLAND_CALENDAR_PRIORITY_MINUTES = "island_calendar_priority_minutes"
        const val KEY_STATUS_GLANCE_CALENDAR_SELECTED_CALENDARS = "status_glance_calendar_selected_calendars"
        const val KEY_STATUS_GLANCE_CALENDAR_SHOW_ALL_DAY = "status_glance_calendar_show_all_day"
    }

    fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    // General Getters

    fun getBoolean(
        key: String,
        default: Boolean = false,
    ): Boolean = prefs.getBoolean(key, default)

    fun getString(
        key: String,
        default: String? = null,
    ): String? = prefs.getString(key, default)

    fun getInt(
        key: String,
        default: Int = 0,
    ): Int = prefs.getInt(key, default)

    fun getFloat(
        key: String,
        default: Float = 0f,
    ): Float =
        try {
            prefs.getFloat(key, default)
        } catch (e: ClassCastException) {
            try {
                // Migrate from Int to Float if necessary
                val intValue = prefs.getInt(key, default.toInt())
                val floatValue = intValue.toFloat()
                putFloat(key, floatValue)
                floatValue
            } catch (e2: Exception) {
                default
            }
        }

    fun getLong(
        key: String,
        default: Long = 0L,
    ): Long = prefs.getLong(key, default)

    // General Setters

    fun contains(key: String): Boolean = prefs.contains(key)

    fun putBoolean(
        key: String,
        value: Boolean,
    ) = prefs.edit().putBoolean(key, value).apply()

    fun putString(
        key: String,
        value: String?,
    ) = prefs.edit().putString(key, value).apply()

    fun putInt(
        key: String,
        value: Int,
    ) = prefs.edit().putInt(key, value).apply()

    fun putFloat(
        key: String,
        value: Float,
    ) = prefs.edit().putFloat(key, value).apply()

    fun putLong(
        key: String,
        value: Long,
    ) = prefs.edit().putLong(key, value).apply()

    fun remove(key: String) = prefs.edit().remove(key).apply()

    // App Selection Helper Generic
    private fun loadAppSelection(key: String): List<AppSelection> {
        val json = prefs.getString(key, null)
        return if (json != null) {
            try {
                gson.fromJson(json, Array<AppSelection>::class.java).toList()
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    private fun saveAppSelection(
        key: String,
        apps: List<AppSelection>,
    ) {
        val json = gson.toJson(apps)
        putString(key, json)
    }

    fun loadFreezeSelectedApps() = loadAppSelection(KEY_FREEZE_SELECTED_APPS)

    private fun updateAppSelection(
        key: String,
        packageName: String,
        enabled: Boolean,
    ) {
        val current = loadAppSelection(key).toMutableList()
        val index = current.indexOfFirst { it.packageName == packageName }
        if (index != -1) {
            current[index] = current[index].copy(isEnabled = enabled)
        } else {
            current.add(AppSelection(packageName, enabled))
        }


        if (key == KEY_FREEZE_SELECTED_APPS) {
            saveAppSelection(key, current.filter { it.isEnabled })
        } else {
            saveAppSelection(key, current)
        }
    }

    fun isBatteryShowPercentageEnabled(): Boolean = getBoolean(KEY_BATTERY_SHOW_PERCENTAGE, false)

    fun isBatterySeparateChannelsEnabled(): Boolean = getBoolean(KEY_BATTERY_SEPARATE_CHANNELS, false)

    fun isBluetoothDevicesEnabled(): Boolean = getBoolean(KEY_SHOW_BLUETOOTH_DEVICES, false)

    fun getBatteryWidgetMaxDevices(): Int = getInt(KEY_BATTERY_WIDGET_MAX_DEVICES, 8)

    fun getIslandHideIcons(): Set<String> =
        getString(KEY_ISLAND_HIDE_ICONS, "")?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()

    fun setIslandHideIcons(icons: Set<String>) = putString(KEY_ISLAND_HIDE_ICONS, icons.joinToString(","))

    fun getDisplayProfileId(): String {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return "default"
        val size = Point()
        @Suppress("DEPRECATION")
        display.getRealSize(size)
        if (size.x <= 0 || size.y <= 0) return "default"
        return "${minOf(size.x, size.y)}x${maxOf(size.x, size.y)}"
    }

    fun isFoldableDevice(): Boolean =
        context.packageManager.hasSystemFeature("android.hardware.sensor.hinge_angle") ||
            context.packageManager.hasSystemFeature("com.google.pixel.camera.concurrent_foldable_dual_front")

    private fun orientationKey(baseKey: String): String {
        val orientation = if (context.resources.configuration.orientation ==
            Configuration.ORIENTATION_LANDSCAPE) "landscape" else "portrait"
        return "$baseKey@${getDisplayProfileId()}@$orientation"
    }

    private fun getCameraPlacementFloat(baseKey: String, default: Float, useOrientation: Boolean): Float {
        val orientationKey = orientationKey(baseKey)
        val displayKey = "$baseKey@${getDisplayProfileId()}"
        return when {
            useOrientation && contains(orientationKey) -> getFloat(orientationKey, default)
            contains(displayKey) -> getFloat(displayKey, default)
            else -> getFloat(baseKey, default)
        }
    }

    private fun setCameraPlacementFloat(baseKey: String, value: Float, useOrientation: Boolean) {
        if (useOrientation) putFloat(orientationKey(baseKey), value)
        else putFloat("$baseKey@${getDisplayProfileId()}", value)
    }

    private fun getCameraPlacementString(baseKey: String, default: String, useOrientation: Boolean): String {
        val displayKey = "$baseKey@${getDisplayProfileId()}"
        return when {
            useOrientation && contains(orientationKey(baseKey)) -> getString(orientationKey(baseKey), default)
            contains(displayKey) -> getString(displayKey, default)
            else -> getString(baseKey, default)
        } ?: default
    }

    private fun setCameraPlacementString(baseKey: String, value: String, useOrientation: Boolean) {
        if (useOrientation) putString(orientationKey(baseKey), value)
        else putString("$baseKey@${getDisplayProfileId()}", value)
    }

    private fun displayKey(baseKey: String): String = "$baseKey@${getDisplayProfileId()}"

    private fun getDisplayFloat(baseKey: String, default: Float): Float =
        displayKey(baseKey).let { if (contains(it)) getFloat(it, default) else getFloat(baseKey, default) }

    private fun putDisplayFloat(baseKey: String, value: Float) = putFloat(displayKey(baseKey), value)

    private fun getDisplayInt(baseKey: String, default: Int): Int =
        displayKey(baseKey).let { if (contains(it)) getInt(it, default) else getInt(baseKey, default) }

    private fun putDisplayInt(baseKey: String, value: Int) = putInt(displayKey(baseKey), value)

    private fun getDisplayBoolean(baseKey: String, default: Boolean): Boolean =
        displayKey(baseKey).let { if (contains(it)) getBoolean(it, default) else getBoolean(baseKey, default) }

    private fun putDisplayBoolean(baseKey: String, value: Boolean) = putBoolean(displayKey(baseKey), value)

    private fun getCameraHidden(baseKey: String, default: Boolean): Boolean =
        getBoolean("$baseKey@${getDisplayProfileId()}", getBoolean(baseKey, default))

    private fun setCameraHidden(baseKey: String, hidden: Boolean) =
        putBoolean("$baseKey@${getDisplayProfileId()}", hidden)

    fun isIslandOrientationProfilesEnabled(): Boolean = getBoolean(KEY_ISLAND_ORIENTATION_PROFILES, false)
    fun setIslandOrientationProfilesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_ORIENTATION_PROFILES, enabled)
    fun isIslandHiddenInCurrentOrientation(): Boolean =
        if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
            getCameraHidden(KEY_ISLAND_HIDE_LANDSCAPE, !isIslandKeepOnLandscapeEnabled())
        else getCameraHidden(KEY_ISLAND_HIDE_PORTRAIT, false)
    fun setIslandHiddenInCurrentOrientation(hidden: Boolean) =
        setCameraHidden(if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
            KEY_ISLAND_HIDE_LANDSCAPE else KEY_ISLAND_HIDE_PORTRAIT, hidden)

    fun isDuoEnabled(): Boolean = IslandHost.current.hasOverlay && isDuoAvailable() && getBoolean(KEY_DUO_ENABLED, false)
    fun setDuoEnabled(enabled: Boolean) {
        if (enabled && !IslandHost.current.isEssentials) putBoolean(KEY_SHOW_DUO, true)
        putBoolean(KEY_DUO_ENABLED, enabled)
    }
    fun isDuoAvailable(): Boolean = IslandHost.current.isEssentials || getBoolean(KEY_SHOW_DUO, false)
    fun isDuoIslandCombinedSetting(): Boolean = getBoolean(KEY_DUO_ISLAND_COMBINED, false)
    fun isDuoHideOnShadeEnabled(): Boolean = getBoolean(KEY_DUO_HIDE_ON_SHADE, false)
    fun isDuoShowWhenIslandDismissedEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_WHEN_ISLAND_DISMISSED, false)
    fun isDuoOnlyWhenIslandDismissed(): Boolean =
        isDuoEnabled() && isDuoShowWhenIslandDismissedEnabled() &&
            isIslandEnabled() && isIslandDismissibleEnabled() &&
            !isDuoIslandCombinedSetting()
    fun isDuoKeepInFullscreenEnabled(): Boolean = getBoolean(KEY_DUO_KEEP_IN_FULLSCREEN, false)
    fun isDuoDisableInteractionsInFullscreenEnabled(): Boolean = getBoolean(KEY_DUO_DISABLE_INTERACTIONS_IN_FULLSCREEN, false)
    fun getDuoIslandCombinedMode(): String =
        if (getString(KEY_DUO_ISLAND_COMBINED_MODE, null) == DUO_ISLAND_COMBINED_MODE_DYNAMIC) DUO_ISLAND_COMBINED_MODE_DYNAMIC else DUO_ISLAND_COMBINED_MODE_SINGLE
    fun setDuoIslandCombinedMode(mode: String) = putString(KEY_DUO_ISLAND_COMBINED_MODE, mode)
    fun isDuoIslandCombined(): Boolean = isDuoIslandCombinedSetting() && isDuoEnabled() && isIslandEnabled()
    fun isDuoTapForBriefEnabled(): Boolean = getBoolean(KEY_DUO_TAP_FOR_BRIEF, false)
    fun isDuoTapForBriefActive(): Boolean = isDuoTapForBriefEnabled() && isDuoIslandCombined() && isIslandBriefEnabled()
    fun isDuoAutoDetectEnabled(): Boolean = getDisplayBoolean(KEY_DUO_USE_AUTO_DETECT, true)
    fun setDuoAutoDetectEnabled(enabled: Boolean) = putDisplayBoolean(KEY_DUO_USE_AUTO_DETECT, enabled)
    fun isDuoOrientationProfilesEnabled(): Boolean = getBoolean(KEY_DUO_ORIENTATION_PROFILES, false)
    fun isDuoHiddenInCurrentOrientation(): Boolean =
        if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
            getCameraHidden(KEY_DUO_HIDE_LANDSCAPE, false)
        else getCameraHidden(KEY_DUO_HIDE_PORTRAIT, false)
    fun setDuoHiddenInCurrentOrientation(hidden: Boolean) =
        setCameraHidden(if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
            KEY_DUO_HIDE_LANDSCAPE else KEY_DUO_HIDE_PORTRAIT, hidden)
    private fun getDuoPlacementFloat(baseKey: String, default: Float): Float =
        getCameraPlacementFloat(baseKey, default, isDuoOrientationProfilesEnabled())
    private fun setDuoPlacementFloat(baseKey: String, value: Float) {
        setCameraPlacementFloat(baseKey, value, isDuoOrientationProfilesEnabled())
    }
    fun getDuoCameraOffsetX(): Float = getDuoPlacementFloat(KEY_DUO_CAMERA_OFFSET_X, 50f)
    fun setDuoCameraOffsetX(value: Float) = setDuoPlacementFloat(KEY_DUO_CAMERA_OFFSET_X, value)
    fun getDuoCameraOffsetY(): Float = getDuoPlacementFloat(KEY_DUO_CAMERA_OFFSET_Y, 3f)
    fun setDuoCameraOffsetY(value: Float) = setDuoPlacementFloat(KEY_DUO_CAMERA_OFFSET_Y, value)
    fun getDuoCameraSize(): Float = getDuoPlacementFloat(KEY_DUO_CAMERA_SIZE, 1.0f)
    fun setDuoCameraSize(value: Float) = setDuoPlacementFloat(KEY_DUO_CAMERA_SIZE, value)
    fun getDuoArcThickness(): Float = getFloat(KEY_DUO_ARC_THICKNESS, 4f)
    fun setDuoArcThickness(value: Float) = putFloat(KEY_DUO_ARC_THICKNESS, value)
    fun getDuoDotSize(): Float = getFloat(KEY_DUO_DOT_SIZE, 4f)
    fun setDuoDotSize(value: Float) = putFloat(KEY_DUO_DOT_SIZE, value)
    fun getDuoRingRadius(): Float = getFloat(KEY_DUO_RING_RADIUS, 1.0f)
    fun setDuoRingRadius(value: Float) = putFloat(KEY_DUO_RING_RADIUS, value)
    fun getDuoTimeTextScale(): Float = getFloat(KEY_DUO_TIME_TEXT_SCALE, 1.0f)
    fun setDuoTimeTextScale(value: Float) = putFloat(KEY_DUO_TIME_TEXT_SCALE, value)
    fun isDuoShowBatteryEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_BATTERY, true)
    fun isDuoShowBatteryPercentageEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_BATTERY_PERCENTAGE, false)
    fun isDuoBatteryPercentageOnlyColoredEnabled(): Boolean = getBoolean(KEY_DUO_BATTERY_PERCENTAGE_ONLY_COLORED, false)
    fun isDuoBatteryChargingAnimationLoopEnabled(): Boolean = getBoolean(KEY_DUO_BATTERY_CHARGING_ANIMATION_LOOP, false)
    fun isDuoShowNetworksEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_NETWORKS, true)
    fun isDuoDifferentiateWifiEnabled(): Boolean = getBoolean(KEY_DUO_DIFFERENTIATE_WIFI, true)
    fun isDuoShowTimeEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_TIME, false)
    fun isDuoHideTimeOnLauncherEnabled(): Boolean = getBoolean(KEY_DUO_HIDE_TIME_ON_LAUNCHER, false)
    fun isDuoShowMediaEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_MEDIA, true)
    fun isDuoRotateAlbumArtEnabled(): Boolean = getBoolean(KEY_DUO_ROTATE_ALBUM_ART, false)
    fun isDuoShowProgressEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_PROGRESS, true)
    fun isDuoShowFlashlightEnabled(): Boolean = getBoolean(KEY_DUO_SHOW_FLASHLIGHT, true)
    fun isDuoHideWhenLockedEnabled(): Boolean = getBoolean(KEY_DUO_HIDE_WHEN_LOCKED, false)
    fun isDuoHideWhenScreenOffEnabled(): Boolean = getBoolean(KEY_DUO_HIDE_WHEN_SCREEN_OFF, true)
    fun isDuoHideWhenScreenOffOnlyIdleEnabled(): Boolean = getBoolean(KEY_DUO_HIDE_WHEN_SCREEN_OFF_ONLY_IDLE, false)
    fun isDuoShadowEnabled(): Boolean = getBoolean(KEY_DUO_SHADOW, false)
    fun isDuoOutlineEnabled(): Boolean = getBoolean(KEY_DUO_OUTLINE_ENABLED, false)
    fun getDuoOutlineThickness(): Float = getFloat(KEY_DUO_OUTLINE_THICKNESS, 1.5f)
    fun setDuoOutlineThickness(value: Float) = putFloat(KEY_DUO_OUTLINE_THICKNESS, value)
    fun getDuoTheme(): String = getString(KEY_DUO_THEME, null) ?: DUO_THEME_AUTO

    fun setDuoTheme(theme: String) = putString(KEY_DUO_THEME, theme)

    fun getDuoOutlineColorMode(): Int = getInt(KEY_DUO_OUTLINE_COLOR_MODE, DUO_OUTLINE_AUTO)
    fun setDuoOutlineColorMode(value: Int) = putInt(KEY_DUO_OUTLINE_COLOR_MODE, value)
    fun getDuoOutlineOpacity(): Float = getFloat(KEY_DUO_OUTLINE_OPACITY, 0.8f)
    fun setDuoOutlineOpacity(value: Float) = putFloat(KEY_DUO_OUTLINE_OPACITY, value)
    fun isDuoUseMaterialYouEnabled(): Boolean = getBoolean(KEY_DUO_USE_MATERIAL_YOU, true)
    fun isDuoMatchIslandColorsEnabled(): Boolean = getBoolean(KEY_DUO_MATCH_ISLAND_COLORS, false)
    fun isDuoMatchOutlineColorsEnabled(): Boolean = getBoolean(KEY_DUO_MATCH_OUTLINE_COLORS, true)
    fun isDuoAdaptiveContrastEnabled(): Boolean = getBoolean(KEY_DUO_ADAPTIVE_CONTRAST, false)
    fun getDuoCustomColor(): String = getString(KEY_DUO_CUSTOM_COLOR, "#FFFFFF") ?: "#FFFFFF"
    fun setDuoCustomColor(colorHex: String) = putString(KEY_DUO_CUSTOM_COLOR, colorHex)
    fun getDuoSlideMode(): String = getString(KEY_DUO_SLIDE_MODE, "none") ?: "none"
    fun setDuoSlideMode(mode: String) = putString(KEY_DUO_SLIDE_MODE, mode)
    fun isDuoSlideTrackEnabled(): Boolean = getBoolean(KEY_DUO_SLIDE_TRACK, false)
    fun isDuoSlideInvertDirectionEnabled(): Boolean = getBoolean(KEY_DUO_SLIDE_INVERT_DIRECTION, false)

    fun isDuoBatteryChargingColorEnabled(): Boolean = getBoolean(KEY_DUO_BATTERY_CHARGING_COLOR_ENABLED, true)
    fun setDuoBatteryChargingColorEnabled(enabled: Boolean) = putBoolean(KEY_DUO_BATTERY_CHARGING_COLOR_ENABLED, enabled)
    fun getDuoBatteryChargingColor(): String = getString(KEY_DUO_BATTERY_CHARGING_COLOR, "auto") ?: "auto"
    fun setDuoBatteryChargingColor(colorHex: String) = putString(KEY_DUO_BATTERY_CHARGING_COLOR, colorHex)
    fun isDuoBatteryPowerSaveColorEnabled(): Boolean = getBoolean(KEY_DUO_BATTERY_POWER_SAVE_COLOR_ENABLED, true)
    fun setDuoBatteryPowerSaveColorEnabled(enabled: Boolean) = putBoolean(KEY_DUO_BATTERY_POWER_SAVE_COLOR_ENABLED, enabled)
    fun getDuoBatteryPowerSaveColor(): String = getString(KEY_DUO_BATTERY_POWER_SAVE_COLOR, "#FF9800") ?: "#FF9800"
    fun setDuoBatteryPowerSaveColor(colorHex: String) = putString(KEY_DUO_BATTERY_POWER_SAVE_COLOR, colorHex)
    fun isDuoBatteryLowColorEnabled(): Boolean = getBoolean(KEY_DUO_BATTERY_LOW_COLOR_ENABLED, true)
    fun setDuoBatteryLowColorEnabled(enabled: Boolean) = putBoolean(KEY_DUO_BATTERY_LOW_COLOR_ENABLED, enabled)
    fun getDuoBatteryLowColor(): String = getString(KEY_DUO_BATTERY_LOW_COLOR, "#FFEB3B") ?: "#FFEB3B"
    fun setDuoBatteryLowColor(colorHex: String) = putString(KEY_DUO_BATTERY_LOW_COLOR, colorHex)
    fun isIslandBatteryIdleColorEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_IDLE_COLOR_ENABLED, false)
    fun setIslandBatteryIdleColorEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_IDLE_COLOR_ENABLED, enabled)

    fun getIslandBatteryIdleColor(): String = getString(KEY_ISLAND_BATTERY_IDLE_COLOR, "#FFFFFF") ?: "#FFFFFF"
    fun setIslandBatteryIdleColor(colorHex: String) = putString(KEY_ISLAND_BATTERY_IDLE_COLOR, colorHex)

    fun isDuoBatteryCriticalColorEnabled(): Boolean = getBoolean(KEY_DUO_BATTERY_CRITICAL_COLOR_ENABLED, true)
    fun setDuoBatteryCriticalColorEnabled(enabled: Boolean) = putBoolean(KEY_DUO_BATTERY_CRITICAL_COLOR_ENABLED, enabled)
    fun getDuoBatteryCriticalColor(): String = getString(KEY_DUO_BATTERY_CRITICAL_COLOR, "#F44336") ?: "#F44336"
    fun setDuoBatteryCriticalColor(colorHex: String) = putString(KEY_DUO_BATTERY_CRITICAL_COLOR, colorHex)
    fun getDuoBatteryLowLevel(): Int = getInt(KEY_DUO_BATTERY_LOW_LEVEL, DuoBatteryLevels.DEFAULT_LOW)
    fun getDuoBatteryCriticalLevel(): Int = getInt(KEY_DUO_BATTERY_CRITICAL_LEVEL, DuoBatteryLevels.DEFAULT_CRITICAL)
    fun setDuoBatteryLevels(low: Int, critical: Int) {
        putInt(KEY_DUO_BATTERY_LOW_LEVEL, low)
        putInt(KEY_DUO_BATTERY_CRITICAL_LEVEL, critical)
    }

    // Island
    fun isIslandEnabled(): Boolean = IslandHost.current.hasOverlay && getBoolean(KEY_ISLAND_ENABLED, false)
    fun setIslandEnabled(enabled: Boolean) {
        putBoolean(KEY_ISLAND_ENABLED, enabled)
        if (isIslandSuppressSystemHeadsUpEnabled()) SystemBridge.current.suppressHeadsUp(enabled)
    }

    fun isIslandAutoDetectEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_USE_AUTO_DETECT, true)
    fun setIslandAutoDetectEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_USE_AUTO_DETECT, enabled)

    fun getIslandCameraOffsetX(): Float = getCameraPlacementFloat(KEY_ISLAND_CAMERA_OFFSET_X, 50f, isIslandOrientationProfilesEnabled())
    fun setIslandCameraOffsetX(value: Float) = setCameraPlacementFloat(KEY_ISLAND_CAMERA_OFFSET_X, value, isIslandOrientationProfilesEnabled())

    fun getIslandCameraOffsetY(): Float = getCameraPlacementFloat(KEY_ISLAND_CAMERA_OFFSET_Y, 3f, isIslandOrientationProfilesEnabled())
    fun setIslandCameraOffsetY(value: Float) = setCameraPlacementFloat(KEY_ISLAND_CAMERA_OFFSET_Y, value, isIslandOrientationProfilesEnabled())

    fun getIslandCameraSize(): Float = getCameraPlacementFloat(KEY_ISLAND_CAMERA_SIZE, 1.0f, isIslandOrientationProfilesEnabled())
    fun setIslandCameraSize(value: Float) = setCameraPlacementFloat(KEY_ISLAND_CAMERA_SIZE, value, isIslandOrientationProfilesEnabled())

    fun getIslandMaxWidth(): Float = getDisplayFloat(KEY_ISLAND_MAX_WIDTH, 360f)
    fun setIslandMaxWidth(value: Float) = putDisplayFloat(KEY_ISLAND_MAX_WIDTH, value)

    // 0 means auto, following the max width
    fun getIslandPeekWidth(): Float = getDisplayFloat(KEY_ISLAND_PEEK_WIDTH, 0f)
    fun setIslandPeekWidth(value: Float) = putDisplayFloat(KEY_ISLAND_PEEK_WIDTH, value)

    fun getIslandCutoutGap(): Float = getDisplayFloat(KEY_ISLAND_CUTOUT_GAP, 6f)
    fun setIslandCutoutGap(value: Float) = putDisplayFloat(KEY_ISLAND_CUTOUT_GAP, value)
    fun isIslandCameraGapEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_CAMERA_GAP_ENABLED, true)
    fun setIslandCameraGapEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_CAMERA_GAP_ENABLED, enabled)
    fun getIslandPaddingAround(): Float = getDisplayFloat(KEY_ISLAND_PADDING_AROUND, 6f)
    fun setIslandPaddingAround(value: Float) = putDisplayFloat(KEY_ISLAND_PADDING_AROUND, value)

    fun isIslandSuppressSystemHeadsUpEnabled(): Boolean = getBoolean(KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP, false)
    fun setIslandSuppressSystemHeadsUpEnabled(enabled: Boolean) {
        putBoolean(KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP, enabled)
        SystemBridge.current.suppressHeadsUp(enabled && isIslandEnabled())
    }

    fun isIslandHideWhenScreenOffEnabled(): Boolean = getBoolean(KEY_ISLAND_HIDE_WHEN_SCREEN_OFF, true)
    fun setIslandHideWhenScreenOffEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_HIDE_WHEN_SCREEN_OFF, enabled)

    fun getIslandLauncherMode(entryId: String): String {
        getString(KEY_ISLAND_LAUNCHER_MODE_PREFIX + entryId)?.let { return it }
        val legacyKey =
            when (entryId) {
                "time", "battery" -> KEY_ISLAND_TIME_BATTERY_LAUNCHER_ONLY
                "calendar" -> KEY_ISLAND_CALENDAR_LAUNCHER_ONLY
                "alarm" -> KEY_ISLAND_ALARM_LAUNCHER_ONLY
                else -> null
            }
        val legacyOnly =
            if (legacyKey != null) {
                getBoolean(legacyKey, false)
            } else {
                IslandPriorityEntries.isProvider(entryId) &&
                    IslandPriorityEntries.providerPackage(entryId) in ProviderTrustStore(this).launcherOnly()
            }
        return if (legacyOnly) ISLAND_LAUNCHER_ONLY else ISLAND_LAUNCHER_DEFAULT
    }

    fun setIslandLauncherMode(
        entryId: String,
        mode: String,
    ) = putString(KEY_ISLAND_LAUNCHER_MODE_PREFIX + entryId, mode)

    fun getIslandLockMode(entryId: String): String {
        getString(KEY_ISLAND_LOCK_MODE_PREFIX + entryId)?.let { return it }
        val hiddenWhileLocked =
            when (entryId) {
                "time" -> getBoolean(KEY_ISLAND_TIME_HIDE_LOCKED, false)
                "battery" -> getBoolean(KEY_ISLAND_BATTERY_HIDE_LOCKED, false)
                "calendar" -> getBoolean(KEY_ISLAND_CALENDAR_HIDE_LOCKED, false)
                "notifications" -> getBoolean(KEY_ISLAND_NOTIF_DISABLE_LOCKED, true)
                else ->
                    IslandPriorityEntries.isProvider(entryId) &&
                        IslandPriorityEntries.providerPackage(entryId) in ProviderTrustStore(this).hideWhenLocked()
            }
        return if (hiddenWhileLocked) ISLAND_LOCK_UNLOCKED else ISLAND_LOCK_ALWAYS
    }

    fun setIslandLockMode(
        entryId: String,
        mode: String,
    ) = putString(KEY_ISLAND_LOCK_MODE_PREFIX + entryId, mode)

    fun getIslandRotationMode(entryId: String): String =
        getString(KEY_ISLAND_ROTATION_MODE_PREFIX + entryId) ?: ISLAND_ROTATION_DEFAULT

    fun setIslandRotationMode(
        entryId: String,
        mode: String,
    ) = putString(KEY_ISLAND_ROTATION_MODE_PREFIX + entryId, mode)

    fun getIslandChipOverride(entryId: String): Boolean? =
        if (contains(KEY_ISLAND_CHIP_PREFIX + entryId)) getBoolean(KEY_ISLAND_CHIP_PREFIX + entryId, false) else null

    fun isIslandShowInBubble(source: String): Boolean = getBoolean(KEY_ISLAND_BUBBLE_PREFIX + source, false)
    fun setIslandShowInBubble(source: String, enabled: Boolean) = putBoolean(KEY_ISLAND_BUBBLE_PREFIX + source, enabled)

    fun isIslandSwipeSwitchBubblesEnabled(): Boolean = getBoolean(KEY_ISLAND_SWIPE_SWITCH_BUBBLES, true)
    fun setIslandSwipeSwitchBubblesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SWIPE_SWITCH_BUBBLES, enabled)

    fun isIslandBriefOnly(entryId: String): Boolean = getBoolean(KEY_ISLAND_BRIEF_ONLY_PREFIX + entryId, false)
    fun setIslandBriefOnly(entryId: String, enabled: Boolean) = putBoolean(KEY_ISLAND_BRIEF_ONLY_PREFIX + entryId, enabled)

    fun setIslandChip(
        entryId: String,
        chip: Boolean,
    ) = putBoolean(KEY_ISLAND_CHIP_PREFIX + entryId, chip)

    fun getIslandShowWhen(): String =
        getString(KEY_ISLAND_SHOW_WHEN, null)
            ?: if (isIslandHideWhenScreenOffEnabled()) ISLAND_SHOW_WHEN_UNLOCKED else ISLAND_SHOW_WHEN_ALWAYS
    fun setIslandShowWhen(value: String) = putString(KEY_ISLAND_SHOW_WHEN, value)

    fun getIslandDismissDirection(): String =
        getString(KEY_ISLAND_DISMISS_DIRECTION, ISLAND_DISMISS_HORIZONTAL) ?: ISLAND_DISMISS_HORIZONTAL

    fun setIslandDismissDirection(value: String) = putString(KEY_ISLAND_DISMISS_DIRECTION, value)

    fun getIslandTimeoutMs(): Long = getLong(KEY_ISLAND_TIMEOUT_MS, 4500L)
    fun setIslandTimeoutMs(value: Long) = putLong(KEY_ISLAND_TIMEOUT_MS, value)

    fun isIslandTimeoutAfterMarqueeEnabled(): Boolean = getBoolean(KEY_ISLAND_TIMEOUT_AFTER_MARQUEE, false)

    fun setIslandTimeoutAfterMarqueeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_TIMEOUT_AFTER_MARQUEE, enabled)

    fun isIslandBorderOutlineEnabled(): Boolean = getBoolean(KEY_ISLAND_BORDER_OUTLINE_ENABLED, false)
    fun setIslandBorderOutlineEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BORDER_OUTLINE_ENABLED, enabled)

    fun getIslandBorderOutlineColor(): String =
        getString(KEY_ISLAND_BORDER_OUTLINE_COLOR, ISLAND_BORDER_OUTLINE_DEFAULT_COLOR) ?: ISLAND_BORDER_OUTLINE_DEFAULT_COLOR
    fun setIslandBorderOutlineColor(colorHex: String) = putString(KEY_ISLAND_BORDER_OUTLINE_COLOR, colorHex)

    fun isIslandBorderOutlineDynamicEnabled(): Boolean = getBoolean(KEY_ISLAND_BORDER_OUTLINE_DYNAMIC, false)
    fun setIslandBorderOutlineDynamicEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BORDER_OUTLINE_DYNAMIC, enabled)

    fun isIslandBorderOutlineHiddenWhenExpanded(): Boolean = getBoolean(KEY_ISLAND_BORDER_OUTLINE_HIDE_EXPANDED, false)
    fun setIslandBorderOutlineHiddenWhenExpanded(hidden: Boolean) = putBoolean(KEY_ISLAND_BORDER_OUTLINE_HIDE_EXPANDED, hidden)

    fun getIslandBorderOutlineThickness(): Float = getDisplayFloat(KEY_ISLAND_BORDER_OUTLINE_THICKNESS, 1f)
    fun setIslandBorderOutlineThickness(value: Float) = putDisplayFloat(KEY_ISLAND_BORDER_OUTLINE_THICKNESS, value)

    fun isIslandShadowEnabled(): Boolean = getBoolean(KEY_ISLAND_SHADOW, false)
    fun setIslandShadowEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHADOW, enabled)

    fun getIslandShadowBlur(): Float = getFloat(KEY_ISLAND_SHADOW_BLUR, 16f)
    fun setIslandShadowBlur(value: Float) = putFloat(KEY_ISLAND_SHADOW_BLUR, value)

    fun getIslandShadowSpread(): Float = getFloat(KEY_ISLAND_SHADOW_SPREAD, 0f)
    fun setIslandShadowSpread(value: Float) = putFloat(KEY_ISLAND_SHADOW_SPREAD, value)

    fun getIslandShadowOffsetY(): Float = getFloat(KEY_ISLAND_SHADOW_OFFSET_Y, 4f)
    fun setIslandShadowOffsetY(value: Float) = putFloat(KEY_ISLAND_SHADOW_OFFSET_Y, value)

    fun getIslandShadowOpacity(): Float = getFloat(KEY_ISLAND_SHADOW_OPACITY, 0.5f)
    fun setIslandShadowOpacity(value: Float) = putFloat(KEY_ISLAND_SHADOW_OPACITY, value)

    fun getIslandShadowWhen(): String =
        when (val stored = getString(KEY_ISLAND_SHADOW_WHEN, null)) {
            ISLAND_SHADOW_WHEN_COMPACT, ISLAND_SHADOW_WHEN_EXPANDED -> stored
            else -> ISLAND_SHADOW_WHEN_ALWAYS
        }
    fun setIslandShadowWhen(value: String) = putString(KEY_ISLAND_SHADOW_WHEN, value)

    fun isIslandShadowInvertDarkEnabled(): Boolean = getBoolean(KEY_ISLAND_SHADOW_INVERT_DARK, false)
    fun setIslandShadowInvertDarkEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHADOW_INVERT_DARK, enabled)

    fun isIslandShadowDynamicEnabled(): Boolean = getBoolean(KEY_ISLAND_SHADOW_DYNAMIC, false)
    fun setIslandShadowDynamicEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHADOW_DYNAMIC, enabled)

    fun isIslandPulseShadowEnabled(): Boolean = getBoolean(KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION, false)
    fun setIslandPulseShadowEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION, enabled)

    fun getIslandPulseShadowBlur(): Float = getFloat(KEY_ISLAND_PULSE_SHADOW_BLUR, 20f)
    fun setIslandPulseShadowBlur(value: Float) = putFloat(KEY_ISLAND_PULSE_SHADOW_BLUR, value)

    fun getIslandPulseShadowSpread(): Float = getFloat(KEY_ISLAND_PULSE_SHADOW_SPREAD_DP, 6f)
    fun setIslandPulseShadowSpread(value: Float) = putFloat(KEY_ISLAND_PULSE_SHADOW_SPREAD_DP, value)

    fun getIslandPulseShadowOffsetY(): Float = getFloat(KEY_ISLAND_PULSE_SHADOW_OFFSET_Y, 1f)
    fun setIslandPulseShadowOffsetY(value: Float) = putFloat(KEY_ISLAND_PULSE_SHADOW_OFFSET_Y, value)

    fun getIslandPulseShadowOpacity(): Float = getFloat(KEY_ISLAND_PULSE_SHADOW_OPACITY, 0.35f)
    fun setIslandPulseShadowOpacity(value: Float) = putFloat(KEY_ISLAND_PULSE_SHADOW_OPACITY, value)

    fun getIslandPulseShadowDurationMs(): Float = getFloat(KEY_ISLAND_PULSE_SHADOW_DURATION_MS, 1450f)
    fun setIslandPulseShadowDurationMs(value: Float) = putFloat(KEY_ISLAND_PULSE_SHADOW_DURATION_MS, value)

    fun isIslandShowGlowEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_GLOW, true)
    fun setIslandShowGlowEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_GLOW, enabled)
    fun getIslandGlowIntensity(): Float = getFloat(KEY_ISLAND_GLOW_INTENSITY, 1f)
    fun setIslandGlowIntensity(value: Float) = putFloat(KEY_ISLAND_GLOW_INTENSITY, value)
    fun getIslandGlowSize(): Float = getFloat(KEY_ISLAND_GLOW_SIZE, 1f)
    fun setIslandGlowSize(value: Float) = putFloat(KEY_ISLAND_GLOW_SIZE, value)
    fun isIslandGlowDynamicEnabled(): Boolean = getBoolean(KEY_ISLAND_GLOW_DYNAMIC, true)
    fun setIslandGlowDynamicEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_GLOW_DYNAMIC, enabled)
    fun getIslandGlowColor(): String =
        getString(KEY_ISLAND_GLOW_COLOR, ISLAND_GLOW_DEFAULT_COLOR) ?: ISLAND_GLOW_DEFAULT_COLOR
    fun setIslandGlowColor(colorHex: String) = putString(KEY_ISLAND_GLOW_COLOR, colorHex)
    fun isIslandExpandedDarkNoticeDismissed(): Boolean = getBoolean(KEY_ISLAND_EXPANDED_DARK_NOTICE_DISMISSED, false)
    fun setIslandExpandedDarkNoticeDismissed(dismissed: Boolean) = putBoolean(KEY_ISLAND_EXPANDED_DARK_NOTICE_DISMISSED, dismissed)
    fun isIslandPreferStillEnabled(): Boolean = getBoolean(KEY_ISLAND_PREFER_STILL, false)
    fun getIslandStillMode(): String = when {
        isIslandPreferStillEnabled() -> ISLAND_STILL_ALWAYS
        getBoolean(KEY_ISLAND_NEVER_STILL, false) -> ISLAND_STILL_OFF
        else -> ISLAND_STILL_AUTO
    }
    fun setIslandStillMode(mode: String) {
        putBoolean(KEY_ISLAND_PREFER_STILL, mode == ISLAND_STILL_ALWAYS)
        putBoolean(KEY_ISLAND_NEVER_STILL, mode == ISLAND_STILL_OFF)
    }
    fun isIslandStillHideMediaIconEnabled(): Boolean = getBoolean(KEY_ISLAND_STILL_HIDE_MEDIA_ICON, false)
    fun setIslandStillHideMediaIconEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STILL_HIDE_MEDIA_ICON, enabled)

    fun isIslandNotifThemedBubbleEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_THEMED_BUBBLE, false)
    fun setIslandNotifThemedBubbleEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_THEMED_BUBBLE, enabled)

    fun isIslandNotifThemedBubbleActive(): Boolean =
        isIslandNotifThemedBubbleEnabled() && getBoolean(KEY_ISLAND_THEMED_APP_ICONS, false)

    fun getIslandExpandedWidth(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_WIDTH, 360f)
    fun setIslandExpandedWidth(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_WIDTH, value)

    fun getIslandExpandedRoundness(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_ROUNDNESS, 24f)
    fun setIslandExpandedRoundness(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_ROUNDNESS, value)

    fun getIslandExpandedPadding(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_PADDING, 16f)
    fun setIslandExpandedPadding(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_PADDING, value)

    fun getIslandExpandedTopPadding(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_TOP_PADDING, 0f)
    fun setIslandExpandedTopPadding(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_TOP_PADDING, value)

    fun getIslandExpandedOffsetY(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_OFFSET_Y, 0f)
    fun setIslandExpandedOffsetY(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_OFFSET_Y, value)
    fun getIslandExpandedBottomPadding(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_BOTTOM_PADDING, 12f)
    fun setIslandExpandedBottomPadding(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_BOTTOM_PADDING, value)

    fun getIslandExpandedTimeoutMs(): Long = getLong(KEY_ISLAND_EXPANDED_TIMEOUT_MS, 0L)
    fun setIslandExpandedTimeoutMs(value: Long) = putLong(KEY_ISLAND_EXPANDED_TIMEOUT_MS, value)

    fun isIslandCatchUpEnabled(): Boolean = isIslandNotifHubEnabled() || getBoolean(KEY_ISLAND_CATCH_UP_ENABLED, true)
    fun setIslandCatchUpEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_CATCH_UP_ENABLED, enabled)

    // The stored value is kept as the hub's pin duration while the bubble itself never expires
    fun getIslandCatchUpStoredMs(): Long = getLong(KEY_ISLAND_CATCH_UP_TIMEOUT_MS, 10000L)

    fun getIslandCatchUpTimeoutMs(): Long = if (isIslandNotifHubEnabled()) 0L else getIslandCatchUpStoredMs()
    fun setIslandCatchUpTimeoutMs(value: Long) = putLong(KEY_ISLAND_CATCH_UP_TIMEOUT_MS, value)

    fun isIslandCatchUpInfinite(): Boolean = getIslandCatchUpTimeoutMs() <= 0L

    // Ignores the hub's override, for features that borrow the catch-up duration
    fun isIslandCatchUpStoredInfinite(): Boolean = getIslandCatchUpStoredMs() <= 0L

    fun isIslandShowMediaEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_MEDIA, true)
    fun setIslandShowMediaEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_MEDIA, enabled)

    fun loadIslandMediaExcludedApps() = loadAppSelection(KEY_ISLAND_MEDIA_EXCLUDED_APPS)
    fun saveIslandMediaExcludedApps(apps: List<AppSelection>) = saveAppSelection(KEY_ISLAND_MEDIA_EXCLUDED_APPS, apps)
    fun updateIslandMediaExcludedAppSelection(packageName: String, enabled: Boolean) =
        updateAppSelection(KEY_ISLAND_MEDIA_EXCLUDED_APPS, packageName, enabled)

    fun isIslandShowCalendarEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_CALENDAR, false)
    fun setIslandShowCalendarEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_CALENDAR, enabled)

    fun isIslandShowConsciousGateEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_CONSCIOUS_GATE, true)
    fun setIslandShowConsciousGateEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_CONSCIOUS_GATE, enabled)

    fun isIslandShowFlashlightEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_FLASHLIGHT, true)
    fun setIslandShowFlashlightEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_FLASHLIGHT, enabled)

    fun isIslandShowTimeBatteryEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_TIME_BATTERY, false)
    fun setIslandShowTimeBatteryEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_TIME_BATTERY, enabled)

    fun isIslandShowBatteryEnabled(): Boolean =
        if (contains(KEY_ISLAND_SHOW_BATTERY)) getBoolean(KEY_ISLAND_SHOW_BATTERY, false) else isIslandShowTimeBatteryEnabled()
    fun setIslandShowBatteryEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_BATTERY, enabled)

    fun isIslandBatteryPeekAlertsEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_PEEK_ALERTS, true)
    fun setIslandBatteryPeekAlertsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_PEEK_ALERTS, enabled)

    fun getIslandBatteryChargingStyle(): String =
        when (val style = getString(KEY_ISLAND_BATTERY_CHARGING_STYLE, null)) {
            ISLAND_CHARGING_STYLE_MINIMAL, ISLAND_CHARGING_STYLE_EXPANDED -> style
            else -> ISLAND_CHARGING_STYLE_COMPACT
        }
    fun setIslandBatteryChargingStyle(style: String) = putString(KEY_ISLAND_BATTERY_CHARGING_STYLE, style)

    fun getIslandBatteryStyle(): String =
        getString(KEY_ISLAND_BATTERY_STYLE, ISLAND_BATTERY_STYLE_RING) ?: ISLAND_BATTERY_STYLE_RING
    fun setIslandBatteryStyle(value: String) = putString(KEY_ISLAND_BATTERY_STYLE, value)

    fun getIslandDevicesBatteryStyle(): String =
        getString(KEY_ISLAND_DEVICES_BATTERY_STYLE, ISLAND_BATTERY_STYLE_RING) ?: ISLAND_BATTERY_STYLE_RING
    fun setIslandDevicesBatteryStyle(value: String) = putString(KEY_ISLAND_DEVICES_BATTERY_STYLE, value)

    fun isIslandBatteryPercentageEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_PERCENTAGE, false)
    fun setIslandBatteryPercentageEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_PERCENTAGE, enabled)

    fun getIslandSlideMode(): String = getString(KEY_ISLAND_SLIDE_MODE, "none") ?: "none"
    fun setIslandSlideMode(mode: String) = putString(KEY_ISLAND_SLIDE_MODE, mode)

    fun isIslandLikeWhilePlayingEnabled(): Boolean = getBoolean(KEY_ISLAND_LIKE_WHILE_PLAYING, false)
    fun setIslandLikeWhilePlayingEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_LIKE_WHILE_PLAYING, enabled)

    fun isIslandSlideTrackEnabled(): Boolean = getBoolean(KEY_ISLAND_SLIDE_TRACK, false)
    fun setIslandSlideTrackEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SLIDE_TRACK, enabled)

    fun isIslandSlideInvertDirectionEnabled(): Boolean = getBoolean(KEY_ISLAND_SLIDE_INVERT_DIRECTION, true)
    fun setIslandSlideInvertDirection(enabled: Boolean) = putBoolean(KEY_ISLAND_SLIDE_INVERT_DIRECTION, enabled)

    fun isIslandBatteryIconConditional(): Boolean = getBoolean(KEY_ISLAND_BATTERY_ICON_CONDITIONAL, false)
    fun setIslandBatteryIconConditional(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_ICON_CONDITIONAL, enabled)
    fun isIslandBatteryStatusIconEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_STATUS_ICON, false)
    fun setIslandBatteryStatusIconEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_STATUS_ICON, enabled)
    fun isIslandBatteryChargingThemeEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_CHARGING_THEME, false)
    fun setIslandBatteryChargingThemeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_CHARGING_THEME, enabled)
    fun isIslandBatteryEssentialsPageEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_ESSENTIALS_PAGE, false)
    fun setIslandBatteryEssentialsPageEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_ESSENTIALS_PAGE, enabled)
    fun isIslandBatteryPercentageConditional(): Boolean = getBoolean(KEY_ISLAND_BATTERY_PERCENTAGE_CONDITIONAL, false)

    fun isIslandBatteryOnlyLowEnabled(): Boolean = getBoolean(KEY_ISLAND_BATTERY_ONLY_LOW, false)
    fun setIslandBatteryOnlyLowEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_ONLY_LOW, enabled)

    fun isIslandDevicesBatteryOnlyLowEnabled(): Boolean = getBoolean(KEY_ISLAND_DEVICES_BATTERY_ONLY_LOW, false)
    fun setIslandDevicesBatteryOnlyLowEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_DEVICES_BATTERY_ONLY_LOW, enabled)
    fun setIslandBatteryPercentageConditional(enabled: Boolean) = putBoolean(KEY_ISLAND_BATTERY_PERCENTAGE_CONDITIONAL, enabled)

    fun getIslandCalendarHiddenEvents(): Set<String> =
        prefs.getStringSet(KEY_ISLAND_CALENDAR_HIDDEN_EVENTS, emptySet())?.toSet() ?: emptySet()

    fun setIslandCalendarHiddenEvents(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_ISLAND_CALENDAR_HIDDEN_EVENTS, keys).apply()
    }

    fun getIslandCalendarIcons(): Map<Long, String> =
        try {
            val json = org.json.JSONObject(getString(KEY_ISLAND_CALENDAR_ICONS, "{}") ?: "{}")
            json.keys().asSequence().mapNotNull { key -> key.toLongOrNull()?.let { it to json.getString(key) } }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }

    fun setIslandCalendarIcon(calendarId: Long, icon: String?) {
        val updated = getIslandCalendarIcons().toMutableMap()
        if (icon.isNullOrBlank()) updated.remove(calendarId) else updated[calendarId] = icon
        val json = org.json.JSONObject()
        updated.forEach { (id, value) -> json.put(id.toString(), value) }
        putString(KEY_ISLAND_CALENDAR_ICONS, json.toString())
    }

    fun isIslandShowTimersEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_TIMERS, true)
    fun setIslandShowTimersEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_TIMERS, enabled)

    fun isIslandTimersShowScreenRecorderEnabled(): Boolean = getBoolean(KEY_ISLAND_TIMERS_SHOW_SCREEN_RECORDER, true)
    fun setIslandTimersShowScreenRecorderEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_TIMERS_SHOW_SCREEN_RECORDER, enabled)
    fun isIslandTimersFilterAppsEnabled(): Boolean = getBoolean(KEY_ISLAND_TIMERS_FILTER_APPS, false)
    fun setIslandTimersFilterAppsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_TIMERS_FILTER_APPS, enabled)
    fun loadIslandTimersSelectedApps() = loadAppSelection(KEY_ISLAND_TIMERS_SELECTED_APPS)
    fun saveIslandTimersSelectedApps(apps: List<AppSelection>) = saveAppSelection(KEY_ISLAND_TIMERS_SELECTED_APPS, apps)
    fun updateIslandTimersAppSelection(packageName: String, enabled: Boolean) = updateAppSelection(KEY_ISLAND_TIMERS_SELECTED_APPS, packageName, enabled)

    fun isIslandShowNetworkEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_NETWORK, true)
    fun setIslandShowNetworkEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_NETWORK, enabled)
    fun isIslandNetworkActivityEnabled(): Boolean = getBoolean(KEY_ISLAND_NETWORK_ACTIVITY, true)
    fun setIslandNetworkActivityEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NETWORK_ACTIVITY, enabled)
    fun isIslandNetworkVpnEnabled(): Boolean = getBoolean(KEY_ISLAND_NETWORK_VPN, true)
    fun setIslandNetworkVpnEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NETWORK_VPN, enabled)
    fun isIslandSignalLowOnlyEnabled(): Boolean = getBoolean(KEY_ISLAND_SIGNAL_LOW_ONLY, false)
    fun setIslandSignalLowOnlyEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SIGNAL_LOW_ONLY, enabled)
    fun getIslandBriefCardShapes(): Map<String, String> =
        getString(KEY_ISLAND_BRIEF_CARD_SHAPES, null)?.split(",")?.filter { "=" in it }
            ?.associate { it.substringBefore("=") to it.substringAfter("=") }.orEmpty()
    fun setIslandBriefCardShape(packageName: String, shape: String) = putString(
        KEY_ISLAND_BRIEF_CARD_SHAPES,
        (getIslandBriefCardShapes() + (packageName to shape)).entries.joinToString(",") { "${it.key}=${it.value}" },
    )

    private fun getAddresses(key: String): Set<String> =
        getString(key, null)?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()

    // Devices listed when the choice was last made count as known, anything else is new
    fun isIslandDeviceAlertEnabled(address: String): Boolean {
        if (address in getAddresses(KEY_ISLAND_DEVICES_ALERTS_MUTED)) return false
        val known = getAddresses(KEY_ISLAND_DEVICES_ALERTS_KNOWN)
        return known.isEmpty() || address in known || isIslandDeviceAlertNewEnabled()
    }

    fun isIslandDeviceAlertNewEnabled(): Boolean = getBoolean(KEY_ISLAND_DEVICES_ALERTS_NEW, true)

    fun setIslandDeviceAlert(address: String, enabled: Boolean, listed: List<String>) {
        val muted = getAddresses(KEY_ISLAND_DEVICES_ALERTS_MUTED)
        putString(KEY_ISLAND_DEVICES_ALERTS_MUTED, (if (enabled) muted - address else muted + address).joinToString(","))
        rememberIslandAlertDevices(listed)
    }

    fun setIslandDeviceAlertNew(enabled: Boolean, listed: List<String>) {
        putBoolean(KEY_ISLAND_DEVICES_ALERTS_NEW, enabled)
        rememberIslandAlertDevices(listed)
    }

    private fun rememberIslandAlertDevices(listed: List<String>) =
        putString(KEY_ISLAND_DEVICES_ALERTS_KNOWN, (getAddresses(KEY_ISLAND_DEVICES_ALERTS_KNOWN) + listed).joinToString(","))

    fun getIslandProviderCardShapes(packageName: String): Set<String> =
        getString(KEY_ISLAND_PROVIDER_CARD_SHAPES_PREFIX + packageName, null)?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()
    fun setIslandProviderCardShapes(packageName: String, shapes: Set<String>) =
        putString(KEY_ISLAND_PROVIDER_CARD_SHAPES_PREFIX + packageName, shapes.sorted().joinToString(","))

    fun getIslandPriorityOrder(): List<String>? =
        getString(KEY_ISLAND_PRIORITY_ORDER, null)?.split(",")?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
    fun setIslandPriorityOrder(order: List<String>?) = putString(KEY_ISLAND_PRIORITY_ORDER, order?.joinToString(","))
    fun getIslandHiddenEntries(): Set<String> =
        getString(KEY_ISLAND_HIDDEN_ENTRIES, null)?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: DEFAULT_ISLAND_HIDDEN_ENTRIES
    fun setIslandHiddenEntries(ids: Set<String>) = putString(KEY_ISLAND_HIDDEN_ENTRIES, ids.joinToString(","))
    fun isIslandSignalWifiEnabled(): Boolean = getBoolean(KEY_ISLAND_SIGNAL_WIFI, false)
    fun setIslandSignalWifiEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SIGNAL_WIFI, enabled)
    fun isIslandShowSignalEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_SIGNAL, false)
    fun setIslandShowSignalEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_SIGNAL, enabled)
    fun isIslandSignalShowModeEnabled(): Boolean = getBoolean(KEY_ISLAND_SIGNAL_SHOW_MODE, false)
    fun setIslandSignalShowModeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SIGNAL_SHOW_MODE, enabled)
    fun getIslandSignalNetworkTypes(): Set<NetworkType> =
        (getString(KEY_ISLAND_SIGNAL_NETWORK_TYPES, "NETWORK_5G,NETWORK_4G,NETWORK_3G,NETWORK_OTHER") ?: "")
            .split(",")
            .mapNotNull { name -> NetworkType.entries.firstOrNull { it.name == name } }
            .toSet()
    fun setIslandSignalNetworkTypes(types: Set<NetworkType>) = putString(KEY_ISLAND_SIGNAL_NETWORK_TYPES, types.joinToString(",") { it.name })

    fun isIslandShowSoundModeEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_SOUND_MODE, true)
    fun setIslandShowSoundModeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_SOUND_MODE, enabled)

    fun isIslandSoundModeKeepIconEnabled(): Boolean = getBoolean(KEY_ISLAND_SOUND_MODE_KEEP_ICON, true)
    fun setIslandSoundModeKeepIconEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SOUND_MODE_KEEP_ICON, enabled)
    fun isIslandSoundModeOnlyModesEnabled(): Boolean = getBoolean(KEY_ISLAND_SOUND_MODE_ONLY_MODES, false)

    fun getIslandSoundModeStyle(): String =
        getString(KEY_ISLAND_SOUND_MODE_STYLE, null)?.takeIf { it == ISLAND_SOUND_MODE_STYLE_MINIMAL } ?: ISLAND_SOUND_MODE_STYLE_COMPACT
    fun setIslandSoundModeStyle(style: String) = putString(KEY_ISLAND_SOUND_MODE_STYLE, style)

    fun isIslandShowAlarmEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_ALARM, false)
    fun setIslandShowAlarmEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_ALARM, enabled)

    fun getIslandAlarmWindowHours(): Int = getInt(KEY_ISLAND_ALARM_WINDOW_HOURS, 12)
    fun setIslandAlarmWindowHours(hours: Int) = putInt(KEY_ISLAND_ALARM_WINDOW_HOURS, hours)

    fun isIslandAlarmShowRemainingEnabled(): Boolean = getBoolean(KEY_ISLAND_ALARM_SHOW_REMAINING, false)
    fun setIslandAlarmShowRemainingEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_ALARM_SHOW_REMAINING, enabled)

    fun isIslandShowTravelEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_TRAVEL, true)
    fun setIslandShowTravelEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_TRAVEL, enabled)

    fun isIslandShowCaffeinateEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_CAFFEINATE, true)
    fun setIslandShowCaffeinateEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_CAFFEINATE, enabled)
    fun isIslandCaffeinateShowTimeEnabled(): Boolean = getBoolean(KEY_ISLAND_CAFFEINATE_SHOW_TIME, false)
    fun setIslandCaffeinateShowTimeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_CAFFEINATE_SHOW_TIME, enabled)

    fun isIslandShowDevicesEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_DEVICES, true)
    fun setIslandShowDevicesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_DEVICES, enabled)

    fun isIslandShowNavigationEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_NAVIGATION, true)
    fun setIslandShowNavigationEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_NAVIGATION, enabled)

    fun getIslandNavigationOnNew(): String =
        getString(KEY_ISLAND_NAVIGATION_ON_NEW, ISLAND_NAVIGATION_ON_NEW_PEEK) ?: ISLAND_NAVIGATION_ON_NEW_PEEK
    fun setIslandNavigationOnNew(mode: String) = putString(KEY_ISLAND_NAVIGATION_ON_NEW, mode)

    fun isIslandNavigationPeekAfterExpandEnabled(): Boolean = getBoolean(KEY_ISLAND_NAVIGATION_PEEK_AFTER_EXPAND, false)
    fun setIslandNavigationPeekAfterExpandEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NAVIGATION_PEEK_AFTER_EXPAND, enabled)

    fun isIslandNavigationHideWhileDrivingEnabled(): Boolean = getBoolean(KEY_ISLAND_NAVIGATION_HIDE_WHILE_DRIVING, false)
    fun setIslandNavigationHideWhileDrivingEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NAVIGATION_HIDE_WHILE_DRIVING, enabled)
    fun isIslandNavigationHideInAppEnabled(): Boolean = getBoolean(KEY_ISLAND_NAVIGATION_HIDE_IN_APP, false)
    fun setIslandNavigationHideInAppEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NAVIGATION_HIDE_IN_APP, enabled)

    fun getIslandNavigationExpandDistance(): Int = getInt(KEY_ISLAND_NAVIGATION_EXPAND_DISTANCE, 200)
    fun setIslandNavigationExpandDistance(meters: Int) = putInt(KEY_ISLAND_NAVIGATION_EXPAND_DISTANCE, meters)

    fun isIslandShowHotspotEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_HOTSPOT, false)
    fun setIslandShowHotspotEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_HOTSPOT, enabled)

    fun isIslandShowDeviceStateEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_DEVICE_STATE, false)
    fun setIslandShowDeviceStateEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_DEVICE_STATE, enabled)
    fun isIslandShowStarlinkEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_STARLINK, false)
    fun setIslandShowStarlinkEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_STARLINK, enabled)

    fun isIslandBriefEnabled(): Boolean = getBoolean(KEY_ISLAND_BRIEF_ENABLED, false)
    fun setIslandBriefEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BRIEF_ENABLED, enabled)

    fun getIslandShadeTheme(): String =
        when (getString(KEY_ISLAND_SHADE_THEME, ISLAND_SHADE_THEME_DARK)) {
            ISLAND_SHADE_THEME_AUTO -> ISLAND_SHADE_THEME_AUTO
            ISLAND_SHADE_THEME_LIGHT -> ISLAND_SHADE_THEME_LIGHT
            else -> ISLAND_SHADE_THEME_DARK
        }

    fun setIslandShadeTheme(theme: String) = putString(KEY_ISLAND_SHADE_THEME, theme)

    fun isIslandBriefShowAlarmEnabled(): Boolean = getBoolean(KEY_ISLAND_BRIEF_SHOW_ALARM, true)
    fun setIslandBriefShowAlarmEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BRIEF_SHOW_ALARM, enabled)

    fun getIslandBriefRecentApps(): List<String> =
        getString(KEY_ISLAND_BRIEF_RECENT_APPS, null)?.split(",")?.filter { it.isNotBlank() }.orEmpty()
    fun addIslandBriefRecentApp(id: String) = putString(
        KEY_ISLAND_BRIEF_RECENT_APPS,
        (listOf(id) + getIslandBriefRecentApps().filterNot { it == id }).take(5).joinToString(","),
    )

    fun getIslandBriefSectionOrder(): List<String> =
        getString(KEY_ISLAND_BRIEF_SECTION_ORDER, null)?.split(",")?.filter { it.isNotBlank() }.orEmpty()
    fun setIslandBriefSectionOrder(order: List<String>) = putString(KEY_ISLAND_BRIEF_SECTION_ORDER, order.joinToString(","))
    fun getIslandBriefHiddenSections(): Set<String> =
        getString(KEY_ISLAND_BRIEF_HIDDEN_SECTIONS, null)?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()
    fun setIslandBriefHiddenSections(ids: Set<String>) = putString(KEY_ISLAND_BRIEF_HIDDEN_SECTIONS, ids.joinToString(","))

    fun getIslandBriefCarouselPrefers(): String =
        getString(KEY_ISLAND_BRIEF_CAROUSEL_PREFERS, null) ?: ISLAND_BRIEF_CAROUSEL_LAST
    fun setIslandBriefCarouselPrefers(value: String) = putString(KEY_ISLAND_BRIEF_CAROUSEL_PREFERS, value)
    fun isIslandBriefCarouselOpensHidden(): Boolean = when (getIslandBriefCarouselPrefers()) {
        ISLAND_BRIEF_CAROUSEL_HIDDEN -> true
        ISLAND_BRIEF_CAROUSEL_NOTIFICATIONS -> false
        else -> getBoolean(KEY_ISLAND_BRIEF_CAROUSEL_LAST_HIDDEN, false)
    }

    fun getIslandBriefEventCount(): Int = getInt(KEY_ISLAND_BRIEF_EVENT_COUNT, 1).coerceIn(1, 5)
    fun setIslandBriefEventCount(count: Int) = putInt(KEY_ISLAND_BRIEF_EVENT_COUNT, count)

    // Ordered addresses; the first connected one with a battery reading is shown
    fun getIslandDevicesBatteryOrder(): List<String> =
        getString(KEY_ISLAND_DEVICES_BATTERY_ORDER, "").orEmpty().split(',').filter { it.isNotBlank() }
    fun setIslandDevicesBatteryOrder(addresses: List<String>) = putString(KEY_ISLAND_DEVICES_BATTERY_ORDER, addresses.joinToString(","))

    fun isIslandShowCallsEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_CALLS, true)
    fun setIslandShowCallsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_CALLS, enabled)

    fun getIslandCameraPosition(): String =
        getCameraPlacementString(KEY_ISLAND_CAMERA_POSITION, ISLAND_CAMERA_POSITION_CENTER, isIslandOrientationProfilesEnabled())
    fun setIslandCameraPosition(value: String) =
        setCameraPlacementString(KEY_ISLAND_CAMERA_POSITION, value, isIslandOrientationProfilesEnabled())

    fun isIslandPreviewRingEnabled(): Boolean = getBoolean(KEY_ISLAND_PREVIEW_RING, false)
    fun setIslandPreviewRingEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_PREVIEW_RING, enabled)

    fun getIslandPreviewStage(): String =
        getString(KEY_ISLAND_PREVIEW_STAGE, ISLAND_PREVIEW_STAGE_AUTO) ?: ISLAND_PREVIEW_STAGE_AUTO
    fun setIslandPreviewStage(value: String) = putString(KEY_ISLAND_PREVIEW_STAGE, value)

    fun getIslandNotifMaxHeight(): Float = getFloat(KEY_ISLAND_NOTIF_MAX_HEIGHT, 0f)
    fun setIslandNotifMaxHeight(value: Float) = putFloat(KEY_ISLAND_NOTIF_MAX_HEIGHT, value)

    fun getIslandCarouselScale(): Float = getDisplayFloat(KEY_ISLAND_CAROUSEL_SCALE, 1f)
    fun setIslandCarouselScale(value: Float) = putDisplayFloat(KEY_ISLAND_CAROUSEL_SCALE, value)

    fun getIslandExpandedScale(): Float = getDisplayFloat(KEY_ISLAND_EXPANDED_SCALE, 1f)
    fun setIslandExpandedScale(value: Float) = putDisplayFloat(KEY_ISLAND_EXPANDED_SCALE, value)

    fun isIslandHideLiveUpdatesEnabled(): Boolean = getBoolean(KEY_ISLAND_HIDE_LIVE_UPDATES, false)
    fun setIslandHideLiveUpdatesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_HIDE_LIVE_UPDATES, enabled)
    fun isIslandHideStatusBarInsetsEnabled(): Boolean = getBoolean(KEY_ISLAND_HIDE_STATUS_BAR_INSETS, false)
    fun setIslandHideStatusBarInsetsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_HIDE_STATUS_BAR_INSETS, enabled)
    fun isIslandDismissOnOutsideEnabled(): Boolean = getBoolean(KEY_ISLAND_DISMISS_ON_OUTSIDE, false)
    fun setIslandDismissOnOutsideEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_DISMISS_ON_OUTSIDE, enabled)
    fun isIslandBriefAppSearchEnabled(): Boolean = getBoolean(KEY_ISLAND_BRIEF_APP_SEARCH, false)
    fun setIslandBriefAppSearchEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BRIEF_APP_SEARCH, enabled)
    fun isIslandBriefAppSearchBubblesEnabled(): Boolean = getBoolean(KEY_ISLAND_BRIEF_APP_SEARCH_BUBBLES, false)

    fun isIslandGestureHintsEnabled(): Boolean = getBoolean(KEY_ISLAND_GESTURE_HINTS, true)
    fun setIslandGestureHintsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_GESTURE_HINTS, enabled)

    fun isIslandHideInOwnerAppEnabled(): Boolean = getBoolean(KEY_ISLAND_HIDE_IN_OWNER_APP, false)
    fun setIslandHideInOwnerAppEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_HIDE_IN_OWNER_APP, enabled)

    fun isIslandHideMediaInOwnerAppEnabled(): Boolean = getBoolean(KEY_ISLAND_HIDE_MEDIA_IN_OWNER_APP, false)

    fun setIslandHideMediaInOwnerAppEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_HIDE_MEDIA_IN_OWNER_APP, enabled)

    fun isIslandKeepOnLandscapeEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_KEEP_ON_LANDSCAPE, false)

    fun setIslandKeepOnLandscapeEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_KEEP_ON_LANDSCAPE, enabled)

    fun isIslandKeepInFullscreenEnabled(): Boolean = getBoolean(KEY_ISLAND_KEEP_IN_FULLSCREEN, false)

    fun setIslandKeepInFullscreenEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_KEEP_IN_FULLSCREEN, enabled)

    fun isIslandDisableInteractionsInFullscreenEnabled(): Boolean = getBoolean(KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN, false)

    fun setIslandDisableInteractionsInFullscreenEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN, enabled)

    fun isIslandAlwaysGesturesEnabled(): Boolean = getBoolean(KEY_ISLAND_ALWAYS_GESTURES, false)

    fun setIslandAlwaysGesturesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_ALWAYS_GESTURES, enabled)

    fun isIslandAlwaysGesturesPortraitOnlyEnabled(): Boolean = getBoolean(KEY_ISLAND_ALWAYS_GESTURES_PORTRAIT_ONLY, false)

    fun setIslandAlwaysGesturesPortraitOnlyEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_ALWAYS_GESTURES_PORTRAIT_ONLY, enabled)

    fun isIslandDismissibleEnabled(): Boolean = getBoolean(KEY_ISLAND_DISMISSIBLE, true)

    fun setIslandDismissibleEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_DISMISSIBLE, enabled)

    fun getIslandMaxItems(): Int = getDisplayInt(KEY_ISLAND_MAX_ITEMS, 2).coerceIn(1, 6)

    fun setIslandMaxItems(value: Int) = putDisplayInt(KEY_ISLAND_MAX_ITEMS, value)

    fun isIslandBondEdgeEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_BOND_EDGE, false)

    fun setIslandBondEdgeEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_BOND_EDGE, enabled)

    fun isIslandAlwaysBondEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_ALWAYS_BOND, false)

    fun setIslandAlwaysBondEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_ALWAYS_BOND, enabled)

    fun isIslandBondKeepGapEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_BOND_KEEP_GAP, false)

    fun setIslandBondKeepGapEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_BOND_KEEP_GAP, enabled)

    fun getIslandBondScale(): Float = getDisplayFloat(KEY_ISLAND_BOND_SCALE, 0.7f).coerceIn(0.1f, 3f)

    fun setIslandBondScale(value: Float) = putDisplayFloat(KEY_ISLAND_BOND_SCALE, value)

    fun isIslandBalanceCompactEnabled(): Boolean = getBoolean(KEY_ISLAND_BALANCE_COMPACT, true)

    fun setIslandBalanceCompactEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BALANCE_COMPACT, enabled)

    fun isIslandPersistentOrderEnabled(): Boolean = getBoolean(KEY_ISLAND_PERSISTENT_ORDER, false)

    fun setIslandPersistentOrderEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_PERSISTENT_ORDER, enabled)

    fun isIslandNeuralExpressiveEnabled(): Boolean = getBoolean(KEY_ISLAND_NEURAL_EXPRESSIVE, false)

    fun setIslandNeuralExpressiveEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NEURAL_EXPRESSIVE, enabled)

    fun isIslandNeuralExpressiveAlwaysEnabled(): Boolean = getBoolean(KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS, false)

    fun setIslandNeuralExpressiveAlwaysEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS, enabled)

    fun isIslandTransparencyEnabled(): Boolean = getBoolean(KEY_ISLAND_TRANSPARENCY, true)

    fun isIslandProgressiveBlurEnabled(): Boolean = getBoolean(KEY_ISLAND_PROGRESSIVE_BLUR, !DeviceUtils.isLowEndDevice(context))

    fun setIslandProgressiveBlurEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_PROGRESSIVE_BLUR, enabled)

    fun isIslandMotionBlurEnabled(): Boolean = getBoolean(KEY_ISLAND_MOTION_BLUR, false)
    fun setIslandMotionBlurEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MOTION_BLUR, enabled)

    fun setIslandTransparencyEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_TRANSPARENCY, enabled)

    fun isIslandBackdropBlurEnabled(): Boolean = getBoolean(KEY_ISLAND_BACKDROP_BLUR, false)

    fun setIslandBackdropBlurEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_BACKDROP_BLUR, enabled)

    fun getIslandBackdropBlurRadius(): Float = getFloat(KEY_ISLAND_BACKDROP_BLUR_RADIUS, 40f)

    fun setIslandBackdropBlurRadius(value: Float) = putFloat(KEY_ISLAND_BACKDROP_BLUR_RADIUS, value)

    fun getIslandTransparencyIntensity(): Float = getFloat(KEY_ISLAND_TRANSPARENCY_INTENSITY, 1f)

    fun setIslandTransparencyIntensity(value: Float) = putFloat(KEY_ISLAND_TRANSPARENCY_INTENSITY, value)

    fun isIslandStatusBarReplicateEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_REPLICATE, false)
    fun setIslandStatusBarReplicateEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STATUSBAR_REPLICATE, enabled)

    fun getIslandStatusBarReplicateTimeSide(): String =
        getString(KEY_ISLAND_STATUSBAR_REPLICATE_TIME_SIDE, null) ?: ISLAND_CAMERA_POSITION_LEFT
    fun setIslandStatusBarReplicateTimeSide(side: String) = putString(KEY_ISLAND_STATUSBAR_REPLICATE_TIME_SIDE, side)

    fun getIslandStatusBarReplicateTheme(): String =
        getString(KEY_ISLAND_STATUSBAR_REPLICATE_THEME, null) ?: ISLAND_STATUSBAR_REPLICATE_THEME_SYSTEM
    fun setIslandStatusBarReplicateTheme(theme: String) = putString(KEY_ISLAND_STATUSBAR_REPLICATE_THEME, theme)

    fun isIslandStatusBarReplicatePushEndsEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_PUSH_ENDS, false)
    fun setIslandStatusBarReplicatePushEndsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_PUSH_ENDS, enabled)

    fun getIslandStatusBarReplicateItems(): Set<String> =
        (getString(KEY_ISLAND_STATUSBAR_REPLICATE_ITEMS, null) ?: ISLAND_STATUSBAR_ITEMS_DEFAULT)
            .split(",").filterTo(LinkedHashSet()) { it.isNotBlank() }
    fun setIslandStatusBarReplicateItems(items: Set<String>) = putString(KEY_ISLAND_STATUSBAR_REPLICATE_ITEMS, items.joinToString(","))

    fun isIslandReplicated(item: String): Boolean = isIslandStatusBarReplicateEnabled() && item in getIslandStatusBarReplicateItems()

    fun isIslandStatusBarSystemNotificationsEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_SYSTEM_NOTIFICATIONS, false)
    fun setIslandStatusBarSystemNotificationsEnabled(enabled: Boolean) =
        putBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_SYSTEM_NOTIFICATIONS, enabled)

    fun isIslandSystemHandlingNotifications(): Boolean =
        isIslandReplicated(ISLAND_STATUSBAR_ITEM_NOTIFICATIONS) && isIslandStatusBarSystemNotificationsEnabled()

    fun isIslandStatusBarOnly(): Boolean = !isIslandEnabled() && isIslandStatusBarReplicateEnabled()

    fun shouldSuppressSystemHeadsUp(): Boolean =
        isIslandEnabled() && isIslandSuppressSystemHeadsUpEnabled() && !isIslandSystemHandlingNotifications()

    fun getIslandStatusBarReplicateOverflow(): String =
        getString(KEY_ISLAND_STATUSBAR_REPLICATE_OVERFLOW, null) ?: ISLAND_STATUSBAR_OVERFLOW_NUMBER
    fun setIslandStatusBarReplicateOverflow(value: String) = putString(KEY_ISLAND_STATUSBAR_REPLICATE_OVERFLOW, value)

    fun isIslandStatusBarSwitchSidesEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_SWITCH_SIDES, false)
    fun setIslandStatusBarSwitchSidesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_SWITCH_SIDES, enabled)

    fun getIslandStatusBarReplicateMaxIcons(): Int = getInt(KEY_ISLAND_STATUSBAR_REPLICATE_MAX_ICONS, 8).coerceIn(2, 10)
    fun setIslandStatusBarReplicateMaxIcons(value: Int) = putInt(KEY_ISLAND_STATUSBAR_REPLICATE_MAX_ICONS, value)

    fun getIslandStatusBarReplicateIconSize(): Float = getFloat(KEY_ISLAND_STATUSBAR_REPLICATE_ICON_SIZE, 14f).coerceIn(10f, 20f)
    fun setIslandStatusBarReplicateIconSize(value: Float) = putFloat(KEY_ISLAND_STATUSBAR_REPLICATE_ICON_SIZE, value)

    fun isIslandStatusBarGroupAppsEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_GROUP_APPS, true)
    fun setIslandStatusBarGroupAppsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_GROUP_APPS, enabled)

    fun isIslandStatusBarChatIconsEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_CHAT_ICONS, true)
    fun setIslandStatusBarChatIconsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STATUSBAR_REPLICATE_CHAT_ICONS, enabled)

    fun isIslandStatusBarAwareWidthEnabled(): Boolean = getDisplayBoolean(KEY_ISLAND_STATUSBAR_AWARE_WIDTH, false)

    fun setIslandStatusBarAwareWidthEnabled(enabled: Boolean) = putDisplayBoolean(KEY_ISLAND_STATUSBAR_AWARE_WIDTH, enabled)

    fun isIslandStatusBarIgnoreNotificationsEnabled(): Boolean = getBoolean(KEY_ISLAND_STATUSBAR_IGNORE_NOTIFICATIONS, true)

    fun setIslandStatusBarIgnoreNotificationsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_STATUSBAR_IGNORE_NOTIFICATIONS, enabled)

    fun isIslandSecondaryBubbleEnabled(): Boolean = getBoolean(KEY_ISLAND_SECONDARY_BUBBLE, true)

    fun setIslandSecondaryBubbleEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SECONDARY_BUBBLE, enabled)

    fun getIslandLandscapeTopSpacing(): Float = getDisplayFloat(KEY_ISLAND_LANDSCAPE_TOP_SPACING, 0f)

    fun setIslandLandscapeTopSpacing(value: Float) = putDisplayFloat(KEY_ISLAND_LANDSCAPE_TOP_SPACING, value)

    fun isIslandHideOnShadeEnabled(): Boolean = getBoolean(KEY_ISLAND_HIDE_ON_SHADE, false)

    fun setIslandHideOnShadeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_HIDE_ON_SHADE, enabled)

    fun getIslandAnimationSpeed(): Float = getFloat(KEY_ISLAND_ANIMATION_SPEED, 1f)
    fun setIslandAnimationSpeed(value: Float) = putFloat(KEY_ISLAND_ANIMATION_SPEED, value)
    fun isIslandCloseBounceEnabled(): Boolean = getBoolean(KEY_ISLAND_CLOSE_BOUNCE, true)
    fun setIslandCloseBounceEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_CLOSE_BOUNCE, enabled)

    fun getIslandFontScale(): Float = getDisplayFloat(KEY_ISLAND_FONT_SCALE, 1f)
    fun getIslandRenderFontScale(): Float = getIslandFontScale().coerceIn(0.8f, 1.3f) * 0.95f
    fun setIslandFontScale(value: Float) = putDisplayFloat(KEY_ISLAND_FONT_SCALE, value)

    fun isIslandLineStageEnabled(): Boolean = true

    fun isIslandInlinePeekEnabled(): Boolean = getBoolean(KEY_ISLAND_INLINE_PEEK, true)
    fun setIslandInlinePeekEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_INLINE_PEEK, enabled)
    fun getIslandPeekDurationMs(): Long = getLong(KEY_ISLAND_PEEK_DURATION_MS, 3500L)
    fun setIslandPeekDurationMs(value: Long) = putLong(KEY_ISLAND_PEEK_DURATION_MS, value)

    fun getIslandProvidersShowOnUpdate(): Set<String> =
        getString(KEY_ISLAND_PROVIDERS_ON_UPDATE)
            ?.let { runCatching { gson.fromJson<List<String>>(it, object : TypeToken<List<String>>() {}.type) }.getOrNull() }
            .orEmpty()
            .toSet()

    fun setIslandProviderShowOnUpdate(packageName: String, on: Boolean) {
        val current = getIslandProvidersShowOnUpdate()
        val next = if (on) current + packageName else current - packageName
        putString(KEY_ISLAND_PROVIDERS_ON_UPDATE, next.takeIf { it.isNotEmpty() }?.let(gson::toJson))
    }

    fun isIslandMediaPeekSongChangeEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_PEEK_SONG_CHANGE, true)
    fun setIslandMediaPeekSongChangeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_PEEK_SONG_CHANGE, enabled)

    fun isIslandMediaKeepWhenPausedEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_KEEP_WHEN_PAUSED, true)
    fun setIslandMediaKeepWhenPausedEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_KEEP_WHEN_PAUSED, enabled)

    fun isIslandMediaShowPreviousEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_SHOW_PREVIOUS, false)
    fun setIslandMediaShowPreviousEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_SHOW_PREVIOUS, enabled)

    fun isIslandMediaUseArtColorEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_USE_ART_COLOR, true)

    fun setIslandMediaUseArtColorEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_USE_ART_COLOR, enabled)

    fun isIslandAttachmentsEnabled(): Boolean = getBoolean(KEY_ISLAND_ATTACHMENTS, true)

    fun setIslandAttachmentsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_ATTACHMENTS, enabled)

    fun isIslandMediaBubbleEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_BUBBLE, false)

    fun setIslandMediaBubbleEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_BUBBLE, enabled)

    fun isIslandMediaWidePillEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_WIDE_PILL, false)
    fun setIslandMediaWidePillEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_WIDE_PILL, enabled)

    fun isIslandMediaBubbleFillArtEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_BUBBLE_FILL_ART, false)

    fun setIslandMediaBubbleFillArtEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_BUBBLE_FILL_ART, enabled)

    fun isIslandMediaKeepExpandedEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_KEEP_EXPANDED, false)

    fun setIslandMediaKeepExpandedEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_KEEP_EXPANDED, enabled)

    fun getIslandMediaPlayerStyle(): String = getString(KEY_ISLAND_MEDIA_PLAYER_STYLE, null) ?: "default"

    fun setIslandMediaPlayerStyle(style: String) = putString(KEY_ISLAND_MEDIA_PLAYER_STYLE, style)

    fun isIslandMediaShowLikeEnabled(): Boolean = getBoolean(KEY_ISLAND_MEDIA_SHOW_LIKE, true)
    fun setIslandMediaShowLikeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_MEDIA_SHOW_LIKE, enabled)

    fun isIslandShowNotificationsEnabled(): Boolean = getBoolean(KEY_ISLAND_SHOW_NOTIFICATIONS, true)
    fun setIslandShowNotificationsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SHOW_NOTIFICATIONS, enabled)

    fun isIslandNotifHubIncludeSilent(): Boolean = getBoolean(KEY_ISLAND_NOTIF_HUB_SILENT, false)
    fun setIslandNotifHubIncludeSilent(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_HUB_SILENT, enabled)

    fun isIslandNotifHubPreferChatPictures(): Boolean = getBoolean(KEY_ISLAND_NOTIF_HUB_CHAT_PICTURES, true)
    fun setIslandNotifHubPreferChatPictures(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_HUB_CHAT_PICTURES, enabled)

    fun isIslandNotifHubGroupByApps(): Boolean = getBoolean(KEY_ISLAND_NOTIF_HUB_GROUP, false)
    fun setIslandNotifHubGroupByApps(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_HUB_GROUP, enabled)

    fun isIslandNotifForceDismissOnOpen(): Boolean = getBoolean(KEY_ISLAND_NOTIF_FORCE_DISMISS_ON_OPEN, false)
    fun setIslandNotifForceDismissOnOpen(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_FORCE_DISMISS_ON_OPEN, enabled)

    fun getIslandNotifHubOrder(): String =
        getString(KEY_ISLAND_NOTIF_HUB_ORDER, null)
            ?.takeIf { it == ISLAND_NOTIF_HUB_ORDER_PRIORITY || it == ISLAND_NOTIF_HUB_ORDER_RECENT }
            ?: ISLAND_NOTIF_HUB_ORDER_DYNAMIC

    fun setIslandNotifHubOrder(value: String) = putString(KEY_ISLAND_NOTIF_HUB_ORDER, value)

    fun getIslandNotifHubOverflow(): QueueOverflow =
        QueueOverflow.entries.firstOrNull { it.name == getString(KEY_ISLAND_NOTIF_HUB_OVERFLOW, null) }
            ?: QueueOverflow.Number
    fun setIslandNotifHubOverflow(value: QueueOverflow) = putString(KEY_ISLAND_NOTIF_HUB_OVERFLOW, value.name)

    // 0 = fit to the available width
    fun getIslandNotifHubIcons(): Int = getInt(KEY_ISLAND_NOTIF_HUB_ICONS, 0).coerceIn(0, 8)
    fun setIslandNotifHubIcons(value: Int) = putInt(KEY_ISLAND_NOTIF_HUB_ICONS, value.coerceIn(0, 8))

    fun isIslandNotifSummariesEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_SUMMARIES, false)
    fun setIslandNotifSummariesEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_SUMMARIES, enabled)

    fun getIslandNotifBubbleGesture(): String =
        getString(KEY_ISLAND_NOTIF_BUBBLE_GESTURE, ISLAND_NOTIF_BUBBLE_NEVER) ?: ISLAND_NOTIF_BUBBLE_NEVER
    fun setIslandNotifBubbleGesture(gesture: String) = putString(KEY_ISLAND_NOTIF_BUBBLE_GESTURE, gesture)
    fun isIslandNotifTapToExpandEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_TAP_TO_EXPAND, false)
    fun setIslandNotifTapToExpandEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_TAP_TO_EXPAND, enabled)

    fun isIslandNotifDismissalUndoEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_DISMISSAL_UNDO, true)
    fun setIslandNotifDismissalUndoEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_DISMISSAL_UNDO, enabled)

    fun getIslandNotifDismissElasticity(): Float = getFloat(KEY_ISLAND_NOTIF_DISMISS_ELASTICITY, 1f).coerceIn(0f, 2f)
    fun setIslandNotifDismissElasticity(value: Float) = putFloat(KEY_ISLAND_NOTIF_DISMISS_ELASTICITY, value.coerceIn(0f, 2f))

    fun isIslandNotifHubEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_HUB, false)
    fun setIslandNotifHubEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_HUB, enabled)

    fun isIslandNotifQueueEnabled(): Boolean = isIslandNotifHubEnabled() || getBoolean(KEY_ISLAND_NOTIF_QUEUE, true)
    fun setIslandNotifQueueEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_QUEUE, enabled)

    fun getIslandSecondaryBubbleSide(): String =
        if (getString(KEY_ISLAND_SECONDARY_BUBBLE_SIDE, null) == ISLAND_CAMERA_POSITION_RIGHT) ISLAND_CAMERA_POSITION_RIGHT
        else ISLAND_CAMERA_POSITION_LEFT
    fun setIslandSecondaryBubbleSide(side: String) = putString(KEY_ISLAND_SECONDARY_BUBBLE_SIDE, side)

    fun getIslandLiveOrder(): String =
        if (getString(KEY_ISLAND_LIVE_ORDER, null) == ISLAND_LIVE_ORDER_PRIORITY) ISLAND_LIVE_ORDER_PRIORITY else ISLAND_LIVE_ORDER_RECENT
    fun setIslandLiveOrder(order: String) = putString(KEY_ISLAND_LIVE_ORDER, order)

    fun isIslandSecondaryBubbleSplitEnabled(): Boolean = getBoolean(KEY_ISLAND_SECONDARY_BUBBLE_SPLIT, false)
    fun setIslandSecondaryBubbleSplitEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_SECONDARY_BUBBLE_SPLIT, enabled)

    fun isIslandNotifBubbleEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_BUBBLE, true)
    fun setIslandNotifBubbleEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_BUBBLE, enabled)

    fun isIslandNotifSkipSilentEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_SKIP_SILENT, true)
    fun setIslandNotifSkipSilentEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_SKIP_SILENT, enabled)
    fun isIslandNotifShowTimeEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_SHOW_TIME, true)
    fun setIslandNotifShowTimeEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_SHOW_TIME, enabled)

    fun isIslandNotifFollowDndEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_FOLLOW_DND, true)
    fun setIslandNotifFollowDndEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_FOLLOW_DND, enabled)

    fun isIslandNotifFilterAppsEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_FILTER_APPS, false)
    fun setIslandNotifFilterAppsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_FILTER_APPS, enabled)

    fun loadIslandNotifExpandApps() = loadAppSelection(KEY_ISLAND_NOTIF_EXPAND_APPS_LIST)
    fun saveIslandNotifExpandApps(apps: List<AppSelection>) = saveAppSelection(KEY_ISLAND_NOTIF_EXPAND_APPS_LIST, apps)
    fun updateIslandNotifExpandAppSelection(packageName: String, enabled: Boolean) =
        updateAppSelection(KEY_ISLAND_NOTIF_EXPAND_APPS_LIST, packageName, enabled)

    fun loadIslandNotifSkipChatPictureApps() = loadAppSelection(KEY_ISLAND_NOTIF_SKIP_CHAT_PICTURE_APPS_LIST)
    fun saveIslandNotifSkipChatPictureApps(apps: List<AppSelection>) = saveAppSelection(KEY_ISLAND_NOTIF_SKIP_CHAT_PICTURE_APPS_LIST, apps)
    fun updateIslandNotifSkipChatPictureAppSelection(packageName: String, enabled: Boolean) =
        updateAppSelection(KEY_ISLAND_NOTIF_SKIP_CHAT_PICTURE_APPS_LIST, packageName, enabled)

    fun loadIslandNotifFilterApps() = loadAppSelection(KEY_ISLAND_NOTIF_FILTER_APPS_LIST)
    fun saveIslandNotifFilterApps(apps: List<AppSelection>) = saveAppSelection(KEY_ISLAND_NOTIF_FILTER_APPS_LIST, apps)
    fun updateIslandNotifFilterAppSelection(packageName: String, enabled: Boolean) =
        updateAppSelection(KEY_ISLAND_NOTIF_FILTER_APPS_LIST, packageName, enabled)

    fun getIslandNotifFilterMode(): String =
        if (getString(KEY_ISLAND_NOTIF_FILTER_MODE) == ISLAND_NOTIF_FILTER_MODE_SKIP) ISLAND_NOTIF_FILTER_MODE_SKIP else ISLAND_NOTIF_FILTER_MODE_INCLUDE
    fun setIslandNotifFilterMode(mode: String) = putString(KEY_ISLAND_NOTIF_FILTER_MODE, mode)

    fun getIslandNotifFilterCategories(): Map<String, Map<String, Boolean>> =
        getString(KEY_ISLAND_NOTIF_FILTER_CATEGORIES)
            ?.let { runCatching { gson.fromJson<Map<String, Map<String, Boolean>>>(it, object : TypeToken<Map<String, Map<String, Boolean>>>() {}.type) }.getOrNull() }
            .orEmpty()
    fun setIslandNotifFilterCategories(categories: Map<String, Map<String, Boolean>>) =
        putString(KEY_ISLAND_NOTIF_FILTER_CATEGORIES, categories.takeIf { it.isNotEmpty() }?.let(gson::toJson))

    // Null when notifications aren't filtered
    fun getIslandNotifFilter(): NotificationFilter? {
        if (!isIslandNotifFilterAppsEnabled()) return null
        return NotificationFilter(
            skipSelected = getIslandNotifFilterMode() == ISLAND_NOTIF_FILTER_MODE_SKIP,
            apps = loadIslandNotifFilterApps().filter { it.isEnabled }.mapTo(HashSet()) { it.packageName },
            categories = getIslandNotifFilterCategories(),
        )
    }

    fun isIslandTapToOpenExpandedEnabled(): Boolean =
        getBoolean(KEY_ISLAND_TAP_TO_OPEN_EXPANDED, getBoolean(KEY_ISLAND_NOTIF_TAP_TO_OPEN, false))

    fun getIslandNotifPreviewLines(): Int = getInt(KEY_ISLAND_NOTIF_PREVIEW_LINES, 2).coerceIn(1, 5)
    fun setIslandNotifPreviewLines(lines: Int) = putInt(KEY_ISLAND_NOTIF_PREVIEW_LINES, lines.coerceIn(1, 5))
    fun setIslandTapToOpenExpandedEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_TAP_TO_OPEN_EXPANDED, enabled)

    fun isIslandOtpEnabled(): Boolean = getBoolean(KEY_ISLAND_OTP_ENABLED, false)
    fun setIslandOtpEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_OTP_ENABLED, enabled)
    fun isIslandOtpTapToCopyEnabled(): Boolean = getBoolean(KEY_ISLAND_OTP_TAP_TO_COPY, true)
    fun isIslandOtpDismissAfterCopyEnabled(): Boolean = getBoolean(KEY_ISLAND_OTP_DISMISS_AFTER_COPY, false)
    fun isIslandOtpBypassFilterEnabled(): Boolean = getBoolean(KEY_ISLAND_OTP_BYPASS_FILTER, true)
    fun getIslandOtpTimeoutMs(): Long = getLong(KEY_ISLAND_OTP_TIMEOUT_MS, 60_000L)
    fun setIslandOtpTimeoutMs(ms: Long) = putLong(KEY_ISLAND_OTP_TIMEOUT_MS, ms)

    fun getIslandNotifPeekStyle(): String =
        when (getString(KEY_ISLAND_NOTIF_PEEK_STYLE, null)) {
            ISLAND_NOTIF_PEEK_STYLE_COMPACT -> ISLAND_NOTIF_PEEK_STYLE_COMPACT
            ISLAND_NOTIF_PEEK_STYLE_EXPANDED -> ISLAND_NOTIF_PEEK_STYLE_EXPANDED
            null -> if (getBoolean(KEY_ISLAND_NOTIF_CONDENSED_INFO, false)) ISLAND_NOTIF_PEEK_STYLE_COMPACT else ISLAND_NOTIF_PEEK_STYLE_FULL
            else -> ISLAND_NOTIF_PEEK_STYLE_FULL
        }
    fun setIslandNotifPeekStyle(style: String) = putString(KEY_ISLAND_NOTIF_PEEK_STYLE, style)

    fun isIslandNotifKeepProgressEnabled(): Boolean = getBoolean(KEY_ISLAND_NOTIF_KEEP_PROGRESS, true)
    fun setIslandNotifKeepProgressEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_NOTIF_KEEP_PROGRESS, enabled)

    fun isIslandLiveUpdatesExpandedEnabled(): Boolean = getBoolean(KEY_ISLAND_LIVE_UPDATES_EXPANDED, false)
    fun setIslandLiveUpdatesExpandedEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_LIVE_UPDATES_EXPANDED, enabled)

    fun isIslandLiveUpdatesFilterAppsEnabled(): Boolean = getBoolean(KEY_ISLAND_LIVE_UPDATES_FILTER_APPS, false)
    fun setIslandLiveUpdatesFilterAppsEnabled(enabled: Boolean) = putBoolean(KEY_ISLAND_LIVE_UPDATES_FILTER_APPS, enabled)
    fun loadIslandLiveUpdatesSelectedApps() = loadAppSelection(KEY_ISLAND_LIVE_UPDATES_SELECTED_APPS)
    fun saveIslandLiveUpdatesSelectedApps(apps: List<AppSelection>) = saveAppSelection(KEY_ISLAND_LIVE_UPDATES_SELECTED_APPS, apps)
    fun updateIslandLiveUpdatesAppSelection(packageName: String, enabled: Boolean) =
        updateAppSelection(KEY_ISLAND_LIVE_UPDATES_SELECTED_APPS, packageName, enabled)

    // Null when every app is allowed
    fun getIslandLiveUpdatesAllowedApps(): Set<String>? =
        if (isIslandLiveUpdatesFilterAppsEnabled()) {
            loadIslandLiveUpdatesSelectedApps().filter { it.isEnabled }.mapTo(HashSet()) { it.packageName }
        } else {
            null
        }

    fun getStatusGlanceCalendarTimeframe(): String = getString(KEY_STATUS_GLANCE_CALENDAR_TIMEFRAME, "today") ?: "today"
    fun setStatusGlanceCalendarTimeframe(timeframe: String) = putString(KEY_STATUS_GLANCE_CALENDAR_TIMEFRAME, timeframe)
    fun getIslandCalendarPriorityMinutes(): Int = prefs.getInt(KEY_ISLAND_CALENDAR_PRIORITY_MINUTES, 10)
    fun setIslandCalendarPriorityMinutes(minutes: Int) = prefs.edit().putInt(KEY_ISLAND_CALENDAR_PRIORITY_MINUTES, minutes).apply()

    fun isStatusGlanceCalendarShowAllDayEnabled(): Boolean = getBoolean(KEY_STATUS_GLANCE_CALENDAR_SHOW_ALL_DAY, false)
    fun setStatusGlanceCalendarShowAllDayEnabled(enabled: Boolean) = putBoolean(KEY_STATUS_GLANCE_CALENDAR_SHOW_ALL_DAY, enabled)
    fun getStatusGlanceCalendarSelectedCalendars(): Set<String> {
        val json = prefs.getString(KEY_STATUS_GLANCE_CALENDAR_SELECTED_CALENDARS, null)
        return if (json != null) {
            try {
                gson.fromJson(json, Array<String>::class.java).toSet()
            } catch (e: Exception) {
                emptySet()
            }
        } else {
            emptySet()
        }
    }

    fun saveStatusGlanceCalendarSelectedCalendars(calendarIds: Set<String>) =
        putString(KEY_STATUS_GLANCE_CALENDAR_SELECTED_CALENDARS, gson.toJson(calendarIds))

    fun isOnboardingDone(): Boolean = getBoolean(KEY_ONBOARDING_DONE, false)
    fun setOnboardingDone(done: Boolean) = putBoolean(KEY_ONBOARDING_DONE, done)

    fun exportJson(): String = IslandHost.current.let { IslandConfigFile.write(prefs.all, it.versionName, it.versionCode) }

    fun importJson(json: String, groups: Set<ImportGroup>? = null): ConfigError? {
        val config = when (val result = IslandConfigFile.read(json)) {
            is ConfigReadResult.Failure -> return result.error
            is ConfigReadResult.Success -> result
        }
        val changes = IslandConfigFile.changes(config, prefs.all.keys.toSet(), groups)
        val editor = prefs.edit()
        changes.removed.forEach(editor::remove)
        changes.values.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        editor.apply()
        return null
    }
}
