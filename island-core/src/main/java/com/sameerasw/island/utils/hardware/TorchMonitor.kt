package com.sameerasw.island.utils

import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn

data class TorchState(val cameraId: String, val on: Boolean, val level: Int, val maxLevel: Int) {
    val adjustable: Boolean get() = maxLevel > 1
    val percent: Int get() = (level * 100f / maxLevel.coerceAtLeast(1)).toInt().coerceIn(1, 100)
}

// One callback for everything that shows the flashlight, registered only while something does
object TorchMonitor {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var shared: StateFlow<TorchState?>? = null

    fun states(context: Context): StateFlow<TorchState?> = synchronized(this) {
        shared ?: watch(context.applicationContext)
            .stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)
            .also { shared = it }
    }

    private fun watch(context: Context): Flow<TorchState?> = callbackFlow {
        val id = if (DeviceUtils.isTorchAccessRestricted()) null else FlashlightUtil.warmUp(context)
        val manager = context.getSystemService(CameraManager::class.java)
        if (id == null || manager == null) {
            awaitClose()
            return@callbackFlow
        }
        val maxLevel = FlashlightUtil.getMaxLevel(context, id)
        val callback = object : CameraManager.TorchCallback() {
            private var on = false

            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId != id) return
                on = enabled
                trySend(TorchState(id, enabled, if (enabled) FlashlightUtil.getCurrentLevel(context, id) else 0, maxLevel))
            }

            @RequiresApi(Build.VERSION_CODES.TIRAMISU)
            override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
                if (cameraId == id) trySend(TorchState(id, on, newStrengthLevel, maxLevel))
            }
        }
        runCatching { manager.registerTorchCallback(callback, Handler(Looper.getMainLooper())) }
        awaitClose { runCatching { manager.unregisterTorchCallback(callback) } }
    }
}
