package com.sameerasw.island.service

// Essentials' notifications that can be turned on and off, by the setting key Essentials publishes
object EssentialsAlerts {
    private val keys = mapOf(
        "automation_notifications" to "island_alert_send_notification",
        "automations" to "island_alert_automations",
        "modes" to "island_alert_modes",
        "shutup_restore_channel" to "island_alert_shut_up",
        "shutup_alerts_channel" to "island_alert_auto_freeze",
        "app_updates" to "island_alert_app_updates",
        "screenshot_cleanup" to "island_alert_screenshots",
        "screenshot_cleanup_result" to "island_alert_screenshots",
        "location_reached_channel" to "island_alert_travel",
        "location_reached_channel_alarm" to "island_alert_travel",
        "shizuku_status_channel" to "island_alert_shizuku",
    )

    fun keyFor(channelId: String?): String? = keys[channelId]
}
