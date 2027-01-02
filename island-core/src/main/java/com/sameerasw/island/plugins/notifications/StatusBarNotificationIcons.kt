package com.sameerasw.island.plugins.notifications

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow

internal data class StatusBarNotificationIcon(val key: String, val image: ImageBitmap, val tintable: Boolean)

internal object StatusBarNotificationIcons {
    val icons = MutableStateFlow<List<StatusBarNotificationIcon>>(emptyList())
}
