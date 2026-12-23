package com.sameerasw.island.ui.features.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

@Composable
fun IslandNotchSettingsUI(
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
                iconRes = R.drawable.rounded_vertical_align_top_24,
                title = stringResource(R.string.island_bond_edge_title),
                modifier = Modifier.link("bond_edge"),
                isChecked = viewModel.isIslandBondEdge.value,
                enabled = viewModel.isIslandKeepOnLandscape.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBondEdge(checked)
                },
            )

            ConfigSliderItem(
                title = stringResource(R.string.island_bond_scale_title),
                modifier = Modifier.link("bond_scale"),
                value = viewModel.islandBondScale.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandBondScale(it)
                },
                valueRange = 0.1f..3f,
                increment = 0.05f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = { "%.2fx".format(it) },
                allowDecimals = true,
            )

            IconToggleItem(
                iconRes = R.drawable.rounded_vertical_align_top_24,
                title = stringResource(R.string.island_always_bond_title),
                modifier = Modifier.link("always_bond"),
                isChecked = viewModel.isIslandAlwaysBond.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandAlwaysBond(checked)
                },
            )

            AnimatedVisibility(
                visible = viewModel.isIslandAlwaysBond.value,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_arrows_outward_24,
                    title = stringResource(R.string.island_bond_keep_gap_title),
                    modifier = Modifier.link("bond_keep_gap"),
                    isChecked = viewModel.isIslandBondKeepGap.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandBondKeepGap(checked)
                    },
                )
            }
        }
    }
}
