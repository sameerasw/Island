package com.sameerasw.island.ui.features.display

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.IslandPriorityEntries
import com.sameerasw.island.remote.ProviderDiscovery
import com.sameerasw.island.remote.ProviderPriorities
import com.sameerasw.island.remote.ProviderTrustStore
import com.sameerasw.island.state.IslandItemsState
import com.sameerasw.island.state.IslandPresence
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalIconToggleStatus
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandAlarmOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandAppOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandBatteryOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandCallOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandDevicesBatteryBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandEntryOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandLiveUpdatesOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandNavigationOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandSignalOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandSoundModeOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandStarlinkOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandTimeOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandTimerOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.StatusGlanceCalendarOptionsBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import sh.calvin.reorderable.ReorderableColumn

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandPluginsUI(
    viewModel: IslandViewModel,
    onOpenPage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var pendingPermission by remember { mutableStateOf<PendingPermission?>(null) }

    val prioritySettings = remember { IslandSettings(context) }
    var reorderMode by remember { mutableStateOf(false) }
    var savedRaw by remember { mutableStateOf(prioritySettings.getIslandPriorityOrder().orEmpty()) }
    var providerVersion by remember { mutableIntStateOf(0) }
    var providerOptionsFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    val providerEntries = remember(providerVersion) { ProviderPriorities.entries(context, prioritySettings) }
    val savedOrder = remember(savedRaw, providerEntries) {
        IslandPriorityEntries.normalize(savedRaw, providerEntries) - missingEntries
    }
    var entryOptionsFor by remember { mutableStateOf<String?>(null) }
    var workingOrder by remember { mutableStateOf(savedOrder) }
    var savedHidden by remember { mutableStateOf(prioritySettings.getIslandHiddenEntries()) }
    val setEntryEnabled: (String, Boolean) -> Unit = { id, enabled ->
        when (id) {
            "calls" -> viewModel.setIslandShowCalls(enabled)
            "live_updates" -> viewModel.setIslandNotifKeepProgress(enabled)
            "notifications" -> viewModel.setIslandShowNotifications(enabled)
            "time" -> viewModel.setIslandShowTimeBattery(enabled)
            "battery" -> viewModel.setIslandShowBattery(enabled)
            "flashlight" -> viewModel.setIslandShowFlashlight(enabled)
            "timer" -> viewModel.setIslandShowTimers(enabled)
            "media" -> viewModel.setIslandShowMedia(enabled)
            "calendar" -> viewModel.setIslandShowCalendar(enabled)
            "sound_mode" -> viewModel.setIslandShowSoundMode(enabled)
            "network" -> viewModel.setIslandShowNetwork(enabled)
            "alarm" -> viewModel.setIslandShowAlarm(enabled)
            "navigation" -> viewModel.setIslandShowNavigation(enabled)
            "hotspot" -> viewModel.setIslandShowHotspot(enabled)
            "device_state" -> viewModel.setIslandShowDeviceState(enabled)
            "starlink" -> viewModel.setIslandShowStarlink(enabled)
            "devices" -> viewModel.setIslandShowDevices(enabled)
            in extraEntries -> {
                prioritySettings.putBoolean(extraEntries.getValue(id).settingKey, enabled)
                providerVersion++
            }
            else -> if (IslandPriorityEntries.isProvider(id)) {
                ProviderTrustStore(prioritySettings).setHiddenFromIsland(IslandPriorityEntries.providerPackage(id), !enabled)
                providerVersion++
            }
        }
    }
    val replicatedItems = viewModel.islandStatusBarReplicateItems.value.takeIf { viewModel.isIslandStatusBarReplicate.value }.orEmpty()
    val timeReplicated = IslandSettings.ISLAND_STATUSBAR_ITEM_TIME in replicatedItems
    val batteryReplicated = IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY in replicatedItems
    val lockedMessage = stringResource(R.string.island_replicate_locked_toast)
    val showLockedToast: () -> Unit = { Toast.makeText(context, lockedMessage, Toast.LENGTH_SHORT).show() }
    val requestFor: (String, IslandPermission) -> Unit = { id, permission ->
        pendingPermission = PendingPermission(listOf(permission)) {
            setEntryEnabled(id, false)
            setEntryEnabled(id, true)
        }
    }
    var showCalendarOptionsSheet by remember { mutableStateOf(false) }
    var showSoundModeOptionsSheet by remember { mutableStateOf(false) }
    var showLiveUpdatesOptionsSheet by remember { mutableStateOf(false) }
    var showDevicesBatterySheet by remember { mutableStateOf(false) }
    var showTimeOptionsSheet by remember { mutableStateOf(false) }
    var showStarlinkOptionsSheet by remember { mutableStateOf(false) }
    var showBatteryOptionsSheet by remember { mutableStateOf(false) }
    var showTimerOptionsSheet by remember { mutableStateOf(false) }
    var showCallOptionsSheet by remember { mutableStateOf(false) }
    var showSignalOptionsSheet by remember { mutableStateOf(false) }
    var showAlarmOptionsSheet by remember { mutableStateOf(false) }
    var showNavigationOptionsSheet by remember { mutableStateOf(false) }

    pendingPermission?.let { pending ->
        PermissionsBottomSheet(
            permissions = pending.permissions,
            onGranted = pending.onGranted,
            onDismissRequest = {
                pendingPermission = null
                viewModel.refreshPermissions()
            },
        )
    }

    CompositionLocalProvider(LocalPastelIcons provides true) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                IconToggleItem(
                    iconRes = R.drawable.ic_island_24,
                    title = stringResource(R.string.island_title),
                    modifier = Modifier.link("enable"),
                    isChecked = viewModel.isIslandEnabled.value && viewModel.has(IslandPermission.ACCESSIBILITY),
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        if (checked) {
                            if (viewModel.has(IslandPermission.ACCESSIBILITY)) {
                                viewModel.enableIsland()
                            } else {
                                pendingPermission = PendingPermission(listOf(IslandPermission.ACCESSIBILITY), viewModel::enableIsland)
                            }
                        } else {
                            viewModel.setIslandEnabled(false)
                        }
                    },
                )
            }

            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_grid_view_24,
                    title = stringResource(R.string.island_brief_title),
                    modifier = Modifier.link("brief"),
                    isChecked = viewModel.isIslandBriefEnabled.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBriefEnabled(checked)
                    },
                    onSettingsClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        onOpenPage(ISLAND_BRIEF_FEATURE_ID)
                    },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .link("max_items")
                        .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
                        .padding(top = 12.dp),
                ) {
                    TranslatableText(
                        stringResId = R.string.island_max_items_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SegmentedPicker(
                        items = listOf(1, 2, 3, 4, 5, 6),
                        selectedItem = viewModel.islandMaxItems.value,
                        onItemSelected = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandMaxItems(it)
                        },
                        labelProvider = { it.toString() },
                        title = R.string.island_max_items_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            TranslatableText(
                stringResId = R.string.duo_section_what_to_show,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )

            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                val renderEntryBody: @Composable (String, (@Composable () -> Unit)?) -> Unit = { entryId, handle ->
                    val link = if (handle == null) Modifier.link(IslandPriorityEntries.providerPackage(entryId)) else Modifier
                    when (entryId) {
                        "calls" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_call_24,
                            title = stringResource(R.string.island_show_calls_title),
                            isChecked = viewModel.isIslandShowCalls.value && viewModel.has(IslandPermission.NOTIFICATIONS),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.NOTIFICATIONS)) {
                                    requestFor("calls", IslandPermission.NOTIFICATIONS)
                                } else {
                                    viewModel.setIslandShowCalls(checked)
                                }
                            },
                            onSettingsClick = { showCallOptionsSheet = true },
                        )
                        "live_updates" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_downloading_24,
                            title = stringResource(R.string.island_live_updates_title),
                            isChecked = viewModel.isIslandNotifKeepProgress.value && viewModel.has(IslandPermission.NOTIFICATIONS),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.NOTIFICATIONS)) {
                                    requestFor("live_updates", IslandPermission.NOTIFICATIONS)
                                } else {
                                    viewModel.setIslandNotifKeepProgress(checked)
                                }
                            },
                            onSettingsClick = { showLiveUpdatesOptionsSheet = true },
                        )
                        "notifications" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_notifications_unread_24,
                            title = stringResource(R.string.island_section_notifications),
                            isChecked = viewModel.isIslandShowNotifications.value && viewModel.has(IslandPermission.NOTIFICATIONS),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.NOTIFICATIONS)) {
                                    requestFor("notifications", IslandPermission.NOTIFICATIONS)
                                } else {
                                    viewModel.setIslandShowNotifications(checked)
                                }
                            },
                            onSettingsClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onOpenPage(ISLAND_NOTIFICATIONS_FEATURE_ID)
                            },
                        )
                        "time" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_schedule_24,
                            title = stringResource(R.string.island_show_time_title),
                            isChecked = timeReplicated || viewModel.isIslandShowTimeBattery.value,
                            locked = timeReplicated,
                            onDisabledClick = showLockedToast,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowTimeBattery(checked)
                            },
                            onSettingsClick = { showTimeOptionsSheet = true },
                        )
                        "battery" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_battery_android_0_24,
                            title = stringResource(R.string.island_show_battery_title),
                            usesEssentials = true,
                            isChecked = batteryReplicated || viewModel.isIslandShowBattery.value,
                            locked = batteryReplicated,
                            onDisabledClick = showLockedToast,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowBattery(checked)
                            },
                            onSettingsClick = { showBatteryOptionsSheet = true },
                        )
                        "flashlight" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_flashlight_on_24,
                            title = stringResource(R.string.feat_flashlight_title),
                            isChecked = viewModel.isIslandShowFlashlight.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowFlashlight(checked)
                            },
                            onSettingsClick = { entryOptionsFor = "flashlight" },
                        )
                        "timer" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_timer_24,
                            title = stringResource(R.string.island_show_timers_title),
                            isChecked = viewModel.isIslandShowTimers.value && viewModel.has(IslandPermission.NOTIFICATIONS),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.NOTIFICATIONS)) {
                                    requestFor("timer", IslandPermission.NOTIFICATIONS)
                                } else {
                                    viewModel.setIslandShowTimers(checked)
                                }
                            },
                            onSettingsClick = { showTimerOptionsSheet = true },
                        )
                        "media" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_motion_play_24,
                            title = stringResource(R.string.duo_show_media_title),
                            isChecked = viewModel.isIslandShowMedia.value && viewModel.has(IslandPermission.NOTIFICATIONS),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.NOTIFICATIONS)) {
                                    requestFor("media", IslandPermission.NOTIFICATIONS)
                                } else {
                                    viewModel.setIslandShowMedia(checked)
                                }
                            },
                            onSettingsClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onOpenPage(ISLAND_MEDIA_FEATURE_ID)
                            },
                        )
                        "calendar" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_calendar_today_24,
                            title = stringResource(R.string.status_glance_show_calendar_title),
                            isChecked = viewModel.isIslandShowCalendar.value && viewModel.has(IslandPermission.CALENDAR),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.CALENDAR)) {
                                    requestFor("calendar", IslandPermission.CALENDAR)
                                } else {
                                    viewModel.setIslandShowCalendar(checked)
                                }
                            },
                            onSettingsClick = { showCalendarOptionsSheet = true },
                        )
                        "sound_mode" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_volume_up_24,
                            title = stringResource(R.string.island_show_sound_mode_title),
                            usesEssentials = true,
                            isChecked = viewModel.isIslandShowSoundMode.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowSoundMode(checked)
                            },
                            onSettingsClick = { showSoundModeOptionsSheet = true },
                        )
                        "network" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_android_wifi_3_bar_24,
                            title = stringResource(R.string.island_show_network_title),
                            isChecked = viewModel.isIslandShowNetwork.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowNetwork(checked)
                            },
                            onSettingsClick = { showSignalOptionsSheet = true },
                        )
                        "alarm" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_alarm_24,
                            title = stringResource(R.string.island_show_alarm_title),
                            isChecked = viewModel.isIslandShowAlarm.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowAlarm(checked)
                            },
                            onSettingsClick = { showAlarmOptionsSheet = true },
                        )
                        "navigation" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.round_navigation_24,
                            title = stringResource(R.string.island_show_navigation_title),
                            isChecked = viewModel.isIslandShowNavigation.value && viewModel.has(IslandPermission.NOTIFICATIONS),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.NOTIFICATIONS)) {
                                    requestFor("navigation", IslandPermission.NOTIFICATIONS)
                                } else {
                                    viewModel.setIslandShowNavigation(checked)
                                }
                            },
                            onSettingsClick = { showNavigationOptionsSheet = true },
                        )
                        "hotspot" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_wifi_tethering_24,
                            title = stringResource(R.string.island_show_hotspot_title),
                            usesEssentials = true,
                            isChecked = viewModel.isIslandShowHotspot.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowHotspot(checked)
                            },
                            onSettingsClick = { entryOptionsFor = "hotspot" },
                        )
                        "starlink" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.ic_starlink_24,
                            title = stringResource(R.string.island_show_starlink_title),
                            isChecked = viewModel.isIslandShowStarlink.value && viewModel.has(IslandPermission.LOCAL_NETWORK),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.LOCAL_NETWORK)) {
                                    requestFor("starlink", IslandPermission.LOCAL_NETWORK)
                                } else {
                                    viewModel.setIslandShowStarlink(checked)
                                }
                            },
                            onSettingsClick = { showStarlinkOptionsSheet = true },
                        )
                        "device_state" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_lock_24,
                            title = stringResource(R.string.island_show_device_state_title),
                            isChecked = viewModel.isIslandShowDeviceState.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandShowDeviceState(checked)
                            },
                            onSettingsClick = { entryOptionsFor = "device_state" },
                        )
                        "devices" -> IconToggleItem(
                            dragHandle = handle,
                            modifier = link,
                            iconRes = R.drawable.rounded_bluetooth_24,
                            title = stringResource(R.string.island_show_devices_title),
                            usesEssentials = true,
                            isChecked = viewModel.isIslandShowDevices.value && viewModel.has(IslandPermission.BLUETOOTH),
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                if (checked && !viewModel.has(IslandPermission.BLUETOOTH)) {
                                    requestFor("devices", IslandPermission.BLUETOOTH)
                                } else {
                                    viewModel.setIslandShowDevices(checked)
                                }
                            },
                            onSettingsClick = { showDevicesBatterySheet = true },
                        )
                        in extraEntries -> {
                            val entry = extraEntries.getValue(entryId)
                            IconToggleItem(
                                dragHandle = handle,
                                modifier = link,
                                iconRes = entry.icon,
                                title = stringResource(entry.title),
                                isChecked = remember(providerVersion) { prioritySettings.getBoolean(entry.settingKey, true) },
                                onCheckedChange = { checked ->
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    setEntryEnabled(entryId, checked)
                                },
                                onSettingsClick = { entryOptionsFor = entryId },
                            )
                        }
                        else -> if (IslandPriorityEntries.isProvider(entryId)) {
                            val packageName = IslandPriorityEntries.providerPackage(entryId)
                            val provider = remember(packageName, providerVersion) { ProviderDiscovery.find(context, packageName) }
                            if (provider != null) {
                                IconToggleItem(
                                    dragHandle = handle,
                                    modifier = link,
                                    leadingIcon = ProviderAppIcon(provider.packageName),
                                    title = provider.label,
                                    isChecked = !ProviderTrustStore(prioritySettings).isHiddenFromIsland(packageName),
                                    onCheckedChange = { checked ->
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        ProviderTrustStore(prioritySettings).setHiddenFromIsland(packageName, !checked)
                                        providerVersion++
                                    },
                                    onSettingsClick = { providerOptionsFor = provider.packageName to provider.label },
                                )
                            }
                        }
                    }
                }
                val presenceMap by IslandItemsState.presence.collectAsState()
                val renderEntry: @Composable (String, (@Composable () -> Unit)?) -> Unit = { entryId, handle ->
                    val groups = if (entryId == "calls") setOf("call") else IslandPriorityEntries.entries(providerEntries).firstOrNull { it.id == entryId }?.pluginIds.orEmpty()
                    val presence = groups.mapNotNull { presenceMap[it] }.let { found ->
                        found.firstOrNull { it == IslandPresence.Shown } ?: found.firstOrNull()
                    }
                    Box(modifier = Modifier) {
                        CompositionLocalProvider(LocalIconToggleStatus provides { IslandPresenceDot(presence) }) { renderEntryBody(entryId, handle) }
                    }
                }
                renderEntry("calls", null)
                ReorderableColumn(
                    list = if (reorderMode) workingOrder else savedOrder.filter { it !in savedHidden },
                    onSettle = { from, to -> workingOrder = workingOrder.toMutableList().apply { add(to, removeAt(from)) } },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    onMove = { HapticUtil.performVirtualKeyHaptic(view) },
                ) { index, entryId, _ ->
                    key(entryId) {
                        ReorderableItem {
                            if (entryId == IslandPriorityEntries.HIDE_LINE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    HorizontalDivider(modifier = Modifier.weight(1f))
                                    TranslatableText(
                                        text = stringResource(R.string.island_reorder_hide_line),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalDivider(modifier = Modifier.weight(1f))
                                }
                                return@ReorderableItem
                            }
                            val belowLine = reorderMode && index > workingOrder.indexOf(IslandPriorityEntries.HIDE_LINE)
                            Box(modifier = Modifier.alpha(if (belowLine) 0.45f else 1f)) {
                            renderEntry(
                                entryId,
                                if (reorderMode) {
                                    {
                                        IconButton(
                                            modifier = Modifier.draggableHandle(),
                                            onClick = {},
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.rounded_drag_handle_24),
                                                contentDescription = stringResource(R.string.content_desc_drag_reorder),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                            }
                        }
                    }
                }
            }

            IslandPriorityActions(
                editing = reorderMode,
                onStart = {
                    workingOrder = savedOrder.filter { it !in savedHidden } +
                        IslandPriorityEntries.HIDE_LINE +
                        savedOrder.filter { it in savedHidden }
                    reorderMode = true
                },
                onSave = {
                    val lineIndex = workingOrder.indexOf(IslandPriorityEntries.HIDE_LINE)
                    val order = workingOrder - IslandPriorityEntries.HIDE_LINE
                    val hidden = workingOrder.drop(lineIndex + 1).toSet()
                    (hidden - savedHidden).forEach { setEntryEnabled(it, false) }
                    (savedHidden - hidden).forEach { setEntryEnabled(it, true) }
                    prioritySettings.setIslandHiddenEntries(hidden)
                    prioritySettings.setIslandPriorityOrder(order.takeIf { it != IslandPriorityEntries.defaultOrder(providerEntries) - missingEntries })
                    savedRaw = order
                    savedHidden = hidden
                    reorderMode = false
                },
                onReset = {
                    val default = IslandPriorityEntries.defaultOrder(providerEntries) - missingEntries
                    val hidden = IslandSettings.DEFAULT_ISLAND_HIDDEN_ENTRIES
                    workingOrder = default.filter { it !in hidden } + IslandPriorityEntries.HIDE_LINE + default.filter { it in hidden }
                },
            )

            IslandProvidersSection(onChanged = { providerVersion++ })
        }
    }

    if (showLiveUpdatesOptionsSheet) {
        IslandLiveUpdatesOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showLiveUpdatesOptionsSheet = false },
        )
    }

    if (showSoundModeOptionsSheet) {
        IslandSoundModeOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showSoundModeOptionsSheet = false },
        )
    }

    if (showNavigationOptionsSheet) {
        IslandNavigationOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showNavigationOptionsSheet = false },
        )
    }

    if (showAlarmOptionsSheet) {
        IslandAlarmOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showAlarmOptionsSheet = false },
        )
    }

    if (showSignalOptionsSheet) {
        IslandSignalOptionsBottomSheet(onDismissRequest = { showSignalOptionsSheet = false })
    }

    providerOptionsFor?.let { (packageName, label) ->
        IslandAppOptionsBottomSheet(packageName = packageName, label = label, onDismissRequest = { providerOptionsFor = null })
    }

    entryOptionsFor?.let { entryId ->
        IslandEntryOptionsBottomSheet(entryId = entryId, onDismissRequest = { entryOptionsFor = null })
    }

    if (showCallOptionsSheet) {
        IslandCallOptionsBottomSheet(onDismissRequest = { showCallOptionsSheet = false })
    }

    if (showTimerOptionsSheet) {
        IslandTimerOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showTimerOptionsSheet = false },
        )
    }

    if (showStarlinkOptionsSheet) {
        IslandStarlinkOptionsBottomSheet(
            onDismissRequest = { showStarlinkOptionsSheet = false },
        )
    }

    if (showTimeOptionsSheet) {
        IslandTimeOptionsBottomSheet(
            onDismissRequest = { showTimeOptionsSheet = false },
        )
    }

    if (showBatteryOptionsSheet) {
        IslandBatteryOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showBatteryOptionsSheet = false },
        )
    }

    if (showDevicesBatterySheet) {
        IslandDevicesBatteryBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showDevicesBatterySheet = false },
        )
    }

    if (showCalendarOptionsSheet) {
        StatusGlanceCalendarOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showCalendarOptionsSheet = false },
            allowIconEdit = true,
        )
    }
}

@Composable
private fun IslandPresenceDot(presence: IslandPresence?) {
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.size(10.dp), contentAlignment = Alignment.Center) {
        when (presence) {
            IslandPresence.Shown -> Box(Modifier.size(8.dp).background(color, CircleShape))
            IslandPresence.Hidden -> Box(Modifier.size(8.dp).border(1.5.dp, color, CircleShape))
            null -> Unit
        }
    }
}

// Only Essentials has these
private val missingEntries by lazy { setOf("conscious_gate", "caffeinate", "travel") - extraEntries.keys }

private val extraEntries by lazy { IslandHost.current.extras.entries.associateBy { it.id } }

internal class PendingPermission(val permissions: List<IslandPermission>, val onGranted: () -> Unit)
