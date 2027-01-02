package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.QueueOverflow
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandNotificationHubOptionsBottomSheet(
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val themedAppIcons = remember { IslandSettings(context).getBoolean(IslandSettings.KEY_ISLAND_THEMED_APP_ICONS, false) }
    val settings = remember { IslandSettings(context) }
    var shadeTheme by remember { mutableStateOf(settings.getIslandShadeTheme()) }

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_notif_hub_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                val dynamicLabel = stringResource(R.string.island_notif_hub_order_dynamic)
                val priorityLabel = stringResource(R.string.island_notif_hub_order_priority)
                val recentLabel = stringResource(R.string.island_notif_hub_order_recent)
                SegmentedPicker(
                    items = listOf(
                        IslandSettings.ISLAND_NOTIF_HUB_ORDER_DYNAMIC,
                        IslandSettings.ISLAND_NOTIF_HUB_ORDER_PRIORITY,
                        IslandSettings.ISLAND_NOTIF_HUB_ORDER_RECENT,
                    ),
                    selectedItem = viewModel.islandNotifHubOrder.value,
                    onItemSelected = { viewModel.setIslandNotifHubOrder(it) },
                    labelProvider = {
                        when (it) {
                            IslandSettings.ISLAND_NOTIF_HUB_ORDER_PRIORITY -> priorityLabel
                            IslandSettings.ISLAND_NOTIF_HUB_ORDER_RECENT -> recentLabel
                            else -> dynamicLabel
                        }
                    },
                    title = R.string.island_notif_hub_order_title,
                    modifier = Modifier.fillMaxWidth().link("notif_hub_order"),
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_notifications_off_24,
                    title = stringResource(R.string.island_notif_hub_include_silent),
                    modifier = Modifier.link("notif_hub_include_silent"),
                    isChecked = viewModel.isIslandNotifHubIncludeSilent.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifHubIncludeSilent(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_apps_24,
                    title = stringResource(R.string.island_notif_hub_group_apps),
                    modifier = Modifier.link("notif_hub_group_apps"),
                    isChecked = viewModel.isIslandNotifHubGroupByApps.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifHubGroupByApps(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_check_24,
                    title = stringResource(R.string.island_notif_force_dismiss_on_open),
                    modifier = Modifier.link("notif_force_dismiss_on_open"),
                    isChecked = viewModel.isIslandNotifForceDismissOnOpen.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifForceDismissOnOpen(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_person_24,
                    title = stringResource(R.string.island_notif_hub_chat_pictures),
                    modifier = Modifier.link("notif_hub_chat_pictures"),
                    isChecked = viewModel.isIslandNotifHubPreferChatPictures.value,
                    enabled = !(viewModel.isIslandNotifThemedBubble.value && themedAppIcons),
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifHubPreferChatPictures(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_invert_colors_24,
                    title = stringResource(R.string.island_notif_themed_bubble_title),
                    modifier = Modifier.link("notif_themed_bubble"),
                    description = if (themedAppIcons) null else stringResource(R.string.island_notif_themed_bubble_needs_themed_icons),
                    isChecked = viewModel.isIslandNotifThemedBubble.value && themedAppIcons,
                    enabled = themedAppIcons,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifThemedBubble(it)
                    },
                )
            }

            TranslatableText(
                stringResId = R.string.island_notif_shade_section,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                val shadeAutoLabel = stringResource(R.string.duo_outline_color_auto)
                val shadeLightLabel = stringResource(R.string.duo_outline_color_light)
                val shadeDarkLabel = stringResource(R.string.duo_outline_color_dark)
                SegmentedPicker(
                    items = listOf(
                        IslandSettings.ISLAND_SHADE_THEME_AUTO,
                        IslandSettings.ISLAND_SHADE_THEME_LIGHT,
                        IslandSettings.ISLAND_SHADE_THEME_DARK,
                    ),
                    selectedItem = shadeTheme,
                    onItemSelected = {
                        shadeTheme = it
                        settings.setIslandShadeTheme(it)
                    },
                    labelProvider = {
                        when (it) {
                            IslandSettings.ISLAND_SHADE_THEME_AUTO -> shadeAutoLabel
                            IslandSettings.ISLAND_SHADE_THEME_LIGHT -> shadeLightLabel
                            else -> shadeDarkLabel
                        }
                    },
                    title = R.string.island_shade_theme_title,
                    modifier = Modifier.fillMaxWidth().link("shade_theme"),
                )
                ConfigSliderItem(
                    title = stringResource(R.string.island_notif_dismiss_elasticity),
                    modifier = Modifier.link("notif_dismiss_elasticity"),
                    value = viewModel.islandNotifDismissElasticity.floatValue,
                    onValueChange = {
                        HapticUtil.performSliderHaptic(view)
                        viewModel.setIslandNotifDismissElasticity(it)
                    },
                    valueRange = 0f..2f,
                    increment = 0.1f,
                    iconRes = R.drawable.rounded_notifications_off_24,
                    valueFormatter = { "%.0f%%".format(it * 100) },
                )
                ConfigSliderItem(
                    title = stringResource(R.string.island_notif_preview_lines_title),
                    modifier = Modifier.link("notif_preview_lines"),
                    value = viewModel.islandNotifPreviewLines.intValue.toFloat(),
                    onValueChange = {
                        HapticUtil.performSliderHaptic(view)
                        viewModel.setIslandNotifPreviewLines(it.toInt())
                    },
                    valueRange = 1f..5f,
                    increment = 1f,
                    iconRes = R.drawable.rounded_format_size_24,
                    valueFormatter = { "${it.toInt()}" },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_keyboard_arrow_down_24,
                    title = stringResource(R.string.island_notif_tap_to_expand),
                    modifier = Modifier.link("notif_tap_to_expand"),
                    isChecked = viewModel.isIslandNotifTapToExpand.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifTapToExpand(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.rounded_apps_24,
                    title = stringResource(R.string.island_notif_summaries),
                    modifier = Modifier.link("notif_summaries"),
                    isChecked = viewModel.isIslandNotifSummaries.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifSummaries(it)
                    },
                )
                IconToggleItem(
                    iconRes = R.drawable.ic_undo,
                    title = stringResource(R.string.island_notif_dismissal_undo),
                    modifier = Modifier.link("notif_dismissal_undo"),
                    isChecked = viewModel.isIslandNotifDismissalUndo.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNotifDismissalUndo(it)
                    },
                )
            }

            TranslatableText(
                stringResId = R.string.island_notif_hub_overflow_title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                val numberLabel = stringResource(R.string.island_notif_hub_overflow_number)
                val dotLabel = stringResource(R.string.island_notif_hub_overflow_dot)
                val noneLabel = stringResource(R.string.island_notif_hub_overflow_none)
                SegmentedPicker(
                    items = QueueOverflow.entries.toList(),
                    selectedItem = viewModel.islandNotifHubOverflow.value,
                    onItemSelected = { viewModel.setIslandNotifHubOverflow(it) },
                    labelProvider = {
                        when (it) {
                            QueueOverflow.Dot -> dotLabel
                            QueueOverflow.None -> noneLabel
                            else -> numberLabel
                        }
                    },
                    title = R.string.island_notif_hub_overflow_title,
                    modifier = Modifier.fillMaxWidth().link("notif_hub_overflow"),
                )
            }
        }
    }
}
