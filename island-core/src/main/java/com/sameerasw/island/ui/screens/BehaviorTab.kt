package com.sameerasw.island.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.ui.core.cards.FeatureCard
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.features.display.ISLAND_SUB_PAGES
import com.sameerasw.island.ui.links.linkTo
import com.sameerasw.island.ui.navigation.IslandRoute
import com.sameerasw.island.ui.navigation.LinkPlace

@Composable
fun BehaviorTab(selectedPage: String?, onOpenPage: (String) -> Unit) {
    RoundedCardContainer(modifier = Modifier.padding(16.dp)) {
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
}
