package com.sameerasw.island

import android.content.Context
import android.text.format.DateFormat
import com.sameerasw.island.data.IslandSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IslandTimeFormat {
    fun is24Hour(context: Context, settings: IslandSettings): Boolean =
        when (settings.getString(IslandSettings.KEY_ISLAND_TIME_FORMAT, null)) {
            IslandSettings.ISLAND_TIME_FORMAT_12H -> false
            IslandSettings.ISLAND_TIME_FORMAT_24H -> true
            else -> DateFormat.is24HourFormat(context)
        }

    fun leadingZero(context: Context, settings: IslandSettings): Boolean =
        if (settings.contains(IslandSettings.KEY_ISLAND_TIME_LEADING_ZERO)) {
            settings.getBoolean(IslandSettings.KEY_ISLAND_TIME_LEADING_ZERO, false)
        } else {
            is24Hour(context, settings)
        }

    fun pattern(context: Context, settings: IslandSettings, seconds: Boolean = false, period: Boolean? = null): String {
        val is24 = is24Hour(context, settings)
        val hours = if (is24) {
            if (leadingZero(context, settings)) "HH" else "H"
        } else if (leadingZero(context, settings)) {
            "hh"
        } else {
            "h"
        }
        val base = if (seconds) "$hours:mm:ss" else "$hours:mm"
        val showPeriod = !is24 && (period ?: (settings.getString(IslandSettings.KEY_ISLAND_TIME_PERIOD, null) == IslandSettings.ISLAND_TIME_PERIOD_AM_PM))
        return if (showPeriod) "$base a" else base
    }

    fun format(context: Context, settings: IslandSettings, millis: Long, seconds: Boolean = false, period: Boolean? = null): String =
        SimpleDateFormat(pattern(context, settings, seconds, period), Locale.getDefault()).format(Date(millis))
}
