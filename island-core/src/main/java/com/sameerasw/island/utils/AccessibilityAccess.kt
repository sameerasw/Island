package com.sameerasw.island.utils

import android.content.Context
import android.content.Intent
import android.provider.Settings

object AccessibilityAccess {
    // AccessibilityManager leaves out services that are still connecting, which is always the case on a cold start
    fun isGranted(context: Context): Boolean =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty()
            .split(':')
            .any { it.startsWith("${context.packageName}/") }

    fun openSettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
