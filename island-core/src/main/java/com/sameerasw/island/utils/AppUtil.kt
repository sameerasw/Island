package com.sameerasw.island.utils

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.sameerasw.island.domain.model.NotificationApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

object AppUtil {
    private const val ICON_SIZE = 96

    private const val MAX_DRAWN_ICON = 192
    private const val ICON_CACHE_ENTRIES = 96

    private val icons = LruCache<String, ImageBitmap>(ICON_CACHE_ENTRIES)

    fun getLowQualityImageBitmap(context: Context, packageName: String): ImageBitmap =
        icons[packageName] ?: run {
            val pm = context.packageManager
            val drawable = runCatching { pm.getApplicationIcon(packageName) }.getOrDefault(pm.defaultActivityIcon)
            render(drawable, ICON_SIZE, ICON_SIZE).asImageBitmap().also { icons.put(packageName, it) }
        }

    suspend fun getInstalledApps(context: Context): List<NotificationApp> =
        withContext(Dispatchers.IO) {
            val launchable = context.packageManager
                .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.applicationInfo }
            toNotificationApps(context, launchable)
        }

    suspend fun getAllApps(context: Context): List<NotificationApp> =
        withContext(Dispatchers.IO) {
            toNotificationApps(context, context.packageManager.getInstalledApplications(0))
        }

    private fun toNotificationApps(context: Context, apps: List<ApplicationInfo>): List<NotificationApp> {
        val pm = context.packageManager
        return apps
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { info ->
                NotificationApp(
                    packageName = info.packageName,
                    appName = pm.getApplicationLabel(info).toString(),
                    isEnabled = false,
                    icon = getLowQualityImageBitmap(context, info.packageName),
                    isSystemApp = info.flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                        info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0,
                    lastUpdated = 0L,
                )
            }
            .sortedBy { it.appName.lowercase() }
    }

    fun drawableToBitmap(drawable: Drawable, size: Int? = null, maxSize: Int = MAX_DRAWN_ICON): Bitmap {
        if (drawable is BitmapDrawable && size == null) return drawable.bitmap
        if (size != null) return render(drawable, size, size)
        val width = drawable.intrinsicWidth.coerceAtLeast(1)
        val height = drawable.intrinsicHeight.coerceAtLeast(1)
        val scale = (maxSize.toFloat() / maxOf(width, height)).coerceAtMost(1f)
        return render(drawable, (width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
    }

    private fun render(drawable: Drawable, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    fun isAndroidAutoRunning(context: Context): Boolean =
        CarConnectionMonitor.isProjecting ||
            context.getSystemService(UiModeManager::class.java)?.currentModeType == Configuration.UI_MODE_TYPE_CAR
}
