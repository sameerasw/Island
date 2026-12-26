package com.sameerasw.island.utils

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.sameerasw.island.bridge.SystemBridge

object MediaOutputSwitcher {
    private const val ACTION_VOLUME_PANEL = "com.android.systemui.action.LAUNCH_VOLUME_PANEL_DIALOG"
    private const val SYSTEMUI = "com.android.systemui"

    fun open(context: Context) {
        if (SystemBridge.current.openMediaOutput()) return
        if (sendToSystemUi(context)) return
        val panel = Intent(Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val bluetooth = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || runCatching { context.startActivity(panel) }.isFailure) {
            runCatching { context.startActivity(bluetooth) }
        }
    }

    private fun sendToSystemUi(context: Context): Boolean {
        val intent = Intent(ACTION_VOLUME_PANEL).setPackage(SYSTEMUI)
        val visible =
            runCatching { context.packageManager.queryBroadcastReceivers(intent, 0).isNotEmpty() }.getOrDefault(false)
        return visible && runCatching { context.sendBroadcast(intent) }.isSuccess
    }
}
