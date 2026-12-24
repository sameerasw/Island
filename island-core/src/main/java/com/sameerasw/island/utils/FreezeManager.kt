package com.sameerasw.island.utils

import android.content.Context
import com.sameerasw.island.bridge.SystemBridge

object FreezeManager {
    fun isAppFrozen(context: Context, packageName: String): Boolean = SystemBridge.current.isAppFrozen(packageName)

    fun unfreezeApp(context: Context, packageName: String): Boolean = SystemBridge.current.unfreezeApp(packageName)
}
