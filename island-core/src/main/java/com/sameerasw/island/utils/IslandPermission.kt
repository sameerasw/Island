package com.sameerasw.island.utils

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.sameerasw.island.R

private const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SDK = 37

enum class IslandPermission(
    @StringRes val title: Int,
    @StringRes val reason: Int,
    @DrawableRes val icon: Int,
    val runtimePermission: String? = null,
    private val runtimeSince: Int = 0,
) {
    ACCESSIBILITY(R.string.perm_accessibility_title, R.string.setup_accessibility_disclosure, R.drawable.rounded_settings_accessibility_24),
    NOTIFICATIONS(R.string.setup_notification_access_title, R.string.setup_notification_disclosure, R.drawable.rounded_notifications_unread_24),
    CALENDAR(
        R.string.perm_calendar_title,
        R.string.setup_calendar_reason,
        R.drawable.rounded_calendar_today_24,
        Manifest.permission.READ_CALENDAR,
    ),
    BLUETOOTH(
        R.string.perm_nearby_devices_title,
        R.string.setup_bluetooth_reason,
        R.drawable.rounded_bluetooth_24,
        Manifest.permission.BLUETOOTH_CONNECT,
        Build.VERSION_CODES.S,
    ),
    LOCAL_NETWORK(
        R.string.perm_local_network_title,
        R.string.setup_local_network_reason,
        R.drawable.rounded_wifi_24,
        ACCESS_LOCAL_NETWORK,
        LOCAL_NETWORK_SDK,
    ),
    WRITE_SETTINGS(R.string.perm_write_settings_title, R.string.setup_brightness_reason, R.drawable.rounded_brightness_6_24),
    DO_NOT_DISTURB(R.string.perm_notif_policy_title, R.string.setup_dnd_reason, R.drawable.rounded_do_not_disturb_on_24),
    ;

    val isNeeded: Boolean get() = Build.VERSION.SDK_INT >= runtimeSince

    fun isGranted(context: Context): Boolean = when {
        !isNeeded -> true
        runtimePermission != null ->
            ContextCompat.checkSelfPermission(context, runtimePermission) == PackageManager.PERMISSION_GRANTED
        this == ACCESSIBILITY -> AccessibilityAccess.isGranted(context)
        this == NOTIFICATIONS -> NotificationAccess.isGranted(context)
        this == WRITE_SETTINGS -> Settings.System.canWrite(context)
        else -> context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    }

    fun openSettings(context: Context) {
        when (this) {
            ACCESSIBILITY -> AccessibilityAccess.openSettings(context)
            NOTIFICATIONS -> NotificationAccess.openSettings(context)
            WRITE_SETTINGS -> open(context, Settings.ACTION_MANAGE_WRITE_SETTINGS, withPackage = true)
            DO_NOT_DISTURB -> open(context, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, withPackage = false)
            else -> open(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, withPackage = true)
        }
    }

    private fun open(context: Context, action: String, withPackage: Boolean) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (withPackage) intent.data = "package:${context.packageName}".toUri()
        runCatching { context.startActivity(intent) }
    }
}
