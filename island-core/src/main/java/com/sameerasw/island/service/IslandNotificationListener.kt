package com.sameerasw.island.service

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.Person
import android.app.RemoteInput
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSession
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.palette.graphics.Palette
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.domain.model.ActiveNotificationAlert
import com.sameerasw.island.domain.model.NavigationNotificationData
import com.sameerasw.island.domain.model.NavigationParser
import com.sameerasw.island.data.NotificationCategoryStore
import com.sameerasw.island.domain.model.NotificationActionItem
import com.sameerasw.island.domain.model.NotificationCategory
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.domain.model.ProgressNotificationData
import com.sameerasw.island.remote.ProviderTrustStore
import com.sameerasw.island.remote.RemoteProviderOptions
import com.sameerasw.island.plugins.media.MediaSessionSource
import com.sameerasw.island.plugins.notifications.OtpExtractor
import com.sameerasw.island.utils.AppIconUtil
import com.sameerasw.island.utils.AppUtil
import com.sameerasw.island.utils.call.CallNotificationParser
import com.sameerasw.island.utils.call.CallStateRepository
import com.sameerasw.island.utils.charging.ChargingAssistantRepository
import com.sameerasw.island.utils.chronometer.ChronometerRepository
import com.sameerasw.island.utils.notification.NotificationRepostFilter
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

open class IslandNotificationListener : NotificationListenerService() {
    interface ProgressNotificationListener {
        fun onProgressNotificationUpdated(data: ProgressNotificationData?)

        fun onProgressNotificationsUpdated(all: List<ProgressNotificationData>) {}
    }

    interface NavigationNotificationListener {
        fun onNavigationNotificationUpdated(data: NavigationNotificationData?)
    }

    interface NotificationAlertListener {
        fun onNotificationAlertPosted(alert: ActiveNotificationAlert)
        fun onNotificationAlertRemoved(key: String)
        fun onNotificationAlertsInvalidated() {}

        // Anything in the shade came or went, including what never alerts
        fun onActiveNotificationsChanged() {}
    }

    companion object {
        private const val TAG = "IslandNotifications"
        private val NOT_LIKE_NAMES = listOf("dislike", "playlist", "queue", "thumbs down", "thumbsdown")
        private val LIKE_NAMES = listOf("like", "heart", "favorite", "love", "thumbsup", "thumbs up", "add to", "save")
        private const val MAX_CONTENT_IMAGE_PX = 1080
        private const val PROGRESS_REFRESH_DEBOUNCE_MS = 250L
        private const val DND_RERANK_DELAY_MS = 1000L
        private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"
        private val OTP_SKIPPED_CATEGORIES = setOf(
            Notification.CATEGORY_CALL,
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_PROGRESS,
            Notification.CATEGORY_NAVIGATION,
            Notification.CATEGORY_ALARM,
            Notification.CATEGORY_STOPWATCH,
            Notification.CATEGORY_SERVICE,
            Notification.CATEGORY_SYSTEM,
            Notification.CATEGORY_STATUS,
            Notification.CATEGORY_WORKOUT,
        )

        @Volatile
        private var latestProgress: List<ProgressNotificationData> = emptyList()

        @Volatile
        private var latestNavigation: NavigationNotificationData? = null

        @Volatile
        private var latestArt: Pair<Long, Bitmap>? = null

        @Volatile
        var instance: IslandNotificationListener? = null

        private val _connections = MutableStateFlow(0)
        val connections: StateFlow<Int> = _connections.asStateFlow()

        private val progressListeners = mutableListOf<ProgressNotificationListener>()
        private val alertListeners = mutableListOf<NotificationAlertListener>()
        private val navigationListeners = mutableListOf<NavigationNotificationListener>()

        fun addNavigationNotificationListener(listener: NavigationNotificationListener) {
            synchronized(navigationListeners) {
                if (!navigationListeners.contains(listener)) navigationListeners.add(listener)
            }
        }

        fun removeNavigationNotificationListener(listener: NavigationNotificationListener) {
            synchronized(navigationListeners) { navigationListeners.remove(listener) }
        }

        fun notifyNavigationListeners(data: NavigationNotificationData?) {
            latestNavigation = data
            val listenersCopy = synchronized(navigationListeners) { navigationListeners.toList() }
            listenersCopy.forEach { it.onNavigationNotificationUpdated(data) }
        }

        fun getLatestNavigationNotification(): NavigationNotificationData? = latestNavigation

        fun addNotificationAlertListener(listener: NotificationAlertListener) {
            synchronized(alertListeners) {
                if (!alertListeners.contains(listener)) {
                    alertListeners.add(listener)
                }
            }
        }

        fun removeNotificationAlertListener(listener: NotificationAlertListener) {
            synchronized(alertListeners) {
                alertListeners.remove(listener)
            }
        }

        fun notifyAlertPosted(alert: ActiveNotificationAlert) {
            val listenersCopy = synchronized(alertListeners) { alertListeners.toList() }
            listenersCopy.forEach { it.onNotificationAlertPosted(alert) }
        }

        fun notifyAlertRemoved(key: String) {
            val listenersCopy = synchronized(alertListeners) { alertListeners.toList() }
            listenersCopy.forEach { it.onNotificationAlertRemoved(key) }
        }

        fun notifyAlertsInvalidated() {
            val listenersCopy = synchronized(alertListeners) { alertListeners.toList() }
            listenersCopy.forEach { it.onNotificationAlertsInvalidated() }
        }

        private fun notifyActiveChanged() {
            val listenersCopy = synchronized(alertListeners) { alertListeners.toList() }
            listenersCopy.forEach { it.onActiveNotificationsChanged() }
        }

        fun dismissSilentNotifications() {
            val listener = instance ?: return
            runCatching {
                listener.activeNotifications?.forEach { sbn ->
                    if (sbn.isClearable && !sbn.isOngoing && listener.isSilentNotification(sbn)) listener.cancelNotification(sbn.key)
                }
            }
        }

        fun dismissNotification(key: String) {
            try {
                instance?.cancelNotification(key)
            } catch (_: Exception) {}
        }

        fun addProgressNotificationListener(listener: ProgressNotificationListener) {
            synchronized(progressListeners) {
                if (!progressListeners.contains(listener)) {
                    progressListeners.add(listener)
                }
            }
        }

        fun removeProgressNotificationListener(listener: ProgressNotificationListener) {
            synchronized(progressListeners) {
                progressListeners.remove(listener)
            }
        }

        fun notifyProgressListeners(all: List<ProgressNotificationData>) {
            latestProgress = all
            val listenersCopy = synchronized(progressListeners) { progressListeners.toList() }
            val latest = all.firstOrNull()
            listenersCopy.forEach {
                it.onProgressNotificationUpdated(latest)
                it.onProgressNotificationsUpdated(all)
            }
        }

        fun getProgressNotifications(): List<ProgressNotificationData> = latestProgress

        fun getLatestArtwork(): Bitmap? = latestArt?.second

        fun getCachedBitmap(hash: Long): Bitmap? = latestArt?.takeIf { it.first == hash }?.second
    }

    private val alertHandler = Handler(Looper.getMainLooper())
    private val alertExecutor = Executors.newSingleThreadExecutor()
    private val progressHandler = Handler(Looper.getMainLooper())
    private val progressExecutor = Executors.newSingleThreadExecutor()
    private val settings by lazy { IslandSettings(applicationContext) }

    @Volatile
    private var destroyed = false

    @Volatile
    private var navigationManeuverCache: Triple<String, Long, Bitmap?>? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        _connections.value++
        scheduleProgressRefresh()
        val active = safeActiveNotifications().orEmpty().filter { !isHiddenOwn(it) && hasReadableExtras(it) && !isEssentialsDuplicate(it) }
        CallStateRepository.clearNotificationCalls()
        active.filter { CallNotificationParser.isCall(it) }.forEach { CallStateRepository.onCallNotificationPosted(applicationContext, it) }
        ChronometerRepository.clear()
        active.filter { ChronometerRepository.isCandidate(it) }.forEach { ChronometerRepository.onPosted(applicationContext, it) }
        ChargingAssistantRepository.clear()
        active.filter { ChargingAssistantRepository.isCandidate(it) }.forEach { ChargingAssistantRepository.onPosted(it) }
        val (media, others) = active.partition { isMediaNotification(it) }
        media.forEach { cacheArtwork(it) }
        others.forEach { categoryOf(it, null) }
        LiveUpdateSnoozer.onSettingChanged()
        notifyAlertsInvalidated()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
        clearContent()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) instance = null
        clearContent()
        destroyed = true
        progressHandler.removeCallbacksAndMessages(null)
        alertHandler.removeCallbacksAndMessages(null)
        progressExecutor.shutdownNow()
        alertExecutor.shutdownNow()
    }

    private fun clearContent() {
        CallStateRepository.clearNotificationCalls()
        ChronometerRepository.clear()
        ChargingAssistantRepository.clear()
        notifyNavigationListeners(null)
        notifyProgressListeners(emptyList())
        notifyActiveChanged()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        handlePosted(sbn, null)
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification,
        rankingMap: RankingMap,
    ) {
        handlePosted(sbn, rankingMap)
    }

    // Tells whether it was an unchanged repost, or null when it was ignored
    protected fun handlePosted(
        sbn: StatusBarNotification,
        rankingMap: RankingMap?,
    ): Boolean? {
        if (isHiddenOwn(sbn) || !hasReadableExtras(sbn)) return null

        notifyActiveChanged()
        LiveUpdateSnoozer.onPosted(this, sbn)
        if (isEssentialsDuplicate(sbn)) {
            dropDuplicate(sbn.key)
            return null
        }
        val isRepost = NotificationRepostFilter.isUnchangedRepost(sbn)
        if (!isRepost && !isMediaNotification(sbn)) categoryOf(sbn, rankingMap)
        if (CallNotificationParser.isCall(sbn)) CallStateRepository.onCallNotificationPosted(applicationContext, sbn)
        if (ChronometerRepository.isCandidate(sbn)) ChronometerRepository.onPosted(applicationContext, sbn)
        if (ChargingAssistantRepository.isCandidate(sbn)) ChargingAssistantRepository.onPosted(sbn)
        if (isMediaNotification(sbn)) cacheArtwork(sbn)

        val extras = sbn.notification.extras
        if (extras != null && (extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) > 0 || extras.containsKey(Notification.EXTRA_PROGRESS_INDETERMINATE))) {
            scheduleProgressRefresh()
        } else if (sbn.isOngoing && isNavigationNotification(sbn)) {
            scheduleProgressRefresh()
        } else if (latestProgress.any { it.key == sbn.key }) {
            scheduleProgressRefresh()
        }

        if (isHandledAsProgress(sbn) || isSuppressedByBubble(sbn)) {
            notifyAlertRemoved(sbn.key)
        } else if (!isRepost && !isBubbleAlert(sbn) && isHeadsUpNotification(sbn, rankingMap, allowSilent = true)) {
            runOffMain {
                val alert = extractNotificationAlert(sbn)?.copy(
                    isSilent = isSilentNotification(sbn, rankingMap),
                    blockedByDnd = isBlockedByDnd(sbn, rankingMap),
                    otpCode = otpCodeOf(sbn),
                    isConversation = isConversationNotification(sbn, rankingMap),
                    categoryId = categoryOf(sbn, rankingMap)?.id,
                )
                val callHidden = CallNotificationParser.isCall(sbn) && !settings.isIslandShowCallsEnabled()
                if (alert != null && !callHidden && isStillActive(sbn.key)) {
                    alertHandler.post { notifyAlertPosted(alert) }
                }
            }
        } else if (!isRepost && isHubEnabled()) {
            runOffMain { hubAlertOf(sbn, rankingMap)?.takeIf { isStillActive(sbn.key) }?.let { alert -> alertHandler.post { notifyAlertPosted(alert) } } }
        }
        return isRepost
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: RankingMap,
        reason: Int,
    ) {
        LiveUpdateSnoozer.onRemoved(sbn.key, reason)
        super.onNotificationRemoved(sbn, rankingMap, reason)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        notifyActiveChanged()
        if (LiveUpdateSnoozer.isSnoozedByUs(sbn.key)) return
        NotificationRepostFilter.forget(sbn.key)
        CallStateRepository.onCallNotificationRemoved(sbn.key)
        ChronometerRepository.onRemoved(sbn.key)
        ChargingAssistantRepository.onRemoved(sbn.key)
        notifyAlertRemoved(sbn.key)
        scheduleProgressRefresh()
    }

    private fun sessionOf(sbn: StatusBarNotification): MediaController? {
        val token: MediaSession.Token? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            sbn.notification.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            sbn.notification.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
        }
        return token?.let { MediaController(this, it) }
    }

    protected open fun cacheArtwork(sbn: StatusBarNotification) {
        runOffMain {
            val metadata = sessionOf(sbn)?.metadata ?: return@runOffMain
            val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            if (title.isNullOrBlank()) return@runOffMain
            val bitmap = extractBitmap(metadata, sbn) ?: return@runOffMain
            keepArtwork(abs("${title}_$artist".hashCode().toLong()), bitmap)
        }
    }

    protected fun keepArtwork(hash: Long, bitmap: Bitmap?) {
        latestArt = bitmap?.let { hash to it }
    }

    // Its own notifications, except the ones that stand in for another app's
    protected open fun isOwn(sbn: StatusBarNotification): Boolean = sbn.packageName == packageName

    // Own notifications the host wants shown like any other app's
    protected open fun isOwnAlert(sbn: StatusBarNotification): Boolean = false

    private fun isHiddenOwn(sbn: StatusBarNotification): Boolean =
        sbn.packageName == packageName && !isOwnAlert(sbn) || essentialsAlertChoice(sbn) == false

    // Null unless Essentials, running as another app, published a toggle for this notification
    private fun essentialsAlertChoice(sbn: StatusBarNotification): Boolean? {
        if (sbn.packageName == packageName || sbn.packageName !in IslandBridgeContract.HOST_PACKAGES) return null
        val key = EssentialsAlerts.keyFor(sbn.notification?.channelId) ?: return null
        return RemoteProviderOptions.options.value[sbn.packageName]?.firstOrNull { it.key == key }?.checked
    }

    protected open fun isLiveUpdate(sbn: StatusBarNotification): Boolean = LiveUpdateSnoozer.isLiveUpdate(sbn)

    open fun likeSong(controller: MediaController) {
        try {
            if (isLikedState(controller)) return
            val custom = controller.playbackState?.customActions.orEmpty().firstOrNull { action ->
                val name = action.name.toString()
                NOT_LIKE_NAMES.none { name.contains(it, ignoreCase = true) } &&
                    (MediaSessionSource.isLikeAction(action) || LIKE_NAMES.any { name.contains(it, ignoreCase = true) })
            }
            if (custom != null) {
                controller.transportControls.sendCustomAction(custom, custom.extras)
                return
            }
            safeActiveNotifications()?.find { it.packageName == controller.packageName }?.notification?.actions.orEmpty()
                .firstOrNull { action ->
                    val title = action.title?.toString().orEmpty()
                    NOT_LIKE_NAMES.none { title.contains(it, ignoreCase = true) } && LIKE_NAMES.any { title.contains(it, ignoreCase = true) }
                }?.actionIntent?.send()
        } catch (e: Exception) {
            Log.w(TAG, "Like failed", e)
        }
    }

    protected open fun isNavigationNotification(sbn: StatusBarNotification): Boolean {
        if (ChronometerRepository.isRecorder(sbn)) return false
        val notification = sbn.notification
        if (notification.channelId?.contains("navigation", ignoreCase = true) == true) return true
        return notification.flags and Notification.FLAG_ONGOING_EVENT != 0 &&
            notification.category?.contains("navigation", ignoreCase = true) == true
    }

    protected fun isMediaNotification(sbn: StatusBarNotification): Boolean {
        val category = sbn.notification.category
        if (category == Notification.CATEGORY_TRANSPORT) return true

        val template = sbn.notification.extras.getString(Notification.EXTRA_TEMPLATE)
        return template != null && (template.contains("MediaStyle") || template.contains("DecoratedMediaCustomViewStyle"))
    }

    fun isSilentNotification(
        sbn: StatusBarNotification,
        rankingMap: RankingMap? = null,
    ): Boolean {
        try {
            val map = rankingMap ?: currentRanking
            if (map != null) {
                val ranking = Ranking()
                if (map.getRanking(sbn.key, ranking)) {
                    return ranking.importance < NotificationManager.IMPORTANCE_DEFAULT
                }
            }
            // Fallback: check notification priority if ranking map is unavailable
            @Suppress("DEPRECATION")
            return sbn.notification.priority < Notification.PRIORITY_DEFAULT
        } catch (_: Exception) {
        }
        return false
    }

    // Do Not Disturb holds this notification back or suppresses its peek; apps and conversations allowed through still pass.
    fun isBlockedByDnd(
        sbn: StatusBarNotification,
        rankingMap: RankingMap? = null,
    ): Boolean {
        val map = rankingMap ?: currentRanking ?: return false
        val ranking = Ranking()
        if (!map.getRanking(sbn.key, ranking)) return false
        val suppressedEffects =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
                    NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST
            } else {
                0
            }
        val visualSuppressed = suppressedEffects != 0 && ranking.suppressedVisualEffects and suppressedEffects != 0
        return !ranking.matchesInterruptionFilter() || visualSuppressed
    }

    private fun otpCodeOf(sbn: StatusBarNotification): String? {
        if (sbn.notification.category in OTP_SKIPPED_CATEGORIES) return null
        return OtpExtractor.extract(otpSourceText(sbn))
    }

    private fun otpSourceText(sbn: StatusBarNotification): String {
        val extras = sbn.notification.extras ?: return ""
        return listOf(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TITLE_BIG,
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
        ).mapNotNull { extras.getCharSequence(it)?.toString() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
    }

    protected fun extractBitmap(
        metadata: MediaMetadata?,
        sbn: StatusBarNotification?,
    ): Bitmap? {
        // 1. Try Metadata bitmaps
        var bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        if (bitmap == null) {
            bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        }

        // 2. Try Notification Large Icon
        if (bitmap == null && sbn != null) {
            val largeIcon = sbn.notification.getLargeIcon()
            if (largeIcon != null) {
                try {
                    val drawable = largeIcon.loadDrawable(this)
                    if (drawable is BitmapDrawable) {
                        bitmap = drawable.bitmap
                    } else if (drawable != null) {
                        bitmap =
                            Bitmap.createBitmap(
                                drawable.intrinsicWidth.coerceAtLeast(1),
                                drawable.intrinsicHeight.coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888,
                            )
                        val canvas = Canvas(bitmap)
                        drawable.setBounds(0, 0, canvas.width, canvas.height)
                        drawable.draw(canvas)
                    }
                } catch (_: Exception) {
                }
            }
        }

        // 3. Try Notification Extra Picture (BigPictureStyle)
        if (bitmap == null && sbn != null) {
            @Suppress("DEPRECATION")
            bitmap = sbn.notification.extras.getParcelable(Notification.EXTRA_PICTURE) as? Bitmap
        }

        // 4. Try Notification Extra Large Icon (Old style)
        if (bitmap == null && sbn != null) {
            @Suppress("DEPRECATION")
            bitmap = sbn.notification.extras.getParcelable(Notification.EXTRA_LARGE_ICON) as? Bitmap
        }

        return bitmap
    }

    protected fun isLikedState(activeSession: MediaController): Boolean {
        try {
            if (MediaSessionSource.hasFilledLikeIcon(this, activeSession)) return true

            // 1. Check Metadata
            val metadata = activeSession.metadata
            if (metadata != null) {
                val rating =
                    metadata.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
                if (rating != null && rating.isRated) {
                    val isLiked =
                        rating.hasHeart() ||
                            rating.isThumbUp ||
                            (rating.ratingStyle == Rating.RATING_3_STARS && rating.starRating > 0) ||
                            (rating.ratingStyle == Rating.RATING_4_STARS && rating.starRating > 0) ||
                            (rating.ratingStyle == Rating.RATING_5_STARS && rating.starRating > 0) ||
                            (rating.ratingStyle == Rating.RATING_PERCENTAGE && rating.percentRating >= 50)
                    if (isLiked) return true
                }
            }

            // 2. Check Custom Actions
            val playbackState = activeSession.playbackState
            if (playbackState != null) {
                for (action in playbackState.customActions) {
                    val name = action.name.toString()
                    if (name.contains("Playlist", ignoreCase = true) ||
                        name.contains("Queue", ignoreCase = true) ||
                        name.contains("Dislike", ignoreCase = true) ||
                        name.contains("ThumbsDown", ignoreCase = true)
                    ) {
                        continue
                    }

                    val isAlreadyLikedState =
                        name.contains("Unlike", ignoreCase = true) ||
                            name.contains("Undo like", ignoreCase = true) ||
                            name.contains("Remove like", ignoreCase = true) ||
                            name.contains("Unfavorite", ignoreCase = true) ||
                            name.contains("Unheart", ignoreCase = true) ||
                            name.contains("Remove from collection", ignoreCase = true) ||
                            name.contains("Remove from library", ignoreCase = true) ||
                            name.contains("Remove from favorites", ignoreCase = true) ||
                            name.contains("Saved", ignoreCase = true) ||
                            name.contains("In your library", ignoreCase = true) ||
                            name.contains("In your favorites", ignoreCase = true) ||
                            name.equals("Added", ignoreCase = true)
                    if (isAlreadyLikedState) return true
                }
            }

            // 3. Check Notification Actions
            val notifications = safeActiveNotifications()
            val sbn = notifications?.find { it.packageName == activeSession.packageName }
            if (sbn != null) {
                val actions = sbn.notification.actions
                if (actions != null) {
                    for (action in actions) {
                        val title = action.title?.toString() ?: ""
                        if (title.contains("Playlist", ignoreCase = true) ||
                            title.contains("Queue", ignoreCase = true) ||
                            title.contains("Dislike", ignoreCase = true) ||
                            title.contains("ThumbsDown", ignoreCase = true) ||
                            title.contains("Thumbs Down", ignoreCase = true)
                        ) {
                            continue
                        }

                        val isAlreadyLiked =
                            title.contains("Unlike", ignoreCase = true) ||
                                title.contains("Unheart", ignoreCase = true) ||
                                title.contains("Remove from", ignoreCase = true) ||
                                title.contains("Saved", ignoreCase = true) ||
                                title.contains("In your", ignoreCase = true)
                        if (isAlreadyLiked) return true
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    fun feedSnoozedPosted(sbn: StatusBarNotification) {
        if (isHiddenOwn(sbn) || isEssentialsDuplicate(sbn)) return
        if (CallNotificationParser.isCall(sbn)) CallStateRepository.onCallNotificationPosted(applicationContext, sbn)
        if (ChronometerRepository.isCandidate(sbn)) ChronometerRepository.onPosted(applicationContext, sbn)
        scheduleProgressRefresh()
    }

    open fun feedSnoozedRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        CallStateRepository.onCallNotificationRemoved(sbn.key)
        ChronometerRepository.onRemoved(sbn.key)
        scheduleProgressRefresh()
    }

    fun extractProgressNotification(sbn: StatusBarNotification): ProgressNotificationData? {
        val notif = sbn.notification ?: return null
        val extras = notif.extras ?: return null
        val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val current = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)

        val hasProgress = max > 0 || (indeterminate && extras.containsKey(Notification.EXTRA_PROGRESS_INDETERMINATE))
        if (!hasProgress) return null

        val progressPct = if (max > 0) {
            (current.toFloat() / max.toFloat() * 100f).coerceIn(0f, 100f)
        } else {
            50f
        }

        var bitmap: Bitmap? = null
        var iconIsGlyph = false
        // Live updates carry their own status bar glyph; prefer it over the large or app icon, like the system chip does.
        if (isLiveUpdate(sbn)) {
            try {
                notif.smallIcon?.loadDrawable(this)?.let {
                    bitmap = AppUtil.drawableToBitmap(it)
                    iconIsGlyph = true
                }
            } catch (_: Exception) {}
        }

        if (bitmap == null) {
            try {
                val largeIcon = notif.getLargeIcon()
                if (largeIcon != null) {
                    val drawable = largeIcon.loadDrawable(this)
                    if (drawable != null) {
                        bitmap = AppUtil.drawableToBitmap(drawable)
                    }
                }
            } catch (_: Exception) {}
        }

        if (bitmap == null) {
            try {
                bitmap = AppIconUtil.islandAppIconBitmap(this, sbn.packageName)
            } catch (_: Exception) {}
        }

        val postTime = if (sbn.postTime > 0) sbn.postTime else notif.`when`

        return ProgressNotificationData(
            key = sbn.key,
            packageName = sbn.packageName,
            progress = progressPct,
            isIndeterminate = indeterminate,
            icon = bitmap,
            postTime = postTime,
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            iconIsGlyph = iconIsGlyph,
            isSilent = !isLiveUpdate(sbn) && isSilentNotification(sbn),
            shortText = extras.getCharSequence("android.shortCriticalText")?.toString()?.trim()?.takeIf { it.isNotEmpty() },
            appName = try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
            } catch (_: Exception) {
                null
            },
            contentIntent = notif.contentIntent,
            actions = notif.actions.orEmpty().mapNotNull { action ->
                val title = action.title?.toString()
                val intent = action.actionIntent
                if (title.isNullOrBlank() || intent == null || !action.remoteInputs.isNullOrEmpty()) {
                    null
                } else {
                    NotificationActionItem(title = title, pendingIntent = intent, actionKey = "${sbn.key}_$title")
                }
            },
        )
    }

    private val dndRerankRunnable = Runnable { notifyAlertsInvalidated() }

    // Rankings are recomputed shortly after the filter changes
    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        super.onInterruptionFilterChanged(interruptionFilter)
        alertHandler.removeCallbacks(dndRerankRunnable)
        alertHandler.postDelayed(dndRerankRunnable, DND_RERANK_DELAY_MS)
    }

    private val progressRefreshRunnable =
        Runnable {
            if (destroyed || progressExecutor.isShutdown) return@Runnable
            try {
                progressExecutor.execute {
                    val navigation =
                        try {
                            extractLatestNavigationNotification()
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to extract navigation notification", e)
                            null
                        }
                    progressHandler.post { notifyNavigationListeners(navigation) }
                    val all =
                        try {
                            extractProgressNotifications()
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to extract progress notification", e)
                            return@execute
                        }
                    progressHandler.post { notifyProgressListeners(all) }
                }
            } catch (_: RejectedExecutionException) {
            }
        }

    private fun scheduleProgressRefresh() {
        if (destroyed) return
        progressHandler.removeCallbacks(progressRefreshRunnable)
        progressHandler.postDelayed(progressRefreshRunnable, PROGRESS_REFRESH_DEBOUNCE_MS)
    }

    protected fun hasReadableExtras(sbn: StatusBarNotification): Boolean =
        try {
            sbn.notification.extras?.size()
            true
        } catch (e: RuntimeException) {
            Log.w(TAG, "Unreadable extras for ${sbn.key}", e)
            false
        }

    protected fun safeActiveNotifications(): Array<StatusBarNotification>? =
        try {
            activeNotifications
        } catch (_: SecurityException) {
            null
        }

    fun refreshProgressNow() = scheduleProgressRefresh()

    private fun isEssentialsDuplicate(sbn: StatusBarNotification): Boolean =
        sbn.packageName != packageName && EssentialsDuplicates.matches(
            sbn.packageName,
            sbn.notification?.channelId,
            showsFlashlight = settings::isIslandShowFlashlightEnabled,
            showsProvider = {
                val trust = ProviderTrustStore(settings)
                SystemBridge.current.connected && trust.isEnabled(sbn.packageName) && !trust.isHiddenFromIsland(sbn.packageName)
            },
        )

    private fun dropDuplicate(key: String) {
        ChronometerRepository.onRemoved(key)
        notifyAlertRemoved(key)
        if (latestProgress.any { it.key == key }) scheduleProgressRefresh()
    }

    // The cards that make Essentials notifications redundant were turned on or off
    fun refreshEssentialsDuplicates() {
        (safeActiveNotifications().orEmpty().toList() + LiveUpdateSnoozer.snoozedNotifications())
            .filter { it.packageName in IslandBridgeContract.HOST_PACKAGES && hasReadableExtras(it) }
            .forEach {
                if (isEssentialsDuplicate(it)) {
                    dropDuplicate(it.key)
                } else if (ChronometerRepository.isCandidate(it)) {
                    ChronometerRepository.onPosted(applicationContext, it)
                }
            }
        scheduleProgressRefresh()
        notifyAlertsInvalidated()
    }

    fun extractProgressNotifications(): List<ProgressNotificationData> {
        val active = (safeActiveNotifications() ?: return emptyList()).toList() + LiveUpdateSnoozer.snoozedNotifications()
        return active.mapNotNull { sbn ->
            if (isOwn(sbn) || essentialsAlertChoice(sbn) == false || isEssentialsDuplicate(sbn) || isMediaNotification(sbn)) return@mapNotNull null
            if (islandShowsNavigation && sbn.isOngoing && isNavigationNotification(sbn)) return@mapNotNull null
            extractProgressNotification(sbn)
        }.distinctBy { it.key }.sortedByDescending { it.postTime }
    }

    private val islandShowsNavigation: Boolean
        get() = settings.isIslandEnabled() && settings.isIslandShowNavigationEnabled()

    fun extractLatestNavigationNotification(): NavigationNotificationData? {
        val active = (safeActiveNotifications() ?: return null).toList() + LiveUpdateSnoozer.snoozedNotifications()
        return active
            .filter { it.packageName != packageName && !isEssentialsDuplicate(it) && it.isOngoing && isNavigationNotification(it) }
            .mapNotNull { extractNavigationNotification(it) }
            .maxByOrNull { it.postTime }
    }

    private fun extractNavigationNotification(sbn: StatusBarNotification): NavigationNotificationData? {
        val notif = sbn.notification ?: return null
        val extras = notif.extras ?: return null
        val parsed = NavigationParser.parse(
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
            chip = extras.getCharSequence(EXTRA_SHORT_CRITICAL_TEXT)?.toString(),
        )
        val postTime = if (sbn.postTime > 0) sbn.postTime else notif.`when`
        val cached = navigationManeuverCache
        val maneuver = if (cached != null && cached.first == sbn.key && cached.second == postTime) {
            cached.third
        } else {
            try {
                notif.getLargeIcon()?.loadDrawable(this)?.let { AppUtil.drawableToBitmap(it) }
            } catch (_: Exception) {
                null
            }.also { navigationManeuverCache = Triple(sbn.key, postTime, it) }
        }
        val actions = notif.actions.orEmpty()
        val exit = NavigationParser.exitActionIndex(actions.map { it.title?.toString() })
        return NavigationNotificationData(
            key = sbn.key,
            packageName = sbn.packageName,
            instruction = parsed.instruction,
            distance = parsed.distance,
            eta = parsed.eta,
            maneuver = maneuver,
            contentIntent = notif.contentIntent,
            exitIntent = actions.getOrNull(exit)?.actionIntent,
            postTime = postTime,
        )
    }

    fun isHeadsUpNotification(
        sbn: StatusBarNotification,
        rankingMap: RankingMap? = null,
        allowSilent: Boolean = false,
    ): Boolean {
        if (sbn.isOngoing && !((isOwnAlert(sbn) || essentialsAlertChoice(sbn) == true) && !hasProgress(sbn))) return false
        if (isHiddenOwn(sbn)) return false
        if (isMediaNotification(sbn) || ChargingAssistantRepository.isHiddenAlert(sbn)) return false

        val notif = sbn.notification
        val isGroupSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary && !isStandaloneSummary(sbn)) return false
        if (allowSilent) return true

        try {
            val map = rankingMap ?: currentRanking
            if (map != null) {
                val ranking = Ranking()
                if (map.getRanking(sbn.key, ranking)) {
                    return ranking.importance >= NotificationManager.IMPORTANCE_DEFAULT
                }
            }
            @Suppress("DEPRECATION")
            return sbn.notification.priority >= Notification.PRIORITY_DEFAULT
        } catch (e: Exception) {
            Log.e(TAG, "Error in isHeadsUpNotification", e)
            return false
        }
    }

    private fun isHubEnabled(): Boolean = settings.let {
        it.isIslandNotifHubEnabled() && it.isIslandShowNotificationsEnabled()
    }

    private fun isConversationNotification(sbn: StatusBarNotification, rankingMap: RankingMap?): Boolean {
        val notif = sbn.notification
        if (notif.category == Notification.CATEGORY_MESSAGE) return true
        if (notif.extras?.getString(Notification.EXTRA_TEMPLATE)?.endsWith("MessagingStyle") == true) return true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return try {
            val ranking = Ranking()
            (rankingMap ?: currentRanking)?.getRanking(sbn.key, ranking) == true && ranking.isConversation
        } catch (_: Throwable) {
            false
        }
    }

    private fun categoryOf(sbn: StatusBarNotification, rankingMap: RankingMap?): NotificationCategory? {
        val channel = try {
            val ranking = Ranking()
            if ((rankingMap ?: currentRanking)?.getRanking(sbn.key, ranking) == true) ranking.channel else null
        } catch (_: Exception) {
            null
        }
        val parentId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) channel?.parentChannelId else null
        val id = parentId ?: channel?.id ?: sbn.notification.channelId ?: return null
        val name = channel?.name?.toString()?.takeIf { it.isNotBlank() }
        val category = NotificationCategory(id, name ?: id)
        // A conversation can be named after the chat, so it never renames its category
        NotificationCategoryStore.remember(this, sbn.packageName, category, rename = name != null && parentId == null)
        return category
    }

    // Only listeners tied to a companion device get the full list, others see what has been posted so far
    fun categoriesOf(packageNames: List<String>): Map<String, List<NotificationCategory>> {
        val result = HashMap<String, List<NotificationCategory>>()
        for (name in packageNames) {
            val channels = try {
                getNotificationChannels(name, Process.myUserHandle())
            } catch (_: SecurityException) {
                return emptyMap()
            } catch (_: Exception) {
                continue
            }
            result[name] = channels.orEmpty()
                .filter { Build.VERSION.SDK_INT < Build.VERSION_CODES.R || it.parentChannelId == null }
                .map { NotificationCategory(it.id, it.name?.toString()?.takeIf(String::isNotBlank) ?: it.id) }
        }
        return result
    }

    private fun isStandaloneSummary(sbn: StatusBarNotification): Boolean {
        val group = sbn.notification.group ?: return true
        if (group.startsWith("Aggregate_") || sbn.key.contains("Aggregate_")) return false
        val hasChildren = safeActiveNotifications().orEmpty().any {
            it.key != sbn.key &&
                it.packageName == sbn.packageName &&
                it.notification.group == group &&
                (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
        }
        return !hasChildren
    }

    private fun hubAlertOf(sbn: StatusBarNotification, rankingMap: RankingMap?): ActiveNotificationAlert? {
        val outline = hubOutlineOf(sbn, rankingMap) ?: return null
        return extractNotificationAlert(sbn)?.copy(
            isSilent = outline.isSilent,
            blockedByDnd = outline.blockedByDnd,
            ongoing = outline.ongoing,
            isConversation = isConversationNotification(sbn, rankingMap),
            categoryId = outline.categoryId,
            hubOnly = true,
            timestamp = outline.timestamp,
        )
    }

    // What the filters need to know about a hub entry, without loading its texts and pictures
    private fun hubOutlineOf(sbn: StatusBarNotification, rankingMap: RankingMap?): ActiveNotificationAlert? {
        if (isHiddenOwn(sbn) || !hasReadableExtras(sbn) || isMediaNotification(sbn)) return null
        if (isHandledAsProgress(sbn) || isShownByDedicatedFeature(sbn) || isSuppressedByBubble(sbn)) return null
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0 && !isStandaloneSummary(sbn)) return null
        val title = listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TITLE_BIG)
            .firstNotNullOfOrNull { key -> sbn.notification.extras?.getCharSequence(key)?.toString()?.trim()?.takeIf(String::isNotBlank) }
            ?: return null
        val silent = isSilentNotification(sbn, rankingMap)
        return ActiveNotificationAlert(
            key = sbn.key,
            packageName = sbn.packageName,
            title = title,
            text = "",
            icon = null,
            contentIntent = null,
            isSilent = silent,
            blockedByDnd = isBlockedByDnd(sbn, rankingMap),
            ongoing = sbn.isOngoing && (!silent || LiveUpdateSnoozer.isLiveUpdate(sbn)),
            categoryId = categoryOf(sbn, rankingMap)?.id,
            hubOnly = true,
            timestamp = if (sbn.postTime > 0) sbn.postTime else System.currentTimeMillis(),
        )
    }

    private fun isBubbleAlert(sbn: StatusBarNotification): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (sbn.notification.flags and Notification.FLAG_BUBBLE) != 0 &&
            isUnlockedAndInteractive()

    private fun isUnlockedAndInteractive(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return false
        val keyguard = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return pm.isInteractive && !keyguard.isKeyguardLocked
    }

    // Set by SystemUI once the user opens the bubble: the conversation is on screen and the notification is hidden from the shade
    private fun isSuppressedByBubble(sbn: StatusBarNotification): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (sbn.notification.flags and Notification.FLAG_BUBBLE) != 0 &&
            sbn.notification.bubbleMetadata?.isNotificationSuppressed == true

    private fun isShownByDedicatedFeature(sbn: StatusBarNotification): Boolean {
        if (isEssentialsDuplicate(sbn) || ChargingAssistantRepository.isHiddenAlert(sbn)) return true
        if (CallNotificationParser.isCall(sbn) && settings.isIslandShowCallsEnabled()) return true
        return sbn.isOngoing && settings.isIslandShowNavigationEnabled() && isNavigationNotification(sbn)
    }

    private fun isHandledAsProgress(sbn: StatusBarNotification): Boolean {
        if (!settings.isIslandNotifKeepProgressEnabled() || !hasProgress(sbn)) return false
        return isLiveUpdateAllowed(sbn)
    }

    private fun hasProgress(sbn: StatusBarNotification): Boolean {
        val extras = sbn.notification?.extras ?: return false
        return extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) > 0 ||
            extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
    }

    private fun isLiveUpdateAllowed(sbn: StatusBarNotification): Boolean =
        settings.getIslandLiveUpdatesAllowedApps()?.contains(sbn.packageName) != false

    // Left out of the island by the app filter, and not shown by the timer, call or navigation items either
    fun isFilteredLiveUpdate(sbn: StatusBarNotification): Boolean =
        sbn.packageName != packageName && hasProgress(sbn) && !isLiveUpdateAllowed(sbn) && !isShownByDedicatedFeature(sbn) && !ChronometerRepository.isCandidate(sbn)

    fun hubAlertsAsync(onResult: (List<ActiveNotificationAlert>) -> Unit) {
        runOffMain {
            val alerts = safeActiveNotifications().orEmpty().mapNotNull { hubAlertOf(it, null) }.sortedByDescending { it.timestamp }
            alertHandler.post { onResult(alerts) }
        }
    }

    fun hubOutlinesAsync(onResult: (List<ActiveNotificationAlert>) -> Unit) {
        runOffMain {
            val outlines = safeActiveNotifications().orEmpty().mapNotNull { hubOutlineOf(it, null) }
            alertHandler.post { onResult(outlines) }
        }
    }

    private fun isStillActive(key: String): Boolean = safeActiveNotifications()?.any { it.key == key } != false

    private fun runOffMain(task: () -> Unit) {
        if (destroyed || alertExecutor.isShutdown) return
        try {
            alertExecutor.execute {
                try {
                    task()
                } catch (e: Exception) {
                    Log.e(TAG, "Alert extraction failed", e)
                }
            }
        } catch (_: RejectedExecutionException) {
        }
    }

    fun extractNotificationAlert(sbn: StatusBarNotification): ActiveNotificationAlert? {
        val notif = sbn.notification ?: return null
        val extras = notif.extras ?: return null

        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val rawTitleBig = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
        val title = when {
            !rawTitle.isNullOrBlank() -> rawTitle
            !rawTitleBig.isNullOrBlank() -> rawTitleBig
            else -> return null
        }

        val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim()

        var body: String? = null

        val standardText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        if (!standardText.isNullOrBlank()) {
            body = standardText
        }

        if (body.isNullOrBlank()) {
            @Suppress("DEPRECATION")
            val rawMessages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            if (!rawMessages.isNullOrEmpty()) {
                val lastMsg = rawMessages.lastOrNull() as? Bundle
                if (lastMsg != null) {
                    val msgText = lastMsg.getCharSequence("text")?.toString()?.trim()
                    val msgSender = lastMsg.getCharSequence("sender")?.toString()?.trim()
                    if (!msgText.isNullOrBlank()) {
                        body = if (!msgSender.isNullOrBlank() && !msgSender.equals("You", ignoreCase = true) && !msgSender.equals(title, ignoreCase = true)) {
                            "$msgSender: $msgText"
                        } else {
                            msgText
                        }
                    }
                }
            }
        }

        if (body.isNullOrBlank()) {
            body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        }

        if (body.isNullOrBlank()) {
            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (!textLines.isNullOrEmpty()) {
                body = textLines.filterNotNull().map { it.toString().trim() }.lastOrNull { it.isNotBlank() }
            }
        }

        val textParts = mutableListOf<String>()

        if (!rawTitleBig.isNullOrBlank() && !rawTitleBig.equals(title, ignoreCase = true)) {
            textParts.add(rawTitleBig)
        }

        if (!body.isNullOrBlank()) {
            if (!body.equals(title, ignoreCase = true) && !body.equals(rawTitleBig, ignoreCase = true)) {
                textParts.add(body)
            }
        }

        if (textParts.isEmpty() && !summaryText.isNullOrBlank() && !summaryText.equals(title, ignoreCase = true)) {
            textParts.add(summaryText)
        }

        var text = textParts.joinToString("\n")

        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val inboxText = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
            ?.joinToString("\n")
        val fullBody = listOfNotNull(bigText, inboxText).filter { it.isNotBlank() }.maxByOrNull { it.length }
        val expandedText = fullBody
            ?.takeIf { full -> full.length > (body?.length ?: 0) && !full.equals(title, ignoreCase = true) }
            ?.let { full ->
                val head = rawTitleBig?.takeIf { it.isNotBlank() && !it.equals(title, ignoreCase = true) && !full.startsWith(it) }
                listOfNotNull(head, full).joinToString("\n")
            }

        val appName = try {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            null
        }

        var senderName: String? = null
        var personAvatar: Bitmap? = null

        // In MessagingStyle notifications, EXTRA_MESSAGING_PERSON is the local user ("You").
        // The actual incoming sender is in EXTRA_MESSAGES or EXTRA_CONVERSATION_TITLE / title.
        @Suppress("DEPRECATION")
        val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!messages.isNullOrEmpty()) {
            val lastMsg = messages.lastOrNull() as? Bundle
            if (lastMsg != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val senderPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lastMsg.getParcelable("sender_person", Person::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        lastMsg.getParcelable<Person>("sender_person")
                    }
                    if (senderPerson != null) {
                        if (!senderPerson.name.isNullOrBlank()) {
                            val name = senderPerson.name.toString()
                            if (!name.equals("You", ignoreCase = true)) {
                                senderName = name
                            }
                        }
                        val pIcon = senderPerson.icon
                        if (pIcon != null) {
                            try {
                                val d = pIcon.loadDrawable(this)
                                if (d != null) {
                                    personAvatar = AppUtil.drawableToBitmap(d)
                                }
                            } catch (_: Exception) {}
                        }
                    }
                }
                if (senderName.isNullOrBlank()) {
                    val senderCharSeq = lastMsg.getCharSequence("sender")?.toString()
                    if (!senderCharSeq.isNullOrBlank() && !senderCharSeq.equals("You", ignoreCase = true)) {
                        senderName = senderCharSeq
                    }
                }
            }
        }

        val messageSender = senderName

        if (senderName.isNullOrBlank()) {
            val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            if (!convTitle.isNullOrBlank() && !convTitle.equals("You", ignoreCase = true)) {
                senderName = convTitle
            }
        }

        if (senderName.isNullOrBlank() && title.isNotBlank() && !title.equals("You", ignoreCase = true)) {
            senderName = title
        }

        var appIcon: Bitmap? = null
        try {
            appIcon = AppIconUtil.islandAppIconBitmap(this, sbn.packageName)
        } catch (_: Exception) {}

        val conversationIconKey = "android.conversationIcon"
        var conversationIcon: Bitmap? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notif.extras.getParcelable(conversationIconKey, Icon::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    notif.extras.getParcelable<Icon>(conversationIconKey)
                }
                icon?.loadDrawable(this)?.let { conversationIcon = AppUtil.drawableToBitmap(it) }
            } catch (_: Exception) {}
        }
        var largeIconBitmap: Bitmap? = null
        try {
            notif.getLargeIcon()?.loadDrawable(this)?.let { largeIconBitmap = AppUtil.drawableToBitmap(it) }
        } catch (_: Exception) {}
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        val isGroupConversation =
            notif.extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION) ||
                (!conversationTitle.isNullOrBlank() && !messageSender.isNullOrBlank() && !conversationTitle.equals(messageSender, ignoreCase = true))
        val groupName =
            if (isGroupConversation) groupNameFrom(conversationTitle, title, messageSender) else null

        val skipChatPicture =
            settings.loadIslandNotifSkipChatPictureApps().any { it.isEnabled && it.packageName == sbn.packageName }
        val chatIcon =
            if (skipChatPicture) {
                null
            } else if (groupName != null) {
                conversationIcon ?: conversationShortcutIcon(sbn) ?: largeIconBitmap?.takeIf { large -> personAvatar?.let { !large.sameAs(it) } ?: true }
            } else {
                val shortcutIcon = if (conversationIcon == null && personAvatar == null && largeIconBitmap == null) conversationShortcutIcon(sbn) else null
                personAvatar ?: largeIconBitmap ?: conversationIcon ?: shortcutIcon
            }

        if (groupName != null) {
            senderName = groupName
            if (!messageSender.isNullOrBlank() && text.isNotBlank() && '\n' !in text && !text.startsWith("$messageSender:", ignoreCase = true)) {
                text = "$messageSender: $text"
            }
        }

        var bitmap: Bitmap? = if (skipChatPicture) null else if (groupName != null) chatIcon else personAvatar
        if (bitmap == null && !skipChatPicture) {
            bitmap = largeIconBitmap
        }

        var smallIconBitmap: Bitmap? = null
        try {
            notif.smallIcon?.loadDrawable(this)?.let { smallIconBitmap = AppUtil.drawableToBitmap(it) }
        } catch (_: Exception) {}

        if (bitmap == null) {
            bitmap = smallIconBitmap ?: appIcon
        }

        val themedBubble = settings.isIslandNotifThemedBubbleActive()
        val paletteSource = if (themedBubble) {
            runCatching { AppUtil.drawableToBitmap(packageManager.getApplicationIcon(sbn.packageName)) }.getOrNull() ?: bitmap
        } else {
            bitmap
        }
        var appColor: Int? = null
        if (notif.color != 0 && notif.color != Color.TRANSPARENT) {
            appColor = notif.color
        } else if (paletteSource != null) {
            try {
                val palette = Palette.from(paletteSource).generate()
                val vibrant = palette.getVibrantColor(0)
                val dominant = palette.getDominantColor(0)
                if (vibrant != 0) {
                    appColor = vibrant
                } else if (dominant != 0) {
                    appColor = dominant
                }
            } catch (_: Exception) {}
        }

        val actionList = mutableListOf<NotificationActionItem>()
        val actions = notif.actions
        if (actions != null) {
            for (action in actions) {
                val actionTitle = action.title?.toString()
                if (!actionTitle.isNullOrBlank() && action.actionIntent != null) {
                    val remoteInputs = action.remoteInputs
                    val hasReply = !remoteInputs.isNullOrEmpty()
                    actionList.add(
                        NotificationActionItem(
                            title = actionTitle,
                            isQuickReply = hasReply,
                            pendingIntent = action.actionIntent,
                            remoteInputs = remoteInputs,
                            actionKey = "${sbn.key}_${actionTitle}"
                        )
                    )
                }
            }
        }

        return ActiveNotificationAlert(
            key = sbn.key,
            packageName = sbn.packageName,
            title = title,
            text = text,
            icon = bitmap,
            contentIntent = notif.contentIntent,
            autoCancel = (notif.flags and Notification.FLAG_AUTO_CANCEL) != 0,
            appColor = appColor,
            senderName = senderName,
            appName = appName,
            appIcon = appIcon,
            actions = actionList,
            chatIcon = chatIcon,
            themedIcon = if (themedBubble) AppIconUtil.monochromeAppIcon(this, sbn.packageName) else null,
            smallIcon = smallIconBitmap,
            image = contentImage(notif),
            expandedText = expandedText,
        )
    }

    private fun contentImage(notif: Notification): Bitmap? {
        val extras = notif.extras ?: return null
        val picture = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable<Bitmap>(Notification.EXTRA_PICTURE)
            }
        }.getOrNull()
        if (picture != null) return scaledImage(picture)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val icon = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    extras.getParcelable(Notification.EXTRA_PICTURE_ICON, Icon::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    extras.getParcelable<Icon>(Notification.EXTRA_PICTURE_ICON)
                }
            }.getOrNull()
            icon?.let { runCatching { it.loadDrawable(this) }.getOrNull() }?.let { return scaledImage(AppUtil.drawableToBitmap(it, maxSize = MAX_CONTENT_IMAGE_PX)) }
        }
        @Suppress("DEPRECATION")
        val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
        for (message in messages.reversed()) {
            val bundle = message as? Bundle ?: continue
            val type = bundle.getString("type") ?: continue
            if (!type.startsWith("image/")) continue
            val uri = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bundle.getParcelable("uri", Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    bundle.getParcelable<Uri>("uri")
                }
            }.getOrNull() ?: continue
            decodeUriImage(uri)?.let { return it }
        }
        return null
    }

    private fun decodeUriImage(uri: Uri): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_CONTENT_IMAGE_PX) {
                val ratio = MAX_CONTENT_IMAGE_PX.toFloat() / longest
                decoder.setTargetSize((info.size.width * ratio).toInt().coerceAtLeast(1), (info.size.height * ratio).toInt().coerceAtLeast(1))
            }
        }
    }.getOrNull()

    private fun scaledImage(source: Bitmap): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= MAX_CONTENT_IMAGE_PX) return source
        val ratio = MAX_CONTENT_IMAGE_PX.toFloat() / longest
        return Bitmap.createScaledBitmap(source, (source.width * ratio).toInt().coerceAtLeast(1), (source.height * ratio).toInt().coerceAtLeast(1), true)
    }

    private fun groupNameFrom(
        conversationTitle: String?,
        title: String,
        messageSender: String?,
    ): String? {
        val countSuffix = Regex("\\s*\\(\\d+[^)]*\\)\\s*$")
        val fromConversation = conversationTitle?.replace(countSuffix, "")?.trim()
        if (!fromConversation.isNullOrBlank()) return fromConversation
        var fromTitle = title.replace(countSuffix, "").trim()
        if (!messageSender.isNullOrBlank()) {
            listOf(": ", " @ ", " • ").forEach { sep ->
                if (fromTitle.endsWith("$sep$messageSender", ignoreCase = true)) {
                    fromTitle = fromTitle.dropLast(sep.length + messageSender.length).trim()
                }
            }
            if (fromTitle.equals(messageSender, ignoreCase = true)) return null
        }
        return fromTitle.ifBlank { null }
    }

    // Ranking.getConversationShortcutInfo is missing from Android 11 framework builds
    private fun conversationShortcutIcon(sbn: StatusBarNotification): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return try {
            val ranking = Ranking()
            if (!currentRanking.getRanking(sbn.key, ranking)) return null
            val shortcut = ranking.conversationShortcutInfo ?: return null
            val launcherApps = getSystemService(LauncherApps::class.java) ?: return null
            launcherApps.getShortcutIconDrawable(shortcut, resources.displayMetrics.densityDpi)
                ?.let { AppUtil.drawableToBitmap(it) }
        } catch (_: Throwable) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun backgroundStartOptions(): Bundle? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic().apply {
                pendingIntentBackgroundActivityStartMode = ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            }.toBundle()
        } else {
            null
        }

    fun performNotificationAction(
        actionItem: NotificationActionItem,
        replyText: String? = null
    ): Boolean {
        return try {
            val pendingIntent = actionItem.pendingIntent ?: return false
            if (actionItem.isQuickReply && !replyText.isNullOrBlank()) {
                val remoteInputs = actionItem.remoteInputs
                if (!remoteInputs.isNullOrEmpty()) {
                    val intent = Intent()
                    val results = Bundle()
                    remoteInputs.forEach { ri ->
                        results.putCharSequence(ri.resultKey, replyText)
                    }
                    RemoteInput.addResultsToIntent(remoteInputs, intent, results)
                    pendingIntent.send(this, 0, intent, null, null, null, backgroundStartOptions())
                    return true
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                pendingIntent.send(this, 0, null, null, null, null, backgroundStartOptions())
            } else {
                pendingIntent.send()
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error performing notification action: ${e.message}")
            false
        }
    }
}
