package com.sameerasw.island.ui

import androidx.compose.foundation.background
import com.sameerasw.island.plugins.notifications.StatusBarNotificationIcons
import com.sameerasw.island.plugins.notifications.StatusBarNotificationIcon
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.key
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.plugins.signal.IslandSignalState
import com.sameerasw.island.plugins.signal.SignalBars
import com.sameerasw.island.plugins.signal.WifiBars
import com.sameerasw.island.service.StatusBarReplicaState
import com.sameerasw.island.ui.components.BatteryGlyph
import com.sameerasw.island.ui.components.BatteryRing
import com.sameerasw.island.ui.components.LocalIslandChipInk
import kotlin.math.roundToInt

private const val DIM_ALPHA = 0.3f
private const val COLOR_FADE_MS = 450
private const val SPACING_DP = 5f
private const val SIGNAL_DP = 16f
private const val WIFI_DP = 18f
private const val GLYPH_DP = 31f
private const val RING_LEVEL_DP = 24f
private const val RING_DP = 18f
private const val NOTIFICATION_DP = 14f
private const val OVERFLOW_DP = 20f
private const val OVERFLOW_DOT_DP = 5f
private const val MAX_NOTIFICATIONS = 8
private val ISLAND_CLEARANCE = 4.dp
private const val PUSHED_OUT_FRACTION = 0.5f

@Composable
internal fun StatusBarReplicaContent(state: StatusBarReplicaState, onSideMeasured: (left: Boolean, width: Int) -> Unit) {
    val systemTint = if (state.systemNight) Color.White else Color.Black
    val target = when (state.theme) {
        IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_LIGHT -> Color.White
        IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DARK -> Color.Black
        IslandSettings.ISLAND_STATUSBAR_REPLICATE_THEME_DYNAMIC ->
            state.backdropLight?.let { if (it) Color.Black else Color.White } ?: systemTint
        else -> systemTint
    }
    val content by animateColorAsState(target, motionTween(COLOR_FADE_MS), label = "statusBarReplicaColor")
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalIslandTextColor provides content,
        LocalIslandChipInk provides content,
    ) {
        Box(Modifier.fillMaxSize()) {
            Side(state, left = true, content, onSideMeasured, Modifier.align(Alignment.TopStart))
            Side(state, left = false, content, onSideMeasured, Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun Side(
    state: StatusBarReplicaState,
    left: Boolean,
    color: Color,
    onSideMeasured: (Boolean, Int) -> Unit,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val height = with(density) { state.heightPx.toDp() }
    var width by remember { mutableIntStateOf(0) }
    val extraLeft by animateIntAsState(state.islandExtraLeftPx, label = "statusBarReplicaExtraLeft")
    val extraRight by animateIntAsState(state.islandExtraRightPx, label = "statusBarReplicaExtraRight")
    val centering by animateFloatAsState(
        if (state.pushToEnds || !state.islandShown) 0f else 1f,
        IslandMotion.float(),
        label = "statusBarReplicaCentering",
    )
    val hiding by animateFloatAsState(if (state.hidden) 1f else 0f, IslandMotion.float(), label = "statusBarReplicaHiding")
    val leftRoom = state.islandLeftPx - extraLeft
    val rightRoom = state.screenWidthPx - state.islandRightPx - extraRight
    val room = if (left) leftRoom else rightRoom
    val padding = state.sidePaddingPx
    val centered = maxOf(padding.toFloat(), (minOf(leftRoom, rightRoom) - width) / 2f)
    val inset = padding + (centered - padding) * centering
    val clearance = with(density) { ISLAND_CLEARANCE.roundToPx() }
    val pushed = if (width == 0) 0f else ((padding + width + clearance - room) / (width * PUSHED_OUT_FRACTION)).coerceIn(0f, 1f)
    val direction = if (left) 1 else -1
    val clock = left != state.timeOnRight
    val icons by StatusBarNotificationIcons.icons.collectAsState()
    val notifications = if (IslandSettings.ISLAND_STATUSBAR_ITEM_NOTIFICATIONS in state.items) icons else emptyList()
    val freeRoom = if (state.pushToEnds || !state.islandShown) room else minOf(leftRoom, rightRoom)
    val plan = if (clock || notifications.isEmpty()) {
        null
    } else {
        with(density) { planStatusIcons(state, notifications.size, (freeRoom - padding - clearance).toDp().value) }
    }
    val reserveCap = plan?.let { with(density) { it.reservedDp.dp.roundToPx() } } ?: Int.MAX_VALUE
    Row(
        modifier
            .offset { IntOffset(inset.roundToInt() * direction, state.topPx) }
            .height(height)
            .graphicsLayer {
                val progress = maxOf(hiding, pushed).coerceIn(0f, 1f)
                translationX = -(size.width + inset) * progress * direction
                alpha = 1f - progress
            }
            .onSizeChanged {
                width = it.width
                onSideMeasured(left, minOf(it.width, reserveCap) + state.sidePaddingPx)
            },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (clock) {
            if (IslandSettings.ISLAND_STATUSBAR_ITEM_TIME in state.items) Clock(state)
        } else {
            StatusIcons(
                state,
                color,
                network = plan?.network ?: true,
                battery = plan?.battery ?: true,
                notifications = notifications.take(plan?.shown ?: 0),
                overflow = notifications.size - (plan?.shown ?: notifications.size),
            )
        }
    }
}

private class StatusIconsPlan(val network: Boolean, val battery: Boolean, val shown: Int, val reservedDp: Float)

private fun planStatusIcons(state: StatusBarReplicaState, count: Int, availableDp: Float): StatusIconsPlan {
    val scale = state.fontScale
    fun slot(width: Float) = width * scale + SPACING_DP
    val network = (if (state.cellLevel != null) slot(SIGNAL_DP) else 0f) + (if (state.wifiLevel != null) slot(WIFI_DP) else 0f)
    val batteryWidth = when {
        IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY !in state.items || state.battery == null -> 0f
        state.batteryGlyph -> slot(GLYPH_DP)
        else -> slot(if (state.batteryLevelShown) RING_LEVEL_DP else RING_DP)
    }
    val icon = slot(NOTIFICATION_DP)
    val more = when (state.overflow) {
        IslandSettings.ISLAND_STATUSBAR_OVERFLOW_DOT -> slot(OVERFLOW_DOT_DP)
        IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NONE -> 0f
        else -> slot(OVERFLOW_DP)
    }
    val all = count.coerceAtMost(MAX_NOTIFICATIONS)
    val tail = if (all < count) more else 0f
    val reserved = (network + batteryWidth).takeIf { it > 0f } ?: (icon + more)
    return when {
        network + batteryWidth + all * icon + tail <= availableDp -> StatusIconsPlan(true, true, all, reserved)
        batteryWidth + all * icon + tail <= availableDp -> StatusIconsPlan(false, true, all, reserved)
        all * icon + tail <= availableDp -> StatusIconsPlan(false, false, all, reserved)
        else -> StatusIconsPlan(false, false, ((availableDp - more) / icon).toInt().coerceIn(1, all), reserved)
    }
}

@Composable
private fun Scaled(state: StatusBarReplicaState, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val limit = with(base) { state.contentPx.toDp() }
    val density = Density(base.density * state.fontScale, base.fontScale / state.fontScale)
    Box(Modifier.heightIn(max = limit).fitHeight()) {
        CompositionLocalProvider(LocalDensity provides density, content = content)
    }
}

@Composable
private fun Clock(state: StatusBarReplicaState) {
    Text(state.time, style = IslandTextStyles.compact, maxLines = 1, softWrap = false)
}

@Composable
private fun StatusIcons(
    state: StatusBarReplicaState,
    content: Color,
    network: Boolean,
    battery: Boolean,
    notifications: List<StatusBarNotificationIcon>,
    overflow: Int,
) {
    val tint = blended(state.iconColor, content)
    val dim = tint.copy(alpha = DIM_ALPHA)
    val mobile by IslandSignalState.mobile.collectAsState()
    state.cellLevel?.takeIf { network && mobile.allowed }?.let {
        Scaled(state) { SignalBars(it, tint, mobile.label.takeIf { state.mobileModeShown }, dim = dim) }
    }
    state.wifiLevel?.takeIf { network }?.let { Scaled(state) { WifiBars(it, tint, dim = dim) } }
    if (battery && IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY in state.items) BatteryStatusIcon(state, tint)
    notifications.forEach { icon ->
        key(icon.key) {
            Scaled(state) {
                Image(
                    icon.image,
                    contentDescription = null,
                    colorFilter = if (icon.tintable) ColorFilter.tint(tint) else null,
                    modifier = Modifier.size(NOTIFICATION_DP.dp).clip(CircleShape.takeUnless { icon.tintable } ?: RectangleShape),
                )
            }
        }
    }
    if (overflow > 0 && notifications.isNotEmpty()) {
        when (state.overflow) {
            IslandSettings.ISLAND_STATUSBAR_OVERFLOW_DOT -> Scaled(state) {
                Box(Modifier.size(OVERFLOW_DOT_DP.dp).background(tint, CircleShape))
            }
            IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NONE -> Unit
            else -> Scaled(state) {
                Text("+$overflow", style = IslandTextStyles.compact.copy(fontSize = 12.sp, color = tint), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun BatteryStatusIcon(state: StatusBarReplicaState, tint: Color) {
    val battery = state.battery ?: return
    val color = blended(state.batteryColor, tint)
    val charging = battery.charging && state.batteryStatusIcon
    val powerSave = battery.powerSave && state.batteryStatusIcon
    val limited = battery.limited && state.batteryStatusIcon
    Scaled(state) {
        if (state.batteryGlyph) {
            BatteryGlyph(battery.level, color, showLevel = state.batteryLevelShown, charging = charging, powerSave = powerSave, limited = limited, animateColor = false)
        } else {
            BatteryRing(battery.level, color, showLevel = state.batteryLevelShown, charging = charging, powerSave = powerSave, limited = limited, animateColor = false)
        }
    }
}

@Composable
private fun blended(custom: Color?, base: Color): Color {
    var last by remember { mutableStateOf(custom) }
    if (custom != null) last = custom
    val amount by animateFloatAsState(if (custom != null) 1f else 0f, motionTween(COLOR_FADE_MS), label = "statusBarReplicaBlend")
    val over by animateColorAsState(last ?: base, motionTween(COLOR_FADE_MS), label = "statusBarReplicaCustom")
    return when {
        amount <= 0f -> base
        amount >= 1f && custom != null -> over
        else -> lerp(base, if (last == null) base else over, amount)
    }
}
