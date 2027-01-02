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
import androidx.compose.ui.Modifier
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
import com.sameerasw.island.viewmodels.IslandViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandSoundModeOptionsBottomSheet(
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current

    IslandBottomSheet(
        onDismissRequest = onDismissRequest,
        scrollState = rememberScrollState(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_sound_mode_options_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )

            RoundedCardContainer(
                spacing = 2.dp,
                cornerRadius = 24.dp,
            ) {
                SoundModeStylePicker(viewModel)
                IconToggleItem(
                    iconRes = R.drawable.rounded_volume_up_24,
                    title = stringResource(R.string.island_sound_mode_keep_icon_title),
                    modifier = Modifier.link("sound_mode_keep_icon"),
                    isChecked = viewModel.isIslandSoundModeKeepIcon.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandSoundModeKeepIcon(checked)
                    },
                )
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_SOUND_MODE_ONLY_MODES,
                    iconRes = R.drawable.rounded_do_not_disturb_on_24,
                    title = stringResource(R.string.island_sound_mode_only_modes_title),
                    modifier = Modifier.link("sound_mode_only_modes"),
                )
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_SOUND_MODE_VIBRATE_SHAKE,
                    iconRes = R.drawable.rounded_mobile_vibrate_24,
                    title = stringResource(R.string.island_sound_mode_vibrate_shake_title),
                    defaultValue = false,
                )
            }
            IslandVisibilityOptions("sound_mode")
        }
    }
}

@Composable
private fun SoundModeStylePicker(viewModel: IslandViewModel) {
    val minimalLabel = stringResource(R.string.island_sound_mode_style_minimal)
    val compactLabel = stringResource(R.string.island_sound_mode_style_compact)
    Column(
        Modifier
            .fillMaxWidth()
            .link("sound_mode_style")
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall)
            .padding(top = 12.dp),
    ) {
        TranslatableText(
            stringResId = R.string.island_sound_mode_style_title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SegmentedPicker(
            items = listOf(IslandSettings.ISLAND_SOUND_MODE_STYLE_MINIMAL, IslandSettings.ISLAND_SOUND_MODE_STYLE_COMPACT),
            selectedItem = viewModel.islandSoundModeStyle.value,
            onItemSelected = viewModel::setIslandSoundModeStyle,
            labelProvider = { if (it == IslandSettings.ISLAND_SOUND_MODE_STYLE_MINIMAL) minimalLabel else compactLabel },
            title = R.string.island_sound_mode_style_title,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
