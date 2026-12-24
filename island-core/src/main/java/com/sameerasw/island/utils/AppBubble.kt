package com.sameerasw.island.utils

import android.content.Context
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppBubble {
    fun isAvailable(context: Context): Boolean =
        SystemBridge.current.supports(IslandBridgeContract.FEATURE_BUBBLES)

    suspend fun open(context: Context, packageName: String): Boolean =
        withContext(Dispatchers.IO) { SystemBridge.current.openAsBubble(packageName) }
}
