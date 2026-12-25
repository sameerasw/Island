package com.sameerasw.island

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.service.notification.StatusBarNotification
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.sameerasw.island.model.IslandPlugin
import com.sameerasw.island.remote.KnownProvider
import com.sameerasw.island.service.IslandNotificationListener
import com.sameerasw.island.ui.navigation.IslandLinks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

enum class SettingsSlot { BRIEF, SLIDE, STATUS_BAR, DEVICES, SIGNAL, OTP, DUO_BEHAVIOR, NOTIFICATIONS }

// What the standalone app leaves out, for permissions or Play rules, and another host can add
interface IslandExtras {
    val knownProviders: List<KnownProvider> get() = emptyList()
    val phoneCalls: PhoneCalls? get() = null
    val summaryWriter: SummaryWriter? get() = null
    val modeChanges: Flow<Unit> get() = emptyFlow()
    val duoCanShowWithScreenOff: Boolean get() = false
    val entries: List<ExtraEntry> get() = emptyList()
    val liveUpdateHider: LiveUpdateHider? get() = null
    val translator: Translator? get() = null

    fun plugins(): List<IslandPlugin> = emptyList()

    fun batteryDetails(context: Context): Intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)

    fun linkUrl(path: List<String>): String = IslandLinks.url(path)

    @Composable
    fun Settings(slot: SettingsSlot) = Unit
}

object NoExtras : IslandExtras

// The settings row of a plugin that the host adds, by its id in IslandPriorityEntries
class ExtraEntry(
    val id: String,
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    val settingKey: String,
    val options: List<Option> = emptyList(),
) {
    class Option(val settingKey: String, @param:StringRes val title: Int, @param:DrawableRes val icon: Int)
}

// Hides live updates without snoozing them
interface LiveUpdateHider {
    fun isAvailable(context: Context): Boolean
    fun hide(listener: IslandNotificationListener)
    fun restore(listener: IslandNotificationListener)
    fun isReposting(key: String): Boolean
    fun repostingNotifications(): List<StatusBarNotification>
}

// Lets people translate the settings pages. Texts are string resource IDs or the shown text
interface Translator {
    val isActive: Boolean

    @Composable
    fun translated(source: Any, text: String, formatArgs: List<Any>): String

    @Composable
    fun MenuItems(texts: List<Any>, onSelect: (String) -> Unit)

    @Composable
    fun Sheet(key: String, onDismiss: () -> Unit)
}

interface PhoneCalls {
    val permitted: Boolean
    val isIdle: Boolean

    fun callerName(number: String): String?
    fun callerPhoto(number: String): Bitmap?
    fun answer()
    fun end()
    fun showInCallScreen(): Boolean
}

fun interface SummaryWriter {
    // May wait until it is able to write. Null when it can't
    suspend fun write(context: Context, appName: String, lines: List<Pair<String, String>>): String?
}
