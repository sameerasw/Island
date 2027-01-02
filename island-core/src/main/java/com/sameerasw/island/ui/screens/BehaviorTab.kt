package com.sameerasw.island.ui.screens

import com.sameerasw.island.viewmodels.IslandViewModel
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.ui.core.cards.IconToggleItem
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.ui.core.cards.FeatureCard
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.features.display.ISLAND_STATUSBAR_PAGE
import com.sameerasw.island.ui.features.display.ISLAND_SUB_PAGES
import com.sameerasw.island.ui.links.linkTo
import com.sameerasw.island.ui.navigation.IslandRoute
import com.sameerasw.island.ui.navigation.LinkPlace

@Composable
fun BehaviorTab(viewModel: IslandViewModel, selectedPage: String?, onOpenPage: (String) -> Unit) {
    val view = LocalView.current
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RoundedCardContainer {
            ISLAND_SUB_PAGES.forEach { (id, titleRes, iconRes) ->
                FeatureCard(
                    title = stringResource(titleRes),
                    iconRes = iconRes,
                    modifier = LinkPlace.of(IslandRoute.Page(id))?.let { Modifier.linkTo(it.path) } ?: Modifier,
                    onClick = { onOpenPage(id) },
                    isSelected = id == selectedPage,
                )
            }
        }
        RoundedCardContainer {
            val (id, titleRes, iconRes) = ISLAND_STATUSBAR_PAGE
            IconToggleItem(
                iconRes = iconRes,
                title = stringResource(titleRes),
                modifier = LinkPlace.of(IslandRoute.Page(id))?.let { Modifier.linkTo(it.path) } ?: Modifier,
                isChecked = viewModel.isIslandStatusBarReplicate.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandStatusBarReplicate(checked)
                },
                onClick = { onOpenPage(id) },
            )
        }
    }
}
