package com.sameerasw.island.bridge

import android.content.Intent
import android.graphics.Rect
import android.view.SurfaceControl
import com.sameerasw.island.utils.BluetoothBatteryUtils.BluetoothDeviceBattery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BridgeState { UNAVAILABLE, NOT_APPROVED, CONNECTING, CONNECTED }

data class BridgeStatus(
    val state: BridgeState = BridgeState.UNAVAILABLE,
    val features: Set<String> = emptySet(),
    val longPressLabel: String? = null,
    // Null when Essentials is too old for Duo actions
    val duoActions: Map<String, String>? = null,
)

data class ActiveMode(val name: String?, val type: Int, val iconRes: Int?)

data class HotspotUsage(val clients: Int?, val bytes: Long?)

interface SystemBridge {
    val status: StateFlow<BridgeStatus>
    val connected: Boolean
    val longPressLabel: String?

    // Labels of the actions Essentials runs for Duo, by gesture
    val duoActions: Map<String, String>

    fun connect()
    fun showStatus(status: BridgeStatus)
    fun approvalIntent(): Intent?
    fun longPressSettingsIntent(): Intent?
    fun duoSettingsIntent(gesture: String): Intent?
    fun exportConfig(): String?
    fun supports(feature: String): Boolean
    fun openMediaOutput(): Boolean
    fun runLongPressAction()
    fun runDuoAction(gesture: String)
    fun reportDuo(running: Boolean, available: Boolean)

    // Reports true for a light screen behind the area, false for a dark one and null when it isn't known
    fun watchBackdrop(displayId: Int, layer: SurfaceControl?, area: Rect, onChanged: (Boolean?) -> Unit)
    fun stopWatchingBackdrop()
    fun hideStatusBar(flags: Set<String>)
    fun suppressHeadsUp(suppressed: Boolean)
    fun setBrightness(value: Float): Boolean
    fun setRingerMode(mode: Int): Boolean
    fun isChargeLimited(): Boolean
    fun bluetoothBatteries(): List<BluetoothDeviceBattery>
    fun isAppFrozen(packageName: String): Boolean
    fun unfreezeApp(packageName: String): Boolean
    fun openAsBubble(packageName: String): Boolean
    fun activeMode(): ActiveMode?
    fun isHotspotEnabled(): Boolean
    fun hotspotUsage(): HotspotUsage?
    fun vpnOwnerPackage(): String?

    companion object {
        @Volatile
        var current: SystemBridge = NoBridge
    }
}

object NoBridge : SystemBridge {
    override val status = MutableStateFlow(BridgeStatus()).asStateFlow()
    override val connected = false
    override val longPressLabel: String? = null
    override val duoActions: Map<String, String> = emptyMap()

    override fun connect() = Unit
    override fun showStatus(status: BridgeStatus) = Unit
    override fun approvalIntent(): Intent? = null
    override fun longPressSettingsIntent(): Intent? = null
    override fun duoSettingsIntent(gesture: String): Intent? = null
    override fun exportConfig(): String? = null
    override fun supports(feature: String) = false
    override fun openMediaOutput() = false
    override fun runLongPressAction() = Unit
    override fun runDuoAction(gesture: String) = Unit
    override fun reportDuo(running: Boolean, available: Boolean) = Unit
    override fun watchBackdrop(displayId: Int, layer: SurfaceControl?, area: Rect, onChanged: (Boolean?) -> Unit) = Unit
    override fun stopWatchingBackdrop() = Unit
    override fun hideStatusBar(flags: Set<String>) = Unit
    override fun suppressHeadsUp(suppressed: Boolean) = Unit
    override fun setBrightness(value: Float) = false
    override fun setRingerMode(mode: Int) = false
    override fun isChargeLimited() = false
    override fun bluetoothBatteries(): List<BluetoothDeviceBattery> = emptyList()
    override fun isAppFrozen(packageName: String) = false
    override fun unfreezeApp(packageName: String) = false
    override fun openAsBubble(packageName: String) = false
    override fun activeMode(): ActiveMode? = null
    override fun isHotspotEnabled() = false
    override fun hotspotUsage(): HotspotUsage? = null
    override fun vpnOwnerPackage(): String? = null
}
