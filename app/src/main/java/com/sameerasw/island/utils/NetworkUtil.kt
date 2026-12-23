package com.sameerasw.island.utils

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build

object NetworkUtil {
    private val nonVpnTransports =
        intArrayOf(
            NetworkCapabilities.TRANSPORT_WIFI,
            NetworkCapabilities.TRANSPORT_CELLULAR,
            NetworkCapabilities.TRANSPORT_ETHERNET,
            NetworkCapabilities.TRANSPORT_BLUETOOTH,
        )

    @Suppress("DEPRECATION")
    fun underlyingWifi(manager: ConnectivityManager?): NetworkCapabilities? {
        manager ?: return null
        val active = manager.activeNetwork ?: return null
        val activeCaps = manager.getNetworkCapabilities(active) ?: return null
        if (!activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            return activeCaps.takeIf { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) }
        }
        val declaresOtherTransport = nonVpnTransports.any { it != NetworkCapabilities.TRANSPORT_WIFI && activeCaps.hasTransport(it) }
        if (declaresOtherTransport && !activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null
        return manager.allNetworks
            .mapNotNull { manager.getNetworkCapabilities(it) }
            .firstOrNull { it.isPlainWifi() }
    }

    fun isWifiConnected(manager: ConnectivityManager?): Boolean = underlyingWifi(manager) != null

    // 0 to 4, or null when the phone doesn't tell
    fun wifiLevel(manager: WifiManager?, capabilities: NetworkCapabilities): Int? {
        var rssi: Int? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) rssi = (capabilities.transportInfo as? WifiInfo)?.rssi
        if (rssi == null || rssi <= UNKNOWN_RSSI) {
            @Suppress("DEPRECATION")
            rssi = runCatching { manager?.connectionInfo?.rssi }.getOrNull()
        }
        if (rssi == null || rssi <= UNKNOWN_RSSI) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && manager != null) {
            manager.calculateSignalLevel(rssi).coerceIn(0, 4)
        } else {
            @Suppress("DEPRECATION")
            WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
        }
    }

    private const val UNKNOWN_RSSI = -127

    private fun NetworkCapabilities.isPlainWifi() =
        hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            !hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
