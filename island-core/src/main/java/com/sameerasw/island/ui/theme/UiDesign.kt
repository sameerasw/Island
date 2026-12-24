package com.sameerasw.island.ui.theme

import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf

enum class UiDesign {
    AUTO,
    EXPRESSIVE,
    ONE_UI,
    ;

    fun resolve(): UiDesign = when {
        this != AUTO -> this
        Build.MANUFACTURER.equals("samsung", ignoreCase = true) -> ONE_UI
        else -> EXPRESSIVE
    }

    companion object {
        fun from(name: String?): UiDesign = entries.firstOrNull { it.name == name } ?: AUTO
    }
}

val LocalUiDesign = staticCompositionLocalOf { UiDesign.EXPRESSIVE }

val LocalBlurEnabled = staticCompositionLocalOf { false }
