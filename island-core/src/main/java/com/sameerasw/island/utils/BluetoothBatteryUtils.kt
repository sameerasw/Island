package com.sameerasw.island.utils

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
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

    fun getPairedDevicesBattery(context: Context): List<BluetoothDeviceBattery> =
        SystemBridge.current.bluetoothBatteries().ifEmpty { readPairedDevices(context) }

    // Hidden but open to apps with BLUETOOTH_CONNECT
    fun levelOf(device: BluetoothDevice): Int? =
        runCatching { BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as Int }
            .getOrNull()
            ?.takeIf { it >= 0 }

    @SuppressLint("MissingPermission")
    private fun readPairedDevices(context: Context): List<BluetoothDeviceBattery> = runCatching {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty().mapNotNull { device ->
            val level = levelOf(device) ?: return@mapNotNull null
            BluetoothDeviceBattery(device.alias ?: device.name ?: "Unknown", level, device.address)
        }
    }.getOrDefault(emptyList())
}
