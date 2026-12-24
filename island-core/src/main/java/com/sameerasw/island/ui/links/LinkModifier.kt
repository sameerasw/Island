package com.sameerasw.island.ui.links

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import com.sameerasw.island.ui.navigation.IslandLinks
import com.sameerasw.island.utils.HapticUtil
import kotlinx.coroutines.delay
import kotlin.math.max

private const val SETTLE_MS = 300L
private const val SCROLL_WINDOW_FRACTION = 0.6f

// Which of the row's actions opens the sheet its nested links are in
enum class LinkOpener { SETTINGS, CLICK, NONE }

// Makes a row linkable: a long press offers its link, and following the link scrolls to it
fun Modifier.link(key: String, opener: LinkOpener = LinkOpener.SETTINGS): Modifier = composed {
    val parent = LocalLinkPath.current ?: return@composed Modifier
    val path = remember(parent, key) { parent + IslandLinks.segmentOf(key) }
    Modifier.linkMenu(path).linkTarget(path, opener)
}

// Only offers a link, for something that leads elsewhere
fun Modifier.linkTo(path: List<String>): Modifier = composed { Modifier.linkMenu(path) }

private fun Modifier.linkMenu(path: List<String>): Modifier = composed {
    val menu = LocalLinkMenu.current ?: return@composed Modifier
    val row = LocalLinkRow.current
    val view = LocalView.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    SideEffect { row?.path = path }
    val hasOwnMenu = row?.hasOwnMenu == true

    Modifier
        .onGloballyPositioned { origin = it.positionInRoot() }
        .pointerInput(path, menu, hasOwnMenu) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                LinkTarget.opener = path
                if (hasOwnMenu) return@awaitEachGesture
                try {
                    withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation(PointerEventPass.Initial) }
                } catch (_: PointerEventTimeoutCancellationException) {
                    if (!menu.isOpen) HapticUtil.performVirtualKeyHaptic(view)
                    menu.position = origin + down.position
                    menu.path = path
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }
}

private fun Modifier.linkTarget(path: List<String>, opener: LinkOpener): Modifier = composed {
    val row = LocalLinkRow.current
    val open by rememberUpdatedState(
        when (opener) {
            LinkOpener.SETTINGS -> row?.onSettings
            LinkOpener.CLICK -> row?.onClick
            LinkOpener.NONE -> null
        },
    )
    val color = MaterialTheme.colorScheme.primaryContainer
    val shape = MaterialTheme.shapes.extraSmall
    val window = LocalWindowInfo.current
    val requester = remember { BringIntoViewRequester() }
    val pulse = remember { Animatable(0f) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val target = LinkTarget.path

    LaunchedEffect(target) {
        val leadsThrough = LinkTarget.leadsThrough(path)
        if (target == null || (target != path && !leadsThrough)) {
            pulse.snapTo(0f)
            return@LaunchedEffect
        }
        delay(SETTLE_MS)
        val margin = max(0f, window.containerSize.height * SCROLL_WINDOW_FRACTION - size.height) / 2f
        requester.bringIntoView(Rect(0f, -margin, size.width.toFloat(), size.height + margin))
        requester.bringIntoView()
        val action = open
        if (leadsThrough && action != null) {
            if (LinkTarget.open(path)) {
                delay(SETTLE_MS)
                LinkTarget.opener = path
                action()
            }
            return@LaunchedEffect
        }
        pulse.animateTo(0.7f, repeatable(3, tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse))
        pulse.animateTo(0f)
        LinkTarget.finish(target)
    }

    Modifier
        .onGloballyPositioned { size = it.size }
        .bringIntoViewRequester(requester)
        .drawWithContent {
            drawContent()
            if (pulse.value > 0f) drawOutline(shape.createOutline(this.size, layoutDirection, this), color, alpha = pulse.value)
        }
}
