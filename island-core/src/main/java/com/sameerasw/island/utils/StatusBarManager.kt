package com.sameerasw.island.utils

import android.content.Context
import com.sameerasw.island.bridge.SystemBridge

object StatusBarManager {
    const val FLAG_SYSTEM_ICONS = "system-icons"
    const val FLAG_CLOCK = "clock"
    const val FLAG_NOTIFICATION_ICONS = "notification-icons"

    private val requests = HashMap<String, Set<String>>()
    private var applied = emptySet<String>()

    @Synchronized
    fun requestDisable(context: Context, requesterId: String, flags: Set<String>) {
        requests[requesterId] = flags
        apply()
    }

    @Synchronized
    fun requestRestore(context: Context, requesterId: String) {
        requests.remove(requesterId)
        apply()
    }

    private fun apply() {
        val flags = requests.values.flatten().toSet()
        if (flags == applied) return
        applied = flags
        SystemBridge.current.hideStatusBar(flags)
    }
}
