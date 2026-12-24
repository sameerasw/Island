package com.sameerasw.island.ui.screens

import com.sameerasw.island.ui.core.pickers.LanguagePicker
import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.data.config.ConfigGallery
import com.sameerasw.island.ui.components.AboutCard
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.openUrl
import com.sameerasw.island.ui.core.cards.FeatureCard
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.cards.PermissionCard
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.sheets.ImportSettingsSheet
import com.sameerasw.island.ui.core.sheets.QuickSettingsTilesSheet
import com.sameerasw.island.ui.links.LinkOpener
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.ui.modifiers.AppRipple
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val DUO_LINK_KEY = "duo"
private const val PRIVACY_URL = "https://www.sameerasw.com/island/privacy"
private const val CONFIG_FILE_NAME = "island-config.json"
private const val CONFIG_MIME = "application/json"

@Composable
fun SettingsTab(viewModel: IslandViewModel, onOpenPermissions: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var pendingImport by remember { mutableStateOf<String?>(null) }
    var choosingTile by remember { mutableStateOf(false) }
    val bridge by SystemBridge.current.status.collectAsState()
    val approval = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { SystemBridge.current.connect() }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(CONFIG_MIME)) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = write(context, uri, viewModel.exportJson())
                toast(context, if (saved) R.string.setup_config_exported else R.string.settings_config_export_failed)
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val json = read(context, uri)
                if (json == null) toast(context, R.string.settings_config_import_failed) else pendingImport = json
            }
        }
    }

    SettingsColumn {
        RoundedCardContainer {
            FeatureCard(
                title = stringResource(R.string.settings_section_permissions),
                modifier = Modifier.link("permissions"),
                iconRes = R.drawable.rounded_shield_24,
                onClick = onOpenPermissions,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                FeatureCard(
                    title = stringResource(R.string.feat_qs_tiles_title),
                    modifier = Modifier.link("qs_tiles", LinkOpener.CLICK),
                    iconRes = R.drawable.rounded_widgets_24,
                    onClick = { choosingTile = true },
                )
                CompositionLocalProvider(LocalPastelIcons provides true) { LanguagePicker(Modifier.link("language")) }
            }
        }
        CompositionLocalProvider(LocalPastelIcons provides true) {
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_duo_24,
                    title = stringResource(R.string.duo_title),
                    modifier = Modifier.link(DUO_LINK_KEY),
                    isChecked = AppAppearance.settings.duo,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        AppAppearance.edit { putBoolean(IslandSettings.KEY_SHOW_DUO, it) }
                    },
                )
            }
        }
        if (bridge.state != BridgeState.UNAVAILABLE) {
            RoundedCardContainer {
                FeatureCard(
                    title = stringResource(R.string.bridge_essentials_title),
                    modifier = Modifier.link("bridge_essentials"),
                    iconRes = R.drawable.essentials_logo_24,
                    description = stringResource(
                        if (bridge.state == BridgeState.CONNECTED) R.string.island_devices_connected else R.string.island_devices_disconnected,
                    ),
                    onClick = {
                        if (bridge.state == BridgeState.NOT_APPROVED) {
                            SystemBridge.current.approvalIntent()?.let { runCatching { approval.launch(it) } }
                        }
                    },
                )
                if (bridge.state == BridgeState.CONNECTED) {
                    FeatureCard(
                        title = stringResource(R.string.bridge_import_title),
                        modifier = Modifier.link("bridge_import"),
                        iconRes = R.drawable.rounded_download_24,
                        onClick = {
                            scope.launch {
                                val json = withContext(Dispatchers.IO) { SystemBridge.current.exportConfig() }
                                if (json == null) toast(context, R.string.settings_config_import_failed) else pendingImport = json
                            }
                        },
                    )
                }
            }
        }
        TranslatableText(
            stringResId = R.string.settings_section_customizations,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        CustomizationSettings()
        RoundedCardContainer {
            FeatureCard(
                title = stringResource(R.string.btn_export_config),
                modifier = Modifier.link("export_config"),
                iconRes = R.drawable.rounded_save_24,
                onClick = { runCatching { exporter.launch(CONFIG_FILE_NAME) } },
            )
            FeatureCard(
                title = stringResource(R.string.btn_import_config),
                modifier = Modifier.link("import_config"),
                iconRes = R.drawable.rounded_download_24,
                onClick = { runCatching { importer.launch(arrayOf(CONFIG_MIME, "text/plain", "application/octet-stream")) } },
            )
            FeatureCard(
                title = stringResource(R.string.config_gallery_browse),
                modifier = Modifier.link("config_gallery_browse"),
                iconRes = R.drawable.rounded_photo_library_24,
                onClick = { openUrl(context, ConfigGallery.BROWSE_URL) },
            )
        }
        RoundedCardContainer {
            FeatureCard(
                title = stringResource(R.string.setup_privacy_policy),
                modifier = Modifier.link("setup_privacy_policy"),
                iconRes = R.drawable.rounded_policy_24,
                onClick = { openUrl(context, PRIVACY_URL) },
            )
        }
        RoundedCardContainer {
            AboutCard(
                onAvatarLongClick = { center ->
                    val enabled = !viewModel.isDeveloperModeEnabled.value
                    HapticUtil.performHeavyHaptic(view)
                    AppRipple.fire(center)
                    viewModel.setDeveloperModeEnabled(enabled)
                    toast(context, if (enabled) R.string.developer_options_enabled_toast else R.string.developer_options_disabled_toast)
                },
            )
        }
        if (viewModel.isDeveloperModeEnabled.value) {
            TranslatableText(
                stringResId = R.string.label_developer_options,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer {
                FeatureCard(
                    title = stringResource(R.string.btn_reset_onboarding),
                    modifier = Modifier.link("reset_onboarding"),
                    iconRes = R.drawable.rounded_refresh_24,
                    onClick = viewModel::resetOnboarding,
                )
                FeatureCard(
                    title = stringResource(R.string.btn_clear_search_history),
                    modifier = Modifier.link("clear_search_history"),
                    iconRes = R.drawable.rounded_search_24,
                    onClick = {
                        viewModel.clearRecentApps()
                        toast(context, R.string.toast_search_history_cleared)
                    },
                )
            }
        }
    }

    if (choosingTile && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        QuickSettingsTilesSheet(onDismissRequest = { choosingTile = false })
    }
    pendingImport?.let { json ->
        ImportSettingsSheet(json = json, viewModel = viewModel, onDismissRequest = { pendingImport = null })
    }
}

@Composable
fun PermissionsContent(viewModel: IslandViewModel) {
    SettingsColumn {
        RoundedCardContainer {
            IslandPermission.entries.filter { it.isNeeded }.forEach { permission ->
                PermissionCard(
                    permission = permission,
                    modifier = Modifier.link(permission.name.lowercase()),
                    isGranted = viewModel.has(permission),
                    onChanged = viewModel::refreshPermissions,
                )
            }
        }
    }
}

@Composable
private fun SettingsColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

private fun toast(context: Context, @StringRes message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

private suspend fun write(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray()) }
    }.isSuccess
}

private suspend fun read(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
}
