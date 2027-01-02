package com.sameerasw.island.ui

import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.togetherWith
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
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
private const val ITEM_FADE_MS = 200
private const val ITEM_MOVE_MS = 300
private const val SPACING_DP = 5f
private const val SIGNAL_DP = 16f
private const val WIFI_DP = 18f
private const val GLYPH_DP = 31f
private const val RING_LEVEL_DP = 24f
private const val RING_DP = 18f
private const val OVERFLOW_DP = 20f
private const val OVERFLOW_DOT_DP = 5f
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
    val padding = state.sidePaddingPx
    val clearance = with(density) { ISLAND_CLEARANCE.roundToPx() }
    val clock = left != state.timeOnRight
    val corner = state.cameraSide != 0
    val onCamera = corner && left == (state.cameraSide < 0)
    val islandFar = if (state.cameraSide < 0) {
        state.islandRightPx + extraRight
    } else {
        state.screenWidthPx - state.islandLeftPx + extraLeft
    }
    val beyondIsland = state.screenWidthPx - islandFar - clearance
    val otherWidth = if (left) state.rightWidthPx else state.leftWidthPx
    val room = when {
        !corner -> if (left) leftRoom else rightRoom
        clock -> beyondIsland
        else -> beyondIsland - otherWidth - clearance - (if (onCamera) padding else 0)
    }
    val centered = maxOf(padding.toFloat(), ((if (corner) room else minOf(leftRoom, rightRoom)) - width) / 2f)
    val inset = if (onCamera) (islandFar + clearance).toFloat() else padding + (centered - padding) * centering
    val needed = if (onCamera) width else padding + width + if (corner) 0 else clearance
    val pushed = if (width == 0) 0f else ((needed - room) / (width * PUSHED_OUT_FRACTION)).coerceIn(0f, 1f)
    val direction = if (left) 1 else -1
    val icons by StatusBarNotificationIcons.icons.collectAsState()
    val notifications = if (IslandSettings.ISLAND_STATUSBAR_ITEM_NOTIFICATIONS in state.items) icons else emptyList()
    val centred = !state.pushToEnds && state.islandShown && !corner
    val freeRoom = if (centred) minOf(leftRoom, rightRoom) else room
    val systemRoom = when {
        corner -> if (clock) beyondIsland - width - clearance else room
        centred || !clock -> freeRoom
        left -> rightRoom
        else -> leftRoom
    }
    val plan = if (notifications.isEmpty()) {
        null
    } else {
        with(density) { planStatusIcons(state, notifications.size, (systemRoom - padding - clearance).toDp().value) }
    }
    val measurer = rememberTextMeasurer()
    val clockStyle = IslandTextStyles.compact
    val clockShown = IslandSettings.ISLAND_STATUSBAR_ITEM_TIME in state.items
    val clockWidth = remember(state.time, clockShown, clockStyle, density) {
        if (clockShown) measurer.measure(state.time, clockStyle, maxLines = 1, softWrap = false).size.width else 0
    }
    var movedBattery = false
    var movedNetwork = false
    if (clock && !corner && state.switchSides && plan != null) {
        var free = with(density) { (freeRoom - padding - clearance - clockWidth).toDp().value } - SPACING_DP
        val battery = batterySlot(state)
        movedBattery = !plan.battery && battery > 0f && battery <= free
        if (movedBattery) free -= battery
        val network = networkSlot(state)
        movedNetwork = !plan.network && network > 0f && network <= free && (plan.battery || movedBattery || battery == 0f)
    }
    val reserveCap = when {
        clock -> clockWidth + with(density) { SPACING_DP.dp.roundToPx() }
        plan != null -> with(density) { plan.reservedDp.dp.roundToPx() }
        else -> Int.MAX_VALUE
    }
    Row(
        modifier
            .offset { IntOffset(inset.roundToInt() * direction, state.topPx) }
            .height(height)
            .graphicsLayer {
                val progress = maxOf(hiding, pushed).coerceIn(0f, 1f)
                translationX = if (onCamera) 0f else -(size.width + inset) * progress * direction
                alpha = 1f - progress
            }
            .onSizeChanged {
                width = it.width
                if (left) state.leftWidthPx = it.width else state.rightWidthPx = it.width
                onSideMeasured(left, minOf(it.width, reserveCap) + state.sidePaddingPx)
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (clock) {
            val tint = blended(state.iconColor, color)
            if (!left) SystemItems(state, tint, movedNetwork, movedBattery)
            if (clockShown) {
                Box(Modifier.padding(horizontal = (SPACING_DP / 2).dp)) { Clock(state) }
            }
            if (left) SystemItems(state, tint, movedNetwork, movedBattery)
        } else {
            StatusIcons(
                state,
                color,
                edgeOnLeft = left,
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
    fun slot(width: Float) = slotDp(state, width)
    val network = networkSlot(state)
    val batteryWidth = batterySlot(state)
    val icon = slot(state.iconSizeDp)
    val more = when (state.overflow) {
        IslandSettings.ISLAND_STATUSBAR_OVERFLOW_DOT -> slot(OVERFLOW_DOT_DP)
        IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NONE -> 0f
        else -> slot(OVERFLOW_DP)
    }
    val all = count.coerceAtMost(state.maxIcons)
    val tail = if (all < count) more else 0f
    val reserved = (network + batteryWidth).takeIf { it > 0f } ?: (icon + more)
    return when {
        network + batteryWidth + all * icon + tail <= availableDp -> StatusIconsPlan(true, true, all, reserved)
        batteryWidth + all * icon + tail <= availableDp -> StatusIconsPlan(false, true, all, reserved)
        all * icon + tail <= availableDp -> StatusIconsPlan(false, false, all, reserved)
        else -> StatusIconsPlan(false, false, ((availableDp - more) / icon).toInt().coerceIn(1, all), reserved)
    }
}

private fun slotDp(state: StatusBarReplicaState, width: Float) = width * state.fontScale + SPACING_DP

private fun networkSlot(state: StatusBarReplicaState) =
    (if (state.cellLevel != null) slotDp(state, SIGNAL_DP) else 0f) + (if (state.wifiLevel != null) slotDp(state, WIFI_DP) else 0f)

private fun batterySlot(state: StatusBarReplicaState) = when {
    IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY !in state.items || state.battery == null -> 0f
    state.batteryGlyph -> slotDp(state, GLYPH_DP)
    else -> slotDp(state, if (state.batteryLevelShown) RING_LEVEL_DP else RING_DP)
}

@Composable
private fun SystemItems(state: StatusBarReplicaState, tint: Color, network: Boolean, battery: Boolean) {
    val mobile by IslandSignalState.mobile.collectAsState()
    val dim = tint.copy(alpha = DIM_ALPHA)
    val cellLevel = state.cellLevel?.takeIf { mobile.allowed }
    val wifiLevel = state.wifiLevel
    var lastCellLevel by remember { mutableIntStateOf(0) }
    var lastWifiLevel by remember { mutableIntStateOf(0) }
    if (cellLevel != null) lastCellLevel = cellLevel
    if (wifiLevel != null) lastWifiLevel = wifiLevel
    StatusItem(network && cellLevel != null) {
        Scaled(state) { SignalBars(lastCellLevel, tint, mobile.label.takeIf { state.mobileModeShown }, dim = dim) }
    }
    StatusItem(network && wifiLevel != null) { Scaled(state) { WifiBars(lastWifiLevel, tint, dim = dim) } }
    StatusItem(battery && state.battery != null && IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY in state.items) {
        BatteryStatusIcon(state, tint)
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
    edgeOnLeft: Boolean,
    network: Boolean,
    battery: Boolean,
    notifications: List<StatusBarNotificationIcon>,
    overflow: Int,
) {
    val tint = blended(state.iconColor, content)
    var lastOverflow by remember { mutableIntStateOf(0) }
    if (overflow > 0) lastOverflow = overflow
    val entries = rememberIconEntries(notifications)

    val system: @Composable () -> Unit = { SystemItems(state, tint, network, battery) }
    val more: @Composable () -> Unit = {
        StatusItem(overflow > 0 && notifications.isNotEmpty() && state.overflow != IslandSettings.ISLAND_STATUSBAR_OVERFLOW_NONE) {
            Scaled(state) {
                if (state.overflow == IslandSettings.ISLAND_STATUSBAR_OVERFLOW_DOT) {
                    Box(Modifier.size(OVERFLOW_DOT_DP.dp).background(tint, CircleShape))
                } else {
                    AnimatedContent(
                        targetState = lastOverflow,
                        transitionSpec = { fadeIn(motionTween(ITEM_FADE_MS)) togetherWith fadeOut(motionTween(ITEM_FADE_MS)) },
                        label = "statusBarReplicaOverflow",
                    ) { count ->
                        Text("+$count", style = IslandTextStyles.compact.copy(fontSize = 12.sp, color = tint), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
    val strip: @Composable () -> Unit = {
        (if (edgeOnLeft) entries else entries.asReversed()).forEach { entry ->
            key(entry.icon.key) {
                AnimatedVisibility(visibleState = entry.visibility, enter = itemEnter(), exit = itemExit()) {
                    Box(Modifier.padding(horizontal = (SPACING_DP / 2).dp)) {
                        Scaled(state) {
                            Image(
                                entry.icon.image,
                                contentDescription = null,
                                colorFilter = if (entry.icon.tintable) ColorFilter.tint(tint) else null,
                                modifier = Modifier.size(state.iconSizeDp.dp)
                                    .clip(if (entry.icon.tintable) RectangleShape else CircleShape),
                            )
                        }
                    }
                }
            }
        }
    }
    if (edgeOnLeft) {
        strip()
        more()
        system()
    } else {
        system()
        more()
        strip()
    }
}

private class IconEntry(var icon: StatusBarNotificationIcon) {
    val visibility = MutableTransitionState(false)
}

@Composable
private fun rememberIconEntries(current: List<StatusBarNotificationIcon>): List<IconEntry> {
    val previous = remember { ArrayList<IconEntry>() }
    val known = previous.associateBy { it.icon.key }
    val result = current.mapTo(ArrayList()) { icon -> known[icon.key]?.also { it.icon = icon } ?: IconEntry(icon) }
    result.forEach { it.visibility.targetState = true }
    val keys = current.mapTo(HashSet()) { it.key }
    previous.forEachIndexed { index, entry ->
        if (entry.icon.key in keys) return@forEachIndexed
        entry.visibility.targetState = false
        if (entry.visibility.isIdle && !entry.visibility.currentState) return@forEachIndexed
        val anchor = previous.subList(0, index).lastOrNull { it in result }
        result.add(if (anchor == null) 0 else result.indexOf(anchor) + 1, entry)
    }
    previous.clear()
    previous.addAll(result)
    return result
}

private fun itemEnter(): EnterTransition =
    fadeIn(motionTween(ITEM_FADE_MS)) + expandHorizontally(motionTween(ITEM_MOVE_MS)) + scaleIn(motionTween(ITEM_MOVE_MS), initialScale = 0.5f)

private fun itemExit(): ExitTransition =
    fadeOut(motionTween(ITEM_FADE_MS)) + shrinkHorizontally(motionTween(ITEM_MOVE_MS)) + scaleOut(motionTween(ITEM_MOVE_MS), targetScale = 0.5f)

@Composable
private fun StatusItem(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, enter = itemEnter(), exit = itemExit()) {
        Box(Modifier.padding(horizontal = (SPACING_DP / 2).dp)) { content() }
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
