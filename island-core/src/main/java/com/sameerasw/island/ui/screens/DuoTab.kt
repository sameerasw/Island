package com.sameerasw.island.ui.screens

import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.SettingsSlot
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.gestures.GestureActionType
import com.sameerasw.island.gestures.GestureActions
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.ColorSpectrumPicker
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.AppSelectionSheet
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.island.ui.features.display.IslandSettingsSection
import com.sameerasw.island.ui.features.display.PendingPermission
import com.sameerasw.island.ui.features.display.actions.GestureActionSheet
import com.sameerasw.island.ui.features.display.actions.HorizontalSlideModeSheet
import com.sameerasw.island.ui.features.display.actions.horizontalSlideDescription
import com.sameerasw.island.ui.features.display.sheets.BatteryColorOptions
import com.sameerasw.island.ui.features.display.sheets.IslandShadowOptionsBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlin.math.roundToInt

// Values shown on this tab, so a change shows at once
@Stable
private class DuoOptions(val settings: IslandSettings) {
    private val flags = mutableStateMapOf<String, Boolean>()
    private val levels = mutableStateMapOf<String, Float>()
    private val texts = mutableStateMapOf<String, String>()
    private var version by mutableIntStateOf(0)

    private inline fun <T> stored(read: () -> T): T {
        version
        return read()
    }

    fun flag(key: String, default: Boolean = false): Boolean = stored { flags[key] ?: settings.getBoolean(key, default) }

    fun setFlag(key: String, value: Boolean) {
        flags[key] = value
        settings.putBoolean(key, value)
    }

    // The tile, Essentials and imports can change these while this tab is open
    fun reread(key: String?) {
        val base = key?.substringBefore('@')
        listOf(flags, levels, texts).forEach { if (base == null) it.clear() else it.remove(base) }
        version++
    }

    fun flag(key: String, read: IslandSettings.() -> Boolean): Boolean = stored { flags[key] ?: settings.read() }

    fun setFlag(key: String, value: Boolean, write: IslandSettings.(Boolean) -> Unit) {
        flags[key] = value
        settings.write(value)
    }

    fun level(key: String, read: IslandSettings.() -> Float): Float = stored { levels[key] ?: settings.read() }

    fun setLevel(key: String, value: Float, write: IslandSettings.(Float) -> Unit) {
        levels[key] = value
        settings.write(value)
    }

    fun text(key: String, read: IslandSettings.() -> String): String = stored { texts[key] ?: settings.read() }

    fun setText(key: String, value: String, write: IslandSettings.(String) -> Unit) {
        texts[key] = value
        settings.write(value)
    }
}

private val DUO_GESTURE_ROWS = listOf(
    Triple(IslandBridgeContract.DUO_TAP, R.string.duo_action_tap_title, R.drawable.rounded_pan_tool_alt_24),
    Triple(IslandBridgeContract.DUO_DOUBLE_TAP, R.string.duo_action_double_tap_title, R.drawable.rounded_touch_app_24),
    Triple(IslandBridgeContract.DUO_LONG_PRESS, R.string.duo_action_long_press_title, R.drawable.rounded_front_hand_24),
    Triple(IslandBridgeContract.DUO_SWIPE_DOWN, R.string.duo_action_swipe_down_title, R.drawable.rounded_south_24),
)

private enum class DuoSheet { BATTERY, BATTERY_PERCENTAGE, NETWORK, TIME, MEDIA_APPS, SHADOW, SLIDE }

@Composable
fun DuoTab(viewModel: IslandViewModel) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // Placement is stored per display and orientation
    key(configuration.orientation, configuration.screenWidthDp, configuration.screenHeightDp) {
        val options = remember { DuoOptions(IslandSettings(context)) }
        DisposableEffect(options) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                options.reread(key)
            }
            options.settings.registerOnSharedPreferenceChangeListener(listener)
            onDispose { options.settings.unregisterOnSharedPreferenceChangeListener(listener) }
        }
        CompositionLocalProvider(LocalPastelIcons provides true) { DuoContent(options, viewModel) }
    }
}

@Composable
private fun DuoContent(options: DuoOptions, viewModel: IslandViewModel) {
    val view = LocalView.current
    val settings = options.settings
    val bridge by SystemBridge.current.status.collectAsState()
    // Essentials only answers apps that ask for a result
    val actionSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    var sheet by remember { mutableStateOf<DuoSheet?>(null) }
    var picking by remember { mutableStateOf<String?>(null) }
    var localActions by remember {
        mutableStateOf(IslandBridgeContract.DUO_GESTURES.associateWith { GestureActions.get(settings, it) })
    }
    var pendingPermission by remember { mutableStateOf<PendingPermission?>(null) }

    fun withPermission(permission: IslandPermission?, action: () -> Unit) {
        if (permission == null || viewModel.has(permission)) action() else pendingPermission = PendingPermission(listOf(permission), action)
    }

    pendingPermission?.let { pending ->
        PermissionsBottomSheet(
            permissions = pending.permissions,
            onGranted = pending.onGranted,
            onDismissRequest = {
                pendingPermission = null
                viewModel.refreshPermissions()
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_duo_24,
                title = stringResource(R.string.duo_enable_title),
                modifier = Modifier.link("enable"),
                isChecked = options.flag(IslandSettings.KEY_DUO_ENABLED) && viewModel.has(IslandPermission.ACCESSIBILITY),
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    withPermission(IslandPermission.ACCESSIBILITY.takeIf { checked }) { options.setFlag(IslandSettings.KEY_DUO_ENABLED, checked) }
                },
            )
        }

        val combined = options.flag(IslandSettings.KEY_DUO_ISLAND_COMBINED)
        Reveal(viewModel.isIslandEnabled.value) {
            IslandSettingsSection(R.string.duo_section_island) {
                DuoToggle(options, IslandSettings.KEY_DUO_ISLAND_COMBINED, R.drawable.rounded_link_24, R.string.duo_combine_with_island)
                Reveal(combined) {
                    val single = stringResource(R.string.duo_island_combine_mode_single)
                    val dynamic = stringResource(R.string.duo_island_combine_mode_dynamic)
                    SegmentedPicker(
                        items = listOf(IslandSettings.DUO_ISLAND_COMBINED_MODE_SINGLE, IslandSettings.DUO_ISLAND_COMBINED_MODE_DYNAMIC),
                        selectedItem = options.text(IslandSettings.KEY_DUO_ISLAND_COMBINED_MODE) { getDuoIslandCombinedMode() },
                        onItemSelected = { options.setText(IslandSettings.KEY_DUO_ISLAND_COMBINED_MODE, it) { mode -> setDuoIslandCombinedMode(mode) } },
                        labelProvider = { if (it == IslandSettings.DUO_ISLAND_COMBINED_MODE_DYNAMIC) dynamic else single },
                        title = R.string.duo_island_combine_mode_title,
                        modifier = Modifier.fillMaxWidth().link("island_combine_mode"),
                    )
                }
                Reveal(combined && viewModel.isIslandBriefEnabled.value) {
                    DuoToggle(options, IslandSettings.KEY_DUO_TAP_FOR_BRIEF, R.drawable.rounded_grid_view_24, R.string.duo_tap_for_brief_title)
                }
                Reveal(!combined && viewModel.isIslandDismissible.value) {
                    DuoToggle(
                        options,
                        IslandSettings.KEY_DUO_SHOW_WHEN_ISLAND_DISMISSED,
                        R.drawable.rounded_visibility_24,
                        R.string.duo_show_when_island_dismissed_title,
                    )
                }
            }
        }

        IslandSettingsSection(R.string.duo_section_what_to_show) {
            val battery = options.flag(IslandSettings.KEY_DUO_SHOW_BATTERY, true)
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_BATTERY, R.drawable.rounded_battery_charging_60_24, R.string.duo_show_battery_title,
                default = true, onSettingsClick = { sheet = DuoSheet.BATTERY },
            )
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_BATTERY_PERCENTAGE, R.drawable.rounded_battery_android_frame_6_24,
                R.string.duo_show_battery_percentage_title, enabled = battery, onSettingsClick = { sheet = DuoSheet.BATTERY_PERCENTAGE },
            )
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_NETWORKS, R.drawable.rounded_signal_cellular_alt_24, R.string.duo_show_networks_title,
                default = true, enabled = battery, onSettingsClick = { sheet = DuoSheet.NETWORK },
            )
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_TIME, R.drawable.rounded_schedule_24, R.string.duo_show_time_title,
                enabled = battery, onSettingsClick = { sheet = DuoSheet.TIME },
            )
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_MEDIA, R.drawable.rounded_motion_play_24, R.string.duo_show_media_title,
                default = true, onSettingsClick = { sheet = DuoSheet.MEDIA_APPS },
                available = viewModel.has(IslandPermission.NOTIFICATIONS),
                onUnavailable = { withPermission(IslandPermission.NOTIFICATIONS) { options.setFlag(IslandSettings.KEY_DUO_SHOW_MEDIA, true) } },
            )
            Reveal(options.flag(IslandSettings.KEY_DUO_SHOW_MEDIA, true) && viewModel.has(IslandPermission.NOTIFICATIONS)) {
                DuoToggle(options, IslandSettings.KEY_DUO_ROTATE_ALBUM_ART, R.drawable.rounded_rotate_right_24, R.string.duo_rotate_album_art_title)
            }
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_PROGRESS, R.drawable.rounded_downloading_24, R.string.duo_show_progress_title,
                default = true,
                available = viewModel.has(IslandPermission.NOTIFICATIONS),
                onUnavailable = { withPermission(IslandPermission.NOTIFICATIONS) { options.setFlag(IslandSettings.KEY_DUO_SHOW_PROGRESS, true) } },
            )
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHOW_FLASHLIGHT, R.drawable.rounded_flashlight_on_24, R.string.duo_show_flashlight_title,
                default = true,
            )
        }

        IslandSettingsSection(R.string.duo_section_position) { PlacementOptions(options) }

        IslandSettingsSection(R.string.duo_section_size) {
            DuoSlider(
                options, IslandSettings.KEY_DUO_RING_RADIUS, R.drawable.rounded_circle_24, R.string.duo_ring_radius_title, 0.1f..1.6f, 0.05f,
                IslandSettings::getDuoRingRadius, IslandSettings::setDuoRingRadius, ::times,
            )
            DuoSlider(
                options, IslandSettings.KEY_DUO_ARC_THICKNESS, R.drawable.rounded_line_weight_24, R.string.duo_arc_thickness_title, 0.5f..10f, 0.5f,
                IslandSettings::getDuoArcThickness, IslandSettings::setDuoArcThickness, ::inDp,
            )
            DuoSlider(
                options, IslandSettings.KEY_DUO_DOT_SIZE, R.drawable.rounded_circles_24, R.string.duo_dot_size_title, 0.5f..8f, 0.5f,
                IslandSettings::getDuoDotSize, IslandSettings::setDuoDotSize, ::inDp,
            )
        }

        IslandSettingsSection(R.string.duo_section_colors) {
            Reveal(viewModel.isIslandEnabled.value) {
                DuoToggle(options, IslandSettings.KEY_DUO_MATCH_ISLAND_COLORS, R.drawable.rounded_colorize_24, R.string.duo_match_island_colors_title)
            }
            ThemePicker(
                options,
                enabled = !(IslandBridgeContract.FEATURE_ADAPTIVE_CONTRAST in bridge.features && options.flag(IslandSettings.KEY_DUO_ADAPTIVE_CONTRAST)),
            )
            DuoToggle(options, IslandSettings.KEY_DUO_USE_MATERIAL_YOU, R.drawable.rounded_palette_24, R.string.duo_material_you_title, default = true)
            Reveal(!options.flag(IslandSettings.KEY_DUO_USE_MATERIAL_YOU, true)) {
                ColorSpectrumPicker(
                    selectedColorHex = options.text(IslandSettings.KEY_DUO_CUSTOM_COLOR) { getDuoCustomColor() },
                    onColorSelected = { options.setText(IslandSettings.KEY_DUO_CUSTOM_COLOR, it) { hex -> setDuoCustomColor(hex) } },
                    modifier = Modifier.link("custom_color"),
                    liveUpdates = true,
                )
            }
            if (IslandBridgeContract.FEATURE_ADAPTIVE_CONTRAST in bridge.features) {
                DuoToggle(
                    options, IslandSettings.KEY_DUO_ADAPTIVE_CONTRAST, R.drawable.rounded_invert_colors_24, R.string.duo_adaptive_contrast_title,
                    usesEssentials = true,
                )
            }
        }

        Reveal(options.flag(IslandSettings.KEY_DUO_SHOW_BATTERY, true)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TranslatableText(
                    stringResId = R.string.duo_section_battery_colors,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
                BatteryColorOptions(viewModel, showLevels = true)
            }
        }

        IslandSettingsSection(R.string.duo_section_outline) {
            DuoToggle(
                options, IslandSettings.KEY_DUO_SHADOW, R.drawable.rounded_tonality_24, R.string.duo_shadow_title,
                onSettingsClick = { sheet = DuoSheet.SHADOW },
            )
            DuoToggle(options, IslandSettings.KEY_DUO_OUTLINE_ENABLED, R.drawable.rounded_circle_24, R.string.duo_outline_title)
            Reveal(options.flag(IslandSettings.KEY_DUO_OUTLINE_ENABLED)) { OutlineOptions(options) }
        }

        IslandSettingsSection(R.string.duo_section_behavior) {
            DuoToggle(options, IslandSettings.KEY_DUO_HIDE_ON_SHADE, R.drawable.rounded_pinch_24, R.string.island_hide_on_shade_title)
            DuoToggle(options, IslandSettings.KEY_DUO_HIDE_WHEN_LOCKED, R.drawable.rounded_mobile_lock_portrait_24, R.string.duo_hide_when_locked_title)
            IslandHost.current.extras.Settings(SettingsSlot.DUO_BEHAVIOR)
            DuoToggle(options, IslandSettings.KEY_DUO_KEEP_IN_FULLSCREEN, R.drawable.rounded_fullscreen_portrait_24, R.string.keep_in_full_screen_title)
            Reveal(options.flag(IslandSettings.KEY_DUO_KEEP_IN_FULLSCREEN)) {
                DuoToggle(
                    options,
                    IslandSettings.KEY_DUO_DISABLE_INTERACTIONS_IN_FULLSCREEN,
                    R.drawable.rounded_do_not_touch_24,
                    R.string.disable_interactions_in_full_screen_title,
                )
            }
        }

        val slideMode = options.text(IslandSettings.KEY_DUO_SLIDE_MODE) { getDuoSlideMode() }
        val slideTrack = options.flag(IslandSettings.KEY_DUO_SLIDE_TRACK)
        IslandSettingsSection(R.string.duo_section_actions) {
            val tapTaken = combined && options.flag(IslandSettings.KEY_DUO_TAP_FOR_BRIEF) && viewModel.isIslandBriefEnabled.value
            val connected = bridge.state == BridgeState.CONNECTED
            val context = LocalContext.current
            val actionLabels = if (connected) {
                bridge.duoActions
            } else {
                localActions.mapNotNull { (gesture, action) -> action?.let { gesture to it.label(context) } }.toMap()
            }
            actionLabels?.let { labels ->
                DUO_GESTURE_ROWS.forEach { (gesture, titleRes, iconRes) ->
                    val brief = tapTaken && gesture == IslandBridgeContract.DUO_TAP
                    IconToggleItem(
                        iconRes = iconRes,
                        title = stringResource(titleRes),
                        modifier = Modifier.link("${gesture}_action"),
                        description = if (brief) stringResource(R.string.island_brief_title) else labels[gesture] ?: stringResource(R.string.duo_action_none),
                        usesEssentials = connected,
                        enabled = !brief,
                        showToggle = false,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            if (connected) {
                                SystemBridge.current.duoSettingsIntent(gesture)?.let { runCatching { actionSettings.launch(it) } }
                            } else {
                                picking = gesture
                            }
                        },
                    )
                }
            }
            IconToggleItem(
                iconRes = R.drawable.rounded_compare_arrows_24,
                title = stringResource(R.string.duo_action_horizontal_slide_title),
                modifier = Modifier.link("action_horizontal_slide"),
                description = horizontalSlideDescription(slideMode, slideTrack),
                usesEssentials = slideMode == "brightness" ||
                    (slideMode == "sound_mode" && IslandBridgeContract.FEATURE_SOUND_MODE in bridge.features),
                showToggle = false,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    sheet = DuoSheet.SLIDE
                },
            )
            DuoToggle(options, IslandSettings.KEY_DUO_SLIDE_TRACK, R.drawable.rounded_skip_next_24, R.string.duo_action_horizontal_slide_track)
            Reveal(slideTrack || slideMode == "sound_mode") {
                DuoToggle(
                    options, IslandSettings.KEY_DUO_SLIDE_INVERT_DIRECTION, R.drawable.rounded_compare_arrows_24, R.string.duo_slide_mirror_direction_title,
                )
            }
        }
    }

    picking?.let { gesture ->
        GestureActionSheet(
            titleRes = DUO_GESTURE_ROWS.first { it.first == gesture }.second,
            selected = localActions[gesture],
            onSelected = { action ->
                withPermission(IslandPermission.DO_NOT_DISTURB.takeIf { action?.type == GestureActionType.SOUND_MODE }) {
                    GestureActions.set(settings, gesture, action)
                    localActions = localActions + (gesture to action)
                }
            },
            onDismissRequest = { picking = null },
        )
    }

    when (sheet) {
        DuoSheet.BATTERY -> OptionsSheet(R.string.duo_battery_options_title, onDismissRequest = { sheet = null }) {
            RoundedCardContainer {
                DuoToggle(
                    options,
                    IslandSettings.KEY_DUO_BATTERY_CHARGING_ANIMATION_LOOP,
                    R.drawable.rounded_bolt_24,
                    R.string.duo_battery_charging_animation_loop_title,
                )
            }
        }
        DuoSheet.BATTERY_PERCENTAGE -> OptionsSheet(R.string.duo_battery_percentage_options_title, onDismissRequest = { sheet = null }) {
            RoundedCardContainer {
                DuoToggle(
                    options,
                    IslandSettings.KEY_DUO_BATTERY_PERCENTAGE_ONLY_COLORED,
                    R.drawable.rounded_palette_24,
                    R.string.duo_battery_percentage_only_colored_title,
                )
            }
        }
        DuoSheet.NETWORK -> OptionsSheet(R.string.duo_network_options_title, onDismissRequest = { sheet = null }) {
            RoundedCardContainer {
                DuoToggle(
                    options,
                    IslandSettings.KEY_DUO_DIFFERENTIATE_WIFI,
                    R.drawable.rounded_android_wifi_3_bar_24,
                    R.string.duo_differentiate_wifi_title,
                    default = true,
                )
            }
        }
        DuoSheet.TIME -> OptionsSheet(R.string.duo_time_options_title, onDismissRequest = { sheet = null }) {
            RoundedCardContainer {
                DuoSlider(
                    options, IslandSettings.KEY_DUO_TIME_TEXT_SCALE, R.drawable.rounded_format_size_24, R.string.island_font_scale_title,
                    0.7f..1.6f, 0.05f, IslandSettings::getDuoTimeTextScale, IslandSettings::setDuoTimeTextScale, ::times,
                )
                DuoToggle(options, IslandSettings.KEY_DUO_HIDE_TIME_ON_LAUNCHER, R.drawable.rounded_home_24, R.string.hide_clock_on_launcher_title)
            }
        }
        DuoSheet.MEDIA_APPS -> AppSelectionSheet(
            title = stringResource(R.string.duo_media_skip_apps_title),
            onDismissRequest = { sheet = null },
            onLoadApps = { viewModel.loadIslandMediaApps(it) },
            onSaveApps = { context, apps -> viewModel.saveIslandMediaApps(context, apps) },
            onAppToggle = { context, packageName, enabled -> viewModel.updateIslandMediaAppEnabled(context, packageName, enabled) },
        )
        DuoSheet.SHADOW -> IslandShadowOptionsBottomSheet(viewModel, onDismissRequest = { sheet = null }, showWhen = false)
        DuoSheet.SLIDE -> HorizontalSlideModeSheet(
            mode = options.text(IslandSettings.KEY_DUO_SLIDE_MODE) { getDuoSlideMode() },
            onModeSelected = { mode ->
                val permission = when (mode) {
                    "brightness" -> IslandPermission.WRITE_SETTINGS
                    "sound_mode" -> IslandPermission.DO_NOT_DISTURB.takeIf { IslandBridgeContract.FEATURE_SOUND_MODE !in bridge.features }
                    else -> null
                }
                withPermission(permission) { options.setText(IslandSettings.KEY_DUO_SLIDE_MODE, mode) { setDuoSlideMode(it) } }
            },
            onDismissRequest = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun ColumnScope.PlacementOptions(options: DuoOptions) {
    val view = LocalView.current
    if (remember { options.settings.isFoldableDevice() }) {
        DuoToggle(
            options,
            IslandSettings.KEY_DUO_ORIENTATION_PROFILES,
            R.drawable.rounded_center_focus_strong_24,
            R.string.foldable_orientation_profiles_title,
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_visibility_off_24,
            title = stringResource(R.string.foldable_hide_current_orientation_title),
            modifier = Modifier.link("foldable_hide_current_orientation"),
            isChecked = options.flag(IslandSettings.KEY_DUO_HIDE_PORTRAIT) { isDuoHiddenInCurrentOrientation() },
            onCheckedChange = {
                HapticUtil.performVirtualKeyHaptic(view)
                options.setFlag(IslandSettings.KEY_DUO_HIDE_PORTRAIT, it) { hidden -> setDuoHiddenInCurrentOrientation(hidden) }
            },
        )
    }
    val autoDetect = options.flag(IslandSettings.KEY_DUO_USE_AUTO_DETECT) { isDuoAutoDetectEnabled() }
    IconToggleItem(
        iconRes = R.drawable.rounded_center_focus_strong_24,
        title = stringResource(R.string.duo_auto_detect_title),
        modifier = Modifier.link("auto_detect"),
        isChecked = autoDetect,
        onCheckedChange = {
            HapticUtil.performVirtualKeyHaptic(view)
            options.setFlag(IslandSettings.KEY_DUO_USE_AUTO_DETECT, it) { on -> setDuoAutoDetectEnabled(on) }
        },
    )
    Reveal(!autoDetect) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DuoSlider(
                options, IslandSettings.KEY_DUO_CAMERA_OFFSET_X, R.drawable.rounded_border_left_24, R.string.duo_camera_offset_x_title, 0f..100f, 1f,
                IslandSettings::getDuoCameraOffsetX, IslandSettings::setDuoCameraOffsetX, { "${it.toInt()}%" },
            )
            DuoSlider(
                options, IslandSettings.KEY_DUO_CAMERA_OFFSET_Y, R.drawable.rounded_border_top_24, R.string.duo_camera_offset_y_title, 0f..20f, 0.5f,
                IslandSettings::getDuoCameraOffsetY, IslandSettings::setDuoCameraOffsetY, { "%.1f%%".format(it) },
            )
        }
    }
    DuoSlider(
        options, IslandSettings.KEY_DUO_CAMERA_SIZE, R.drawable.rounded_arrows_outward_24, R.string.duo_camera_size_title, 0.05f..2f, 0.05f,
        IslandSettings::getDuoCameraSize, IslandSettings::setDuoCameraSize, ::times,
    )
}

@Composable
private fun ThemePicker(options: DuoOptions, enabled: Boolean) {
    val auto = stringResource(R.string.duo_outline_color_auto)
    val light = stringResource(R.string.duo_outline_color_light)
    val dark = stringResource(R.string.duo_outline_color_dark)
    Column(
        Modifier
            .fillMaxWidth()
            .link("theme")
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
            .padding(top = 12.dp),
    ) {
        TranslatableText(
            stringResId = R.string.duo_theme_title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SegmentedPicker(
            items = listOf(IslandSettings.DUO_THEME_AUTO, IslandSettings.DUO_THEME_LIGHT, IslandSettings.DUO_THEME_DARK),
            selectedItem = options.text(IslandSettings.KEY_DUO_THEME) { getDuoTheme() },
            onItemSelected = { options.setText(IslandSettings.KEY_DUO_THEME, it) { theme -> setDuoTheme(theme) } },
            labelProvider = {
                when (it) {
                    IslandSettings.DUO_THEME_LIGHT -> light
                    IslandSettings.DUO_THEME_DARK -> dark
                    else -> auto
                }
            },
            title = R.string.duo_theme_title,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
    }
}

@Composable
private fun OutlineOptions(options: DuoOptions) {
    val view = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .link("outline_color")
                .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
                .padding(top = 12.dp),
        ) {
            TranslatableText(
                stringResId = R.string.duo_outline_color_title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            val auto = stringResource(R.string.duo_outline_color_auto)
            val dark = stringResource(R.string.duo_outline_color_dark)
            val light = stringResource(R.string.duo_outline_color_light)
            SegmentedPicker(
                items = listOf(IslandSettings.DUO_OUTLINE_AUTO, IslandSettings.DUO_OUTLINE_DARK, IslandSettings.DUO_OUTLINE_LIGHT),
                selectedItem = options.level(IslandSettings.KEY_DUO_OUTLINE_COLOR_MODE) { getDuoOutlineColorMode().toFloat() }.toInt(),
                onItemSelected = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    options.setLevel(IslandSettings.KEY_DUO_OUTLINE_COLOR_MODE, it.toFloat()) { mode -> setDuoOutlineColorMode(mode.toInt()) }
                },
                labelProvider = {
                    when (it) {
                        IslandSettings.DUO_OUTLINE_DARK -> dark
                        IslandSettings.DUO_OUTLINE_LIGHT -> light
                        else -> auto
                    }
                },
                title = R.string.duo_outline_color_title,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Reveal(options.level(IslandSettings.KEY_DUO_OUTLINE_COLOR_MODE) { getDuoOutlineColorMode().toFloat() }.toInt() != IslandSettings.DUO_OUTLINE_AUTO) {
            DuoToggle(
                options, IslandSettings.KEY_DUO_MATCH_OUTLINE_COLORS, R.drawable.rounded_palette_24, R.string.duo_match_outline_colors_title,
                default = true,
            )
        }
        DuoSlider(
            options, IslandSettings.KEY_DUO_OUTLINE_THICKNESS, R.drawable.rounded_line_weight_24, R.string.duo_outline_thickness_title, 0.5f..6f, 0.5f,
            IslandSettings::getDuoOutlineThickness, IslandSettings::setDuoOutlineThickness, ::inDp,
        )
        DuoSlider(
            options, IslandSettings.KEY_DUO_OUTLINE_OPACITY, R.drawable.rounded_circle_24, R.string.duo_outline_opacity_title, 0.1f..1f, 0.05f,
            IslandSettings::getDuoOutlineOpacity, IslandSettings::setDuoOutlineOpacity, { "${(it * 100).roundToInt()}%" },
        )
    }
}

@Composable
private fun DuoToggle(
    options: DuoOptions,
    settingKey: String,
    iconRes: Int,
    titleRes: Int,
    default: Boolean = false,
    enabled: Boolean = true,
    usesEssentials: Boolean = false,
    available: Boolean = true,
    onUnavailable: () -> Unit = {},
    onSettingsClick: (() -> Unit)? = null,
) {
    val view = LocalView.current
    IconToggleItem(
        iconRes = iconRes,
        title = stringResource(titleRes),
        modifier = Modifier.link(settingKey.removePrefix("duo_")),
        isChecked = available && options.flag(settingKey, default),
        usesEssentials = usesEssentials,
        enabled = enabled,
        onCheckedChange = {
            HapticUtil.performVirtualKeyHaptic(view)
            if (it && !available) onUnavailable() else options.setFlag(settingKey, it)
        },
        onSettingsClick = onSettingsClick?.let { open ->
            {
                HapticUtil.performVirtualKeyHaptic(view)
                open()
            }
        },
    )
}

@Composable
private fun DuoSlider(
    options: DuoOptions,
    settingKey: String,
    iconRes: Int,
    titleRes: Int,
    range: ClosedFloatingPointRange<Float>,
    increment: Float,
    read: IslandSettings.() -> Float,
    write: IslandSettings.(Float) -> Unit,
    format: (Float) -> String,
) {
    val view = LocalView.current
    ConfigSliderItem(
        title = stringResource(titleRes),
        modifier = Modifier.link(settingKey.removePrefix("duo_")),
        value = options.level(settingKey, read),
        onValueChange = {
            HapticUtil.performUIHaptic(view)
            options.setLevel(settingKey, it, write)
        },
        valueRange = range,
        increment = increment,
        iconRes = iconRes,
        valueFormatter = format,
    )
}

@Composable
private fun OptionsSheet(titleRes: Int, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = titleRes,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )
            content()
        }
    }
}

@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { content() }
}

private fun times(value: Float) = "%.2fx".format(value)

private fun inDp(value: Float) = if (value % 1f == 0f) "${value.toInt()} dp" else "%.1f dp".format(value)
