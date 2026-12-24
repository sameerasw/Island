package com.sameerasw.island.link

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.edit
import androidx.core.graphics.drawable.toBitmap
import com.sameerasw.island.R
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.domain.model.ActiveNotificationAlert
import com.sameerasw.island.remote.RemoteProviderOptions
import com.sameerasw.island.service.IslandNotificationListener
import com.sameerasw.island.state.IslandItemsState
import com.sameerasw.island.ui.IslandBackdropBlurSupport
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.OwnAppForeground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

// The pill's side of the link: it owns the settings file and the live state
class IslandLinkProvider : ContentProvider() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var prefs: SharedPreferences

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        val app = context ?: return@OnSharedPreferenceChangeListener
        if (key == null || key.startsWith(HAPTICS_PREFIX)) HapticUtil.initialize(app)
        app.contentResolver.notifyChange(IslandLink.preferencesUri(app), null)
    }

    override fun onCreate(): Boolean {
        val app = context ?: return false
        prefs = app.getSharedPreferences(IslandSettings.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val data = extras ?: Bundle.EMPTY
        return when (method) {
            IslandLink.READ_PREFERENCES -> PreferenceBundle.of(prefs.all)
            IslandLink.WRITE_PREFERENCES -> write(data)
            IslandLink.READ_STATE -> LiveState.capture()
            IslandLink.EXPORT_ESSENTIALS -> Bundle().apply { putString(IslandLink.JSON, SystemBridge.current.exportConfig()) }
            IslandLink.CONNECT_ESSENTIALS -> onMain { SystemBridge.current.connect() }
            IslandLink.PREVIEW -> onMain(::preview)
            IslandLink.SET_OPTION -> onMain {
                RemoteProviderOptions.change(
                    data.getString(IslandLink.PACKAGE).orEmpty(),
                    data.getString(IslandLink.KEY).orEmpty(),
                    data.getBoolean(IslandLink.CHECKED),
                )
            }
            IslandLink.SET_VISIBLE -> {
                val token = data.getBinder(IslandLink.TOKEN)
                val visible = data.getBoolean(IslandLink.VISIBLE)
                onMain { setVisible(token, visible) }
            }
            else -> null
        }
    }

    private fun onMain(block: () -> Unit): Bundle {
        mainHandler.post(block)
        return Bundle.EMPTY
    }

    private fun write(data: Bundle): Bundle {
        val removed = data.getStringArrayList(IslandLink.REMOVED).orEmpty()
        val values = PreferenceBundle.read(data.getBundle(IslandLink.VALUES) ?: Bundle.EMPTY)
        prefs.edit {
            if (data.getBoolean(IslandLink.CLEAR)) clear()
            removed.forEach { remove(it) }
            values.forEach { (key, value) ->
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is String -> putString(key, value)
                    is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
        }
        return Bundle.EMPTY
    }

    private var visibleToken: IBinder? = null
    private val appDied = IBinder.DeathRecipient { mainHandler.post { OwnAppForeground.setOtherProcessVisible(false) } }

    private fun setVisible(token: IBinder?, visible: Boolean) {
        visibleToken?.let { runCatching { it.unlinkToDeath(appDied, 0) } }
        visibleToken = null
        val alive = visible && token != null && runCatching { token.linkToDeath(appDied, 0) }.isSuccess
        if (alive) visibleToken = token
        OwnAppForeground.setOtherProcessVisible(alive)
    }

    private fun preview() {
        val app = context ?: return
        IslandNotificationListener.notifyAlertPosted(
            ActiveNotificationAlert(
                key = "preview_${System.currentTimeMillis()}",
                packageName = app.packageName,
                title = app.getString(R.string.setup_preview_title),
                text = app.getString(R.string.setup_preview_text),
                icon = null,
                contentIntent = null,
                appName = app.getString(R.string.app_name),
                appIcon = app.packageManager.getApplicationIcon(app.packageName).toBitmap(PREVIEW_ICON_PX, PREVIEW_ICON_PX),
            ),
        )
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0

    companion object {
        private const val HAPTICS_PREFIX = "app_haptics_"
        private const val PREVIEW_ICON_PX = 96
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

        fun publishState(context: Context) {
            val app = context.applicationContext
            scope.launch {
                combine(SystemBridge.current.status, IslandItemsState.presence, RemoteProviderOptions.options, IslandBackdropBlurSupport.layerState) { _, _, _, _ -> }
                    .collect { app.contentResolver.notifyChange(IslandLink.stateUri(app), null) }
            }
        }
    }
}
