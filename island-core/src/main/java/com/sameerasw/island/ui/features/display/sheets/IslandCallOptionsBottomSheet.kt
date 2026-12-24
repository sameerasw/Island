package com.sameerasw.island.ui.features.display.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandCallOptionsBottomSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    var mode by remember {
        mutableStateOf(
            settings.getString(IslandSettings.KEY_ISLAND_CALL_SHOW_MODE, IslandSettings.ISLAND_CALL_SHOW_PEEK)
                ?: IslandSettings.ISLAND_CALL_SHOW_PEEK,
        )
    }
    var sticky by remember { mutableStateOf(settings.getBoolean(IslandSettings.KEY_ISLAND_CALL_STICKY, false)) }
    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_call_options_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .link("call_show_mode")
                        .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
                        .padding(top = 12.dp),
                ) {
                    TranslatableText(
                        stringResId = R.string.island_call_show_mode_title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    val modes = listOf(
                        IslandSettings.ISLAND_CALL_SHOW_EXPANDED,
                        IslandSettings.ISLAND_CALL_SHOW_PEEK,
                        IslandSettings.ISLAND_CALL_SHOW_COMPACT,
                    )
                    val labels = mapOf(
                        IslandSettings.ISLAND_CALL_SHOW_EXPANDED to stringResource(R.string.island_call_show_expanded),
                        IslandSettings.ISLAND_CALL_SHOW_PEEK to stringResource(R.string.island_call_show_peek),
                        IslandSettings.ISLAND_CALL_SHOW_COMPACT to stringResource(R.string.island_call_show_compact),
                    )
                    SegmentedPicker(
                        items = modes,
                        selectedItem = mode,
                        onItemSelected = {
                            mode = it
                            settings.putString(IslandSettings.KEY_ISLAND_CALL_SHOW_MODE, it)
                        },
                        labelProvider = { labels[it].orEmpty() },
                        title = R.string.island_call_show_mode_title,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (mode != IslandSettings.ISLAND_CALL_SHOW_COMPACT) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_lock_24,
                        title = stringResource(R.string.island_call_sticky_title),
                        modifier = Modifier.link("call_sticky"),
                        isChecked = sticky,
                        onCheckedChange = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            sticky = it
                            settings.putBoolean(IslandSettings.KEY_ISLAND_CALL_STICKY, it)
                        },
                    )
                }

                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_CALL_RING_SHAKE,
                    iconRes = R.drawable.rounded_mobile_vibrate_24,
                    title = stringResource(R.string.island_call_ring_shake_title),
                    defaultValue = false,
                )
            }
            IslandVisibilityOptions("calls")
        }
    }
}
