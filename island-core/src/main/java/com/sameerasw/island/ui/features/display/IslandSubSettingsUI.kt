package com.sameerasw.island.ui.features.display

import androidx.compose.material3.ModalBottomSheet
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.SettingsSlot
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.IslandBackdropBlurSupport
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.ColorSpectrumPicker
import com.sameerasw.island.ui.core.pickers.SpectrumTone
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.AppCategoryPicker
import com.sameerasw.island.ui.core.sheets.AppSelectionSheet
import com.sameerasw.island.ui.core.sheets.BackdropBlurUnavailableBottomSheet
import com.sameerasw.island.ui.core.sheets.InlinePeekInfoBottomSheet
import com.sameerasw.island.ui.core.sheets.IslandAttachmentsInfoBottomSheet
import com.sameerasw.island.ui.core.sheets.PersistentOrderInfoBottomSheet
import com.sameerasw.island.ui.core.sheets.PreferStillIslandInfoBottomSheet
import com.sameerasw.island.ui.core.sheets.StatusBarAwareWidthInfoBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandBorderOutlineOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandGlowOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandMediaButtonsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandNotificationHubOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandModeDropdownItem
import com.sameerasw.island.ui.features.display.sheets.IslandPrefToggle
import com.sameerasw.island.ui.features.display.sheets.IslandPulseShadowOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandShadowOptionsBottomSheet
import com.sameerasw.island.ui.features.display.sheets.IslandVisibilityOptions
import com.sameerasw.island.ui.features.display.sheets.MediaPlayerStylePicker
import com.sameerasw.island.ui.features.display.sheets.rememberIslandShowsWhileLocked
import com.sameerasw.island.ui.links.LinkOpener
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

const val ISLAND_PLACEMENT_FEATURE_ID = "Island placement"
const val ISLAND_STATUSBAR_FEATURE_ID = "Island statusbar"
const val ISLAND_SECONDARY_BUBBLES_FEATURE_ID = "Island secondary bubbles"
const val ISLAND_NOTCH_FEATURE_ID = "Island notch"
const val ISLAND_VISUALS_FEATURE_ID = "Island visuals"
const val ISLAND_DURATION_FEATURE_ID = "Island duration"
const val ISLAND_BEHAVIOR_FEATURE_ID = "Island behavior"
const val ISLAND_INTERACTIONS_FEATURE_ID = "Island interactions"
const val ISLAND_NOTIFICATIONS_FEATURE_ID = "Island notifications"
const val ISLAND_MEDIA_FEATURE_ID = "Island media"
const val ISLAND_BRIEF_FEATURE_ID = "Island brief"

val ISLAND_SUB_PAGE_IDS = setOf(
    ISLAND_STATUSBAR_FEATURE_ID,
    ISLAND_PLACEMENT_FEATURE_ID,
    ISLAND_SECONDARY_BUBBLES_FEATURE_ID,
    ISLAND_NOTCH_FEATURE_ID,
    ISLAND_VISUALS_FEATURE_ID,
    ISLAND_DURATION_FEATURE_ID,
    ISLAND_BEHAVIOR_FEATURE_ID,
    ISLAND_INTERACTIONS_FEATURE_ID,
    ISLAND_NOTIFICATIONS_FEATURE_ID,
    ISLAND_MEDIA_FEATURE_ID,
    ISLAND_BRIEF_FEATURE_ID,
)

internal val ISLAND_STATUSBAR_PAGE =
    Triple(ISLAND_STATUSBAR_FEATURE_ID, R.string.island_section_custom_statusbar, R.drawable.rounded_signal_cellular_alt_24)

internal val ISLAND_SUB_PAGES = listOf(
    Triple(ISLAND_PLACEMENT_FEATURE_ID, R.string.island_section_placement, R.drawable.rounded_center_focus_strong_24),
    Triple(ISLAND_SECONDARY_BUBBLES_FEATURE_ID, R.string.island_secondary_bubble_title, R.drawable.rounded_bubble_24),
    Triple(ISLAND_NOTCH_FEATURE_ID, R.string.island_section_notch, R.drawable.rounded_arrow_drop_down_24),
    Triple(ISLAND_VISUALS_FEATURE_ID, R.string.island_section_visuals, R.drawable.rounded_palette_24),
    Triple(ISLAND_DURATION_FEATURE_ID, R.string.island_section_duration, R.drawable.rounded_timer_24),
    Triple(ISLAND_BEHAVIOR_FEATURE_ID, R.string.island_section_behavior, R.drawable.rounded_settings_motion_mode_24),
    Triple(ISLAND_INTERACTIONS_FEATURE_ID, R.string.island_section_interactions, R.drawable.rounded_touch_app_24),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandPlacementSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showAttachmentsInfo by remember { mutableStateOf(false) }

    if (showAttachmentsInfo) {
        IslandAttachmentsInfoBottomSheet(onDismissRequest = { showAttachmentsInfo = false })
    }

    val displayConfiguration = LocalConfiguration.current
    LaunchedEffect(displayConfiguration.screenWidthDp, displayConfiguration.screenHeightDp,
        displayConfiguration.orientation) {
        viewModel.refreshIslandCameraPlacement()
    }
    var showStatusBarAwareInfo by remember { mutableStateOf(false) }

    if (showStatusBarAwareInfo) {
        StatusBarAwareWidthInfoBottomSheet(onDismissRequest = { showStatusBarAwareInfo = false })
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IslandPreviewControls()

        val configuration = LocalConfiguration.current
        val maxIslandWidth =
            remember(configuration.screenWidthDp, configuration.screenHeightDp) {
                (ceil(maxOf(configuration.screenWidthDp, configuration.screenHeightDp) / 10f) * 10f)
                    .coerceAtLeast(500f)
            }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            if (viewModel.isFoldableCameraDevice.value) {
                TranslatableText(
                    stringResId = R.string.foldable_camera_profile_hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_center_focus_strong_24,
                    title = stringResource(R.string.foldable_orientation_profiles_title),
                    modifier = Modifier.link("foldable_orientation_profiles"),
                    isChecked = viewModel.isIslandOrientationProfiles.value,
                    onCheckedChange = { viewModel.setIslandOrientationProfiles(it) },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_visibility_off_24,
                    title = stringResource(R.string.foldable_hide_current_orientation_title),
                    modifier = Modifier.link("foldable_hide_current_orientation"),
                    isChecked = viewModel.isIslandHiddenInCurrentOrientation.value,
                    onCheckedChange = { viewModel.setIslandHiddenInCurrentOrientation(it) },
                )
            }

            Box(propagateMinConstraints = true, modifier = Modifier.fillMaxWidth().link("camera_position").background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
                Column() {
                    TranslatableText(
                        stringResId = R.string.island_camera_position_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    val positions = listOf(
                        IslandSettings.ISLAND_CAMERA_POSITION_LEFT,
                        IslandSettings.ISLAND_CAMERA_POSITION_CENTER,
                        IslandSettings.ISLAND_CAMERA_POSITION_RIGHT,
                    )
                    val positionLabels = mapOf(
                        IslandSettings.ISLAND_CAMERA_POSITION_LEFT to stringResource(R.string.island_camera_position_left),
                        IslandSettings.ISLAND_CAMERA_POSITION_CENTER to stringResource(R.string.island_camera_position_center),
                        IslandSettings.ISLAND_CAMERA_POSITION_RIGHT to stringResource(R.string.island_camera_position_right),
                    )
                    SegmentedPicker(
                        items = positions,
                        selectedItem = viewModel.islandCameraPosition.value,
                        onItemSelected = { viewModel.setIslandCameraPosition(it) },
                        labelProvider = { positionLabels[it].orEmpty() },
                        title = R.string.island_camera_position_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            LaunchedEffect(Unit) {
                if (viewModel.isIslandAutoDetect.value) viewModel.autoAlignIslandWithCamera(context)
            }

            Box(propagateMinConstraints = true, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Button(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.autoAlignIslandWithCamera(context)
                        Toast.makeText(context, R.string.island_auto_align_toast, Toast.LENGTH_SHORT).show()
                    },            ) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_center_focus_strong_24),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    TranslatableText(stringResId = R.string.island_auto_align_camera)
                }
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ConfigSliderItem(
                    title = stringResource(R.string.island_camera_offset_x_title),
                    modifier = Modifier.link("camera_offset_x"),
                    value = viewModel.islandCameraOffsetX.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandCameraOffsetX(it)
                    },
                    valueRange = 0f..100f,
                    increment = 1f,
                    iconRes = R.drawable.rounded_border_left_24,
                    valueFormatter = { "%.1f%%".format(it) },
                    allowDecimals = true,
                )
                ConfigSliderItem(
                    title = stringResource(R.string.island_camera_offset_y_title),
                    modifier = Modifier.link("camera_offset_y"),
                    value = viewModel.islandCameraOffsetY.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandCameraOffsetY(it)
                    },
                    valueRange = 0f..20f,
                    increment = 0.5f,
                    iconRes = R.drawable.rounded_border_top_24,
                    valueFormatter = { "%.1f%%".format(it) },
                    allowDecimals = true,
                )
            }

            ConfigSliderItem(
                title = stringResource(R.string.island_max_width_title),
                modifier = Modifier.link("max_width"),
                value = viewModel.islandMaxWidth.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandMaxWidth(it)
                },
                valueRange = 150f..maxIslandWidth,
                increment = 10f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = { "%.1f dp".format(it) },
                allowDecimals = true,
            )

            AnimatedVisibility(
                visible = viewModel.isIslandLineStageEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                val widthLimit = viewModel.islandMaxWidth.floatValue.coerceAtLeast(150f)
                val peekWidth = viewModel.islandPeekWidth.floatValue
                val autoLabel = stringResource(R.string.label_auto)
                ConfigSliderItem(
                    title = stringResource(R.string.island_peek_width_title),
                    modifier = Modifier.link("peek_width"),
                    value = if (peekWidth > 0f) peekWidth.coerceIn(150f, widthLimit) else widthLimit,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandPeekWidth(if (it >= widthLimit) 0f else it)
                    },
                    valueRange = 150f..widthLimit,
                    increment = 10f,
                    iconRes = R.drawable.rounded_arrows_outward_24,
                    valueFormatter = {
                        if (peekWidth <= 0f || it >= widthLimit) autoLabel else "%.1f dp".format(it)
                    },
                    allowDecimals = true,
                )
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            ConfigSliderItem(
                title = stringResource(R.string.island_camera_size_title),
                modifier = Modifier.link("camera_size"),
                value = viewModel.islandCameraSize.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandCameraSize(it)
                },
                valueRange = 0.05f..2.0f,
                increment = 0.05f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = { "%.2fx".format(it) },
                allowDecimals = true,
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_arrows_outward_24,
                title = stringResource(R.string.island_camera_gap_toggle_title),
                modifier = Modifier.link("camera_gap_toggle"),
                isChecked = viewModel.isIslandCameraGapEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandCameraGapEnabled(checked)
                },
            )

            AnimatedVisibility(
                visible = viewModel.isIslandCameraGapEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                ConfigSliderItem(
                    title = stringResource(R.string.island_cutout_gap_title),
                    modifier = Modifier.link("cutout_gap"),
                    value = viewModel.islandCutoutGap.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandCutoutGap(it)
                    },
                    valueRange = 0f..64f,
                    increment = 1f,
                    iconRes = R.drawable.rounded_arrows_outward_24,
                    valueFormatter = { "%.1f dp".format(it) },
                    allowDecimals = true,
                )
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            ConfigSliderItem(
                title = stringResource(R.string.island_padding_around_title),
                modifier = Modifier.link("padding_around"),
                value = viewModel.islandPaddingAround.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandPaddingAround(it)
                },
                valueRange = 0f..16f,
                increment = 1f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = { "%.1f dp".format(it) },
                allowDecimals = true,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslatableText(
                stringResId = R.string.island_section_expanded,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                ConfigSliderItem(
                    title = stringResource(R.string.island_expanded_scale_title),
                    modifier = Modifier.link("expanded_scale"),
                    description = stringResource(R.string.island_expanded_scale_desc),
                    value = viewModel.islandExpandedScale.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandExpandedScale(it)
                    },
                    valueRange = 1f..1.3f,
                    increment = 0.02f,
                    iconRes = R.drawable.rounded_magnify_fullscreen_24,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                )

                ConfigSliderItem(
                    title = stringResource(R.string.island_carousel_scale_title),
                    modifier = Modifier.link("carousel_scale"),
                    value = viewModel.islandCarouselScale.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandCarouselScale(it)
                    },
                    valueRange = 0.6f..1.6f,
                    increment = 0.05f,
                    iconRes = R.drawable.rounded_magnify_fullscreen_24,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                )

                ConfigSliderItem(
                    title = stringResource(R.string.island_expanded_width_title),
                    modifier = Modifier.link("expanded_width"),
                    value = viewModel.islandExpandedWidth.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandExpandedWidth(it)
                    },
                    valueRange = 200f..maxIslandWidth,
                    increment = 10f,
                    iconRes = R.drawable.rounded_arrows_outward_24,
                    valueFormatter = { "%.1f dp".format(it) },
                    allowDecimals = true,
                )

                ConfigSliderItem(
                    title = stringResource(R.string.island_expanded_offset_y_title),
                    modifier = Modifier.link("expanded_offset_y"),
                    value = viewModel.islandExpandedOffsetY.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandExpandedOffsetY(it)
                    },
                    valueRange = 0f..120f,
                    increment = 2f,
                    iconRes = R.drawable.rounded_south_24,
                    valueFormatter = { "${it.toInt()} dp" },
                )
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            ConfigSliderItem(
                title = stringResource(R.string.island_expanded_roundness_title),
                modifier = Modifier.link("expanded_roundness"),
                value = viewModel.islandExpandedRoundness.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandExpandedRoundness(it)
                },
                valueRange = 0f..80f,
                increment = 2f,
                iconRes = R.drawable.rounded_rounded_corner_24,
                valueFormatter = { "${it.toInt()} dp" },
            )

            ConfigSliderItem(
                title = stringResource(R.string.island_expanded_padding_title),
                modifier = Modifier.link("expanded_padding"),
                value = viewModel.islandExpandedPadding.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandExpandedPadding(it)
                },
                valueRange = 8f..48f,
                increment = 2f,
                iconRes = R.drawable.rounded_screenshot_region_24,
                valueFormatter = { "${it.toInt()} dp" },
            )

            ConfigSliderItem(
                title = stringResource(R.string.island_expanded_top_padding_title),
                modifier = Modifier.link("expanded_top_padding"),
                value = viewModel.islandExpandedTopPadding.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandExpandedTopPadding(it)
                },
                valueRange = 0f..40f,
                increment = 2f,
                iconRes = R.drawable.rounded_vertical_align_top_24,
                valueFormatter = { "${it.toInt()} dp" },
            )

            ConfigSliderItem(
                title = stringResource(R.string.island_expanded_bottom_padding_title),
                modifier = Modifier.link("expanded_bottom_padding"),
                value = viewModel.islandExpandedBottomPadding.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandExpandedBottomPadding(it)
                },
                valueRange = 0f..40f,
                increment = 2f,
                iconRes = R.drawable.rounded_vertical_align_bottom_24,
                valueFormatter = { "${it.toInt()} dp" },
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            IslandSettingsSection(R.string.island_section_attachments) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_link_24,
                    title = stringResource(R.string.island_attachments_title),
                    modifier = Modifier.link("attachments"),
                    isChecked = viewModel.isIslandAttachments.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandAttachments(checked)
                    },
                    onInfoClick = { showAttachmentsInfo = true },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslatableText(
                stringResId = R.string.island_section_landscape,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_mobile_rotate_24,
                    title = stringResource(R.string.island_keep_on_landscape_title),
                    modifier = Modifier.link("keep_on_landscape"),
                    isChecked = viewModel.isIslandKeepOnLandscape.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandKeepOnLandscape(checked)
                    },
                )

                AnimatedVisibility(
                    visible = viewModel.isIslandKeepOnLandscape.value,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    ConfigSliderItem(
                        title = stringResource(R.string.island_landscape_top_spacing_title),
                        modifier = Modifier.link("landscape_top_spacing"),
                        value = viewModel.islandLandscapeTopSpacing.floatValue,
                        onValueChange = {
                            HapticUtil.performUIHaptic(view)
                            viewModel.setIslandLandscapeTopSpacing(it)
                        },
                        valueRange = 0f..60f,
                        increment = 0.5f,
                        iconRes = R.drawable.rounded_vertical_align_top_24,
                        valueFormatter = { "%.1f dp".format(it) },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslatableText(
                stringResId = R.string.island_section_experimental,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_arrows_outward_24,
                    title = stringResource(R.string.island_statusbar_aware_width_title),
                    modifier = Modifier.link("statusbar_aware_width"),
                    isChecked = viewModel.isIslandStatusBarAwareWidth.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandStatusBarAwareWidth(checked)
                    },
                    onInfoClick = { showStatusBarAwareInfo = true },
                )

                AnimatedVisibility(
                    visible = viewModel.isIslandStatusBarAwareWidth.value,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_notifications_unread_24,
                        title = stringResource(R.string.island_statusbar_ignore_notifications_title),
                        modifier = Modifier.link("statusbar_ignore_notifications"),
                        isChecked = viewModel.isIslandStatusBarIgnoreNotifications.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandStatusBarIgnoreNotifications(checked)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun IslandStatusBarSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var showItems by remember { mutableStateOf(false) }
    if (showItems) StatusBarItemsBottomSheet(viewModel) { showItems = false }
    val notifications = IslandSettings.ISLAND_STATUSBAR_ITEM_NOTIFICATIONS in viewModel.islandStatusBarReplicateItems.value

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
                iconRes = R.drawable.rounded_signal_cellular_alt_24,
                title = stringResource(R.string.island_replicate_statusbar_title),
                description = stringResource(R.string.island_replicate_statusbar_description),
                modifier = Modifier.link("statusbar_replicate"),
                isChecked = viewModel.isIslandStatusBarReplicate.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandStatusBarReplicate(checked)
                },
            )
        }

        AnimatedVisibility(
            visible = viewModel.isIslandStatusBarReplicate.value,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                IslandSettingsSection(R.string.island_section_statusbar_layout) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_widgets_24,
                        title = stringResource(R.string.island_replicate_items_title),
                        modifier = Modifier.link("statusbar_replicate_items", LinkOpener.CLICK),
                        showToggle = false,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showItems = true
                        },
                    )

                    val left = stringResource(R.string.island_camera_position_left)
                    val right = stringResource(R.string.island_camera_position_right)
                    InlineChoice(
                        title = R.string.island_replicate_time_placement_title,
                        link = "statusbar_replicate_time_side",
                        items = listOf(IslandSettings.ISLAND_CAMERA_POSITION_LEFT, IslandSettings.ISLAND_CAMERA_POSITION_RIGHT),
                        selected = viewModel.islandStatusBarReplicateTimeSide.value,
                        label = { if (it == IslandSettings.ISLAND_CAMERA_POSITION_RIGHT) right else left },
                        onSelected = viewModel::setIslandStatusBarReplicateTimeSide,
                    )
                    IconToggleItem(
                        iconRes = R.drawable.rounded_arrows_outward_24,
                        title = stringResource(R.string.island_replicate_push_ends_title),
                        modifier = Modifier.link("statusbar_replicate_push_ends"),
                        isChecked = viewModel.isIslandStatusBarReplicatePushEnds.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandStatusBarReplicatePushEnds(checked)
                        },
                    )
                    if (notifications) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_swipe_right_alt_24,
                            title = stringResource(R.string.island_replicate_switch_sides_title),
                            modifier = Modifier.link("statusbar_replicate_switch_sides"),
                            isChecked = viewModel.isIslandStatusBarSwitchSides.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandStatusBarSwitchSides(checked)
                            },
                        )
                    }
                }

                IslandSettingsSection(R.string.status_glance_section_appearance) {
                    val dynamic = stringResource(R.string.island_icon_color_dynamic)
                    val system = stringResource(R.string.island_time_format_system)
                    val light = stringResource(R.string.duo_outline_color_light)
                    val dark = stringResource(R.string.duo_outline_color_dark)
                    InlineChoice(
                        title = R.string.island_replicate_theme_title,
                        link = "statusbar_replicate_theme",
                        items = listOf(
                            IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DYNAMIC,
                            IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_SYSTEM,
                            IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_LIGHT,
                            IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DARK,
                        ),
                        selected = viewModel.islandStatusBarReplicateTheme.value,
                        label = {
                            when (it) {
                                IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DYNAMIC -> dynamic
                                IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_LIGHT -> light
                                IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DARK -> dark
                                else -> system
                            }
                        },
                        onSelected = viewModel::setIslandStatusBarReplicateTheme,
                    )
                }

                if (notifications) {
                    IslandSettingsSection(R.string.island_section_notifications) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_notifications_unread_24,
                            title = stringResource(R.string.island_replicate_system_notifications_title),
                            description = stringResource(R.string.island_replicate_system_notifications_description),
                            modifier = Modifier.link("statusbar_replicate_system_notifications"),
                            isChecked = viewModel.isIslandStatusBarSystemNotifications.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandStatusBarSystemNotifications(checked)
                            },
                        )
                        IconToggleItem(
                            iconRes = R.drawable.rounded_widgets_24,
                            title = stringResource(R.string.island_replicate_group_apps_title),
                            modifier = Modifier.link("statusbar_replicate_group_apps"),
                            isChecked = viewModel.isIslandStatusBarGroupApps.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandStatusBarGroupApps(checked)
                            },
                        )
                        IconToggleItem(
                            iconRes = R.drawable.rounded_person_24,
                            title = stringResource(R.string.island_replicate_chat_icons_title),
                            modifier = Modifier.link("statusbar_replicate_chat_icons"),
                            isChecked = viewModel.isIslandStatusBarChatIcons.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandStatusBarChatIcons(checked)
                            },
                        )
                    }

                    IslandSettingsSection(R.string.island_section_notification_icons) {
                        val number = stringResource(R.string.island_notif_hub_overflow_number)
                        val dot = stringResource(R.string.island_notif_hub_overflow_dot)
                        val none = stringResource(R.string.island_notif_hub_overflow_none)
                        ConfigSliderItem(
                            title = stringResource(R.string.island_replicate_max_icons_title),
                            modifier = Modifier.link("statusbar_replicate_max_icons"),
                            value = viewModel.islandStatusBarReplicateMaxIcons.intValue.toFloat(),
                            onValueChange = {
                                HapticUtil.performUIHaptic(view)
                                viewModel.setIslandStatusBarReplicateMaxIcons(it.roundToInt())
                            },
                            valueRange = 2f..10f,
                            increment = 1f,
                            iconRes = R.drawable.rounded_notifications_unread_24,
                            valueFormatter = { "${it.roundToInt()}" },
                        )
                        ConfigSliderItem(
                            title = stringResource(R.string.island_replicate_icon_size_title),
                            modifier = Modifier.link("statusbar_replicate_icon_size"),
                            value = viewModel.islandStatusBarReplicateIconSize.floatValue,
                            onValueChange = {
                                HapticUtil.performUIHaptic(view)
                                viewModel.setIslandStatusBarReplicateIconSize(it.roundToInt().toFloat())
                            },
                            valueRange = 10f..20f,
                            increment = 1f,
                            iconRes = R.drawable.rounded_format_size_24,
                            valueFormatter = { "${it.roundToInt()} dp" },
                        )
                        InlineChoice(
                            title = R.string.island_notif_hub_overflow_title,
                            link = "statusbar_replicate_overflow",
                            items = listOf(
                                IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NUMBER,
                                IslandSettings.ISLAND_STATUSBAR_OVERFLOW_DOT,
                                IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NONE,
                            ),
                            selected = viewModel.islandStatusBarReplicateOverflow.value,
                            label = {
                                when (it) {
                                    IslandSettings.ISLAND_STATUSBAR_OVERFLOW_DOT -> dot
                                    IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NONE -> none
                                    else -> number
                                }
                            },
                            onSelected = viewModel::setIslandStatusBarReplicateOverflow,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusBarItemsBottomSheet(viewModel: IslandViewModel, onDismissRequest: () -> Unit) {
    val view = LocalView.current
    val items = listOf(
        Triple(IslandSettings.ISLAND_STATUSBAR_ITEM_TIME, R.string.island_show_time_title, R.drawable.rounded_timer_24),
        Triple(IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY, R.string.island_show_battery_title, R.drawable.rounded_battery_android_0_24),
        Triple(IslandSettings.ISLAND_STATUSBAR_ITEM_NETWORK, R.string.island_show_network_title, R.drawable.rounded_android_wifi_3_bar_24),
        Triple(IslandSettings.ISLAND_STATUSBAR_ITEM_NOTIFICATIONS, R.string.island_section_notifications, R.drawable.rounded_notifications_unread_24),
    )
    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslatableText(
                stringResId = R.string.island_replicate_items_title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                items.forEach { (item, title, icon) ->
                    IconToggleItem(
                        iconRes = icon,
                        title = stringResource(title),
                        isChecked = item in viewModel.islandStatusBarReplicateItems.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandStatusBarReplicateItem(item, checked)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineChoice(
    title: Int,
    link: String,
    items: List<String>,
    selected: String,
    label: (String) -> String,
    onSelected: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .link(link)
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
            .padding(top = 12.dp),
    ) {
        TranslatableText(
            stringResId = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SegmentedPicker(
            items = items,
            selectedItem = selected,
            onItemSelected = onSelected,
            labelProvider = label,
            title = title,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandVisualsSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showBorderOutlineSheet by remember { mutableStateOf(false) }
    var showGlowSheet by remember { mutableStateOf(false) }
    var showShadowSheet by remember { mutableStateOf(false) }
    var showPulseShadowSheet by remember { mutableStateOf(false) }
    var showBackdropBlurInfo by remember { mutableStateOf(false) }
    var windowBlurEnabled by remember { mutableStateOf(IslandBackdropBlurSupport.windowBlurEnabled(context)) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DisposableEffect(context) {
            val wm = context.getSystemService(WindowManager::class.java)
            val listener = Consumer<Boolean> { windowBlurEnabled = it }
            wm.addCrossWindowBlurEnabledListener(ContextCompat.getMainExecutor(context), listener)
            onDispose { wm.removeCrossWindowBlurEnabledListener(listener) }
        }
    }
    val backdropBlurStatus = IslandBackdropBlurSupport.status(context, windowBlurEnabled)
    val backdropBlurAvailable = backdropBlurStatus == IslandBackdropBlurSupport.Status.Available

    if (showBackdropBlurInfo) {
        BackdropBlurUnavailableBottomSheet(status = backdropBlurStatus, onDismissRequest = { showBackdropBlurInfo = false })
    }

    var showPersistentOrderInfo by remember { mutableStateOf(false) }

    if (showPersistentOrderInfo) {
        PersistentOrderInfoBottomSheet(onDismissRequest = { showPersistentOrderInfo = false })
    }

    var showPreferStillInfo by remember { mutableStateOf(false) }

    if (showPreferStillInfo) {
        PreferStillIslandInfoBottomSheet(onDismissRequest = { showPreferStillInfo = false })
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExpandedDarkThemeNotice()

        IslandPreviewControls()

        IslandSettingsSection(R.string.island_section_compact_layout) {
            val balanceForced = viewModel.isIslandSecondaryBubble.value && viewModel.isIslandSecondaryBubbleSplit.value
            val balance = balanceForced || viewModel.isIslandBalanceCompact.value
            val balanceForcedMessage = stringResource(R.string.island_balance_split_unavailable)
            val context = LocalContext.current

            IslandCompactLayoutPreviewCard(
                balance = balance,
                persistentOrder = viewModel.isIslandPersistentOrder.value,
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_format_align_center_24,
                title = stringResource(R.string.island_balance_compact_title),
                modifier = Modifier.link("balance_compact"),
                isChecked = balance,
                enabled = !balanceForced,
                onDisabledClick = { Toast.makeText(context, balanceForcedMessage, Toast.LENGTH_SHORT).show() },
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBalanceCompact(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_hdr_strong_24,
                title = stringResource(R.string.island_persistent_order_title),
                modifier = Modifier.link("persistent_order"),
                isChecked = viewModel.isIslandPersistentOrder.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandPersistentOrder(checked)
                },
                onInfoClick = { showPersistentOrderInfo = true },
            )
        }

        IslandSettingsSection(R.string.status_glance_section_appearance) {
            ConfigSliderItem(
                title = stringResource(R.string.island_font_scale_title),
                modifier = Modifier.link("font_scale"),
                value = viewModel.islandFontScale.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandFontScale(it)
                },
                valueRange = 0.8f..1.3f,
                increment = 0.05f,
                iconRes = R.drawable.rounded_format_size_24,
                valueFormatter = { "${(it * 100).toInt()}%" },
            )
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_blur_on_24,
                title = stringResource(R.string.island_show_glow_title),
                modifier = Modifier.link("show_glow"),
                isChecked = viewModel.isIslandShowGlow.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandShowGlow(checked)
                },
                onSettingsClick = { showGlowSheet = true },
            )
        }

        Column {
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_opacity_24,
                    title = stringResource(R.string.island_transparency_title),
                    modifier = Modifier.link("transparency"),
                    isChecked = viewModel.isIslandTransparency.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandTransparency(checked)
                    },
                )

                AnimatedVisibility(
                    visible = viewModel.isIslandTransparency.value,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    ConfigSliderItem(
                        title = stringResource(R.string.island_transparency_intensity_title),
                        modifier = Modifier.link("transparency_intensity"),
                        value = viewModel.islandTransparencyIntensity.floatValue,
                        onValueChange = {
                            HapticUtil.performUIHaptic(view)
                            viewModel.setIslandTransparencyIntensity(it)
                        },
                        valueRange = 0.25f..5f,
                        increment = 0.05f,
                        iconRes = R.drawable.rounded_opacity_24,
                        valueFormatter = { "%d%%".format((it * 100).roundToInt()) },
                        allowDecimals = true,
                    )
                }
            }
            AnimatedVisibility(
                visible = viewModel.isIslandTransparency.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Box(Modifier.padding(top = 16.dp)) {
                    RoundedCardContainer(
                        spacing = 2.dp,
                        cornerRadius = 24.dp,
                    ) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_blur_on_24,
                            title = stringResource(R.string.island_backdrop_blur_title),
                            modifier = Modifier.link("backdrop_blur"),
                            isChecked = viewModel.isIslandBackdropBlur.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandBackdropBlur(checked)
                            },
                            onInfoClick = { showBackdropBlurInfo = true },
                            infoWarning = !backdropBlurAvailable,
                        )

                        AnimatedVisibility(
                            visible = viewModel.isIslandBackdropBlur.value,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            ConfigSliderItem(
                                title = stringResource(R.string.island_backdrop_blur_radius_title),
                                modifier = Modifier.link("backdrop_blur_radius"),
                                value = viewModel.islandBackdropBlurRadius.floatValue,
                                onValueChange = {
                                    HapticUtil.performUIHaptic(view)
                                    viewModel.setIslandBackdropBlurRadius(it)
                                },
                                valueRange = 5f..120f,
                                increment = 5f,
                                iconRes = R.drawable.rounded_blur_on_24,
                                valueFormatter = { "%d dp".format(it.roundToInt()) },
                            )
                        }
                    }
                }
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_square_24,
                title = stringResource(R.string.island_border_outline_title),
                modifier = Modifier.link("border_outline"),
                isChecked = viewModel.isIslandBorderOutline.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBorderOutline(checked)
                },
                onSettingsClick = { showBorderOutlineSheet = true },
            )
        }

        IslandSettingsSection(R.string.settings_section_animations) {
            ConfigSliderItem(
                title = stringResource(R.string.island_animation_speed_title),
                modifier = Modifier.link("animation_speed"),
                value = viewModel.islandAnimationSpeed.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandAnimationSpeed(it)
                },
                valueRange = 0.5f..1.5f,
                increment = 0.1f,
                iconRes = R.drawable.rounded_format_size_24,
                valueFormatter = { "${(it * 100).toInt()}%" },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_motion_play_24,
                title = stringResource(R.string.island_close_bounce_title),
                modifier = Modifier.link("close_bounce"),
                isChecked = viewModel.isIslandCloseBounce.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandCloseBounce(checked)
                },
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_blur_on_24,
                    title = stringResource(R.string.label_motion_blur),
                    modifier = Modifier.link("motion_blur"),
                    isChecked = viewModel.isIslandMotionBlur.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandMotionBlur(checked)
                    },
                )
            }

            IconToggleItem(
                iconRes = R.drawable.rounded_tonality_24,
                title = stringResource(R.string.island_shadow_title),
                modifier = Modifier.link("shadow"),
                isChecked = viewModel.isIslandShadow.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandShadow(checked)
                },
                onSettingsClick = { showShadowSheet = true },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_filter_tilt_shift_24,
                title = stringResource(R.string.island_pulse_shadow_title),
                modifier = Modifier.link("pulse_shadow"),
                isChecked = viewModel.isIslandPulseShadow.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandPulseShadow(checked)
                },
                onSettingsClick = { showPulseShadowSheet = true },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_blur_linear_24,
                title = stringResource(R.string.island_progressive_blur_title),
                modifier = Modifier.link("progressive_blur"),
                isChecked = viewModel.isIslandProgressiveBlur.value,
                enabled = viewModel.isIslandTransparency.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandProgressiveBlur(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_deblur_24,
                title = stringResource(R.string.island_neural_expressive_title),
                modifier = Modifier.link("neural_expressive"),
                isChecked = viewModel.isIslandNeuralExpressive.value,
                enabled = viewModel.isIslandTransparency.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNeuralExpressive(checked)
                },
            )

            AnimatedVisibility(
                visible = viewModel.isIslandTransparency.value && viewModel.isIslandNeuralExpressive.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_grain_24,
                    title = stringResource(R.string.island_neural_expressive_always_title),
                    modifier = Modifier.link("neural_expressive_always"),
                    isChecked = viewModel.isIslandNeuralExpressiveAlways.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNeuralExpressiveAlways(checked)
                    },
                )
            }
        
        }

        IslandSettingsSection(R.string.island_section_icon_color) {
            val iconSettings = remember { IslandSettings(context) }
            var colorMode by remember {
                mutableStateOf(iconSettings.getString(IslandSettings.KEY_ISLAND_ICON_COLOR_MODE, null) ?: IslandSettings.ISLAND_ICON_COLOR_DYNAMIC)
            }
            var materialYou by remember { mutableStateOf(iconSettings.getBoolean(IslandSettings.KEY_ISLAND_ICON_MATERIAL_YOU, true)) }
            var customColor by remember {
                mutableStateOf(iconSettings.getString(IslandSettings.KEY_ISLAND_ICON_COLOR_CUSTOM, null) ?: "#FFFFFF")
            }
            val modeLabels = mapOf(
                IslandSettings.ISLAND_ICON_COLOR_DYNAMIC to stringResource(R.string.island_icon_color_dynamic),
                IslandSettings.ISLAND_ICON_COLOR_CUSTOM to stringResource(R.string.island_icon_color_custom),
            )
            SegmentedPicker(
                items = modeLabels.keys.toList(),
                selectedItem = colorMode,
                onItemSelected = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    colorMode = it
                    iconSettings.putString(IslandSettings.KEY_ISLAND_ICON_COLOR_MODE, it)
                },
                labelProvider = { modeLabels[it].orEmpty() },
                title = R.string.island_section_icon_color,
                modifier = Modifier.fillMaxWidth().link("icon_color"),
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_palette_24,
                title = stringResource(R.string.island_icon_material_you_title),
                modifier = Modifier.link("icon_material_you"),
                isChecked = materialYou,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    materialYou = checked
                    iconSettings.putBoolean(IslandSettings.KEY_ISLAND_ICON_MATERIAL_YOU, checked)
                },
            )
            AnimatedVisibility(
                visible = colorMode == IslandSettings.ISLAND_ICON_COLOR_CUSTOM && !materialYou,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                ColorSpectrumPicker(
                    selectedColorHex = customColor,
                    onColorSelected = {
                        customColor = it
                        iconSettings.putString(IslandSettings.KEY_ISLAND_ICON_COLOR_CUSTOM, it)
                    },
                    modifier = Modifier.link("custom_color"),
                    tone = SpectrumTone.PASTEL,
                    liveUpdates = true,
                )
            }

            var themedText by remember { mutableStateOf(iconSettings.getBoolean(IslandSettings.KEY_ISLAND_THEMED_TEXT, false)) }
            IconToggleItem(
                iconRes = R.drawable.rounded_palette_24,
                title = stringResource(R.string.island_themed_text_title),
                modifier = Modifier.link("themed_text"),
                isChecked = themedText,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    themedText = checked
                    iconSettings.putBoolean(IslandSettings.KEY_ISLAND_THEMED_TEXT, checked)
                },
            )

            var themedAppIcons by remember { mutableStateOf(iconSettings.getBoolean(IslandSettings.KEY_ISLAND_THEMED_APP_ICONS, false)) }
            IconToggleItem(
                iconRes = R.drawable.rounded_apps_24,
                title = stringResource(R.string.island_themed_app_icons_title),
                modifier = Modifier.link("themed_app_icons"),
                isChecked = themedAppIcons,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    themedAppIcons = checked
                    iconSettings.putBoolean(IslandSettings.KEY_ISLAND_THEMED_APP_ICONS, checked)
                },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslatableText(
                stringResId = R.string.island_section_experimental,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                val stillSettings = remember { IslandSettings(context) }
                var stillMode by remember { mutableStateOf(stillSettings.getIslandStillMode()) }
                val stillLabels = mapOf(
                    IslandSettings.ISLAND_STILL_AUTO to stringResource(R.string.label_auto),
                    IslandSettings.ISLAND_STILL_OFF to stringResource(R.string.island_navigation_expand_off),
                    IslandSettings.ISLAND_STILL_ALWAYS to stringResource(R.string.island_lock_mode_always),
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_motion_photos_paused_24,
                    title = stringResource(R.string.island_prefer_still_title),
                    modifier = Modifier.link("prefer_still"),
                    showToggle = false,
                    onClick = { showPreferStillInfo = true },
                    trailingContent = {
                        Icon(
                            painter = painterResource(R.drawable.rounded_info_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
                SegmentedPicker(
                    items = stillLabels.keys.toList(),
                    selectedItem = stillMode,
                    onItemSelected = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        stillMode = it
                        stillSettings.setIslandStillMode(it)
                    },
                    labelProvider = { stillLabels[it].orEmpty() },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (stillMode == IslandSettings.ISLAND_STILL_ALWAYS) {
                    var hideMediaIcon by remember { mutableStateOf(stillSettings.isIslandStillHideMediaIconEnabled()) }
                    IconToggleItem(
                        iconRes = R.drawable.rounded_music_note_24,
                        title = stringResource(R.string.island_still_hide_media_icon_title),
                        modifier = Modifier.link("still_hide_media_icon"),
                        isChecked = hideMediaIcon,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            hideMediaIcon = checked
                            stillSettings.setIslandStillHideMediaIconEnabled(checked)
                        },
                    )
                }
            }
        }
    }

    if (showShadowSheet) {
        IslandShadowOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showShadowSheet = false },
        )
    }

    if (showPulseShadowSheet) {
        IslandPulseShadowOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showPulseShadowSheet = false },
        )
    }

    if (showGlowSheet) {
        IslandGlowOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showGlowSheet = false },
        )
    }

    if (showBorderOutlineSheet) {
        IslandBorderOutlineOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showBorderOutlineSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandDurationSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current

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
            ConfigSliderItem(
                title = stringResource(R.string.island_timeout_title),
                modifier = Modifier.link("timeout"),
                value = (viewModel.islandTimeoutMs.longValue / 1000f),
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandTimeoutMs((it * 1000).toLong())
                },
                valueRange = 2f..60f,
                increment = 0.5f,
                iconRes = R.drawable.rounded_timer_24,
                valueFormatter = { "%.1fs".format(it) },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_timer_24,
                title = stringResource(R.string.island_timeout_after_marquee_title),
                modifier = Modifier.link("timeout_after_marquee"),
                isChecked = viewModel.isIslandTimeoutAfterMarquee.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandTimeoutAfterMarquee(checked)
                },
            )

            val infinityText = stringResource(R.string.island_timeout_infinity)
            ConfigSliderItem(
                title = stringResource(R.string.island_expanded_timeout_title),
                modifier = Modifier.link("expanded_timeout"),
                description = stringResource(R.string.island_expanded_timeout_desc),
                value = (viewModel.islandExpandedTimeoutMs.longValue / 1000f),
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandExpandedTimeoutMs((it * 1000).toLong())
                },
                valueRange = 0f..30f,
                increment = 1f,
                iconRes = R.drawable.rounded_schedule_24,
                valueFormatter = { if (it <= 0f) infinityText else "${it.toInt()}s" },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandBehaviorSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val previewSettings = remember { IslandSettings(context) }
    var showWhen by remember { mutableStateOf(previewSettings.getIslandShowWhen()) }
    var showInlinePeekInfo by remember { mutableStateOf(false) }
    if (showInlinePeekInfo) {
        InlinePeekInfoBottomSheet(onDismissRequest = { showInlinePeekInfo = false })
    }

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
            val peekStyle = viewModel.islandNotifPeekStyle.value
            val fullLabel = stringResource(R.string.island_notif_peek_style_full)
            val compactLabel = stringResource(R.string.island_notif_peek_style_compact)
            val expandedLabel = stringResource(R.string.island_notif_peek_style_expanded)
            Box(propagateMinConstraints = true, modifier = Modifier.fillMaxWidth().link("notif_condensed_info").background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
                Column() {
                    TranslatableText(
                        stringResId = R.string.island_notif_condensed_info_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SegmentedPicker(
                        items = listOf(
                            IslandSettings.ISLAND_NOTIF_PEEK_STYLE_FULL,
                            IslandSettings.ISLAND_NOTIF_PEEK_STYLE_COMPACT,
                            IslandSettings.ISLAND_NOTIF_PEEK_STYLE_EXPANDED,
                        ),
                        selectedItem = peekStyle,
                        onItemSelected = { viewModel.setIslandNotifPeekStyle(it) },
                        labelProvider = {
                            when (it) {
                                IslandSettings.ISLAND_NOTIF_PEEK_STYLE_COMPACT -> compactLabel
                                IslandSettings.ISLAND_NOTIF_PEEK_STYLE_EXPANDED -> expandedLabel
                                else -> fullLabel
                            }
                        },
                        title = R.string.island_notif_condensed_info_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            AnimatedVisibility(
                visible = peekStyle != IslandSettings.ISLAND_NOTIF_PEEK_STYLE_EXPANDED,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_arrows_outward_24,
                    title = stringResource(R.string.island_inline_peek_title),
                    modifier = Modifier.link("inline_peek"),
                    onInfoClick = { showInlinePeekInfo = true },
                    isChecked = viewModel.isIslandInlinePeek.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandInlinePeek(checked)
                    },
                )
            }
        }

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            Box(propagateMinConstraints = true, modifier = Modifier.fillMaxWidth().link("show_when").background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
                Column() {
                    TranslatableText(
                        stringResId = R.string.island_show_when_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    val showWhenOptions = listOf(
                        IslandSettings.ISLAND_SHOW_WHEN_UNLOCKED,
                        IslandSettings.ISLAND_SHOW_WHEN_SCREEN_ON,
                        IslandSettings.ISLAND_SHOW_WHEN_ALWAYS,
                    )
                    val showWhenLabels = mapOf(
                        IslandSettings.ISLAND_SHOW_WHEN_UNLOCKED to stringResource(R.string.island_show_when_unlocked),
                        IslandSettings.ISLAND_SHOW_WHEN_SCREEN_ON to stringResource(R.string.island_show_when_screen_on),
                        IslandSettings.ISLAND_SHOW_WHEN_ALWAYS to stringResource(R.string.island_show_when_always),
                    )
                    SegmentedPicker(
                        items = showWhenOptions,
                        selectedItem = showWhen,
                        onItemSelected = {
                            showWhen = it
                            previewSettings.setIslandShowWhen(it)
                        },
                        labelProvider = { showWhenLabels[it].orEmpty() },
                        title = R.string.island_show_when_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        IslandSettingsSection(R.string.island_section_hiding) {
            IconToggleItem(
                iconRes = R.drawable.rounded_visibility_off_24,
                title = stringResource(R.string.island_hide_in_owner_app_title),
                modifier = Modifier.link("hide_in_owner_app"),
                isChecked = viewModel.isIslandHideInOwnerApp.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandHideInOwnerApp(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_music_note_24,
                title = stringResource(R.string.island_hide_media_in_owner_app_title),
                modifier = Modifier.link("hide_media_in_owner_app"),
                isChecked = viewModel.isIslandHideInOwnerApp.value || viewModel.isIslandHideMediaInOwnerApp.value,
                enabled = !viewModel.isIslandHideInOwnerApp.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandHideMediaInOwnerApp(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_pinch_24,
                title = stringResource(R.string.island_hide_on_shade_title),
                modifier = Modifier.link("hide_on_shade"),
                isChecked = viewModel.isIslandHideOnShade.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandHideOnShade(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_fullscreen_portrait_24,
                title = stringResource(R.string.island_hide_in_fullscreen_title),
                modifier = Modifier.link("hide_in_fullscreen"),
                isChecked = !viewModel.isIslandKeepInFullscreen.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandKeepInFullscreen(!checked)
                },
            )
        }

        val bridge by SystemBridge.current.status.collectAsState()
        IslandSettingsSection(R.string.island_section_statusbar) {
            if (IslandBridgeContract.FEATURE_HEADS_UP in bridge.features) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_notifications_off_24,
                    title = stringResource(R.string.island_suppress_system_heads_up_title),
                    modifier = Modifier.link("suppress_system_heads_up"),
                    usesEssentials = true,
                    isChecked = viewModel.isIslandSuppressSystemHeadsUp.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandSuppressSystemHeadsUp(checked)
                    },
                )
            }

            IconToggleItem(
                iconRes = R.drawable.rounded_notifications_off_24,
                title = stringResource(R.string.island_hide_live_updates_title),
                modifier = Modifier.link("hide_live_updates"),
                isChecked = viewModel.isIslandHideLiveUpdates.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandHideLiveUpdates(checked)
                },
            )

            if (IslandBridgeContract.FEATURE_STATUS_BAR in bridge.features) {
                IslandHideIconsToggle()

                IconToggleItem(
                    iconRes = R.drawable.rounded_visibility_off_24,
                    title = stringResource(R.string.island_dynamic_hide_status_bar_title),
                    modifier = Modifier.link("dynamic_hide_status_bar"),
                    usesEssentials = true,
                    isChecked = viewModel.isIslandDynamicHideStatusBar.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandDynamicHideStatusBar(checked)
                    },
                )
            }
            IslandHost.current.extras.Settings(SettingsSlot.STATUS_BAR)
        }
    }
}

@Composable
fun IslandPreviewControls(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val previewSettings = remember { IslandSettings(context) }
    var previewRing by remember { mutableStateOf(false) }
    var previewStage by remember { mutableStateOf(IslandSettings.ISLAND_PREVIEW_STAGE_AUTO) }
    DisposableEffect(Unit) {
        onDispose {
            previewSettings.setIslandPreviewRingEnabled(false)
            previewSettings.setIslandPreviewStage(IslandSettings.ISLAND_PREVIEW_STAGE_AUTO)
        }
    }

    RoundedCardContainer(
        modifier = modifier,
        spacing = 2.dp,
        cornerRadius = 24.dp,
    ) {
        IconToggleItem(
            iconRes = R.drawable.rounded_circle_24,
            title = stringResource(R.string.island_preview_ring_title),
            modifier = Modifier.link("preview_ring"),
            isChecked = previewRing,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                previewRing = checked
                previewSettings.setIslandPreviewRingEnabled(checked)
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .link("preview_stage")
                .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
                .padding(top = 12.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_preview_stage_title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            val stages = listOf(
                IslandSettings.ISLAND_PREVIEW_STAGE_AUTO,
                IslandSettings.ISLAND_PREVIEW_STAGE_PEEK,
                IslandSettings.ISLAND_PREVIEW_STAGE_EXPANDED,
            )
            val stageLabels = mapOf(
                IslandSettings.ISLAND_PREVIEW_STAGE_AUTO to stringResource(R.string.island_preview_stage_auto),
                IslandSettings.ISLAND_PREVIEW_STAGE_PEEK to stringResource(R.string.island_preview_stage_peek),
                IslandSettings.ISLAND_PREVIEW_STAGE_EXPANDED to stringResource(R.string.island_preview_stage_expanded),
            )
            SegmentedPicker(
                items = stages,
                selectedItem = previewStage,
                onItemSelected = {
                    previewStage = it
                    previewSettings.setIslandPreviewStage(it)
                },
                labelProvider = { stageLabels[it].orEmpty() },
                title = R.string.island_preview_stage_title,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandNotificationSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val bubbleBridge by SystemBridge.current.status.collectAsState()
    val bubblesSupported = IslandBridgeContract.FEATURE_BUBBLES in bubbleBridge.features
    val context = LocalContext.current
    val view = LocalView.current
    var showFilterAppsSheet by remember { mutableStateOf(false) }
    var showExpandAppsSheet by remember { mutableStateOf(false) }
    var showSkipChatPicturesSheet by remember { mutableStateOf(false) }
    var showHubSheet by remember { mutableStateOf(false) }
    var lockedDisabled by remember {
        mutableStateOf(
            IslandSettings(context).getIslandLockMode("notifications") == IslandSettings.ISLAND_LOCK_UNLOCKED
        )
    }
    var concealed by remember {
        mutableStateOf(
            IslandSettings(context).getBoolean(IslandSettings.KEY_ISLAND_NOTIF_CONCEAL_LOCKED, false)
        )
    }
    val linePeekOn = viewModel.isIslandLineStageEnabled.value

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_notifications_unread_24,
                title = stringResource(R.string.island_notif_show_title),
                modifier = Modifier.link("notif_show"),
                isChecked = viewModel.isIslandShowNotifications.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandShowNotifications(checked)
                },
            )
        }

        IslandHost.current.extras.Settings(SettingsSlot.NOTIFICATIONS)

        IslandVisibilityOptions(
            "notifications",
            onLockModeChanged = { lockedDisabled = it == IslandSettings.ISLAND_LOCK_UNLOCKED },
        )

        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.outline_circle_notifications_24,
                title = stringResource(R.string.island_notif_hub_title),
                modifier = Modifier.link("notif_hub"),
                description = stringResource(R.string.island_notif_hub_desc),
                isChecked = viewModel.isIslandNotifHub.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNotifHub(checked)
                },
                onSettingsClick = { showHubSheet = true },
            )
        }

        IslandSettingsSection(R.string.island_notif_section_sources) {
            IconToggleItem(
                iconRes = R.drawable.rounded_filter_alt_24,
                title = stringResource(R.string.island_notif_filter_apps_title),
                modifier = Modifier.link("notif_filter_apps"),
                isChecked = viewModel.isIslandNotifFilterApps.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNotifFilterApps(checked)
                },
            )

            AnimatedVisibility(
                visible = viewModel.isIslandNotifFilterApps.value,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val includeLabel = stringResource(R.string.island_notif_filter_mode_include)
                val skipLabel = stringResource(R.string.island_notif_filter_mode_skip)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SegmentedPicker(
                        items = listOf(IslandSettings.ISLAND_NOTIF_FILTER_MODE_INCLUDE, IslandSettings.ISLAND_NOTIF_FILTER_MODE_SKIP),
                        selectedItem = viewModel.islandNotifFilterMode.value,
                        onItemSelected = { viewModel.setIslandNotifFilterMode(it) },
                        labelProvider = { if (it == IslandSettings.ISLAND_NOTIF_FILTER_MODE_SKIP) skipLabel else includeLabel },
                        title = R.string.island_notif_filter_apps_title,
                        modifier = Modifier.fillMaxWidth().link("notif_filter_mode"),
                    )
                    IconToggleItem(
                        iconRes = R.drawable.rounded_apps_24,
                        title = stringResource(R.string.action_select_apps),
                        modifier = Modifier.link("action_select_apps"),
                        showToggle = false,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showFilterAppsSheet = true
                        },
                    )
                }
            }

            IconToggleItem(
                iconRes = R.drawable.rounded_notifications_off_24,
                title = stringResource(R.string.island_notif_skip_silent_title),
                modifier = Modifier.link("notif_skip_silent"),
                description = stringResource(R.string.island_notif_skip_silent_desc),
                isChecked = viewModel.isIslandNotifSkipSilent.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNotifSkipSilent(checked)
                },
            )

            var bubbleGesture by remember { mutableStateOf(IslandSettings(context).getIslandNotifBubbleGesture()) }
            IslandModeDropdownItem(
                iconRes = R.drawable.rounded_bubble_24,
                title = stringResource(R.string.island_notif_bubble_open_title),
                modifier = Modifier.link("notif_bubble_gesture"),
                selected = bubbleGesture,
                options = listOf(
                    IslandSettings.ISLAND_NOTIF_BUBBLE_NEVER to stringResource(R.string.island_notif_bubble_open_never),
                    IslandSettings.ISLAND_NOTIF_BUBBLE_LONG_PRESS to stringResource(R.string.duo_action_long_press_title),
                    IslandSettings.ISLAND_NOTIF_BUBBLE_TAP to stringResource(R.string.duo_action_tap_title),
                ),
                onSelected = {
                    bubbleGesture = it
                    IslandSettings(context).setIslandNotifBubbleGesture(it)
                },
                enabled = bubblesSupported,
                usesEssentials = bubblesSupported,
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_schedule_24,
                title = stringResource(R.string.island_notif_show_time_title),
                modifier = Modifier.link("notif_show_time"),
                isChecked = viewModel.isIslandNotifShowTime.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNotifShowTime(checked)
                },
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_do_not_disturb_on_24,
                title = stringResource(R.string.island_notif_follow_dnd_title),
                modifier = Modifier.link("notif_follow_dnd"),
                description = stringResource(R.string.island_notif_follow_dnd_desc),
                isChecked = viewModel.isIslandNotifFollowDnd.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNotifFollowDnd(checked)
                },
            )
        }

        AnimatedVisibility(
            visible = linePeekOn,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            IslandSettingsSection(R.string.island_notif_section_heads_up) {
                val peekStyle = viewModel.islandNotifPeekStyle.value
                AnimatedVisibility(
                    visible = peekStyle == IslandSettings.ISLAND_NOTIF_PEEK_STYLE_EXPANDED,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    IslandPrefToggle(
                        settingKey = IslandSettings.KEY_ISLAND_NOTIF_PEEK_ON_LANDSCAPE,
                        iconRes = R.drawable.rounded_mobile_rotate_24,
                        title = stringResource(R.string.island_notif_peek_on_landscape_title),
                    )
                }

                AnimatedVisibility(
                    visible = peekStyle != IslandSettings.ISLAND_NOTIF_PEEK_STYLE_EXPANDED,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_apps_24,
                        title = stringResource(R.string.island_notif_expand_apps_title),
                        modifier = Modifier.link("notif_expand_apps"),
                        showToggle = false,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showExpandAppsSheet = true
                        },
                    )
                }

                IconToggleItem(
                    iconRes = R.drawable.rounded_person_24,
                    title = stringResource(R.string.island_notif_skip_chat_pictures_title),
                    modifier = Modifier.link("notif_skip_chat_pictures"),
                    showToggle = false,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        showSkipChatPicturesSheet = true
                    },
                )
            }
        }

        IslandSettingsSection(R.string.island_notif_section_in_island) {
            if (viewModel.isIslandSecondaryBubble.value) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_bubble_24,
                    title = stringResource(R.string.island_media_bubble_title),
                    modifier = Modifier.link("notif_bubble"),
                    isChecked = viewModel.isIslandNotifBubble.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifBubble(checked)
                    },
                )
            }

            IconToggleItem(
                iconRes = R.drawable.outline_circle_notifications_24,
                title = stringResource(R.string.island_notif_queue_title),
                modifier = Modifier.link("notif_queue"),
                description = stringResource(R.string.island_notif_queue_desc),
                isChecked = viewModel.isIslandNotifQueue.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandNotifQueue(checked)
                },
                enabled = !viewModel.isIslandNotifHub.value,
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_notifications_unread_24,
                title = stringResource(R.string.island_catch_up_title),
                modifier = Modifier.link("catch_up"),
                description = stringResource(R.string.island_catch_up_desc),
                isChecked = viewModel.isIslandCatchUpEnabled.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandCatchUpEnabled(checked)
                },
                enabled = !viewModel.isIslandNotifHub.value,
            )

            AnimatedVisibility(
                visible = viewModel.isIslandCatchUpEnabled.value,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val infinityText = stringResource(R.string.island_timeout_infinity)
                ConfigSliderItem(
                    title = stringResource(R.string.island_catch_up_timeout_title),
                    modifier = Modifier.link("catch_up_timeout"),
                    value = catchUpStepIndex(viewModel.islandCatchUpTimeoutMs.longValue).toFloat(),
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandCatchUpTimeoutMs(
                            CATCH_UP_STEPS_MS[it.toInt().coerceIn(CATCH_UP_STEPS_MS.indices)]
                        )
                    },
                    valueRange = 0f..CATCH_UP_STEPS_MS.lastIndex.toFloat(),
                    increment = 1f,
                    iconRes = R.drawable.rounded_timer_24,
                    valueFormatter = {
                        formatCatchUp(
                            CATCH_UP_STEPS_MS[it.toInt().coerceIn(CATCH_UP_STEPS_MS.indices)],
                            infinityText,
                        )
                    },
                )
            }
        }

        IslandSettingsSection(R.string.island_otp_section) {
            val otpEnabled = viewModel.isIslandOtpEnabled.value
            IconToggleItem(
                iconRes = R.drawable.rounded_vpn_key_24,
                title = stringResource(R.string.island_otp_enabled_title),
                modifier = Modifier.link("otp_enabled"),
                isChecked = otpEnabled,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandOtpEnabled(checked)
                },
            )
            if (otpEnabled) IslandHost.current.extras.Settings(SettingsSlot.OTP)
            AnimatedVisibility(
                visible = otpEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_OTP_TAP_TO_COPY,
                    iconRes = R.drawable.rounded_content_copy_24,
                    title = stringResource(R.string.island_otp_tap_to_copy_title),
                    defaultValue = true,
                )
            }
            AnimatedVisibility(
                visible = otpEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_OTP_DISMISS_AFTER_COPY,
                    iconRes = R.drawable.rounded_check_circle_24,
                    title = stringResource(R.string.island_otp_dismiss_after_copy_title),
                )
            }
            AnimatedVisibility(
                visible = otpEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                ConfigSliderItem(
                    title = stringResource(R.string.island_otp_timeout_title),
                    modifier = Modifier.link("otp_timeout"),
                    value = OTP_TIMEOUT_STEPS_MS.indexOfClosest(viewModel.islandOtpTimeoutMs.longValue).toFloat(),
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandOtpTimeoutMs(OTP_TIMEOUT_STEPS_MS[it.toInt().coerceIn(OTP_TIMEOUT_STEPS_MS.indices)])
                    },
                    valueRange = 0f..OTP_TIMEOUT_STEPS_MS.lastIndex.toFloat(),
                    increment = 1f,
                    iconRes = R.drawable.rounded_timer_24,
                    valueFormatter = { formatCatchUp(OTP_TIMEOUT_STEPS_MS[it.toInt().coerceIn(OTP_TIMEOUT_STEPS_MS.indices)], "") },
                )
            }
            AnimatedVisibility(
                visible = otpEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_OTP_BYPASS_FILTER,
                    iconRes = R.drawable.rounded_filter_alt_24,
                    title = stringResource(R.string.island_otp_bypass_filter_title),
                    defaultValue = true,
                )
            }
        }

        val showsWhileLocked = rememberIslandShowsWhileLocked()
        AnimatedVisibility(
            visible = showsWhileLocked && !lockedDisabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
        IslandSettingsSection(R.string.island_notif_section_lock_screen) {
            run {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    IslandPrefToggle(
                        settingKey = IslandSettings.KEY_ISLAND_NOTIF_CONCEAL_LOCKED,
                        iconRes = R.drawable.rounded_visibility_off_24,
                        title = stringResource(R.string.island_notif_conceal_locked_title),
                        onChanged = { concealed = it },
                    )
                    AnimatedVisibility(
                        visible = concealed,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        IslandPrefToggle(
                            settingKey = IslandSettings.KEY_ISLAND_NOTIF_CONCEAL_CHAT_PICTURES,
                            iconRes = R.drawable.rounded_person_24,
                            title = stringResource(R.string.island_notif_conceal_chat_pictures_title),
                        )
                    }
                }
            }
        }
        }
    }

    if (showHubSheet) {
        IslandNotificationHubOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showHubSheet = false },
        )
    }

    if (showExpandAppsSheet) {
        AppSelectionSheet(
            title = stringResource(R.string.island_notif_expand_apps_title),
            onDismissRequest = { showExpandAppsSheet = false },
            onLoadApps = { viewModel.loadIslandNotifExpandApps() },
            onSaveApps = { _, apps -> viewModel.saveIslandNotifExpandApps(apps) },
            onAppToggle = { _, pkg, enabled -> viewModel.updateIslandNotifExpandApp(pkg, enabled) },
            context = context,
        )
    }

    if (showSkipChatPicturesSheet) {
        AppSelectionSheet(
            title = stringResource(R.string.island_notif_skip_chat_pictures_title),
            onDismissRequest = { showSkipChatPicturesSheet = false },
            onLoadApps = { viewModel.loadIslandNotifSkipChatPictureApps() },
            onSaveApps = { _, apps -> viewModel.saveIslandNotifSkipChatPictureApps(apps) },
            onAppToggle = { _, pkg, enabled -> viewModel.updateIslandNotifSkipChatPictureApp(pkg, enabled) },
            context = context,
        )
    }

    if (showFilterAppsSheet) {
        AppSelectionSheet(
            title = stringResource(R.string.island_notif_filter_apps_title),
            onDismissRequest = { showFilterAppsSheet = false },
            onLoadApps = { viewModel.loadIslandNotifFilterApps() },
            onSaveApps = { _, apps -> viewModel.saveIslandNotifFilterApps(apps) },
            onAppToggle = { _, pkg, enabled -> viewModel.updateIslandNotifFilterApp(pkg, enabled) },
            categoryPicker = remember {
                AppCategoryPicker(
                    loadCategories = { viewModel.loadNotificationCategories(context, it) },
                    loadSelection = { viewModel.loadIslandNotifFilterCategories() },
                    onSelectionChange = { viewModel.saveIslandNotifFilterCategories(it) },
                )
            },
            context = context,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandMediaSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showSkipAppsSheet by remember { mutableStateOf(false) }
    var showButtonsSheet by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        IslandVisibilityOptions("media")
        Box(propagateMinConstraints = true, modifier = Modifier) {
            Column(            verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TranslatableText(
                    stringResId = R.string.island_media_player_style_title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
                MediaPlayerStylePicker(
                    selected = viewModel.islandMediaPlayerStyle.value,
                    onSelect = viewModel::setIslandMediaPlayerStyle,
                    modifier = Modifier.link("media_player_style"),
                )
            }
        }
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            AnimatedVisibility(
                visible = viewModel.isIslandLineStageEnabled.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_music_note_24,
                    title = stringResource(R.string.island_media_peek_song_change_title),
                    modifier = Modifier.link("media_peek_song_change"),
                    isChecked = viewModel.isIslandMediaPeekSongChange.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandMediaPeekSongChange(checked)
                    },
                )
            }
            IconToggleItem(
                iconRes = R.drawable.rounded_pause_24,
                title = stringResource(R.string.island_media_keep_when_paused_title),
                modifier = Modifier.link("media_keep_when_paused"),
                isChecked = viewModel.isIslandMediaKeepWhenPaused.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandMediaKeepWhenPaused(checked)
                },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_palette_24,
                title = stringResource(R.string.island_media_use_art_color_title),
                modifier = Modifier.link("media_use_art_color"),
                isChecked = viewModel.isIslandMediaUseArtColor.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandMediaUseArtColor(checked)
                },
            )
        }
        if (viewModel.isIslandSecondaryBubble.value) {
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_bubble_24,
                    title = stringResource(R.string.island_media_bubble_title),
                    modifier = Modifier.link("media_bubble"),
                    isChecked = viewModel.isIslandMediaBubble.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandMediaBubble(checked)
                    },
                )
                AnimatedVisibility(
                    visible = viewModel.isIslandMediaBubble.value,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AnimatedVisibility(
                            visible = viewModel.isIslandExpandedBubbles.value,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            IconToggleItem(
                                iconRes = R.drawable.rounded_image_24,
                                title = stringResource(R.string.island_media_bubble_fill_art_title),
                                modifier = Modifier.link("media_bubble_fill_art"),
                                isChecked = viewModel.isIslandMediaBubbleFillArt.value,
                                onCheckedChange = { checked ->
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    viewModel.setIslandMediaBubbleFillArt(checked)
                                },
                            )
                        }
                    }
                }
            }
        } else {
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_bubble_24,
                    title = stringResource(R.string.island_media_wide_pill_title),
                    modifier = Modifier.link("media_wide_pill"),
                    isChecked = viewModel.isIslandMediaWidePill.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandMediaWidePill(checked)
                    },
                )
            }
        }
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            IconToggleItem(
                iconRes = R.drawable.rounded_push_pin_24,
                title = stringResource(R.string.island_media_keep_expanded_title),
                modifier = Modifier.link("media_keep_expanded"),
                isChecked = viewModel.isIslandMediaKeepExpanded.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandMediaKeepExpanded(checked)
                },
            )
        }
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            IconToggleItem(
                iconRes = R.drawable.rounded_widgets_24,
                title = stringResource(R.string.island_media_buttons_title),
                modifier = Modifier.link("media_buttons", LinkOpener.CLICK),
                showToggle = false,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    showButtonsSheet = true
                },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_apps_24,
                title = stringResource(R.string.duo_media_skip_apps_title),
                modifier = Modifier.link("media_skip_apps"),
                showToggle = false,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    showSkipAppsSheet = true
                },
            )
        }
    }

    if (showButtonsSheet) {
        IslandMediaButtonsBottomSheet(onDismissRequest = { showButtonsSheet = false })
    }

    if (showSkipAppsSheet) {
        AppSelectionSheet(
            title = stringResource(R.string.duo_media_skip_apps_title),
            onDismissRequest = { showSkipAppsSheet = false },
            onLoadApps = { viewModel.loadIslandMediaApps(it) },
            onSaveApps = { ctx, apps -> viewModel.saveIslandMediaApps(ctx, apps) },
            onAppToggle = { ctx, pkg, enabled -> viewModel.updateIslandMediaAppEnabled(ctx, pkg, enabled) },
            context = context,
        )
    }
}

@Composable
internal fun IslandSettingsSection(titleRes: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TranslatableText(
            stringResId = titleRes,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
            content = content,
        )
    }
}

private val CATCH_UP_STEPS_MS =
    longArrayOf(5_000, 10_000, 15_000, 20_000, 30_000, 45_000, 60_000, 120_000, 180_000, 300_000, 600_000, 900_000, 0)

private val OTP_TIMEOUT_STEPS_MS = longArrayOf(15_000, 30_000, 60_000, 120_000, 180_000, 300_000)

private fun LongArray.indexOfClosest(ms: Long): Int = indices.minBy { abs(this[it] - ms) }

private fun catchUpStepIndex(ms: Long): Int =
    if (ms <= 0L) CATCH_UP_STEPS_MS.lastIndex
    else CATCH_UP_STEPS_MS.indices.filter { CATCH_UP_STEPS_MS[it] > 0 }.minBy { abs(CATCH_UP_STEPS_MS[it] - ms) }

private fun formatCatchUp(ms: Long, infinityText: String): String =
    when {
        ms <= 0L -> infinityText
        ms < 60_000 -> "${ms / 1000}s"
        else -> "${ms / 60_000}m"
    }
