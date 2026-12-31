package com.sameerasw.island.bridge

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.SurfaceControl
import com.sameerasw.island.bridge.api.IIslandBridge
import com.sameerasw.island.bridge.api.IIslandClient
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.link.AppProcess
import com.sameerasw.island.link.IslandLink
import com.sameerasw.island.service.IslandAccessibilityService
import com.sameerasw.island.utils.AccessibilityAccess
import com.sameerasw.island.utils.BluetoothBatteryUtils.BluetoothDeviceBattery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object EssentialsBridge : SystemBridge {
    private const val TAG = "EssentialsBridge"
    private const val REBIND_DELAY_MS = 5_000L
    private const val BETA_SUFFIX = ".beta"

    private data class IslandReport(val running: Boolean, val dismissible: Boolean, val dismissed: Boolean)

    private lateinit var app: Context
    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "essentials-bridge").apply { isDaemon = true } }

    private val _status = MutableStateFlow(BridgeStatus())
    override val status = _status.asStateFlow()

    @Volatile
    private var api: IIslandBridge? = null
    private var bound = false

    @Volatile
    private var hiddenFlags = emptySet<String>()

    @Volatile
    private var headsUpSuppressed = false

    @Volatile
    private var report: IslandReport? = null

    @Volatile
    private var duoRunning: Boolean? = null

    @Volatile
    private var duoAvailable: Boolean? = null

    // Main thread only
    private var onBackdrop: ((Boolean?) -> Unit)? = null

    private val chargeLimited = Cached(false) { it.isChargeLimited }
    private val batteries = Cached(emptyList<BluetoothDeviceBattery>()) { bridge -> bridge.bluetoothBatteries.map(::batteryOf) }

    private val rebind = Runnable(::connect)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            val bridge = IIslandBridge.Stub.asInterface(binder)
            worker.execute { handshake(bridge) }
        }

        override fun onServiceDisconnected(name: ComponentName) = lose(BridgeState.CONNECTING)

        override fun onBindingDied(name: ComponentName) {
            unbind()
            lose(BridgeState.CONNECTING)
            mainHandler.removeCallbacks(rebind)
            mainHandler.postDelayed(rebind, REBIND_DELAY_MS)
        }
    }

    private val client = object : IIslandClient.Stub() {
        override fun openBrief() = onMain { it.openBrief() }

        override fun openHub() = onMain { it.openHub() }

        override fun showDismissed() = onMain { it.showDismissed() }

        override fun showSwipeHint(shown: Boolean, expandsApp: Boolean, proximity: Float) =
            onMain { it.showSwipeHint(shown, expandsApp, proximity) }

        override fun onStatusChanged(status: Bundle?) {
            mainHandler.post {
                if (status != null) {
                    if (api != null) publish(status)
                } else {
                    unbind()
                    lose(BridgeState.NOT_APPROVED)
                }
            }
        }

        override fun setIslandEnabled(enabled: Boolean) {
            mainHandler.post { IslandSettings(app).setIslandEnabled(enabled) }
        }

        override fun setDuoEnabled(enabled: Boolean) {
            mainHandler.post { IslandSettings(app).setDuoEnabled(enabled) }
        }

        override fun onBackdropChanged(backdrop: Int) {
            mainHandler.post {
                onBackdrop?.invoke(
                    when (backdrop) {
                        IslandBridgeContract.BACKDROP_LIGHT -> true
                        IslandBridgeContract.BACKDROP_DARK -> false
                        else -> null
                    },
                )
            }
        }

        private fun onMain(block: (IslandAccessibilityService) -> Unit) {
            mainHandler.post { IslandAccessibilityService.instance?.let(block) }
        }
    }

    fun init(context: Context) {
        app = context.applicationContext
        SystemBridge.current = this
    }

    // Essentials keeps one connection, and that is the pill's
    override fun showStatus(status: BridgeStatus) {
        _status.value = status
    }

    override fun connect() {
        if (AppProcess.isSettingsApp) {
            IslandLink.connectEssentials()
            return
        }
        if (bound) return
        val host = hostPackage()
        if (host == null) {
            _status.value = BridgeStatus()
            return
        }
        bound = try {
            app.bindService(bridgeIntent(host), connection, Context.BIND_AUTO_CREATE)
        } catch (e: SecurityException) {
            Log.w(TAG, "Essentials can't be bound", e)
            false
        }
        if (!bound) {
            runCatching { app.unbindService(connection) }
            _status.value = BridgeStatus()
        } else if (_status.value.state != BridgeState.NOT_APPROVED) {
            _status.value = BridgeStatus(BridgeState.CONNECTING)
        }
    }

    override fun approvalIntent(): Intent? = hostIntent(IslandBridgeContract.ACTION_APPROVE)

    override fun longPressSettingsIntent(): Intent? = hostIntent(IslandBridgeContract.ACTION_LONG_PRESS_SETTINGS)

    override fun duoSettingsIntent(gesture: String): Intent? =
        hostIntent(IslandBridgeContract.ACTION_DUO_SETTINGS)?.putExtra(IslandBridgeContract.EXTRA_GESTURE, gesture)

    override fun exportConfig(): String? = if (AppProcess.isSettingsApp) IslandLink.exportEssentials() else call(null) { it.exportIslandConfig() }

    fun reportState(running: Boolean, dismissible: Boolean, dismissed: Boolean) {
        val next = IslandReport(running, dismissible, dismissed)
        if (next == report) return
        report = next
        send { it.reportState(running, dismissible, dismissed) }
    }

    private fun hostIntent(action: String): Intent? = hostPackage()?.let { Intent(action).setPackage(it) }

    private fun bridgeIntent(host: String) = Intent(IslandBridgeContract.ACTION_BIND).setPackage(host)

    private fun hostPackage(): String? {
        val beta = app.packageName.endsWith(BETA_SUFFIX)
        return IslandBridgeContract.HOST_PACKAGES
            .sortedByDescending { it.endsWith(BETA_SUFFIX) == beta }
            .firstOrNull { app.packageManager.queryIntentServices(bridgeIntent(it), 0).isNotEmpty() }
    }

    private fun handshake(bridge: IIslandBridge) {
        val status = try {
            bridge.connect(client)
        } catch (e: Exception) {
            Log.w(TAG, "Handshake failed", e)
            mainHandler.post { lose(BridgeState.CONNECTING) }
            return
        }
        mainHandler.post {
            if (!bound) return@post
            if (status == null) {
                // Staying bound would keep Essentials running for nothing
                unbind()
                lose(BridgeState.NOT_APPROVED)
                return@post
            }
            api = bridge
            resend()
            publish(status)
        }
    }

    private fun resend() {
        val current = report
        when {
            current != null -> send { it.reportState(current.running, current.dismissible, current.dismissed) }
            // Otherwise the accessibility service is still starting and reports by itself
            !AccessibilityAccess.isGranted(app) -> send { it.reportState(false, false, false) }
        }
        send { it.hideStatusBar(hiddenFlags.toList()) }
        send { it.suppressHeadsUp(headsUpSuppressed) }
        // Duo hasn't reported yet while the accessibility service starts
        val duo = duoRunning ?: false.takeIf { !AccessibilityAccess.isGranted(app) }
        if (duo != null) send { it.reportDuo(duo) }
        duoAvailable?.let { available -> send { it.reportSwitches(available) } }
    }

    private fun publish(status: Bundle) {
        _status.value = BridgeStatus(
            state = BridgeState.CONNECTED,
            features = status.getStringArrayList(IslandBridgeContract.STATUS_FEATURES).orEmpty().toSet(),
            longPressLabel = status.getString(IslandBridgeContract.STATUS_LONG_PRESS_LABEL),
            duoActions = status.getBundle(IslandBridgeContract.STATUS_DUO_ACTIONS)?.let { labels ->
                labels.keySet().mapNotNull { gesture -> labels.getString(gesture)?.let { gesture to it } }.toMap()
            },
        )
        IslandAccessibilityService.instance?.onBridgeChanged()
    }

    private fun lose(state: BridgeState) {
        val wasConnected = api != null
        api = null
        _status.value = BridgeStatus(state)
        if (wasConnected) IslandAccessibilityService.instance?.onBridgeChanged()
    }

    private fun unbind() {
        if (!bound) return
        bound = false
        runCatching { app.unbindService(connection) }
    }

    private inline fun <T> call(fallback: T, block: (IIslandBridge) -> T): T = try {
        api?.let(block) ?: fallback
    } catch (e: Exception) {
        Log.w(TAG, "Essentials call failed", e)
        fallback
    }

    private inline fun send(block: (IIslandBridge) -> Unit) = call(Unit, block)

    override val connected: Boolean get() = api != null

    override val longPressLabel: String? get() = _status.value.longPressLabel

    override val duoActions: Map<String, String> get() = _status.value.duoActions.orEmpty()

    override fun supports(feature: String): Boolean = connected && feature in _status.value.features

    override fun hideStatusBar(flags: Set<String>) {
        hiddenFlags = flags
        send { it.hideStatusBar(flags.toList()) }
    }

    override fun suppressHeadsUp(suppressed: Boolean) {
        headsUpSuppressed = suppressed
        send { it.suppressHeadsUp(suppressed) }
    }

    override fun setBrightness(value: Float): Boolean = call(false) { it.setBrightness(value) }

    override fun setRingerMode(mode: Int): Boolean {
        if (!supports(IslandBridgeContract.FEATURE_SOUND_MODE)) return false
        send { it.setRingerMode(mode) }
        return true
    }

    override fun openMediaOutput(): Boolean {
        if (!connected) return false
        send { it.openMediaOutput() }
        return true
    }

    override fun runLongPressAction() = send { it.runLongPressAction() }

    override fun runDuoAction(gesture: String) = send { it.runDuoAction(gesture) }

    override fun reportDuo(running: Boolean, available: Boolean) {
        duoRunning = running
        duoAvailable = available
        send { it.reportDuo(running) }
        send { it.reportSwitches(available) }
    }

    override fun watchBackdrop(displayId: Int, layer: SurfaceControl?, area: Rect, onChanged: (Boolean?) -> Unit) {
        onBackdrop = onChanged
        send { it.startBackdrop(displayId, layer, area) }
    }

    override fun stopWatchingBackdrop() {
        if (onBackdrop == null) return
        onBackdrop = null
        send { it.stopBackdrop() }
    }

    override fun isChargeLimited(): Boolean = chargeLimited.get()

    override fun bluetoothBatteries(): List<BluetoothDeviceBattery> = batteries.get()

    override fun isAppFrozen(packageName: String): Boolean = call(false) { it.isAppFrozen(packageName) }

    override fun unfreezeApp(packageName: String): Boolean = call(false) { it.unfreezeApp(packageName) }

    override fun openAsBubble(packageName: String): Boolean = call(false) { it.openAsBubble(packageName) }

    override fun activeMode(): ActiveMode? = call(null) { bridge ->
        bridge.activeMode?.let { mode ->
            ActiveMode(
                name = mode.getString(IslandBridgeContract.MODE_NAME),
                type = mode.getInt(IslandBridgeContract.MODE_TYPE),
                iconRes = mode.getString(IslandBridgeContract.MODE_ICON)?.let(::drawableNamed),
            )
        }
    }

    override fun isHotspotEnabled(): Boolean = call(false) { it.isHotspotEnabled }

    override fun hotspotUsage(): HotspotUsage? = call(null) { bridge ->
        bridge.hotspotUsage?.let { HotspotUsage(it.intOrNull(IslandBridgeContract.HOTSPOT_CLIENTS), it.longOrNull(IslandBridgeContract.HOTSPOT_BYTES)) }
    }

    override fun vpnOwnerPackage(): String? = call(null) { it.vpnOwner }

    private fun drawableNamed(name: String): Int? =
        app.resources.getIdentifier(name, "drawable", app.packageName).takeIf { it != 0 }

    private fun batteryOf(bundle: Bundle) = BluetoothDeviceBattery(
        name = bundle.getString(IslandBridgeContract.BATTERY_NAME).orEmpty(),
        level = bundle.getInt(IslandBridgeContract.BATTERY_LEVEL, -1),
        address = bundle.getString(IslandBridgeContract.BATTERY_ADDRESS).orEmpty(),
        left = bundle.intOrNull(IslandBridgeContract.BATTERY_LEFT),
        right = bundle.intOrNull(IslandBridgeContract.BATTERY_RIGHT),
        case = bundle.intOrNull(IslandBridgeContract.BATTERY_CASE),
    )

    private fun Bundle.intOrNull(key: String): Int? = if (containsKey(key)) getInt(key) else null

    private fun Bundle.longOrNull(key: String): Long? = if (containsKey(key)) getLong(key) else null

    // The main thread gets the last known value while a new one loads
    private class Cached<T>(private val empty: T, private val read: (IIslandBridge) -> T) {
        @Volatile
        private var value = empty
        private val loading = AtomicBoolean(false)

        fun get(): T {
            if (!connected) return empty
            if (Looper.myLooper() != Looper.getMainLooper()) return load()
            if (loading.compareAndSet(false, true)) {
                worker.execute {
                    load()
                    loading.set(false)
                }
            }
            return value
        }

        private fun load(): T = call(empty, read).also { value = it }
    }
}
