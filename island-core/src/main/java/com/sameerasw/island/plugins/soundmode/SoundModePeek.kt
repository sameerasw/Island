package com.sameerasw.island.plugins.soundmode

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.LocalIslandChipInk
import com.sameerasw.island.ui.components.islandAccent
import com.sameerasw.island.ui.inlineTextCell
import com.sameerasw.island.ui.squareFit

internal fun soundModePeekCells(
    style: String,
    chips: Boolean,
    inlinePeek: Boolean,
    icon: Int,
    label: String,
    systemMode: Boolean = false,
): List<CompactCell>? = when {
    style == IslandSettings.ISLAND_SOUND_MODE_STYLE_MINIMAL -> listOf(
        CompactCell("sound_mode.icon", chip = chips) {
            IslandIcon(filled(icon), size = if (LocalIslandChipInk.current != null) 18.dp else 24.dp, tint = islandAccent())
        },
        if (systemMode) {
            inlineTextCell("sound_mode.inline.text", label, endSlot = null, chip = chips)
        } else {
            CompactCell("sound_mode.check", chip = chips) { SunnyCheck() }
        },
    )
    chips && inlinePeek -> listOf(
        CompactCell("sound_mode.icon", chip = true) { IslandIcon(icon, size = 18.dp, tint = islandAccent()) },
        inlineTextCell("sound_mode.inline.text", label, endSlot = null, chip = true),
    )
    else -> null
}

private fun filled(icon: Int) = when (icon) {
    R.drawable.rounded_mobile_vibrate_24 -> R.drawable.rounded_mobile_vibrate_filled_24
    R.drawable.rounded_volume_off_24 -> R.drawable.rounded_volume_off_filled_24
    R.drawable.rounded_volume_up_24 -> R.drawable.rounded_volume_up_filled_24
    else -> icon
}

@Composable
private fun SunnyCheck() {
    val size = if (LocalIslandChipInk.current != null) 20.dp else 24.dp
    Spacer(
        Modifier
            .squareFit(size)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .background(islandAccent(), MaterialShapes.Sunny.toShape())
            .drawBehind {
                val (w, h) = this.size
                val check = Path().apply {
                    moveTo(w * 0.32f, h * 0.52f)
                    lineTo(w * 0.45f, h * 0.64f)
                    lineTo(w * 0.69f, h * 0.39f)
                }
                val stroke = Stroke(this.size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(check, Color.Black, style = stroke, blendMode = BlendMode.Clear)
            },
    )
}
