package com.sameerasw.island.duo

import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.Surface
import android.view.WindowManager
import com.sameerasw.island.data.IslandSettings
import kotlin.math.abs

internal class DuoPlacement(val centerX: Float, val centerY: Float, val cameraRadius: Float) {
    fun ringReach(settings: IslandSettings, density: Float): Float = (cameraRadius + 20f * density) * settings.getDuoRingRadius()

    companion object {
        @Suppress("DEPRECATION")
        fun resolve(wm: WindowManager, settings: IslandSettings): DuoPlacement {
            val display = wm.defaultDisplay
            val metrics = DisplayMetrics().also(display::getRealMetrics)
            val width = metrics.widthPixels.toFloat()
            val height = metrics.heightPixels.toFloat()
            val rotation = display.rotation
            val size = settings.getDuoCameraSize()
            val fallbackRadius = 18f * metrics.density * size
            val x = settings.getDuoCameraOffsetX() / 100f
            val y = settings.getDuoCameraOffsetY() / 100f

            if (!settings.isDuoAutoDetectEnabled()) {
                return when (rotation) {
                    Surface.ROTATION_90 -> DuoPlacement(width * y, height * (1f - x), fallbackRadius)
                    Surface.ROTATION_270 -> DuoPlacement(width * (1f - y), height * x, fallbackRadius)
                    Surface.ROTATION_180 -> DuoPlacement(width * (1f - x), height * (1f - y), fallbackRadius)
                    else -> DuoPlacement(width * x, height * y, fallbackRadius)
                }
            }
            val cutouts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) display.cutout?.boundingRects.orEmpty() else emptyList()
            val cutout = cutouts.minByOrNull { distanceToCameraEdge(it, rotation, width, height) }
                ?: return DuoPlacement(width * x, height * y, fallbackRadius)
            val radius = maxOf(cutout.width(), cutout.height()) / 2f * size
            return DuoPlacement(cutout.exactCenterX(), cutout.exactCenterY(), if (radius > 0f) radius else fallbackRadius)
        }

        // The camera's edge turns with the phone, and the one closest to the middle of that edge wins a tie
        private fun distanceToCameraEdge(rect: Rect, rotation: Int, width: Float, height: Float): Float = when (rotation) {
            Surface.ROTATION_90 -> rect.left * 4f + abs(rect.centerY() - height / 2f)
            Surface.ROTATION_270 -> (width - rect.right) * 4f + abs(rect.centerY() - height / 2f)
            Surface.ROTATION_180 -> (height - rect.bottom) * 4f + abs(rect.centerX() - width / 2f)
            else -> rect.top * 4f + abs(rect.centerX() - width / 2f)
        }
    }
}
