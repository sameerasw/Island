package com.sameerasw.island.utils

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

// The face or fingerprint prompt is a full screen System UI window, so it looks like an untitled shade
object BiometricPromptDetector {
    private const val SYSTEM_UI = "com.android.systemui"
    private const val MAX_NODES = 300

    private val PROMPT_IDS = setOf(
        "biometric_prompt_constraint_layout",
        "biometric_icon",
        "biometric_scrollview",
        "biometric_prompt_udfps_accessibility_overlay",
        "button_use_credential",
        "auth_credential_container",
        "auth_credential_header",
        "compose_credential_view",
    )

    fun isBiometricPrompt(service: AccessibilityService, window: AccessibilityWindowInfo): Boolean {
        if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM) return false
        // Android 17 hides the prompt's views from accessibility services but keeps the window's title
        val root = window.root ?: return !window.title.isNullOrBlank()
        if (root.packageName?.toString() != SYSTEM_UI) return false
        // The prompt lays out its views after the window shows up, so the cached first look is stale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            service.clearCachedSubtree(root)
            root.refresh()
        }
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            val id = node.viewIdResourceName?.substringAfter(":id/")
            if (id != null && id in PROMPT_IDS) return true
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return false
    }
}
