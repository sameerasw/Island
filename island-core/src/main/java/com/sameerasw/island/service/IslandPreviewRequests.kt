package com.sameerasw.island.service

import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import com.sameerasw.island.R
import com.sameerasw.island.domain.model.ActiveNotificationAlert
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

object IslandPreviewRequests {
    private val _queue = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val queue: SharedFlow<Unit> = _queue

    fun showQueue() {
        _queue.tryEmit(Unit)
    }

    fun showNotification(context: Context) {
        IslandNotificationListener.notifyAlertPosted(
            ActiveNotificationAlert(
                key = "preview_${System.currentTimeMillis()}",
                packageName = context.packageName,
                title = context.getString(R.string.setup_preview_title),
                text = context.getString(R.string.setup_preview_text),
                icon = null,
                contentIntent = null,
                appName = context.getString(R.string.app_name),
                appIcon = context.packageManager.getApplicationIcon(context.packageName).toBitmap(ICON_PX, ICON_PX),
            ),
        )
    }

    private const val ICON_PX = 96
}
