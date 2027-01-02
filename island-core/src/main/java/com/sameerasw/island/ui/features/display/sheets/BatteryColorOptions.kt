package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.ColorSpectrumPicker
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.DuoBatteryLevels
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

@Composable
fun BatteryColorOptions(
    viewModel: IslandViewModel,
    showIdleColor: Boolean = false,
    showLevels: Boolean = false,
) {
    val view = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_battery_alert_24,
                title = stringResource(R.string.duo_battery_low_color_title),
                modifier = Modifier.link("battery_low_color"),
                isChecked = viewModel.isDuoBatteryLowColorEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setDuoBatteryLowColorEnabled(checked)
                },
            )
            AnimatedVisibility(
                visible = viewModel.isDuoBatteryLowColorEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (showLevels) {
                        LevelSlider(
                            title = stringResource(R.string.duo_battery_low_level_title),
                            level = viewModel.duoBatteryLowLevel.intValue,
                            range = (DuoBatteryLevels.MIN + 1)..DuoBatteryLevels.MAX,
                            onLevelChange = viewModel::setDuoBatteryLowLevel,
                            linkKey = "battery_low_level",
                        )
                    }
                    ColorSpectrumPicker(
                        selectedColorHex = viewModel.duoBatteryLowColor.value,
                        onColorSelected = { hex ->
                            viewModel.setDuoBatteryLowColor(hex)
                        },
                        modifier = Modifier.link("battery_low_color_picker"),
                        liveUpdates = true,
                    )
                }
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_battery_android_frame_alert_24,
                title = stringResource(R.string.duo_battery_critical_color_title),
                modifier = Modifier.link("battery_critical_color"),
                isChecked = viewModel.isDuoBatteryCriticalColorEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setDuoBatteryCriticalColorEnabled(checked)
                },
            )
            AnimatedVisibility(
                visible = viewModel.isDuoBatteryCriticalColorEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (showLevels) {
                        LevelSlider(
                            title = stringResource(R.string.duo_battery_critical_level_title),
                            level = viewModel.duoBatteryCriticalLevel.intValue,
                            range = DuoBatteryLevels.MIN..(DuoBatteryLevels.MAX - 1),
                            onLevelChange = viewModel::setDuoBatteryCriticalLevel,
                            linkKey = "battery_critical_level",
                        )
                    }
                    ColorSpectrumPicker(
                        selectedColorHex = viewModel.duoBatteryCriticalColor.value,
                        onColorSelected = { hex ->
                            viewModel.setDuoBatteryCriticalColor(hex)
                        },
                        modifier = Modifier.link("battery_critical_color_picker"),
                        liveUpdates = true,
                    )
                }
            }
        }

        // Battery Saver
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_battery_android_frame_plus_24,
                title = stringResource(R.string.duo_battery_power_save_color_title),
                modifier = Modifier.link("battery_power_save_color"),
                isChecked = viewModel.isDuoBatteryPowerSaveColorEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setDuoBatteryPowerSaveColorEnabled(checked)
                },
            )
            AnimatedVisibility(
                visible = viewModel.isDuoBatteryPowerSaveColorEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                ColorSpectrumPicker(
                    selectedColorHex = viewModel.duoBatteryPowerSaveColor.value,
                    onColorSelected = { hex ->
                        viewModel.setDuoBatteryPowerSaveColor(hex)
                    },
                    modifier = Modifier.link("battery_power_save_color_picker"),
                    liveUpdates = true,
                )
            }
        }

        // Charging
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_bolt_24,
                title = stringResource(R.string.duo_battery_charging_color_title),
                modifier = Modifier.link("battery_charging_color"),
                isChecked = viewModel.isDuoBatteryChargingColorEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setDuoBatteryChargingColorEnabled(checked)
                },
            )
            AnimatedVisibility(
                visible = viewModel.isDuoBatteryChargingColorEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                ColorSpectrumPicker(
                    selectedColorHex = viewModel.duoBatteryChargingColor.value,
                    onColorSelected = { hex ->
                        viewModel.setDuoBatteryChargingColor(hex)
                    },
                    allowAuto = true,
                    modifier = Modifier.link("battery_charging_color_picker"),
                    liveUpdates = true,
                )
            }
        }

        if (showIdleColor) {
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_battery_android_frame_6_24,
                    title = stringResource(R.string.island_battery_idle_color_title),
                    modifier = Modifier.link("battery_idle_color"),
                    isChecked = viewModel.isIslandBatteryIdleColorEnabled.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBatteryIdleColorEnabled(checked)
                    },
                )
                AnimatedVisibility(
                    visible = viewModel.isIslandBatteryIdleColorEnabled.value,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    ColorSpectrumPicker(
                        selectedColorHex = viewModel.islandBatteryIdleColor.value,
                        onColorSelected = { hex ->
                            viewModel.setIslandBatteryIdleColor(hex)
                        },
                        modifier = Modifier.link("battery_idle_color_picker"),
                        liveUpdates = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelSlider(
    title: String,
    level: Int,
    range: IntRange,
    onLevelChange: (Int) -> Unit,
    linkKey: String,
) {
    val view = LocalView.current
    ConfigSliderItem(
        title = title,
        modifier = Modifier.link(linkKey),
        value = level.toFloat(),
        onValueChange = {
            HapticUtil.performUIHaptic(view)
            onLevelChange(it.toInt().coerceIn(range))
        },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        increment = 1f,
        iconRes = R.drawable.rounded_percent_24,
        valueFormatter = { "${it.toInt()}%" },
    )
}
