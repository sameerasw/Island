package com.sameerasw.island.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.SeasonalEffects
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.ConfigPickerItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.AppColorPicker
import com.sameerasw.island.ui.core.pickers.LanguagePicker
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.LinkOpener
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.ui.modifiers.AppRipple
import com.sameerasw.island.ui.navigation.IslandTab
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.ui.state.MarqueeSpeed
import com.sameerasw.island.ui.theme.AppColorVariant
import com.sameerasw.island.ui.theme.SystemFontState
import com.sameerasw.island.ui.theme.UiDesign
import com.sameerasw.island.utils.AppHapticMode
import com.sameerasw.island.utils.HapticUtil

@Composable
fun CustomizationSettings() {
    val context = LocalContext.current
    val appearance = AppAppearance.settings
    var showToolbarSheet by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalPastelIcons provides true) {
        RoundedCardContainer {
            AppColorPicker(
                selectedSeed = appearance.colorSeed,
                selectedStyle = appearance.colorStyle,
                selectedVariant = AppColorVariant.from(appearance.colorVariant).name,
                onVariantSelected = { AppAppearance.edit { putString(IslandSettings.KEY_APP_COLOR_VARIANT, it) } },
                onSelected = AppAppearance::setColor,
                onSelectedWithPosition = AppRipple::fire,
                modifier = Modifier.link("app_color"),
            )

            val designLabels = mapOf(
                UiDesign.AUTO to stringResource(R.string.label_auto),
                UiDesign.EXPRESSIVE to stringResource(R.string.ui_design_expressive),
                UiDesign.ONE_UI to stringResource(R.string.ui_design_one_ui),
            )
            ConfigPickerItem(
                title = stringResource(R.string.label_ui_design),
                modifier = Modifier.link("ui_design"),
                iconRes = R.drawable.rounded_styler_24,
                selectedValue = designLabels.getValue(appearance.design),
                infoText = stringResource(R.string.ui_design_experimental_info),
            ) {
                UiDesign.entries.forEach { design ->
                    SegmentedDropdownMenuItem(
                        text = { Text(designLabels.getValue(design)) },
                        onClick = { AppAppearance.setDesign(design) },
                    )
                }
            }

            AppearanceToggle(R.string.setting_use_system_font_title, R.drawable.rounded_format_size_24, IslandSettings.KEY_USE_SYSTEM_FONT, SystemFontState.enabled)
            AppearanceToggle(R.string.setting_pitch_black_theme_title, R.drawable.rounded_invert_colors_24, IslandSettings.KEY_PITCH_BLACK_THEME_ENABLED, appearance.pitchBlack)
            IconToggleItem(
                iconRes = R.drawable.rounded_bottom_navigation_24,
                title = stringResource(R.string.label_toolbar),
                modifier = Modifier.link("toolbar", LinkOpener.CLICK),
                showToggle = false,
                onClick = { showToolbarSheet = true },
            )
            AppearanceToggle(R.string.label_use_blur, R.drawable.rounded_blur_on_24, IslandSettings.KEY_USE_BLUR, appearance.blur)
            AppearanceToggle(
                titleRes = R.string.label_ripple_animation,
                iconRes = R.drawable.rounded_blur_linear_24,
                settingKey = IslandSettings.KEY_USE_RIPPLE,
                checked = appearance.ripple,
                onEnabled = AppRipple::fire,
            )
            AppearanceToggle(R.string.label_motion_blur, R.drawable.rounded_settings_motion_mode_24, IslandSettings.KEY_MOTION_BLUR, appearance.motionBlur)
            if (appearance.motionBlur) {
                ConfigSliderItem(
                    iconRes = R.drawable.rounded_settings_motion_mode_24,
                    title = stringResource(R.string.label_motion_blur_amount),
                    modifier = Modifier.link("motion_blur_amount"),
                    value = appearance.motionBlurScale,
                    onValueChange = { AppAppearance.edit { putFloat(IslandSettings.KEY_MOTION_BLUR_SCALE, it) } },
                    valueRange = 0.5f..2.5f,
                    increment = 0.1f,
                    showValue = false,
                )
            }
            ConfigSliderItem(
                iconRes = R.drawable.rounded_speed_24,
                title = stringResource(R.string.label_marquee_speed),
                modifier = Modifier.link("marquee_speed"),
                value = MarqueeSpeed.multiplier,
                onValueChange = { AppAppearance.edit { putFloat(IslandSettings.KEY_MARQUEE_SPEED, it) } },
                valueRange = MarqueeSpeed.RANGE,
                steps = 10,
                increment = 0.25f,
                valueFormatter = { "%.2fx".format(it) },
            )
            if (remember { SeasonalEffects.current() != null }) {
                AppearanceToggle(R.string.label_seasonal_effects, R.drawable.rounded_snowflake_24, IslandSettings.KEY_SEASONAL_EFFECTS, appearance.seasonalEffects)
            }

            val hapticLabels = mapOf(
                AppHapticMode.DISABLED to stringResource(R.string.haptic_mode_disabled),
                AppHapticMode.ENABLED to stringResource(R.string.haptic_mode_enabled),
                AppHapticMode.STRONGER to stringResource(R.string.haptic_mode_stronger),
            )
            TitledPicker(R.string.label_haptics_title, "haptics") {
                SegmentedPicker(
                    items = AppHapticMode.entries,
                    selectedItem = HapticUtil.hapticMode.value,
                    onItemSelected = { HapticUtil.saveHapticMode(context, it) },
                    labelProvider = { hapticLabels.getValue(it) },
                    title = R.string.label_haptics_title,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) LanguagePicker(Modifier.link("language"))
        }
    }

    if (showToolbarSheet) ToolbarBottomSheet(onDismissRequest = { showToolbarSheet = false })
}

@Composable
private fun ToolbarBottomSheet(onDismissRequest: () -> Unit) {
    val appearance = AppAppearance.settings
    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.label_toolbar,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer {
                AppearanceToggle(R.string.setting_swipe_tabs_title, R.drawable.rounded_touch_app_24, IslandSettings.KEY_SWIPE_TABS, appearance.swipeTabs)
                AppearanceToggle(R.string.toolbar_show_tab_names, R.drawable.rounded_label_24, IslandSettings.KEY_TOOLBAR_LABELS, appearance.toolbarLabels)
                val tabs = IslandTab.shown(appearance.duo)
                val tabLabels = tabs.associateWith { stringResource(it.title) }
                TitledPicker(R.string.label_default_tab, "default_tab") {
                    SegmentedPicker(
                        items = tabs,
                        selectedItem = IslandTab.from(appearance.defaultTab).takeIf { it in tabs } ?: IslandTab.PLUGINS,
                        onItemSelected = { AppAppearance.edit { putString(IslandSettings.KEY_DEFAULT_TAB, it.name) } },
                        labelProvider = { tabLabels.getValue(it) },
                        title = R.string.label_default_tab,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TitledPicker(titleRes: Int, linkKey: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .link(linkKey)
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
            .padding(top = 12.dp),
    ) {
        TranslatableText(
            stringResId = titleRes,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        content()
    }
}

@Composable
private fun AppearanceToggle(
    titleRes: Int,
    iconRes: Int,
    settingKey: String,
    checked: Boolean,
    onEnabled: ((Offset) -> Unit)? = null,
) {
    IconToggleItem(
        iconRes = iconRes,
        title = stringResource(titleRes),
        modifier = Modifier.link(settingKey),
        isChecked = checked,
        onCheckedChange = { AppAppearance.edit { putBoolean(settingKey, it) } },
        onCheckedChangeWithPosition = { on, position -> if (on) onEnabled?.invoke(position) },
    )
}
