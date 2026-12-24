package com.sameerasw.island.link

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.database.ContentObserver
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import com.sameerasw.island.data.IslandSettings
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// The settings app's side of the link
object IslandLink {
    internal const val READ_PREFERENCES = "read_preferences"
    internal const val WRITE_PREFERENCES = "write_preferences"
    internal const val READ_STATE = "read_state"
    internal const val EXPORT_ESSENTIALS = "export_essentials"
    internal const val CONNECT_ESSENTIALS = "connect_essentials"
    internal const val PREVIEW = "preview"
    internal const val SET_OPTION = "set_option"
    internal const val SET_VISIBLE = "set_visible"

    internal const val CLEAR = "clear"
    internal const val REMOVED = "removed"
    internal const val VALUES = "values"
    internal const val JSON = "json"
    internal const val PACKAGE = "package"
    internal const val KEY = "key"
    internal const val CHECKED = "checked"
    internal const val TOKEN = "token"
    internal const val VISIBLE = "visible"

    private const val TAG = "IslandLink"
    private const val ATTEMPTS = 3
    private const val WAIT_MS = 2_000L

    private lateinit var app: Context
    private val worker by lazy { Handler(HandlerThread("island-link").apply { start() }.looper) }
    private val token = Binder()
    private val linked: LinkedPreferences by lazy { LinkedPreferences(store = ::store, awaitStored = ::awaitWorker) }
    private var observing = false

    private val readPreferences = Runnable(::loadPreferences)
    private val readState = Runnable(::loadState)

    private val preferencesObserver by lazy { observer(readPreferences) }
    private val stateObserver by lazy { observer(readState) }

    internal fun preferencesUri(context: Context): Uri = Uri.parse("content://${context.packageName}.link/preferences")

    internal fun stateUri(context: Context): Uri = Uri.parse("content://${context.packageName}.link/state")

    fun start(application: Application) {
        app = application
        loadPreferences()
        worker.post(readState)
    }

    internal fun preferences(context: Context): SharedPreferences = linked

    // Called around the time the app is on screen. The rest of the time it doesn't need to be woken for changes
    fun setVisible(visible: Boolean) {
        if (visible == observing) return
        observing = visible
        val resolver = app.contentResolver
        if (visible) {
            resolver.registerContentObserver(preferencesUri(app), false, preferencesObserver)
            resolver.registerContentObserver(stateUri(app), false, stateObserver)
            worker.post(readPreferences)
            awaitWorker()
            worker.post(readState)
        } else {
            resolver.unregisterContentObserver(preferencesObserver)
            resolver.unregisterContentObserver(stateObserver)
        }
        send(SET_VISIBLE) {
            putBinder(TOKEN, token)
            putBoolean(VISIBLE, visible)
        }
    }

    fun preview() = send(PREVIEW)

    fun connectEssentials() = send(CONNECT_ESSENTIALS)

    fun exportEssentials(): String? = call(EXPORT_ESSENTIALS)?.getString(JSON)

    fun setOption(packageName: String, key: String, checked: Boolean) = send(SET_OPTION) {
        putString(PACKAGE, packageName)
        putString(KEY, key)
        putBoolean(CHECKED, checked)
    }

    private fun observer(read: Runnable) = object : ContentObserver(worker) {
        override fun onChange(selfChange: Boolean) {
            worker.removeCallbacks(read)
            worker.post(read)
        }
    }

    private fun loadPreferences() {
        val values = call(READ_PREFERENCES)?.let(PreferenceBundle::read)
        if (values == null) {
            // Only reached when the pill's process can't start, so the last stored values are the best there is
            if (linked.all.isEmpty()) linked.replace(storedValues())
            return
        }
        // Queued behind the edits that are still waiting to be stored
        if (!linked.replace(values)) worker.post(readPreferences)
    }

    private fun storedValues(): Map<String, Any> =
        app.getSharedPreferences(IslandSettings.PREFS_NAME, Context.MODE_PRIVATE).all.mapNotNull { (key, value) -> value?.let { key to it } }.toMap()

    private fun loadState() {
        val state = call(READ_STATE) ?: return
        Handler(Looper.getMainLooper()).post { LiveState.apply(state) }
    }

    private fun store(change: PreferenceChange) = send(WRITE_PREFERENCES, onDone = linked::onStored) {
        putBoolean(CLEAR, change.clear)
        putStringArrayList(REMOVED, ArrayList(change.removed))
        putBundle(VALUES, PreferenceBundle.of(change.values))
    }

    // One worker keeps edits and actions in the order they were made
    private fun send(method: String, onDone: () -> Unit = {}, extras: Bundle.() -> Unit = {}) {
        val data = Bundle().apply(extras)
        worker.post {
            if (call(method, data) == null) Log.w(TAG, "The pill's process didn't answer $method")
            onDone()
        }
    }

    private fun awaitWorker(): Boolean {
        val done = CountDownLatch(1)
        worker.post(done::countDown)
        return done.await(WAIT_MS, TimeUnit.MILLISECONDS)
    }

    private fun call(method: String, extras: Bundle? = null): Bundle? {
        repeat(ATTEMPTS) {
            try {
                app.contentResolver.call(preferencesUri(app), method, null, extras)?.let { return it }
            } catch (e: Exception) {
                Log.w(TAG, "$method failed", e)
            }
        }
        return null
    }
}
