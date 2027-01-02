package com.sameerasw.island.duo

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.sameerasw.island.IslandHost
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.gestures.CompactGestureController
import com.sameerasw.island.gestures.GestureActions
import com.sameerasw.island.service.SharedOverlayWindow
import com.sameerasw.island.ui.IslandColorBridge
import com.sameerasw.island.ui.IslandSurfaceBridge
import com.sameerasw.island.utils.ForceInvertUtils
import kotlin.math.roundToInt

// The ring around the camera, drawn in the island's window
class DuoController(
    private val service: AccessibilityService,
    private val openBrief: () -> Unit,
    private val showIsland: () -> Unit,
) : SharedPreferences.OnSharedPreferenceChangeListener {
    private val settings = IslandSettings(service)
    private val handler = Handler(Looper.getMainLooper())
    private val wm = service.getSystemService(WindowManager::class.java)
    private val displays = service.getSystemService(DisplayManager::class.java)
    private val keyguard = service.getSystemService(KeyguardManager::class.java)
    private val density get() = service.resources.displayMetrics.density

    private var view: DuoOverlayView? = null
    private var feed: DuoFeed? = null
    private var gestures: DuoGestures? = null
    private var touchView: View? = null

    private var islandVisible = false
    private var islandExpanded = false
    private var islandDismissed = false
    private var shadeExpanded = false
    private var fullscreen = false
    private var screenOff = false
    private var onLauncher = false

    private val apply = Runnable(::applyState)
    private var reported: Pair<Boolean, Boolean>? = null
    private var lastRotation = -1
    private var lastProfile: String? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit

        override fun onDisplayRemoved(displayId: Int) = Unit

        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            val display = displays.getDisplay(displayId) ?: return
            setScreenOff(display.state == Display.STATE_OFF || display.state == Display.STATE_DOZE || display.state == Display.STATE_DOZE_SUSPEND)
            val profile = settings.getDisplayProfileId()
            if (display.rotation == lastRotation && profile == lastProfile) return
            update()
            // The cutout settles slightly after a fold
            if (profile != lastProfile) handler.postDelayed(apply, FOLD_SETTLE_MS)
        }
    }

    init {
        settings.registerOnSharedPreferenceChangeListener(this)
        update()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences?, key: String?) {
        val base = key?.substringBefore('@')
        if (base == null || base.startsWith("duo_") || base in RELATED_KEYS) update()
    }

    // Another app is showing Duo
    var isYielding = false
        set(value) {
            if (field == value) return
            field = value
            update()
        }

    fun update() {
        handler.removeCallbacks(apply)
        handler.post(apply)
    }

    fun onBridgeChanged() {
        view?.renewContrast()
        update()
    }

    fun restart() {
        remove(animate = false)
        update()
    }

    fun destroy() {
        settings.unregisterOnSharedPreferenceChangeListener(this)
        handler.removeCallbacksAndMessages(null)
        remove(animate = false)
        SystemBridge.current.reportDuo(running = false, available = false)
    }

    fun setIslandVisible(visible: Boolean) = onMain {
        islandVisible = visible
        view?.let {
            it.isYieldingToIsland = yieldsToIsland()
            it.islandColor = matchedIslandColor()
            applyIslandOutline(it)
        }
    }

    fun setIslandExpanded(expanded: Boolean) = onMain {
        islandExpanded = expanded
        view?.isYieldingToIsland = yieldsToIsland()
    }

    fun setIslandDismissed(dismissed: Boolean) = onMain {
        islandDismissed = dismissed
        view?.isYieldingToIsland = yieldsToIsland()
        if (settings.isDuoOnlyWhenIslandDismissed()) update()
    }

    fun setShadeExpanded(expanded: Boolean) {
        if (shadeExpanded == expanded) return
        shadeExpanded = expanded
        view?.isShadeHidden = hidesForShade()
    }

    fun setFullscreen(value: Boolean) {
        if (fullscreen == value) return
        fullscreen = value
        view?.isFullscreen = hidesInFullscreen()
        if (settings.isDuoKeepInFullscreenEnabled()) update()
    }

    fun setScreenOff(off: Boolean) {
        if (screenOff == off) return
        screenOff = off
        applyLock()
    }

    fun onUserPresent() = applyLock()

    fun setOnLauncher(value: Boolean) {
        if (onLauncher == value) return
        onLauncher = value
        view?.showTime = showsTime()
    }

    fun onConfigurationChanged() = update()

    fun cameraCenterX(): Float? = view?.cameraCenterX?.takeIf { it > 0f }

    private fun applyLock() {
        view?.let {
            it.isScreenOff = screenOff
            it.isLockedHidden = hidesWhenLocked()
            it.showTime = showsTime()
        }
    }

    // The island reports from its own frame callbacks
    private fun onMain(block: () -> Unit) {
        handler.post(block)
    }

    private fun isLocked() = keyguard?.isKeyguardLocked == true

    private fun hidesWhenLocked() = settings.isDuoHideWhenLockedEnabled() && isLocked()

    private fun hidesForShade() = shadeExpanded && settings.isDuoHideOnShadeEnabled()

    private fun hidesInFullscreen() = fullscreen && !settings.isDuoKeepInFullscreenEnabled()

    private fun showsTime() = settings.isDuoShowTimeEnabled() &&
        (!onLauncher || !settings.isDuoHideTimeOnLauncherEnabled() || screenOff || isLocked())

    private fun yieldsToIsland(): Boolean {
        val dynamic = settings.getDuoIslandCombinedMode() == IslandSettings.DUO_ISLAND_COMBINED_MODE_DYNAMIC
        return (settings.isDuoIslandCombined() && if (dynamic) islandExpanded else islandVisible) ||
            (settings.isDuoOnlyWhenIslandDismissed() && !islandDismissed)
    }

    private fun matchedIslandColor(): Int? =
        if (islandVisible && settings.isDuoMatchIslandColorsEnabled()) IslandColorBridge.color else null

    private fun applyIslandOutline(target: DuoOverlayView) {
        if (!islandVisible || !settings.isIslandBorderOutlineEnabled() || !settings.isDuoOutlineEnabled()) {
            target.islandOutlineColor = null
            return
        }
        target.islandOutlineColor = colorOf(settings.getIslandBorderOutlineColor())
            ?: Color.parseColor(IslandSettings.ISLAND_BORDER_OUTLINE_DEFAULT_COLOR)
        target.islandOutlineThicknessPx = settings.getIslandBorderOutlineThickness().coerceIn(0.5f, 5f) * density
    }

    private fun colorOf(hex: String): Int? = runCatching { Color.parseColor(hex) }.getOrNull()

    private fun applyState() {
        val enabled = settings.isDuoEnabled() && !isYielding
        val report = enabled to settings.isDuoAvailable()
        if (report != reported) {
            reported = report
            SystemBridge.current.reportDuo(report.first, report.second)
        }
        if (!enabled) {
            remove(animate = true)
            return
        }
        val placement = DuoPlacement.resolve(wm, settings)
        @Suppress("DEPRECATION")
        lastRotation = wm.defaultDisplay.rotation
        lastProfile = settings.getDisplayProfileId()

        val target = view ?: createView() ?: return
        applyLook(target, placement)
        val hidden = settings.isFoldableDevice() && settings.isDuoHiddenInCurrentOrientation()
        target.visibility = if (hidden) View.GONE else View.VISIBLE
        target.invalidate()
        val reach = placement.centerY + placement.ringReach(settings, density) + REACH_MARGIN_DP * density
        SharedOverlayWindow.setReach(SharedOverlayWindow.Layer.Duo, reach.roundToInt())
        feed?.refresh()
        applyTouch(target, placement, hidden)
    }

    private fun createView(): DuoOverlayView? {
        val created = DuoOverlayView(service)
        ForceInvertUtils.optOut(created)
        created.playEnter()
        if (!SharedOverlayWindow.attach(service, wm, SharedOverlayWindow.Layer.Duo, created)) return null
        view = created
        feed = DuoFeed(service, settings, created, handler).also { it.start() }
        displays.registerDisplayListener(displayListener, handler)
        IslandColorBridge.listener = { onMain { view?.islandColor = matchedIslandColor() } }
        IslandSurfaceBridge.listener = {
            onMain {
                view?.isIslandExpanded = IslandSurfaceBridge.expansion > 0f
                view?.invalidate()
            }
        }
        return created
    }

    private fun applyLook(target: DuoOverlayView, placement: DuoPlacement) = with(target) {
        val adaptiveContrast = settings.isDuoAdaptiveContrastEnabled() &&
            SystemBridge.current.supports(IslandBridgeContract.FEATURE_ADAPTIVE_CONTRAST)
        val systemNight = service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val night = when (settings.getDuoTheme().takeUnless { adaptiveContrast }) {
            IslandSettings.DUO_THEME_DARK -> true
            IslandSettings.DUO_THEME_LIGHT -> false
            else -> systemNight
        }
        val wasDark = isDarkTheme
        cameraCenterX = placement.centerX
        cameraCenterY = placement.centerY
        cameraRadiusPx = placement.cameraRadius
        ringRadiusScale = settings.getDuoRingRadius()
        timeTextScale = settings.getDuoTimeTextScale()
        arcThicknessPx = settings.getDuoArcThickness() * density
        dotRadiusPx = settings.getDuoDotSize() * density
        isOutlineEnabled = settings.isDuoOutlineEnabled()
        outlineThicknessPx = settings.getDuoOutlineThickness() * density
        outlineOpacity = settings.getDuoOutlineOpacity()
        outlineColorMode = settings.getDuoOutlineColorMode()
        applyIslandOutline(this)
        isMatchingOutlineColors = settings.isDuoMatchOutlineColorsEnabled()
        isDarkTheme = night

        isShadowEnabled = settings.isDuoShadowEnabled()
        shadowBlurPx = settings.getIslandShadowBlur() * density
        shadowSpreadPx = settings.getIslandShadowSpread() * density
        shadowOffsetYPx = settings.getIslandShadowOffsetY() * density
        shadowOpacity = settings.getIslandShadowOpacity()
        shadowColor = when {
            settings.isIslandShadowDynamicEnabled() -> matchedIslandColor() ?: ownColor()
            night && settings.isIslandShadowInvertDarkEnabled() -> Color.WHITE
            else -> Color.BLACK
        }
        islandShadowWhen = settings.getIslandShadowWhen().takeIf { settings.isIslandEnabled() && settings.isIslandShadowEnabled() }

        val matchIsland = settings.isDuoMatchIslandColorsEnabled()
        IslandColorBridge.enabled = matchIsland
        matchIslandColors = matchIsland
        islandColor = matchedIslandColor()
        useMaterialYouColors = settings.isDuoUseMaterialYouEnabled()
        colorOf(settings.getDuoCustomColor())?.let { customColor = it }

        isAdaptiveContrast = adaptiveContrast

        isScreenOff = screenOff
        val screenOffAllowed = IslandHost.current.extras.duoCanShowWithScreenOff
        hideWhenScreenOff = !screenOffAllowed || settings.isDuoHideWhenScreenOffEnabled()
        hideWhenScreenOffOnlyIdle = screenOffAllowed && settings.isDuoHideWhenScreenOffOnlyIdleEnabled()
        isFullscreen = hidesInFullscreen()
        isYieldingToIsland = yieldsToIsland()
        isShadeHidden = hidesForShade()
        isLockedHidden = hidesWhenLocked()

        val chargingColor = settings.getDuoBatteryChargingColor()
        isBatteryChargingColorEnabled = settings.isDuoBatteryChargingColorEnabled()
        isChargingTracerLoopEnabled = settings.isDuoBatteryChargingAnimationLoopEnabled()
        isChargingColorAuto = chargingColor.equals("auto", ignoreCase = true)
        colorOf(chargingColor)?.let { batteryChargingColor = it }
        isBatteryPowerSaveColorEnabled = settings.isDuoBatteryPowerSaveColorEnabled()
        colorOf(settings.getDuoBatteryPowerSaveColor())?.let { batteryPowerSaveColor = it }
        batteryLowLevel = settings.getDuoBatteryLowLevel()
        batteryCriticalLevel = settings.getDuoBatteryCriticalLevel()
        isBatteryLowColorEnabled = settings.isDuoBatteryLowColorEnabled()
        colorOf(settings.getDuoBatteryLowColor())?.let { batteryLowColor = it }
        isBatteryCriticalColorEnabled = settings.isDuoBatteryCriticalColorEnabled()
        colorOf(settings.getDuoBatteryCriticalColor())?.let { batteryCriticalColor = it }

        showBattery = settings.isDuoShowBatteryEnabled()
        showBatteryPercentage = settings.isDuoShowBatteryPercentageEnabled()
        isBatteryPercentageOnlyColored = settings.isDuoBatteryPercentageOnlyColoredEnabled()
        showNetworks = settings.isDuoShowNetworksEnabled()
        isDifferentiateWifi = settings.isDuoDifferentiateWifiEnabled()
        showTime = showsTime()
        showMedia = settings.isDuoShowMediaEnabled()
        isRotateAlbumArt = settings.isDuoRotateAlbumArtEnabled()
        showProgress = settings.isDuoShowProgressEnabled()
        showFlashlight = settings.isDuoShowFlashlightEnabled()
        if (isDarkTheme != wasDark) applyTheme()
    }

    private fun ownColor(): Int =
        if (settings.isDuoUseMaterialYouEnabled() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            service.getColor(android.R.color.system_accent1_200)
        } else {
            colorOf(settings.getDuoCustomColor()) ?: Color.WHITE
        }

    private val taps = object : DuoTaps {
        override fun tap(): (() -> Unit)? = when {
            settings.isDuoOnlyWhenIslandDismissed() -> showIsland
            settings.isDuoTapForBriefActive() -> openBrief
            else -> assigned(IslandBridgeContract.DUO_TAP)
        }

        override fun doubleTap() = assigned(IslandBridgeContract.DUO_DOUBLE_TAP)

        override fun longPress() = assigned(IslandBridgeContract.DUO_LONG_PRESS)

        override fun swipeDown() = assigned(IslandBridgeContract.DUO_SWIPE_DOWN)

        private fun assigned(gesture: String): (() -> Unit)? {
            if (!GestureActions.isAssigned(settings, gesture)) return null
            return { GestureActions.run(service, settings, gesture) }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun applyTouch(target: DuoOverlayView, placement: DuoPlacement, hidden: Boolean) {
        val blocked = hidden ||
            (fullscreen && settings.isDuoKeepInFullscreenEnabled() && settings.isDuoDisableInteractionsInFullscreenEnabled())
        val slides = settings.getDuoSlideMode() != "none" || settings.isDuoSlideTrackEnabled()
        val wanted = !blocked && if (settings.isDuoOnlyWhenIslandDismissed()) islandDismissed else slides || taps.tap() != null || IslandBridgeContract.DUO_GESTURES.any { GestureActions.isAssigned(settings, it) }
        if (!wanted) {
            removeTouch()
            return
        }
        val actions = gestures ?: DuoGestures(
            context = service,
            slides = CompactGestureController(service, settings, scope = { null }, openBrief = openBrief, slides = DuoSlideSettings(settings)),
            view = target,
            taps = taps,
        ).also { gestures = it }
        actions.placement = placement
        actions.touchRadius = placement.ringReach(settings, density)
        actions.ringRadius = settings.getDuoRingRadius()

        val size = (actions.touchRadius * 2f).coerceAtLeast(MIN_TOUCH_DP * density).roundToInt()
        @Suppress("DEPRECATION")
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (placement.centerX - size / 2f).roundToInt()
            y = (placement.centerY - size / 2f).roundToInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val current = touchView
        try {
            if (current != null) {
                wm.updateViewLayout(current, params)
            } else {
                val created = View(service).apply { setOnTouchListener { _, event -> gestures?.onTouch(event) == true } }
                wm.addView(created, params)
                touchView = created
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to place Duo's touch window", e)
        }
    }

    private fun removeTouch() {
        touchView?.let { runCatching { wm.removeViewImmediate(it) } }
        touchView = null
    }

    private fun remove(animate: Boolean) {
        removeTouch()
        gestures?.release()
        gestures = null
        val leaving = view ?: return
        view = null
        feed?.stop()
        feed = null
        displays.unregisterDisplayListener(displayListener)
        IslandColorBridge.listener = null
        IslandColorBridge.enabled = false
        IslandSurfaceBridge.listener = null
        // Only this view, in case Duo was turned on again while it faded out
        val detach = { SharedOverlayWindow.detach(SharedOverlayWindow.Layer.Duo, leaving) }
        if (animate) leaving.playExit(detach) else detach()
    }

    private companion object {
        const val TAG = "DuoController"
        const val FOLD_SETTLE_MS = 400L
        const val MIN_TOUCH_DP = 44f
        const val REACH_MARGIN_DP = 64f

        val RELATED_KEYS = setOf(
            IslandSettings.KEY_SHOW_DUO,
            IslandSettings.KEY_ISLAND_ENABLED,
            IslandSettings.KEY_ISLAND_DISMISSIBLE,
            IslandSettings.KEY_ISLAND_BRIEF_ENABLED,
            IslandSettings.KEY_ISLAND_MEDIA_EXCLUDED_APPS,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_ENABLED,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_COLOR,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_THICKNESS,
            IslandSettings.KEY_ISLAND_SHADOW,
            IslandSettings.KEY_ISLAND_SHADOW_BLUR,
            IslandSettings.KEY_ISLAND_SHADOW_SPREAD,
            IslandSettings.KEY_ISLAND_SHADOW_OFFSET_Y,
            IslandSettings.KEY_ISLAND_SHADOW_OPACITY,
            IslandSettings.KEY_ISLAND_SHADOW_DYNAMIC,
            IslandSettings.KEY_ISLAND_SHADOW_INVERT_DARK,
            IslandSettings.KEY_ISLAND_SHADOW_WHEN,
        )
    }
}
