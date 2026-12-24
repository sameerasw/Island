package com.sameerasw.island.utils

import android.view.accessibility.AccessibilityWindowInfo

object BubbleWindowDetector {
    private const val SYSTEM_UI = "com.android.systemui"
    private val BUBBLE_IDS =
        listOf("bubble_expanded_view", "bubble_view", "bubble_overflow_button", "bubble_bar_expanded_view")
            .map { "$SYSTEM_UI:id/$it" }

    fun isBubbleWindow(window: AccessibilityWindowInfo): Boolean {
        if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM) return false
        val root = window.root ?: return false
        if (root.packageName?.toString() != SYSTEM_UI) return false
        return BUBBLE_IDS.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }
    }
}
