package com.sameerasw.island.ui.core.cards

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.ui.theme.LocalUiDesign
import com.sameerasw.island.ui.theme.OneUiSquircle
import com.sameerasw.island.ui.theme.UiDesign
import com.sameerasw.island.utils.ColorUtil

val LocalPastelIcons = staticCompositionLocalOf { false }

@Composable
fun PastelIcon(@DrawableRes iconRes: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    // Resource ids change between builds, names don't
    val key = remember(iconRes) { resources.getResourceEntryName(iconRes) }
    val oneUi = LocalUiDesign.current == UiDesign.ONE_UI
    val background = if (oneUi) {
        val base = remember(key) { ColorUtil.getAppIconColorFor(key) }
        Modifier.background(Brush.linearGradient(listOf(lerp(base, Color.White, 0.22f), base)), OneUiSquircle)
    } else {
        Modifier.background(ColorUtil.getPastelColorFor(key), CircleShape)
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .then(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (oneUi) Color.White else ColorUtil.getVibrantColorFor(key),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
fun SettingIcon(@DrawableRes iconRes: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    if (LocalPastelIcons.current) {
        PastelIcon(iconRes, contentDescription, modifier)
    } else {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(24.dp),
        )
    }
}
