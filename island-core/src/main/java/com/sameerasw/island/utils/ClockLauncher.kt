package com.sameerasw.island.utils

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

object ClockLauncher {
    private val SAMSUNG_CLOCK_PACKAGES = listOf("com.sec.android.app.clockpackage", "com.samsung.android.app.clockface")

    fun open(context: Context) {
        val samsungClock = SAMSUNG_CLOCK_PACKAGES.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
        try {
            val intent = samsungClock ?: Intent(AlarmClock.ACTION_SHOW_ALARMS)
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }
}
