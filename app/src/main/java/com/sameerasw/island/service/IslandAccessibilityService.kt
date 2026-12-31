package com.sameerasw.island.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.sameerasw.island.bridge.EssentialsBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.duo.DuoController
import com.sameerasw.island.utils.BiometricPromptDetector
import com.sameerasw.island.utils.BubbleWindowDetector
import com.sameerasw.island.utils.KeyguardShadeWatcher
import com.sameerasw.island.utils.UnlockGrace
import com.sameerasw.island.utils.VolumePanelDetector
import java.util.concurrent.atomic.AtomicBoolean

class IslandAccessibilityService : AccessibilityService() {
    private var coordinator: IslandCoordinator? = null
    private var duo: DuoController? = null

    private val keyguardManager by lazy { getSystemService(KeyguardManager::class.java) }
    private val powerManager by lazy { getSystemService(PowerManager::class.java) }

    private val windowThread = HandlerThread("island-windows").apply { start() }
    private val windowHandler = Handler(windowThread.looper)
    private val uiHandler = Handler(Looper.getMainLooper())
    private val scanQueued = AtomicBoolean(false)
    private val resolvingPackage = AtomicBoolean(false)
    private val recheckShade = Runnable { requestWindowScan() }

    private val unlockGrace = UnlockGrace(windowHandler, ::requestWindowScan)
    private val keyguardShade by lazy { KeyguardShadeWatcher(this, windowHandler, ::requestWindowScan) }

    private val settings by lazy { IslandSettings(this) }
    private var dismissed = false
    private var settingsRegistered = false
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == IslandSettings.KEY_ISLAND_ENABLED || key == IslandSettings.KEY_ISLAND_DISMISSIBLE) reportState()
    }

    private var receiverRegistered = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> {
                    unlockGrace.onScreenOn(keyguardManager.isKeyguardLocked)
                    duo?.setScreenOff(false)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    keyguardShade.reset()
                    setShadeExpanded(false)
                    duo?.setScreenOff(true)
                }
                Intent.ACTION_USER_PRESENT -> {
                    unlockGrace.onUserPresent()
                    duo?.onUserPresent()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        SharedOverlayWindow.revalidate()
        coordinator?.restart() ?: run {
            coordinator = IslandCoordinator(this).apply {
                onVisibilityChanged = LiveUpdateSnoozer::onIslandVisibility
                onDismissedChanged = {
                    dismissed = it
                    duo?.setIslandDismissed(it)
                    reportState()
                }
                onCameraOccupiedChanged = { duo?.setIslandVisible(it) }
                onExpandedChanged = { duo?.setIslandExpanded(it) }
                onLauncherChanged = { duo?.setOnLauncher(it) }
                onTouchOutside = { if (powerManager.isInteractive && keyguardManager.isKeyguardLocked) keyguardShade.onTouch() }
            }
        }
        duo?.restart() ?: run {
            duo = DuoController(this, openBrief = ::openBrief, showIsland = ::showDismissed)
        }
        if (!settingsRegistered) {
            settings.registerOnSharedPreferenceChangeListener(settingsListener)
            settingsRegistered = true
        }
        reportState()
        EssentialsBridge.connect()
        if (!receiverRegistered) {
            registerReceiver(
                screenReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_USER_PRESENT)
                },
            )
            receiverRegistered = true
        }
        requestWindowScan()
        resolveActivePackage()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val packageName = event.packageName
            ?.toString()
            ?.takeIf { event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED && it != "android" }
        if (packageName != null) coordinator?.onForegroundPackage(packageName)
        resolveActivePackage()
        requestWindowScan()
        windowHandler.removeCallbacks(recheckShade)
        windowHandler.postDelayed(recheckShade, SHADE_RECHECK_MS)
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        coordinator?.onConfigurationChanged()
        duo?.onConfigurationChanged()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        if (receiverRegistered) unregisterReceiver(screenReceiver)
        settings.unregisterOnSharedPreferenceChangeListener(settingsListener)
        windowHandler.removeCallbacksAndMessages(null)
        windowThread.quitSafely()
        uiHandler.removeCallbacksAndMessages(null)
        coordinator?.onDestroy()
        duo?.destroy()
        duo = null
        LiveUpdateSnoozer.release()
        coordinator = null
        EssentialsBridge.reportState(running = false, dismissible = false, dismissed = false)
        super.onDestroy()
    }

    fun openBrief() {
        coordinator?.openBriefIfEnabled()
    }

    fun openHub() {
        coordinator?.openHub()
    }

    fun showSwipeHint(shown: Boolean, expandsApp: Boolean, proximity: Float) {
        coordinator?.showSwipeHint(shown, expandsApp, proximity)
    }

    fun showDismissed() {
        coordinator?.showDismissed()
    }

    fun onBridgeChanged() {
        coordinator?.onBridgeChanged()
        duo?.onBridgeChanged()
    }

    private fun reportState() = EssentialsBridge.reportState(
        running = settings.isIslandEnabled(),
        dismissible = settings.isIslandDismissibleEnabled(),
        dismissed = dismissed,
    )

    private fun resolveActivePackage() {
        if (!resolvingPackage.compareAndSet(false, true)) return
        windowHandler.post {
            resolvingPackage.set(false)
            val packageName = runCatching {
                windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }?.root?.packageName
                    ?: rootInActiveWindow?.packageName
                    ?: windows.firstOrNull { it.isFocused }?.root?.packageName
            }.getOrNull()?.toString()
            if (packageName != null) uiHandler.post { coordinator?.onForegroundPackage(packageName) }
        }
    }

    private fun requestWindowScan() {
        if (scanQueued.compareAndSet(false, true)) windowHandler.post(scanWindows)
    }

    private val scanWindows = Runnable {
        scanQueued.set(false)
        val snapshot = runCatching { windows }.getOrNull().orEmpty()
        val fullscreen = runCatching { isFullscreen(snapshot) }.getOrNull()
        val shadeExpanded = runCatching {
            val locked = keyguardManager.isKeyguardLocked
            val unlocking = unlockGrace.isActive(
                locked,
                snapshot.any { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused },
            )
            powerManager.isInteractive &&
                if (locked) keyguardShade.isOpen else !unlocking && isShadeVisible(snapshot)
        }.getOrDefault(false)
        uiHandler.post {
            fullscreen?.let {
                coordinator?.setFullscreen(it)
                duo?.setFullscreen(it)
            }
            setShadeExpanded(shadeExpanded)
        }
    }

    private fun setShadeExpanded(expanded: Boolean) {
        coordinator?.setShadeExpanded(expanded)
        duo?.setShadeExpanded(expanded)
    }

    private fun isShadeVisible(windows: List<AccessibilityWindowInfo>): Boolean {
        val screenHeight = resources.displayMetrics.heightPixels
        val bounds = Rect()
        return windows.any { window ->
            if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM || VolumePanelDetector.isVolumePanel(window)) return@any false
            val title = window.title?.toString().orEmpty()
            val titled = SHADE_WINDOW_TITLES.any { title.contains(it, ignoreCase = true) }
            window.getBoundsInScreen(bounds)
            bounds.height() >= screenHeight * (if (titled) 0.2f else 0.4f) &&
                (titled || !BubbleWindowDetector.isBubbleWindow(window) && !BiometricPromptDetector.isBiometricPrompt(this, window))
        }
    }

    private fun isFullscreen(windows: List<AccessibilityWindowInfo>): Boolean? {
        val apps = windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        val app = apps.firstOrNull { it.isFocused } ?: apps.firstOrNull() ?: return null
        val bounds = Rect().also(app::getBoundsInScreen)
        val metrics = resources.displayMetrics
        return bounds.width() >= metrics.widthPixels && bounds.height() >= metrics.heightPixels &&
            windows.none { it.type == AccessibilityWindowInfo.TYPE_SYSTEM }
    }

    companion object {
        private val SHADE_WINDOW_TITLES = listOf("NotificationShade", "Notification shade", "Quick settings", "QuickSettings")
        private const val SHADE_RECHECK_MS = 300L

        @Volatile
        var instance: IslandAccessibilityService? = null
            private set
    }
}
