package com.sameerasw.island.plugins.timebattery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.sameerasw.island.R
import kotlin.math.abs

data class ChargingDetails(
    val level: Int,
    val limited: Boolean,
    val full: Boolean,
    val onHold: Boolean,
    val msToFull: Long?,
    val currentMa: Int?,
    val voltageMv: Int?,
    val temperatureC: Float?,
    val sourceRes: Int?,
) {
    val powerW: Float? get() = if (currentMa != null && voltageMv != null) currentMa / 1000f * (voltageMv / 1000f) else null
}

private val currentScale = CurrentScale()

fun readChargingDetails(context: Context, settled: Boolean = true): ChargingDetails? {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val status = readBatteryStatus(context, intent) ?: return null
    if (plugged == 0) return null
    val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val full = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_FULL || status.level >= 100
    val onHold = !full && !status.limited && !status.charging
    val drawing = settled && !full && !status.limited && !onHold
    return ChargingDetails(
        level = status.level,
        limited = status.limited,
        full = full,
        onHold = onHold,
        msToFull = if (drawing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { manager?.computeChargeTimeRemaining() }.getOrNull()?.takeIf { it > 0 }
        } else {
            null
        },
        currentMa = manager?.property(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)?.let { if (drawing) currentScale.toMa(it) else 0 },
        voltageMv = voltageToMv(intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)),
        temperatureC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0).takeIf { it != 0 }?.let { it / 10f },
        sourceRes = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> R.string.island_charging_source_ac
            BatteryManager.BATTERY_PLUGGED_USB -> R.string.island_charging_source_usb
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> R.string.island_charging_source_wireless
            BatteryManager.BATTERY_PLUGGED_DOCK -> R.string.island_charging_source_dock
            else -> null
        },
    )
}

private fun BatteryManager.property(id: Int): Int? =
    runCatching { getIntProperty(id) }.getOrNull()?.takeIf { it != Int.MIN_VALUE }

internal class CurrentScale {
    private var microamps = false

    fun toMa(raw: Int): Int {
        val amount = abs(raw)
        if (amount >= MAX_PLAUSIBLE_MA) microamps = true
        return if (microamps) amount / 1000 else amount
    }
}

internal fun voltageToMv(raw: Int): Int? = when {
    raw <= 0 -> null
    raw < 100 -> raw * 1000
    else -> raw
}

private const val MAX_PLAUSIBLE_MA = 10_000
