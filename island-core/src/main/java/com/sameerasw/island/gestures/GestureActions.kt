package com.sameerasw.island.gestures

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.MediaStore
import android.view.KeyEvent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sameerasw.island.R
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.plugins.media.IslandMediaState
import com.sameerasw.island.services.handlers.SoundModeHandler
import com.sameerasw.island.utils.TorchMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// Type names match Essentials' actions, so backups carry over
enum class GestureActionType(
    val type: String,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
    val minSdk: Int = 0,
) {
    FLASHLIGHT("ToggleFlashlight", R.string.diy_action_flashlight_toggle, R.drawable.rounded_flashlight_on_24),
    PLAY_PAUSE("MediaPlayPause", R.string.diy_action_media_play_pause, R.drawable.rounded_play_arrow_24),
    NEXT("MediaNext", R.string.diy_action_media_next, R.drawable.rounded_skip_next_24),
    PREVIOUS("MediaPrevious", R.string.diy_action_media_previous, R.drawable.rounded_skip_previous_24),
    LIKE("LikeCurrentSong", R.string.diy_action_like_current_song, R.drawable.rounded_favorite_24),
    SOUND_MODE("CycleSoundModes", R.string.diy_action_cycle_sound_modes, R.drawable.rounded_volume_up_24),
    CAMERA("OpenCamera", R.string.diy_action_open_camera, R.drawable.rounded_photo_camera_24),
    ASSISTANT("AIAssistant", R.string.diy_action_ai_assistant, R.drawable.rounded_mic_24),
    SCREEN_OFF("ScreenOff", R.string.diy_action_screen_off, R.drawable.rounded_mobile_off_24, Build.VERSION_CODES.P),
    SCREENSHOT("TakeScreenshot", R.string.diy_action_take_screenshot, R.drawable.rounded_screenshot_region_24, Build.VERSION_CODES.P),
    OPEN_APP("OpenApp", R.string.diy_action_open_app, R.drawable.rounded_open_in_new_24),
}

data class GestureAction(val type: GestureActionType, val packageName: String? = null) {
    fun toJson(): String = JsonObject().apply {
        addProperty("type", type.type)
        packageName?.let { addProperty("packageName", it) }
    }.toString()

    fun label(context: Context): String {
        val app = packageName?.let { name ->
            runCatching { context.packageManager.getApplicationInfo(name, 0).loadLabel(context.packageManager).toString() }.getOrNull()
        }
        return app ?: context.getString(type.title)
    }

    companion object {
        fun fromJson(json: String?): GestureAction? = runCatching {
            val value = JsonParser.parseString(json).asJsonObject
            val type = GestureActionType.entries.first { it.type == value.get("type").asString }
            GestureAction(type, value.get("packageName")?.asString)
        }.getOrNull()
    }
}

// Actions Island runs itself while Essentials isn't there to run its own
object GestureActions {
    const val ISLAND_LONG_PRESS = "island_long_press"
    private const val TORCH_TIMEOUT_MS = 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private fun key(gesture: String) =
        if (gesture == ISLAND_LONG_PRESS) IslandSettings.KEY_ISLAND_LONG_PRESS_ACTION else "duo_${gesture}_action"

    fun get(settings: IslandSettings, gesture: String): GestureAction? = GestureAction.fromJson(settings.getString(key(gesture)))

    fun set(settings: IslandSettings, gesture: String, action: GestureAction?) {
        if (action == null) settings.remove(key(gesture)) else settings.putString(key(gesture), action.toJson())
    }

    fun isAssigned(settings: IslandSettings, gesture: String): Boolean {
        val bridge = SystemBridge.current
        return when {
            !bridge.connected -> get(settings, gesture) != null
            gesture == ISLAND_LONG_PRESS -> bridge.longPressLabel != null
            else -> gesture in bridge.duoActions
        }
    }

    fun run(context: Context, settings: IslandSettings, gesture: String) {
        val bridge = SystemBridge.current
        when {
            !bridge.connected -> get(settings, gesture)?.let { runCatching { perform(context, it) } }
            gesture == ISLAND_LONG_PRESS -> bridge.runLongPressAction()
            else -> bridge.runDuoAction(gesture)
        }
    }

    private fun perform(context: Context, action: GestureAction) {
        when (action.type) {
            GestureActionType.FLASHLIGHT -> toggleTorch(context)
            GestureActionType.PLAY_PAUSE -> mediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            GestureActionType.NEXT -> mediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
            GestureActionType.PREVIOUS -> mediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            GestureActionType.LIKE -> IslandMediaState.like?.invoke()
            GestureActionType.SOUND_MODE -> cycleSoundMode(context)
            GestureActionType.CAMERA -> start(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            GestureActionType.ASSISTANT -> start(context, Intent(Intent.ACTION_ASSIST))
            GestureActionType.SCREEN_OFF -> globalAction(context, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            GestureActionType.SCREENSHOT -> globalAction(context, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            GestureActionType.OPEN_APP -> action.packageName
                ?.let(context.packageManager::getLaunchIntentForPackage)
                ?.let { start(context, it) }
        }
    }

    private fun start(context: Context, intent: Intent) {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun globalAction(context: Context, action: Int) {
        (context as? AccessibilityService)?.performGlobalAction(action)
    }

    private fun mediaKey(context: Context, code: Int) {
        val audio = context.getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun cycleSoundMode(context: Context) {
        val order = listOf(AudioManager.RINGER_MODE_NORMAL, AudioManager.RINGER_MODE_VIBRATE, AudioManager.RINGER_MODE_SILENT)
        val current = context.getSystemService(AudioManager::class.java).ringerMode
        SoundModeHandler(context).setMode(order[(order.indexOf(current) + 1) % order.size])
    }

    private fun toggleTorch(context: Context) {
        scope.launch {
            val torch = withTimeoutOrNull(TORCH_TIMEOUT_MS) { TorchMonitor.states(context).filterNotNull().first() } ?: return@launch
            runCatching { context.getSystemService(CameraManager::class.java).setTorchMode(torch.cameraId, !torch.on) }
        }
    }
}
