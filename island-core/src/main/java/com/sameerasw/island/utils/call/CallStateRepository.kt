package com.sameerasw.island.utils.call

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import com.sameerasw.island.IslandHost
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CallPhase { Ringing, Active }

data class CallSnapshot(
    val phase: CallPhase,
    val number: String?,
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
    val fromTelephony: Boolean = false,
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

    private var telephony: CallSnapshot? = null

    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "call-state") }
    private val contactLookup by lazy { Executors.newSingleThreadExecutor { r -> Thread(r, "caller-lookup") } }

    // Only reported by hosts that provide PhoneCalls
    fun onCallStateChanged(context: Context, state: Int, number: String?) = worker.execute {
        val previous = telephony
        telephony = telephonySnapshot(context, state, number, previous)
        if (telephony == null) dropDialerNotificationCalls(context)
        if (previous == null && telephony?.phase == CallPhase.Ringing) forgetRingingStarts()
        publish()
        resolveContact()
    }

    private fun resolveContact() {
        val call = telephony ?: return
        val number = call.number ?: return
        val phone = IslandHost.current.extras.phoneCalls ?: return
        if (call.name != null && call.photo != null) return
        contactLookup.execute {
            val name = phone.callerName(number)
            val photo = phone.callerPhoto(number)
            worker.execute {
                val current = telephony?.takeIf { it.number == number } ?: return@execute
                telephony = current.copy(name = name ?: current.name, photo = photo ?: current.photo)
                publish()
            }
        }
    }

    private fun telephonySnapshot(context: Context, state: Int, number: String?, previous: CallSnapshot?): CallSnapshot? {
        val phase = when (state) {
            TelephonyManager.CALL_STATE_RINGING -> CallPhase.Ringing
            TelephonyManager.CALL_STATE_OFFHOOK -> CallPhase.Active
            else -> return null
        }
        val same = previous?.takeIf { number == null || it.number == number }
        return CallSnapshot(
            phase = phase,
            number = number ?: previous?.number,
            name = same?.name,
            photo = same?.photo,
            incoming = phase == CallPhase.Ringing || previous?.incoming == true,
            startedAt = same?.takeIf { it.phase == phase }?.startedAt ?: System.currentTimeMillis(),
            packageName = defaultDialer(context),
            fromTelephony = true,
        )
    }

    private fun defaultDialer(context: Context): String? =
        runCatching { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()

    private fun dropDialerNotificationCalls(context: Context) {
        val dialer = defaultDialer(context) ?: return
        drop(notificationCalls.values.filter { it.packageName == dialer }.map { it.key })
    }

    fun isPhoneApp(packageName: String?, defaultDialer: String?): Boolean =
        packageName != null && (packageName == defaultDialer || packageName.endsWith(".incallui"))

    private fun forgetRingingStarts() = notificationCalls.values
        .filter { it.startedAt == null && isPhoneApp(it.packageName, telephony?.packageName) }
        .forEach { activeSince.remove(it.key) }

    private fun drop(keys: List<String>) = keys.forEach {
        notificationCalls.remove(it)
        activeSince.remove(it)
    }

    fun onCallNotificationPosted(context: Context, sbn: StatusBarNotification) = worker.execute {
        val call = try {
            CallNotificationParser.parse(context, sbn)
        } catch (_: Exception) {
            null
        } ?: return@execute
        if (!call.ringing && !(telephony?.phase == CallPhase.Ringing && isPhoneApp(call.packageName, telephony?.packageName))) {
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

    // Null keys mean notifications can't be read right now
    fun reconcile(context: Context, notificationKeys: Set<String>?) = worker.execute {
        val gone = if (notificationKeys == null) emptyList() else notificationCalls.keys.filter { it !in notificationKeys }
        drop(gone)
        val hungUp = telephony != null && IslandHost.current.extras.phoneCalls?.isIdle == true
        if (hungUp) {
            telephony = null
            dropDialerNotificationCalls(context)
        }
        if (hungUp || gone.isNotEmpty()) publish()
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
        _state.value = fromNotification?.let { merge(it, telephony) } ?: telephony
    }

    private fun merge(call: NotificationCall, phone: CallSnapshot?): CallSnapshot {
        val phoneRinging = phone?.phase == CallPhase.Ringing && isPhoneApp(call.packageName, phone.packageName)
        val ringing = call.ringing || phoneRinging
        val phase = if (ringing) CallPhase.Ringing else CallPhase.Active
        return CallSnapshot(
            phase = phase,
            number = phone?.number,
            name = call.caller ?: phone?.name ?: phone?.number,
            photo = call.photo ?: phone?.photo,
            incoming = ringing || phone?.incoming == true,
            startedAt = activeSince[call.key] ?: phone?.startedAt ?: call.postedAt,
            appName = call.appName,
            appIcon = call.appIcon,
            packageName = call.packageName,
            answerIntent = call.answerIntent,
            endIntent = call.endIntent,
            contentIntent = call.contentIntent,
            fromTelephony = phone != null,
            extraActions = call.extraActions,
            allActions = call.allActions,
            text = call.text,
            answerLabel = call.answerLabel,
            endLabel = call.endLabel,
        )
    }
}
