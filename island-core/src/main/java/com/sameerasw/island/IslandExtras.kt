package com.sameerasw.island

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import com.sameerasw.island.model.IslandPlugin
import com.sameerasw.island.remote.KnownProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

enum class SettingsSlot { BRIEF, SLIDE, STATUS_BAR, DEVICES, SIGNAL, DUO_BEHAVIOR }

// What the standalone app leaves out, for permissions or Play rules, and another host can add
interface IslandExtras {
    val knownProviders: List<KnownProvider> get() = emptyList()
    val phoneCalls: PhoneCalls? get() = null
    val summaryWriter: SummaryWriter? get() = null
    val modeChanges: Flow<Unit> get() = emptyFlow()
    val duoCanShowWithScreenOff: Boolean get() = false

    fun plugins(): List<IslandPlugin> = emptyList()

    fun batteryDetails(context: Context): Intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)

    @Composable
    fun Settings(slot: SettingsSlot) = Unit
}

object NoExtras : IslandExtras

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
