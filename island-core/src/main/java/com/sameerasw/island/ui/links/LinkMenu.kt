package com.sameerasw.island.ui.links

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.round
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenuItem

// Shows the copy link menu for the rows inside, once per window
@Composable
fun LinkMenuHost(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val menu = remember { LinkMenuState() }
    val translator = IslandHost.current.extras.translator?.takeIf { it.isActive }
    var translating by remember { mutableStateOf<String?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        // Rows set this again right after, so anything else leaves it empty
                        if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) LinkTarget.opener = null
                    }
                }
            },
    ) {
        CompositionLocalProvider(LocalLinkMenu provides menu, LocalTranslator provides translator) { content() }
        Box(Modifier.offset { (menu.position - origin).round() }) {
            var path by remember { mutableStateOf<List<String>?>(null) }
            var texts by remember { mutableStateOf<List<Any>>(emptyList()) }
            if (menu.isOpen) {
                path = menu.path
                texts = menu.texts
            }
            CompositionLocalProvider(LocalTranslator provides null) {
                SegmentedDropdownMenu(expanded = menu.isOpen, onDismissRequest = menu::close) {
                    if (texts.isNotEmpty()) {
                        translator?.MenuItems(texts) {
                            menu.close()
                            translating = it
                        }
                    }
                    path?.let { CopyLinkMenuItem(it, menu::close) }
                }
            }
        }
        translating?.let { key -> translator?.Sheet(key) { translating = null } }
    }
}

@Composable
fun CopyLinkMenuItem(path: List<String>, onCopied: () -> Unit) {
    val context = LocalContext.current
    SegmentedDropdownMenuItem(
        text = { TranslatableText(R.string.action_copy_link) },
        onClick = {
            copyLink(context, path)
            onCopied()
        },
        leadingIcon = { Icon(painterResource(R.drawable.rounded_link_24), contentDescription = null) },
    )
}

private fun copyLink(context: Context, path: List<String>) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("island_link", IslandHost.current.extras.linkUrl(path)))
    // Android 13+ shows its own clipboard confirmation
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
    }
}
