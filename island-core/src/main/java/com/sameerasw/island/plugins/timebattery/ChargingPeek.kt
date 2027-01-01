package com.sameerasw.island.plugins.timebattery

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.RollingText
import com.sameerasw.island.ui.components.islandAccent

internal fun chargingPeekCells(
    style: String,
    level: Int,
    limited: Boolean,
    tint: Color?,
    chips: Boolean,
): List<CompactCell>? {
    if (style != IslandSettings.ISLAND_CHARGING_STYLE_MINIMAL) return null
    val icon = if (limited) R.drawable.rounded_shield_filled_24 else R.drawable.rounded_bolt_filled_24
    return listOf(
        CompactCell("battery.charging.icon") {
            if (chips) IslandIcon(icon, size = 18.dp) else IslandIcon(icon, size = 18.dp, tint = tint ?: islandAccent())
        },
        CompactCell("battery.charging.level", edgePadded = true) { RollingText("$level%") },
    )
}
