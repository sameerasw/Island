package com.sameerasw.island.utils

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.sameerasw.island.bridge.SystemBridge

object MediaOutputSwitcher {
    fun open(context: Context) {
        if (SystemBridge.current.openMediaOutput()) return
        val panel = Intent(Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val bluetooth = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || runCatching { context.startActivity(panel) }.isFailure) {
            runCatching { context.startActivity(bluetooth) }
        }
    }
}
