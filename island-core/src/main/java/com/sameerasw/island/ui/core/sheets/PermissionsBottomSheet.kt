package com.sameerasw.island.ui.core.sheets

import com.sameerasw.island.ui.components.TranslatableText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.island.R
import com.sameerasw.island.ui.core.cards.PermissionCard
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsBottomSheet(
    permissions: List<IslandPermission>,
    onGranted: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var granted by remember { mutableStateOf(emptySet<IslandPermission>()) }

    fun refresh() {
        granted = permissions.filter { it.isGranted(context) }.toSet()
        if (granted.size == permissions.size) {
            onGranted()
            onDismissRequest()
        }
    }

    LifecycleResumeEffect(permissions) {
        refresh()
        onPauseOrDispose {}
    }

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                text = stringResource(R.string.settings_section_permissions),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer {
                permissions.forEach { permission ->
                    PermissionCard(permission = permission, isGranted = permission in granted, onChanged = ::refresh)
                }
            }
            TextButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { TranslatableText(text = stringResource(R.string.mode_confirm_decline)) }
        }
    }
}
