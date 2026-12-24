package com.sameerasw.island.utils.battery

import android.content.Context
import com.sameerasw.island.bridge.SystemBridge

object ChargeLimitUtil {
    private const val SHIELD_LEVEL = 78

    fun isShielded(context: Context, level: Int, charging: Boolean): Boolean =
        charging && level >= SHIELD_LEVEL && SystemBridge.current.isChargeLimited()
}
