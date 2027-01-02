package com.sameerasw.island.duo

import android.graphics.Rect
import android.view.SurfaceControl
import com.sameerasw.island.bridge.SystemBridge

internal object SharedBackdrop {
    private class Watch(
        val displayId: Int,
        val layer: SurfaceControl,
        val area: Rect,
        val onChanged: (Boolean?) -> Unit,
    )

    private val watches = LinkedHashMap<Any, Watch>()

    fun watch(owner: Any, displayId: Int, layer: SurfaceControl, area: Rect, onChanged: (Boolean?) -> Unit) {
        watches.remove(owner)
        watches[owner] = Watch(displayId, layer, area, onChanged)
        apply()
    }

    fun stop(owner: Any) {
        if (watches.remove(owner) != null) apply()
    }

    private fun apply() {
        val latest = watches.values.lastOrNull()
        if (latest == null) {
            SystemBridge.current.stopWatchingBackdrop()
            return
        }
        val area = Rect(latest.area)
        watches.values.forEach { area.union(it.area) }
        SystemBridge.current.watchBackdrop(latest.displayId, latest.layer, area) { light ->
            watches.values.toList().forEach { it.onChanged(light) }
        }
    }
}
