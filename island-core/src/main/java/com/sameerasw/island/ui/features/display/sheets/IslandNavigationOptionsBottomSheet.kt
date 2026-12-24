package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.island.ui.core.cards.ConfigPickerItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

private val EXPAND_DISTANCE_OPTIONS = listOf(0, 50, 100, 200, 500)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandNavigationOptionsBottomSheet(
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current

    @Composable
    fun distanceLabel(meters: Int) =
        if (meters == 0) stringResource(R.string.island_navigation_expand_off) else stringResource(R.string.island_navigation_expand_meters, meters)

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_navigation_options_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .link("navigation_on_new")
                        .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
                        .padding(top = 12.dp),
                ) {
                    TranslatableText(
                        stringResId = R.string.island_navigation_on_new_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    TranslatableText(
                        stringResId = R.string.island_navigation_on_new_desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    val linePeekOn = viewModel.isIslandLineStageEnabled.value
                    val labels = buildMap {
                        put(IslandSettings.ISLAND_NAVIGATION_ON_NEW_EXPAND, stringResource(R.string.island_navigation_on_new_expand))
                        if (linePeekOn) put(IslandSettings.ISLAND_NAVIGATION_ON_NEW_PEEK, stringResource(R.string.island_navigation_on_new_peek))
                        put(IslandSettings.ISLAND_NAVIGATION_ON_NEW_OFF, stringResource(R.string.island_navigation_expand_off))
                    }
                    val onNew = viewModel.islandNavigationOnNew.value
                    SegmentedPicker(
                        items = labels.keys.toList(),
                        selectedItem = if (!linePeekOn && onNew == IslandSettings.ISLAND_NAVIGATION_ON_NEW_PEEK) IslandSettings.ISLAND_NAVIGATION_ON_NEW_EXPAND else onNew,
                        onItemSelected = { viewModel.setIslandNavigationOnNew(it) },
                        labelProvider = { labels[it].orEmpty() },
                        title = R.string.island_navigation_on_new_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ConfigPickerItem(
                    title = stringResource(R.string.island_navigation_expand_title),
                    selectedValue = distanceLabel(viewModel.islandNavigationExpandDistance.intValue),
                    iconRes = R.drawable.rounded_magnify_fullscreen_24,
                    modifier = Modifier.fillMaxWidth().link("navigation_expand"),
                ) {
                    EXPAND_DISTANCE_OPTIONS.forEach { meters ->
                        SegmentedDropdownMenuItem(
                            text = { Text(distanceLabel(meters)) },
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandNavigationExpandDistance(meters)
                            },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = viewModel.isIslandLineStageEnabled.value,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    IconToggleItem(
                        iconRes = R.drawable.round_navigation_24,
                        title = stringResource(R.string.island_navigation_peek_after_expand_title),
                        modifier = Modifier.link("navigation_peek_after_expand"),
                        isChecked = viewModel.isIslandNavigationPeekAfterExpand.value,
                        onCheckedChange = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandNavigationPeekAfterExpand(it)
                        },
                    )
                }

                IconToggleItem(
                    iconRes = R.drawable.rounded_directions_car_24,
                    title = stringResource(R.string.island_navigation_hide_while_driving_title),
                    modifier = Modifier.link("navigation_hide_while_driving"),
                    isChecked = viewModel.isIslandNavigationHideWhileDriving.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNavigationHideWhileDriving(it)
                    },
                )

                IconToggleItem(
                    iconRes = R.drawable.rounded_visibility_off_24,
                    title = stringResource(R.string.island_navigation_hide_in_app_title),
                    modifier = Modifier.link("navigation_hide_in_app"),
                    isChecked = viewModel.isIslandNavigationHideInApp.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNavigationHideInApp(it)
                    },
                )
            }
            IslandVisibilityOptions("navigation")
        }
    }
}
