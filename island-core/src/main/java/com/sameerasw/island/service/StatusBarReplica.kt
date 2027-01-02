package com.sameerasw.island.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.view.RoundedCorner
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import com.sameerasw.island.IslandTimeFormat
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.duo.DuoContrast
import com.sameerasw.island.plugins.signal.SignalPlugin
import com.sameerasw.island.plugins.timebattery.BatteryStatus
import com.sameerasw.island.plugins.timebattery.batteryIdleColor
import com.sameerasw.island.plugins.timebattery.batteryStateColor
import com.sameerasw.island.plugins.timebattery.readBatteryStatus
import com.sameerasw.island.state.CameraAnchor
import com.sameerasw.island.state.CameraGeometry
import com.sameerasw.island.state.IslandStillness
import com.sameerasw.island.ui.StatusBarReplicaContent
import com.sameerasw.island.utils.ForceInvertUtils
import com.sameerasw.island.utils.NetworkUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

internal class StatusBarReplicaState {
    var time by mutableStateOf("")
    var items by mutableStateOf(emptySet<String>())
    var switchSides by mutableStateOf(false)
    var maxIcons by mutableStateOf(8)
    var iconSizeDp by mutableStateOf(14f)
    var battery by mutableStateOf<BatteryStatus?>(null)
    var batteryColor by mutableStateOf<Color?>(null)
    var batteryGlyph by mutableStateOf(false)
    var batteryLevelShown by mutableStateOf(false)
    var batteryStatusIcon by mutableStateOf(true)
    var cellLevel by mutableStateOf<Int?>(null)
    var wifiLevel by mutableStateOf<Int?>(null)
    var mobileModeShown by mutableStateOf(false)
    var iconColor by mutableStateOf<Color?>(null)
    var timeOnRight by mutableStateOf(false)
    var theme by mutableStateOf(IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_SYSTEM)
    var systemNight by mutableStateOf(false)
    var backdropLight by mutableStateOf<Boolean?>(null)
    var hidden by mutableStateOf(true)
    var topPx by mutableStateOf(0)
    var heightPx by mutableStateOf(0)
    var contentPx by mutableStateOf(0)
    var overflow by mutableStateOf(IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NUMBER)
    var fontScale by mutableStateOf(1f)
    var sidePaddingPx by mutableStateOf(0)
    var pushToEnds by mutableStateOf(false)
    var screenWidthPx by mutableStateOf(0)
    var islandLeftPx by mutableStateOf(0)
    var islandRightPx by mutableStateOf(0)
    var islandShown by mutableStateOf(false)
    var cameraSide by mutableStateOf(0)
    var leftWidthPx by mutableStateOf(0)
    var rightWidthPx by mutableStateOf(0)
    var islandExtraLeftPx by mutableStateOf(0)
    var islandExtraRightPx by mutableStateOf(0)
}

internal class StatusBarReplica(
    private val context: Context,
    private val wm: WindowManager,
    private val settings: IslandSettings,
    private val onEdges: (leftEnd: Int, rightStart: Int) -> Unit,
) {
    private val state = StatusBarReplicaState()
    private val handler = Handler(Looper.getMainLooper())
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
    private val telephony = context.getSystemService(TelephonyManager::class.java)
    private var view: ComposeView? = null
    private var contrast: DuoContrast? = null
    private var telephonyCallback: Any? = null
    private var cellLevel = 0
    private var screenWidth = 0
    private var leftWidth = 0
    private var rightWidth = 0

    private var wantsHidden = true
    private val reveal = Runnable { state.hidden = false }

    val isAttached: Boolean get() = view != null

    val isShowing: Boolean get() = view != null && !wantsHidden

    fun show(geometry: CameraGeometry, wrapper: @Composable (@Composable () -> Unit) -> Unit) {
        screenWidth = geometry.screenWidth
        state.cameraSide = when (geometry.anchor) {
            CameraAnchor.Start -> -1
            CameraAnchor.End -> 1
            CameraAnchor.Center -> 0
        }
        state.screenWidthPx = screenWidth
        state.topPx = geometry.surfaceTop.roundToInt()
        state.heightPx = geometry.compactHeight.roundToInt()
        state.contentPx = geometry.contentSize.roundToInt()
        state.sidePaddingPx = sidePadding()
        val rect = Rect(0, 0, screenWidth, state.topPx + state.heightPx * 2)
        if (view == null) {
            val created = ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                ForceInvertUtils.optOut(this)
                setContent { wrapper { StatusBarReplicaContent(state, ::onSideMeasured) } }
            }
            if (!SharedOverlayWindow.attach(context, wm, SharedOverlayWindow.Layer.StatusBar, created, rect)) return
            view = created
            contrast = DuoContrast(created, ::backdropArea) { light -> if (light != null) state.backdropLight = light }
            start()
        } else {
            SharedOverlayWindow.setRect(SharedOverlayWindow.Layer.StatusBar, rect)
            reportEdges()
        }
        SharedOverlayWindow.setReach(SharedOverlayWindow.Layer.StatusBar, rect.bottom)
        refresh()
    }

    fun detach() {
        val current = view ?: return
        contrast?.enabled = false
        contrast = null
        stop()
        SharedOverlayWindow.detach(SharedOverlayWindow.Layer.StatusBar, current)
        view = null
        leftWidth = 0
        rightWidth = 0
        handler.removeCallbacks(reveal)
        wantsHidden = true
        state.hidden = true
        state.backdropLight = null
    }

    fun setHidden(hidden: Boolean, revealDelayMs: Long) {
        if (hidden) {
            wantsHidden = true
            handler.removeCallbacks(reveal)
            state.hidden = true
        } else if (wantsHidden) {
            wantsHidden = false
            handler.postDelayed(reveal, revealDelayMs)
        }
    }

    fun setIsland(left: Int, right: Int, shown: Boolean, extraLeft: Int, extraRight: Int) {
        state.islandShown = shown
        state.islandExtraLeftPx = extraLeft
        state.islandExtraRightPx = extraRight
        state.islandLeftPx = left
        state.islandRightPx = right
    }

    fun renewContrast() {
        contrast?.renew()
    }

    fun refresh() {
        if (view == null) return
        state.items = settings.getIslandStatusBarReplicateItems()
        state.overflow = settings.getIslandStatusBarReplicateOverflow()
        state.switchSides = settings.isIslandStatusBarSwitchSidesEnabled()
        state.maxIcons = settings.getIslandStatusBarReplicateMaxIcons()
        state.iconSizeDp = settings.getIslandStatusBarReplicateIconSize()
        state.timeOnRight = settings.getIslandStatusBarReplicateTimeSide() == IslandSettings.ISLAND_CAMERA_POSITION_RIGHT
        state.theme = settings.getIslandStatusBarReplicateTheme()
        state.fontScale = settings.getIslandRenderFontScale()
        state.pushToEnds = settings.isIslandStatusBarReplicatePushEndsEnabled()
        state.systemNight = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val customIcons = settings.getString(IslandSettings.KEY_ISLAND_ICON_COLOR_MODE, null) == IslandSettings.ISLAND_ICON_COLOR_CUSTOM &&
            !settings.getBoolean(IslandSettings.KEY_ISLAND_ICON_MATERIAL_YOU, true)
        state.iconColor = if (customIcons) {
            runCatching {
                Color(AndroidColor.parseColor(settings.getString(IslandSettings.KEY_ISLAND_ICON_COLOR_CUSTOM, null) ?: "#FFFFFF"))
            }.getOrNull()
        } else {
            null
        }
        contrast?.enabled = state.theme == IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DYNAMIC &&
            SystemBridge.current.supports(IslandBridgeContract.FEATURE_ADAPTIVE_CONTRAST)
        readTime()
        readBattery(null)
        readNetwork()
    }

    private fun sidePadding(): Int {
        val density = context.resources.displayMetrics.density
        val corner = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
        } else {
            0
        }
        return maxOf(16f * density, corner * 0.45f).roundToInt()
    }

    private fun onSideMeasured(left: Boolean, width: Int) {
        if (left) leftWidth = width else rightWidth = width
        reportEdges()
    }

    private fun reportEdges() {
        if (leftWidth == 0 || rightWidth == 0) return
        val side = state.cameraSide
        val leftEnd = when {
            side < 0 -> 0
            side > 0 -> leftWidth + rightWidth
            else -> leftWidth
        }
        val rightStart = when {
            side < 0 -> screenWidth - leftWidth - rightWidth
            side > 0 -> screenWidth
            else -> screenWidth - rightWidth
        }
        handler.post { if (view != null) onEdges(leftEnd, rightStart) }
    }

    private fun backdropArea(out: Rect): Boolean {
        if (state.hidden) return false
        out.set(0, state.topPx, screenWidth, state.topPx + state.heightPx)
        return true
    }

    private val clockTick = Runnable { readTime() }

    private fun readTime() {
        handler.removeCallbacks(clockTick)
        val seconds = settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_SHOW_SECONDS, false) && !IslandStillness.isStill
        val now = System.currentTimeMillis()
        val time = IslandTimeFormat.format(context, settings, now, seconds = seconds)
        state.time = if (settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_DAY_SUFFIX, false)) {
            "$time ${SimpleDateFormat("EEE", Locale.getDefault()).format(Date(now))}"
        } else {
            time
        }
        if (seconds) handler.postDelayed(clockTick, 1000L - now % 1000L)
    }

    private fun readBattery(intent: Intent?) {
        val status = readBatteryStatus(context, intent) ?: return
        val stateColor = batteryStateColor(settings, status)
        state.battery = status
        state.batteryColor = stateColor ?: batteryIdleColor(settings)
        state.batteryGlyph = settings.getIslandBatteryStyle() == IslandSettings.ISLAND_BATTERY_STYLE_ICON
        state.batteryLevelShown = settings.isIslandBatteryPercentageEnabled() &&
            (!settings.isIslandBatteryPercentageConditional() || stateColor != null)
        state.batteryStatusIcon = settings.isIslandBatteryStatusIconEnabled()
    }

    private fun readNetwork() {
        val airplane = Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        val wifiLevel = NetworkUtil.underlyingWifi(connectivity)?.let { NetworkUtil.wifiLevel(wifi, it) }
        val mobileLevel = cellLevel.takeIf {
            wifiLevel == null && !airplane && telephony?.simState == TelephonyManager.SIM_STATE_READY
        }
        val lowOnly = settings.isIslandSignalLowOnlyEnabled()
        val shown = settings.isIslandShowNetworkEnabled() &&
            IslandSettings.ISLAND_STATUSBAR_ITEM_NETWORK in settings.getIslandStatusBarReplicateItems()
        state.wifiLevel = wifiLevel?.takeIf { shown && !(lowOnly && it > SignalPlugin.LOW_LEVEL) }
        state.cellLevel = mobileLevel?.takeIf { shown && !(lowOnly && it > SignalPlugin.LOW_LEVEL) }
        state.mobileModeShown = settings.isIslandSignalShowModeEnabled()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> readBattery(intent)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> readBattery(null)
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> readNetwork()
                else -> readTime()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = readNetwork()

        override fun onLost(network: Network) = readNetwork()
    }

    private fun onCellStrength(strength: SignalStrength?) {
        cellLevel = strength?.level?.coerceIn(0, 4) ?: 0
        readNetwork()
    }

    private fun start() {
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback, handler) }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) = onCellStrength(signalStrength)
                }
                telephony?.registerTelephonyCallback(context.mainExecutor, callback)
                telephonyCallback = callback
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) = onCellStrength(signalStrength)
                }
                @Suppress("DEPRECATION")
                telephony?.listen(listener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
                telephonyCallback = listener
            }
        }
    }

    private fun stop() {
        handler.removeCallbacks(clockTick)
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (telephonyCallback as? TelephonyCallback)?.let { telephony?.unregisterTelephonyCallback(it) }
            } else {
                @Suppress("DEPRECATION")
                (telephonyCallback as? PhoneStateListener)?.let { telephony?.listen(it, PhoneStateListener.LISTEN_NONE) }
            }
        }
        telephonyCallback = null
    }
}
