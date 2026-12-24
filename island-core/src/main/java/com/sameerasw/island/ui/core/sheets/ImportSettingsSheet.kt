package com.sameerasw.island.ui.core.sheets

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import com.sameerasw.island.data.config.ConfigError
import com.sameerasw.island.data.config.ConfigReadResult
import com.sameerasw.island.data.config.IslandConfigFile
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel

// Lets the user pick which features of a config to bring over
@Composable
fun ImportSettingsSheet(
    json: String,
    viewModel: IslandViewModel,
    onImported: () -> Unit = {},
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val result = remember(json) { IslandConfigFile.read(json) }
    val config = result as? ConfigReadResult.Success
    if (config == null) {
        LaunchedEffect(json) {
            Toast.makeText(context, importMessage((result as? ConfigReadResult.Failure)?.error), Toast.LENGTH_LONG).show()
            onDismissRequest()
        }
        return
    }
    val groups = remember(config) { config.groups }
    var chosen by remember(config) { mutableStateOf(groups.toSet()) }

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.config_import_confirm_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )
            CompositionLocalProvider(LocalPastelIcons provides true) {
                RoundedCardContainer {
                    groups.forEach { group ->
                        IconToggleItem(
                            iconRes = group.icon,
                            title = stringResource(group.title),
                            isChecked = group in chosen,
                            onCheckedChange = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                chosen = if (it) chosen + group else chosen - group
                            },
                        )
                    }
                }
            }
            Button(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    val error = viewModel.importJson(json, chosen.takeIf { it.size < groups.size })
                    Toast.makeText(context, importMessage(error), Toast.LENGTH_SHORT).show()
                    onDismissRequest()
                    if (error == null) onImported()
                },
                enabled = chosen.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.config_import_apply)) }
        }
    }
}

@StringRes
private fun importMessage(error: ConfigError?): Int = when (error) {
    null -> R.string.config_import_done
    ConfigError.INVALID -> R.string.config_import_error_invalid
    ConfigError.WRONG_FEATURE -> R.string.config_import_error_wrong_feature
    ConfigError.NEWER_SCHEMA -> R.string.config_import_error_newer_schema
    ConfigError.EMPTY -> R.string.config_import_error_empty
}
