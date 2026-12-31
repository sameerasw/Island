package com.sameerasw.island.plugins.calendar

import com.sameerasw.island.ui.IslandSurfaceAccent
import androidx.compose.ui.draw.clipToBounds
import com.sameerasw.island.ui.components.resizableCard
import com.sameerasw.island.ui.components.rememberExpandedResize
import com.sameerasw.island.ui.components.ResizeHandle
import com.sameerasw.island.ui.components.islandAccent

import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.IslandTimeFormat
import androidx.compose.foundation.layout.fillMaxSize
import com.sameerasw.island.ui.SurfaceBackdrop
import com.sameerasw.island.ui.components.cameraClearance
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.island.R
import com.sameerasw.island.model.IslandExpandedScope
import com.sameerasw.island.plugins.soften
import com.sameerasw.island.ui.IslandTextStyles
import com.sameerasw.island.ui.islandTextColor
import com.sameerasw.island.ui.components.CameraRow
import com.sameerasw.island.ui.components.ConnectedButtonRow
import com.sameerasw.island.ui.components.ConnectedItem
import com.sameerasw.island.ui.components.ConnectedTextLabel
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.MarqueeText
import com.sameerasw.island.ui.components.RollingText
import com.sameerasw.island.ui.components.accentGlow
import com.sameerasw.island.utils.UpcomingCalendarEvent
import java.util.Date

@Composable
fun CalendarExpanded(
    event: UpcomingCalendarEvent,
    relative: String,
    countdown: String,
    showGlow: Boolean,
    onView: () -> Unit,
    scope: IslandExpandedScope,
    icon: String? = null,
    drawBackground: Boolean = true,
    hidden: Boolean? = null,
    onToggleHidden: () -> Unit = {},
) {
    val spec = scope.spec
    val context = LocalContext.current
    val sidePadding = spec.expandedPadding + spec.expandedCorner * 0.35f
    val calendarColor = event.calendarColor?.let { Color(soften(it)) } ?: islandAccent()
    val glowColor = spec.glowColor ?: calendarColor
    IslandSurfaceAccent(calendarColor)
    val timeSettings = remember { IslandSettings(context) }
    val timeText = { millis: Long -> IslandTimeFormat.format(context, timeSettings, millis) }
    val timeRange = when {
        event.allDay -> stringResource(R.string.island_calendar_all_day)
        event.endTimeMillis > event.startTimeMillis ->
            "${timeText(event.startTimeMillis)} – ${timeText(event.endTimeMillis)}"
        else -> timeText(event.startTimeMillis)
    }
    val resize = scope.rememberExpandedResize(IslandSettings.KEY_ISLAND_CALENDAR_MAX_HEIGHT)
    val detailStyle = IslandTextStyles.body.copy(color = islandTextColor(), fontSize = 15.sp, lineHeight = 20.sp)

    Box(propagateMinConstraints = true) {
        if (drawBackground && !SurfaceBackdrop { Box(Modifier.fillMaxSize().accentGlow(glowColor, showGlow, scope.cameraClearance, spec.glowIntensity)) }) {
            Box(Modifier.matchParentSize().accentGlow(glowColor, showGlow, scope.cameraClearance, spec.glowIntensity))
        }
        Column(
            modifier = Modifier.fillMaxWidth().resizableCard(resize).padding(spec.expandedOutset),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f, fill = false)) {
                Spacer(Modifier.height(spec.expandedTopPadding))
                scope.CameraRow(
                    title = event.title,
                    start = {
                        Box(Modifier.size(spec.cellSize), contentAlignment = Alignment.Center) {
                            CalendarGlyph(icon, size = 20.dp, tint = calendarColor)
                        }
                    },
                    end = { RollingText(countdown) },
                )
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier.weight(1f, fill = false).clipToBounds().fillMaxWidth().padding(horizontal = sidePadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("$timeRange · $relative", style = detailStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    event.location?.let { DetailRow(R.drawable.rounded_location_on_24, it) }
                    event.calendarName?.let { name ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.padding(horizontal = 3.dp).size(10.dp).background(calendarColor, CircleShape))
                            Text(name, style = IslandTextStyles.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    event.description?.let {
                        Text(it, style = IslandTextStyles.body, maxLines = 12, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Column {
                Spacer(Modifier.height(14.dp))
                ConnectedButtonRow(
                    height = 36.dp,
                    modifier = Modifier.padding(horizontal = sidePadding),
                    container = Color.White.copy(alpha = 0.2f),
                    items = listOfNotNull(
                        ConnectedItem(onView) { ConnectedTextLabel(stringResource(R.string.island_calendar_view_event)) },
                        hidden?.let {
                            ConnectedItem(onToggleHidden) {
                                ConnectedTextLabel(stringResource(if (it) R.string.island_action_show else R.string.island_action_hide))
                            }
                        },
                    ),
                )
                ResizeHandle(resize, spec.expandedBottomPadding.coerceAtLeast(18.dp))
            }
        }
    }
}

@Composable
fun CalendarGroupExpanded(
    events: List<UpcomingCalendarEvent>,
    icons: Map<Long, String>,
    icon: String?,
    relative: String,
    countdown: String,
    showGlow: Boolean,
    onView: (UpcomingCalendarEvent) -> Unit,
    onHide: () -> Unit,
    scope: IslandExpandedScope,
) {
    val spec = scope.spec
    val context = LocalContext.current
    val sidePadding = spec.expandedPadding + spec.expandedCorner * 0.35f
    val accent = events.first().calendarColor?.let { Color(soften(it)) } ?: islandAccent()
    val glowColor = spec.glowColor ?: accent
    IslandSurfaceAccent(accent)
    val timeSettings = remember { IslandSettings(context) }
    val timeText = { millis: Long -> IslandTimeFormat.format(context, timeSettings, millis) }
    val resize = scope.rememberExpandedResize(IslandSettings.KEY_ISLAND_CALENDAR_MAX_HEIGHT)

    Box(propagateMinConstraints = true) {
        if (!SurfaceBackdrop { Box(Modifier.fillMaxSize().accentGlow(glowColor, showGlow, scope.cameraClearance, spec.glowIntensity)) }) {
            Box(Modifier.matchParentSize().accentGlow(glowColor, showGlow, scope.cameraClearance, spec.glowIntensity))
        }
        Column(
            modifier = Modifier.fillMaxWidth().resizableCard(resize).padding(spec.expandedOutset),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f, fill = false)) {
                Spacer(Modifier.height(spec.expandedTopPadding))
                scope.CameraRow(
                    title = relative,
                    start = {
                        Box(Modifier.size(spec.cellSize), contentAlignment = Alignment.Center) {
                            CalendarGlyph(icon, size = 20.dp, tint = accent)
                        }
                    },
                    end = { RollingText(countdown) },
                )
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier.weight(1f, fill = false).clipToBounds().fillMaxWidth().padding(horizontal = sidePadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    events.forEach { event ->
                        val color = event.calendarColor?.let { Color(soften(it)) } ?: accent
                        val time = when {
                            event.allDay -> stringResource(R.string.island_calendar_all_day)
                            event.endTimeMillis > event.startTimeMillis ->
                                "${timeText(event.startTimeMillis)} – ${timeText(event.endTimeMillis)}"
                            else -> timeText(event.startTimeMillis)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onView(event) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CalendarGlyph(icons[event.calendarId], size = 18.dp, tint = color)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    event.title,
                                    style = IslandTextStyles.body.copy(color = islandTextColor(), fontSize = 15.sp, lineHeight = 20.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(time, style = IslandTextStyles.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Column {
                Spacer(Modifier.height(14.dp))
                ConnectedButtonRow(
                    height = 36.dp,
                    modifier = Modifier.padding(horizontal = sidePadding),
                    container = Color.White.copy(alpha = 0.2f),
                    items = listOf(
                        ConnectedItem(onHide) { ConnectedTextLabel(stringResource(R.string.island_action_hide)) },
                    ),
                )
                ResizeHandle(resize, spec.expandedBottomPadding.coerceAtLeast(18.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IslandIcon(icon, size = 16.dp, tint = Color.White.copy(alpha = 0.72f))
        Text(text, style = IslandTextStyles.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CalendarGlyph(icon: String?, size: Dp, tint: Color) {
    IslandIcon(rememberCalendarIconRes(icon), tint = tint, size = size)
}

@Composable
fun rememberCalendarIconRes(icon: String?): Int {
    val context = LocalContext.current
    return remember(icon) {
        icon?.takeIf { it.isNotBlank() }
            ?.let { context.resources.getIdentifier(it, "drawable", context.packageName) }
            ?.takeIf { it != 0 }
            ?: R.drawable.rounded_calendar_today_24
    }
}
