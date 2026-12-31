package com.sameerasw.island.duo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.PowerManager
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.domain.model.ProgressNotificationData
import com.sameerasw.island.plugins.media.MediaSessionSource
import com.sameerasw.island.plugins.timebattery.readBatteryStatus
import com.sameerasw.island.service.IslandNotificationListener
import com.sameerasw.island.utils.AppUtil
import com.sameerasw.island.utils.NetworkUtil
import com.sameerasw.island.utils.TorchMonitor
import com.sameerasw.island.utils.TorchState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Keeps the ring's content up to date from the sources the island uses
internal class DuoFeed(
    private val context: Context,
    private val settings: IslandSettings,
    private val view: DuoOverlayView,
    private val handler: Handler,
) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
    private val telephony = context.getSystemService(TelephonyManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun start() {
        startBattery()
        startSignal()
        refresh()
    }

    // Picks up settings, so sources for hidden content aren't kept running
    fun refresh() {
        view.setCharging(charging, fastCharging)
        setTimeShown(settings.isDuoShowTimeEnabled())
        setMediaShown(settings.isDuoShowMediaEnabled())
        setProgressShown(settings.isDuoShowProgressEnabled())
        setTorchShown(settings.isDuoShowFlashlightEnabled())
    }

    fun stop() {
        setTimeShown(false)
        setMediaShown(false)
        setProgressShown(false)
        setTorchShown(false)
        stopBattery()
        stopSignal()
        scope.cancel()
    }

    private var charging = false
    private var fastCharging = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onBattery(intent.action, intent, animate = true)
    }

    private fun startBattery() {
        val sticky = runCatching {
            context.registerReceiver(
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_POWER_DISCONNECTED)
                    addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                },
            )
        }.getOrNull()
        onBattery(Intent.ACTION_BATTERY_CHANGED, sticky, animate = false)
    }

    private fun stopBattery() {
        runCatching { context.unregisterReceiver(batteryReceiver) }
    }

    private fun onBattery(action: String?, intent: Intent?, animate: Boolean) {
        val levels = intent.takeIf { action == Intent.ACTION_BATTERY_CHANGED }
            ?: context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = readBatteryStatus(context, levels) ?: return
        view.isPowerSaveMode = status.powerSave
        view.batteryLevel = status.level
        if (action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) return

        val now = when (action) {
            Intent.ACTION_POWER_CONNECTED -> true
            Intent.ACTION_POWER_DISCONNECTED -> false
            else -> status.charging
        }
        val started = now && !charging
        charging = now
        fastCharging = now && levels != null && isFastCharging(levels)
        if (animate && (started || action == Intent.ACTION_POWER_CONNECTED)) {
            view.triggerChargingAnimation(fastCharging)
        } else {
            view.setCharging(charging, fastCharging)
        }
    }

    private fun isFastCharging(intent: Intent): Boolean {
        // Some phones store these extras with another type
        fun number(name: String) = runCatching { intent.getIntExtra(name, -1) }.getOrDefault(-1)
        fun flag(name: String) = runCatching { intent.getBooleanExtra(name, false) }.getOrDefault(false)
        if (number("charger_type") >= 2 || number("charge_type") >= 3) return true
        if (flag("fast_charge") || flag("is_fast_charge")) return true

        val current = number("max_charging_current")
        val voltage = number("max_charging_voltage")
        if (current > 0 && voltage > 0) {
            val watts = current / 1_000_000.0 * (voltage / 1_000_000.0)
            if (watts >= 10.0) return true
            if (watts < 7.5) return false
        } else if (current >= 2_000_000) {
            return true
        }
        return number(BatteryManager.EXTRA_PLUGGED) == BatteryManager.BATTERY_PLUGGED_AC
    }

    private var cellLevel = 0
    private var telephonyCallback: Any? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = showSignal()

        override fun onLost(network: Network) = showSignal()
    }

    private fun showSignal() {
        val level = NetworkUtil.underlyingWifi(connectivity)?.let { NetworkUtil.wifiLevel(wifi, it) }
        view.isWifi = level != null
        view.signalLevel = level ?: cellLevel
    }

    private fun onCellLevel(strength: SignalStrength?) {
        cellLevel = strength?.level?.coerceIn(0, 4) ?: 0
        showSignal()
    }

    private fun startSignal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) onCellLevel(runCatching { telephony?.signalStrength }.getOrNull())
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback, handler) }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) = onCellLevel(signalStrength)
                }
                telephony?.registerTelephonyCallback(context.mainExecutor, callback)
                telephonyCallback = callback
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) = onCellLevel(signalStrength)
                }
                @Suppress("DEPRECATION")
                telephony?.listen(listener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
                telephonyCallback = listener
            }
        }
        showSignal()
    }

    private fun stopSignal() {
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

    private var timeShown = false

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = showTime()
    }

    private fun setTimeShown(shown: Boolean) {
        if (shown) showTime()
        if (shown == timeShown) return
        timeShown = shown
        if (shown) {
            ContextCompat.registerReceiver(
                context,
                timeReceiver,
                IntentFilter(Intent.ACTION_TIME_TICK).apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } else {
            runCatching { context.unregisterReceiver(timeReceiver) }
        }
    }

    private fun showTime() {
        val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
        view.currentTimeText = SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
    }

    private var sessions: MediaSessionSource? = null
    private var connections: Job? = null
    private var ticker: Job? = null
    private var playing: MediaController? = null
    private var artKey: String? = null
    private var art: Bitmap? = null

    private fun setMediaShown(shown: Boolean) {
        if (shown && sessions == null) {
            val source = MediaSessionSource(context, handler) { showMedia() }
            sessions = source
            source.start()
            // Media sessions are only readable once notification access is on
            connections = scope.launch { IslandNotificationListener.connections.collect { source.start() } }
        } else if (!shown && sessions != null) {
            connections?.cancel()
            sessions?.stop()
            sessions = null
        }
        showMedia()
    }

    private fun showMedia() {
        val skipped = settings.loadIslandMediaExcludedApps().filter { it.isEnabled }.map { it.packageName }.toSet()
        val candidates = sessions?.all.orEmpty().filter { it.packageName !in skipped && it.playbackState?.state == PlaybackState.STATE_PLAYING }
        val controller = candidates.firstOrNull { it.sessionToken == playing?.sessionToken } ?: candidates.firstOrNull()
        playing = controller
        if (controller == null) {
            ticker?.cancel()
            artKey = null
            art = null
            view.setMediaState(isPlaying = false, progress = 0f, appIcon = null)
            showProgress()
            return
        }
        loadArt(controller)
        showProgress()
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                playing?.let { view.setMediaState(isPlaying = true, progress = MediaSessionSource.position(it) * 100f, appIcon = art) }
                delay(MEDIA_TICK_MS)
            }
        }
    }

    private fun loadArt(controller: MediaController) {
        val metadata = controller.metadata
        val key = listOf(
            controller.packageName,
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST),
        ).joinToString("_")
        val isNew = key != artKey || art == null
        artKey = key
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                MediaSessionSource.embeddedArtwork(metadata)
                    ?: if (isNew) MediaSessionSource.artwork(context, metadata) ?: MediaSessionSource.appIcon(context, controller.packageName) else null
            }
            if (artKey == key && loaded != null) art = loaded
        }
    }

    private var progressShown = false
    private var progress: ProgressNotificationData? = null

    private val progressListener = object : IslandNotificationListener.ProgressNotificationListener {
        override fun onProgressNotificationUpdated(data: ProgressNotificationData?) {
            handler.post {
                progress = data
                showProgress()
            }
        }
    }

    private fun setProgressShown(shown: Boolean) {
        if (shown != progressShown) {
            progressShown = shown
            if (shown) {
                IslandNotificationListener.addProgressNotificationListener(progressListener)
                progress = IslandNotificationListener.getProgressNotifications().lastOrNull()
            } else {
                IslandNotificationListener.removeProgressNotificationListener(progressListener)
                progress = null
            }
        }
        showProgress()
    }

    private fun showProgress() {
        val current = progress?.takeIf { progressShown && playing == null }
        view.setProgressNotificationState(isActive = current != null, progress = current?.progress ?: 0f, icon = current?.icon)
    }

    private var torchJob: Job? = null

    private val torchIcon: Bitmap? by lazy {
        ContextCompat.getDrawable(context, R.drawable.rounded_flashlight_on_24)?.mutate()?.let {
            it.setTint(Color.WHITE)
            AppUtil.drawableToBitmap(it, TORCH_ICON_PX)
        }
    }

    private fun setTorchShown(shown: Boolean) {
        if (!shown) {
            torchJob?.cancel()
            torchJob = null
            showTorch(null)
        } else if (torchJob == null) {
            torchJob = scope.launch { TorchMonitor.states(context).collect(::showTorch) }
        }
    }

    private fun showTorch(state: TorchState?) {
        val on = state?.takeIf { it.on }
        view.setFlashlightState(
            isOn = on != null,
            brightnessProgress = if (on == null) 0f else if (on.adjustable) on.percent.toFloat() else 100f,
            icon = if (on == null) null else torchIcon,
        )
    }

    private companion object {
        const val MEDIA_TICK_MS = 500L
        const val TORCH_ICON_PX = 64
    }
}
