package com.sameerasw.island.plugins.brief

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.island.R
import com.sameerasw.island.plugins.sendPendingIntent
import com.sameerasw.island.ui.IslandHaptics
import com.sameerasw.island.ui.IslandTextStyles
import com.sameerasw.island.ui.components.ConnectedButtonRow
import com.sameerasw.island.ui.components.ConnectedItem
import com.sameerasw.island.ui.components.ConnectedTextLabel
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.islandTextColor
import com.sameerasw.island.utils.charging.ChargingAssistantNotice

@Composable
internal fun BriefChargingSection(
    notice: ChargingAssistantNotice,
    accent: Color,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(briefCardColor(accent))
            .clickable(enabled = notice.contentIntent != null) {
                IslandHaptics.button(context)
                if (sendPendingIntent(context, notice.contentIntent)) onOpened()
            }
            .padding(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IslandIcon(R.drawable.rounded_battery_charging_60_24, accent, 24.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = notice.title ?: stringResource(R.string.island_brief_charging_assistant_title),
                    style = IslandTextStyles.body.copy(color = islandTextColor(), fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = notice.text,
                    style = IslandTextStyles.body,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (notice.actions.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            ConnectedButtonRow(
                items = notice.actions.map { action ->
                    ConnectedItem({ sendPendingIntent(context, action.intent) }) { ConnectedTextLabel(action.title) }
                },
                height = 40.dp,
            )
        }
    }
}
