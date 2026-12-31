package com.sameerasw.island.plugins.call

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.telecom.TelecomManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.PhoneCalls
import com.sameerasw.island.R
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.model.CompactPlacement
import com.sameerasw.island.model.ExpandedContent
import com.sameerasw.island.model.IslandItem
import com.sameerasw.island.model.IslandPriority
import com.sameerasw.island.model.IslandShake
import com.sameerasw.island.model.LineContent
import com.sameerasw.island.model.PluginRequest
import com.sameerasw.island.plugins.BaseIslandPlugin
import com.sameerasw.island.plugins.launchPackage
import com.sameerasw.island.plugins.sendPendingIntent
import com.sameerasw.island.service.IslandNotificationListener
import com.sameerasw.island.service.LiveUpdateSnoozer
import com.sameerasw.island.state.IslandStillness
import com.sameerasw.island.ui.components.IslandBitmap
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.RollingText
import com.sameerasw.island.ui.components.islandAccent
import com.sameerasw.island.utils.call.CallActionRole
import com.sameerasw.island.utils.call.CallNotificationAction
import com.sameerasw.island.utils.call.CallPhase
import com.sameerasw.island.utils.call.CallSnapshot
import com.sameerasw.island.utils.call.CallStateRepository
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CallPlugin : BaseIslandPlugin() {
    override val id = "call"

    override val settingKeys = setOf(IslandSettings.KEY_ISLAND_SHOW_CALLS, IslandSettings.KEY_ISLAND_CALL_RING_SHAKE)

    private fun popUp() {
        val c = ctx ?: return
        val sticky = settings.getBoolean(IslandSettings.KEY_ISLAND_CALL_STICKY, false)
        val mode = settings.getString(IslandSettings.KEY_ISLAND_CALL_SHOW_MODE, IslandSettings.ISLAND_CALL_SHOW_PEEK)
        when {
            mode == IslandSettings.ISLAND_CALL_SHOW_COMPACT -> Unit
            mode == IslandSettings.ISLAND_CALL_SHOW_PEEK && settings.isIslandLineStageEnabled() ->
                c.request(PluginRequest.Peek(ITEM_KEY, settings.getIslandTimeoutMs(), sticky))
            else -> c.request(PluginRequest.Expand(ITEM_KEY, sticky))
        }
    }

    private var call: CallSnapshot? = null
    private var ticker: Job? = null
    private var observer: Job? = null

    override fun onStart() {
        val c = ctx!!
        observer = c.scope.launch {
            CallStateRepository.state.collect { next ->
                val previous = call
                call = next
                val startedRinging = next?.phase == CallPhase.Ringing && previous?.phase != CallPhase.Ringing
                if (next == null) restoreHeadsUpAfterCall()
                restartTicker()
                render()
                if (startedRinging) {
                    if (enabled(next)) popUp() else releaseHeadsUpForCall()
                }
            }
        }
    }

    private var headsUpReleased = false

    private fun releaseHeadsUpForCall() {
        if (!settings.isIslandSuppressSystemHeadsUpEnabled()) return
        try {
            SystemBridge.current.suppressHeadsUp(false)
            headsUpReleased = true
        } catch (_: Exception) {
        }
    }

    private fun restoreHeadsUpAfterCall() {
        if (!headsUpReleased) return
        headsUpReleased = false
        try {
            if (settings.isIslandSuppressSystemHeadsUpEnabled()) SystemBridge.current.suppressHeadsUp(true)
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        restoreHeadsUpAfterCall()
        observer?.cancel()
        ticker?.cancel()
        call = null
    }

    override fun refresh() = render()

    private val phone get() = IslandHost.current.extras.phoneCalls

    // Calls from an app's notification need no phone permission
    private fun enabled(snap: CallSnapshot? = call): Boolean {
        if (!settings.isIslandShowCallsEnabled()) return false
        val phoneOnly = snap?.fromTelephony == true && snap.appName == null && snap.answerIntent == null && snap.endIntent == null
        return !phoneOnly || phone?.permitted == true
    }

    private fun restartTicker() {
        ticker?.cancel()
        if (call == null) return
        ticker = ctx?.scope?.launch {
            while (isActive) {
                val startedAt = call?.takeIf { it.phase == CallPhase.Active }?.startedAt
                IslandStillness.awaitTick(
                    1000L - System.currentTimeMillis() % 1000L,
                    startedAt?.let { IslandStillness.msToMinuteChange(System.currentTimeMillis() - it, false) } ?: IslandStillness.msToNextMinute(),
                )
                CallStateRepository.reconcile(context, activeNotificationKeys())
                if (call?.phase == CallPhase.Active) render()
            }
        }
    }

    private fun activeNotificationKeys(): Set<String>? = try {
        val listener = IslandNotificationListener.instance ?: return null
        val keys = listener.activeNotifications.orEmpty().map { it.key }.toMutableSet()
        LiveUpdateSnoozer.snoozedNotifications().forEach { keys += it.key }
        keys
    } catch (_: Exception) {
        null
    }

    private fun render() {
        val snap = call
        if (ctx == null || snap == null || !enabled()) {
            publish(null)
            return
        }
        val ringing = snap.phase == CallPhase.Ringing
        val caller = snap.name ?: snap.number ?: context.getString(R.string.island_call_incoming)
        val incomingLabel = snap.appName?.let { context.getString(R.string.island_call_incoming_app, it) }
            ?: context.getString(R.string.island_call_incoming)
        val status = if (ringing) snap.text ?: incomingLabel else elapsed(snap.startedAt)
        val subtitle = listOfNotNull(snap.number?.takeIf { snap.name != null && snap.name != it }, snap.text?.takeIf { !ringing })
            .joinToString(" · ").takeIf { it.isNotEmpty() }
        val appIcon = snap.appIcon?.takeIf { !isDefaultDialer(snap.packageName) }
        val photo = snap.photo ?: appIcon
        val badge = appIcon ?: photo
        val buttons = buttonsFor(snap, ringing)
        publish(
            IslandItem(
                key = ITEM_KEY,
                chipLabel = status.takeUnless { ringing },
                priority = IslandPriority.CALL,
                placement = CompactPlacement.Dynamic,
                shake = IslandShake.Ringing.takeIf { ringing && settings.getBoolean(IslandSettings.KEY_ISLAND_CALL_RING_SHAKE, false) },
                compact = listOf(
                    CompactCell("call.avatar") { IslandBitmap(badge, 22.dp, circle = appIcon == null, fallbackRes = R.drawable.rounded_call_24) },
                    if (ringing) {
                        CompactCell("call.ringing") { RingingIcon() }
                    } else {
                        CompactCell("call.timer", edgePadded = true) { RollingText(status) }
                    },
                ),
                line = LineContent(
                    icon = { IslandBitmap(badge, 24.dp, circle = appIcon == null, fallbackRes = R.drawable.rounded_call_24) },
                    start = caller,
                    end = status,
                    endSlot = ringingSlot(ringing),
                ),
                expanded = ExpandedContent { scope ->
                    CallExpanded(
                        caller = caller,
                        number = subtitle,
                        photo = photo,
                        ringing = ringing,
                        status = status,
                        buttons = buttons,
                        scope = scope,
                    )
                },
                accent = null,
                onOpen = { openCall(snap) },
                sourcePackage = snap.packageName,
            ),
        )
    }

    private fun buttonsFor(snap: CallSnapshot, ringing: Boolean): List<CallButtonSpec> =
        phone?.takeIf { usesPhone(snap) }?.let { phoneButtons(snap, ringing, it) }
            ?: snap.allActions.ifEmpty { legacyActions(snap, ringing) }.take(MAX_NOTIFICATION_BUTTONS).map(::notificationButton)

    private fun usesPhone(snap: CallSnapshot): Boolean {
        if (!snap.fromTelephony) return false
        val hasOwn = snap.allActions.isNotEmpty() || snap.answerIntent != null || snap.endIntent != null
        return !hasOwn || snap.packageName == null ||
            CallStateRepository.isPhoneApp(snap.packageName, guarded<String?>(null) { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage })
    }

    private fun phoneButtons(snap: CallSnapshot, ringing: Boolean, phone: PhoneCalls): List<CallButtonSpec> {
        val end = CallButtonSpec(
            key = "end",
            icon = R.drawable.rounded_call_end_24,
            label = snap.endLabel ?: context.getString(if (ringing) R.string.island_call_decline else R.string.island_call_end),
            style = CallButtonStyle.End,
            onClick = {
                guarded(Unit) { phone.end() }
                null
            },
        )
        if (!ringing) return snap.extraActions.take(MAX_NOTIFICATION_BUTTONS - 1).map(::notificationButton) + end
        val answer = CallButtonSpec(
            key = "answer",
            icon = R.drawable.rounded_call_24,
            label = snap.answerLabel ?: context.getString(R.string.island_call_answer),
            style = CallButtonStyle.Answer,
            onClick = {
                guarded(Unit) { phone.answer() }
                null
            },
        )
        return listOf(end, answer)
    }

    private fun isDefaultDialer(packageName: String?): Boolean =
        packageName != null && packageName == guarded<String?>(null) { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }

    private fun notificationButton(action: CallNotificationAction): CallButtonSpec {
        val style = when (action.role) {
            CallActionRole.Answer -> CallButtonStyle.Answer
            CallActionRole.Decline, CallActionRole.HangUp -> CallButtonStyle.End
            else -> CallButtonStyle.Neutral
        }
        val icon = when (action.role) {
            CallActionRole.Answer -> R.drawable.rounded_call_24
            CallActionRole.Decline, CallActionRole.HangUp -> R.drawable.rounded_call_end_24
            CallActionRole.Mute -> R.drawable.rounded_mic_24
            CallActionRole.Speaker -> R.drawable.rounded_volume_up_24
            CallActionRole.Hold -> R.drawable.rounded_pause_24
            CallActionRole.Video -> R.drawable.rounded_videocam_24
            CallActionRole.Other -> null
        }
        val on = when (action.role) {
            CallActionRole.Mute -> action.active ?: guarded(false) { audioManager()?.isMicrophoneMute == true }
            CallActionRole.Speaker -> action.active ?: guarded(false) { speakerOn() }
            else -> false
        }
        return ownButton(action, icon, on = on, onIcon = if (action.role == CallActionRole.Mute) R.drawable.rounded_mic_off_24 else null, style = style)
    }

    private fun audioManager(): AudioManager? = context.getSystemService(AudioManager::class.java)

    @Suppress("DEPRECATION")
    private fun speakerOn(): Boolean {
        val audio = audioManager() ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audio.communicationDevice?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        } else {
            audio.isSpeakerphoneOn
        }
    }

    private fun legacyActions(snap: CallSnapshot, ringing: Boolean): List<CallNotificationAction> = buildList {
        val answer = snap.answerIntent
        val end = snap.endIntent
        if (ringing) {
            if (end != null) add(CallNotificationAction(CallActionRole.Decline, snap.endLabel ?: context.getString(R.string.island_call_decline), end))
            if (answer != null) add(CallNotificationAction(CallActionRole.Answer, snap.answerLabel ?: context.getString(R.string.island_call_answer), answer))
        } else if (end != null) {
            add(CallNotificationAction(CallActionRole.HangUp, snap.endLabel ?: context.getString(R.string.island_call_end), end))
        }
    }

    private fun ownButton(
        action: CallNotificationAction,
        icon: Int?,
        on: Boolean,
        onIcon: Int? = null,
        style: CallButtonStyle = CallButtonStyle.Neutral,
    ) = CallButtonSpec(
        key = "own:${action.role}:${action.title}",
        icon = icon,
        onIcon = onIcon,
        label = action.title,
        style = style,
        initialOn = on,
        onClick = {
            val sent = guarded(false) { sendPendingIntent(context, action.intent) }
            if (sent && action.role in TOGGLE_ROLES) !on else null
        },
    )

    private fun openCall(snap: CallSnapshot) {
        if (sendPendingIntent(context, snap.contentIntent)) return
        if (phone?.showInCallScreen() == true) return
        val pkg = snap.packageName
            ?: guarded<String?>(null) { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }
            ?: return
        launchPackage(context, pkg)
    }

    private fun <T> guarded(fallback: T, block: () -> T): T = try {
        block()
    } catch (_: Exception) {
        fallback
    }

    private fun elapsed(startedAt: Long): String {
        if (IslandStillness.isStill) return IslandStillness.coarse(System.currentTimeMillis() - startedAt, false)
        val total = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
        else String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }

    companion object {
        const val ITEM_KEY = "call"
        private const val MAX_NOTIFICATION_BUTTONS = 3
        private val TOGGLE_ROLES = setOf(CallActionRole.Mute, CallActionRole.Speaker)
    }
}

private fun ringingSlot(ringing: Boolean): (@Composable () -> Unit)? = if (ringing) ({ RingingIcon() }) else null

@Composable
private fun RingingIcon() {
    IslandIcon(R.drawable.rounded_call_24, tint = islandAccent(), size = 18.dp)
}
