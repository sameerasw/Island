package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandShadowOptionsBottomSheet(
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
    showWhen: Boolean = true,
) {
    val view = LocalView.current

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = if (showWhen) R.string.island_shadow_title else R.string.duo_shadow_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                val alwaysLabel = stringResource(R.string.island_shadow_when_always)
                val compactLabel = stringResource(R.string.island_shadow_when_compact)
                val expandedLabel = stringResource(R.string.island_shadow_when_expanded)
                if (showWhen) {
                    SegmentedPicker(
                        items = listOf(
                            IslandSettings.ISLAND_SHADOW_WHEN_ALWAYS,
                            IslandSettings.ISLAND_SHADOW_WHEN_COMPACT,
                            IslandSettings.ISLAND_SHADOW_WHEN_EXPANDED,
                        ),
                        selectedItem = viewModel.islandShadowWhen.value,
                        onItemSelected = { viewModel.setIslandShadowWhen(it) },
                        labelProvider = {
                            when (it) {
                                IslandSettings.ISLAND_SHADOW_WHEN_COMPACT -> compactLabel
                                IslandSettings.ISLAND_SHADOW_WHEN_EXPANDED -> expandedLabel
                                else -> alwaysLabel
                            }
                        },
                        title = R.string.island_shadow_when_title,
                        modifier = Modifier.fillMaxWidth().link("shadow_when"),
                    )
                }

                ConfigSliderItem(
                    title = stringResource(R.string.island_shadow_blur_title),
                    modifier = Modifier.link("shadow_blur"),
                    value = viewModel.islandShadowBlur.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandShadowBlur(it)
                    },
                    valueRange = 0f..48f,
                    increment = 1f,
                    iconRes = R.drawable.rounded_blur_on_24,
                    valueFormatter = { "${it.toInt()} dp" },
                )

                ConfigSliderItem(
                    title = stringResource(R.string.island_shadow_spread_title),
                    modifier = Modifier.link("shadow_spread"),
                    value = viewModel.islandShadowSpread.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandShadowSpread(it)
                    },
                    valueRange = 0f..24f,
                    increment = 1f,
                    iconRes = R.drawable.rounded_magnify_fullscreen_24,
                    valueFormatter = { "${it.toInt()} dp" },
                )

                ConfigSliderItem(
                    title = stringResource(R.string.island_shadow_offset_y_title),
                    modifier = Modifier.link("shadow_offset_y"),
                    value = viewModel.islandShadowOffsetY.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandShadowOffsetY(it)
                    },
                    valueRange = -8f..16f,
                    increment = 1f,
                    iconRes = R.drawable.rounded_screenshot_region_24,
                    valueFormatter = { "${it.toInt()} dp" },
                )

                ConfigSliderItem(
                    title = stringResource(R.string.island_shadow_opacity_title),
                    modifier = Modifier.link("shadow_opacity"),
                    value = viewModel.islandShadowOpacity.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandShadowOpacity(it)
                    },
                    valueRange = 0.1f..1f,
                    increment = 0.02f,
                    iconRes = R.drawable.rounded_invert_colors_24,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                )

                IconToggleItem(
                    iconRes = R.drawable.rounded_palette_24,
                    title = stringResource(R.string.island_shadow_dynamic_title),
                    modifier = Modifier.link("shadow_dynamic"),
                    isChecked = viewModel.isIslandShadowDynamic.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandShadowDynamic(it)
                    },
                )

                IconToggleItem(
                    iconRes = R.drawable.rounded_invert_colors_24,
                    title = stringResource(R.string.island_shadow_invert_dark_title),
                    modifier = Modifier.link("shadow_invert_dark"),
                    isChecked = viewModel.isIslandShadowInvertDark.value,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandShadowInvertDark(it)
                    },
                )
            }
        }
    }
}
