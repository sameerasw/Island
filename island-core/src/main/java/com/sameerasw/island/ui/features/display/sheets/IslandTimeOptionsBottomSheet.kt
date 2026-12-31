package com.sameerasw.island.ui.features.display.sheets

import com.sameerasw.island.utils.BatteryPages
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandTimeFormat
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.island.ui.core.cards.ConfigPickerItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandTimeOptionsBottomSheet(
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    var showSeconds by remember { mutableStateOf(settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_SHOW_SECONDS, false)) }
    var timeFormat by remember {
        mutableStateOf(settings.getString(IslandSettings.KEY_ISLAND_TIME_FORMAT, null) ?: IslandSettings.ISLAND_TIME_FORMAT_SYSTEM)
    }
    var period by remember {
        mutableStateOf(settings.getString(IslandSettings.KEY_ISLAND_TIME_PERIOD, null) ?: IslandSettings.ISLAND_TIME_PERIOD_NONE)
    }
    var leadingZero by remember { mutableStateOf(IslandTimeFormat.leadingZero(context, settings)) }
    val is12h = when (timeFormat) {
        IslandSettings.ISLAND_TIME_FORMAT_12H -> true
        IslandSettings.ISLAND_TIME_FORMAT_24H -> false
        else -> !DateFormat.is24HourFormat(context)
    }
    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                val formatLabels = mapOf(
                    IslandSettings.ISLAND_TIME_FORMAT_SYSTEM to stringResource(R.string.island_time_format_system),
                    IslandSettings.ISLAND_TIME_FORMAT_12H to stringResource(R.string.island_time_format_12h),
                    IslandSettings.ISLAND_TIME_FORMAT_24H to stringResource(R.string.island_time_format_24h),
                )
                SegmentedPicker(
                    items = formatLabels.keys.toList(),
                    selectedItem = timeFormat,
                    onItemSelected = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        timeFormat = it
                        settings.putString(IslandSettings.KEY_ISLAND_TIME_FORMAT, it)
                    },
                    labelProvider = { formatLabels[it].orEmpty() },
                    title = R.string.island_time_format_title,
                    modifier = Modifier.fillMaxWidth().link("time_format"),
                )
                AnimatedVisibility(
                    visible = is12h,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    val periodLabels = mapOf(
                        IslandSettings.ISLAND_TIME_PERIOD_NONE to stringResource(R.string.island_time_period_none),
                        IslandSettings.ISLAND_TIME_PERIOD_AM_PM to stringResource(R.string.island_time_period_am_pm),
                    )
                    SegmentedPicker(
                        items = periodLabels.keys.toList(),
                        selectedItem = period,
                        onItemSelected = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            period = it
                            settings.putString(IslandSettings.KEY_ISLAND_TIME_PERIOD, it)
                        },
                        labelProvider = { periodLabels[it].orEmpty() },
                        title = R.string.island_time_period_title,
                        modifier = Modifier.fillMaxWidth().link("time_period"),
                    )
                }
                AnimatedVisibility(
                    visible = true,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_schedule_24,
                        title = stringResource(R.string.island_time_leading_zero_title),
                        modifier = Modifier.link("time_leading_zero"),
                        isChecked = leadingZero,
                        onCheckedChange = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            leadingZero = it
                            settings.putBoolean(IslandSettings.KEY_ISLAND_TIME_LEADING_ZERO, it)
                        },
                    )
                }
            }
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_schedule_24,
                    title = stringResource(R.string.island_time_show_seconds_title),
                    modifier = Modifier.link("time_show_seconds"),
                    isChecked = showSeconds,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        showSeconds = it
                        settings.putBoolean(IslandSettings.KEY_ISLAND_TIME_SHOW_SECONDS, it)
                    },
                )
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_TIME_DAY_SUFFIX,
                    iconRes = R.drawable.rounded_schedule_24,
                    title = stringResource(R.string.island_time_day_suffix_title),
                )
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_TIME_CHIP,
                    iconRes = R.drawable.rounded_palette_24,
                    title = stringResource(R.string.island_time_chip_title),
                )
            }
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_TIME_TAP_OPENS_CLOCK,
                    iconRes = R.drawable.rounded_alarm_24,
                    title = stringResource(R.string.island_time_tap_opens_clock_title),
                    defaultValue = false,
                )
            }
            IslandVisibilityOptions("time", showChip = false)
        }
    }
}

@Composable
fun IslandBatteryOptions(
    viewModel: IslandViewModel,
    onlyLow: Boolean,
    onOnlyLowChange: (Boolean) -> Unit,
    showIconConditional: Boolean = false,
    devices: Boolean = false,
) {
    val view = LocalView.current
    val currentStyle = if (devices) viewModel.islandDevicesBatteryStyle.value else viewModel.islandBatteryStyle.value
    val setStyle: (String) -> Unit = if (devices) viewModel::setIslandDevicesBatteryStyle else viewModel::setIslandBatteryStyle
    val styleLabel = if (currentStyle == IslandSettings.ISLAND_BATTERY_STYLE_ICON) {
        stringResource(R.string.island_battery_style_icon)
    } else {
        stringResource(R.string.island_battery_style_ring)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_battery_android_frame_alert_24,
                title = stringResource(R.string.island_battery_only_low_title),
                modifier = Modifier.link("battery_only_low"),
                isChecked = onlyLow,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    onOnlyLowChange(checked)
                },
            )
            ConfigPickerItem(
                title = stringResource(R.string.island_battery_style_title),
                selectedValue = styleLabel,
                iconRes = R.drawable.rounded_battery_android_frame_3_24,
                modifier = Modifier.fillMaxWidth().link("battery_style"),
            ) {
                SegmentedDropdownMenuItem(
                    text = { TranslatableText(R.string.island_battery_style_ring) },
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        setStyle(IslandSettings.ISLAND_BATTERY_STYLE_RING)
                    },
                )
                SegmentedDropdownMenuItem(
                    text = { TranslatableText(R.string.island_battery_style_icon) },
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        setStyle(IslandSettings.ISLAND_BATTERY_STYLE_ICON)
                    },
                )
            }
            if (showIconConditional) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_filter_alt_24,
                    title = stringResource(R.string.island_battery_icon_conditional_title),
                    modifier = Modifier.link("battery_icon_conditional"),
                    isChecked = viewModel.isIslandBatteryIconConditional.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBatteryIconConditional(checked)
                    },
                )
            }
        }

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_percent_24,
                title = stringResource(R.string.island_battery_percentage_title),
                modifier = Modifier.link("battery_percentage"),
                isChecked = viewModel.isIslandBatteryPercentageEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBatteryPercentageEnabled(checked)
                },
            )
            AnimatedVisibility(
                visible = viewModel.isIslandBatteryPercentageEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_filter_alt_24,
                    title = stringResource(R.string.island_battery_percentage_conditional_title),
                    modifier = Modifier.link("battery_percentage_conditional"),
                    isChecked = viewModel.isIslandBatteryPercentageConditional.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBatteryPercentageConditional(checked)
                    },
                )
            }
            if (!devices) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_battery_charging_60_24,
                    title = stringResource(R.string.island_battery_status_icon_title),
                    modifier = Modifier.link("battery_status_icon"),
                    isChecked = viewModel.isIslandBatteryStatusIcon.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBatteryStatusIcon(checked)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_invert_colors_24,
                    title = stringResource(R.string.island_battery_charging_theme_title),
                    modifier = Modifier.link("battery_charging_theme"),
                    isChecked = viewModel.isIslandBatteryChargingTheme.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBatteryChargingTheme(checked)
                    },
                )
                val context = LocalContext.current
                if (remember { BatteryPages.essentials(context) != null }) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_battery_charging_60_24,
                        title = stringResource(R.string.island_battery_essentials_page_title),
                        modifier = Modifier.link("battery_essentials_page"),
                        isChecked = viewModel.isIslandBatteryEssentialsPage.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandBatteryEssentialsPage(checked)
                        },
                    )
                }
            }
        }

        BatteryColorOptions(viewModel, showIdleColor = true, showLevels = true)
    }
}
