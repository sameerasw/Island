package com.sameerasw.island.utils

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.os.Build
import android.os.Handler
import android.os.PowerManager
import android.view.accessibility.AccessibilityNodeInfo

// On the lock screen the shade shares the keyguard's window, so no window changes when it opens and its
// views have to be looked for instead
class KeyguardShadeWatcher(
    private val service: AccessibilityService,
    private val handler: Handler,
    private val onChanged: () -> Unit,
) {
    private val scan = Runnable { scanNow() }

    @Volatile
    var isOpen = false
        private set

    // Opening the shade starts with a touch, which the island sees as an outside touch
    fun onTouch() {
        handler.removeCallbacks(scan)
        SCAN_DELAYS_MS.forEach { handler.postDelayed(scan, it) }
    }

    fun reset() {
        handler.removeCallbacks(scan)
        isOpen = false
    }

    private fun scanNow() {
        val open = runCatching {
            service.getSystemService(PowerManager::class.java).isInteractive &&
                service.getSystemService(KeyguardManager::class.java).isKeyguardLocked &&
                isShadeOpen()
        }.getOrDefault(false)
        // The island steps aside meanwhile, so no touch will tell when the shade closes
        if (open) handler.postDelayed(scan, RECHECK_MS)
        if (open != isOpen) {
            isOpen = open
            onChanged()
        }
    }

    private fun isShadeOpen(): Boolean {
        val roots = service.windows.mapNotNull { it.root }.filter { it.packageName?.toString() == SYSTEM_UI }
        // No content change events reach the service, so cached nodes go stale between scans
        val canClear = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        for (root in roots) {
            if (canClear) {
                service.clearCachedSubtree(root)
                root.refresh()
            }
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited < MAX_NODES) {
                val node = queue.removeFirst()
                visited++
                if (!canClear) node.refresh()
                if (!node.isVisibleToUser) continue
                val id = node.viewIdResourceName?.substringAfter(":id/").orEmpty()
                if (SHADE_MARKERS.any { id.contains(it) }) return true
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { queue.add(it) }
                }
            }
        }
        return false
    }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
        const val MAX_NODES = 600
        const val RECHECK_MS = 500L
        val SCAN_DELAYS_MS = longArrayOf(150L, 450L, 900L, 1500L)
        val SHADE_MARKERS = listOf("element:shade", "element:quickSettings", "shade_header_root", "quick_qs_panel", "quick_settings_panel")
    }
}
