package com.sameerasw.island.plugins.hotspot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.Formatter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.island.R
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.model.CompactPlacement
import com.sameerasw.island.model.IslandItem
import com.sameerasw.island.model.IslandLiveCard
import com.sameerasw.island.model.IslandPriority
import com.sameerasw.island.model.LineContent
import com.sameerasw.island.plugins.BaseIslandPlugin
import com.sameerasw.island.ui.components.IslandIcon
import com.sameerasw.island.ui.components.islandAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HotspotPlugin : BaseIslandPlugin() {
    override val id = "hotspot"

    override val settingKeys = setOf(IslandSettings.KEY_ISLAND_SHOW_HOTSPOT)

    private var enabled = false
    private var baseline: Long? = null
    private var bytes: Long? = null
    private var clients: Int? = null
    private var pollJob: Job? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) =
            setEnabled(intent.getIntExtra(EXTRA_AP_STATE, 0) == AP_STATE_ENABLED)
    }

    override fun onStart() {
        try {
            context.registerReceiver(receiver, IntentFilter(ACTION_AP_STATE))
        } catch (_: Exception) {
        }
        readInitialState()
    }

    override fun onStop() {
        pollJob?.cancel()
        pollJob = null
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
        enabled = false
        bytes = null
        clients = null
    }

    override fun refresh() {
        readInitialState()
        syncPolling()
        render()
    }

    private fun readInitialState() {
        val c = ctx ?: return
        if (enabled || !SystemBridge.current.connected) return
        c.scope.launch {
            if (withContext(Dispatchers.IO) { SystemBridge.current.isHotspotEnabled() }) setEnabled(true)
        }
    }

    private fun setEnabled(on: Boolean) {
        if (ctx == null || on == enabled) return
        enabled = on
        syncPolling()
        render()
    }

    private fun syncPolling() {
        val c = ctx ?: return
        if (!enabled || !settings.isIslandShowHotspotEnabled() || !SystemBridge.current.connected) {
            pollJob?.cancel()
            pollJob = null
            bytes = null
            clients = null
            baseline = null
            return
        }
        if (pollJob?.isActive == true) return
        pollJob = c.scope.launch { poll() }
    }

    private suspend fun poll() {
        while (true) {
            val usage = withContext(Dispatchers.IO) { SystemBridge.current.hotspotUsage() }
            if (ctx == null || !enabled) return
            val total = usage?.bytes
            if (total != null && baseline == null) baseline = total
            bytes = total?.let { (it - (baseline ?: it)).coerceAtLeast(0L) }
            clients = usage?.clients
            render()
            delay(POLL_MS)
        }
    }

    private fun render() {
        if (ctx == null || !enabled || !settings.isIslandShowHotspotEnabled()) {
            publish(null)
            return
        }
        val count = clients?.takeIf { it > 0 }
        val usage = bytes?.let { Formatter.formatShortFileSize(context, it) }
        val end = listOfNotNull(
            count?.let { context.resources.getQuantityString(R.plurals.island_hotspot_clients, it, it) },
            usage,
        ).joinToString(" · ")
        val title = context.getString(R.string.island_show_hotspot_title)
        val card = IslandLiveCard(
            key = KEY,
            icon = { IslandIcon(R.drawable.rounded_wifi_tethering_24, tint = islandAccent()) },
            value = count?.toString() ?: usage.orEmpty(),
            label = listOfNotNull(title, usage.takeIf { count != null }).joinToString(" · "),
            valueIcon = R.drawable.rounded_devices_24.takeIf { count != null },
        )
        publish(
            IslandItem(
                key = KEY,
                priority = IslandPriority.HOTSPOT,
                inlinePeek = true,
                placement = CompactPlacement.Dynamic,
                compact = listOf(
                    CompactCell("hotspot.icon") { HotspotIcon(count) },
                ),
                line = LineContent(
                    icon = { IslandIcon(R.drawable.rounded_wifi_tethering_24, tint = islandAccent()) },
                    start = title,
                    end = end,
                ),
                liveCards = listOf(card),
            )
        )
    }

    companion object {
        const val KEY = "hotspot"
        private const val ACTION_AP_STATE = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        private const val EXTRA_AP_STATE = "wifi_state"
        private const val AP_STATE_ENABLED = 13
        private const val POLL_MS = 10_000L
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun HotspotIcon(count: Int?) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        IslandIcon(
            R.drawable.rounded_wifi_tethering_24,
            size = 20.dp,
            tint = islandAccent(),
            modifier = Modifier.align(Alignment.TopStart),
        )
        if (count != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(11.dp)
                    .drawBehind { drawCircle(Color.Black, blendMode = BlendMode.Clear) },
            )
            Text(
                text = if (count > 9) "9+" else count.toString(),
                color = islandAccent(),
                fontSize = if (count > 9) 6.sp else 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(11.dp),
                style = LocalTextStyle.current.copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
            )
        }
    }
}
