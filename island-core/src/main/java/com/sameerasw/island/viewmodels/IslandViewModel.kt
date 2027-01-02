package com.sameerasw.island.viewmodels

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.island.R
import com.sameerasw.island.data.CalendarRepository
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.data.config.ConfigError
import com.sameerasw.island.data.config.ImportGroup
import com.sameerasw.island.domain.model.AppSelection
import com.sameerasw.island.link.AppProcess
import com.sameerasw.island.service.IslandNotificationListener
import com.sameerasw.island.domain.model.NotificationCategory
import com.sameerasw.island.data.NotificationCategoryStore
import com.sameerasw.island.link.IslandLink
import com.sameerasw.island.model.QueueOverflow
import com.sameerasw.island.service.CameraGeometryResolver
import com.sameerasw.island.service.IslandPreviewRequests
import com.sameerasw.island.utils.DuoBatteryLevels
import com.sameerasw.island.utils.IslandPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IslandViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = IslandSettings(application)

    private val grantedPermissions = mutableStateOf(emptySet<IslandPermission>())

    val isFoldableCameraDevice = mutableStateOf(false)
    val isDuoBatteryChargingColorEnabled = mutableStateOf(true)
    val duoBatteryChargingColor = mutableStateOf("auto")
    val isDuoBatteryPowerSaveColorEnabled = mutableStateOf(true)
    val duoBatteryPowerSaveColor = mutableStateOf("#FF9800")
    val isDuoBatteryLowColorEnabled = mutableStateOf(true)
    val duoBatteryLowColor = mutableStateOf("#FFEB3B")
    val duoBatteryLowLevel = mutableIntStateOf(DuoBatteryLevels.DEFAULT_LOW)
    val duoBatteryCriticalLevel = mutableIntStateOf(DuoBatteryLevels.DEFAULT_CRITICAL)
    val isIslandBatteryIdleColorEnabled = mutableStateOf(false)
    val islandBatteryIdleColor = mutableStateOf("#FFFFFF")
    val isDuoBatteryCriticalColorEnabled = mutableStateOf(true)
    val duoBatteryCriticalColor = mutableStateOf("#F44336")
    val isIslandEnabled = mutableStateOf(false)
    val isOnboardingDone = mutableStateOf(settings.isOnboardingDone())
    val isDeveloperModeEnabled = mutableStateOf(settings.getBoolean(IslandSettings.KEY_DEVELOPER_MODE, false))
    val isIslandAutoDetect = mutableStateOf(true)
    val isIslandOrientationProfiles = mutableStateOf(false)
    val isIslandHiddenInCurrentOrientation = mutableStateOf(false)
    val islandCameraOffsetX = mutableFloatStateOf(50f)
    val islandCameraOffsetY = mutableFloatStateOf(3f)
    val islandCameraSize = mutableFloatStateOf(1.0f)
    val islandMaxWidth = mutableFloatStateOf(360f)
    val islandPeekWidth = mutableFloatStateOf(0f)
    val islandCutoutGap = mutableFloatStateOf(6f)
    val isIslandCameraGapEnabled = mutableStateOf(true)
    val islandPaddingAround = mutableFloatStateOf(6f)
    val islandExpandedWidth = mutableFloatStateOf(360f)
    val islandExpandedRoundness = mutableFloatStateOf(24f)
    val islandFontScale = mutableFloatStateOf(1f)
    val islandAnimationSpeed = mutableFloatStateOf(1f)
    val isIslandCloseBounce = mutableStateOf(true)
    val isIslandHideInOwnerApp = mutableStateOf(false)
    val isIslandHideMediaInOwnerApp = mutableStateOf(false)
    val isIslandHideOnShade = mutableStateOf(false)
    val isIslandKeepOnLandscape = mutableStateOf(false)
    val isIslandKeepInFullscreen = mutableStateOf(false)
    val isIslandDisableInteractionsInFullscreen = mutableStateOf(false)
    val isIslandBondEdge = mutableStateOf(false)
    val islandBondScale = mutableFloatStateOf(0.7f)
    val isIslandAlwaysBond = mutableStateOf(false)
    val isIslandBondKeepGap = mutableStateOf(false)
    val isIslandBalanceCompact = mutableStateOf(true)
    val isIslandPersistentOrder = mutableStateOf(false)
    val isIslandNeuralExpressive = mutableStateOf(false)
    val isIslandNeuralExpressiveAlways = mutableStateOf(false)
    val isIslandTransparency = mutableStateOf(true)
    val islandTransparencyIntensity = mutableFloatStateOf(1f)
    val isIslandProgressiveBlur = mutableStateOf(true)
    val isIslandMotionBlur = mutableStateOf(false)
    val isIslandBackdropBlur = mutableStateOf(false)
    val islandBackdropBlurRadius = mutableFloatStateOf(40f)
    val isIslandStatusBarAwareWidth = mutableStateOf(false)
    val isIslandStatusBarIgnoreNotifications = mutableStateOf(true)
    val isIslandStatusBarReplicate = mutableStateOf(false)
    val islandStatusBarReplicateItems = mutableStateOf(emptySet<String>())
    val isIslandStatusBarSystemNotifications = mutableStateOf(false)
    val isIslandStatusBarSwitchSides = mutableStateOf(false)
    val isIslandStatusBarGroupApps = mutableStateOf(true)
    val isIslandStatusBarChatIcons = mutableStateOf(true)
    val islandStatusBarReplicateMaxIcons = mutableIntStateOf(8)
    val islandStatusBarReplicateIconSize = mutableFloatStateOf(14f)
    val islandStatusBarReplicateOverflow = mutableStateOf(IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NUMBER)
    val isIslandStatusBarReplicatePushEnds = mutableStateOf(false)
    val islandStatusBarReplicateTimeSide = mutableStateOf(IslandSettings.ISLAND_CAMERA_POSITION_LEFT)
    val islandStatusBarReplicateTheme = mutableStateOf(IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_SYSTEM)
    val isIslandSecondaryBubble = mutableStateOf(true)
    val islandMaxItems = mutableStateOf(2)
    val isIslandAlwaysGestures = mutableStateOf(false)
    val isIslandAlwaysGesturesPortraitOnly = mutableStateOf(false)
    val isIslandDismissible = mutableStateOf(true)
    val isIslandSwipeSwitchBubbles = mutableStateOf(true)
    val isIslandExpandedBubbles = mutableStateOf(false)
    val isIslandNotifKeepProgress = mutableStateOf(true)
    val islandLandscapeTopSpacing = mutableFloatStateOf(0f)
    val isIslandDismissOnOutside = mutableStateOf(false)
    val isIslandBriefAppSearch = mutableStateOf(false)
    val isIslandGestureHints = mutableStateOf(true)
    val isIslandAttachments = mutableStateOf(true)
    val islandExpandedScale = mutableFloatStateOf(1f)
    val islandCarouselScale = mutableFloatStateOf(1f)
    val islandCameraPosition = mutableStateOf(IslandSettings.ISLAND_CAMERA_POSITION_CENTER)
    val isIslandShowCalls = mutableStateOf(true)
    val isIslandShowTimers = mutableStateOf(true)
    val isIslandTimersShowScreenRecorder = mutableStateOf(true)
    val isIslandTimersFilterApps = mutableStateOf(false)
    val isIslandLiveUpdatesFilterApps = mutableStateOf(false)
    val isIslandShowNetwork = mutableStateOf(true)
    val isIslandShowSoundMode = mutableStateOf(true)
    val isIslandSoundModeKeepIcon = mutableStateOf(true)
    val islandSoundModeStyle = mutableStateOf(IslandSettings.ISLAND_SOUND_MODE_STYLE_COMPACT)
    val isIslandShowAlarm = mutableStateOf(false)
    val islandAlarmWindowHours = mutableIntStateOf(12)
    val isIslandShowNavigation = mutableStateOf(true)
    val islandNavigationOnNew = mutableStateOf(IslandSettings.ISLAND_NAVIGATION_ON_NEW_PEEK)
    val islandNavigationExpandDistance = mutableIntStateOf(200)
    val isIslandNavigationPeekAfterExpand = mutableStateOf(false)
    val isIslandNavigationHideWhileDriving = mutableStateOf(false)
    val isIslandNavigationHideInApp = mutableStateOf(false)
    val isIslandShowHotspot = mutableStateOf(false)
    val isIslandShowDeviceState = mutableStateOf(false)
    val isIslandShowStarlink = mutableStateOf(false)
    val isIslandShowDevices = mutableStateOf(true)
    val isIslandBriefEnabled = mutableStateOf(false)
    val isIslandSuppressSystemHeadsUp = mutableStateOf(false)
    val isIslandHideLiveUpdates = mutableStateOf(false)
    val isIslandDynamicHideStatusBar = mutableStateOf(false)
    val isIslandBriefShowAlarm = mutableStateOf(true)
    val islandBriefEventCount = mutableIntStateOf(1)
    val islandExpandedPadding = mutableFloatStateOf(16f)
    val islandExpandedTopPadding = mutableFloatStateOf(0f)
    val islandExpandedOffsetY = mutableFloatStateOf(0f)
    val islandExpandedBottomPadding = mutableFloatStateOf(12f)
    val islandExpandedTimeoutMs = mutableLongStateOf(0L)
    val islandTimeoutMs = mutableLongStateOf(4500L)
    val isIslandTimeoutAfterMarquee = mutableStateOf(false)
    val isIslandLineStageEnabled = mutableStateOf(true)
    val isIslandInlinePeek = mutableStateOf(true)
    val isIslandMediaPeekSongChange = mutableStateOf(true)
    val isIslandMediaKeepWhenPaused = mutableStateOf(true)
    val isIslandMediaUseArtColor = mutableStateOf(true)
    val isIslandMediaBubble = mutableStateOf(false)
    val isIslandMediaBubbleFillArt = mutableStateOf(false)
    val isIslandMediaWidePill = mutableStateOf(false)
    val isIslandMediaKeepExpanded = mutableStateOf(false)
    val islandMediaPlayerStyle = mutableStateOf("default")
    val islandNotifPeekStyle = mutableStateOf(IslandSettings.ISLAND_NOTIF_PEEK_STYLE_FULL)
    val isIslandNotifQueue = mutableStateOf(true)
    val islandSecondaryBubbleSide = mutableStateOf(IslandSettings.ISLAND_CAMERA_POSITION_LEFT)
    val isIslandSecondaryBubbleSplit = mutableStateOf(false)
    val islandLiveOrder = mutableStateOf(IslandSettings.ISLAND_LIVE_ORDER_RECENT)
    val isIslandNotifSkipSilent = mutableStateOf(true)
    val isIslandNotifBubble = mutableStateOf(true)
    val isIslandNotifShowTime = mutableStateOf(true)
    val isIslandNotifFollowDnd = mutableStateOf(true)
    val isIslandNotifFilterApps = mutableStateOf(false)
    val islandNotifFilterMode = mutableStateOf(IslandSettings.ISLAND_NOTIF_FILTER_MODE_INCLUDE)
    val isIslandShowNotifications = mutableStateOf(true)
    val isIslandNotifHub = mutableStateOf(false)
    val islandNotifHubIcons = mutableIntStateOf(0)
    val isIslandNotifHubIncludeSilent = mutableStateOf(false)
    val isIslandNotifHubGroupByApps = mutableStateOf(false)
    val islandNotifDismissElasticity = mutableFloatStateOf(1f)
    val islandNotifPreviewLines = mutableIntStateOf(2)
    val isIslandNotifDismissalUndo = mutableStateOf(true)
    val isIslandNotifTapToExpand = mutableStateOf(false)
    val isIslandNotifSummaries = mutableStateOf(false)
    val isIslandNotifForceDismissOnOpen = mutableStateOf(false)
    val isIslandNotifHubPreferChatPictures = mutableStateOf(true)
    val islandNotifHubOrder = mutableStateOf(IslandSettings.ISLAND_NOTIF_HUB_ORDER_DYNAMIC)
    val islandNotifHubOverflow = mutableStateOf(QueueOverflow.Number)
    val isIslandTapToOpenExpanded = mutableStateOf(false)
    val isIslandCatchUpEnabled = mutableStateOf(true)
    val islandCatchUpTimeoutMs = mutableLongStateOf(10000L)
    val isIslandOtpEnabled = mutableStateOf(false)
    val islandOtpTimeoutMs = mutableLongStateOf(60_000L)
    val isIslandShowGlow = mutableStateOf(true)
    val islandGlowIntensity = mutableFloatStateOf(1f)
    val islandGlowSize = mutableFloatStateOf(1f)
    val isIslandGlowDynamic = mutableStateOf(true)
    val islandGlowColor = mutableStateOf(IslandSettings.ISLAND_GLOW_DEFAULT_COLOR)
    val isIslandNotifThemedBubble = mutableStateOf(false)
    val isIslandBorderOutline = mutableStateOf(false)
    val islandBorderOutlineColor = mutableStateOf(IslandSettings.ISLAND_BORDER_OUTLINE_DEFAULT_COLOR)
    val isIslandBorderOutlineDynamic = mutableStateOf(false)
    val islandBorderOutlineThickness = mutableFloatStateOf(1f)
    val isIslandBorderOutlineHiddenWhenExpanded = mutableStateOf(false)
    val isIslandShadow = mutableStateOf(false)
    val islandShadowBlur = mutableFloatStateOf(16f)
    val islandShadowSpread = mutableFloatStateOf(0f)
    val islandShadowOffsetY = mutableFloatStateOf(4f)
    val islandShadowOpacity = mutableFloatStateOf(0.5f)
    val isIslandShadowDynamic = mutableStateOf(false)
    val isIslandShadowInvertDark = mutableStateOf(false)
    val islandShadowWhen = mutableStateOf(IslandSettings.ISLAND_SHADOW_WHEN_ALWAYS)
    val isIslandPulseShadow = mutableStateOf(false)
    val islandPulseShadowBlur = mutableFloatStateOf(20f)
    val islandPulseShadowSpread = mutableFloatStateOf(6f)
    val islandPulseShadowOffsetY = mutableFloatStateOf(1f)
    val islandPulseShadowOpacity = mutableFloatStateOf(0.35f)
    val islandPulseShadowDurationMs = mutableFloatStateOf(1450f)
    val isIslandShowMedia = mutableStateOf(true)
    val isIslandShowCalendar = mutableStateOf(false)
    val isIslandShowTimeBattery = mutableStateOf(false)
    val isIslandBatteryPeekAlerts = mutableStateOf(true)
    val islandBatteryChargingStyle = mutableStateOf(IslandSettings.ISLAND_CHARGING_STYLE_COMPACT)
    val isIslandShowBattery = mutableStateOf(false)
    val isIslandShowFlashlight = mutableStateOf(true)
    val islandBatteryStyle = mutableStateOf(IslandSettings.ISLAND_BATTERY_STYLE_RING)
    val islandDevicesBatteryStyle = mutableStateOf(IslandSettings.ISLAND_BATTERY_STYLE_RING)
    val isIslandBatteryPercentageEnabled = mutableStateOf(false)
    val isIslandBatteryPercentageConditional = mutableStateOf(false)
    val isIslandBatteryStatusIcon = mutableStateOf(false)
    val isIslandBatteryChargingTheme = mutableStateOf(false)
    val isIslandBatteryEssentialsPage = mutableStateOf(false)
    val isIslandBatteryIconConditional = mutableStateOf(false)
    val isIslandBatteryOnlyLow = mutableStateOf(false)
    val isIslandDevicesBatteryOnlyLow = mutableStateOf(false)
    val islandSlideMode = mutableStateOf("none")
    val isIslandSlideTrack = mutableStateOf(false)
    val isIslandLikeWhilePlaying = mutableStateOf(false)
    val isIslandSlideInvertDirection = mutableStateOf(true)
    val statusGlanceCalendarTimeframe = mutableStateOf("today")
    val statusGlanceCalendarShowAllDay = mutableStateOf(false)
    val statusGlanceSelectedCalendarIds = mutableStateOf<Set<String>>(emptySet())
    val statusGlanceAvailableCalendars = mutableStateListOf<CalendarAccount>()
    val islandCalendarIcons = mutableStateOf<Map<Long, String>>(emptyMap())

    data class CalendarAccount(
        val id: Long,
        val name: String,
        val accountName: String,
        val isSelected: Boolean,
    )

    private val enabledListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == IslandSettings.KEY_ISLAND_ENABLED) isIslandEnabled.value = settings.isIslandEnabled()
    }

    init {
        reload()
        refreshPermissions()
        settings.registerOnSharedPreferenceChangeListener(enabledListener)
    }

    override fun onCleared() {
        settings.unregisterOnSharedPreferenceChangeListener(enabledListener)
        super.onCleared()
    }

    fun has(permission: IslandPermission): Boolean = permission in grantedPermissions.value

    fun refreshPermissions() {
        grantedPermissions.value = IslandPermission.entries.filter { it.isGranted(getApplication()) }.toSet()
    }

    fun reload() {
        isIslandSuppressSystemHeadsUp.value = settings.isIslandSuppressSystemHeadsUpEnabled()
        isIslandHideLiveUpdates.value = settings.isIslandHideLiveUpdatesEnabled()
        isIslandDynamicHideStatusBar.value = settings.getBoolean(IslandSettings.KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR, false)
        isDuoBatteryChargingColorEnabled.value = settings.isDuoBatteryChargingColorEnabled()
        duoBatteryChargingColor.value = settings.getDuoBatteryChargingColor()
        isDuoBatteryPowerSaveColorEnabled.value = settings.isDuoBatteryPowerSaveColorEnabled()
        duoBatteryPowerSaveColor.value = settings.getDuoBatteryPowerSaveColor()
        isDuoBatteryLowColorEnabled.value = settings.isDuoBatteryLowColorEnabled()
        duoBatteryLowColor.value = settings.getDuoBatteryLowColor()
        isIslandBatteryIdleColorEnabled.value = settings.isIslandBatteryIdleColorEnabled()
        islandBatteryIdleColor.value = settings.getIslandBatteryIdleColor()
        isDuoBatteryCriticalColorEnabled.value = settings.isDuoBatteryCriticalColorEnabled()
        duoBatteryCriticalColor.value = settings.getDuoBatteryCriticalColor()
        duoBatteryLowLevel.intValue = settings.getDuoBatteryLowLevel()
        duoBatteryCriticalLevel.intValue = settings.getDuoBatteryCriticalLevel()
        isIslandEnabled.value = settings.isIslandEnabled()
        isIslandAutoDetect.value = settings.isIslandAutoDetectEnabled()
        islandCameraOffsetX.floatValue = settings.getIslandCameraOffsetX()
        islandCameraOffsetY.floatValue = settings.getIslandCameraOffsetY()
        islandCameraSize.floatValue = settings.getIslandCameraSize()
        islandMaxWidth.floatValue = settings.getIslandMaxWidth()
        islandPeekWidth.floatValue = settings.getIslandPeekWidth()
        islandCutoutGap.floatValue = settings.getIslandCutoutGap()
        isIslandCameraGapEnabled.value = settings.isIslandCameraGapEnabled()
        islandPaddingAround.floatValue = settings.getIslandPaddingAround()
        islandExpandedWidth.floatValue = settings.getIslandExpandedWidth()
        islandExpandedRoundness.floatValue = settings.getIslandExpandedRoundness()
        islandFontScale.floatValue = settings.getIslandFontScale()
        islandAnimationSpeed.floatValue = settings.getIslandAnimationSpeed()
        isIslandCloseBounce.value = settings.isIslandCloseBounceEnabled()
        isIslandHideInOwnerApp.value = settings.isIslandHideInOwnerAppEnabled()
        isIslandHideMediaInOwnerApp.value = settings.isIslandHideMediaInOwnerAppEnabled()
        isIslandHideOnShade.value = settings.isIslandHideOnShadeEnabled()
        isIslandKeepOnLandscape.value = settings.isIslandKeepOnLandscapeEnabled()
        isIslandKeepInFullscreen.value = settings.isIslandKeepInFullscreenEnabled()
        isIslandDisableInteractionsInFullscreen.value = settings.isIslandDisableInteractionsInFullscreenEnabled()
        isIslandBondEdge.value = settings.isIslandBondEdgeEnabled()
        islandBondScale.floatValue = settings.getIslandBondScale()
        isIslandAlwaysBond.value = settings.isIslandAlwaysBondEnabled()
        isIslandBondKeepGap.value = settings.isIslandBondKeepGapEnabled()
        isIslandBalanceCompact.value = settings.isIslandBalanceCompactEnabled()
        isIslandPersistentOrder.value = settings.isIslandPersistentOrderEnabled()
        isIslandNeuralExpressive.value = settings.isIslandNeuralExpressiveEnabled()
        isIslandNeuralExpressiveAlways.value = settings.isIslandNeuralExpressiveAlwaysEnabled()
        isIslandTransparency.value = settings.isIslandTransparencyEnabled()
        islandTransparencyIntensity.floatValue = settings.getIslandTransparencyIntensity()
        isIslandProgressiveBlur.value = settings.isIslandProgressiveBlurEnabled()
        isIslandMotionBlur.value = settings.isIslandMotionBlurEnabled()
        isIslandBackdropBlur.value = settings.isIslandBackdropBlurEnabled()
        islandBackdropBlurRadius.floatValue = settings.getIslandBackdropBlurRadius()
        isIslandStatusBarAwareWidth.value = settings.isIslandStatusBarAwareWidthEnabled()
        isIslandStatusBarIgnoreNotifications.value = settings.isIslandStatusBarIgnoreNotificationsEnabled()
        isIslandStatusBarReplicate.value = settings.isIslandStatusBarReplicateEnabled()
        islandStatusBarReplicateItems.value = settings.getIslandStatusBarReplicateItems()
        isIslandStatusBarSystemNotifications.value = settings.isIslandStatusBarSystemNotificationsEnabled()
        isIslandStatusBarSwitchSides.value = settings.isIslandStatusBarSwitchSidesEnabled()
        isIslandStatusBarGroupApps.value = settings.isIslandStatusBarGroupAppsEnabled()
        isIslandStatusBarChatIcons.value = settings.isIslandStatusBarChatIconsEnabled()
        islandStatusBarReplicateMaxIcons.intValue = settings.getIslandStatusBarReplicateMaxIcons()
        islandStatusBarReplicateIconSize.floatValue = settings.getIslandStatusBarReplicateIconSize()
        islandStatusBarReplicateOverflow.value = settings.getIslandStatusBarReplicateOverflow()
        isIslandStatusBarReplicatePushEnds.value = settings.isIslandStatusBarReplicatePushEndsEnabled()
        islandStatusBarReplicateTimeSide.value = settings.getIslandStatusBarReplicateTimeSide()
        islandStatusBarReplicateTheme.value = settings.getIslandStatusBarReplicateTheme()
        isIslandSecondaryBubble.value = settings.isIslandSecondaryBubbleEnabled()
        islandMaxItems.value = settings.getIslandMaxItems()
        isIslandAlwaysGestures.value = settings.isIslandAlwaysGesturesEnabled()
        isIslandAlwaysGesturesPortraitOnly.value = settings.isIslandAlwaysGesturesPortraitOnlyEnabled()
        isIslandDismissible.value = settings.isIslandDismissibleEnabled()
        isIslandSwipeSwitchBubbles.value = settings.isIslandSwipeSwitchBubblesEnabled()
        isIslandExpandedBubbles.value = settings.isIslandLiveUpdatesExpandedEnabled()
        isIslandNotifKeepProgress.value = settings.isIslandNotifKeepProgressEnabled()
        islandLandscapeTopSpacing.floatValue = settings.getIslandLandscapeTopSpacing()
        isIslandDismissOnOutside.value = settings.isIslandDismissOnOutsideEnabled()
        isIslandBriefAppSearch.value = settings.isIslandBriefAppSearchEnabled()
        isIslandGestureHints.value = settings.isIslandGestureHintsEnabled()
        isIslandAttachments.value = settings.isIslandAttachmentsEnabled()
        islandExpandedScale.floatValue = settings.getIslandExpandedScale()
        islandCarouselScale.floatValue = settings.getIslandCarouselScale()
        islandCameraPosition.value = settings.getIslandCameraPosition()
        isIslandShowCalls.value = settings.isIslandShowCallsEnabled()
        isIslandShowTimers.value = settings.isIslandShowTimersEnabled()
        isIslandTimersShowScreenRecorder.value = settings.isIslandTimersShowScreenRecorderEnabled()
        isIslandTimersFilterApps.value = settings.isIslandTimersFilterAppsEnabled()
        isIslandLiveUpdatesFilterApps.value = settings.isIslandLiveUpdatesFilterAppsEnabled()
        isIslandShowNetwork.value = settings.isIslandShowNetworkEnabled()
        isIslandShowSoundMode.value = settings.isIslandShowSoundModeEnabled()
        isIslandSoundModeKeepIcon.value = settings.isIslandSoundModeKeepIconEnabled()
        islandSoundModeStyle.value = settings.getIslandSoundModeStyle()
        isIslandShowAlarm.value = settings.isIslandShowAlarmEnabled()
        islandAlarmWindowHours.intValue = settings.getIslandAlarmWindowHours()
        isIslandShowNavigation.value = settings.isIslandShowNavigationEnabled()
        islandNavigationOnNew.value = settings.getIslandNavigationOnNew()
        islandNavigationExpandDistance.intValue = settings.getIslandNavigationExpandDistance()
        isIslandNavigationPeekAfterExpand.value = settings.isIslandNavigationPeekAfterExpandEnabled()
        isIslandNavigationHideWhileDriving.value = settings.isIslandNavigationHideWhileDrivingEnabled()
        isIslandNavigationHideInApp.value = settings.isIslandNavigationHideInAppEnabled()
        isIslandShowHotspot.value = settings.isIslandShowHotspotEnabled()
        isIslandShowDeviceState.value = settings.isIslandShowDeviceStateEnabled()
        isIslandShowStarlink.value = settings.isIslandShowStarlinkEnabled()
        isIslandShowDevices.value = settings.isIslandShowDevicesEnabled()
        isIslandBriefEnabled.value = settings.isIslandBriefEnabled()
        isIslandBriefShowAlarm.value = settings.isIslandBriefShowAlarmEnabled()
        islandBriefEventCount.intValue = settings.getIslandBriefEventCount()
        islandExpandedPadding.floatValue = settings.getIslandExpandedPadding()
        islandExpandedTopPadding.floatValue = settings.getIslandExpandedTopPadding()
        islandExpandedOffsetY.floatValue = settings.getIslandExpandedOffsetY()
        islandExpandedBottomPadding.floatValue = settings.getIslandExpandedBottomPadding()
        islandExpandedTimeoutMs.longValue = settings.getIslandExpandedTimeoutMs()
        islandTimeoutMs.longValue = settings.getIslandTimeoutMs()
        isIslandTimeoutAfterMarquee.value = settings.isIslandTimeoutAfterMarqueeEnabled()
        isIslandLineStageEnabled.value = settings.isIslandLineStageEnabled()
        isIslandInlinePeek.value = settings.isIslandInlinePeekEnabled()
        isIslandMediaPeekSongChange.value = settings.isIslandMediaPeekSongChangeEnabled()
        isIslandMediaKeepWhenPaused.value = settings.isIslandMediaKeepWhenPausedEnabled()
        isIslandMediaUseArtColor.value = settings.isIslandMediaUseArtColorEnabled()
        isIslandMediaBubble.value = settings.isIslandMediaBubbleEnabled()
        isIslandMediaBubbleFillArt.value = settings.isIslandMediaBubbleFillArtEnabled()
        isIslandMediaWidePill.value = settings.isIslandMediaWidePillEnabled()
        isIslandMediaKeepExpanded.value = settings.isIslandMediaKeepExpandedEnabled()
        islandMediaPlayerStyle.value = settings.getIslandMediaPlayerStyle()
        islandNotifPeekStyle.value = settings.getIslandNotifPeekStyle()
        isIslandNotifQueue.value = settings.isIslandNotifQueueEnabled()
        islandSecondaryBubbleSide.value = settings.getIslandSecondaryBubbleSide()
        isIslandSecondaryBubbleSplit.value = settings.isIslandSecondaryBubbleSplitEnabled()
        islandLiveOrder.value = settings.getIslandLiveOrder()
        isIslandNotifSkipSilent.value = settings.isIslandNotifSkipSilentEnabled()
        isIslandNotifBubble.value = settings.isIslandNotifBubbleEnabled()
        isIslandNotifShowTime.value = settings.isIslandNotifShowTimeEnabled()
        isIslandNotifFollowDnd.value = settings.isIslandNotifFollowDndEnabled()
        isIslandNotifFilterApps.value = settings.isIslandNotifFilterAppsEnabled()
        islandNotifFilterMode.value = settings.getIslandNotifFilterMode()
        isIslandShowNotifications.value = settings.isIslandShowNotificationsEnabled()
        isIslandNotifHub.value = settings.isIslandNotifHubEnabled()
        islandNotifHubIcons.intValue = settings.getIslandNotifHubIcons()
        islandNotifHubOrder.value = settings.getIslandNotifHubOrder()
        isIslandNotifHubIncludeSilent.value = settings.isIslandNotifHubIncludeSilent()
        isIslandNotifHubGroupByApps.value = settings.isIslandNotifHubGroupByApps()
        islandNotifDismissElasticity.floatValue = settings.getIslandNotifDismissElasticity()
        islandNotifPreviewLines.intValue = settings.getIslandNotifPreviewLines()
        isIslandNotifDismissalUndo.value = settings.isIslandNotifDismissalUndoEnabled()
        isIslandNotifTapToExpand.value = settings.isIslandNotifTapToExpandEnabled()
        isIslandNotifSummaries.value = settings.isIslandNotifSummariesEnabled()
        isIslandNotifForceDismissOnOpen.value = settings.isIslandNotifForceDismissOnOpen()
        isIslandNotifHubPreferChatPictures.value = settings.isIslandNotifHubPreferChatPictures()
        islandNotifHubOverflow.value = settings.getIslandNotifHubOverflow()
        isIslandTapToOpenExpanded.value = settings.isIslandTapToOpenExpandedEnabled()
        isIslandCatchUpEnabled.value = settings.isIslandCatchUpEnabled()
        islandCatchUpTimeoutMs.longValue = settings.getIslandCatchUpStoredMs()
        isIslandOtpEnabled.value = settings.isIslandOtpEnabled()
        islandOtpTimeoutMs.longValue = settings.getIslandOtpTimeoutMs()
        isIslandShowGlow.value = settings.isIslandShowGlowEnabled()
        islandGlowIntensity.floatValue = settings.getIslandGlowIntensity()
        islandGlowSize.floatValue = settings.getIslandGlowSize()
        isIslandGlowDynamic.value = settings.isIslandGlowDynamicEnabled()
        islandGlowColor.value = settings.getIslandGlowColor()
        isIslandNotifThemedBubble.value = settings.isIslandNotifThemedBubbleEnabled()
        isIslandBorderOutline.value = settings.isIslandBorderOutlineEnabled()
        islandBorderOutlineColor.value = settings.getIslandBorderOutlineColor()
        isIslandBorderOutlineDynamic.value = settings.isIslandBorderOutlineDynamicEnabled()
        islandBorderOutlineThickness.floatValue = settings.getIslandBorderOutlineThickness()
        isIslandBorderOutlineHiddenWhenExpanded.value = settings.isIslandBorderOutlineHiddenWhenExpanded()
        isIslandShadow.value = settings.isIslandShadowEnabled()
        islandShadowBlur.floatValue = settings.getIslandShadowBlur()
        islandShadowSpread.floatValue = settings.getIslandShadowSpread()
        islandShadowOffsetY.floatValue = settings.getIslandShadowOffsetY()
        islandShadowOpacity.floatValue = settings.getIslandShadowOpacity()
        isIslandShadowDynamic.value = settings.isIslandShadowDynamicEnabled()
        isIslandShadowInvertDark.value = settings.isIslandShadowInvertDarkEnabled()
        islandShadowWhen.value = settings.getIslandShadowWhen()
        isIslandPulseShadow.value = settings.isIslandPulseShadowEnabled()
        islandPulseShadowBlur.floatValue = settings.getIslandPulseShadowBlur()
        islandPulseShadowSpread.floatValue = settings.getIslandPulseShadowSpread()
        islandPulseShadowOffsetY.floatValue = settings.getIslandPulseShadowOffsetY()
        islandPulseShadowOpacity.floatValue = settings.getIslandPulseShadowOpacity()
        islandPulseShadowDurationMs.floatValue = settings.getIslandPulseShadowDurationMs()
        isIslandShowMedia.value = settings.isIslandShowMediaEnabled()
        isIslandShowCalendar.value = settings.isIslandShowCalendarEnabled()
        isIslandShowTimeBattery.value = settings.isIslandShowTimeBatteryEnabled()
        isIslandBatteryPeekAlerts.value = settings.isIslandBatteryPeekAlertsEnabled()
        islandBatteryChargingStyle.value = settings.getIslandBatteryChargingStyle()
        isIslandShowBattery.value = settings.isIslandShowBatteryEnabled()
        isIslandShowFlashlight.value = settings.isIslandShowFlashlightEnabled()
        islandBatteryStyle.value = settings.getIslandBatteryStyle()
        islandDevicesBatteryStyle.value = settings.getIslandDevicesBatteryStyle()
        isIslandBatteryPercentageEnabled.value = settings.isIslandBatteryPercentageEnabled()
        isIslandBatteryPercentageConditional.value = settings.isIslandBatteryPercentageConditional()
        isIslandBatteryStatusIcon.value = settings.isIslandBatteryStatusIconEnabled()
        isIslandBatteryChargingTheme.value = settings.isIslandBatteryChargingThemeEnabled()
        isIslandBatteryEssentialsPage.value = settings.isIslandBatteryEssentialsPageEnabled()
        isIslandBatteryIconConditional.value = settings.isIslandBatteryIconConditional()
        isIslandBatteryOnlyLow.value = settings.isIslandBatteryOnlyLowEnabled()
        isIslandDevicesBatteryOnlyLow.value = settings.isIslandDevicesBatteryOnlyLowEnabled()
        islandSlideMode.value = settings.getIslandSlideMode()
        isIslandSlideTrack.value = settings.isIslandSlideTrackEnabled()
        isIslandLikeWhilePlaying.value = settings.isIslandLikeWhilePlayingEnabled()
        isIslandSlideInvertDirection.value = settings.isIslandSlideInvertDirectionEnabled()
        statusGlanceCalendarTimeframe.value = settings.getStatusGlanceCalendarTimeframe()
        statusGlanceCalendarShowAllDay.value = settings.isStatusGlanceCalendarShowAllDayEnabled()
        statusGlanceSelectedCalendarIds.value = settings.getStatusGlanceCalendarSelectedCalendars()
        isFoldableCameraDevice.value = settings.isFoldableDevice()
        isIslandOrientationProfiles.value = settings.isIslandOrientationProfilesEnabled()
        isIslandHiddenInCurrentOrientation.value = settings.isIslandHiddenInCurrentOrientation()
        islandCalendarIcons.value = settings.getIslandCalendarIcons()
    }

    fun enableIsland() {
        if (!settings.contains(IslandSettings.KEY_ISLAND_SHOW_TIME_BATTERY)) setIslandShowTimeBattery(true)
        if (!settings.contains(IslandSettings.KEY_ISLAND_BRIEF_ENABLED)) setIslandBriefEnabled(true)
        setIslandEnabled(true)
    }

    fun finishOnboarding() = setOnboardingDone(true)

    fun resetOnboarding() = setOnboardingDone(false)

    private fun setOnboardingDone(done: Boolean) {
        isOnboardingDone.value = done
        settings.setOnboardingDone(done)
    }

    fun setDeveloperModeEnabled(enabled: Boolean) {
        isDeveloperModeEnabled.value = enabled
        settings.putBoolean(IslandSettings.KEY_DEVELOPER_MODE, enabled)
    }

    fun clearRecentApps() = settings.putString(IslandSettings.KEY_ISLAND_BRIEF_RECENT_APPS, null)

    fun exportJson(): String = settings.exportJson()

    fun importJson(json: String, groups: Set<ImportGroup>?): ConfigError? = settings.importJson(json, groups).also { if (it == null) reload() }

    fun triggerIslandPreview() {
        if (AppProcess.isSettingsApp) IslandLink.preview() else IslandPreviewRequests.showNotification(getApplication())
    }

    fun refreshIslandCameraPlacement() {
        isFoldableCameraDevice.value = settings.isFoldableDevice()
        isIslandOrientationProfiles.value = settings.isIslandOrientationProfilesEnabled()
        isIslandHiddenInCurrentOrientation.value = settings.isIslandHiddenInCurrentOrientation()
        islandCameraOffsetX.floatValue = settings.getIslandCameraOffsetX()
        islandCameraOffsetY.floatValue = settings.getIslandCameraOffsetY()
        islandCameraSize.floatValue = settings.getIslandCameraSize()
        islandCameraPosition.value = settings.getIslandCameraPosition()
        isIslandAutoDetect.value = settings.isIslandAutoDetectEnabled()
        islandMaxWidth.floatValue = settings.getIslandMaxWidth()
        islandPeekWidth.floatValue = settings.getIslandPeekWidth()
        islandCutoutGap.floatValue = settings.getIslandCutoutGap()
        isIslandCameraGapEnabled.value = settings.isIslandCameraGapEnabled()
        islandPaddingAround.floatValue = settings.getIslandPaddingAround()
        islandExpandedWidth.floatValue = settings.getIslandExpandedWidth()
        islandExpandedRoundness.floatValue = settings.getIslandExpandedRoundness()
        islandExpandedPadding.floatValue = settings.getIslandExpandedPadding()
        islandExpandedTopPadding.floatValue = settings.getIslandExpandedTopPadding()
        islandExpandedOffsetY.floatValue = settings.getIslandExpandedOffsetY()
        islandExpandedBottomPadding.floatValue = settings.getIslandExpandedBottomPadding()
        islandExpandedScale.floatValue = settings.getIslandExpandedScale()
        islandCarouselScale.floatValue = settings.getIslandCarouselScale()
        islandFontScale.floatValue = settings.getIslandFontScale()
        islandLandscapeTopSpacing.floatValue = settings.getIslandLandscapeTopSpacing()
        islandBorderOutlineThickness.floatValue = settings.getIslandBorderOutlineThickness()
        islandMaxItems.value = settings.getIslandMaxItems()
        isIslandBondEdge.value = settings.isIslandBondEdgeEnabled()
        islandBondScale.floatValue = settings.getIslandBondScale()
        isIslandAlwaysBond.value = settings.isIslandAlwaysBondEnabled()
        isIslandBondKeepGap.value = settings.isIslandBondKeepGapEnabled()
        isIslandStatusBarAwareWidth.value = settings.isIslandStatusBarAwareWidthEnabled()
        isIslandKeepOnLandscape.value = settings.isIslandKeepOnLandscapeEnabled()
    }

    fun setIslandOrientationProfiles(enabled: Boolean) {
        settings.setIslandOrientationProfilesEnabled(enabled)
        refreshIslandCameraPlacement()
    }

    fun setIslandHiddenInCurrentOrientation(hidden: Boolean) {
        settings.setIslandHiddenInCurrentOrientation(hidden)
        isIslandHiddenInCurrentOrientation.value = hidden
    }

    fun setDuoBatteryChargingColorEnabled(enabled: Boolean) {
        isDuoBatteryChargingColorEnabled.value = enabled
        settings.setDuoBatteryChargingColorEnabled(enabled)
    }

    fun setDuoBatteryChargingColor(colorHex: String) {
        duoBatteryChargingColor.value = colorHex
        settings.setDuoBatteryChargingColor(colorHex)
    }

    fun setDuoBatteryPowerSaveColorEnabled(enabled: Boolean) {
        isDuoBatteryPowerSaveColorEnabled.value = enabled
        settings.setDuoBatteryPowerSaveColorEnabled(enabled)
    }

    fun setDuoBatteryPowerSaveColor(colorHex: String) {
        duoBatteryPowerSaveColor.value = colorHex
        settings.setDuoBatteryPowerSaveColor(colorHex)
    }

    fun setDuoBatteryLowColorEnabled(enabled: Boolean) {
        isDuoBatteryLowColorEnabled.value = enabled
        settings.setDuoBatteryLowColorEnabled(enabled)
    }

    fun setDuoBatteryLowColor(colorHex: String) {
        duoBatteryLowColor.value = colorHex
        settings.setDuoBatteryLowColor(colorHex)
    }

    fun setIslandBatteryIdleColorEnabled(enabled: Boolean) {
        isIslandBatteryIdleColorEnabled.value = enabled
        settings.setIslandBatteryIdleColorEnabled(enabled)
    }

    fun setIslandBatteryIdleColor(colorHex: String) {
        islandBatteryIdleColor.value = colorHex
        settings.setIslandBatteryIdleColor(colorHex)
    }

    fun setDuoBatteryCriticalColorEnabled(enabled: Boolean) {
        isDuoBatteryCriticalColorEnabled.value = enabled
        settings.setDuoBatteryCriticalColorEnabled(enabled)
    }

    fun setDuoBatteryCriticalColor(colorHex: String) {
        duoBatteryCriticalColor.value = colorHex
        settings.setDuoBatteryCriticalColor(colorHex)
    }

    fun setDuoBatteryLowLevel(level: Int) {
        val (low, critical) = DuoBatteryLevels.withLow(level, duoBatteryCriticalLevel.intValue)
        applyDuoBatteryLevels(low, critical)
    }

    fun setDuoBatteryCriticalLevel(level: Int) {
        val (low, critical) = DuoBatteryLevels.withCritical(level, duoBatteryLowLevel.intValue)
        applyDuoBatteryLevels(low, critical)
    }

    private fun applyDuoBatteryLevels(low: Int, critical: Int) {
        duoBatteryLowLevel.intValue = low
        duoBatteryCriticalLevel.intValue = critical
        settings.setDuoBatteryLevels(low, critical)
    }

    fun setIslandEnabled(enabled: Boolean) {
        isIslandEnabled.value = enabled
        settings.setIslandEnabled(enabled)
    }

    fun setIslandAutoDetect(enabled: Boolean) {
        isIslandAutoDetect.value = enabled
        settings.setIslandAutoDetectEnabled(enabled)
    }

    fun autoAlignIslandWithCamera(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false
        val bounds = CameraGeometryResolver.cutoutBounds(wm) ?: return false
        val metrics = wm.maximumWindowMetrics
        val density = context.resources.displayMetrics.density
        val screenWidth = metrics.bounds.width().toFloat()
        val screenHeight = metrics.bounds.height().toFloat()
        val radius = CameraGeometryResolver.lensRadius(bounds, density)
        setIslandCameraOffsetX((bounds.centerX() / screenWidth * 100f).coerceIn(0f, 100f))
        setIslandCameraOffsetY((bounds.centerY() / screenHeight * 100f).coerceIn(0f, 20f))
        setIslandCameraSize((radius / (16f * density)).coerceIn(0.05f, 2.0f))
        setIslandAutoDetect(false)
        return true
    }

    fun setIslandCameraOffsetX(value: Float) {
        islandCameraOffsetX.floatValue = value
        settings.setIslandCameraOffsetX(value)
    }

    fun setIslandCameraOffsetY(value: Float) {
        islandCameraOffsetY.floatValue = value
        settings.setIslandCameraOffsetY(value)
    }

    fun setIslandCameraSize(value: Float) {
        islandCameraSize.floatValue = value
        settings.setIslandCameraSize(value)
    }

    fun setIslandPeekWidth(value: Float) {
        islandPeekWidth.floatValue = value
        settings.setIslandPeekWidth(value)
    }

    fun setIslandMaxWidth(value: Float) {
        islandMaxWidth.floatValue = value
        settings.setIslandMaxWidth(value)
    }

    fun setIslandCameraGapEnabled(enabled: Boolean) {
        isIslandCameraGapEnabled.value = enabled
        settings.setIslandCameraGapEnabled(enabled)
    }

    fun setIslandCutoutGap(value: Float) {
        islandCutoutGap.floatValue = value
        settings.setIslandCutoutGap(value)
    }

    fun setIslandPaddingAround(value: Float) {
        islandPaddingAround.floatValue = value
        settings.setIslandPaddingAround(value)
    }

    fun setIslandExpandedWidth(value: Float) {
        islandExpandedWidth.floatValue = value
        settings.setIslandExpandedWidth(value)
    }

    fun setIslandBriefEventCount(count: Int) {
        islandBriefEventCount.intValue = count
        settings.setIslandBriefEventCount(count)
    }

    fun setIslandBriefShowAlarm(enabled: Boolean) {
        isIslandBriefShowAlarm.value = enabled
        settings.setIslandBriefShowAlarmEnabled(enabled)
    }

    fun setIslandBriefEnabled(enabled: Boolean) {
        isIslandBriefEnabled.value = enabled
        settings.setIslandBriefEnabled(enabled)
    }

    fun setIslandShowDevices(enabled: Boolean) {
        isIslandShowDevices.value = enabled
        settings.setIslandShowDevicesEnabled(enabled)
    }

    fun setIslandShowNavigation(enabled: Boolean) {
        isIslandShowNavigation.value = enabled
        settings.setIslandShowNavigationEnabled(enabled)
    }

    fun setIslandNavigationOnNew(mode: String) {
        islandNavigationOnNew.value = mode
        settings.setIslandNavigationOnNew(mode)
    }

    fun setIslandNavigationExpandDistance(meters: Int) {
        islandNavigationExpandDistance.intValue = meters
        settings.setIslandNavigationExpandDistance(meters)
    }

    fun setIslandNavigationPeekAfterExpand(enabled: Boolean) {
        isIslandNavigationPeekAfterExpand.value = enabled
        settings.setIslandNavigationPeekAfterExpandEnabled(enabled)
    }

    fun setIslandNavigationHideWhileDriving(enabled: Boolean) {
        isIslandNavigationHideWhileDriving.value = enabled
        settings.setIslandNavigationHideWhileDrivingEnabled(enabled)
    }

    fun setIslandNavigationHideInApp(enabled: Boolean) {
        isIslandNavigationHideInApp.value = enabled
        settings.setIslandNavigationHideInAppEnabled(enabled)
    }

    fun setIslandShowStarlink(enabled: Boolean) {
        isIslandShowStarlink.value = enabled
        settings.setIslandShowStarlinkEnabled(enabled)
    }

    fun setIslandShowHotspot(enabled: Boolean) {
        isIslandShowHotspot.value = enabled
        settings.setIslandShowHotspotEnabled(enabled)
    }

    fun setIslandShowDeviceState(enabled: Boolean) {
        isIslandShowDeviceState.value = enabled
        settings.setIslandShowDeviceStateEnabled(enabled)
    }

    fun setIslandShowAlarm(enabled: Boolean) {
        isIslandShowAlarm.value = enabled
        settings.setIslandShowAlarmEnabled(enabled)
    }

    fun setIslandAlarmWindowHours(hours: Int) {
        islandAlarmWindowHours.intValue = hours
        settings.setIslandAlarmWindowHours(hours)
    }

    fun setIslandShowSoundMode(enabled: Boolean) {
        isIslandShowSoundMode.value = enabled
        settings.setIslandShowSoundModeEnabled(enabled)
    }

    fun setIslandSoundModeKeepIcon(enabled: Boolean) {
        isIslandSoundModeKeepIcon.value = enabled
        settings.setIslandSoundModeKeepIconEnabled(enabled)
    }

    fun setIslandSoundModeStyle(style: String) {
        islandSoundModeStyle.value = style
        settings.setIslandSoundModeStyle(style)
    }

    fun setIslandShowNetwork(enabled: Boolean) {
        isIslandShowNetwork.value = enabled
        settings.setIslandShowNetworkEnabled(enabled)
    }

    fun loadIslandCalendarIcons() {
        islandCalendarIcons.value = settings.getIslandCalendarIcons()
    }

    fun setIslandCalendarIcon(calendarId: Long, icon: String?) {
        settings.setIslandCalendarIcon(calendarId, icon)
        islandCalendarIcons.value = settings.getIslandCalendarIcons()
    }

    fun setIslandShowTimers(enabled: Boolean) {
        isIslandShowTimers.value = enabled
        settings.setIslandShowTimersEnabled(enabled)
    }

    fun setIslandTimersShowScreenRecorder(enabled: Boolean) {
        isIslandTimersShowScreenRecorder.value = enabled
        settings.setIslandTimersShowScreenRecorderEnabled(enabled)
    }

    fun setIslandTimersFilterApps(enabled: Boolean) {
        isIslandTimersFilterApps.value = enabled
        settings.setIslandTimersFilterAppsEnabled(enabled)
    }

    fun loadIslandTimersSelectedApps(context: Context): List<AppSelection> = settings.loadIslandTimersSelectedApps()

    fun saveIslandTimersSelectedApps(context: Context, apps: List<AppSelection>) {
        settings.saveIslandTimersSelectedApps(apps)
    }

    fun updateIslandTimersAppEnabled(context: Context, packageName: String, enabled: Boolean) {
        settings.updateIslandTimersAppSelection(packageName, enabled)
    }

    fun setIslandLiveUpdatesFilterApps(enabled: Boolean) {
        isIslandLiveUpdatesFilterApps.value = enabled
        settings.setIslandLiveUpdatesFilterAppsEnabled(enabled)
    }

    fun loadIslandLiveUpdatesSelectedApps(): List<AppSelection> = settings.loadIslandLiveUpdatesSelectedApps()

    fun saveIslandLiveUpdatesSelectedApps(apps: List<AppSelection>) {
        settings.saveIslandLiveUpdatesSelectedApps(apps)
    }

    fun updateIslandLiveUpdatesApp(packageName: String, enabled: Boolean) {
        settings.updateIslandLiveUpdatesAppSelection(packageName, enabled)
    }

    fun setIslandShowCalls(enabled: Boolean) {
        isIslandShowCalls.value = enabled
        settings.setIslandShowCallsEnabled(enabled)
    }

    fun setIslandCameraPosition(value: String) {
        islandCameraPosition.value = value
        settings.setIslandCameraPosition(value)
    }

    fun setIslandCarouselScale(value: Float) {
        islandCarouselScale.floatValue = value
        settings.setIslandCarouselScale(value)
    }

    fun setIslandExpandedScale(value: Float) {
        islandExpandedScale.floatValue = value
        settings.setIslandExpandedScale(value)
    }

    fun setIslandSuppressSystemHeadsUp(enabled: Boolean) {
        isIslandSuppressSystemHeadsUp.value = enabled
        settings.setIslandSuppressSystemHeadsUpEnabled(enabled)
    }

    fun setIslandHideLiveUpdates(enabled: Boolean) {
        isIslandHideLiveUpdates.value = enabled
        settings.setIslandHideLiveUpdatesEnabled(enabled)
    }

    fun setIslandDynamicHideStatusBar(enabled: Boolean) {
        isIslandDynamicHideStatusBar.value = enabled
        settings.putBoolean(IslandSettings.KEY_ISLAND_DYNAMIC_HIDE_STATUS_BAR, enabled)
    }

    fun setIslandDismissOnOutside(enabled: Boolean) {
        isIslandDismissOnOutside.value = enabled
        settings.setIslandDismissOnOutsideEnabled(enabled)
    }

    fun setIslandBriefAppSearch(enabled: Boolean) {
        isIslandBriefAppSearch.value = enabled
        settings.setIslandBriefAppSearchEnabled(enabled)
    }

    fun setIslandAttachments(enabled: Boolean) {
        isIslandAttachments.value = enabled
        settings.setIslandAttachmentsEnabled(enabled)
    }

    fun setIslandGestureHints(enabled: Boolean) {
        isIslandGestureHints.value = enabled
        settings.setIslandGestureHintsEnabled(enabled)
    }

    fun setIslandHideMediaInOwnerApp(enabled: Boolean) {
        isIslandHideMediaInOwnerApp.value = enabled
        settings.setIslandHideMediaInOwnerAppEnabled(enabled)
    }

    fun setIslandHideInOwnerApp(enabled: Boolean) {
        isIslandHideInOwnerApp.value = enabled
        settings.setIslandHideInOwnerAppEnabled(enabled)
    }

    fun setIslandLandscapeTopSpacing(value: Float) {
        islandLandscapeTopSpacing.floatValue = value
        settings.setIslandLandscapeTopSpacing(value)
    }

    fun setIslandSwipeSwitchBubbles(enabled: Boolean) {
        isIslandSwipeSwitchBubbles.value = enabled
        settings.setIslandSwipeSwitchBubblesEnabled(enabled)
    }

    fun setIslandNotifKeepProgress(enabled: Boolean) {
        isIslandNotifKeepProgress.value = enabled
        settings.setIslandNotifKeepProgressEnabled(enabled)
    }

    fun setIslandExpandedBubbles(enabled: Boolean) {
        isIslandExpandedBubbles.value = enabled
        settings.setIslandLiveUpdatesExpandedEnabled(enabled)
    }

    fun setIslandDismissible(enabled: Boolean) {
        isIslandDismissible.value = enabled
        settings.setIslandDismissibleEnabled(enabled)
    }

    fun setIslandAlwaysGestures(enabled: Boolean) {
        isIslandAlwaysGestures.value = enabled
        settings.setIslandAlwaysGesturesEnabled(enabled)
    }

    fun setIslandAlwaysGesturesPortraitOnly(enabled: Boolean) {
        isIslandAlwaysGesturesPortraitOnly.value = enabled
        settings.setIslandAlwaysGesturesPortraitOnlyEnabled(enabled)
    }

    fun setIslandMaxItems(value: Int) {
        islandMaxItems.value = value
        settings.setIslandMaxItems(value)
    }

    fun setIslandSecondaryBubble(enabled: Boolean) {
        isIslandSecondaryBubble.value = enabled
        settings.setIslandSecondaryBubbleEnabled(enabled)
    }

    fun setIslandPersistentOrder(enabled: Boolean) {
        isIslandPersistentOrder.value = enabled
        settings.setIslandPersistentOrderEnabled(enabled)
    }

    fun setIslandBalanceCompact(enabled: Boolean) {
        isIslandBalanceCompact.value = enabled
        settings.setIslandBalanceCompactEnabled(enabled)
    }

    fun setIslandNeuralExpressive(enabled: Boolean) {
        isIslandNeuralExpressive.value = enabled
        settings.setIslandNeuralExpressiveEnabled(enabled)
    }

    fun setIslandNeuralExpressiveAlways(enabled: Boolean) {
        isIslandNeuralExpressiveAlways.value = enabled
        settings.setIslandNeuralExpressiveAlwaysEnabled(enabled)
    }

    fun setIslandBackdropBlur(enabled: Boolean) {
        isIslandBackdropBlur.value = enabled
        settings.setIslandBackdropBlurEnabled(enabled)
    }

    fun setIslandBackdropBlurRadius(value: Float) {
        islandBackdropBlurRadius.floatValue = value
        settings.setIslandBackdropBlurRadius(value)
    }

    fun setIslandMotionBlur(enabled: Boolean) {
        isIslandMotionBlur.value = enabled
        settings.setIslandMotionBlurEnabled(enabled)
    }

    fun setIslandProgressiveBlur(enabled: Boolean) {
        isIslandProgressiveBlur.value = enabled
        settings.setIslandProgressiveBlurEnabled(enabled)
    }

    fun setIslandTransparencyIntensity(value: Float) {
        islandTransparencyIntensity.floatValue = value
        settings.setIslandTransparencyIntensity(value)
    }

    fun setIslandTransparency(enabled: Boolean) {
        isIslandTransparency.value = enabled
        settings.setIslandTransparencyEnabled(enabled)
        if (!enabled) setIslandNeuralExpressive(false)
    }

    fun setIslandStatusBarIgnoreNotifications(enabled: Boolean) {
        isIslandStatusBarIgnoreNotifications.value = enabled
        settings.setIslandStatusBarIgnoreNotificationsEnabled(enabled)
    }

    fun setIslandStatusBarReplicate(enabled: Boolean) {
        isIslandStatusBarReplicate.value = enabled
        settings.setIslandStatusBarReplicateEnabled(enabled)
    }

    fun setIslandStatusBarReplicateItem(item: String, shown: Boolean) {
        val items = if (shown) islandStatusBarReplicateItems.value + item else islandStatusBarReplicateItems.value - item
        islandStatusBarReplicateItems.value = items
        settings.setIslandStatusBarReplicateItems(items)
    }

    fun setIslandStatusBarReplicateOverflow(value: String) {
        islandStatusBarReplicateOverflow.value = value
        settings.setIslandStatusBarReplicateOverflow(value)
    }

    fun setIslandStatusBarReplicateMaxIcons(value: Int) {
        islandStatusBarReplicateMaxIcons.intValue = value
        settings.setIslandStatusBarReplicateMaxIcons(value)
    }

    fun setIslandStatusBarReplicateIconSize(value: Float) {
        islandStatusBarReplicateIconSize.floatValue = value
        settings.setIslandStatusBarReplicateIconSize(value)
    }

    fun setIslandStatusBarGroupApps(enabled: Boolean) {
        isIslandStatusBarGroupApps.value = enabled
        settings.setIslandStatusBarGroupAppsEnabled(enabled)
    }

    fun setIslandStatusBarChatIcons(enabled: Boolean) {
        isIslandStatusBarChatIcons.value = enabled
        settings.setIslandStatusBarChatIconsEnabled(enabled)
    }

    fun setIslandStatusBarSwitchSides(enabled: Boolean) {
        isIslandStatusBarSwitchSides.value = enabled
        settings.setIslandStatusBarSwitchSidesEnabled(enabled)
    }

    fun setIslandStatusBarSystemNotifications(enabled: Boolean) {
        isIslandStatusBarSystemNotifications.value = enabled
        settings.setIslandStatusBarSystemNotificationsEnabled(enabled)
    }

    fun setIslandStatusBarReplicatePushEnds(enabled: Boolean) {
        isIslandStatusBarReplicatePushEnds.value = enabled
        settings.setIslandStatusBarReplicatePushEndsEnabled(enabled)
    }

    fun setIslandStatusBarReplicateTimeSide(side: String) {
        islandStatusBarReplicateTimeSide.value = side
        settings.setIslandStatusBarReplicateTimeSide(side)
    }

    fun setIslandStatusBarReplicateTheme(theme: String) {
        islandStatusBarReplicateTheme.value = theme
        settings.setIslandStatusBarReplicateTheme(theme)
    }

    fun setIslandStatusBarAwareWidth(enabled: Boolean) {
        isIslandStatusBarAwareWidth.value = enabled
        settings.setIslandStatusBarAwareWidthEnabled(enabled)
    }

    fun setIslandAlwaysBond(enabled: Boolean) {
        isIslandAlwaysBond.value = enabled
        settings.setIslandAlwaysBondEnabled(enabled)
    }

    fun setIslandBondKeepGap(enabled: Boolean) {
        isIslandBondKeepGap.value = enabled
        settings.setIslandBondKeepGapEnabled(enabled)
    }

    fun setIslandBondScale(value: Float) {
        islandBondScale.floatValue = value
        settings.setIslandBondScale(value)
    }

    fun setIslandBondEdge(enabled: Boolean) {
        isIslandBondEdge.value = enabled
        settings.setIslandBondEdgeEnabled(enabled)
    }

    fun setIslandKeepInFullscreen(enabled: Boolean) {
        isIslandKeepInFullscreen.value = enabled
        settings.setIslandKeepInFullscreenEnabled(enabled)
    }

    fun setIslandDisableInteractionsInFullscreen(enabled: Boolean) {
        isIslandDisableInteractionsInFullscreen.value = enabled
        settings.setIslandDisableInteractionsInFullscreenEnabled(enabled)
    }

    fun setIslandKeepOnLandscape(enabled: Boolean) {
        isIslandKeepOnLandscape.value = enabled
        settings.setIslandKeepOnLandscapeEnabled(enabled)
    }

    fun setIslandHideOnShade(enabled: Boolean) {
        isIslandHideOnShade.value = enabled
        settings.setIslandHideOnShadeEnabled(enabled)
    }

    fun setIslandCloseBounce(enabled: Boolean) {
        isIslandCloseBounce.value = enabled
        settings.setIslandCloseBounceEnabled(enabled)
    }

    fun setIslandAnimationSpeed(value: Float) {
        islandAnimationSpeed.floatValue = value
        settings.setIslandAnimationSpeed(value)
    }

    fun setIslandFontScale(value: Float) {
        islandFontScale.floatValue = value
        settings.setIslandFontScale(value)
    }

    fun setIslandExpandedRoundness(value: Float) {
        islandExpandedRoundness.floatValue = value
        settings.setIslandExpandedRoundness(value)
    }

    fun setIslandExpandedPadding(value: Float) {
        islandExpandedPadding.floatValue = value
        settings.setIslandExpandedPadding(value)
    }

    fun setIslandExpandedOffsetY(value: Float) {
        islandExpandedOffsetY.floatValue = value
        settings.setIslandExpandedOffsetY(value)
    }

    fun setIslandExpandedTopPadding(value: Float) {
        islandExpandedTopPadding.floatValue = value
        settings.setIslandExpandedTopPadding(value)
    }

    fun setIslandExpandedBottomPadding(value: Float) {
        islandExpandedBottomPadding.floatValue = value
        settings.setIslandExpandedBottomPadding(value)
    }

    fun setIslandExpandedTimeoutMs(value: Long) {
        islandExpandedTimeoutMs.longValue = value
        settings.setIslandExpandedTimeoutMs(value)
    }

    fun setIslandTimeoutAfterMarquee(enabled: Boolean) {
        isIslandTimeoutAfterMarquee.value = enabled
        settings.setIslandTimeoutAfterMarqueeEnabled(enabled)
    }

    fun setIslandTimeoutMs(value: Long) {
        islandTimeoutMs.longValue = value
        settings.setIslandTimeoutMs(value)
    }

    fun setIslandMediaPeekSongChange(enabled: Boolean) {
        isIslandMediaPeekSongChange.value = enabled
        settings.setIslandMediaPeekSongChangeEnabled(enabled)
    }

    fun setIslandMediaKeepWhenPaused(enabled: Boolean) {
        isIslandMediaKeepWhenPaused.value = enabled
        settings.setIslandMediaKeepWhenPausedEnabled(enabled)
    }

    fun setIslandMediaPlayerStyle(style: String) {
        islandMediaPlayerStyle.value = style
        settings.setIslandMediaPlayerStyle(style)
    }

    fun setIslandMediaUseArtColor(enabled: Boolean) {
        isIslandMediaUseArtColor.value = enabled
        settings.setIslandMediaUseArtColorEnabled(enabled)
    }

    fun setIslandMediaBubble(enabled: Boolean) {
        isIslandMediaBubble.value = enabled
        settings.setIslandMediaBubbleEnabled(enabled)
    }

    fun setIslandMediaBubbleFillArt(enabled: Boolean) {
        isIslandMediaBubbleFillArt.value = enabled
        settings.setIslandMediaBubbleFillArtEnabled(enabled)
    }

    fun setIslandNotifBubble(enabled: Boolean) {
        isIslandNotifBubble.value = enabled
        settings.setIslandNotifBubbleEnabled(enabled)
    }

    fun setIslandMediaWidePill(enabled: Boolean) {
        isIslandMediaWidePill.value = enabled
        settings.setIslandMediaWidePillEnabled(enabled)
    }

    fun setIslandMediaKeepExpanded(enabled: Boolean) {
        isIslandMediaKeepExpanded.value = enabled
        settings.setIslandMediaKeepExpandedEnabled(enabled)
    }

    fun setIslandShowNotifications(enabled: Boolean) {
        isIslandShowNotifications.value = enabled
        settings.setIslandShowNotificationsEnabled(enabled)
    }

    fun setIslandNotifHub(enabled: Boolean) {
        if (enabled) settings.setIslandShowNotificationsEnabled(true)
        settings.setIslandNotifHubEnabled(enabled)
        isIslandShowNotifications.value = settings.isIslandShowNotificationsEnabled()
        syncIslandNotifHubState()
    }

    fun setIslandNotifHubIncludeSilent(enabled: Boolean) {
        isIslandNotifHubIncludeSilent.value = enabled
        settings.setIslandNotifHubIncludeSilent(enabled)
    }

    fun setIslandNotifHubOverflow(value: QueueOverflow) {
        islandNotifHubOverflow.value = value
        settings.setIslandNotifHubOverflow(value)
    }

    fun setIslandNotifHubPreferChatPictures(enabled: Boolean) {
        isIslandNotifHubPreferChatPictures.value = enabled
        settings.setIslandNotifHubPreferChatPictures(enabled)
    }

    fun setIslandNotifHubGroupByApps(enabled: Boolean) {
        isIslandNotifHubGroupByApps.value = enabled
        settings.setIslandNotifHubGroupByApps(enabled)
    }

    fun setIslandNotifSummaries(enabled: Boolean) {
        isIslandNotifSummaries.value = enabled
        settings.setIslandNotifSummariesEnabled(enabled)
    }

    fun setIslandNotifTapToExpand(enabled: Boolean) {
        isIslandNotifTapToExpand.value = enabled
        settings.setIslandNotifTapToExpandEnabled(enabled)
    }

    fun setIslandNotifDismissalUndo(enabled: Boolean) {
        isIslandNotifDismissalUndo.value = enabled
        settings.setIslandNotifDismissalUndoEnabled(enabled)
    }

    fun setIslandNotifDismissElasticity(value: Float) {
        islandNotifDismissElasticity.floatValue = value
        settings.setIslandNotifDismissElasticity(value)
    }

    fun setIslandNotifPreviewLines(lines: Int) {
        islandNotifPreviewLines.intValue = lines
        settings.setIslandNotifPreviewLines(lines)
    }

    fun setIslandNotifForceDismissOnOpen(enabled: Boolean) {
        isIslandNotifForceDismissOnOpen.value = enabled
        settings.setIslandNotifForceDismissOnOpen(enabled)
    }

    fun setIslandNotifHubOrder(value: String) {
        islandNotifHubOrder.value = value
        settings.setIslandNotifHubOrder(value)
    }

    fun setIslandNotifHubIcons(value: Int) {
        islandNotifHubIcons.intValue = value
        settings.setIslandNotifHubIcons(value)
    }

    private fun syncIslandNotifHubState() {
        isIslandNotifHub.value = settings.isIslandNotifHubEnabled()
        isIslandNotifQueue.value = settings.isIslandNotifQueueEnabled()
        isIslandCatchUpEnabled.value = settings.isIslandCatchUpEnabled()
        islandCatchUpTimeoutMs.longValue = settings.getIslandCatchUpStoredMs()
    }

    fun setIslandMoveLiveActivities(enabled: Boolean) {
        isIslandSecondaryBubbleSplit.value = enabled
        settings.setIslandSecondaryBubbleSplitEnabled(enabled)
        setIslandExpandedBubbles(enabled)
    }

    fun setIslandLiveOrder(order: String) {
        islandLiveOrder.value = order
        settings.setIslandLiveOrder(order)
    }

    fun setIslandSecondaryBubbleSide(side: String) {
        islandSecondaryBubbleSide.value = side
        settings.setIslandSecondaryBubbleSide(side)
    }

    fun setIslandNotifQueue(enabled: Boolean) {
        isIslandNotifQueue.value = enabled
        settings.setIslandNotifQueueEnabled(enabled)
    }

    fun setIslandNotifSkipSilent(enabled: Boolean) {
        isIslandNotifSkipSilent.value = enabled
        settings.setIslandNotifSkipSilentEnabled(enabled)
    }

    fun setIslandNotifShowTime(enabled: Boolean) {
        isIslandNotifShowTime.value = enabled
        settings.setIslandNotifShowTimeEnabled(enabled)
    }

    fun setIslandNotifFollowDnd(enabled: Boolean) {
        isIslandNotifFollowDnd.value = enabled
        settings.setIslandNotifFollowDndEnabled(enabled)
    }

    fun setIslandNotifFilterApps(enabled: Boolean) {
        isIslandNotifFilterApps.value = enabled
        settings.setIslandNotifFilterAppsEnabled(enabled)
    }

    fun loadIslandNotifSkipChatPictureApps(): List<AppSelection> = settings.loadIslandNotifSkipChatPictureApps()

    fun saveIslandNotifSkipChatPictureApps(apps: List<AppSelection>) {
        settings.saveIslandNotifSkipChatPictureApps(apps)
    }

    fun updateIslandNotifSkipChatPictureApp(packageName: String, enabled: Boolean) {
        settings.updateIslandNotifSkipChatPictureAppSelection(packageName, enabled)
    }

    fun loadIslandNotifExpandApps(): List<AppSelection> = settings.loadIslandNotifExpandApps()

    fun saveIslandNotifExpandApps(apps: List<AppSelection>) {
        settings.saveIslandNotifExpandApps(apps)
    }

    fun updateIslandNotifExpandApp(packageName: String, enabled: Boolean) {
        settings.updateIslandNotifExpandAppSelection(packageName, enabled)
    }

    fun loadIslandNotifFilterApps(): List<AppSelection> = settings.loadIslandNotifFilterApps()

    fun saveIslandNotifFilterApps(apps: List<AppSelection>) {
        settings.saveIslandNotifFilterApps(apps)
    }

    fun updateIslandNotifFilterApp(packageName: String, enabled: Boolean) {
        settings.updateIslandNotifFilterAppSelection(packageName, enabled)
    }

    fun setIslandNotifFilterMode(mode: String) {
        islandNotifFilterMode.value = mode
        settings.setIslandNotifFilterMode(mode)
    }

    fun loadIslandNotifFilterCategories(): Map<String, Map<String, Boolean>> = settings.getIslandNotifFilterCategories()

    fun saveIslandNotifFilterCategories(categories: Map<String, Map<String, Boolean>>) = settings.setIslandNotifFilterCategories(categories)

    fun loadNotificationCategories(context: Context, packageNames: List<String>): Map<String, List<NotificationCategory>> {
        val listed = IslandNotificationListener.instance?.categoriesOf(packageNames).orEmpty()
        return packageNames.associateWith { name ->
            (listed[name].orEmpty() + NotificationCategoryStore.of(context, name)).distinctBy { it.id }.sortedBy { it.name.lowercase() }
        }.filterValues { it.isNotEmpty() }
    }

    fun setIslandTapToOpenExpanded(enabled: Boolean) {
        isIslandTapToOpenExpanded.value = enabled
        settings.setIslandTapToOpenExpandedEnabled(enabled)
    }

    fun setIslandInlinePeek(enabled: Boolean) {
        isIslandInlinePeek.value = enabled
        settings.setIslandInlinePeekEnabled(enabled)
    }

    fun setIslandNotifPeekStyle(style: String) {
        islandNotifPeekStyle.value = style
        settings.setIslandNotifPeekStyle(style)
    }

    fun setIslandCatchUpEnabled(enabled: Boolean) {
        isIslandCatchUpEnabled.value = enabled
        settings.setIslandCatchUpEnabled(enabled)
    }

    fun setIslandCatchUpTimeoutMs(value: Long) {
        islandCatchUpTimeoutMs.longValue = value
        settings.setIslandCatchUpTimeoutMs(value)
    }

    fun setIslandOtpEnabled(enabled: Boolean) {
        isIslandOtpEnabled.value = enabled
        settings.setIslandOtpEnabled(enabled)
    }

    fun setIslandOtpTimeoutMs(value: Long) {
        islandOtpTimeoutMs.longValue = value
        settings.setIslandOtpTimeoutMs(value)
    }

    fun setIslandShowGlow(enabled: Boolean) {
        isIslandShowGlow.value = enabled
        settings.setIslandShowGlowEnabled(enabled)
    }

    fun setIslandGlowIntensity(value: Float) {
        islandGlowIntensity.floatValue = value
        settings.setIslandGlowIntensity(value)
    }

    fun setIslandGlowSize(value: Float) {
        islandGlowSize.floatValue = value
        settings.setIslandGlowSize(value)
    }

    fun setIslandGlowDynamic(enabled: Boolean) {
        isIslandGlowDynamic.value = enabled
        settings.setIslandGlowDynamicEnabled(enabled)
    }

    fun setIslandGlowColor(colorHex: String) {
        islandGlowColor.value = colorHex
        settings.setIslandGlowColor(colorHex)
    }

    fun setIslandNotifThemedBubble(enabled: Boolean) {
        isIslandNotifThemedBubble.value = enabled
        settings.setIslandNotifThemedBubbleEnabled(enabled)
    }

    fun setIslandBorderOutline(enabled: Boolean) {
        isIslandBorderOutline.value = enabled
        settings.setIslandBorderOutlineEnabled(enabled)
    }

    fun setIslandBorderOutlineColor(colorHex: String) {
        islandBorderOutlineColor.value = colorHex
        settings.setIslandBorderOutlineColor(colorHex)
    }

    fun setIslandBorderOutlineDynamic(enabled: Boolean) {
        isIslandBorderOutlineDynamic.value = enabled
        settings.setIslandBorderOutlineDynamicEnabled(enabled)
    }

    fun setIslandBorderOutlineThickness(value: Float) {
        islandBorderOutlineThickness.floatValue = value
        settings.setIslandBorderOutlineThickness(value)
    }

    fun setIslandBorderOutlineHiddenWhenExpanded(hidden: Boolean) {
        isIslandBorderOutlineHiddenWhenExpanded.value = hidden
        settings.setIslandBorderOutlineHiddenWhenExpanded(hidden)
    }

    fun setIslandShadow(enabled: Boolean) {
        isIslandShadow.value = enabled
        settings.setIslandShadowEnabled(enabled)
    }

    fun setIslandShadowBlur(value: Float) {
        islandShadowBlur.floatValue = value
        settings.setIslandShadowBlur(value)
    }

    fun setIslandShadowSpread(value: Float) {
        islandShadowSpread.floatValue = value
        settings.setIslandShadowSpread(value)
    }

    fun setIslandShadowOffsetY(value: Float) {
        islandShadowOffsetY.floatValue = value
        settings.setIslandShadowOffsetY(value)
    }

    fun setIslandShadowOpacity(value: Float) {
        islandShadowOpacity.floatValue = value
        settings.setIslandShadowOpacity(value)
    }

    fun setIslandShadowWhen(value: String) {
        islandShadowWhen.value = value
        settings.setIslandShadowWhen(value)
    }

    fun setIslandShadowInvertDark(enabled: Boolean) {
        isIslandShadowInvertDark.value = enabled
        settings.setIslandShadowInvertDarkEnabled(enabled)
    }

    fun setIslandShadowDynamic(enabled: Boolean) {
        isIslandShadowDynamic.value = enabled
        settings.setIslandShadowDynamicEnabled(enabled)
    }

    fun setIslandPulseShadow(enabled: Boolean) {
        isIslandPulseShadow.value = enabled
        settings.setIslandPulseShadowEnabled(enabled)
    }

    fun setIslandPulseShadowBlur(value: Float) {
        islandPulseShadowBlur.floatValue = value
        settings.setIslandPulseShadowBlur(value)
    }

    fun setIslandPulseShadowOffsetY(value: Float) {
        islandPulseShadowOffsetY.floatValue = value
        settings.setIslandPulseShadowOffsetY(value)
    }

    fun setIslandPulseShadowOpacity(value: Float) {
        islandPulseShadowOpacity.floatValue = value
        settings.setIslandPulseShadowOpacity(value)
    }

    fun setIslandPulseShadowSpread(value: Float) {
        islandPulseShadowSpread.floatValue = value
        settings.setIslandPulseShadowSpread(value)
    }

    fun setIslandPulseShadowDurationMs(value: Float) {
        islandPulseShadowDurationMs.floatValue = value
        settings.setIslandPulseShadowDurationMs(value)
    }

    fun setIslandShowMedia(enabled: Boolean) {
        isIslandShowMedia.value = enabled
        settings.setIslandShowMediaEnabled(enabled)
    }

    fun setIslandShowCalendar(enabled: Boolean) {
        isIslandShowCalendar.value = enabled
        settings.setIslandShowCalendarEnabled(enabled)
    }

    fun setIslandShowFlashlight(enabled: Boolean) {
        isIslandShowFlashlight.value = enabled
        settings.setIslandShowFlashlightEnabled(enabled)
    }

    fun setIslandShowTimeBattery(enabled: Boolean) {
        isIslandShowTimeBattery.value = enabled
        settings.setIslandShowTimeBatteryEnabled(enabled)
    }

    fun setIslandBatteryStyle(value: String) {
        islandBatteryStyle.value = value
        settings.setIslandBatteryStyle(value)
    }

    fun setIslandDevicesBatteryStyle(value: String) {
        islandDevicesBatteryStyle.value = value
        settings.setIslandDevicesBatteryStyle(value)
    }

    fun setIslandShowBattery(enabled: Boolean) {
        isIslandShowBattery.value = enabled
        settings.setIslandShowBatteryEnabled(enabled)
    }

    fun setIslandBatteryPeekAlerts(enabled: Boolean) {
        isIslandBatteryPeekAlerts.value = enabled
        settings.setIslandBatteryPeekAlertsEnabled(enabled)
    }

    fun setIslandBatteryChargingStyle(style: String) {
        islandBatteryChargingStyle.value = style
        settings.setIslandBatteryChargingStyle(style)
    }

    fun setIslandBatteryPercentageEnabled(enabled: Boolean) {
        isIslandBatteryPercentageEnabled.value = enabled
        settings.setIslandBatteryPercentageEnabled(enabled)
    }

    fun setIslandDevicesBatteryOnlyLow(enabled: Boolean) {
        isIslandDevicesBatteryOnlyLow.value = enabled
        settings.setIslandDevicesBatteryOnlyLowEnabled(enabled)
    }

    fun setIslandBatteryOnlyLow(enabled: Boolean) {
        isIslandBatteryOnlyLow.value = enabled
        settings.setIslandBatteryOnlyLowEnabled(enabled)
    }

    fun setIslandBatteryIconConditional(enabled: Boolean) {
        isIslandBatteryIconConditional.value = enabled
        settings.setIslandBatteryIconConditional(enabled)
    }

    fun setIslandBatteryEssentialsPage(enabled: Boolean) {
        isIslandBatteryEssentialsPage.value = enabled
        settings.setIslandBatteryEssentialsPageEnabled(enabled)
    }

    fun setIslandBatteryChargingTheme(enabled: Boolean) {
        isIslandBatteryChargingTheme.value = enabled
        settings.setIslandBatteryChargingThemeEnabled(enabled)
    }

    fun setIslandBatteryStatusIcon(enabled: Boolean) {
        isIslandBatteryStatusIcon.value = enabled
        settings.setIslandBatteryStatusIconEnabled(enabled)
    }

    fun setIslandBatteryPercentageConditional(enabled: Boolean) {
        isIslandBatteryPercentageConditional.value = enabled
        settings.setIslandBatteryPercentageConditional(enabled)
    }

    fun setIslandSlideMode(mode: String) {
        islandSlideMode.value = mode
        settings.setIslandSlideMode(mode)
    }

    fun setIslandLikeWhilePlayingEnabled(enabled: Boolean) {
        isIslandLikeWhilePlaying.value = enabled
        settings.setIslandLikeWhilePlayingEnabled(enabled)
    }

    fun setIslandSlideTrackEnabled(enabled: Boolean) {
        isIslandSlideTrack.value = enabled
        settings.setIslandSlideTrackEnabled(enabled)
    }

    fun setIslandSlideInvertDirection(enabled: Boolean) {
        isIslandSlideInvertDirection.value = enabled
        settings.setIslandSlideInvertDirection(enabled)
    }

    fun loadIslandMediaApps(context: Context): List<AppSelection> = settings.loadIslandMediaExcludedApps()

    fun saveIslandMediaApps(context: Context, apps: List<AppSelection>) {
        settings.saveIslandMediaExcludedApps(apps)
    }

    fun updateIslandMediaAppEnabled(context: Context, packageName: String, enabled: Boolean) {
        settings.updateIslandMediaExcludedAppSelection(packageName, enabled)
    }

    fun setStatusGlanceCalendarTimeframe(timeframe: String) {
        statusGlanceCalendarTimeframe.value = timeframe
        settings.setStatusGlanceCalendarTimeframe(timeframe)
    }

    fun setStatusGlanceCalendarShowAllDay(enabled: Boolean) {
        statusGlanceCalendarShowAllDay.value = enabled
        settings.setStatusGlanceCalendarShowAllDayEnabled(enabled)
    }

    fun fetchStatusGlanceCalendars(context: Context) {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val savedSelected = settings.getStatusGlanceCalendarSelectedCalendars()
            withContext(Dispatchers.Main) {
                statusGlanceSelectedCalendarIds.value = savedSelected
            }

            val calendars =
                CalendarRepository.queryCalendars(context).map { calendar ->
                    val id = calendar.id
                    CalendarAccount(
                        id,
                        calendar.name.ifBlank { context.getString(R.string.calendar_unnamed) },
                        calendar.accountName.ifBlank { context.getString(R.string.calendar_local) },
                        savedSelected.isEmpty() || savedSelected.contains(id.toString()),
                    )
                }

            withContext(Dispatchers.Main) {
                statusGlanceAvailableCalendars.clear()
                statusGlanceAvailableCalendars.addAll(calendars)
            }
        }
    }

    fun toggleStatusGlanceCalendarSelection(calendarId: Long) {
        val currentIds = statusGlanceSelectedCalendarIds.value.ifEmpty {
            statusGlanceAvailableCalendars.map { it.id.toString() }.toSet()
        }.toMutableSet()
        val idString = calendarId.toString()
        if (currentIds.contains(idString)) {
            currentIds.remove(idString)
        } else {
            currentIds.add(idString)
        }
        statusGlanceSelectedCalendarIds.value = currentIds
        settings.saveStatusGlanceCalendarSelectedCalendars(currentIds)

        val index = statusGlanceAvailableCalendars.indexOfFirst { it.id == calendarId }
        if (index != -1) {
            statusGlanceAvailableCalendars[index] =
                statusGlanceAvailableCalendars[index].copy(isSelected = currentIds.contains(idString))
        }
    }
}
