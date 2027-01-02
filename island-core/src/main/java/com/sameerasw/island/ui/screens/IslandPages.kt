package com.sameerasw.island.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.island.ui.features.display.IslandPluginsUI
import com.sameerasw.island.ui.links.LinkMenuHost
import com.sameerasw.island.ui.links.LinkTarget
import com.sameerasw.island.ui.links.LocalLinkPath
import com.sameerasw.island.ui.navigation.IslandRoute
import com.sameerasw.island.ui.navigation.LinkPlace
import com.sameerasw.island.ui.theme.IslandTheme
import com.sameerasw.island.viewmodels.IslandViewModel

// One settings page, for a host that brings its own navigation. The link is the row to show, and the option inside its sheet
@Composable
fun IslandSettingsPage(place: LinkPlace, link: List<String> = emptyList(), onOpenPage: (String) -> Unit = {}) {
    val viewModel = viewModel<IslandViewModel>()
    LaunchedEffect(place, link) {
        viewModel.refreshPermissions()
        if (link.isNotEmpty()) LinkTarget.follow(place.path + link)
    }
    IslandTheme {
        LinkMenuHost {
            CompositionLocalProvider(LocalLinkPath provides place.path) {
                when (val route = place.route) {
                    is IslandRoute.Page -> PageContent(route.id, viewModel)
                    else -> if (place == LinkPlace.DUO) {
                        DuoTab(viewModel)
                    } else {
                        Column {
                            BehaviorTab(viewModel, selectedPage = null, onOpenPage = onOpenPage)
                            IslandPluginsUI(viewModel, onOpenPage = onOpenPage)
                        }
                    }
                }
            }
        }
    }
}
