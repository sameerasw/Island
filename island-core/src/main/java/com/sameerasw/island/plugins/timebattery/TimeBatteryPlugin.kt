package com.sameerasw.island.plugins.timebattery

import com.sameerasw.island.state.IslandStillness
import com.sameerasw.island.ui.components.islandAccent

import com.sameerasw.island.ui.islandTextColor
import com.sameerasw.island.ui.IslandTextStyles
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import com.sameerasw.island.IslandTimeFormat
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import android.os.BatteryManager
import android.os.PowerManager
import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.state.IslandChargingAccent
import com.sameerasw.island.utils.ClockLauncher
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.model.CompactPlacement
import com.sameerasw.island.model.ExpandedContent
import com.sameerasw.island.model.ExpandedSurfaceStyle
import com.sameerasw.island.model.InteractionOverrides
import com.sameerasw.island.model.IslandItem
import com.sameerasw.island.model.IslandPriority
import com.sameerasw.island.model.IslandStage
import com.sameerasw.island.model.LineContent
import com.sameerasw.island.model.OutlineEffect
import com.sameerasw.island.model.PluginRequest
import com.sameerasw.island.plugins.BaseIslandPlugin
import com.sameerasw.island.ui.components.BatteryGlyph
import com.sameerasw.island.ui.components.BatteryRing
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.RollingText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object ChargingCard {
    var open: ((onRefused: () -> Unit) -> Boolean)? = null
}

class TimeBatteryPlugin : BaseIslandPlugin() {
    override val id = "time_battery"

    override val settingKeys = setOf(
        IslandSettings.KEY_ISLAND_SHOW_TIME_BATTERY,
        IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE,
        IslandSettings.KEY_ISLAND_STATUSBAR_REPLICATE_ITEMS,
        IslandSettings.KEY_ISLAND_TIME_SHOW_SECONDS,
        IslandSettings.KEY_ISLAND_TIME_FORMAT,
        IslandSettings.KEY_ISLAND_TIME_PERIOD,
        IslandSettings.KEY_ISLAND_TIME_LEADING_ZERO,
        IslandSettings.KEY_ISLAND_TIME_DAY_SUFFIX,
        IslandSettings.KEY_ISLAND_TIME_TAP_OPENS_CLOCK,
        IslandSettings.KEY_ISLAND_TIME_CHIP,
        IslandSettings.KEY_ISLAND_SHOW_BATTERY,
        IslandSettings.KEY_ISLAND_BATTERY_STYLE,
        IslandSettings.KEY_ISLAND_BATTERY_PERCENTAGE,
        IslandSettings.KEY_ISLAND_BATTERY_PERCENTAGE_CONDITIONAL,
        IslandSettings.KEY_ISLAND_BATTERY_STATUS_ICON,
        IslandSettings.KEY_ISLAND_BATTERY_CHARGING_THEME,
        IslandSettings.KEY_ISLAND_BATTERY_ONLY_LOW,
        IslandSettings.KEY_ISLAND_BATTERY_ICON_CONDITIONAL,
        IslandSettings.KEY_ISLAND_BATTERY_PEEK_ALERTS,
        IslandSettings.KEY_ISLAND_BATTERY_CHARGING_STYLE,
        IslandSettings.KEY_DUO_BATTERY_LOW_LEVEL,
        IslandSettings.KEY_DUO_BATTERY_CRITICAL_LEVEL,
        IslandSettings.KEY_DUO_BATTERY_CHARGING_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_CHARGING_COLOR,
        IslandSettings.KEY_DUO_BATTERY_POWER_SAVE_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_POWER_SAVE_COLOR,
        IslandSettings.KEY_DUO_BATTERY_LOW_COLOR_ENABLED,
        IslandSettings.KEY_ISLAND_BATTERY_IDLE_COLOR_ENABLED,
        IslandSettings.KEY_ISLAND_BATTERY_IDLE_COLOR,
        IslandSettings.KEY_DUO_BATTERY_LOW_COLOR,
        IslandSettings.KEY_DUO_BATTERY_CRITICAL_COLOR_ENABLED,
        IslandSettings.KEY_DUO_BATTERY_CRITICAL_COLOR,
    )

    private var time = ""
    private var day = ""
    private var level = -1
    private var charging = false
    private var shielded = false
    private var powerSave = false
    private var registered = false
    private var peekUntil = 0L
    private var peekReason: PeekReason? = null
    private val endPeek = Runnable {
        peekReason = null
        peekUntil = 0L
        render()
    }
    private var effect: OutlineEffect? = null
    private val endEffect = Runnable {
        effect = null
        render()
    }

    private var chargingDetails: ChargingDetails? = null
    private var chargingShown = false
    private var chargingTimed = false
    private val endCharging = Runnable {
        if (chargingShown) ctx?.request?.invoke(PluginRequest.Collapse(CHARGING_KEY)) else closeCharging()
    }

    private enum class PeekReason { Charging, Saver, Low, Critical }
    private val clockTick = object : Runnable {
        override fun run() {
            readTime()
            render()
            scheduleClockTick()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val wasPlugged = charging || shielded
                    val previousSeverity = severity()
                    readBattery(intent)
                    if ((charging || shielded) && !wasPlugged && level >= 0) {
                        if (settings.getBoolean(IslandSettings.KEY_ISLAND_BATTERY_CHARGING_ANIM, false)) {
                            playEffect(OutlineEffect(chargingOutlineColor(settings), OutlineEffect.Style.Trace, shadow = true))
                        }
                        render()
                        peek(PeekReason.Charging)
                        return
                    }
                    val plugged = charging || shielded
                    if (intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) == 0 && chargingDetails != null) ctx?.mainHandler?.run {
                        removeCallbacks(endCharging)
                        post(endCharging)
                    }
                    val severity = severity()
                    if (!plugged && level >= 0 && severity > previousSeverity) {
                        if (severity == 2 && settings.getBoolean(IslandSettings.KEY_ISLAND_BATTERY_CRITICAL_ANIM, false)) {
                            playEffect(OutlineEffect(criticalOutlineColor(settings), OutlineEffect.Style.Pulse, shadow = true))
                        }
                        render()
                        peek(if (severity == 2) PeekReason.Critical else PeekReason.Low)
                        return
                    }
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    val wasSaving = powerSave
                    readBattery(null)
                    if (powerSave && !wasSaving && level >= 0) {
                        render()
                        peek(PeekReason.Saver)
                        return
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    ctx?.mainHandler?.removeCallbacks(clockTick)
                    return
                }
                Intent.ACTION_SCREEN_ON -> {
                    readTime()
                    scheduleClockTick()
                }
                else -> readTime()
            }
            render()
        }
    }

    override fun onStart() {
        context.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
        )
        registered = true
        ChargingCard.open = { onRefused -> showCharging(settled = true, onRefused) }
        scheduleClockTick()
    }

    override fun onStop() {
        ChargingCard.open = null
        ctx?.mainHandler?.removeCallbacks(endPeek)
        ctx?.mainHandler?.removeCallbacks(endEffect)
        effect = null
        ctx?.mainHandler?.removeCallbacks(endCharging)
        chargingDetails = null
        chargingShown = false
        ctx?.mainHandler?.removeCallbacks(clockTick)
        IslandChargingAccent.color.value = null
        if (registered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            registered = false
        }
    }

    override fun refresh() {
        ctx ?: return
        readTime()
        readBattery(null)
        render()
        scheduleClockTick()
    }

    private fun scheduleClockTick() {
        val handler = ctx?.mainHandler ?: return
        handler.removeCallbacks(clockTick)
        if (!registered || !settings.isIslandShowTimeBatteryEnabled()) return
        val now = System.currentTimeMillis()
        handler.postDelayed(clockTick, if (showSeconds()) 1000L - now % 1000L else IslandStillness.msToNextMinute(now))
    }

    private fun showSeconds() = settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_SHOW_SECONDS, false) && !IslandStillness.isStill

    private fun readTime() {
        time = IslandTimeFormat.format(context, settings, System.currentTimeMillis(), seconds = showSeconds())
        day = if (settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_DAY_SUFFIX, false)) {
            SimpleDateFormat("EEE", Locale.getDefault()).format(Date())
        } else {
            ""
        }
    }

    private fun readBattery(intent: Intent?) {
        val status = readBatteryStatus(context, intent) ?: return
        level = status.level
        shielded = status.limited
        charging = status.charging
        powerSave = status.powerSave
    }

    private fun severity(): Int = when {
        level < 0 -> 0
        level <= settings.getDuoBatteryCriticalLevel() -> 2
        level <= settings.getDuoBatteryLowLevel() -> 1
        else -> 0
    }

    private fun playEffect(next: OutlineEffect) {
        val handler = ctx?.mainHandler ?: return
        effect = next
        handler.removeCallbacks(endEffect)
        val peeks = batteryEnabled() && settings.isIslandBatteryPeekAlertsEnabled()
        val duration = if (peeks) {
            settings.getIslandPeekDurationMs()
        } else {
            EFFECT_MIN_MS + settings.getIslandPulseShadowDurationMs().coerceIn(300f, 4000f).toLong()
        }
        handler.postDelayed(endEffect, duration)
    }

    private fun peek(reason: PeekReason) {
        val c = ctx ?: return
        if (!batteryEnabled() || !settings.isIslandBatteryPeekAlertsEnabled()) return
        if (reason == PeekReason.Charging && expandCharging()) return
        val duration = settings.getIslandPeekDurationMs()
        peekReason = reason
        peekUntil = System.currentTimeMillis() + duration
        render()
        c.mainHandler.removeCallbacks(endPeek)
        c.mainHandler.postDelayed(endPeek, duration)
        c.request(PluginRequest.Peek(BATTERY_KEY, duration))
    }

    private fun expandCharging(): Boolean {
        val c = ctx ?: return false
        if (settings.getIslandBatteryChargingStyle() != IslandSettings.ISLAND_CHARGING_STYLE_EXPANDED) return false
        if (c.currentStage() == IslandStage.Expanded && !chargingShown) return false
        if (settings.isIslandBriefEnabled() && settings.isIslandBriefOnly("battery")) return false
        if (chargingShown && !chargingTimed) return true
        if (!showCharging(settled = false)) return false
        chargingTimed = true
        scheduleChargingEnd()
        return true
    }

    private fun showCharging(settled: Boolean, onRefused: () -> Unit = {}): Boolean {
        val c = ctx ?: return false
        chargingDetails = readChargingDetails(context, settled) ?: return false
        c.mainHandler.removeCallbacks(endCharging)
        chargingTimed = false
        render()
        c.request(PluginRequest.Expand(CHARGING_KEY))
        c.mainHandler.post {
            if (c.focusedKey() != CHARGING_KEY) {
                closeCharging()
                onRefused()
            }
        }
        return true
    }

    private fun scheduleChargingEnd() {
        val handler = ctx?.mainHandler ?: return
        handler.removeCallbacks(endCharging)
        handler.postDelayed(endCharging, settings.getIslandPeekDurationMs().coerceAtLeast(CHARGING_MIN_MS))
    }

    private fun closeCharging() {
        ctx?.mainHandler?.removeCallbacks(endCharging)
        chargingDetails = null
        render()
    }

    override fun onUserInteraction(focusedKey: String?) {
        if (focusedKey == CHARGING_KEY && chargingDetails != null && chargingTimed) scheduleChargingEnd()
    }

    override fun onFocusChanged(stage: IslandStage, focusedKey: String?) {
        val here = stage == IslandStage.Expanded && focusedKey == CHARGING_KEY
        val left = chargingShown && !here
        chargingShown = here
        if (left) closeCharging()
    }

    private fun batteryEnabled() = settings.isIslandShowBatteryEnabled() || settings.isIslandReplicated(IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY)

    private fun peekLine(reason: PeekReason): Pair<String, Boolean> = when (reason) {
        PeekReason.Charging -> context.getString(if (shielded) R.string.island_battery_charge_limited else R.string.island_battery_charging) to shielded
        PeekReason.Saver -> context.getString(R.string.island_battery_state_saver) to false
        PeekReason.Low -> context.getString(R.string.island_battery_state_low) to false
        PeekReason.Critical -> context.getString(R.string.island_battery_state_critical) to false
    }

    private fun render() {
        ctx ?: return
        val showTime = settings.isIslandShowTimeBatteryEnabled()
        val showBatteryItem = batteryEnabled()
        IslandChargingAccent.color.value = (stateColor() ?: idleColor()).takeIf {
            showBatteryItem && (charging || shielded) && settings.isIslandBatteryChargingThemeEnabled()
        }
        if (!showTime && !showBatteryItem) {
            publish(emptyList())
            return
        }
        val timeText = time
        val dayText = day
        val batteryLevel = level
        val isCharging = charging
        val isSaving = powerSave
        val isLimited = shielded
        val timeReplicated = settings.isIslandReplicated(IslandSettings.ISLAND_STATUSBAR_ITEM_TIME)
        val batteryReplicated = settings.isIslandReplicated(IslandSettings.ISLAND_STATUSBAR_ITEM_BATTERY)
        val stateColor = stateColor()
        val displayColor = stateColor ?: idleColor()
        val statusIcon = settings.isIslandBatteryStatusIconEnabled()
        val iconStyle = settings.getIslandBatteryStyle() == IslandSettings.ISLAND_BATTERY_STYLE_ICON
        val showLevel = settings.isIslandBatteryPercentageEnabled() &&
            (!settings.isIslandBatteryPercentageConditional() || stateColor != null)

        val lineReason = when {
            System.currentTimeMillis() < peekUntil -> peekReason
            charging || shielded -> PeekReason.Charging
            else -> null
        }

        val timeItem = IslandItem(
            key = "time",
            priority = IslandPriority.TIME,
            priorityGroup = "time",
            placement = CompactPlacement.Pinned,
            needsCompanyAtCenter = settings.isIslandBatteryIconConditional(),
            chip = settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_CHIP, false),
            interactions = if (settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_TAP_OPENS_CLOCK, false)) {
                InteractionOverrides(onTap = { openClock(); true })
            } else {
                InteractionOverrides.Default
            },
            compact = listOf(
                CompactCell("time", edgePadded = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RollingText(timeText)
                        if (dayText.isNotEmpty()) {
                            Text(
                                dayText,
                                style = IslandTextStyles.compact.copy(fontSize = 8.sp, color = islandTextColor(0.7f)),
                                modifier = Modifier.padding(start = 2.dp),
                            )
                        }
                    }
                },
            ),
        )
        val batteryItem = IslandItem(
            key = BATTERY_KEY,
            priority = IslandPriority.BATTERY,
            inlinePeek = true,
            priorityGroup = "battery",
            placement = CompactPlacement.Pinned,
            outlineAccent = displayColor,
            outlineEffect = effect,
            compactVisible = !batteryReplicated,
            companionOnly = settings.isIslandBatteryIconConditional() && stateColor == null && System.currentTimeMillis() >= peekUntil,
            compact = listOf(
                CompactCell("battery") {
                    when {
                        iconStyle -> BatteryGlyph(batteryLevel, displayColor ?: islandAccent(), showLevel = showLevel, charging = isCharging && statusIcon, powerSave = isSaving && statusIcon, limited = isLimited && statusIcon)
                        else -> BatteryRing(batteryLevel, displayColor ?: islandAccent(), showLevel = showLevel, charging = isCharging && statusIcon, powerSave = isSaving && statusIcon, limited = isLimited && statusIcon)
                    }
                },
            ),
            line = lineReason?.let { reason ->
                val (label, showShield) = peekLine(reason)
                LineContent(
                    icon = {
                        when {
                            iconStyle -> BatteryGlyph(batteryLevel, displayColor ?: islandAccent(), showLevel = false, charging = isCharging, powerSave = isSaving, limited = isLimited)
                            else -> BatteryRing(batteryLevel, displayColor ?: islandAccent(), showLevel = false, charging = isCharging, powerSave = isSaving, limited = isLimited)
                        }
                    },
                    start = "$batteryLevel%",
                    end = label,
                    endSlot = if (showShield) {
                        { IslandIcon(R.drawable.rounded_shield_filled_24, size = 18.dp, tint = islandAccent()) }
                    } else {
                        null
                    },
                    peekCells = if (reason == PeekReason.Charging) {
                        chargingPeekCells(
                            style = settings.getIslandBatteryChargingStyle(),
                            level = batteryLevel,
                            limited = isLimited,
                            tint = displayColor,
                            chips = settings.getIslandChipOverride(BATTERY_KEY) == true,
                        )
                    } else {
                        null
                    },
                )
            },
        )
        val chargingItem = chargingDetails?.let { details ->
            IslandItem(
                key = CHARGING_KEY,
                priority = IslandPriority.BATTERY,
                priorityGroup = "battery",
                placement = CompactPlacement.Dynamic,
                accent = displayColor,
                outlineAccent = displayColor,
                outlineEffect = effect,
                compact = listOf(CompactCell(CHARGING_KEY) {}),
                compactVisible = false,
                hideExpandedQueue = true,
                expandedSurfaceStyle = ExpandedSurfaceStyle.Default,
                expanded = ExpandedContent { scope -> ChargingExpanded(details, displayColor, scope) },
                onOpen = ::openBatterySettings,
            )
        }
        val showBattery = showBatteryItem && batteryLevel >= 0 && (
            !settings.isIslandBatteryOnlyLowEnabled() ||
                batteryLevel <= settings.getDuoBatteryLowLevel() ||
                System.currentTimeMillis() < peekUntil
            )
        publish(listOfNotNull(timeItem.takeIf { showTime && !timeReplicated }, batteryItem.takeIf { showBattery }, chargingItem))
    }

    private fun openBatterySettings() {
        try {
            context.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun openClock() = ClockLauncher.open(context)

    private fun idleColor(): Color? = batteryIdleColor(settings)

    private fun stateColor(): Color? = batteryStateColor(settings, BatteryStatus(level, charging, shielded, powerSave))

    private companion object {
        const val BATTERY_KEY = "battery"
        const val CHARGING_KEY = "battery.charging"
        const val EFFECT_MIN_MS = 3400L
        const val CHARGING_MIN_MS = 6000L
    }
}
