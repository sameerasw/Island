package com.sameerasw.island.plugins.timebattery

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.island.R
import com.sameerasw.island.model.IslandExpandedScope
import com.sameerasw.island.ui.IslandMotion
import com.sameerasw.island.ui.IslandTextStyles
import com.sameerasw.island.ui.components.CameraRow
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.MarqueeText
import com.sameerasw.island.ui.components.RollingText
import com.sameerasw.island.ui.components.islandAccent
import com.sameerasw.island.ui.components.islandSectionBackground
import com.sameerasw.island.ui.islandTextColor
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val POLL_MS = 1000L
private const val LEVEL_WEIGHT = 2.4f
private const val FILL_ALPHA = 0.3f
private val SEGMENT_HEIGHT = 56.dp
private val SEGMENT_INNER_CORNER = 8.dp
private val SEGMENT_GAP = 4.dp

private class Metric(val label: String, val value: String, val unit: String)

@Composable
internal fun ChargingExpanded(initial: ChargingDetails, color: Color?, scope: IslandExpandedScope) {
    val context = LocalContext.current
    val details by produceState(initial, scope.current) {
        while (scope.current) {
            delay(POLL_MS)
            withContext(Dispatchers.IO) { readChargingDetails(context) }?.let { value = it }
        }
    }
    val accent = color ?: islandAccent()
    val spec = scope.spec
    val timeLeft = details.msToFull?.let { stringResource(R.string.island_charging_time_left, formatDuration(it)) }

    Column(Modifier.fillMaxWidth().padding(spec.expandedOutset)) {
        Spacer(Modifier.height(spec.expandedTopPadding))
        scope.CameraRow(
            start = {
                val lastTime = remember { arrayOf("") }
                if (timeLeft != null) lastTime[0] = timeLeft
                AnimatedVisibility(
                    visible = timeLeft != null,
                    enter = fadeIn(IslandMotion.expressiveDefaultEffects()),
                    exit = fadeOut(IslandMotion.expressiveFastEffects()),
                ) {
                    MarqueeText(lastTime[0], IslandTextStyles.line)
                }
            },
            end = { details.sourceRes?.let { Text(stringResource(it), style = IslandTextStyles.body, maxLines = 1) } },
        )
        Spacer(Modifier.height(SEGMENT_GAP))
        ConnectedRow(
            details,
            accent,
            Modifier.padding(horizontal = spec.expandedPadding).padding(bottom = spec.expandedBottomPadding),
        )
    }
}

@Composable
private fun ConnectedRow(details: ChargingDetails, accent: Color, modifier: Modifier) {
    val metrics = metrics(details)
    val height = with(LocalDensity.current) { maxOf(SEGMENT_HEIGHT, 44.sp.toDp()) }
    val outer = height / 2
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(SEGMENT_GAP)) {
        LevelSegment(details, accent, segmentShape(outer, first = true, last = metrics.isEmpty()), Modifier.weight(LEVEL_WEIGHT))
        metrics.forEachIndexed { index, metric ->
            MetricSegment(metric, accent, segmentShape(outer, first = false, last = index == metrics.lastIndex), Modifier.weight(1f))
        }
    }
}

private fun segmentShape(outer: Dp, first: Boolean, last: Boolean): Shape {
    val start = if (first) outer else SEGMENT_INNER_CORNER
    val end = if (last) outer else SEGMENT_INNER_CORNER
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

@Composable
private fun LevelSegment(details: ChargingDetails, accent: Color, shape: Shape, modifier: Modifier) {
    val fill = remember { Animatable(0f) }
    LaunchedEffect(details.level) { fill.animateTo(details.level / 100f, IslandMotion.expressiveSlowSpatial()) }
    val status = stringResource(
        when {
            details.limited -> R.string.island_battery_charge_limited
            details.full -> R.string.island_charging_full
            details.onHold -> R.string.island_charging_on_hold
            else -> R.string.island_battery_charging
        },
    )
    Row(
        modifier
            .fillMaxHeight()
            .clip(shape)
            .background(islandSectionBackground(accent))
            .drawBehind {
                val width = size.width * fill.value.coerceIn(0f, 1f)
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                drawRect(accent.copy(alpha = FILL_ALPHA), Offset(left, 0f), Size(width, size.height))
            }
            .padding(start = 14.dp, end = 8.dp)
            .clearAndSetSemantics { contentDescription = "${details.level}%, $status" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IslandIcon(if (details.limited) R.drawable.rounded_shield_filled_24 else R.drawable.rounded_bolt_filled_24, accent, 20.dp)
        Column(Modifier.weight(1f)) {
            RollingText("${details.level}%", style = IslandTextStyles.compact.copy(fontSize = 17.sp))
            MarqueeText(status, IslandTextStyles.body.copy(fontSize = 12.sp, color = islandTextColor(0.8f)))
        }
    }
}

@Composable
private fun MetricSegment(metric: Metric, accent: Color, shape: Shape, modifier: Modifier) {
    Column(
        modifier
            .fillMaxHeight()
            .clip(shape)
            .background(islandSectionBackground(accent))
            .clearAndSetSemantics { contentDescription = "${metric.label}: ${metric.value} ${metric.unit}" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(metric.value, style = IslandTextStyles.compact.copy(fontSize = 15.sp), maxLines = 1, softWrap = false)
        Text(metric.unit, style = IslandTextStyles.body.copy(fontSize = 12.sp), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun metrics(details: ChargingDetails): List<Metric> = buildList {
    details.voltageMv?.let { add(Metric(stringResource(R.string.island_charging_voltage), decimal(it / 1000f), "V")) }
    details.temperatureC?.let { add(Metric(stringResource(R.string.island_charging_temperature), decimal(it, 0), "°C")) }
    details.currentMa?.let { add(Metric(stringResource(R.string.island_charging_current), if (it > 0) decimal(it / 1000f, if (it < 1000) 2 else 1) else "–", "A")) }
    details.powerW?.let { add(Metric(stringResource(R.string.island_charging_power), if (it > 0f) decimal(it) else "–", "W")) }
}

private fun decimal(value: Float, digits: Int = 1) = String.format(Locale.getDefault(), "%.${digits}f", value)

private fun formatDuration(ms: Long): String {
    val minutes = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
    val parts = listOfNotNull(
        Measure(minutes / 60, MeasureUnit.HOUR).takeIf { minutes >= 60 },
        Measure(minutes % 60, MeasureUnit.MINUTE).takeIf { minutes % 60 > 0 },
    )
    return MeasureFormat.getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.NARROW).formatMeasures(*parts.toTypedArray())
}
