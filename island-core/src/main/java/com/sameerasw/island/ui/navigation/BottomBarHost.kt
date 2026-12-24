package com.sameerasw.island.ui.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

@Stable
class BottomBarHost {
    var dismissProgress by mutableFloatStateOf(0f)
}

val LocalBottomBarHost = staticCompositionLocalOf<BottomBarHost?> { null }
