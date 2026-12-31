package com.sameerasw.island.utils.chronometer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import com.sameerasw.island.R
import com.sameerasw.island.utils.AppIconUtil
import com.sameerasw.island.utils.AppUtil
import com.sameerasw.island.utils.call.CallNotificationParser
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ChronometerAction(val title: String, val intent: PendingIntent?, val click: (() -> Unit)? = null) {
    fun perform(context: Context) {
        click?.invoke() ?: intent?.let { runCatching { it.send() } }
    }
}

data class ChronometerTimer(
    val label: String?,
    val countDown: Boolean,
    val base: Long,
    val running: Boolean,
    val frozenMillis: Long,
) {
    fun displayMillis(now: Long = System.currentTimeMillis()): Long = when {
        !running -> frozenMillis
        countDown -> (base - now).coerceAtLeast(0L)
        else -> (now - base).coerceAtLeast(0L)
    }
}

data class ChronometerEntry(
    val key: String,
    val packageName: String,
    val appName: String?,
    val appIcon: Bitmap?,
    val glyph: Bitmap?,
    val title: String?,

    val countDown: Boolean,
    val base: Long,
    val running: Boolean,
    
    val frozenMillis: Long,
    val actions: List<ChronometerAction>,
    val contentIntent: PendingIntent?,
    val postedAt: Long,
    val timers: List<ChronometerTimer> = emptyList(),
    val fromGroup: Boolean = false,
    val ringing: Boolean = false,
    val pauseLabel: String? = null,
) {
    fun split(): List<ChronometerEntry> =
        if (timers.isEmpty()) {
            listOf(this)
        } else {
            timers.mapIndexed { index, timer ->
                copy(
                    key = "$key#$index",
                    title = timer.label ?: title,
                    countDown = timer.countDown,
                    base = timer.base,
                    running = timer.running,
                    frozenMillis = timer.frozenMillis,
                    timers = emptyList(),
                    fromGroup = true,
                )
            }
        }

    // One notification can carry several timers, so the entry follows whichever finishes next
    fun focused(expiredGraceMs: Long, now: Long = System.currentTimeMillis()): ChronometerEntry {
        val live = timers.filterNot { !ringing && it.running && it.countDown && now - it.base > expiredGraceMs }
        val next = live.filter { it.running }.minByOrNull { if (it.countDown) it.base else Long.MAX_VALUE }
            ?: live.firstOrNull()
            ?: return this
        return copy(title = next.label ?: title, countDown = next.countDown, base = next.base, running = next.running, frozenMillis = next.frozenMillis)
    }

    fun displayMillis(now: Long = System.currentTimeMillis()): Long = when {
        !running -> frozenMillis
        countDown -> (base - now).coerceAtLeast(0L)
        else -> (now - base).coerceAtLeast(0L)
    }
}

object ChronometerRepository {
    private const val EXTRA_COUNT_DOWN = "android.chronometerCountDown"
    private const val EXTRA_SUBSTITUTE_APP_NAME = "android.substName"
    private const val RINGING_SLACK_MS = 1_000L
    private const val EXTRA_SAMSUNG_CHRONOMETER = "android.ongoingActivityNoti.chronometerRemoteView"

    
    private const val EXTRA_METRICS = "android.metrics"
    private const val EXTRA_METRICS_CRITICAL_INDEX = "android.metrics.criticalIndex"
    private const val KEY_LABEL = "label"
    private const val KEY_VALUE = "value"
    private const val KEY_TYPE = "_type"
    private const val TYPE_TIME_DIFFERENCE = 1
    private const val KEY_ZERO_TIME = "zeroTime"
    private const val KEY_ZERO_ELAPSED_REALTIME = "zeroElapsedRealtime"
    private const val KEY_PAUSED_DURATION = "pausedDuration"
    private const val KEY_METRIC_COUNT_DOWN = "countDown"

    private class TimeMetric(val label: String?, val countDown: Boolean, val zeroEpochMillis: Long?, val pausedMillis: Long?)

    private fun timeMetric(extras: Bundle): TimeMetric? {
        val metrics = metricBundles(extras) ?: return null
        val critical = metrics.getOrNull(extras.getInt(EXTRA_METRICS_CRITICAL_INDEX, 0))
        return (listOfNotNull(critical) + metrics).firstNotNullOfOrNull(::parseMetric)
    }

    @Suppress("DEPRECATION")
    private fun metricBundles(extras: Bundle): List<Bundle>? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArrayList(EXTRA_METRICS, Bundle::class.java)
            } else {
                extras.getParcelableArrayList(EXTRA_METRICS)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseMetric(metric: Bundle): TimeMetric? {
        if (metric.getBundle(KEY_VALUE)?.getInt(KEY_TYPE) != TYPE_TIME_DIFFERENCE) return null
        val value = metric.getBundle(KEY_VALUE) ?: return null
        val zeroEpoch = when {
            value.containsKey(KEY_ZERO_TIME) -> value.getLong(KEY_ZERO_TIME)
            
            value.containsKey(KEY_ZERO_ELAPSED_REALTIME) ->
                System.currentTimeMillis() + (value.getLong(KEY_ZERO_ELAPSED_REALTIME) - SystemClock.elapsedRealtime())
            else -> null
        }
        val paused = if (value.containsKey(KEY_PAUSED_DURATION)) value.getLong(KEY_PAUSED_DURATION) else null
        if (zeroEpoch == null && paused == null) return null
        return TimeMetric(metric.getString(KEY_LABEL), value.getBoolean(KEY_METRIC_COUNT_DOWN), zeroEpoch, paused)
    }

    private val _entries = MutableStateFlow<List<ChronometerEntry>>(emptyList())
    val entries: StateFlow<List<ChronometerEntry>> = _entries.asStateFlow()

    private val tracked = LinkedHashMap<String, ChronometerEntry>()

    // Google Recorder posts a custom media-style view with no chronometer extras; `when` is the recording start.
    private const val RECORDER_PACKAGE = "com.google.android.apps.recorder"
    private const val RECORDER_CHANNEL = "Record"
    private const val SYSTEMUI_PACKAGE = "com.android.systemui"
    private const val MOTO_RECORDER_CHANNEL = "screen_recording"
    const val SAMSUNG_CAPTURE_PACKAGE = "com.samsung.android.app.smartcapture"
    private const val SAMSUNG_RECORDER_CHANNEL = "CHANNEL_ID_RECORDING_SCREEN"
    const val VIVO_SCREENSHOT_PACKAGE = "com.vivo.smartshot"
    private const val VIVO_SCREENSHOT_CHANNEL = "SmartShotFunc"
    private const val CLOCK_RESYNC_MS = 2_000L
    private const val DESKCLOCK_PACKAGE = "com.google.android.deskclock"
    private val VIVO_RECORDER_VIEW_IDS = setOf("record_icon", "pause_record", "stop_record")

    private fun isRecorderSession(sbn: StatusBarNotification): Boolean =
        sbn.packageName == RECORDER_PACKAGE && sbn.notification.channelId == RECORDER_CHANNEL && sbn.isOngoing

    @Suppress("DEPRECATION")
    private fun isMotoScreenRecorder(sbn: StatusBarNotification): Boolean =
        sbn.packageName == SYSTEMUI_PACKAGE && sbn.notification.channelId == MOTO_RECORDER_CHANNEL && sbn.isOngoing &&
            (sbn.notification.bigContentView ?: sbn.notification.contentView) != null

    private fun isSamsungScreenRecorder(sbn: StatusBarNotification): Boolean =
        sbn.packageName == SAMSUNG_CAPTURE_PACKAGE && sbn.notification.channelId == SAMSUNG_RECORDER_CHANNEL && sbn.isOngoing

    @Suppress("DEPRECATION")
    private fun isVivoScreenRecorder(sbn: StatusBarNotification): Boolean =
        sbn.packageName == VIVO_SCREENSHOT_PACKAGE && sbn.notification.channelId == VIVO_SCREENSHOT_CHANNEL &&
            sbn.isOngoing && (sbn.notification.bigContentView ?: sbn.notification.contentView) != null

    fun isRecorder(sbn: StatusBarNotification): Boolean =
        isRecorderSession(sbn) || isMotoScreenRecorder(sbn) || isSamsungScreenRecorder(sbn) || isVivoScreenRecorder(sbn)

    @Suppress("DEPRECATION")
    private fun isDeskClockCustom(sbn: StatusBarNotification): Boolean =
        sbn.packageName == DESKCLOCK_PACKAGE &&
            (sbn.notification.bigContentView != null || sbn.notification.contentView != null)

    @Suppress("DEPRECATION")
    private fun samsungChronometer(n: Notification): RemoteViews? =
        n.extras.getParcelable(EXTRA_SAMSUNG_CHRONOMETER) as? RemoteViews

    private fun hasPauseIcon(context: Context, packageName: String, actions: Array<Notification.Action>?): Boolean =
        actions.orEmpty().any { action ->
            runCatching {
                val icon = action.getIcon() ?: return@runCatching false
                context.packageManager.getResourcesForApplication(packageName).getResourceEntryName(icon.resId).contains("pause")
            }.getOrDefault(false)
        }

    fun isCandidate(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification
        if (isRecorder(sbn)) return true
        if (CallNotificationParser.isCall(sbn) || n.category == Notification.CATEGORY_TRANSPORT) return false
        if (n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return false
        if (isDeskClockCustom(sbn) && !hasProgress(n.extras)) return true
        if (sbn.isOngoing && samsungChronometer(n) != null && !hasProgress(n.extras)) return true
        val chronometer = n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) || timeMetric(n.extras) != null
        
        return (chronometer && sbn.isOngoing && !hasProgress(n.extras)) || synchronized(this) { tracked.containsKey(sbn.key) }
    }

    private fun hasProgress(extras: Bundle): Boolean =
        extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) > 0 ||
            extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)

    @Synchronized
    fun onPosted(context: Context, sbn: StatusBarNotification) {
        val n = sbn.notification
        val extras = n.extras
        val previous = tracked[sbn.key]
        val deskClock = isDeskClockCustom(sbn)
        if ((!sbn.isOngoing && !deskClock) || hasProgress(extras)) {
            remove(sbn.key)
            return
        }
        val metric = timeMetric(extras)
        val motoRecorder = isMotoScreenRecorder(sbn)
        val samsungRecorder = isSamsungScreenRecorder(sbn)
        val vivoRecorder = isVivoScreenRecorder(sbn)
        val recorder = isRecorder(sbn)
        val now = System.currentTimeMillis()
        val running: Boolean
        val countDown: Boolean
        val base: Long
        val frozen: Long
        val samsung = samsungChronometer(n)
        val custom = if (samsung == null && (recorder || deskClock || n.actions.isNullOrEmpty())) inflateCustom(context, n) else null
        val clock = (samsung?.let { inflate(context, it) } ?: custom)?.let { findChronometer(it) }
        val vivoPauseLabel = if (vivoRecorder) {
            custom?.let { findViewByEntryName(it, "pause_record") }?.let { v ->
                v.contentDescription?.toString() ?: (v as? TextView)?.text?.toString()
            }?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        if (vivoRecorder && custom != null && clock == null && !hasAnyViewId(custom, VIVO_RECORDER_VIEW_IDS)) {
            remove(sbn.key)
            return
        }
        if ((deskClock || samsung != null) && clock == null) {
            remove(sbn.key)
            return
        }
        if (recorder && clock != null) {
            // The custom view's Chronometer is the real counter; `when` is reset on every pause/resume repost.
            val elapsed = (SystemClock.elapsedRealtime() - clock.base).coerceAtLeast(0L)
            running = if (vivoRecorder) {
                val actionLabels = n.actions.orEmpty().mapNotNull { it.title?.toString() }
                val titleText = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    ?: custom?.let { customViewTitle(it) }
                !isVivoRecorderPaused(
                    pauseLabel = vivoPauseLabel,
                    actionLabels = actionLabels,
                    title = titleText,
                    previousRunning = previous?.running ?: true,
                    previousPauseLabel = previous?.pauseLabel,
                )
            } else {
                custom?.let { hasResumeButton(it) } != true
            }
            countDown = false
            base = now - elapsed
            frozen = recorderFrozenMillis(
                running = running,
                previousRunning = previous?.running,
                previousFrozenMillis = previous?.frozenMillis ?: 0L,
                previousDisplayMillis = previous?.displayMillis(now) ?: 0L,
                elapsedMillis = elapsed,
            )
        } else if ((deskClock || samsung != null) && clock != null) {
            val delta = clock.base - SystemClock.elapsedRealtime()
            running = if (samsung != null) {
                hasPauseIcon(context, sbn.packageName, n.actions)
            } else {
                !(hasResumeAction(n.actions) || custom?.let { hasResumeButton(it) } == true)
            }
            countDown = clock.isCountDown
            base = now + delta
            frozen = when {
                running -> 0L
                previous?.running == true -> previous.displayMillis(now)
                else -> parseClockText(clock.text) ?: previous?.frozenMillis ?: (if (countDown) delta else -delta).coerceAtLeast(0L)
            }
        } else if (recorder) {
            running = previous?.running ?: true
            countDown = false
            val known = previous?.base ?: n.`when`
            val posted = if (samsungRecorder) parseClock(extras)?.let { now - it } else null
            base = posted?.takeIf { abs(it - known) > CLOCK_RESYNC_MS } ?: known
            frozen = previous?.frozenMillis ?: 0L
        } else if (metric != null) {
            running = metric.zeroEpochMillis != null
            countDown = metric.countDown
            base = metric.zeroEpochMillis ?: previous?.base ?: now
            frozen = metric.pausedMillis ?: 0L
        } else {
            running = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
            countDown = if (running) extras.getBoolean(EXTRA_COUNT_DOWN) else previous?.countDown ?: false
            base = if (running) n.`when` else previous?.base ?: n.`when`
            frozen = when {
                running -> 0L
                previous?.running == true -> previous.displayMillis(now)
                else -> previous?.frozenMillis ?: parseClock(extras) ?: 0L
            }
        }
        
        if (running && !countDown && abs(now - base) > 7L * 24 * 3600 * 1000) return

        val appName = previous?.appName ?: try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) {
            null
        }
        val appIcon = previous?.appIcon ?: try {
            AppIconUtil.islandAppIconBitmap(context, sbn.packageName)
        } catch (_: Exception) {
            null
        }
        val glyph = previous?.glyph ?: try {
            n.smallIcon?.loadDrawable(context)?.let { AppUtil.drawableToBitmap(it) }
        } catch (_: Exception) {
            null
        } ?: runCatching { AppIconUtil.monochromeAppIcon(context, sbn.packageName) }.getOrNull()
        val notifActions = n.actions.orEmpty().mapNotNull { a ->
            val title = a.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            a.actionIntent?.let { ChronometerAction(title, it) }
        }
        val timers = metricBundles(extras).orEmpty().mapNotNull(::parseMetric).map {
            ChronometerTimer(
                label = it.label?.takeIf { label -> label.isNotBlank() },
                countDown = it.countDown,
                base = it.zeroEpochMillis ?: now,
                running = it.zeroEpochMillis != null,
                frozenMillis = it.pausedMillis ?: 0L,
            )
        }
        tracked[sbn.key] = ChronometerEntry(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            appIcon = appIcon,
            glyph = glyph,
            title = extras.getString(EXTRA_SUBSTITUTE_APP_NAME)?.takeIf { samsungRecorder && it.isNotBlank() }
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() }
                ?: metric?.label?.takeIf { it.isNotBlank() }
                ?: custom?.let { customViewTitle(it) }
                ?: extras.getString(EXTRA_SUBSTITUTE_APP_NAME)?.takeIf { motoRecorder }
                ?: context.getString(R.string.island_recording_default).takeIf { recorder },
            countDown = countDown,
            base = base,
            running = running,
            frozenMillis = frozen,
            actions = notifActions.ifEmpty {
                when {
                    samsungRecorder -> listOfNotNull(n.contentIntent?.let { ChronometerAction(context.getString(R.string.action_stop), it) })
                    custom == null -> emptyList()
                    vivoRecorder -> vivoRecorderActions(context, custom, running)
                    motoRecorder -> motoRecorderActions(context, custom, running)
                    else -> customViewActions(custom)
                }
            },
            contentIntent = n.contentIntent.takeUnless { samsungRecorder },
            postedAt = sbn.postTime,
            timers = timers.takeIf { it.size > 1 }.orEmpty(),
            ringing = n.category == Notification.CATEGORY_ALARM && countDown && running && base <= now + RINGING_SLACK_MS,
            pauseLabel = if (vivoRecorder) vivoPauseLabel ?: previous?.pauseLabel else null,
        )
        publish()
    }

    // Apps like Recorder put their buttons only in a custom RemoteViews layout; inflate it and reuse its click handlers.
    @Suppress("DEPRECATION")
    private fun inflateCustom(context: Context, n: Notification): View? {
        return inflate(context, n.bigContentView ?: n.contentView ?: return null)
    }

    private fun inflate(context: Context, remote: RemoteViews): View? {
        if (Looper.myLooper() != Looper.getMainLooper()) return null
        return runCatching { remote.apply(context, FrameLayout(context)) }.getOrNull()
    }

    private fun findChronometer(v: View): Chronometer? {
        if (v is Chronometer) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findChronometer(v.getChildAt(i))?.let { return it }
        return null
    }

    private val RESUME_WORDS = listOf("resume", "continue", "play")

    internal fun isVivoRecorderPaused(
        pauseLabel: String?,
        actionLabels: List<String>,
        title: String?,
        previousRunning: Boolean,
        previousPauseLabel: String? = null,
    ): Boolean {
        val label = pauseLabel?.trim()?.lowercase().orEmpty()
        val prevLabel = previousPauseLabel?.trim()?.lowercase().orEmpty()
        if (label.isNotEmpty()) {
            if (RESUME_WORDS.any { label.contains(it) }) return true
            if (label.contains("pause")) return false
        }
        val lowerTitle = title?.trim()?.lowercase().orEmpty()
        if (lowerTitle.contains("paused")) return true
        val lowerActions = actionLabels.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val resume = lowerActions.any { l -> RESUME_WORDS.any { l.contains(it) } }
        val pause = lowerActions.any { it.contains("pause") }
        if (resume && !pause) return true
        if (pause && !resume) return false
        // In non-English locales, a changed pause_record label means the recording state toggled.
        if (label.isNotEmpty() && prevLabel.isNotEmpty() && label != prevLabel) return previousRunning
        return !previousRunning
    }

    internal fun recorderFrozenMillis(
        running: Boolean,
        previousRunning: Boolean?,
        previousFrozenMillis: Long,
        previousDisplayMillis: Long,
        elapsedMillis: Long,
    ): Long = when {
        running -> 0L
        previousRunning == false -> previousFrozenMillis
        previousRunning == true -> previousDisplayMillis
        else -> elapsedMillis
    }

    private fun findViewByEntryName(root: View, target: String): View? {
        if (root.id != View.NO_ID && runCatching { root.resources.getResourceEntryName(root.id) }.getOrNull() == target) return root
        if (root is ViewGroup) for (i in 0 until root.childCount) findViewByEntryName(root.getChildAt(i), target)?.let { return it }
        return null
    }

    private fun hasAnyViewId(root: View, targets: Set<String>): Boolean {
        if (root.id != View.NO_ID && runCatching { root.resources.getResourceEntryName(root.id) }.getOrNull() in targets) return true
        if (root is ViewGroup) for (i in 0 until root.childCount) if (hasAnyViewId(root.getChildAt(i), targets)) return true
        return false
    }

    private fun hasResumeButton(root: View): Boolean {
        val names = ArrayList<String>()
        fun walk(v: View) {
            if (v !== root && v.isClickable && v.visibility == View.VISIBLE && v.id != View.NO_ID) {
                runCatching { v.resources.getResourceEntryName(v.id) }.getOrNull()?.let { names += it.lowercase() }
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        val labels = customViewActions(root).map { it.title.lowercase() }
        val resume = names.any { n -> RESUME_WORDS.any { n.contains(it) } } || labels.any { l -> RESUME_WORDS.any { l.contains(it) } }
        val pause = names.any { it.contains("pause") } || labels.any { it.contains("pause") }
        return resume && !pause
    }

    private fun hasResumeAction(actions: Array<Notification.Action>?): Boolean {
        val labels = actions.orEmpty().mapNotNull { it.title?.toString()?.lowercase() }
        val resume = labels.any { l -> RESUME_WORDS.any { l.contains(it) } || l == "start" }
        val pause = labels.any { it.contains("pause") }
        return resume && !pause
    }

    private fun customViewTitle(root: View): String? {
        var fallback: String? = null
        fun walk(v: View): String? {
            if (v is TextView && v !is Chronometer && v.visibility == View.VISIBLE && !v.isClickable) {
                val text = v.text?.toString()?.trim()?.takeIf { it.isNotBlank() }
                if (text != null) {
                    val entry = if (v.id != View.NO_ID) runCatching { v.resources.getResourceEntryName(v.id) }.getOrNull()?.lowercase() else null
                    if (entry == "state" || entry == "title" || entry == "tv_title") return text
                    if (fallback == null) fallback = text
                }
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))?.let { return it }
            }
            return null
        }
        return walk(root) ?: fallback
    }

    private fun customViewActions(root: View): List<ChronometerAction> {
        val found = ArrayList<ChronometerAction>()
        fun walk(v: View) {
            if (v !== root && v.isClickable && v.hasOnClickListeners() && v.visibility == View.VISIBLE) {
                val label = v.contentDescription?.toString()?.takeIf { it.isNotBlank() }
                    ?: (v as? TextView)?.text?.toString()?.takeIf { it.isNotBlank() }
                if (label != null) found += ChronometerAction(label, null) { v.performClick() }
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return found.distinctBy { it.title }
    }

    private fun motoRecorderActions(context: Context, root: View, running: Boolean): List<ChronometerAction> =
        recorderActionsById(
            context,
            root,
            mapOf(
                "pause_resume_button" to if (running) R.string.location_reached_pause else R.string.location_reached_resume,
                "stop_button" to R.string.action_stop,
            ),
        )

    private fun vivoRecorderActions(context: Context, root: View, running: Boolean): List<ChronometerAction> =
        recorderActionsById(
            context,
            root,
            mapOf(
                "pause_record" to if (running) R.string.location_reached_pause else R.string.location_reached_resume,
                "stop_record" to R.string.action_stop,
            ),
        )

    private fun recorderActionsById(
        context: Context,
        root: View,
        titles: Map<String, Int>,
    ): List<ChronometerAction> {
        val found = ArrayList<ChronometerAction>()
        fun walk(v: View) {
            if (v.id != View.NO_ID && v.hasOnClickListeners() && v.visibility == View.VISIBLE) {
                val name = runCatching { v.resources.getResourceEntryName(v.id) }.getOrNull()
                titles[name]?.let { found += ChronometerAction(context.getString(it), null) { v.performClick() } }
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return found
    }

    @Synchronized
    fun onRemoved(key: String) = remove(key)

    @Synchronized
    fun clear() {
        if (tracked.isEmpty()) return
        tracked.clear()
        publish()
    }

    private fun remove(key: String) {
        if (tracked.remove(key) != null) publish()
    }

    private fun publish() {
        _entries.value = tracked.values.toList()
    }

    
    private val CLOCK_PATTERN = Regex("""(\p{Nd}{1,2})[:\uFF1A\u0589\u2236](\p{Nd}{2})(?:[:\uFF1A\u0589\u2236](\p{Nd}{2}))?""")

    private fun parseClock(extras: Bundle): Long? {
        val text = listOfNotNull(
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_TITLE),
        ).joinToString(" ")
        return parseClockText(text)
    }

    private fun parseClockText(text: CharSequence?): Long? {
        if (text.isNullOrBlank()) return null
        val match = CLOCK_PATTERN.find(text) ?: return null
        val (a, b, c) = match.destructured
        val seconds = if (c.isNotEmpty()) number(a) * 3600 + number(b) * 60 + number(c) else number(a) * 60 + number(b)
        return seconds * 1000L
    }

    private fun number(digits: String): Long = digits.fold(0L) { acc, ch -> acc * 10 + Character.digit(ch, 10) }
}
