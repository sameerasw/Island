package com.sameerasw.island.ui.features.display

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.theme.LocalUiDesign
import com.sameerasw.island.ui.theme.OneUiSquircle
import com.sameerasw.island.ui.theme.UiDesign

@Composable
fun ProviderAppIcon(packageName: String): (@Composable () -> Unit)? {
    val context = LocalContext.current
    val icon = remember(packageName) {
        runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(160, 160).asImageBitmap() }.getOrNull()
    } ?: return null
    // Fills the same shape as the pastel icons it sits next to
    val pastel = LocalPastelIcons.current
    val shape = when {
        !pastel -> RoundedCornerShape(8.dp)
        LocalUiDesign.current == UiDesign.ONE_UI -> OneUiSquircle
        else -> CircleShape
    }
    return {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = Modifier.size(if (pastel) 40.dp else 28.dp).clip(shape),
        )
    }
}
