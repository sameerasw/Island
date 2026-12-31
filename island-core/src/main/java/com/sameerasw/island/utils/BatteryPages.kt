package com.sameerasw.island.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import com.sameerasw.island.bridge.api.IslandBridgeContract

object BatteryPages {
    private const val ESSENTIALS_PAGE = "com.sameerasw.essentials.ui.activities.BatteryDetailsActivity"
    private const val DEVICE_DETAILS = "com.android.settings.BLUETOOTH_DEVICE_DETAIL_SETTINGS"

    fun essentials(context: Context): Intent? {
        if (context.packageName in IslandBridgeContract.HOST_PACKAGES) return null
        return IslandBridgeContract.HOST_PACKAGES
            .map { Intent().setComponent(ComponentName(it, ESSENTIALS_PAGE)) }
            .firstOrNull { it.resolveActivity(context.packageManager) != null }
    }

    fun openBluetoothDevice(context: Context, address: String) {
        val details = Intent(DEVICE_DETAILS)
            .putExtra(":settings:show_fragment_args", Bundle().apply { putString("device_address", address) })
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(details) }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
