package com.sameerasw.island.service

import android.view.Display
import android.hardware.display.DisplayManager
import com.sameerasw.island.plugins.swipehint.SwipeHintPlugin
import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.unit.IntRect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.IslandChips
import com.sameerasw.island.gestures.CompactGestureController
import com.sameerasw.island.gestures.CompactGestures
import com.sameerasw.island.gestures.HiddenGestureDetector
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.model.CompactPlacement
import com.sameerasw.island.model.ExpandedContent
import com.sameerasw.island.model.IslandItem
import com.sameerasw.island.model.IslandPlugin
import com.sameerasw.island.model.IslandPluginContext
import com.sameerasw.island.model.IslandPriority
import com.sameerasw.island.model.IslandPriorityEntries
import com.sameerasw.island.model.IslandStage
import com.sameerasw.island.model.LineContent
import com.sameerasw.island.model.SideBubble
import com.sameerasw.island.model.SideBubblePriority
import com.sameerasw.island.model.StackIcon
import com.sameerasw.island.model.IslandShade
import com.sameerasw.island.remote.RemoteProvidersPlugin
import com.sameerasw.island.ui.IslandShadeLayer
import com.sameerasw.island.ui.IslandSurfaceBridge
import androidx.compose.runtime.Composable
import com.sameerasw.island.plugins.timer.TimerPlugin
import com.sameerasw.island.plugins.starlink.StarlinkPlugin
import com.sameerasw.island.plugins.soundmode.SoundModePlugin
import com.sameerasw.island.plugins.signal.SignalPlugin
import com.sameerasw.island.plugins.progress.ProgressPlugin
import com.sameerasw.island.plugins.network.NetworkPlugin
import com.sameerasw.island.plugins.hotspot.HotspotPlugin
import com.sameerasw.island.plugins.devicestate.DeviceStatePlugin
import com.sameerasw.island.plugins.devices.DevicesPlugin
import com.sameerasw.island.plugins.call.CallPlugin
import com.sameerasw.island.plugins.calendar.CalendarPlugin
import com.sameerasw.island.plugins.alarm.AlarmPlugin
import com.sameerasw.island.plugins.brief.BriefPlugin
import com.sameerasw.island.plugins.flashlight.FlashlightPlugin
import com.sameerasw.island.plugins.media.MediaPlugin
import com.sameerasw.island.plugins.navigation.NavigationPlugin
import com.sameerasw.island.plugins.notifications.NotificationsPlugin
import com.sameerasw.island.plugins.timebattery.TimeBatteryPlugin
import com.sameerasw.island.remote.ProviderPriorities
import com.sameerasw.island.remote.ProviderTrustStore
import com.sameerasw.island.state.CameraAnchor
import com.sameerasw.island.state.CameraGeometry
import com.sameerasw.island.state.Cancellable
import com.sameerasw.island.state.CompactCellWidths
import com.sameerasw.island.state.CompactSideLimits
import com.sameerasw.island.state.CompactWidthFit
import com.sameerasw.island.state.DelayScheduler
import com.sameerasw.island.state.IslandController
import com.sameerasw.island.state.IslandStillness
import com.sameerasw.island.state.IslandUiState
import com.sameerasw.island.ui.IslandActions
import com.sameerasw.island.ui.IslandFontFamily
import com.sameerasw.island.ui.IslandLayoutSpec
import com.sameerasw.island.ui.IslandMotion
import com.sameerasw.island.ui.IslandRoot
import com.sameerasw.island.ui.IslandStackOverlap
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.utils.OwnAppForeground
import com.sameerasw.island.utils.StatusBarLayoutUtil
import com.sameerasw.island.utils.StatusBarManager
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IslandCoordinator(
    private val service: AccessibilityService,
) : SharedPreferences.OnSharedPreferenceChangeListener {

    private val settings by lazy { IslandSettings(service) }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lockPoll = Runnable { applyVisibilityRules() }
    private val wm by lazy { service.getSystemService(Context.WINDOW_SERVICE) as WindowManager }
    private val keyguardManager by lazy { service.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }
    private val windowHost by lazy { IslandWindowHost(service, wm) }
    private val shadeWindow by lazy { IslandShadeWindow(service, wm) }
    private val statusBarReplica by lazy { StatusBarReplica(service, wm, settings, ::onReplicaEdges) }
    private var replicaEdges: Pair<Int, Int>? = null
    private var replicaLocked = false
    private var replicaUnlockedAt = -REPLICA_UNLOCK_WINDOW_MS
    private var islandBounds: IntRect? = null

    private val controller = IslandController(
        scheduler = DelayScheduler { delayMs, action ->
            val runnable = Runnable(action)
            mainHandler.postDelayed(runnable, delayMs)
            Cancellable { mainHandler.removeCallbacks(runnable) }
        },
        anchorProvider = { geometry?.anchor ?: CameraAnchor.Center },
    )

    private val latestItems = HashMap<String, List<IslandItem>>()
    private var userPriorities: Map<String, Int> = emptyMap()

    private fun publishItems(pluginId: String, items: List<IslandItem>) {
        latestItems[pluginId] = items
        items.forEach { it.userPriority = userPriorities[it.priorityGroup ?: pluginId] }
        controller.setItems(pluginId, items)
    }

    private fun resolvePriorities(): Map<String, Int> =
        IslandPriorityEntries.resolve(settings.getIslandPriorityOrder(), ProviderPriorities.entries(service, settings))

    private fun reloadPriorities() {
        userPriorities = resolvePriorities()
        applyVisibilityRules()
        latestItems.toMap().forEach { (id, items) -> publishItems(id, items) }
    }

    private val plugins: List<IslandPlugin> = listOf<IslandPlugin>(
        CallPlugin(),
        TimeBatteryPlugin(),
        NotificationsPlugin(),
        ProgressPlugin(),
        MediaPlugin(),
        CalendarPlugin(),
        FlashlightPlugin(),
        TimerPlugin(),
        SoundModePlugin(),
        AlarmPlugin(),
        NavigationPlugin(),
        NetworkPlugin(),
        SignalPlugin(),
        HotspotPlugin(),
        DeviceStatePlugin(),
        StarlinkPlugin(),
        DevicesPlugin(),
        BriefPlugin(),
        SwipeHintPlugin(),
        RemoteProvidersPlugin(),
    ) + IslandHost.current.extras.plugins()

    private var activePlugins: List<IslandPlugin> = plugins
    private var barOnly = false

    private var scope: CoroutineScope? = null
    private var geometry: CameraGeometry? = null
    private val spec = MutableStateFlow(IslandLayoutSpec())
    private val showRing = MutableStateFlow(false)

    // SCREEN_OFF only arrives once the always-on display has settled, and never if the service starts
    // with the screen off, so the display is followed too
    private var isScreenOff = service.getSystemService(PowerManager::class.java)?.isInteractive == false || isDisplayDozingOrOff()

    // A screensaver keeps the display on without a SCREEN_OFF
    private var isDreaming = false
    private var isLandscape = false
    private var colorRevision by mutableIntStateOf(0)
    private var isFullscreenApp = false
    private var isShadeExpanded = false
    private var running = false
    private var foregroundPackage: String? = null
    private var textInputActive = false

    // Another app is showing the island
    @Volatile
    var isYielding = false
        set(value) {
            if (field == value) return
            field = value
            updateState()
        }

    private val isWindowSuppressed get() = isYielding || (isFullscreenApp && !settings.isIslandKeepInFullscreenEnabled()) ||
        if (settings.isFoldableDevice()) {
            settings.isIslandHiddenInCurrentOrientation()
        } else {
            isLandscape && !settings.isIslandKeepOnLandscapeEnabled()
        }
    private val isContentSuppressed: Boolean
        get() = barOnly || isBaseSuppressed

    private val isBaseSuppressed: Boolean
        get() = isWindowSuppressed ||
            when (settings.getIslandShowWhen()) {
                IslandSettings.ISLAND_SHOW_WHEN_ALWAYS -> false
                IslandSettings.ISLAND_SHOW_WHEN_SCREEN_ON -> isScreenOff || isDreaming
                else -> isScreenOff || isDreaming || keyguardManager?.isKeyguardLocked == true
            } ||
            (settings.isIslandHideOnShadeEnabled() && isShadeExpanded)

    private val compactGestures = CompactGestureController(
        context = service,
        settings = settings,
        scope = { scope },
        openBrief = { openBrief() },
    )

    private val hiddenGestures = HiddenGestureDetector(
        context = service,
        gestures = { if (alwaysGesturesActive()) compactGestures else CompactGestures.None },
        onTap = { showDismissed() },
        onFeedback = { controller.setFeedbackActive(it) },
    )

    private fun alwaysGesturesActive() =
        settings.isIslandAlwaysGesturesEnabled() && !(settings.isIslandAlwaysGesturesPortraitOnlyEnabled() && isLandscape)

    private fun gesturesBlockedByOrientation() =
        settings.isIslandAlwaysGesturesEnabled() && settings.isIslandAlwaysGesturesPortraitOnlyEnabled() && isLandscape

    private fun syncGestureHitbox() {
        val duoTakesTap = settings.isDuoOnlyWhenIslandDismissed() &&
            !(settings.isFoldableDevice() && settings.isDuoHiddenInCurrentOrientation())
        val wanted = alwaysGesturesActive() || (controller.isDismissed && !duoTakesTap && !gesturesBlockedByOrientation())
        windowHost.setAlwaysGestures(running && !barOnly && wanted && !isContentSuppressed)
    }

    fun showDismissed() {
        mainHandler.post {
            if (isContentSuppressed) return@post
            if (!controller.restoreIsland()) openBriefIfEnabled()
        }
    }

    private val rejections = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val actions = object : IslandActions {
        override val rejections: Flow<Unit> get() = this@IslandCoordinator.rejections
        override val compactGestures: CompactGestures get() = this@IslandCoordinator.compactGestures
        override fun onTap(itemKey: String?) = controller.onTap(itemKey)
        override fun onLongPress(itemKey: String?) = controller.onLongPress(itemKey)
        override fun onCollapse() = controller.collapse()
        override fun onDismiss(): Boolean = controller.dismissFocused()
        override fun onDismissIsland() = controller.dismissIsland()
        override fun onInteraction() {
            pokeStillness()
            controller.onUserInteraction()
            val focused = controller.state.value.focusedKey
            activePlugins.forEach { it.onUserInteraction(focused) }
        }

        override fun onHold(held: Boolean) {
            mainHandler.removeCallbacks(holdTick)
            controller.setUserHold(held)
            onInteraction()
            if (held) mainHandler.postDelayed(holdTick, HOLD_TICK_MS)
        }

        override fun onTextInputChanged(active: Boolean) {
            textInputActive = active
            windowHost.setTextInput(active)
        }

        override fun onAdvance(): Boolean = controller.advanceFocused()

        override fun onExpandItem(itemKey: String) {
            controller.expand(itemKey)
        }

        override fun onOpenFocused() {
            controller.state.value.focused?.onOpen?.invoke()
            controller.collapse()
        }
    }

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            pokeStillness()
            applyConfig()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> isScreenOff = true
                Intent.ACTION_SCREEN_ON -> isScreenOff = isDisplayDozingOrOff()
                Intent.ACTION_USER_PRESENT -> {
                    isScreenOff = isDisplayDozingOrOff()
                    isDreaming = false
                }
                Intent.ACTION_DREAMING_STARTED -> isDreaming = true
                Intent.ACTION_DREAMING_STOPPED -> isDreaming = false
                else -> return
            }
            onScreenStateChanged()
        }
    }

    private fun onScreenStateChanged() {
        if (!running) return
        applySuppression()
        applyVisibilityRules()
        activePlugins.forEach { it.onScreenStateChanged() }
    }

    private fun isDisplayDozingOrOff(): Boolean =
        when (service.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.state) {
            Display.STATE_OFF, Display.STATE_DOZE, Display.STATE_DOZE_SUSPEND -> true
            else -> false
        }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            val off = isDisplayDozingOrOff()
            if (off == isScreenOff) return
            isScreenOff = off
            onScreenStateChanged()
        }
    }

    private fun registerDisplayListener() {
        val displayManager = service.getSystemService(DisplayManager::class.java) ?: return
        runCatching {
            // From Android 16 state changes only reach listeners that ask for them
            if (Build.VERSION.SDK_INT >= 36) {
                displayManager.registerDisplayListener({ mainHandler.post(it) }, DisplayManager.EVENT_TYPE_DISPLAY_STATE, displayListener)
            } else {
                displayManager.registerDisplayListener(displayListener, mainHandler)
            }
        }
    }

    init {
        settings.registerOnSharedPreferenceChangeListener(this)
        isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        service.registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_DREAMING_STARTED)
                addAction(Intent.ACTION_DREAMING_STOPPED)
            },
        )
        service.registerReceiver(powerSaveReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        registerDisplayListener()
        controller.fallbackTapKey = { BriefPlugin.ITEM_KEY.takeIf { settings.isIslandBriefEnabled() } }
        controller.opensOnExpandedTap = { it.key != BriefPlugin.ITEM_KEY && settings.isIslandTapToOpenExpandedEnabled() }
        controller.onStageChanged = { stage ->
            if (stage != IslandStage.Expanded) windowHost.setTextInput(false)
            windowHost.onStageChanged(stage)
            syncStatusBar()
            reportVisibility(stage != IslandStage.Hidden)
            (stage == IslandStage.Expanded).let { expanded ->
                if (expanded != lastExpanded) {
                    lastExpanded = expanded
                    onExpandedChanged?.invoke(expanded)
                }
            }
        }
        controller.onStateChanged = { state ->
            reportCameraOccupied(state.stage != IslandStage.Hidden && !(state.stage == IslandStage.Compact && state.arrangement.visibleItems.isEmpty()))
            publishSideLimits()
            syncReplicaIsland()
            reportDismissed(controller.isDismissed && state.stage == IslandStage.Hidden)
        }
        settings.setIslandPreviewRingEnabled(false)
        settings.setIslandPreviewStage(IslandSettings.ISLAND_PREVIEW_STAGE_AUTO)
        updateState()
    }

    // Fires with true while the island has anything on screen
    var onVisibilityChanged: ((Boolean) -> Unit)? = null
    private var lastVisible = false

    var onExpandedChanged: ((Boolean) -> Unit)? = null
    private var lastExpanded = false

    var onCameraOccupiedChanged: ((Boolean) -> Unit)? = null
    private var lastCameraOccupied = false

    private fun reportCameraOccupied(occupied: Boolean) {
        if (occupied == lastCameraOccupied) return
        lastCameraOccupied = occupied
        onCameraOccupiedChanged?.invoke(occupied)
    }

    var onLauncherChanged: ((Boolean) -> Unit)? = null

    var onDismissedChanged: ((Boolean) -> Unit)? = null
    private var lastDismissed = false

    private fun reportDismissed(dismissed: Boolean) {
        if (dismissed == lastDismissed) return
        lastDismissed = dismissed
        syncGestureHitbox()
        onDismissedChanged?.invoke(dismissed)
    }

    private fun reportVisibility(visible: Boolean) {
        if (visible == lastVisible) return
        lastVisible = visible
        onVisibilityChanged?.invoke(visible)
    }

    fun openBrief() {
        mainHandler.post { expandBrief() }
    }

    private fun expandBrief() {
        if (controller.canExpand(BriefPlugin.ITEM_KEY)) controller.expand(BriefPlugin.ITEM_KEY) else rejections.tryEmit(Unit)
    }

    fun showSwipeHint(shown: Boolean, expandsApp: Boolean, proximity: Float) {
        mainHandler.post { activePlugins.filterIsInstance<SwipeHintPlugin>().forEach { it.show(shown, expandsApp, proximity) } }
    }

    fun openBriefIfEnabled() {
        if (settings.isIslandBriefEnabled()) openBrief()
    }

    fun openHub() {
        mainHandler.post {
            val state = controller.state.value
            val hub = state.items[NotificationsPlugin.ITEM_KEY]?.takeIf { it.expanded != null }
            when {
                hub != null -> controller.expand(hub.key)
                settings.isIslandBriefEnabled() -> expandBrief()
            }
        }
    }

    fun onBridgeChanged() {
        updateState()
        mainHandler.post { if (running) statusBarReplica.renewContrast() }
        mainHandler.post { if (running) activePlugins.filterIsInstance<RemoteProvidersPlugin>().forEach { it.onBridgeChanged() } }
        mainHandler.post { IslandNotificationListener.instance?.refreshEssentialsDuplicates() }
    }

    fun refreshPlugin(id: String) {
        mainHandler.post { activePlugins.filter { it.id == id }.forEach { it.refresh() } }
    }

    fun updateState() {
        mainHandler.post {
            if (!settings.isIslandEnabled()) controller.restoreIsland()
            val wantsBarOnly = settings.isIslandStatusBarOnly()
            val shouldRun = (settings.isIslandEnabled() || wantsBarOnly) && !isWindowSuppressed
            if (shouldRun && running && wantsBarOnly != barOnly) stop()
            if (shouldRun) start() else stop(animate = true)
            if (running) {
                applyConfig()
                applySuppression()
                activePlugins.forEach { it.refresh() }
            }
        }
    }

    private var autoExpandedAt = 0L

    private val stillRunnable = Runnable {
        val stage = controller.state.value.stage
        if (running && preferStill() && (stage == IslandStage.Compact || stage == IslandStage.Hidden)) {
            setStill(true)
        }
    }

    private fun preferStill(): Boolean = when (settings.getIslandStillMode()) {
        IslandSettings.ISLAND_STILL_ALWAYS -> true
        IslandSettings.ISLAND_STILL_OFF -> false
        else -> service.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    }

    private fun pokeStillness() {
        mainHandler.removeCallbacks(stillRunnable)
        setStill(false)
        if (running && preferStill()) mainHandler.postDelayed(stillRunnable, IslandStillness.IDLE_MS)
    }

    private fun setStill(still: Boolean) {
        if (IslandStillness.set(still) && running) activePlugins.forEach { it.refresh() }
    }

    private val holdTick: Runnable = object : Runnable {
        override fun run() {
            val focused = controller.state.value.focusedKey
            activePlugins.forEach { it.onUserInteraction(focused) }
            mainHandler.postDelayed(this, HOLD_TICK_MS)
        }
    }

    // Fired for every touch outside the island, whatever the island does with it
    var onTouchOutside: (() -> Unit)? = null

    private fun onOutsideTouch() {
        onTouchOutside?.invoke()
        if (!running || !settings.isIslandDismissOnOutsideEnabled()) return
        if (textInputActive) return
        if (settings.getIslandPreviewStage() == IslandSettings.ISLAND_PREVIEW_STAGE_EXPANDED) return
        if (controller.state.value.stage != IslandStage.Expanded) return
        if (controller.state.value.focusedKey?.let(controller.keepExpanded) == true) return
        if (SystemClock.uptimeMillis() - autoExpandedAt < OUTSIDE_DISMISS_GRACE_MS) return
        mainHandler.post { controller.collapse() }
    }

    private var shadeOpenedAt = 0L
    private var pendingPackage: String? = null
    private val applyForegroundPackage = Runnable {
        val packageName = pendingPackage ?: return@Runnable
        if (isTransientPackage(packageName) || foregroundPackage == packageName) return@Runnable
        if (isExpandedCardOwner(packageName)) {
            pendingPackage = null
            return@Runnable
        }
        foregroundPackage = packageName
        if (SystemClock.uptimeMillis() - shadeOpenedAt >= SETTLE_MS + SHADE_FOREGROUND_GRACE_MS) IslandShade.close()
        applyOwnerAppHiding()
        onLauncher = packageName in launcherPackages
        onLauncherChanged?.invoke(onLauncher)
        applyVisibilityRules()
    }

    private fun isExpandedCardOwner(packageName: String): Boolean {
        val state = controller.state.value
        return state.stage == IslandStage.Expanded && state.focusedKey?.startsWith("$packageName:") == true
    }

    fun onForegroundPackage(packageName: String) {
        if (IslandShade.isOpen && packageName == service.packageName) return
        if (pendingPackage == packageName) return
        pendingPackage = packageName
        mainHandler.removeCallbacks(applyForegroundPackage)
        mainHandler.postDelayed(applyForegroundPackage, SETTLE_MS)
    }

    private var onLauncher = true

    private val launcherPackages: Set<String> by lazy {
        try {
            service.packageManager
                .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                // Settings has a FallbackHome with a negative priority
                .filter { it.priority >= 0 }
                .map { it.activityInfo.packageName }
                .filter { it != service.packageName }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun isTransientPackage(packageName: String): Boolean =
        packageName == "android" ||
            packageName == "com.android.systemui" ||
            (packageName == service.packageName && !OwnAppForeground.isVisible) ||
            packageName == Settings.Secure.getString(service.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')

    private fun applyVisibilityRules() {
        val entries = IslandPriorityEntries.entries(ProviderPriorities.entries(service, settings)).map { it.id to it.pluginIds } +
            (CALLS_ENTRY to setOf("call")) +
            (BriefPlugin.ITEM_KEY to setOf(BriefPlugin.ITEM_KEY))
        val launcherModes = HashMap<String, String>()
        val rotationModes = HashMap<String, String>()
        val lockModes = HashMap<String, String>()
        val chipOverrides = HashMap<String, Boolean>()
        entries.forEach { (entryId, groups) ->
            val launcher = settings.getIslandLauncherMode(entryId)
            val rotation = settings.getIslandRotationMode(entryId)
            val lock = settings.getIslandLockMode(entryId)
            val chip = settings.getIslandChipOverride(entryId)
            groups.forEach { group ->
                if (launcher != IslandSettings.ISLAND_LAUNCHER_DEFAULT) launcherModes[group] = launcher
                if (rotation != IslandSettings.ISLAND_ROTATION_DEFAULT) rotationModes[group] = rotation
                if (lock != IslandSettings.ISLAND_LOCK_ALWAYS) lockModes[group] = lock
                if (chip != null) chipOverrides[group] = chip
            }
        }
        controller.setBubbledSources(IslandChips.bubbleable.filterTo(HashSet()) { settings.isIslandShowInBubble(it) })
        val briefOnly = if (settings.isIslandBriefEnabled()) {
            entries.filter { (entryId, _) -> settings.isIslandBriefOnly(entryId) }.flatMapTo(HashSet()) { it.second }
        } else {
            HashSet()
        }
        controller.setBriefOnlySources(briefOnly)
        val keyguardLocked = keyguardManager?.isKeyguardLocked == true
        controller.setVisibilityRules(
            onLauncher, isLandscape, launcherModes, rotationModes, chipOverrides,
            locked = isScreenOff || keyguardLocked,
            lockModes = lockModes,
            deviceLocked = keyguardLocked && keyguardManager?.isDeviceLocked != false,
        )
        mainHandler.removeCallbacks(lockPoll)
        if (running && keyguardLocked && !isScreenOff && IslandSettings.ISLAND_LOCK_UNLOCKED_KEYGUARD in lockModes.values) {
            mainHandler.postDelayed(lockPoll, LOCK_POLL_MS)
        }
    }


    private fun applyUpdateOnly() {
        controller.setUpdateOnly(emptySet(), ProviderTrustStore(settings).showOnUpdate(), settings.getIslandPeekDurationMs())
    }

    private fun applyOwnerAppHiding() {
        if (settings.isIslandHideInOwnerAppEnabled()) {
            controller.setHiddenPackage(foregroundPackage)
            return
        }
        val sources = buildSet {
            if (settings.isIslandHideMediaInOwnerAppEnabled()) add(MediaPlugin.ID)
            if (settings.isIslandNavigationHideInAppEnabled()) add(NavigationPlugin.ID)
        }
        controller.setHiddenPackage(foregroundPackage.takeIf { sources.isNotEmpty() }, sources)
    }

    private var pendingFullscreen = false
    private val applyFullscreen = Runnable {
        if (isFullscreenApp == pendingFullscreen) return@Runnable
        isFullscreenApp = pendingFullscreen
        updateState()
    }

    fun setFullscreen(fullscreen: Boolean) {
        mainHandler.post {
            if (pendingFullscreen == fullscreen) return@post
            pendingFullscreen = fullscreen
            mainHandler.removeCallbacks(applyFullscreen)
            when {
                isFullscreenApp == fullscreen -> Unit
                fullscreen -> applyFullscreen.run()
                else -> mainHandler.postDelayed(applyFullscreen, SETTLE_MS)
            }
        }
    }

    private var pendingShadeExpanded = false
    private val applyShadeExpanded = Runnable {
        if (isShadeExpanded == pendingShadeExpanded) return@Runnable
        isShadeExpanded = pendingShadeExpanded
        if (running) applySuppression()
    }

    fun setShadeExpanded(expanded: Boolean) {
        mainHandler.post {
            if (pendingShadeExpanded == expanded) return@post
            pendingShadeExpanded = expanded
            mainHandler.removeCallbacks(applyShadeExpanded)
            when {
                isShadeExpanded == expanded -> Unit
                expanded -> applyShadeExpanded.run()
                else -> mainHandler.postDelayed(applyShadeExpanded, SETTLE_MS)
            }
        }
    }

    fun onConfigurationChanged() {
        colorRevision++
        val landscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (landscape != isLandscape) {
            isLandscape = landscape
            applyVisibilityRules()
            updateState()
            syncGestureHitbox()
        } else if (running) {
            applyConfig()
        }
    }

    fun restart() {
        mainHandler.post {
            stop()
            updateState()
        }
    }

    fun onDestroy() {
        mainHandler.removeCallbacks(attachRetry)
        mainHandler.removeCallbacks(applyForegroundPackage)
        mainHandler.removeCallbacks(applyFullscreen)
        mainHandler.removeCallbacks(applyShadeExpanded)
        mainHandler.removeCallbacks(lockPoll)
        settings.unregisterOnSharedPreferenceChangeListener(this)
        try {
            service.unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        try {
            service.unregisterReceiver(powerSaveReceiver)
        } catch (_: Exception) {
        }
        runCatching { service.getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(displayListener) }
        stop()
    }

    private var attachRetries = 0
    private val attachRetry = Runnable {
        if (!running && (settings.isIslandEnabled() || settings.isIslandStatusBarOnly()) && !isWindowSuppressed) start()
    }

    private fun scheduleAttachRetry() {
        if (attachRetries >= MAX_ATTACH_RETRIES) {
            attachRetries = 0
            return
        }
        attachRetries++
        mainHandler.removeCallbacks(attachRetry)
        mainHandler.postDelayed(attachRetry, ATTACH_RETRY_BASE_MS * attachRetries)
    }

    private val animationScaleObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = syncSystemAnimationScale()
    }

    private fun syncSystemAnimationScale() {
        IslandMotion.systemScale = Settings.Global.getFloat(service.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f).coerceIn(0.1f, 10f)
    }

    private fun start() {
        pendingStop?.let {
            mainHandler.removeCallbacks(it)
            pendingStop = null
            hiding = false
            applySuppression()
        }
        if (running) return
        running = true
        barOnly = settings.isIslandStatusBarOnly()
        activePlugins = if (barOnly) plugins.filter { it.id in BAR_ONLY_PLUGINS } else plugins
        service.contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, animationScaleObserver)
        revealing = true
        controller.setSuppressed(true)
        applyVisibilityRules()
        applyUpdateOnly()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = newScope
        newScope.launch {
            controller.state
                .map { Triple(it.stage, it.focusedKey, it.arrangement.visibleItems) }
                .distinctUntilChanged()
                .collect { pokeStillness() }
        }
        applyConfig()
        val geo = geometry ?: return
        if (barOnly) {
            if (!statusBarReplica.isAttached) {
                running = false
                revealing = false
                newScope.cancel()
                scope = null
                scheduleAttachRetry()
                return
            }
            startPlugins(newScope)
            return
        }
        windowHost.onOutsideTouch = ::onOutsideTouch
        windowHost.hiddenTouch = hiddenGestures::onTouch
        IslandShade.onOpenChanged = { open ->
            if (open) shadeOpenedAt = SystemClock.uptimeMillis()
            syncReplicaVisibility()
            if (running) syncStatusBar()
            windowHost.onShadeOpenChanged()
            if (open) showShade() else shadeWindow.setInteractive(false)
        }
        val attached = windowHost.attach(geo) {
            val state by controller.state.collectAsState()
            IslandThemed { layoutSpec ->
                val ring by showRing.collectAsState()
                IslandRoot(
                    state, layoutSpec, actions, ::onIslandBounds,
                    registerCollapseAnimator = { controller.collapseAnimator = it },
                    showCameraRing = ring,
                    cameraGeometry = geometry,
                )
            }
        }
        // Fails until the accessibility service is connected; onServiceConnected calls updateState() again.
        if (!attached) {
            statusBarReplica.detach()
            replicaEdges = null
            running = false
            revealing = false
            newScope.cancel()
            scope = null
            scheduleAttachRetry()
            return
        }
        startPlugins(newScope)
        controller.onAutoExpand = { autoExpandedAt = SystemClock.uptimeMillis() }
        newScope.launch { IslandPreviewRequests.queue.collect { showQueuePreview() } }
        if (settings.shouldSuppressSystemHeadsUp()) SystemBridge.current.suppressHeadsUp(true)
        applyPreviewStage()
    }

    private fun startPlugins(newScope: CoroutineScope) {
        attachRetries = 0
        mainHandler.postDelayed(endReveal, REVEAL_DELAY_MS)
        val context = IslandPluginContext(
            service = service,
            settings = settings,
            scope = newScope,
            mainHandler = mainHandler,
            request = { request -> mainHandler.post { controller.handle(request) } },
            isContentSuppressed = { isContentSuppressed },
            currentStage = { controller.state.value.stage },
            focusedKey = { controller.state.value.focusedKey },
        )
        latestItems.clear()
        userPriorities = resolvePriorities()
        activePlugins.forEach { plugin ->
            plugin.start(context)
            newScope.launch { plugin.items.collect { publishItems(plugin.id, it) } }
        }
        newScope.launch {
            controller.state
                .map { it.stage to complicationCount(it) }
                .distinctUntilChanged()
                .collect { syncStatusBar() }
        }
        newScope.launch {
            controller.state
                .map { it.stage to it.focusedKey }
                .distinctUntilChanged()
                .collect { (stage, key) -> activePlugins.forEach { it.onFocusChanged(stage, key) } }
        }
    }

    private val endQueuePreview = Runnable {
        controller.holdFocus = settings.getIslandPreviewStage() != IslandSettings.ISLAND_PREVIEW_STAGE_AUTO
        controller.setItems(QUEUE_PREVIEW_SOURCE, emptyList())
    }

    private fun showQueuePreview() {
        mainHandler.post {
            if (!running) return@post
            mainHandler.removeCallbacks(endQueuePreview)
            val minimal = settings.isIslandLineStageEnabled() &&
                settings.getIslandNotifPeekStyle() == IslandSettings.ISLAND_NOTIF_PEEK_STYLE_MINIMAL
            val layout = when {
                !minimal -> QueuePreviewLayout.Peek
                !settings.isIslandSecondaryBubbleEnabled() -> QueuePreviewLayout.MinimalInline
                else -> QueuePreviewLayout.MinimalStack
            }
            controller.holdFocus = layout == QueuePreviewLayout.Peek
            controller.setItems(
                QUEUE_PREVIEW_SOURCE,
                listOf(
                    queuePreviewItem(
                        service.getString(R.string.island_preview_sample_title),
                        service.getString(R.string.island_preview_sample_text),
                        layout,
                    ),
                ),
            )
            val state = controller.state.value
            if (layout == QueuePreviewLayout.Peek) {
                if (state.focusedKey != QUEUE_PREVIEW_KEY || state.stage != IslandStage.Line) {
                    controller.collapseImmediately()
                    controller.peek(QUEUE_PREVIEW_KEY, 0L, force = true)
                }
            } else if (state.focusedKey == QUEUE_PREVIEW_KEY) {
                controller.collapseImmediately()
            }
            mainHandler.postDelayed(endQueuePreview, QUEUE_PREVIEW_HOLD_MS)
        }
    }

    private fun applyPreviewRing() {
        showRing.value = settings.isIslandPreviewRingEnabled()
    }

    private fun applyPreviewStage() {
        if (settings.getIslandPreviewStage() != IslandSettings.ISLAND_PREVIEW_STAGE_AUTO) controller.restoreIsland()
        mainHandler.post {
            if (!running) return@post
            val stage = settings.getIslandPreviewStage()
            val locked = stage != IslandSettings.ISLAND_PREVIEW_STAGE_AUTO
            controller.holdFocus = locked
            controller.setItems(PREVIEW_SOURCE, if (locked) listOf(previewItem()) else emptyList())
            controller.collapseImmediately()
            when (stage) {
                IslandSettings.ISLAND_PREVIEW_STAGE_PEEK -> controller.peek(PREVIEW_KEY, 0L, force = true)
                IslandSettings.ISLAND_PREVIEW_STAGE_EXPANDED -> {
                    val hasBrief = controller.state.value.items[BriefPlugin.ITEM_KEY]?.expanded != null
                    controller.expand(if (hasBrief) BriefPlugin.ITEM_KEY else PREVIEW_KEY)
                }
            }
        }
    }

    private fun previewItem() = IslandItem(
        key = PREVIEW_KEY,
        priority = IslandPriority.NOTIFICATION,
        placement = CompactPlacement.Dynamic,
        compact = listOf(CompactCell("preview.icon") { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 18.dp) }),
        line = LineContent(
            icon = { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 24.dp) },
            start = service.getString(R.string.island_preview_sample_title),
            end = service.getString(R.string.island_preview_sample_text),
        ),
        expanded = ExpandedContent { scope ->
            Column(
                Modifier
                    .padding(scope.spec.expandedOutset)
                    .padding(horizontal = 20.dp)
                    .padding(top = scope.spec.expandedTopPadding + scope.spec.compactHeight, bottom = scope.spec.expandedBottomPadding),
            ) {
                TranslatableText(R.string.island_preview_sample_title, style = MaterialTheme.typography.titleMedium)
                TranslatableText(R.string.island_preview_sample_text, style = MaterialTheme.typography.bodyMedium)
            }
        },
        compactVisible = false,
    )

    private enum class QueuePreviewLayout { Peek, MinimalInline, MinimalStack }

    private fun queuePreviewItem(title: String, text: String, layout: QueuePreviewLayout): IslandItem {
        fun icon(key: String, current: Boolean = false) = StackIcon(key, current = current) { size ->
            IslandIcon(R.drawable.rounded_notifications_unread_24, size = size * 0.7f)
        }
        val waiting = listOf(icon("$QUEUE_PREVIEW_KEY.1"), icon("$QUEUE_PREVIEW_KEY.2"))
        val iconCell = CompactCell("preview.queue.icon") { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 18.dp) }
        val queueCell = CompactCell("preview.queue.stack") {
            IslandStackOverlap(waiting, 22.dp)
        }
        return IslandItem(
            key = QUEUE_PREVIEW_KEY,
            priority = IslandPriority.NOTIFICATION,
            placement = CompactPlacement.Dynamic,
            compact = if (layout == QueuePreviewLayout.MinimalInline) listOf(queueCell, iconCell) else listOf(iconCell),
            line = LineContent(
                icon = { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 24.dp) },
                start = title,
                end = text,
            ),
            compactVisible = layout != QueuePreviewLayout.Peek,
            sideBubble = if (layout == QueuePreviewLayout.MinimalStack) {
                SideBubble(priority = SideBubblePriority.NOTIFICATION, onOpen = {}, icons = waiting)
            } else {
                null
            },
            stack = listOf(icon(QUEUE_PREVIEW_KEY, current = true)) + waiting,
            queued = waiting,
        )
    }

    private var revealing = false
    private var hiding = false
    private var pendingStop: Runnable? = null
    private val endReveal = Runnable {
        revealing = false
        applySuppression()
    }

    private fun stop(animate: Boolean = false) {
        if (!running) return
        if (animate) {
            if (pendingStop != null) return
            hiding = true
            applySuppression()
            val task = Runnable {
                pendingStop = null
                hiding = false
                stop()
            }
            pendingStop = task
            mainHandler.postDelayed(task, IslandMotion.HIDE_BUBBLE_MS + IslandMotion.SQUASH_MS + HIDE_SETTLE_MS)
            return
        }
        mainHandler.removeCallbacks(endReveal)
        mainHandler.removeCallbacks(stillRunnable)
        IslandStillness.set(false)
        revealing = false
        runCatching { service.contentResolver.unregisterContentObserver(animationScaleObserver) }
        running = false
        controller.holdFocus = false
        controller.setItems(PREVIEW_SOURCE, emptyList())
        mainHandler.removeCallbacks(endQueuePreview)
        controller.setItems(QUEUE_PREVIEW_SOURCE, emptyList())
        activePlugins.forEach {
            it.stop()
            controller.setItems(it.id, emptyList())
        }
        scope?.cancel()
        scope = null
        mainHandler.removeCallbacks(widthRelayout)
        mainHandler.removeCallbacks(holdTick)
        controller.setUserHold(false)
        CompactCellWidths.onChange = null
        controller.compactCellWidth = { 1f }
        controller.compactBubbleWidth = { cells, _ -> cells.toFloat() }
        CompactSideLimits.set(Int.MAX_VALUE, Int.MAX_VALUE)
        windowHost.detach()
        IslandSurfaceBridge.frameListener = null
        statusBarReplica.detach()
        replicaEdges = null
        IslandShade.onOpenChanged = null
        shadeWindow.dismiss()
        reportVisibility(false)
        reportCameraOccupied(false)
        IslandStatusBarHider.restore(service)
        if (settings.isIslandSuppressSystemHeadsUpEnabled()) SystemBridge.current.suppressHeadsUp(false)
    }

    @Composable
    private fun IslandThemed(darkTheme: Boolean = true, content: @Composable (IslandLayoutSpec) -> Unit) {
        val layoutSpec by spec.collectAsState()
        val revision = colorRevision
        val colors =
            remember(revision, darkTheme) {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                        if (darkTheme) dynamicDarkColorScheme(service) else dynamicLightColorScheme(service)
                    darkTheme -> darkColorScheme()
                    else -> lightColorScheme()
                }
            }
        MaterialTheme(colorScheme = colors, typography = islandTypography()) {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, base.fontScale * layoutSpec.fontScale),
            ) {
                content(layoutSpec)
            }
        }
    }

    private fun showShade() {
        val layout = spec.value
        val windowTop = layout.surfaceTop
        val topPx = (windowTop.value * service.resources.displayMetrics.density).roundToInt()
        val darkTheme = when (settings.getIslandShadeTheme()) {
            IslandSettings.ISLAND_SHADE_THEME_LIGHT -> false
            IslandSettings.ISLAND_SHADE_THEME_AUTO ->
                (service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            else -> true
        }
        shadeWindow.show(topPx) {
            IslandThemed(darkTheme = darkTheme) { layoutSpec ->
                IslandShadeLayer(layoutSpec, windowTop, ::shadeAnchor, onExited = shadeWindow::dismissWhenClosed)
            }
        }
    }

    private fun shadeAnchor(): Rect {
        val geo = geometry ?: return Rect.Zero
        val state = controller.state.value
        val shown = state.stage != IslandStage.Hidden && !(state.stage == IslandStage.Compact && state.arrangement.visibleItems.isEmpty())
        val surface = IslandSurfaceBridge.bounds
        if (shown && surface != null && surface.width() > 0f) {
            val offsetX = islandDrawViewport(geo).left
            return Rect(surface.left + offsetX, surface.top, surface.right + offsetX, surface.bottom)
        }
        val radius = geo.diameter / 2f
        val centerY = geo.surfaceTop + geo.compactHeight / 2f
        return Rect(geo.centerX - radius, centerY - radius, geo.centerX + radius, centerY + radius)
    }

    private fun applyConfig() {
        val powerSaving = service.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        val transparent = !powerSaving && settings.isIslandTransparencyEnabled()
        val geo = CameraGeometryResolver.resolve(service, wm, settings)
        geometry = geo
        val density = service.resources.displayMetrics.density
        val screenWidthDp = geo.screenWidth / density
        val slotDp = geo.cameraSlotWidth / density
        val available = when (geo.anchor) {
            CameraAnchor.Center -> screenWidthDp - 16f
            CameraAnchor.Start -> screenWidthDp - (geo.centerX / density - slotDp / 2f) - 8f
            CameraAnchor.End -> geo.centerX / density + slotDp / 2f - 8f
        }.coerceAtLeast(slotDp * 3f)
        val alwaysBond = settings.isIslandAlwaysBondEnabled()
        val flatExpanded = !geo.hasCamera && settings.isIslandBondEdgeEnabled()
        val scale = if (flatExpanded) 1f else settings.getIslandExpandedScale().coerceIn(1f, 1.3f)
        val lineWidth = minOf(settings.getIslandMaxWidth(), available)
        val peekWidth = settings.getIslandPeekWidth().takeIf { it > 0f }?.let { minOf(it, lineWidth) } ?: lineWidth
        val expandedWidth = minOf(settings.getIslandExpandedWidth(), available / scale)
        val iconCustomMode = settings.getString(IslandSettings.KEY_ISLAND_ICON_COLOR_MODE, null) == IslandSettings.ISLAND_ICON_COLOR_CUSTOM
        val iconMaterialYou = settings.getBoolean(IslandSettings.KEY_ISLAND_ICON_MATERIAL_YOU, true)
        IslandMotion.speed = settings.getIslandAnimationSpeed().coerceIn(0.5f, 1.5f)
        IslandMotion.closeBounce = settings.isIslandCloseBounceEnabled()
        syncSystemAnimationScale()
        spec.value = IslandLayoutSpec(
            cameraDiameter = (geo.diameter / density).dp,
            cameraGap = (geo.gap / density).dp,
            contentGap = (geo.contentGap / density).dp,
            verticalGap = (geo.verticalGap / density).dp,
            surfaceTop = (geo.surfaceTop / density).dp,
            lineWidth = lineWidth.dp,
            peekWidth = peekWidth.dp,
            expandedWidth = expandedWidth.dp,
            expandedCorner = settings.getIslandExpandedRoundness().dp,
            expandedPadding = settings.getIslandExpandedPadding().dp,
            expandedTopPadding = settings.getIslandExpandedTopPadding().dp,
            expandedOffsetY = settings.getIslandExpandedOffsetY().coerceIn(0f, 120f).dp,
            expandedBottomPadding = settings.getIslandExpandedBottomPadding().dp,
            expandedScale = scale,
            carouselScale = settings.getIslandCarouselScale().coerceIn(0.6f, 1.6f),
            fontScale = settings.getIslandRenderFontScale(),
            expandedOutset = (expandedWidth * (scale - 1f) / 2f).dp,
            cameraAnchor = geo.anchor,
            cameraPresence = if (geo.hasSlot) 1f else 0f,
            landscape = isLandscape,
            bondEdge = alwaysBond || (!geo.hasCamera && settings.isIslandBondEdgeEnabled()),
            swipeDismiss = settings.isIslandDismissibleEnabled(),
            bondKeepGap = alwaysBond && geo.hasSlot && settings.isIslandBondKeepGapEnabled(),
            bondRemoveGap = alwaysBond && geo.hasSlot && !settings.isIslandBondKeepGapEnabled(),
            bondScale = settings.getIslandBondScale(),
            bondFlatExpanded = flatExpanded,
            balanceCompact = settings.isIslandBalanceCompactEnabled(),
            dismissDown = settings.getIslandDismissDirection() == IslandSettings.ISLAND_DISMISS_DOWN,
            gestureHints = settings.isIslandGestureHintsEnabled(),
            neuralExpressive = transparent && settings.isIslandNeuralExpressiveEnabled(),
            neuralExpressiveAlways = settings.isIslandNeuralExpressiveAlwaysEnabled(),
            glowIntensity = if (settings.isIslandShowGlowEnabled()) settings.getIslandGlowIntensity().coerceIn(0f, 2f) else 0f,
            glowSize = settings.getIslandGlowSize().coerceIn(0.25f, 2f),
            glowColor = if (settings.isIslandGlowDynamicEnabled()) null else {
                runCatching { Color(AndroidColor.parseColor(settings.getIslandGlowColor())) }.getOrNull()
            },
            transparency = transparent,
            backdropBlur = transparent && settings.isIslandBackdropBlurEnabled(),
            backdropBlurRadius = settings.getIslandBackdropBlurRadius().coerceIn(5f, 120f).dp,
            transparencyIntensity = settings.getIslandTransparencyIntensity().coerceIn(0.25f, 5f),
            motionBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !powerSaving && settings.isIslandMotionBlurEnabled(),
            progressiveBlur = transparent && !powerSaving && settings.isIslandProgressiveBlurEnabled(),
            maxExpandedHeight = if (isLandscape) ((geo.screenHeight - geo.surfaceTop) / density - 12f).dp else Dp.Unspecified,
            outlineColor = if (settings.isIslandBorderOutlineEnabled()) {
                runCatching { Color(AndroidColor.parseColor(settings.getIslandBorderOutlineColor())) }
                    .getOrElse { Color(AndroidColor.parseColor(IslandSettings.ISLAND_BORDER_OUTLINE_DEFAULT_COLOR)) }
            } else {
                null
            },
            outlineDynamic = settings.isIslandBorderOutlineDynamicEnabled(),
            outlineThickness = settings.getIslandBorderOutlineThickness().coerceIn(0.5f, 5f).dp,
            outlineHiddenWhenExpanded = settings.isIslandBorderOutlineHiddenWhenExpanded(),
            shadow = settings.isIslandShadowEnabled(),
            shadowBlur = settings.getIslandShadowBlur().coerceIn(0f, 48f).dp,
            shadowSpread = settings.getIslandShadowSpread().coerceIn(0f, 24f).dp,
            shadowOffsetY = settings.getIslandShadowOffsetY().coerceIn(-8f, 16f).dp,
            shadowOpacity = settings.getIslandShadowOpacity().coerceIn(0.1f, 1f),
            shadowDynamic = settings.isIslandShadowDynamicEnabled(),
            shadowInvertDark = settings.isIslandShadowInvertDarkEnabled(),
            shadowWhen = settings.getIslandShadowWhen(),
            pulseShadow = settings.isIslandPulseShadowEnabled(),
            pulseBlur = settings.getIslandPulseShadowBlur().coerceIn(0f, 48f).dp,
            pulseSpread = settings.getIslandPulseShadowSpread().coerceIn(0f, 24f).dp,
            pulseOffsetY = settings.getIslandPulseShadowOffsetY().coerceIn(-8f, 16f).dp,
            pulseOpacity = settings.getIslandPulseShadowOpacity().coerceIn(0.1f, 1f),
            pulseDurationMs = settings.getIslandPulseShadowDurationMs().coerceIn(300f, 4000f).toInt(),
            queueInline = !(settings.isIslandSecondaryBubbleEnabled() && settings.isIslandNotifBubbleEnabled()),
            bubbleOnRight = settings.getIslandSecondaryBubbleSide() == IslandSettings.ISLAND_CAMERA_POSITION_RIGHT,
            splitBubbles = settings.isIslandSecondaryBubbleEnabled() && settings.isIslandSecondaryBubbleSplitEnabled(),
            iconColorCustom = if (iconCustomMode && !iconMaterialYou) {
                runCatching {
                    Color(AndroidColor.parseColor(settings.getString(IslandSettings.KEY_ISLAND_ICON_COLOR_CUSTOM, null) ?: "#FFFFFF"))
                }.getOrDefault(Color.White)
            } else {
                null
            },
            iconDynamic = !iconCustomMode,
            themedText = settings.getBoolean(IslandSettings.KEY_ISLAND_THEMED_TEXT, false),
            chips = true,
            iconMaterialYou = iconMaterialYou,
        )
        windowHost.maxWidthPx = (maxOf(lineWidth, expandedWidth * scale) * density).toInt()
        windowHost.updateGeometry(geo)
        controller.lineStageEnabled = settings.isIslandLineStageEnabled()
        controller.inlinePeekEnabled = settings.isIslandInlinePeekEnabled()
        controller.maxCells = settings.getIslandMaxItems() * 2
        applyStatusBarReplica(geo)
        compactMaxWidthPx = (lineWidth * density).toInt()
        applyStatusBarAwareWidth()
        controller.balanceCompact = settings.isIslandBalanceCompactEnabled()
        controller.persistentOrder = settings.isIslandPersistentOrderEnabled()
        controller.secondaryBubbleEnabled = settings.isIslandSecondaryBubbleEnabled()
        controller.notificationBubbleEnabled = settings.isIslandNotifBubbleEnabled()
        controller.secondaryBubbleMax = settings.getIslandNotifHubIcons()
        controller.expandedBubbles = settings.isIslandLiveUpdatesExpandedEnabled()
        controller.bubbleOnRight = settings.getIslandSecondaryBubbleSide() == IslandSettings.ISLAND_CAMERA_POSITION_RIGHT
        controller.splitBubbles = settings.isIslandSecondaryBubbleSplitEnabled()
        controller.liveByPriority = settings.getIslandLiveOrder() == IslandSettings.ISLAND_LIVE_ORDER_PRIORITY
        controller.swipeSwitch = settings.isIslandSwipeSwitchBubblesEnabled()
        controller.relayout()
        controller.expandedTimeoutMs = settings.getIslandExpandedTimeoutMs()
        controller.keepExpanded = {
            (it == MediaPlugin.ITEM_KEY && settings.isIslandMediaKeepExpandedEnabled()) ||
                (it == BriefPlugin.ITEM_KEY && settings.getBoolean(IslandSettings.KEY_ISLAND_BRIEF_KEEP_EXPANDED, false)) ||
                controller.holdsExpanded(it)
        }
        applyPreviewRing()
    }

    private fun applyStatusBarReplica(geo: CameraGeometry) {
        if (running && settings.isIslandStatusBarReplicateEnabled()) {
            IslandSurfaceBridge.frameListener = ::syncReplicaIsland
            statusBarReplica.show(geo) { content -> IslandThemed { content() } }
            syncReplicaVisibility()
            syncReplicaIsland()
        } else {
            IslandSurfaceBridge.frameListener = null
            statusBarReplica.detach()
            replicaEdges = null
        }
        if (running) syncStatusBar()
    }

    private fun syncReplicaVisibility() {
        val locked = isDeviceShowingLock
        val lockChanged = locked != replicaLocked
        if (lockChanged && !locked) replicaUnlockedAt = SystemClock.uptimeMillis()
        val settling = SystemClock.uptimeMillis() - replicaUnlockedAt < REPLICA_UNLOCK_WINDOW_MS
        statusBarReplica.setHidden(
            locked || isBaseSuppressed || isShadeExpanded || isFullscreenApp || hiding || IslandShade.isOpen,
            revealDelayMs = if (settling) REPLICA_UNLOCK_DELAY_MS else 0L,
        )
        if (lockChanged) {
            replicaLocked = locked
            controller.relayout()
            publishSideLimits()
        }
    }

    private val isDeviceShowingLock get() = isScreenOff || isDreaming || keyguardManager?.isKeyguardLocked == true

    private fun onIslandBounds(bounds: IntRect) {
        windowHost.onTargetBoundsChanged(bounds)
        islandBounds = bounds.takeIf { controller.state.value.stage == IslandStage.Compact }
        syncReplicaIsland()
    }

    private fun syncReplicaIsland() {
        val geo = geometry ?: return
        val state = controller.state.value
        val empty = state.stage == IslandStage.Hidden || (state.stage == IslandStage.Compact &&
            state.arrangement.visibleItems.isEmpty() && state.sideBubble == null && state.splitBubble == null)
        val half = maxOf(geo.cameraSlotWidth, geo.diameter) / 2f
        var left = (geo.centerX - half).roundToInt()
        var right = (geo.centerX + half).roundToInt()
        val surface = IslandSurfaceBridge.bounds?.takeUnless { empty || it.width() <= 0f }
        if (surface != null) {
            left = minOf(left, surface.left.roundToInt())
            right = maxOf(right, surface.right.roundToInt())
        }
        val bounds = islandBounds?.takeIf {
            surface != null && state.stage == IslandStage.Compact && (state.sideBubble != null || state.splitBubble != null)
        }
        val offset = islandDrawViewport(geo).left
        statusBarReplica.setIsland(
            left,
            right,
            shown = surface != null,
            extraLeft = if (bounds == null) 0 else (left - offset - bounds.left).coerceAtLeast(0),
            extraRight = if (bounds == null) 0 else (bounds.right - (right - offset)).coerceAtLeast(0),
        )
    }

    private fun onReplicaEdges(leftEnd: Int, rightStart: Int) {
        replicaEdges = leftEnd to rightStart
        controller.relayout()
        publishSideLimits()
    }

    private var statusBarEdges: StatusBarLayoutUtil.Edges? = null
    private var pendingStatusBarEdges: StatusBarLayoutUtil.Edges? = null

    private fun StatusBarLayoutUtil.Edges?.closeTo(other: StatusBarLayoutUtil.Edges?): Boolean {
        if (this == null || other == null) return this == other
        val tolerance = (STATUS_BAR_TOLERANCE_DP * service.resources.displayMetrics.density).toInt()
        fun near(a: Int?, b: Int?) = if (a == null || b == null) a == b else abs(a - b) <= tolerance
        return near(startContentEnd, other.startContentEnd) && near(endContentStart, other.endContentStart)
    }

    private var statusBarPollJob: Job? = null

    private fun startStatusBarPoll() {
        statusBarPollJob = scope?.launch {
            while (isActive) {
                pollStatusBar()
                delay(STATUS_BAR_POLL_MS)
            }
        }
    }

    private suspend fun pollStatusBar() {
        val stage = controller.state.value.stage
        if (stage != IslandStage.Compact && stage != IslandStage.Hidden) return
        val ignoreNotifications = settings.isIslandStatusBarIgnoreNotificationsEnabled()
        val edges = withContext(Dispatchers.IO) { StatusBarLayoutUtil.edges(service, ignoreNotifications) }
        val stable = edges.closeTo(pendingStatusBarEdges)
        pendingStatusBarEdges = edges
        if (stable && !edges.closeTo(statusBarEdges)) {
            statusBarEdges = edges
            controller.relayout()
            publishSideLimits()
        }
    }

    private fun applyStatusBarAwareWidth() {
        statusBarPollJob?.cancel()
        controller.compactFits = ::fitsCompactWidth
        controller.compactCellWidth = ::compactCellUnits
        controller.compactBubbleWidth = { cells, split ->
            val extent = if (split) CompactCellWidths.splitBubbleExtent else CompactCellWidths.bubbleExtent
            maxOf(cells.toFloat(), ((extent / compactCellUnitPx().coerceAtLeast(1f)) * 4f).roundToInt() / 4f)
        }
        CompactCellWidths.onChange = {
            mainHandler.removeCallbacks(widthRelayout)
            mainHandler.post(widthRelayout)
        }
        if (!settings.isIslandStatusBarAwareWidthEnabled()) {
            statusBarEdges = null
            pendingStatusBarEdges = null
            publishSideLimits()
            return
        }
        publishSideLimits()
        StatusBarLayoutUtil.ensureFlags(service)
        startStatusBarPoll()
    }

    private var compactMaxWidthPx = Int.MAX_VALUE

    private fun sideRooms(): Pair<Int, Int> {
        val geo = geometry ?: return Int.MAX_VALUE to Int.MAX_VALUE
        val slot = geo.cameraSlotWidth.toInt()
        val maxSide = if (compactMaxWidthPx == Int.MAX_VALUE) Int.MAX_VALUE else when (geo.anchor) {
            CameraAnchor.Center -> (compactMaxWidthPx - slot) / 2
            else -> compactMaxWidthPx - slot
        }.coerceAtLeast(0)
        var left = maxSide
        var right = maxSide
        statusBarEdges?.let { edges ->
            val margin = (STATUS_BAR_MARGIN_DP * service.resources.displayMetrics.density).toInt()
            val half = geo.cameraSlotWidth / 2f
            edges.startContentEnd?.let { left = minOf(left, ((geo.centerX - half).toInt() - it - margin).coerceAtLeast(0)) }
            edges.endContentStart?.let { right = minOf(right, (it - (geo.centerX + half).toInt() - margin).coerceAtLeast(0)) }
        }
        replicaEdges?.takeUnless { controller.isInlinePeeking || isDeviceShowingLock }?.let { (leftEnd, rightStart) ->
            val margin = (STATUS_BAR_MARGIN_DP * service.resources.displayMetrics.density).toInt()
            val half = geo.cameraSlotWidth / 2f
            left = minOf(left, ((geo.centerX - half).toInt() - leftEnd - margin).coerceAtLeast(0))
            right = minOf(right, (rightStart - (geo.centerX + half).toInt() - margin).coerceAtLeast(0))
        }
        return left to right
    }

    private fun publishSideLimits() {
        val (left, right) = sideRooms()
        val mirrored = geometry?.anchor == CameraAnchor.Center && controller.state.value.sideBubble == null && controller.state.value.splitBubble == null && settings.isIslandBalanceCompactEnabled()
        if (mirrored) {
            val both = minOf(left, right)
            CompactSideLimits.set(both, both)
        } else {
            CompactSideLimits.set(left, right)
        }
    }

    private val widthRelayout = Runnable { controller.relayout() }

    private fun compactCellUnitPx(): Float = geometry?.let { it.contentSize + it.contentGap } ?: 0f

    private fun compactCellUnits(key: String): Float {
        val px = CompactCellWidths.get(key) ?: return 1f
        if (px == 0) return 0f
        val unit = compactCellUnitPx().takeIf { it > 0f } ?: return 1f
        return (((px + (geometry?.contentGap ?: 0f)) / unit) * 4f).roundToInt() / 4f
    }

    private fun fitsCompactWidth(before: List<String>, after: List<String>, leftHub: Float, rightHub: Float, growing: Boolean): Int? {
        val geo = geometry ?: return 0
        val density = service.resources.displayMetrics.density
        val slack = if (growing) (GROW_SLACK_DP * density).toInt() else 0
        val (leftRoom, rightRoom) = sideRooms()
        return CompactWidthFit(
            leftRoom = if (leftRoom == Int.MAX_VALUE) leftRoom else leftRoom - slack,
            rightRoom = if (rightRoom == Int.MAX_VALUE) rightRoom else rightRoom - slack,
            cell = geo.contentSize.toInt(),
            spacing = maxOf(geo.contentGap, MIN_CELL_SPACING_DP * density).toInt(),
            inset = ((geo.compactHeight - geo.contentSize * TYPICAL_CONTENT_FRACTION) / 2f).toInt(),
            bubbleHeight = geo.compactHeight,
            mirrored = geo.anchor == CameraAnchor.Center && settings.isIslandBalanceCompactEnabled(),
        ).measure(before, after, leftHub, rightHub, CompactCellWidths::get)
    }

    private var lastContentSuppressed = false

    private fun applySuppression() {
        val contentSuppressed = isContentSuppressed
        if (contentSuppressed != lastContentSuppressed) {
            lastContentSuppressed = contentSuppressed
            activePlugins.forEach { it.onSuppressionChanged(contentSuppressed) }
        }
        controller.setSuppressed(contentSuppressed || revealing || hiding)
        windowHost.setInteractionsDisabled(
            isFullscreenApp && settings.isIslandKeepInFullscreenEnabled() && settings.isIslandDisableInteractionsInFullscreenEnabled(),
        )
        syncGestureHitbox()
        syncReplicaVisibility()
        if (running) syncStatusBar()
    }

    private fun complicationCount(state: IslandUiState): Int =
        state.arrangement.visibleItems.count { state.items[it]?.placement == CompactPlacement.Dynamic } +
            listOfNotNull(state.sideBubble, state.splitBubble).size

    private fun syncStatusBar() {
        val dynamic = settings.getBoolean(IslandSettings.KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR, false) && !barOnly
        val compact = settings.getBoolean(IslandSettings.KEY_ISLAND_COMPACT_HIDE_STATUS_BAR, false) && !barOnly
        val selective = settings.getBoolean(IslandSettings.KEY_ISLAND_HIDE_ICONS_ENABLED, false) && !barOnly
        val replicated = statusBarReplica.isShowing
        if (!dynamic && !compact && !selective && !replicated) {
            IslandStatusBarHider.restore(service)
            return
        }
        val state = controller.state.value
        val peekOrExpanded = dynamic && (state.stage == IslandStage.Line || state.stage == IslandStage.Expanded)
        val crowdedCompact = compact && state.stage == IslandStage.Compact && complicationCount(state) >= 2
        val flags = mutableSetOf<String>()
        if (replicated) {
            val items = settings.getIslandStatusBarReplicateItems()
            if (IslandSettings.ISLAND_STATUSBAR_ITEM_TIME in items) flags += StatusBarManager.FLAG_CLOCK
            if (IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY in items || IslandSettings.ISLAND_STATUSBAR_ITEM_NETWORK in items) {
                flags += StatusBarManager.FLAG_SYSTEM_ICONS
            }
            if (IslandSettings.ISLAND_STATUSBAR_ITEM_NOTIFICATIONS in items) flags += StatusBarManager.FLAG_NOTIFICATION_ICONS
        }
        if (peekOrExpanded || crowdedCompact) {
            flags += StatusBarManager.FLAG_SYSTEM_ICONS
            flags += StatusBarManager.FLAG_NOTIFICATION_ICONS
            flags += StatusBarManager.FLAG_CLOCK
        }
        if (selective && state.stage != IslandStage.Hidden) {
            settings.getIslandHideIcons().forEach {
                when (it) {
                    IslandSettings.ISLAND_HIDE_ICON_SYSTEM -> flags += StatusBarManager.FLAG_SYSTEM_ICONS
                    IslandSettings.ISLAND_HIDE_ICON_NOTIFICATIONS -> flags += StatusBarManager.FLAG_NOTIFICATION_ICONS
                    IslandSettings.ISLAND_HIDE_ICON_CLOCK -> flags += StatusBarManager.FLAG_CLOCK
                }
            }
        }
        IslandStatusBarHider.applyFlags(service, flags)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        key ?: return
        val baseKey = key.substringBefore('@')
        if (VISIBILITY_PREFIXES.any { baseKey.startsWith(it) }) applyVisibilityRules()
        if (baseKey == IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE && !settings.isIslandEnabled()) updateState()
        when (baseKey) {
            IslandSettings.KEY_ISLAND_ENABLED, IslandSettings.KEY_ISLAND_KEEP_ON_LANDSCAPE,
            IslandSettings.KEY_ISLAND_KEEP_IN_FULLSCREEN, IslandSettings.KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN -> updateState()
            IslandSettings.KEY_ISLAND_HIDE_PORTRAIT,
            IslandSettings.KEY_ISLAND_HIDE_LANDSCAPE -> updateState()
            IslandSettings.KEY_ISLAND_ALWAYS_GESTURES, IslandSettings.KEY_ISLAND_ALWAYS_GESTURES_PORTRAIT_ONLY,
            IslandSettings.KEY_SHOW_DUO, IslandSettings.KEY_DUO_ENABLED, IslandSettings.KEY_DUO_SHOW_WHEN_ISLAND_DISMISSED,
            IslandSettings.KEY_DUO_ISLAND_COMBINED -> syncGestureHitbox()
            IslandSettings.KEY_ISLAND_DISMISSIBLE -> {
                if (!settings.isIslandDismissibleEnabled()) controller.restoreIsland()
                if (running) applyConfig()
                syncGestureHitbox()
            }
            IslandSettings.KEY_ISLAND_PREFER_STILL, IslandSettings.KEY_ISLAND_NEVER_STILL -> pokeStillness()
            IslandSettings.KEY_ISLAND_PRIORITY_ORDER, IslandSettings.KEY_ISLAND_PROVIDERS -> if (running) reloadPriorities()
            IslandSettings.KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR, IslandSettings.KEY_ISLAND_COMPACT_HIDE_STATUS_BAR,
            IslandSettings.KEY_ISLAND_HIDE_ICONS_ENABLED, IslandSettings.KEY_ISLAND_HIDE_ICONS -> syncStatusBar()
            IslandSettings.KEY_ISLAND_HIDE_WHEN_SCREEN_OFF, IslandSettings.KEY_ISLAND_SHOW_WHEN -> applySuppression()
            IslandSettings.KEY_ISLAND_HIDE_IN_OWNER_APP, IslandSettings.KEY_ISLAND_HIDE_MEDIA_IN_OWNER_APP,
            IslandSettings.KEY_ISLAND_NAVIGATION_HIDE_IN_APP -> applyOwnerAppHiding()
            in LAUNCHER_ONLY_KEYS, IslandSettings.KEY_ISLAND_PROVIDERS_LAUNCHER_ONLY -> applyVisibilityRules()
            IslandSettings.KEY_ISLAND_PROVIDERS_ON_UPDATE, IslandSettings.KEY_ISLAND_PEEK_DURATION_MS -> applyUpdateOnly()
            IslandSettings.KEY_ISLAND_HIDE_ON_SHADE -> applySuppression()
            IslandSettings.KEY_ISLAND_PREVIEW_RING -> if (running) applyPreviewRing()
            IslandSettings.KEY_ISLAND_PREVIEW_STAGE -> applyPreviewStage()
            IslandSettings.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP ->
                if (running) SystemBridge.current.suppressHeadsUp(settings.shouldSuppressSystemHeadsUp())
            in CONFIG_KEYS -> if (running) applyConfig()
        }
        if (running && baseKey in HEADS_UP_KEYS) SystemBridge.current.suppressHeadsUp(settings.shouldSuppressSystemHeadsUp())
        if (baseKey in LIVE_UPDATE_HIDING_KEYS) LiveUpdateSnoozer.onSettingChanged()
        if (baseKey in ESSENTIALS_CARD_KEYS) IslandNotificationListener.instance?.refreshEssentialsDuplicates()
        if (running) {
            statusBarReplica.refresh()
            if (baseKey == IslandSettings.KEY_ISLAND_SHOW_NAVIGATION) IslandNotificationListener.instance?.refreshProgressNow()
            activePlugins.filter { key in it.settingKeys }.forEach { it.refresh() }
        }
    }

    private companion object {
        const val REVEAL_DELAY_MS = 160L
        const val OUTSIDE_DISMISS_GRACE_MS = 1000L
        const val HIDE_SETTLE_MS = 700L
        const val SETTLE_MS = 300L
        const val SHADE_FOREGROUND_GRACE_MS = 500L
        const val MAX_ATTACH_RETRIES = 4
        const val ATTACH_RETRY_BASE_MS = 60L
        const val HOLD_TICK_MS = 1000L
        private const val LOCK_POLL_MS = 300L
        const val PREVIEW_SOURCE = "preview"
        const val PREVIEW_KEY = "preview.sample"
        const val QUEUE_PREVIEW_SOURCE = "preview.queue"
        const val QUEUE_PREVIEW_KEY = "preview.queue.sample"
        const val QUEUE_PREVIEW_HOLD_MS = 5000L
        const val CALLS_ENTRY = "calls"
        val ESSENTIALS_CARD_KEYS = setOf(
            IslandSettings.KEY_ISLAND_SHOW_FLASHLIGHT,
            IslandSettings.KEY_ISLAND_PROVIDERS,
            IslandSettings.KEY_ISLAND_PROVIDERS_HIDDEN,
        )
        val LIVE_UPDATE_HIDING_KEYS = setOf(
            IslandSettings.KEY_ISLAND_HIDE_LIVE_UPDATES,
            IslandSettings.KEY_ISLAND_LIVE_UPDATES_FILTER_APPS,
            IslandSettings.KEY_ISLAND_LIVE_UPDATES_SELECTED_APPS,
        )
        val LAUNCHER_ONLY_KEYS = setOf(
            IslandSettings.KEY_ISLAND_TIME_BATTERY_LAUNCHER_ONLY,
            IslandSettings.KEY_ISLAND_CALENDAR_LAUNCHER_ONLY,
            IslandSettings.KEY_ISLAND_ALARM_LAUNCHER_ONLY,
        )
        val VISIBILITY_PREFIXES = listOf(
            IslandSettings.KEY_ISLAND_LAUNCHER_MODE_PREFIX,
            IslandSettings.KEY_ISLAND_ROTATION_MODE_PREFIX,
            IslandSettings.KEY_ISLAND_LOCK_MODE_PREFIX,
            IslandSettings.KEY_ISLAND_CHIP_PREFIX,
            IslandSettings.KEY_ISLAND_BRIEF_ONLY_PREFIX,
            IslandSettings.KEY_ISLAND_BRIEF_ENABLED,
            IslandSettings.KEY_ISLAND_BUBBLE_PREFIX,
        )
        val CONFIG_KEYS = setOf(
            IslandSettings.KEY_ISLAND_NOTIF_THEMED_BUBBLE,
            IslandSettings.KEY_ISLAND_SECONDARY_BUBBLE_SIDE,
            IslandSettings.KEY_ISLAND_SECONDARY_BUBBLE_SPLIT,
            IslandSettings.KEY_ISLAND_LIVE_ORDER,
            IslandSettings.KEY_ISLAND_SWIPE_SWITCH_BUBBLES,
            IslandSettings.KEY_ISLAND_LIVE_UPDATES_EXPANDED,
            IslandSettings.KEY_ISLAND_SECONDARY_BUBBLE,
            IslandSettings.KEY_ISLAND_NOTIF_BUBBLE,
            IslandSettings.KEY_ISLAND_USE_AUTO_DETECT,
            IslandSettings.KEY_ISLAND_CAMERA_OFFSET_X,
            IslandSettings.KEY_ISLAND_CAMERA_OFFSET_Y,
            IslandSettings.KEY_ISLAND_CAMERA_SIZE,
            IslandSettings.KEY_ISLAND_MAX_WIDTH,
            IslandSettings.KEY_ISLAND_PEEK_WIDTH,
            IslandSettings.KEY_ISLAND_INLINE_PEEK,
            IslandSettings.KEY_ISLAND_CUTOUT_GAP,
            IslandSettings.KEY_ISLAND_CAMERA_GAP_ENABLED,
            IslandSettings.KEY_ISLAND_PADDING_AROUND,
            IslandSettings.KEY_ISLAND_EXPANDED_WIDTH,
            IslandSettings.KEY_ISLAND_ICON_COLOR_MODE,
            IslandSettings.KEY_ISLAND_ICON_COLOR_CUSTOM,
            IslandSettings.KEY_ISLAND_ICON_MATERIAL_YOU,
            IslandSettings.KEY_ISLAND_THEMED_TEXT,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_ENABLED,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_COLOR,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_DYNAMIC,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_THICKNESS,
            IslandSettings.KEY_ISLAND_BORDER_OUTLINE_HIDE_EXPANDED,
            IslandSettings.KEY_ISLAND_SHADOW,
            IslandSettings.KEY_ISLAND_SHADOW_BLUR,
            IslandSettings.KEY_ISLAND_SHADOW_SPREAD,
            IslandSettings.KEY_ISLAND_SHADOW_OFFSET_Y,
            IslandSettings.KEY_ISLAND_SHADOW_OPACITY,
            IslandSettings.KEY_ISLAND_SHADOW_DYNAMIC,
            IslandSettings.KEY_ISLAND_SHADOW_INVERT_DARK,
            IslandSettings.KEY_ISLAND_SHADOW_WHEN,
            IslandSettings.KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION,
            IslandSettings.KEY_ISLAND_PULSE_SHADOW_BLUR,
            IslandSettings.KEY_ISLAND_PULSE_SHADOW_SPREAD_DP,
            IslandSettings.KEY_ISLAND_PULSE_SHADOW_OFFSET_Y,
            IslandSettings.KEY_ISLAND_PULSE_SHADOW_OPACITY,
            IslandSettings.KEY_ISLAND_PULSE_SHADOW_DURATION_MS,
            IslandSettings.KEY_ISLAND_EXPANDED_ROUNDNESS,
            IslandSettings.KEY_ISLAND_EXPANDED_PADDING,
            IslandSettings.KEY_ISLAND_EXPANDED_TOP_PADDING,
            IslandSettings.KEY_ISLAND_EXPANDED_OFFSET_Y,
            IslandSettings.KEY_ISLAND_EXPANDED_BOTTOM_PADDING,
            IslandSettings.KEY_ISLAND_EXPANDED_TIMEOUT_MS,
            IslandSettings.KEY_ISLAND_LINE_STAGE_ENABLED,
            IslandSettings.KEY_ISLAND_EXPANDED_SCALE,
            IslandSettings.KEY_ISLAND_CAROUSEL_SCALE,
            IslandSettings.KEY_ISLAND_FONT_SCALE,
            IslandSettings.KEY_ISLAND_ANIMATION_SPEED,
            IslandSettings.KEY_ISLAND_CLOSE_BOUNCE,
            IslandSettings.KEY_ISLAND_CAMERA_POSITION,
            IslandSettings.KEY_ISLAND_ORIENTATION_PROFILES,
            IslandSettings.KEY_ISLAND_HIDE_PORTRAIT,
            IslandSettings.KEY_ISLAND_HIDE_LANDSCAPE,
            IslandSettings.KEY_ISLAND_LANDSCAPE_TOP_SPACING,
            IslandSettings.KEY_ISLAND_BOND_EDGE,
            IslandSettings.KEY_ISLAND_BOND_SCALE,
            IslandSettings.KEY_ISLAND_ALWAYS_BOND,
            IslandSettings.KEY_ISLAND_BOND_KEEP_GAP,
            IslandSettings.KEY_ISLAND_BALANCE_COMPACT,
            IslandSettings.KEY_ISLAND_PERSISTENT_ORDER,
            IslandSettings.KEY_ISLAND_DISMISS_DIRECTION,
            IslandSettings.KEY_ISLAND_GESTURE_HINTS,
            IslandSettings.KEY_ISLAND_NEURAL_EXPRESSIVE,
            IslandSettings.KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS,
            IslandSettings.KEY_ISLAND_TRANSPARENCY,
            IslandSettings.KEY_ISLAND_TRANSPARENCY_INTENSITY,
            IslandSettings.KEY_ISLAND_BACKDROP_BLUR,
            IslandSettings.KEY_ISLAND_BACKDROP_BLUR_RADIUS,
            IslandSettings.KEY_ISLAND_PROGRESSIVE_BLUR,
            IslandSettings.KEY_ISLAND_MOTION_BLUR,
            IslandSettings.KEY_ISLAND_SHOW_GLOW,
            IslandSettings.KEY_ISLAND_GLOW_INTENSITY,
            IslandSettings.KEY_ISLAND_GLOW_SIZE,
            IslandSettings.KEY_ISLAND_GLOW_DYNAMIC,
            IslandSettings.KEY_ISLAND_GLOW_COLOR,
            IslandSettings.KEY_ISLAND_SECONDARY_BUBBLE,
            IslandSettings.KEY_ISLAND_NOTIF_HUB_ICONS,
            IslandSettings.KEY_ISLAND_SECONDARY_BUBBLE_SIDE,
            IslandSettings.KEY_ISLAND_SECONDARY_BUBBLE_SPLIT,
            IslandSettings.KEY_ISLAND_LIVE_ORDER,
            IslandSettings.KEY_ISLAND_SWIPE_SWITCH_BUBBLES,
            IslandSettings.KEY_ISLAND_LIVE_UPDATES_EXPANDED,
            IslandSettings.KEY_ISLAND_MAX_ITEMS,
            IslandSettings.KEY_ISLAND_STATUSBAR_AWARE_WIDTH,
            IslandSettings.KEY_ISLAND_STATUSBAR_IGNORE_NOTIFICATIONS,
            IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE,
            IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE_ITEMS,
            IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE_SYSTEM_NOTIFICATIONS,
        )
        private const val STATUS_BAR_POLL_MS = 1000L
        private const val STATUS_BAR_MARGIN_DP = 10f
        private const val STATUS_BAR_TOLERANCE_DP = 2f
        private const val GROW_SLACK_DP = 12f
        private val BAR_ONLY_PLUGINS = setOf("notifications", "signal")
        private val HEADS_UP_KEYS = setOf(
            IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE,
            IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE_ITEMS,
            IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE_SYSTEM_NOTIFICATIONS,
        )
        private const val REPLICA_UNLOCK_WINDOW_MS = 1500L
        private const val REPLICA_UNLOCK_DELAY_MS = 600L
        private const val MIN_CELL_SPACING_DP = 4f
        private const val TYPICAL_CONTENT_FRACTION = 0.7f
    }
}

private fun islandTypography() = Typography().run {
    copy(
        bodyLarge = bodyLarge.copy(fontFamily = IslandFontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = IslandFontFamily),
        bodySmall = bodySmall.copy(fontFamily = IslandFontFamily),
        labelLarge = labelLarge.copy(fontFamily = IslandFontFamily),
        labelMedium = labelMedium.copy(fontFamily = IslandFontFamily),
        labelSmall = labelSmall.copy(fontFamily = IslandFontFamily),
        titleMedium = titleMedium.copy(fontFamily = IslandFontFamily),
        titleSmall = titleSmall.copy(fontFamily = IslandFontFamily),
    )
}
