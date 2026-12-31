package com.sameerasw.island.plugins.timebattery

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.RollingText
import com.sameerasw.island.ui.components.islandAccent
import com.sameerasw.island.ui.inlineTextCell

internal fun chargingPeekCells(
    style: String,
    chips: Boolean,
    inlinePeek: Boolean,
    level: Int,
    label: String,
    limited: Boolean,
    color: Color?,
    endSlot: (@Composable () -> Unit)?,
    battery: @Composable (Color) -> Unit,
): List<CompactCell>? = when {
    style == IslandSettings.ISLAND_CHARGING_STYLE_MINIMAL -> listOf(
        CompactCell("battery.charging.icon", chip = true, chipColor = color) {
            IslandIcon(if (limited) R.drawable.rounded_shield_filled_24 else R.drawable.rounded_bolt_filled_24, size = 18.dp)
        },
        CompactCell("battery.charging.level", edgePadded = true, chip = true, chipColor = color) { RollingText("$level%") },
    )
    chips && inlinePeek -> listOf(
        CompactCell("battery", chip = true, chipColor = color) { battery(islandAccent()) },
        inlineTextCell("battery.inline.text", label, endSlot, chip = true, chipColor = color),
    )
    else -> null
}
