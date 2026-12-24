package com.sameerasw.island.duo

import android.annotation.SuppressLint
import android.graphics.Rect
import android.view.SurfaceControl
import android.view.View
import android.view.ViewTreeObserver
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.ui.IslandBackdropBlurSupport

// Follows the ring, and asks Essentials how light the screen behind it is
internal class DuoContrast(
    private val view: View,
    private val area: (Rect) -> Boolean,
    private val onChanged: (Boolean?) -> Unit,
) : View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
    private val bounds = Rect()
    private val watched = Rect()
    private var watchedLayer: SurfaceControl? = null
    private var running = false
    private var pending = false
    private val refreshLater = Runnable(::refresh)

    var enabled = false
        set(value) {
            if (field == value) return
            field = value
            if (value) start() else stop()
        }

    init {
        view.addOnAttachStateChangeListener(this)
    }

    override fun onViewAttachedToWindow(v: View) {
        if (enabled) start()
    }

    override fun onViewDetachedFromWindow(v: View) = stop()

    override fun onPreDraw(): Boolean {
        schedule()
        return true
    }

    // Essentials may have restarted, and forgotten about the ring
    fun renew() {
        watchedLayer = null
        schedule()
    }

    private fun start() {
        if (running || !view.isAttachedToWindow) return
        running = true
        view.viewTreeObserver.addOnPreDrawListener(this)
        schedule()
    }

    private fun stop() {
        if (!running) return
        running = false
        view.viewTreeObserver.removeOnPreDrawListener(this)
        view.removeCallbacks(refreshLater)
        pending = false
        pause()
        onChanged(null)
    }

    private fun pause() {
        if (watched.isEmpty) return
        watched.setEmpty()
        watchedLayer = null
        SystemBridge.current.stopWatchingBackdrop()
    }

    private fun schedule() {
        if (pending || !running) return
        pending = view.postDelayed(refreshLater, SETTLE_MS)
    }

    private fun refresh() {
        pending = false
        if (!running) return
        bounds.setEmpty()
        val display = view.display
        if (display == null || !view.isShown || !area(bounds) || bounds.isEmpty) {
            pause()
            return
        }
        // Without its own window left out, the ring would react to itself
        val layer = windowSurface() ?: return
        if (watched == bounds && watchedLayer === layer) return
        watched.set(bounds)
        watchedLayer = layer
        SystemBridge.current.watchBackdrop(display.displayId, layer, Rect(bounds), onChanged)
    }

    @SuppressLint("BlockedPrivateApi")
    private fun windowSurface(): SurfaceControl? {
        if (!IslandBackdropBlurSupport.apiPresent) return null
        return runCatching {
            val root = View::class.java.getMethod("getViewRootImpl").invoke(view) ?: return null
            (root.javaClass.getMethod("getSurfaceControl").invoke(root) as? SurfaceControl)?.takeIf { it.isValid }
        }.getOrNull()
    }

    private companion object {
        const val SETTLE_MS = 300L
    }
}
