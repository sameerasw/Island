package com.sameerasw.island.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.ToolbarIconEffect

sealed interface IslandRoute {
    data object Home : IslandRoute

    data class Page(val id: String) : IslandRoute

    data object Permissions : IslandRoute
}

enum class IslandTab(
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
    val effect: ToolbarIconEffect,
) {
    PLUGINS(R.string.tab_plugins, R.drawable.ic_island_24, ToolbarIconEffect.STRETCH),
    BEHAVIOR(R.string.island_section_behavior, R.drawable.rounded_tune_24, ToolbarIconEffect.SHINE),
    DUO(R.string.duo_title, R.drawable.rounded_duo_24, ToolbarIconEffect.FULL_SPIN),
    SETTINGS(R.string.label_settings, R.drawable.rounded_settings_24, ToolbarIconEffect.SPIN),
    ;

    companion object {
        fun from(name: String?): IslandTab = entries.firstOrNull { it.name == name } ?: PLUGINS

        fun shown(duo: Boolean): List<IslandTab> = entries.filter { it != DUO || duo }
    }
}

class IslandNavigationViewModel : ViewModel() {
    val backStack = mutableStateListOf<IslandRoute>(IslandRoute.Home)
    var lastNavWasPop by mutableStateOf(false)
        private set
    var isTwoPane = false

    // Opened from the website, and shown once onboarding is done
    var galleryConfigId by mutableStateOf<String?>(null)
    var pendingLink by mutableStateOf<List<String>?>(null)
    var isSplashDone by mutableStateOf(false)

    fun navigate(route: IslandRoute) {
        if (isTwoPane) popToHome()
        if (backStack.lastOrNull() != route) {
            lastNavWasPop = false
            backStack.add(route)
        }
    }

    fun pop() {
        if (backStack.size > 1) {
            lastNavWasPop = true
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun popToHome() {
        if (backStack.size > 1) lastNavWasPop = true
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }
}
