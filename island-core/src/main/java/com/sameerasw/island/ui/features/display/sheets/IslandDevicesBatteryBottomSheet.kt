package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.SettingsSlot
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.viewmodels.IslandViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandDevicesBatteryBottomSheet(
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_devices_battery_title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            IslandBatteryOptions(
                viewModel = viewModel,
                onlyLow = viewModel.isIslandDevicesBatteryOnlyLow.value,
                onOnlyLowChange = viewModel::setIslandDevicesBatteryOnlyLow,
                devices = true,
            )

            IslandDeviceAlertOptions()
            IslandHost.current.extras.Settings(SettingsSlot.DEVICES)
            IslandVisibilityOptions("devices")
        }
    }
}
