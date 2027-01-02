package com.sameerasw.island.ui

import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
            Side(state, left = true, onSideMeasured, Modifier.align(Alignment.TopStart)) {
                if (state.timeOnRight) StatusIcons(state, content) else Clock(state)
            }
            Side(state, left = false, onSideMeasured, Modifier.align(Alignment.TopEnd)) {
                if (state.timeOnRight) Clock(state) else StatusIcons(state, content)
            }
        }
    }
}

@Composable
private fun Side(
    state: StatusBarReplicaState,
    left: Boolean,
    onSideMeasured: (Boolean, Int) -> Unit,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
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
                onSideMeasured(left, it.width + state.sidePaddingPx)
            },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun Scaled(state: StatusBarReplicaState, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val limit = with(base) { state.contentPx.toDp() }
    val density = Density(base.density * state.fontScale * state.growth, base.fontScale / (state.fontScale * state.growth))
    Box(Modifier.heightIn(max = limit).fitHeight()) {
        CompositionLocalProvider(LocalDensity provides density, content = content)
    }
}

@Composable
private fun Clock(state: StatusBarReplicaState) {
    Text(state.time, style = IslandTextStyles.compact, maxLines = 1, softWrap = false)
}

@Composable
private fun StatusIcons(state: StatusBarReplicaState, content: Color) {
    val tint = blended(state.iconColor, content)
    val dim = tint.copy(alpha = DIM_ALPHA)
    val mobile by IslandSignalState.mobile.collectAsState()
    state.cellLevel?.takeIf { mobile.allowed }?.let {
        Scaled(state) { SignalBars(it, tint, mobile.label.takeIf { state.mobileModeShown }, dim = dim) }
    }
    state.wifiLevel?.let { Scaled(state) { WifiBars(it, tint, dim = dim) } }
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
