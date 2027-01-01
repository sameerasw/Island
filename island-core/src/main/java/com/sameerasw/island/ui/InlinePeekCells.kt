package com.sameerasw.island.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.model.IslandItem
import com.sameerasw.island.ui.components.MarqueeText

private val INLINE_TEXT_MAX_WIDTH = 104.dp

internal fun inlinePeekCells(item: IslandItem): List<CompactCell> {
    val line = item.line ?: return item.compact
    line.peekCells?.let { return it }
    val text = line.inlineText ?: line.end
    val trailing = inlineTextCell("${item.key}.inline.text", text, line.endSlot).takeIf { text.isNotBlank() || line.endSlot != null }
    return listOfNotNull(item.compact.firstOrNull { !it.soloOnly }, trailing).ifEmpty { item.compact }
}

internal fun inlineTextCell(
    key: String,
    text: String,
    endSlot: (@Composable () -> Unit)?,
    chip: Boolean = false,
    chipColor: Color? = null,
) = CompactCell(key, edgePadded = true, chip = chip, chipColor = chipColor) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (text.isNotBlank()) {
            val style = IslandTextStyles.compact
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val width = remember(text, style, density) {
                with(density) { measurer.measure(text, style, maxLines = 1, softWrap = false).size.width.toDp() + 2.dp }
            }
            MarqueeText(
                text = text,
                style = style,
                modifier = Modifier.width(width.coerceAtMost(INLINE_TEXT_MAX_WIDTH)),
            )
        }
        endSlot?.invoke()
    }
}
