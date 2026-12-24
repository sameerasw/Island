package com.sameerasw.island

import android.app.Activity
import android.service.notification.NotificationListenerService
import android.service.quicksettings.TileService

// What the app that contains the island provides
class IslandHost(
    val versionName: String,
    val versionCode: Int,
    val mainActivity: Class<out Activity>,
    val notificationListener: Class<out NotificationListenerService>,
    val islandTile: Class<out TileService>,
    val duoTile: Class<out TileService>,
) {
    companion object {
        lateinit var current: IslandHost
    }
}
