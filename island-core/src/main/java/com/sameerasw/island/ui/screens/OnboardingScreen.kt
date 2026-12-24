package com.sameerasw.island.ui.screens

import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import android.os.Build
import com.sameerasw.island.ui.core.pickers.LanguagePicker
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.ui.core.sheets.ImportSettingsSheet
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SetupStep(val permission: IslandPermission? = null) {
    WELCOME,
    ESSENTIALS,
    ACCESSIBILITY(IslandPermission.ACCESSIBILITY),
    NOTIFICATIONS(IslandPermission.NOTIFICATIONS),
    ;

    val title: Int get() = permission?.title ?: if (this == ESSENTIALS) R.string.setup_essentials_title else R.string.setup_welcome_title
    val text: Int get() = permission?.reason ?: if (this == ESSENTIALS) R.string.setup_essentials_text else R.string.setup_welcome_text
}

@Composable
fun OnboardingScreen(
    viewModel: IslandViewModel,
    onLogoPlaced: (Rect) -> Unit,
    logoAlpha: () -> Float,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val bridge by SystemBridge.current.status.collectAsState()
    var step by rememberSaveable { mutableStateOf(SetupStep.WELCOME) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val permission = step.permission
    val granted = permission != null && viewModel.has(permission)
    val connected = bridge.state == BridgeState.CONNECTED

    val next: () -> Unit = {
        // Only offered when a version of Essentials that can connect is installed
        val following = SetupStep.entries.drop(step.ordinal + 1)
            .firstOrNull { it != SetupStep.ESSENTIALS || bridge.state != BridgeState.UNAVAILABLE }
        if (following == null) onFinish() else step = following
    }
    val approval = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { SystemBridge.current.connect() }

    val onPrimary: () -> Unit = {
        when {
            permission != null && !granted -> permission.openSettings(context)
            granted || step == SetupStep.WELCOME -> next()
            connected -> scope.launch {
                val json = withContext(Dispatchers.IO) { SystemBridge.current.exportConfig() }
                if (json == null) {
                    Toast.makeText(context, R.string.settings_config_import_failed, Toast.LENGTH_SHORT).show()
                } else {
                    pendingImport = json
                }
            }
            else -> SystemBridge.current.approvalIntent()?.let { runCatching { approval.launch(it) } }
        }
    }

    LaunchedEffect(step, granted) {
        if (granted && step == SetupStep.ACCESSIBILITY) viewModel.enableIsland()
    }
    BackHandler(enabled = step != SetupStep.WELCOME) { step = SetupStep.WELCOME }

    pendingImport?.let { json ->
        ImportSettingsSheet(
            json = json,
            viewModel = viewModel,
            onImported = next,
            onDismissRequest = { pendingImport = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        onPrimary()
                    },
                    enabled = step != SetupStep.ESSENTIALS || bridge.state != BridgeState.CONNECTING,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            when {
                                step == SetupStep.WELCOME -> R.string.action_get_started
                                granted -> R.string.action_done
                                step == SetupStep.ESSENTIALS && connected -> R.string.bridge_import_title
                                else -> R.string.island_provider_allow
                            },
                        ),
                    )
                }
                if (step != SetupStep.WELCOME && !granted) {
                    TextButton(
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            next()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(if (step == SetupStep.ESSENTIALS && connected) R.string.setup_continue else R.string.mode_confirm_decline))
                    }
                }
            }
        },
    ) { padding ->
        AnimatedContent(targetState = step, modifier = Modifier.padding(padding), label = "onboarding") { shown ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                if (shown == SetupStep.WELCOME) {
                    Icon(
                        painter = painterResource(R.drawable.ic_island_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(180.dp)
                            .onGloballyPositioned { onLogoPlaced(it.boundsInWindow()) }
                            .graphicsLayer { alpha = logoAlpha() },
                    )
                } else {
                    Icon(
                        painter = painterResource(shown.permission?.icon ?: R.drawable.essentials_logo_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp),
                    )
                }
                Text(
                    text = stringResource(shown.title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(shown.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (shown.permission == null) TextAlign.Center else TextAlign.Start,
                )
                if (shown == SetupStep.WELCOME && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    RoundedCardContainer { LanguagePicker() }
                }
            }
        }
    }
}
