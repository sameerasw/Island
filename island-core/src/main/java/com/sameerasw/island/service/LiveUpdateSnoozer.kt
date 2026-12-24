package com.sameerasw.island.service

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.sameerasw.island.IslandHost
import com.sameerasw.island.data.IslandSettings

object LiveUpdateSnoozer {
    private const val TAG = "LiveUpdateSnoozer"
    private const val SNOOZE_MS = 30 * 60_000L
    private const val UNSNOOZE_MS = 1_000L
    private const val POLL_MS = 1_000L
    private const val MISSES_BEFORE_REMOVED = 2

    private val mine = HashMap<String, StatusBarNotification>()
    private val misses = HashMap<String, Int>()
    private val hider get() = IslandHost.current.extras.liveUpdateHider
    private var islandVisible = false
    private var healed = false
    private val handler = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            val listener = IslandNotificationListener.instance
            if (listener != null) synchronized(this@LiveUpdateSnoozer) { reconcile(listener) }
            synchronized(this@LiveUpdateSnoozer) {
                if (mine.isNotEmpty()) handler.postDelayed(this, POLL_MS)
            }
        }
    }

    fun isLiveUpdate(sbn: StatusBarNotification): Boolean =
        Build.VERSION.SDK_INT >= 36 &&
            sbn.notification.extras?.getBoolean("android.requestPromotedOngoing", false) == true

    @Synchronized
    fun onPosted(
        listener: IslandNotificationListener,
        sbn: StatusBarNotification,
    ) {
        if (!isLiveUpdate(sbn)) return
        mine.remove(sbn.key)
        misses.remove(sbn.key)
        apply(listener)
    }

    @Synchronized
    fun onRemoved(
        key: String,
        reason: Int,
    ) {
        if (reason == NotificationListenerService.REASON_SNOOZED && key in mine) return
        mine.remove(key)
        misses.remove(key)
    }

    @Synchronized
    fun isSnoozedByUs(key: String): Boolean = key in mine || hider?.isReposting(key) == true

    @Synchronized
    fun snoozedNotifications(): List<StatusBarNotification> = mine.values.toList() + hider?.repostingNotifications().orEmpty()

    @Synchronized
    fun onIslandVisibility(visible: Boolean) {
        islandVisible = visible
        IslandNotificationListener.instance?.let { apply(it) }
    }

    @Synchronized
    fun onSettingChanged() {
        IslandNotificationListener.instance?.let { apply(it) }
    }

    @Synchronized
    fun release() {
        IslandNotificationListener.instance?.let {
            unsnoozeAll(it)
            hider?.restore(it)
        }
        mine.clear()
        misses.clear()
        handler.removeCallbacks(poll)
    }

    private fun apply(listener: IslandNotificationListener) {
        if (!healed) healStale(listener)
        val enabled = IslandSettings(listener).isIslandHideLiveUpdatesEnabled()
        if (!enabled || !islandVisible) {
            unsnoozeAll(listener)
            hider?.restore(listener)
            return
        }
        hider?.takeIf { it.isAvailable(listener) }?.let {
            unsnoozeAll(listener)
            it.hide(listener)
            return
        }
        mine.filterValues(listener::isFilteredLiveUpdate).keys.forEach { key ->
            mine.remove(key)
            misses.remove(key)
            unsnooze(listener, key)
        }
        val active = try {
            listener.activeNotifications.orEmpty().filter { isLiveUpdate(it) && !listener.isFilteredLiveUpdate(it) }
        } catch (_: Exception) {
            emptyList()
        }
        active.filter { it.key !in mine }.forEach { sbn ->
            try {
                listener.snoozeNotification(sbn.key, SNOOZE_MS)
                mine[sbn.key] = sbn
                misses.remove(sbn.key)
            } catch (e: Exception) {
                Log.e(TAG, "snooze failed", e)
            }
        }
        handler.removeCallbacks(poll)
        if (mine.isNotEmpty()) handler.postDelayed(poll, POLL_MS)
    }

    private fun reconcile(listener: IslandNotificationListener) {
        if (mine.isEmpty()) return
        val snoozedNow = try {
            listener.snoozedNotifications.associateBy { it.key }
        } catch (_: Exception) {
            return
        }
        val activeKeys = try {
            listener.activeNotifications.orEmpty().map { it.key }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
        mine.toList().forEach { (key, last) ->
            val current = snoozedNow[key]
            when {
                current != null -> {
                    misses.remove(key)
                    if (current.postTime != last.postTime) {
                        mine[key] = current
                        listener.feedSnoozedPosted(current)
                    }
                }
                key in activeKeys -> misses.remove(key)
                else -> {
                    val count = (misses[key] ?: 0) + 1
                    if (count >= MISSES_BEFORE_REMOVED) {
                        mine.remove(key)
                        misses.remove(key)
                        listener.feedSnoozedRemoved(last)
                    } else {
                        misses[key] = count
                    }
                }
            }
        }
    }

    private fun unsnoozeAll(listener: IslandNotificationListener) {
        handler.removeCallbacks(poll)
        if (mine.isEmpty()) return
        forgetVanished(listener)
        val keys = mine.keys.toList()
        mine.clear()
        misses.clear()
        keys.forEach { unsnooze(listener, it) }
    }

    private fun unsnooze(listener: IslandNotificationListener, key: String) {
        try {
            listener.snoozeNotification(key, UNSNOOZE_MS)
        } catch (e: Exception) {
            Log.e(TAG, "unsnooze failed", e)
        }
    }

    private fun forgetVanished(listener: IslandNotificationListener) {
        val snoozedKeys = try {
            listener.snoozedNotifications.map { it.key }.toSet()
        } catch (_: Exception) {
            return
        }
        val activeKeys = try {
            listener.activeNotifications.orEmpty().map { it.key }.toSet()
        } catch (_: Exception) {
            return
        }
        mine.toList().forEach { (key, last) ->
            if (key !in snoozedKeys && key !in activeKeys) listener.feedSnoozedRemoved(last)
        }
    }

    private fun healStale(listener: IslandNotificationListener) {
        healed = true
        try {
            listener.snoozedNotifications
                .filter { isLiveUpdate(it) && it.key !in mine }
                .forEach { listener.snoozeNotification(it.key, UNSNOOZE_MS) }
        } catch (_: Exception) {
        }
    }
}
