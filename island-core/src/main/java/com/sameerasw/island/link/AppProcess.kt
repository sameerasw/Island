package com.sameerasw.island.link

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.sameerasw.island.IslandHost
import java.io.File

// The settings app runs apart from the pill, so closing it frees its memory while the pill stays
object AppProcess {
    private const val SUFFIX = ":app"

    val isSettingsApp: Boolean by lazy { currentName().endsWith(SUFFIX) }

    fun preferences(context: Context): SharedPreferences =
        if (isSettingsApp) IslandLink.preferences(context) else context.getSharedPreferences(IslandHost.current.preferencesName, Context.MODE_PRIVATE)

    private fun currentName(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            runCatching { File("/proc/self/cmdline").readText().trim('\u0000', ' ') }.getOrDefault("")
        }
}
