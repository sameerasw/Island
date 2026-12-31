package com.sameerasw.island.utils.charging

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ChargingAssistantAction(val title: String, val intent: PendingIntent)

data class ChargingAssistantNotice(
    val key: String,
    val title: String?,
    val text: String,
    val contentIntent: PendingIntent?,
    val actions: List<ChargingAssistantAction>,
    val isStatus: Boolean = false,
) {
    val percent: String? get() = PERCENT.find(text)?.value

    val detail: String?
        get() = percent?.let { text.substringBefore('\n').replaceFirst(it, "").trim(*DETAIL_TRIM).takeIf(String::isNotEmpty) }

    private companion object {
        val PERCENT = Regex("""\p{Nd}{1,3}\s?%|%\s?\p{Nd}{1,3}""")
        val DETAIL_TRIM = charArrayOf(' ', '(', ')', '（', '）', '·', '-', '–', ',')
    }
}

object ChargingAssistantRepository {
    private const val SYSTEM_UI = "com.android.systemui"

    // Nothing OS
    private const val CHANNEL_ID = "charging_assistant_channel_id"

    // One UI
    private const val SAMSUNG_STATUS_TAG = "charging_state"
    private const val SAMSUNG_SUMMARY_TAG = "INSIGNIFICANT"

    private val _notice = MutableStateFlow<ChargingAssistantNotice?>(null)
    val notice: StateFlow<ChargingAssistantNotice?> = _notice.asStateFlow()

    fun isCandidate(sbn: StatusBarNotification): Boolean =
        sbn.packageName == SYSTEM_UI && (sbn.notification?.channelId == CHANNEL_ID || sbn.tag == SAMSUNG_STATUS_TAG)

    fun isHiddenAlert(sbn: StatusBarNotification): Boolean =
        sbn.packageName == SYSTEM_UI && (sbn.tag == SAMSUNG_STATUS_TAG || sbn.tag == SAMSUNG_SUMMARY_TAG)

    fun onPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification
        val title = notification.text(Notification.EXTRA_TITLE)
        val text = notification.text(Notification.EXTRA_TEXT) ?: notification.text(Notification.EXTRA_BIG_TEXT)
        val body = text ?: title
        if (body == null) {
            onRemoved(sbn.key)
            return
        }
        _notice.value = ChargingAssistantNotice(
            key = sbn.key,
            title = title.takeIf { text != null },
            text = body,
            contentIntent = notification.contentIntent,
            actions = notification.actions.orEmpty().mapNotNull { action ->
                val label = action.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                action.actionIntent?.let { ChargingAssistantAction(label, it) }
            },
            isStatus = sbn.tag == SAMSUNG_STATUS_TAG,
        )
    }

    fun onRemoved(key: String) {
        if (_notice.value?.key == key) _notice.value = null
    }

    fun clear() {
        _notice.value = null
    }

    private fun Notification.text(key: String): String? =
        extras.getCharSequence(key)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
}
