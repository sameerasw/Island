package com.sameerasw.island

import android.app.Activity
import android.service.notification.NotificationListenerService
import android.service.quicksettings.TileService
import com.sameerasw.island.data.IslandSettings

// What the app that contains the island provides
class IslandHost(
    val versionName: String,
    val versionCode: Int,
    val mainActivity: Class<out Activity>,
    val notificationListener: Class<out NotificationListenerService>,
    val islandTile: Class<out TileService>,
    val duoTile: Class<out TileService>,
    val preferencesName: String = IslandSettings.PREFS_NAME,
    val isEssentials: Boolean = false,
    // False when the island and Duo are left out of the host
    val hasOverlay: Boolean = true,
    val extras: IslandExtras = NoExtras,
) {
    companion object {
        lateinit var current: IslandHost
    }
}
