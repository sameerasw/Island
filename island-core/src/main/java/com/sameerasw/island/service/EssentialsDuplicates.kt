package com.sameerasw.island.service

import com.sameerasw.island.bridge.api.IslandBridgeContract

object EssentialsDuplicates {
    private const val LIVE_UPDATES = "live_updates"
    private const val FLASHLIGHT = "flashlight_live_update"
    private val providerChannels = setOf("caffeinate_live", "location_reached_live")

    fun matches(
        packageName: String,
        channelId: String?,
        showsFlashlight: () -> Boolean,
        showsProvider: () -> Boolean,
    ): Boolean {
        if (packageName !in IslandBridgeContract.HOST_PACKAGES) return false
        return when (channelId) {
            LIVE_UPDATES -> true
            FLASHLIGHT -> showsFlashlight()
            in providerChannels -> showsProvider()
            else -> false
        }
    }
}
