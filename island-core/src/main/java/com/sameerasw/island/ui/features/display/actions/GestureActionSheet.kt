package com.sameerasw.island.ui.features.display.actions

import android.os.Build
import androidx.annotation.StringRes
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.domain.model.NotificationApp
import com.sameerasw.island.gestures.GestureAction
import com.sameerasw.island.gestures.GestureActionType
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.SelectableItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.sheets.IslandBottomSheet
import com.sameerasw.island.utils.AppUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestureActionSheet(
    @StringRes titleRes: Int,
    selected: GestureAction?,
    onSelected: (GestureAction?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    var choosingApp by remember { mutableStateOf(false) }
    val apps by produceState(emptyList<NotificationApp>(), choosingApp) {
        if (choosingApp) value = AppUtil.getInstalledApps(context).sortedBy { it.appName.lowercase() }
    }

    fun choose(action: GestureAction?) {
        onSelected(action)
        onDismissRequest()
    }

    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = if (choosingApp) R.string.diy_action_open_app else titleRes,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            RoundedCardContainer(spacing = 2.dp) {
                if (choosingApp) {
                    apps.forEach { app ->
                        SelectableItem(
                            title = app.appName,
                            iconRes = R.drawable.rounded_open_in_new_24,
                            isSelected = selected?.packageName == app.packageName,
                            onClick = { choose(GestureAction(GestureActionType.OPEN_APP, app.packageName)) },
                        )
                    }
                } else {
                    SelectableItem(
                        title = stringResource(R.string.duo_action_none),
                        iconRes = R.drawable.rounded_do_not_touch_24,
                        isSelected = selected == null,
                        onClick = { choose(null) },
                    )
                    GestureActionType.entries.filter { Build.VERSION.SDK_INT >= it.minSdk }.forEach { type ->
                        SelectableItem(
                            title = stringResource(type.title),
                            iconRes = type.icon,
                            isSelected = selected?.type == type,
                            onClick = { if (type == GestureActionType.OPEN_APP) choosingApp = true else choose(GestureAction(type)) },
                        )
                    }
                }
            }
        }
    }
}
