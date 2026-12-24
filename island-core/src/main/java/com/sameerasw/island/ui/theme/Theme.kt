package com.sameerasw.island.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.materialkolor.dynamicColorScheme
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.utils.DeviceUtils

private val DarkColorScheme =
    darkColorScheme(
        primary = Purple80,
        secondary = PurpleGrey80,
        tertiary = Pink80,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Purple40,
        secondary = PurpleGrey40,
        tertiary = Pink40,
    )

private fun ColorScheme.asPitchBlack(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color.Black,
    )

private fun Color.monochrome(): Color {
    val gray = 0.2126f * red + 0.7152f * green + 0.0722f * blue
    return Color(gray, gray, gray, alpha)
}

private fun ColorScheme.asMonochromeSurfaces(darkTheme: Boolean): ColorScheme =
    copy(
        background = if (darkTheme) background.monochrome() else surfaceContainer,
        surface = if (darkTheme) surface.monochrome() else surfaceContainer,
        surfaceDim = surfaceDim.monochrome(),
        surfaceBright =
            if (darkTheme) {
                lerp(surfaceBright.monochrome(), primary, 0.08f)
            } else {
                lerp(surfaceContainerLowest.monochrome(), primary, 0.02f)
            },
        surfaceContainerLowest = surfaceContainerLowest.monochrome(),
        surfaceContainerLow = surfaceContainerLow.monochrome(),
        surfaceContainer = surfaceContainer.monochrome(),
        surfaceContainerHigh = surfaceContainerHigh.monochrome(),
        surfaceContainerHighest = surfaceContainerHighest.monochrome(),
        surfaceVariant = surfaceVariant.monochrome(),
        surfaceTint = surfaceTint.monochrome(),
        inverseSurface = inverseSurface.monochrome(),
        outline = outline.monochrome(),
        outlineVariant = outlineVariant.monochrome(),
        onBackground = onBackground.monochrome(),
        onSurface = onSurface.monochrome(),
        onSurfaceVariant = onSurfaceVariant.monochrome(),
        inverseOnSurface = inverseOnSurface.monochrome(),
    )

@Composable
fun IslandTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val appearance = AppAppearance.settings
    val design = appearance.design.resolve()
    val seed = appearance.colorSeed
    val style = paletteStyleOrDefault(appearance.colorStyle)
    val base = when {
        seed != 0 -> remember(seed, style, darkTheme) { dynamicColorScheme(seedColor = Color(seed), isDark = darkTheme, style = style) }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val designed = if (design == UiDesign.ONE_UI) base.asMonochromeSurfaces(darkTheme) else base
    val powerSave = remember(appearance) { DeviceUtils.isPowerSaveMode(context) }

    CompositionLocalProvider(
        LocalUiDesign provides design,
        LocalBlurEnabled provides (appearance.blur && !powerSave),
    ) {
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme && appearance.pitchBlack) designed.asPitchBlack() else designed,
            typography = if (SystemFontState.enabled) Typography.withFontFamily(FontFamily.Default) else Typography,
            shapes = Shapes,
            content = content,
        )
    }
}
