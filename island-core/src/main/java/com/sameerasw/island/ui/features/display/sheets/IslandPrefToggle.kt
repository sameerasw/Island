package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil

@Composable
fun IslandPrefToggle(
    settingKey: String,
    iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    defaultValue: Boolean = false,
    enabled: Boolean = true,
    forceChecked: Boolean = false,
    onInfoClick: (() -> Unit)? = null,
    usesEssentials: Boolean = false,
    onChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    var checked by remember { mutableStateOf(settings.getBoolean(settingKey, defaultValue)) }
    IconToggleItem(
        iconRes = iconRes,
        title = title,
        description = description,
        isChecked = forceChecked || checked,
        enabled = enabled,
        onInfoClick = onInfoClick,
        usesEssentials = usesEssentials,
        onCheckedChange = {
            HapticUtil.performVirtualKeyHaptic(view)
            checked = it
            settings.putBoolean(settingKey, it)
            onChanged(it)
        },
        modifier = modifier.link(settingKey.removePrefix("island_")),
    )
}

@Composable
fun rememberIslandShowsWhileLocked(): Boolean {
    val context = LocalContext.current
    return remember { IslandSettings(context).getIslandShowWhen() != IslandSettings.ISLAND_SHOW_WHEN_UNLOCKED }
}
