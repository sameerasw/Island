package com.sameerasw.island.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.sameerasw.island.R
import com.sameerasw.island.ui.modifiers.appMarquee
import com.sameerasw.island.ui.theme.toolbarContainerColor
import com.sameerasw.island.ui.theme.toolbarContentColor
import com.sameerasw.island.ui.theme.toolbarPillColor
import com.sameerasw.island.ui.theme.toolbarSelectedContentColor
import com.sameerasw.island.utils.HapticUtil
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val TITLE_BLEED_START = 56.dp
private val TITLE_BLEED_END = 4.dp
private val TITLE_FADE = 12.dp
private val LABEL_START_PADDING = 12.dp
private val LABEL_END_PADDING = 4.dp
private val LABEL_FADE = 8.dp
private val ITEM_GAP = 2.dp
private const val UNLABELED_SLOTS = 5

private fun pillCoverage(bounds: Pair<Float, Float>?, pillLeft: Float, pillRight: Float): Float {
    if (bounds == null) return 0f
    val width = bounds.second - bounds.first
    if (width <= 0f) return 0f
    val overlap = (minOf(bounds.second, pillRight) - maxOf(bounds.first, pillLeft)).coerceAtLeast(0f)
    return (overlap / width).coerceIn(0f, 1f)
}

data class ToolbarItem(
    val iconRes: Int,
    val labelRes: Int,
    val onClick: () -> Unit,
    val effect: ToolbarIconEffect,
    val onIconPlaced: ((Rect) -> Unit)? = null,
    val iconAlpha: (() -> Float)? = null,
    val iconSlot: (() -> Float)? = null,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun IslandFloatingToolbar(
    items: List<ToolbarItem>,
    selectedIndex: Int,
    floatingActionButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onBackClick: (() -> Unit)? = null,
    backCollapsed: Boolean = false,
    showLabels: Boolean = true,
) {
    val view = LocalView.current
    val itemBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    // The pill's front edge arrives first and its back edge springs after it
    val lead = remember { Animatable(1f) }
    val trail = remember { Animatable(1f) }
    var fromIndex by remember { mutableIntStateOf(selectedIndex) }
    var toIndex by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex == toIndex) return@LaunchedEffect
        fromIndex = toIndex
        toIndex = selectedIndex
        lead.snapTo(0f)
        trail.snapTo(0f)
        launch { lead.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) }
        trail.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
    }

    val contentColor = toolbarContentColor()
    val containerColor = toolbarContainerColor()
    val pillColor = toolbarPillColor()
    val selectedColor = toolbarSelectedContentColor()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val maxTabbedWidth = (screenWidth - 32.dp - 8.dp - 64.dp).coerceAtLeast(48.dp)
    val iconSlotsWidth = (48.dp + ITEM_GAP) * (items.size - 1).coerceAtLeast(0)
    val labels = items.map { stringResource(it.labelRes) }
    val labelWidth = remember(labels, labelStyle, density) {
        with(density) { labels.maxOf { textMeasurer.measure(it, labelStyle, maxLines = 1, softWrap = false).size.width }.toDp() }
    }
    // Sized for the longest label, so the toolbar keeps its width on every tab and page
    val labeledWidth = (LABEL_START_PADDING + 24.dp + LABEL_FADE * 2 + labelWidth + LABEL_END_PADDING)
        .coerceIn(48.dp, (maxTabbedWidth - iconSlotsWidth).coerceAtLeast(48.dp))
    val tabbedWidth = if (showLabels) {
        iconSlotsWidth + labeledWidth
    } else {
        (48.dp * UNLABELED_SLOTS + ITEM_GAP * (UNLABELED_SLOTS - 1)).coerceAtMost(maxTabbedWidth)
    }
    val evenWidth = (tabbedWidth - ITEM_GAP * (items.size - 1)) / items.size
    val titleWidth = (tabbedWidth - 48.dp - 8.dp).coerceAtLeast(0.dp)

    val collapse by animateFloatAsState(
        targetValue = if (backCollapsed) 1f else 0f,
        animationSpec = tween(380, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        label = "back_collapse",
    )
    // Kept so the outgoing back mode still has its content while it fades out
    var latestTitle by remember { mutableStateOf(title) }
    var latestOnBack by remember { mutableStateOf(onBackClick) }
    if (title != null) latestTitle = title
    if (onBackClick != null) latestOnBack = onBackClick

    HorizontalFloatingToolbar(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .height(56.dp),
        expanded = true,
        contentPadding = PaddingValues(4.dp),
        floatingActionButton = floatingActionButton,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
            toolbarContentColor = contentColor,
            toolbarContainerColor = containerColor,
        ),
        content = {
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = onBackClick != null,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith
                            (fadeOut() + scaleOut(targetScale = 0.85f)) using SizeTransform(clip = false)
                    },
                    contentAlignment = Alignment.Center,
                    label = "toolbar_mode",
                ) { isBackMode ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isBackMode) {
                            IconButton(
                                onClick = {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    latestOnBack?.invoke()
                                },
                                modifier = Modifier
                                    .zIndex(1f)
                                    .sharedBounds(
                                        rememberSharedContentState(key = "toolbar_pill"),
                                        this@AnimatedContent,
                                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                    )
                                    .height(48.dp)
                                    .width(48.dp + (8.dp + titleWidth) * collapse),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    contentColor = selectedColor,
                                    containerColor = pillColor,
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.rounded_arrow_back_24),
                                    contentDescription = stringResource(R.string.action_back),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp * (1f - collapse)))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .layout { measurable, constraints ->
                                        val visible = (titleWidth * (1f - collapse)).roundToPx()
                                        val start = TITLE_BLEED_START.roundToPx()
                                        val end = TITLE_BLEED_END.roundToPx()
                                        val placeable = measurable.measure(
                                            constraints.copy(minWidth = visible + start + end, maxWidth = visible + start + end),
                                        )
                                        layout(visible, placeable.height) { placeable.placeRelative(-start, 0) }
                                    }
                                    .graphicsLayer {
                                        alpha = 1f - collapse
                                        compositingStrategy = CompositingStrategy.Offscreen
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        drawFadedEdges(TITLE_FADE.toPx())
                                    },
                            ) {
                                AnimatedContent(
                                    targetState = latestTitle.orEmpty(),
                                    transitionSpec = {
                                        (fadeIn() + slideInVertically { it / 2 }) togetherWith
                                            (fadeOut() + slideOutVertically { -it / 2 }) using SizeTransform(clip = false)
                                    },
                                    contentAlignment = Alignment.Center,
                                    label = "toolbar_title",
                                ) { shownTitle ->
                                    Text(
                                        text = shownTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = contentColor,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .appMarquee()
                                            .padding(start = TITLE_BLEED_START - TITLE_BLEED_END),
                                    )
                                }
                            }
                        } else {
                            val target = itemBounds[toIndex]
                            val start = itemBounds[fromIndex] ?: target
                            val pill = if (target != null && start != null) {
                                val movingRight = toIndex > fromIndex
                                val left = lerp(start.first, target.first, if (movingRight) trail.value else lead.value)
                                val right = lerp(start.second, target.second, if (movingRight) lead.value else trail.value)
                                left to right
                            } else {
                                null
                            }
                            var rowSize by remember { mutableStateOf(IntSize.Zero) }
                            var pillPosition by remember { mutableStateOf(Offset.Zero) }
                            Box(
                                contentAlignment = AbsoluteAlignment.CenterLeft,
                                modifier = Modifier.onSizeChanged { rowSize = it },
                            ) {
                                if (pill != null) {
                                    Box(
                                        Modifier
                                            .absoluteOffset { IntOffset(pill.first.roundToInt(), 0) }
                                            .sharedBounds(
                                                rememberSharedContentState(key = "toolbar_pill"),
                                                this@AnimatedContent,
                                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                                renderInOverlayDuringTransition = false,
                                            )
                                            .width(with(density) { (pill.second - pill.first).coerceAtLeast(0f).toDp() })
                                            .height(48.dp)
                                            .onPlaced { pillPosition = it.positionInParent() }
                                            .drawBehind {
                                                val pillPath = Path().apply {
                                                    addRoundRect(RoundRect(size.toRect(), CornerRadius(size.height / 2f)))
                                                }
                                                val rowRect = Rect(
                                                    -pillPosition.x,
                                                    -pillPosition.y,
                                                    rowSize.width - pillPosition.x,
                                                    rowSize.height - pillPosition.y,
                                                )
                                                val row = Path().apply {
                                                    addRoundRect(RoundRect(rowRect, CornerRadius(rowRect.height / 2f)))
                                                }
                                                drawPath(Path.combine(PathOperation.Intersect, pillPath, row), pillColor)
                                            },
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ITEM_GAP)) {
                                    items.forEachIndexed { index, item ->
                                        val isSelected = selectedIndex == index
                                        val itemWidth by animateDpAsState(
                                            targetValue = if (!showLabels) evenWidth else if (isSelected) labeledWidth else 48.dp,
                                            animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
                                            label = "item_width_$index",
                                        )
                                        val coverage = if (pill != null) {
                                            pillCoverage(itemBounds[index], pill.first, pill.second)
                                        } else if (isSelected) {
                                            1f
                                        } else {
                                            0f
                                        }
                                        ToolbarTab(
                                            item = item,
                                            isSelected = isSelected,
                                            tint = lerp(contentColor, selectedColor, coverage),
                                            showLabel = showLabels && isSelected,
                                            modifier = Modifier
                                                .onPlaced { coords ->
                                                    val x = coords.positionInParent().x
                                                    itemBounds[index] = x to x + coords.size.width
                                                }
                                                .width(itemWidth)
                                                .height(48.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun ToolbarTab(item: ToolbarItem, isSelected: Boolean, showLabel: Boolean, tint: Color, modifier: Modifier) {
    val view = LocalView.current
    val iconSlot = if (showLabel) item.iconSlot else null
    IconButton(
        onClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            item.onClick()
        },
        modifier = modifier,
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Transparent),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = when {
                iconSlot != null -> Modifier.padding(horizontal = LABEL_END_PADDING)
                showLabel -> Modifier.padding(start = LABEL_START_PADDING, end = LABEL_END_PADDING)
                else -> Modifier
            },
        ) {
            Box(
                modifier = if (iconSlot != null) {
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val gap = (LABEL_START_PADDING - LABEL_END_PADDING).roundToPx()
                        val width = ((placeable.width + gap) * iconSlot().coerceIn(0f, 1f)).roundToInt()
                        layout(width, placeable.height) { placeable.placeRelative(width - placeable.width, 0) }
                    }
                } else {
                    Modifier
                },
            ) {
                AnimatedToolbarIcon(
                    iconRes = item.iconRes,
                    contentDescription = stringResource(item.labelRes),
                    tint = tint,
                    selected = isSelected,
                    effect = item.effect,
                    modifier = Modifier
                        .size(24.dp)
                        .onGloballyPositioned { item.onIconPlaced?.invoke(Rect(it.positionInWindow(), it.size.toSize())) }
                        .graphicsLayer { alpha = item.iconAlpha?.invoke() ?: 1f },
                )
            }
            if (showLabel) {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawFadedEdges(LABEL_FADE.toPx())
                        }
                        .appMarquee(iterations = Int.MAX_VALUE)
                        .padding(horizontal = LABEL_FADE),
                )
            }
        }
    }
}

private fun DrawScope.drawFadedEdges(widthPx: Float) {
    if (size.width <= 0f) return
    val fade = (widthPx / size.width).coerceAtMost(0.5f)
    drawRect(
        brush = Brush.horizontalGradient(
            0f to Color.Transparent,
            fade to Color.Black,
            1f - fade to Color.Black,
            1f to Color.Transparent,
        ),
        blendMode = BlendMode.DstIn,
    )
}
