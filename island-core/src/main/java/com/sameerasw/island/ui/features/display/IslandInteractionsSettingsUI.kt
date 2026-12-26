package com.sameerasw.island.ui.features.display

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.SettingsSlot
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.gestures.GestureActionType
import com.sameerasw.island.gestures.GestureActions
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.island.ui.features.display.actions.GestureActionSheet
import com.sameerasw.island.ui.features.display.actions.HorizontalSlideModeSheet
import com.sameerasw.island.ui.features.display.actions.horizontalSlideDescription
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandInteractionsSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val previewSettings = remember { IslandSettings(context) }
    var dismissDirection by remember { mutableStateOf(previewSettings.getIslandDismissDirection()) }
    var pendingPermission by remember { mutableStateOf<PendingPermission?>(null) }
    var showSlideModeSheet by remember { mutableStateOf(false) }
    val bridge by SystemBridge.current.status.collectAsState()
    val longPressSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    var longPressAction by remember { mutableStateOf(GestureActions.get(previewSettings, GestureActions.ISLAND_LONG_PRESS)) }
    var showLongPressSheet by remember { mutableStateOf(false) }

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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TranslatableText(
            stringResId = R.string.duo_section_actions,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            Box(propagateMinConstraints = true, modifier = Modifier.fillMaxWidth().link("dismiss_direction").background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
                Column() {
                    TranslatableText(
                        stringResId = R.string.island_dismiss_direction_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    val horizontalLabel = stringResource(R.string.island_dismiss_direction_horizontal)
                    val downLabel = stringResource(R.string.island_dismiss_direction_down)
                    SegmentedPicker(
                        items = listOf(IslandSettings.ISLAND_DISMISS_HORIZONTAL, IslandSettings.ISLAND_DISMISS_DOWN),
                        selectedItem = dismissDirection,
                        onItemSelected = {
                            dismissDirection = it
                            previewSettings.setIslandDismissDirection(it)
                        },
                        labelProvider = { if (it == IslandSettings.ISLAND_DISMISS_DOWN) downLabel else horizontalLabel },
                        title = R.string.island_dismiss_direction_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            IconToggleItem(
                iconRes = R.drawable.rounded_open_in_new_24,
                title = stringResource(R.string.island_tap_to_open_expanded_title),
                modifier = Modifier.link("tap_to_open_expanded"),
                isChecked = viewModel.isIslandTapToOpenExpanded.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandTapToOpenExpanded(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_touch_app_24,
                title = stringResource(R.string.island_dismiss_on_outside_title),
                modifier = Modifier.link("dismiss_on_outside"),
                isChecked = viewModel.isIslandDismissOnOutside.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandDismissOnOutside(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_lightbulb_24,
                title = stringResource(R.string.island_gesture_hints_title),
                modifier = Modifier.link("gesture_hints"),
                isChecked = viewModel.isIslandGestureHints.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandGestureHints(checked)
                },
            )

            AnimatedVisibility(
                visible = viewModel.isIslandKeepInFullscreen.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_do_not_touch_24,
                    title = stringResource(R.string.disable_interactions_in_full_screen_title),
                    modifier = Modifier.link("disable_interactions_in_full_screen"),
                    isChecked = viewModel.isIslandDisableInteractionsInFullscreen.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandDisableInteractionsInFullscreen(checked)
                    },
                )
            }
        }

        TranslatableText(
            stringResId = R.string.island_section_gestures,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            val connected = bridge.state == BridgeState.CONNECTED
            IconToggleItem(
                iconRes = R.drawable.rounded_front_hand_24,
                title = stringResource(R.string.duo_action_long_press_title),
                modifier = Modifier.link("action_long_press"),
                usesEssentials = connected,
                description = if (viewModel.isIslandBriefEnabled.value) {
                    stringResource(R.string.island_brief_title)
                } else {
                    (if (connected) bridge.longPressLabel else longPressAction?.label(context))
                        ?: stringResource(R.string.duo_action_none)
                },
                showToggle = false,
                enabled = !viewModel.isIslandBriefEnabled.value,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    if (connected) {
                        SystemBridge.current.longPressSettingsIntent()?.let { runCatching { longPressSettings.launch(it) } }
                    } else {
                        showLongPressSheet = true
                    }
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_favorite_24,
                title = stringResource(R.string.island_like_while_playing_title),
                modifier = Modifier.link("like_while_playing"),
                isChecked = viewModel.isIslandLikeWhilePlaying.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandLikeWhilePlayingEnabled(checked)
                },
            )
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_compare_arrows_24,
                title = stringResource(R.string.duo_action_horizontal_slide_title),
                modifier = Modifier.link("action_horizontal_slide"),
                usesEssentials = when (viewModel.islandSlideMode.value) {
                    "brightness" -> true
                    "sound_mode" -> IslandBridgeContract.FEATURE_SOUND_MODE in bridge.features
                    else -> false
                },
                description = horizontalSlideDescription(viewModel.islandSlideMode.value, viewModel.isIslandSlideTrack.value),
                showToggle = false,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    showSlideModeSheet = true
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_skip_next_24,
                title = stringResource(R.string.duo_action_horizontal_slide_track),
                modifier = Modifier.link("action_horizontal_slide_track"),
                description = stringResource(R.string.duo_action_horizontal_slide_track_desc),
                isChecked = viewModel.isIslandSlideTrack.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandSlideTrackEnabled(checked)
                },
            )

            AnimatedVisibility(
                visible = viewModel.isIslandSlideTrack.value || viewModel.islandSlideMode.value == "sound_mode",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_compare_arrows_24,
                    title = stringResource(R.string.duo_slide_mirror_direction_title),
                    modifier = Modifier.link("slide_mirror_direction"),
                    isChecked = viewModel.isIslandSlideInvertDirection.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandSlideInvertDirection(checked)
                    },
                )
            }
            IslandHost.current.extras.Settings(SettingsSlot.SLIDE)
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_pinch_24,
                title = stringResource(R.string.island_dismissible_title),
                modifier = Modifier.link("dismissible"),
                isChecked = viewModel.isIslandDismissible.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandDismissible(checked)
                },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_touch_app_24,
                title = stringResource(R.string.island_swipe_switch_bubbles_title),
                modifier = Modifier.link("swipe_switch_bubbles"),
                isChecked = viewModel.isIslandSwipeSwitchBubbles.value,
                enabled = viewModel.isIslandSecondaryBubble.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandSwipeSwitchBubbles(checked)
                },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_touch_app_24,
                title = stringResource(R.string.island_always_gestures_title),
                modifier = Modifier.link("always_gestures"),
                description = stringResource(R.string.island_always_gestures_desc),
                isChecked = viewModel.isIslandAlwaysGestures.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandAlwaysGestures(checked)
                },
            )
            AnimatedVisibility(
                visible = viewModel.isIslandAlwaysGestures.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_stay_primary_portrait_24,
                    title = stringResource(R.string.island_always_gestures_portrait_only_title),
                    modifier = Modifier.link("always_gestures_portrait_only"),
                    isChecked = viewModel.isIslandAlwaysGesturesPortraitOnly.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandAlwaysGesturesPortraitOnly(checked)
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = !viewModel.isIslandShowTimeBattery.value,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            TranslatableText(
                stringResId = R.string.island_gesture_visuals_hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (showSlideModeSheet) {
        HorizontalSlideModeSheet(
            mode = viewModel.islandSlideMode.value,
            onModeSelected = { mode ->
                val permission = when (mode) {
                    "brightness" -> IslandPermission.WRITE_SETTINGS
                    "sound_mode" -> IslandPermission.DO_NOT_DISTURB.takeIf { IslandBridgeContract.FEATURE_SOUND_MODE !in bridge.features }
                    else -> null
                }
                if (permission == null || viewModel.has(permission)) {
                    viewModel.setIslandSlideMode(mode)
                } else {
                    showSlideModeSheet = false
                    pendingPermission = PendingPermission(listOf(permission)) { viewModel.setIslandSlideMode(mode) }
                }
            },
            onDismissRequest = { showSlideModeSheet = false },
        )
    }

    if (showLongPressSheet) {
        GestureActionSheet(
            titleRes = R.string.duo_action_long_press_title,
            selected = longPressAction,
            onSelected = { action ->
                val save = {
                    GestureActions.set(previewSettings, GestureActions.ISLAND_LONG_PRESS, action)
                    longPressAction = action
                }
                val permission = IslandPermission.DO_NOT_DISTURB.takeIf { action?.type == GestureActionType.SOUND_MODE }
                if (permission == null || viewModel.has(permission)) {
                    save()
                } else {
                    pendingPermission = PendingPermission(listOf(permission), save)
                }
            },
            onDismissRequest = { showLongPressSheet = false },
        )
    }
}
