package com.sameerasw.island.utils.call

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.service.notification.StatusBarNotification
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CallPhase { Ringing, Active }

data class CallSnapshot(
    val phase: CallPhase,
    val name: String?,
    val photo: Bitmap?,
    val incoming: Boolean,
    val startedAt: Long,
    val appName: String? = null,
    val appIcon: Bitmap? = null,
    val packageName: String? = null,
    val answerIntent: PendingIntent? = null,
    val endIntent: PendingIntent? = null,
    val contentIntent: PendingIntent? = null,
    val extraActions: List<CallNotificationAction> = emptyList(),
    val allActions: List<CallNotificationAction> = emptyList(),
    val text: String? = null,
    val answerLabel: String? = null,
    val endLabel: String? = null,
)

object CallStateRepository {
    private val _state = MutableStateFlow<CallSnapshot?>(null)
    val state: StateFlow<CallSnapshot?> = _state.asStateFlow()

    private val notificationCalls = LinkedHashMap<String, NotificationCall>()
    private val activeSince = HashMap<String, Long>()

    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "call-state") }

    fun onCallNotificationPosted(context: Context, sbn: StatusBarNotification) = worker.execute {
        val call = try {
            CallNotificationParser.parse(context, sbn)
        } catch (_: Exception) {
            null
        } ?: return@execute
        if (!call.ringing) {
            val notified = call.startedAt
            if (notified != null) activeSince[call.key] = notified else activeSince.putIfAbsent(call.key, System.currentTimeMillis())
        }
        notificationCalls[call.key] = call
        publish()
    }

    fun onCallNotificationRemoved(key: String) = worker.execute {
        activeSince.remove(key)
        if (notificationCalls.remove(key) != null) publish()
    }

    fun reconcile(notificationKeys: Set<String>) = worker.execute {
        val gone = notificationCalls.keys.filter { it !in notificationKeys }
        gone.forEach {
            notificationCalls.remove(it)
            activeSince.remove(it)
        }
        if (gone.isNotEmpty()) publish()
    }

    fun clearNotificationCalls() = worker.execute {
        notificationCalls.clear()
        activeSince.clear()
        publish()
    }

    private fun publish() {
        val fromNotification = notificationCalls.values
            .sortedWith(compareByDescending<NotificationCall> { it.ringing }.thenByDescending { it.postedAt })
            .firstOrNull()
        _state.value = fromNotification?.let(::snapshot)
    }

    private fun snapshot(call: NotificationCall): CallSnapshot {
        val phase = if (call.ringing) CallPhase.Ringing else CallPhase.Active
        return CallSnapshot(
            phase = phase,
            name = call.caller,
            photo = call.photo,
            incoming = call.ringing,
            startedAt = activeSince[call.key] ?: call.postedAt,
            appName = call.appName,
            appIcon = call.appIcon,
            packageName = call.packageName,
            answerIntent = call.answerIntent,
            endIntent = call.endIntent,
            contentIntent = call.contentIntent,
            extraActions = call.extraActions,
            allActions = call.allActions,
            text = call.text,
            answerLabel = call.answerLabel,
            endLabel = call.endLabel,
        )
    }
}
