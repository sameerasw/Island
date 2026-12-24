package com.sameerasw.island.utils

import android.content.Context
import androidx.annotation.Keep
import com.sameerasw.island.bridge.SystemBridge

object BluetoothBatteryUtils {
    @Keep
    data class BluetoothDeviceBattery(
        val name: String,
        val level: Int,
        val address: String,
        val left: Int? = null,
        val right: Int? = null,
        val case: Int? = null,
    ) {
        val hasParts: Boolean get() = left != null || right != null || case != null
    }

    fun getPairedDevicesBattery(context: Context): List<BluetoothDeviceBattery> = SystemBridge.current.bluetoothBatteries()
}
