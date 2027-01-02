package com.sameerasw.island.ui

import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import com.sameerasw.island.state.CompactCellWidths
import com.sameerasw.island.model.SideBubble
import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.togetherWith
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.sameerasw.island.ui.components.LocalIslandChipInk
import com.sameerasw.island.ui.components.LocalIslandIconColor
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import com.sameerasw.island.state.CompactSideLimits
import androidx.compose.ui.layout.Placeable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Constraints
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.plugins.media.MediaPlugin
import com.sameerasw.island.state.IslandUiState

private fun Modifier.stackGestures(key: String, onTap: () -> Unit, onLongPress: () -> Unit): Modifier =
    pointerInput(key) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            var moved = false
            var up: PointerInputChange? = null
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (up == null && !moved) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    moved = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                    if (!change.pressed) up = change
                }
                true
            } != null
            if (released) {
                up?.takeUnless { moved || it.isConsumed }?.let {
                    it.consume()
                    onTap()
                }
            } else {
                onLongPress()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }

@Composable
private fun ChipUnit(color: Color, spec: IslandLayoutSpec, startNeighbor: Boolean, endNeighbor: Boolean, content: @Composable () -> Unit) {
    val container by animateColorAsState(color, label = "islandChip")
    val ink = Color.Black
    val full = spec.cellSize / 2
    val startRadius by animateDpAsState(if (startNeighbor) 6.dp else full, IslandMotion.float(), label = "chipStart")
    val endRadius by animateDpAsState(if (endNeighbor) 6.dp else full, IslandMotion.float(), label = "chipEnd")
    CompositionLocalProvider(
        LocalIslandIconColor provides ink,
        LocalIslandTextColor provides ink,
        LocalIslandChipInk provides ink,
    ) {
        Row(
            modifier = Modifier
                .height(spec.cellSize)
                .defaultMinSize(minWidth = spec.cellSize)
                .clip(RoundedCornerShape(topStart = startRadius, bottomStart = startRadius, topEnd = endRadius, bottomEnd = endRadius))
                .background(container)
                .padding(horizontal = spec.contentGap / 2),
            horizontalArrangement = Arrangement.spacedBy(spec.cellSpacing / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

private fun scaleOf(cellKey: String, fontScale: Float): Float =
    if (FIXED_SIZE_CELLS.any { cellKey.startsWith(it) }) 1f else fontScale

@Composable
private fun ScaledCell(scale: Float, growth: Float, onHeight: (Int) -> Unit = {}, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val cellSize = LocalIslandCellSize.current
    val reported = Modifier.layout { measurable, c ->
        val placeable = measurable.measure(c)
        onHeight(placeable.height)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    Box(reported.fitHeight()) {
        if (scale == 1f && growth == 1f) {
            content()
        } else {
            CompositionLocalProvider(
                LocalDensity provides Density(base.density * scale * growth, base.fontScale / (scale * growth)),
                LocalIslandCellSize provides cellSize / growth,
            ) { content() }
        }
    }
}

internal fun Modifier.fitHeight(): Modifier =
    layout { measurable, c ->
        val placeable = measurable.measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val limit = c.maxHeight
        val factor = if (limit != Constraints.Infinity && placeable.height > limit) limit.toFloat() / placeable.height else 1f
        val width = (placeable.width * factor).roundToInt().coerceIn(c.minWidth, c.maxWidth)
        val height = (placeable.height * factor).roundToInt().coerceIn(c.minHeight, c.maxHeight)
        layout(width, height) {
            val x = (width - placeable.width * factor) / 2f
            val y = (height - placeable.height * factor) / 2f
            placeable.placeWithLayer(x.roundToInt(), y.roundToInt()) {
                scaleX = factor
                scaleY = factor
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }

private fun slotChipped(i: Int, beforeSlots: Int, beforeUnits: List<SlotUnit>, afterUnits: List<SlotUnit>): Boolean {
    val unit = if (i < beforeSlots) beforeUnits.getOrNull(beforeSlots - 1 - i) else afterUnits.getOrNull(i - beforeSlots)
    return unit?.chipColor != null
}

private class CellEntry(val itemKey: String, val cell: CompactCell)

private class SlotUnit(
    val key: String,
    val itemKey: String,
    val priority: Int,
    val before: Boolean,
    val cells: List<CellEntry>,
    val chipColor: Color?,
    val sideKeys: List<String>,
)

class CompactBubble(
    val progress: () -> Float = { 0f },
    val side: () -> Float = { 0f },
    val extent: () -> Int = { 0 },
)

@Composable
fun CompactTemplate(
    state: IslandUiState,
    spec: IslandLayoutSpec,
    onCellTap: (String) -> Unit,
    onCellLongPress: (String) -> Unit,
    onStackLongPress: (itemKey: String, cellKey: String) -> Unit = { itemKey, _ -> onCellLongPress(itemKey) },
    bubble: CompactBubble = CompactBubble(),
    splitBubble: CompactBubble = CompactBubble(),
    onSlack: (Int) -> Unit = {},
    onBaseWidth: (Int) -> Unit = {},
    onNeed: (bubbleSide: Int, splitSide: Int) -> Unit = { _, _ -> },
) {
    val cellScale = spec.fontScale
    val cellGrowth = if (spec.cameraDiameter > 0.dp) (spec.cellSize / spec.cameraDiameter).coerceAtLeast(1f) else 1f
    val iconColor = LocalIslandIconColor.current
    val primary = MaterialTheme.colorScheme.primary
    val cells = buildMap {
        state.items.values.forEach { item -> item.compact.forEach { put(it.key, item.key to it) } }
    }
    val splitAcrossCamera = spec.growDirection == 0 && state.arrangement.visibleItems.size == 1 &&
        state.arrangement.before.isNotEmpty() && state.arrangement.after.isNotEmpty()
    fun chipColorOf(itemKey: String): Color? =
        state.items[itemKey]?.takeIf { spec.chips && it.chip && !splitAcrossCamera }?.let { it.accent ?: iconColor ?: primary }

    fun chipColorOf(entry: CellEntry): Color? =
        if (entry.cell.chip) entry.cell.chipColor ?: iconColor ?: primary else chipColorOf(entry.itemKey)

    fun group(keys: List<String>, before: Boolean): List<SlotUnit> {
        val units = mutableListOf<MutableList<CellEntry>>()
        keys.forEach { k ->
            val (itemKey, cell) = cells[k] ?: return@forEach
            val last = units.lastOrNull()
            if (chipColorOf(itemKey) != null && last != null && last[0].itemKey == itemKey) {
                last.add(CellEntry(itemKey, cell))
            } else {
                units.add(mutableListOf(CellEntry(itemKey, cell)))
            }
        }
        val ids = units.map { it[0].cell.key }
        return units.map {
            SlotUnit(it[0].cell.key, it[0].itemKey, state.items[it[0].itemKey]?.effectivePriority ?: 0, before, it, chipColorOf(it[0]), ids)
        }
    }

    val beforeUnits = group(state.arrangement.before.reversed(), true).reversed()
    val afterUnits = group(state.arrangement.after, false)

    val known = remember { HashMap<String, SlotUnit>() }
    val contentHeights = remember { mutableStateMapOf<String, Int>() }
    (beforeUnits + afterUnits).forEach { known[it.key] = it }
    val multiPart = (beforeUnits + afterUnits).flatMap { u -> u.cells.map { u.itemKey } }
        .groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    val settled = remember { booleanArrayOf(false) }
    val lingerBefore = remember { intArrayOf(0) }
    val lingerAfter = remember { intArrayOf(0) }
    val trim = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    trim.intValue
    lingerBefore[0] = maxOf(lingerBefore[0], beforeUnits.size)
    lingerAfter[0] = maxOf(lingerAfter[0], afterUnits.size)
    val beforeSlots = lingerBefore[0]
    val afterSlots = lingerAfter[0]
    val beforeCount = beforeSlots

    @Composable
    fun Slot(before: Boolean, index: Int, units: List<SlotUnit>, linger: IntArray) {
        val target = units.getOrNull(index)?.key
        var shown by remember { mutableStateOf(if (settled[0]) null else target) }
        androidx.compose.runtime.LaunchedEffect(target) { shown = target }
        androidx.compose.runtime.LaunchedEffect(index >= units.size, units.size) {
            if (index >= units.size) {
                kotlinx.coroutines.delay(IslandMotion.COMPACT_MS + IslandMotion.wall(80L))
                if (linger[0] > units.size) {
                    linger[0] = units.size
                    trim.intValue++
                }
            }
        }
        val cameraOnEnd = if (spec.growDirection != 0) spec.growDirection < 0 else before
        val towardCamera: (Int) -> Int = { if (cameraOnEnd) it / 2 else -it / 2 }
        val edgeAnchored = spec.growDirection != 0
        AnimatedContent(
            targetState = shown,
            transitionSpec = {
                val from = initialState?.let { known[it] }
                val to = targetState?.let { known[it] }
                val swap = from != null && to != null && from.key !in to.sideKeys && to.key !in from.sideKeys
                val up = (to?.priority ?: 0) < (from?.priority ?: 0)
                val morph = from != null && to != null && from.itemKey == to.itemKey
                val spec2 = when {
                    morph -> fadeIn(motionTween(240, delayMillis = 40)) + scaleIn(IslandMotion.compactFloat(), initialScale = 0.9f) togetherWith
                        fadeOut(motionTween(180)) + scaleOut(IslandMotion.compactFloat(), targetScale = 0.9f)
                    swap -> (fadeIn(IslandMotion.contentIn()) + slideInVertically(IslandMotion.compactOffset) { if (up) it else -it })
                        .togetherWith(fadeOut(IslandMotion.contentOut()) + slideOutVertically(IslandMotion.compactOffset) { if (up) -it else it })
                    else -> (
                        fadeIn(motionTween(260, delayMillis = 60)) +
                            (if (edgeAnchored) EnterTransition.None else slideInHorizontally(IslandMotion.compactOffset, towardCamera)) +
                            scaleIn(IslandMotion.compactFloat(), initialScale = 0.5f)
                        ).togetherWith(
                            fadeOut(motionTween(220)) +
                                (if (edgeAnchored) ExitTransition.None else slideOutHorizontally(IslandMotion.compactOffset, towardCamera)) +
                                scaleOut(IslandMotion.compactFloat(), targetScale = 0.5f),
                        )
                }
                spec2.using(SizeTransform(clip = true) { _, _ -> IslandMotion.compactSize })
            },
            contentAlignment = Alignment.Center,
            label = "compactSlot",
            modifier = Modifier
                .animatePlacement(fromEnd = spec.growDirection == 0 && !before)
                .height(spec.cellSize),
        ) { k ->
            val unit = k?.let { known[it] }
            val live = k != null && k == target
            if (unit != null) {
                val stackKey = unit.cells.map { it.cell.key }
                    .firstOrNull { it == NOTIFICATION_QUEUE_CELL || it.startsWith(INLINE_BUBBLE_CELL) }
                val tap = if (stackKey != null) {
                    Modifier.stackGestures(
                        key = stackKey,
                        onTap = { onCellTap(unit.itemKey) },
                        onLongPress = { onStackLongPress(unit.itemKey, stackKey) },
                    )
                } else {
                    Modifier.pointerInput(unit.itemKey) {
                        detectTapGestures(
                            onTap = { onCellTap(unit.itemKey) },
                            onLongPress = { onCellLongPress(unit.itemKey) },
                        )
                    }
                }
                val measured = tap.clipToBounds().layout { measurable, c ->
                    val p = measurable.measure(c.copy(maxWidth = Constraints.Infinity))
                    if (live) com.sameerasw.island.state.CompactCellWidths.record(unit.cells.map { it.cell.key }, p.width)
                    if (p.width > c.maxWidth && c.minWidth == 0) {
                        layout(0, 0) {}
                    } else {
                        val w = p.width.coerceIn(c.minWidth, c.maxWidth)
                        layout(w, p.height) { p.place(0, 0) }
                    }
                }
                if (unit.chipColor != null) {
                    Box(measured) {
                        val at = units.indexOfFirst { it.key == unit.key }
                        val innerNeighbor = at > 0 && units[at - 1].chipColor != null
                        val outerNeighbor = at >= 0 && units.getOrNull(at + 1)?.chipColor != null
                        ChipUnit(unit.chipColor, spec, startNeighbor = if (before) outerNeighbor else innerNeighbor, endNeighbor = if (before) innerNeighbor else outerNeighbor) {
                            unit.cells.forEachIndexed { memberIndex, member ->
                                Box(
                                    modifier = Modifier
                                        .height(spec.cellSize)
                                        .then(
                                            if (member.cell.key.endsWith(".art") || member.cell.key.endsWith(".avatar")) {
                                                Modifier
                                            } else if (member.cell.chip && !member.cell.edgePadded) {
                                                Modifier.defaultMinSize(minWidth = (spec.cellSize - spec.contentGap).coerceAtLeast(0.dp))
                                            } else if (unit.itemKey in multiPart || unit.cells.size > 1) {
                                                Modifier.padding(
                                                    start = if (memberIndex == 0) spec.contentGap * 2 / 3 else 0.dp,
                                                    end = if (memberIndex == unit.cells.lastIndex) spec.contentGap * 2 / 3 else 0.dp,
                                                )
                                            } else {
                                                Modifier.defaultMinSize(minWidth = spec.cellSize).padding(horizontal = spec.contentGap * 2 / 3)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) { ScaledCell(scaleOf(member.cell.key, cellScale), cellGrowth) { member.cell.content() } }
                            }
                        }
                    }
                } else {
                    Box(measured.height(spec.cellSize), contentAlignment = Alignment.Center) {
                        val cellKey = unit.cells[0].cell.key
                        ScaledCell(scaleOf(cellKey, cellScale), cellGrowth, { if (contentHeights[cellKey] != it) contentHeights[cellKey] = it }) {
                            unit.cells[0].cell.content()
                        }
                    }
                }
            }
        }
    }

    val dismissPull = LocalDismissPull.current
    fun Placeable.PlacementScope.tucked(cell: Placeable, x: Int, y: Int, camera: Float) {
        cell.placeWithLayer(x, y) {
            val pull = dismissPull().coerceIn(0f, 1f)
            translationX = (camera - (x + cell.width / 2f)) * pull
            alpha = if (pull >= DISMISS_TUCKED) 0f else 1f
        }
    }

    Layout(
        modifier = Modifier.height(spec.compactHeight),
        content = {
            for (i in beforeSlots - 1 downTo 0) key("b$i") { Slot(true, i, beforeUnits, lingerBefore) }
            for (i in 0 until afterSlots) key("a$i") { Slot(false, i, afterUnits, lingerAfter) }
            SideEffect { settled[0] = true }
        },
    ) { measurables, constraints ->
        val spacing = maxOf(spec.cellSpacing, MIN_CELL_SPACING).roundToPx()
        val cameraSlot = spec.cameraSlotWidth.roundToPx()
        val limitLeft = CompactSideLimits.left.intValue
        val limitRight = CompactSideLimits.right.intValue
        val reserve = spacing + ((spec.compactHeight - spec.cellSize * TYPICAL_CONTENT_FRACTION) / 2).roundToPx()
        val bubbleNow = if (state.sideBubble != null) bubble.extent().coerceAtLeast(0) else 0
        CompactCellWidths.bubbleExtent =
            if (state.sideBubble != null) maxOf(bubbleNow, CompactCellWidths.bubbleExtent) else 0
        val splitNow = if (state.splitBubble != null) splitBubble.extent().coerceAtLeast(0) else 0
        CompactCellWidths.splitBubbleExtent =
            if (state.splitBubble != null) maxOf(splitNow, CompactCellWidths.splitBubbleExtent) else 0
        val centered = spec.growDirection == 0
        val side = if (centered) bubble.side().coerceIn(0f, 1f) else 0f
        val bubbleOnRight = side >= 0.5f
        val splitSide = if (centered) splitBubble.side().coerceIn(0f, 1f) else 0f
        val splitOnRight = splitSide >= 0.5f
        fun reserveOf(hub: SideBubble?, now: Int, slot: CompactBubble): Int = hub?.let {
            minOf(now, (spec.compactHeight.toPx() * overlapMinFactor(it.icons)).roundToInt() + spec.contentGap.roundToPx())
        } ?: (slot.extent().coerceAtLeast(0) * slot.progress().coerceIn(0f, 1f)).roundToInt()
        val hubReserve = reserveOf(state.sideBubble, bubbleNow, bubble)
        val activityReserve = if (centered) reserveOf(state.splitBubble, splitNow, splitBubble) else 0
        val reserveLeft = (if (bubbleOnRight) 0 else hubReserve) + (if (splitOnRight) 0 else activityReserve)
        val reserveRight = (if (bubbleOnRight) hubReserve else 0) + (if (splitOnRight) activityReserve else 0)
        fun bodyLimit(limit: Int, taken: Int) = if (limit == Int.MAX_VALUE) limit else (limit - taken).coerceAtLeast(0)
        val bodyLimitLeft = bodyLimit(limitLeft, reserveLeft)
        val bodyLimitRight = bodyLimit(limitRight, reserveRight)
        val measuredSlots = arrayOfNulls<Placeable>(measurables.size)
        fun measureBudgeted(order: List<Int>, limit: Int) {
            var budget = if (limit == Int.MAX_VALUE) Int.MAX_VALUE else (limit - reserve).coerceAtLeast(0)
            order.forEach { i ->
                val max = if (budget == Int.MAX_VALUE) Constraints.Infinity else budget
                val p = measurables[i].measure(Constraints(maxWidth = max, maxHeight = constraints.maxHeight))
                measuredSlots[i] = p
                if (budget != Int.MAX_VALUE && p.width > 0) budget = (budget - p.width - spacing).coerceAtLeast(0)
            }
        }
        val all = measurables.indices.toList()
        when {
            cameraSlot == 0 -> measureBudgeted(all, Int.MAX_VALUE)
            spec.growDirection > 0 -> measureBudgeted(all, limitRight)
            spec.growDirection < 0 -> measureBudgeted(all.reversed(), limitLeft)
            else -> {
                measureBudgeted((beforeCount - 1 downTo 0).toList(), bodyLimitLeft)
                measureBudgeted((beforeCount until measurables.size).toList(), bodyLimitRight)
            }
        }
        val placeables = measuredSlots.map { it!! }
        val chipPlaceables = placeables.filterIndexed { i, _ -> slotChipped(i, beforeSlots, beforeUnits, afterUnits) }.toSet()
        val left = placeables.take(beforeCount).filter { it.width > 0 }
        val right = placeables.drop(beforeCount).filter { it.width > 0 }
        val chipGap = 2.dp.roundToPx()
        val itemOf = HashMap<Placeable, String>()
        val contentHeightOf = HashMap<Placeable, Int>()
        placeables.forEachIndexed { i, p ->
            val unit = if (i < beforeSlots) beforeUnits.getOrNull(beforeSlots - 1 - i) else afterUnits.getOrNull(i - beforeSlots)
            if (unit != null) itemOf[p] = unit.itemKey
            if (unit != null && unit.chipColor == null) contentHeights[unit.cells[0].cell.key]?.let { contentHeightOf[p] = it }
        }
        val siblingGap = spacing / 2
        val mediaGap = maxOf(spacing, MEDIA_CELL_SPACING.roundToPx())
        fun gapAfter(list: List<Placeable>, i: Int) = when {
            i >= list.lastIndex -> spacing
            list[i] in chipPlaceables && list[i + 1] in chipPlaceables -> chipGap
            itemOf[list[i]] == MediaPlugin.ITEM_KEY && itemOf[list[i + 1]] == MediaPlugin.ITEM_KEY -> mediaGap
            itemOf[list[i]] != null && itemOf[list[i]] == itemOf[list[i + 1]] -> siblingGap
            else -> spacing
        }
        fun content(list: List<Placeable>) = if (list.isEmpty()) 0 else list.sumOf { it.width } + list.indices.sumOf { if (it < list.lastIndex) gapAfter(list, it) else 0 }
        val height = spec.compactHeight.roundToPx()
        
        val squareCell = spec.cellSize.roundToPx()
        fun edgeInset(outer: Placeable?) =
            if (outer == null) 0 else ((height - (contentHeightOf[outer] ?: squareCell)) / 2).coerceAtLeast(0)
        if (cameraSlot == 0) {
            val cells = left + right
            onSlack(if (spec.balanceCompact) bubble.extent().coerceAtLeast(0) else 0)
            if (cells.isEmpty()) return@Layout layout(0, height) {}
            val startInset = edgeInset(cells.first())
            val endInset = edgeInset(cells.last())
            val width = startInset + endInset + content(cells)
            onBaseWidth(width)
            onNeed(-1, -1)
            return@Layout layout(width, height) {
                var x = startInset
                cells.forEachIndexed { index, it ->
                    tucked(it, x, (height - it.height) / 2, width / 2f)
                    x += it.width + gapAfter(cells, index)
                }
            }
        }
        if (spec.growDirection != 0) {
            val cells = left + right
            val inset = edgeInset(if (spec.growDirection > 0) cells.lastOrNull() else cells.firstOrNull())
            val body = content(cells) + if (cells.isEmpty()) 0 else spacing + inset
            val width = cameraSlot + body
            onBaseWidth(width)
            onNeed(-1, -1)
            return@Layout layout(width, height) {
                var x = if (spec.growDirection > 0) cameraSlot + spacing else inset
                val camera = if (spec.growDirection > 0) cameraSlot / 2f else width - cameraSlot / 2f
                cells.forEachIndexed { index, it ->
                    tucked(it, x, (height - it.height) / 2, camera)
                    x += it.width + gapAfter(cells, index)
                }
            }
        }
        // Cells hug the outer ends with the same edge padding on both sides; the slack sits around the camera.
        val leftInset = edgeInset(left.firstOrNull())
        val rightInset = edgeInset(right.lastOrNull())
        val hasCells = left.isNotEmpty() || right.isNotEmpty()
        val edge = if (hasCells) spacing else 0
        val needLeft = content(left) + leftInset + edge
        val needRight = content(right) + rightInset + edge
        val t = if (!hasCells) 0f else if (spec.balanceCompact) bubble.progress().coerceIn(0f, 1f) else 1f
        val mirrored = maxOf(needLeft, needRight)
        val extent = if (spec.balanceCompact) bubble.extent().coerceAtLeast(0) else 0
        val splitProgress = splitBubble.progress().coerceIn(0f, 1f)
        onSlack(if (spec.balanceCompact) extent else needRight - needLeft)
        val leftSide: Int
        val rightSide: Int
        if (spec.balanceCompact && splitProgress > 0.001f) {
            val main = extent * bubble.progress().coerceIn(0f, 1f)
            val activity = splitBubble.extent().coerceAtLeast(0) * splitProgress
            val onLeft = main * (1f - side) + activity * (1f - splitSide)
            val onRight = main * side + activity * splitSide
            val total = if (hasCells) maxOf(needLeft + onLeft, needRight + onRight) else 0f
            leftSide = (total - onLeft).roundToInt().coerceIn(0, bodyLimitLeft)
            rightSide = (total - onRight).roundToInt().coerceIn(0, bodyLimitRight)
        } else {
            val leftNear = maxOf(needLeft, needRight - extent)
            val rightNear = maxOf(needRight, needLeft - extent)
            val balancedLeft = if (spec.balanceCompact) leftNear + (rightNear + extent - leftNear) * side else needLeft.toFloat()
            val balancedRight = if (spec.balanceCompact) leftNear + extent + (rightNear - leftNear - extent) * side else needRight.toFloat()
            leftSide = (mirrored + (balancedLeft - mirrored) * t).roundToInt().coerceAtMost(bodyLimitLeft)
            rightSide = (mirrored + (balancedRight - mirrored) * t).roundToInt().coerceAtMost(bodyLimitRight)
        }
        onBaseWidth(minOf(mirrored, bodyLimitLeft, bodyLimitRight) * 2 + cameraSlot)
        onNeed(
            if (bubbleOnRight) needRight else needLeft,
            if (splitOnRight) needRight else needLeft,
        )
        CompactCellWidths.nearSide.intValue = minOf(leftSide, rightSide)
        val width = leftSide + rightSide + cameraSlot
        layout(width, height) {
            val camera = leftSide + cameraSlot / 2f
            var x = leftInset
            left.forEachIndexed { index, it ->
                tucked(it, x, (height - it.height) / 2, camera)
                x += it.width + gapAfter(left, index)
            }
            x = width - rightInset - content(right)
            right.forEachIndexed { index, it ->
                tucked(it, x, (height - it.height) / 2, camera)
                x += it.width + gapAfter(right, index)
            }
        }
    }
}

internal const val OPTICAL_INSET_RATIO = 0.15f

private val MIN_CELL_SPACING = 4.dp

private val MEDIA_CELL_SPACING = 8.dp

internal const val NOTIFICATION_QUEUE_CELL = "notif.queue"

private const val INLINE_BUBBLE_CELL = "bubble.inline."

private val FIXED_SIZE_CELLS = listOf("notif.", "bubble.inline.", "media.pill")

private const val TYPICAL_CONTENT_FRACTION = 0.7f

internal const val DISMISS_TUCKED = 0.97f

internal val LocalDismissPull = staticCompositionLocalOf<() -> Float> { { 0f } }
