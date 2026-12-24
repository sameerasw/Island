package com.sameerasw.island.ui.features.display.sheets

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.compose.foundation.layout.padding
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
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.BluetoothDeviceIcons
import com.sameerasw.island.utils.BluetoothDeviceOrder
import com.sameerasw.island.utils.HapticUtil

private class AlertDevice(val address: String, val name: String)

@Composable
internal fun IslandDeviceAlertOptions() {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    val devices = remember { alertDevices(context) }
    val listed = remember(devices) { devices.map { it.address } }
    var version by remember { mutableStateOf(0) }

    TranslatableText(
        stringResId = R.string.island_devices_alerts_title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp),
    )
    RoundedCardContainer(modifier = Modifier, spacing = 2.dp, cornerRadius = 24.dp) {
        devices.forEach { device ->
            IconToggleItem(
                iconRes = BluetoothDeviceIcons.resolve(context, device.address, device.name),
                title = device.name,
                isChecked = version.let { settings.isIslandDeviceAlertEnabled(device.address) },
                onCheckedChange = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    settings.setIslandDeviceAlert(device.address, it, listed)
                    version++
                },
            )
        }
        IconToggleItem(
            iconRes = R.drawable.rounded_add_24,
            title = stringResource(R.string.island_devices_alerts_new),
            modifier = Modifier.link("devices_alerts_new"),
            isChecked = version.let { settings.isIslandDeviceAlertNewEnabled() },
            onCheckedChange = {
                HapticUtil.performVirtualKeyHaptic(view)
                settings.setIslandDeviceAlertNew(it, listed)
                version++
            },
        )
    }
}

// The same devices the plugin can announce: shown in Batteries and not a computer
private fun alertDevices(context: Context): List<AlertDevice> = try {
    val bonded = context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty()
        .filter { it.bluetoothClass?.majorDeviceClass != BluetoothClass.Device.Major.COMPUTER }
        .associateBy { it.address }
    BluetoothDeviceOrder.visibleAddresses(context, bonded.keys.toList()).mapNotNull { address ->
        bonded[address]?.let { AlertDevice(address, it.alias ?: it.name ?: context.getString(R.string.island_devices_unknown)) }
    }
} catch (_: SecurityException) {
    emptyList()
}
