package com.sameerasw.island.ui.features.display.sheets

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.SettingsSlot
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandSignalOptionsBottomSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    var activity by remember { mutableStateOf(settings.isIslandNetworkActivityEnabled()) }
    var vpn by remember { mutableStateOf(settings.isIslandNetworkVpnEnabled()) }
    var enabled by remember { mutableStateOf(settings.isIslandShowSignalEnabled()) }
    var showMode by remember { mutableStateOf(settings.isIslandSignalShowModeEnabled()) }
    val canReadMode = IslandHost.current.isEssentials || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var lowOnly by remember { mutableStateOf(settings.isIslandSignalLowOnlyEnabled()) }
    var wifi by remember { mutableStateOf(settings.isIslandSignalWifiEnabled()) }

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_signal_options_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_android_wifi_3_bar_24,
                    title = stringResource(R.string.island_network_activity_title),
                    modifier = Modifier.link("network_activity"),
                    isChecked = activity,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        activity = it
                        settings.setIslandNetworkActivityEnabled(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_vpn_key_24,
                    title = stringResource(R.string.icon_vpn),
                    modifier = Modifier.link("icon_vpn"),
                    usesEssentials = true,
                    isChecked = vpn,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        vpn = it
                        settings.setIslandNetworkVpnEnabled(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_signal_cellular_alt_24,
                    title = stringResource(R.string.island_show_signal_title),
                    modifier = Modifier.link("show_signal"),
                    isChecked = enabled,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        enabled = it
                        settings.setIslandShowSignalEnabled(it)
                    },
                )
                if (enabled && canReadMode) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_signal_cellular_alt_24,
                        title = stringResource(R.string.island_signal_show_mode_title),
                        modifier = Modifier.link("signal_show_mode"),
                        isChecked = showMode,
                        onCheckedChange = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showMode = it
                            settings.setIslandSignalShowModeEnabled(it)
                        },
                    )
                }
                IconToggleItem(
                    iconRes = R.drawable.rounded_android_wifi_3_bar_24,
                    title = stringResource(R.string.island_signal_wifi_title),
                    modifier = Modifier.link("signal_wifi"),
                    isChecked = wifi,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        wifi = it
                        settings.setIslandSignalWifiEnabled(it)
                    },
                )
                if (enabled || wifi) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_android_cell_dual_5_bar_alert_24,
                        title = stringResource(R.string.island_signal_low_only_title),
                        modifier = Modifier.link("signal_low_only"),
                        isChecked = lowOnly,
                        onCheckedChange = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            lowOnly = it
                            settings.setIslandSignalLowOnlyEnabled(it)
                        },
                    )
                }
            }

            if (enabled) IslandHost.current.extras.Settings(SettingsSlot.SIGNAL)
            IslandVisibilityOptions("network")
        }
    }
}
