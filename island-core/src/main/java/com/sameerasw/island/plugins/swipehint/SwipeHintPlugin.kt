package com.sameerasw.island.plugins.swipehint

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.island.R
import com.sameerasw.island.model.CompactCell
import com.sameerasw.island.model.CompactPlacement
import com.sameerasw.island.model.ExpandedContent
import com.sameerasw.island.model.IslandExpandedScope
import com.sameerasw.island.model.IslandItem
import com.sameerasw.island.model.IslandPriority
import com.sameerasw.island.model.PluginRequest
import com.sameerasw.island.plugins.BaseIslandPlugin
import com.sameerasw.island.ui.IslandTextStyles
import com.sameerasw.island.ui.islandTextColor

// Shown while another app follows a swipe towards the island
class SwipeHintPlugin : BaseIslandPlugin() {
    override val id = ITEM_KEY

    override val settingKeys = emptySet<String>()

    private var visible = false
    private var expands by mutableStateOf(false)
    private var pull by mutableFloatStateOf(0f)

    private val expand = Runnable { if (visible) ctx?.request?.invoke(PluginRequest.Expand(ITEM_KEY, sticky = true)) }

    override fun refresh() = Unit

    override fun onStop() {
        ctx?.mainHandler?.removeCallbacks(expand)
        visible = false
    }

    fun show(shown: Boolean, expandsApp: Boolean, proximity: Float) {
        val c = ctx ?: return
        expands = expandsApp
        pull = proximity.coerceIn(0f, 1f)
        if (shown == visible) return
        visible = shown
        c.mainHandler.removeCallbacks(expand)
        if (!shown) {
            pull = 0f
            c.request(PluginRequest.Collapse(ITEM_KEY))
            publish(null)
            return
        }
        publish(
            IslandItem(
                key = ITEM_KEY,
                priority = IslandPriority.CALL,
                placement = CompactPlacement.Dynamic,
                // Never shown compact, but every item needs a cell
                compact = listOf(CompactCell("swipehint.placeholder") {}),
                compactVisible = false,
                holdsExpanded = true,
                // The hint is the only thing to aim at
                hideExpandedQueue = true,
                expanded = ExpandedContent { Hint(it) },
            ),
        )
        // The item has to reach the controller before it can be expanded
        c.mainHandler.postDelayed(expand, EXPAND_DELAY_MS)
    }

    @Composable
    private fun Hint(scope: IslandExpandedScope) {
        // A loose spring lets the surface wobble like liquid as it reaches for the finger
        val stretch by animateDpAsState(
            targetValue = MAX_STRETCH * pull,
            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
            label = "swipeHintStretch",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(scope.spec.expandedOutset)
                .padding(top = scope.spec.expandedTopPadding, bottom = scope.spec.expandedBottomPadding)
                .height(scope.spec.cellSize + BASE_HEIGHT + stretch.coerceAtLeast(0.dp)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Text(
                text = stringResource(if (expands) R.string.island_swipe_hint_expand else R.string.island_swipe_hint_bubble),
                style = IslandTextStyles.body.copy(color = islandTextColor(), fontSize = 17.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
    }

    companion object {
        const val ITEM_KEY = "swipehint"
        private const val EXPAND_DELAY_MS = 32L
        private val BASE_HEIGHT = 56.dp
        private val MAX_STRETCH = 44.dp
    }
}
