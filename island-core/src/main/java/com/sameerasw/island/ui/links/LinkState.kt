package com.sameerasw.island.ui.links

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset

// Where the rows below are, or null when they can't be linked to
val LocalLinkPath = compositionLocalOf<List<String>?> { null }

internal val LocalLinkMenu = staticCompositionLocalOf<LinkMenuState?> { null }

internal val LocalLinkRow = compositionLocalOf<LinkRow?> { null }

// What a row does, so that a link can open its sheet
class LinkRow(val onSettings: (() -> Unit)? = null, val onClick: (() -> Unit)? = null, val hasOwnMenu: Boolean = false) {
    var path by mutableStateOf<List<String>?>(null)
        internal set
}

internal class LinkMenuState {
    var path by mutableStateOf<List<String>?>(null)
    var texts by mutableStateOf<List<Any>>(emptyList())
    var position by mutableStateOf(Offset.Zero)
    val isOpen get() = path != null || texts.isNotEmpty()

    fun close() {
        path = null
        texts = emptyList()
    }
}

// The link that is being followed
object LinkTarget {
    var path by mutableStateOf<List<String>?>(null)
        private set

    // The last row that was touched, which is the one that opens the next sheet
    internal var opener: List<String>? = null
    private val opened = HashSet<List<String>>()

    fun follow(target: List<String>) {
        opened.clear()
        path = target
    }

    fun finish(target: List<String>) {
        if (path == target) path = null
    }

    internal fun leadsThrough(step: List<String>): Boolean =
        path?.let { it.size > step.size && it.subList(0, step.size) == step } == true

    internal fun open(step: List<String>): Boolean = opened.add(step)
}
