package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandBatteryOptionsBottomSheet(
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_battery_alert_24,
                    title = stringResource(R.string.island_battery_peek_alerts_title),
                    modifier = Modifier.link("battery_peek_alerts"),
                    isChecked = viewModel.isIslandBatteryPeekAlerts.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBatteryPeekAlerts(checked)
                    },
                )
                AnimatedVisibility(
                    visible = viewModel.isIslandBatteryPeekAlerts.value,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    ChargingStylePicker(viewModel)
                }
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_BATTERY_CHARGING_ANIM,
                    iconRes = R.drawable.rounded_battery_charging_60_24,
                    title = stringResource(R.string.island_battery_charging_anim_title),
                    defaultValue = false,
                )
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_BATTERY_CRITICAL_ANIM,
                    iconRes = R.drawable.rounded_battery_alert_24,
                    title = stringResource(R.string.island_battery_critical_anim_title),
                    defaultValue = false,
                )
            }

            IslandBatteryOptions(
                viewModel = viewModel,
                onlyLow = viewModel.isIslandBatteryOnlyLow.value,
                onOnlyLowChange = viewModel::setIslandBatteryOnlyLow,
                showIconConditional = true,
            )
            IslandVisibilityOptions("battery")
        }
    }
}

@Composable
private fun ChargingStylePicker(viewModel: IslandViewModel) {
    val minimalLabel = stringResource(R.string.island_charging_style_minimal)
    val compactLabel = stringResource(R.string.island_charging_style_compact)
    val expandedLabel = stringResource(R.string.island_charging_style_expanded)
    Column(
        Modifier
            .fillMaxWidth()
            .link("battery_charging_style")
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
            .padding(top = 12.dp),
    ) {
        TranslatableText(
            stringResId = R.string.island_charging_style_title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SegmentedPicker(
            items = listOf(
                IslandSettings.ISLAND_CHARGING_STYLE_MINIMAL,
                IslandSettings.ISLAND_CHARGING_STYLE_COMPACT,
                IslandSettings.ISLAND_CHARGING_STYLE_EXPANDED,
            ),
            selectedItem = viewModel.islandBatteryChargingStyle.value,
            onItemSelected = viewModel::setIslandBatteryChargingStyle,
            labelProvider = {
                when (it) {
                    IslandSettings.ISLAND_CHARGING_STYLE_MINIMAL -> minimalLabel
                    IslandSettings.ISLAND_CHARGING_STYLE_EXPANDED -> expandedLabel
                    else -> compactLabel
                }
            },
            title = R.string.island_charging_style_title,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
