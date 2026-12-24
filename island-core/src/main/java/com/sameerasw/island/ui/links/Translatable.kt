package com.sameerasw.island.ui.links

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import com.sameerasw.island.Translator
import com.sameerasw.island.utils.HapticUtil

// Only set on settings pages, while the host is in translation mode
internal val LocalTranslator = staticCompositionLocalOf<Translator?> { null }

@Composable
internal fun translated(text: String): String = LocalTranslator.current?.translated(text, text, emptyList()) ?: text

// Adds these texts to the menu that a long press opens
internal fun Modifier.translatable(vararg texts: Any?): Modifier = composed {
    if (LocalTranslator.current == null) return@composed Modifier
    val menu = LocalLinkMenu.current ?: return@composed Modifier
    val shown = texts.filterNotNull()
    val view = LocalView.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    Modifier
        .onGloballyPositioned { origin = it.positionInRoot() }
        .pointerInput(menu, shown) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                try {
                    withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation(PointerEventPass.Initial) }
                } catch (_: PointerEventTimeoutCancellationException) {
                    if (!menu.isOpen) HapticUtil.performVirtualKeyHaptic(view)
                    menu.position = origin + down.position
                    menu.texts = (menu.texts + shown).distinct()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }
}
