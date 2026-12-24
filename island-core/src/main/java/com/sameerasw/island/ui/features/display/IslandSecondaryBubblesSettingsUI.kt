package com.sameerasw.island.ui.features.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

@Composable
fun IslandSecondaryBubblesSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IslandPreviewControls()

        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            IconToggleItem(
                iconRes = R.drawable.rounded_notifications_unread_24,
                title = stringResource(R.string.island_secondary_bubble_title),
                modifier = Modifier.link("secondary_bubble"),
                isChecked = viewModel.isIslandSecondaryBubble.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandSecondaryBubble(checked)
                },
            )

            val sideEnabled = viewModel.islandCameraPosition.value == IslandSettings.ISLAND_CAMERA_POSITION_CENTER
            val sideLeftLabel = stringResource(R.string.island_camera_position_left)
            val sideRightLabel = stringResource(R.string.island_camera_position_right)
            Box(propagateMinConstraints = true, modifier = Modifier.fillMaxWidth().link("secondary_bubble_side").background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp).alpha(if (sideEnabled) 1f else 0.38f)) {
                Column() {
                    TranslatableText(
                        stringResId = R.string.island_secondary_bubble_side_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SegmentedPicker(
                        items = listOf(
                            IslandSettings.ISLAND_CAMERA_POSITION_LEFT,
                            IslandSettings.ISLAND_CAMERA_POSITION_RIGHT,
                        ),
                        selectedItem = viewModel.islandSecondaryBubbleSide.value,
                        onItemSelected = { if (sideEnabled) viewModel.setIslandSecondaryBubbleSide(it) },
                        labelProvider = { if (it == IslandSettings.ISLAND_CAMERA_POSITION_RIGHT) sideRightLabel else sideLeftLabel },
                        title = R.string.island_secondary_bubble_side_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            val autoLabel = stringResource(R.string.island_notif_hub_icons_auto)
            ConfigSliderItem(
                title = stringResource(R.string.island_secondary_bubbles_count_title),
                modifier = Modifier.link("secondary_bubbles_count"),
                value = viewModel.islandNotifHubIcons.intValue.toFloat(),
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandNotifHubIcons(it.toInt())
                },
                valueRange = 0f..8f,
                increment = 1f,
                iconRes = R.drawable.rounded_notifications_unread_24,
                valueFormatter = { if (it.toInt() == 0) autoLabel else it.toInt().toString() },
            )

            val otherSide = if (viewModel.islandSecondaryBubbleSide.value == IslandSettings.ISLAND_CAMERA_POSITION_RIGHT) sideLeftLabel else sideRightLabel
            IconToggleItem(
                iconRes = R.drawable.rounded_swipe_right_alt_24,
                modifier = Modifier.link("move_live_activities"),
                title = stringResource(R.string.island_move_live_activities_title, otherSide.lowercase()),
                isChecked = viewModel.isIslandSecondaryBubbleSplit.value || viewModel.isIslandExpandedBubbles.value,
                enabled = viewModel.isIslandSecondaryBubble.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandMoveLiveActivities(checked)
                },
            )
            val recentLabel = stringResource(R.string.island_live_order_recent)
            val priorityLabel = stringResource(R.string.island_live_order_priority)
            AnimatedVisibility(
                visible = viewModel.isIslandSecondaryBubbleSplit.value || viewModel.isIslandExpandedBubbles.value,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                SegmentedPicker(
                    items = listOf(IslandSettings.ISLAND_LIVE_ORDER_RECENT, IslandSettings.ISLAND_LIVE_ORDER_PRIORITY),
                    selectedItem = viewModel.islandLiveOrder.value,
                    onItemSelected = { viewModel.setIslandLiveOrder(it) },
                    labelProvider = { if (it == IslandSettings.ISLAND_LIVE_ORDER_PRIORITY) priorityLabel else recentLabel },
                    title = R.string.island_live_order_title,
                    modifier = Modifier.fillMaxWidth().link("live_order"),
                )
            }
        }
    }
}
