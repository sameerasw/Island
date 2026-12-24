package com.sameerasw.island.ui.state

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.link.AppProcess
import com.sameerasw.island.ui.theme.UiDesign
import com.sameerasw.island.utils.DeviceUtils

data class AppearanceSettings(
    val colorSeed: Int = 0,
    val colorStyle: String? = null,
    val colorVariant: String? = null,
    val design: UiDesign = UiDesign.AUTO,
    val pitchBlack: Boolean = false,
    val blur: Boolean = true,
    val ripple: Boolean = true,
    val motionBlur: Boolean = false,
    val motionBlurScale: Float = 1f,
    val seasonalEffects: Boolean = true,
    val swipeTabs: Boolean = true,
    val toolbarLabels: Boolean = true,
    val defaultTab: String? = null,
    val duo: Boolean = false,
)

object AppAppearance {
    var settings by mutableStateOf(AppearanceSettings())
        private set

    private lateinit var prefs: SharedPreferences
    private var lowEndDevice = false

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> settings = read() }

    fun init(context: Context) {
        prefs = AppProcess.preferences(context.applicationContext)
        lowEndDevice = DeviceUtils.isLowEndDevice(context)
        settings = read()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun edit(change: SharedPreferences.Editor.() -> Unit) = prefs.edit(action = change)

    fun setColor(seed: Int, style: String?) = edit {
        putInt(IslandSettings.KEY_APP_COLOR_SEED, seed)
        putString(IslandSettings.KEY_APP_COLOR_STYLE, style)
    }

    fun setDesign(design: UiDesign) = edit {
        putString(IslandSettings.KEY_UI_DESIGN, design.name)
        if (design == UiDesign.ONE_UI) {
            putBoolean(IslandSettings.KEY_PITCH_BLACK_THEME_ENABLED, true)
            putBoolean(IslandSettings.KEY_USE_SYSTEM_FONT, true)
        }
    }

    private fun read() = AppearanceSettings(
        colorSeed = prefs.getInt(IslandSettings.KEY_APP_COLOR_SEED, 0),
        colorStyle = prefs.getString(IslandSettings.KEY_APP_COLOR_STYLE, null),
        colorVariant = prefs.getString(IslandSettings.KEY_APP_COLOR_VARIANT, null),
        design = UiDesign.from(prefs.getString(IslandSettings.KEY_UI_DESIGN, null)),
        pitchBlack = prefs.getBoolean(IslandSettings.KEY_PITCH_BLACK_THEME_ENABLED, false),
        blur = prefs.getBoolean(IslandSettings.KEY_USE_BLUR, true),
        ripple = prefs.getBoolean(IslandSettings.KEY_USE_RIPPLE, true),
        motionBlur = prefs.getBoolean(IslandSettings.KEY_MOTION_BLUR, false),
        motionBlurScale = prefs.getFloat(IslandSettings.KEY_MOTION_BLUR_SCALE, 1f),
        seasonalEffects = prefs.getBoolean(IslandSettings.KEY_SEASONAL_EFFECTS, !lowEndDevice),
        swipeTabs = prefs.getBoolean(IslandSettings.KEY_SWIPE_TABS, true),
        toolbarLabels = prefs.getBoolean(IslandSettings.KEY_TOOLBAR_LABELS, true),
        defaultTab = prefs.getString(IslandSettings.KEY_DEFAULT_TAB, null),
        duo = prefs.getBoolean(IslandSettings.KEY_SHOW_DUO, false),
    )
}
