package com.sameerasw.island.ui.core.sheets

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.core.cards.FeatureCard
import com.sameerasw.island.ui.core.cards.LocalPastelIcons
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.links.link

private enum class QuickTile(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    val service: (IslandHost) -> Class<out TileService>,
) {
    ISLAND(R.string.island_title, R.drawable.ic_island_24, IslandHost::islandTile),
    DUO(R.string.duo_title, R.drawable.rounded_duo_24, IslandHost::duoTile),
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun QuickSettingsTilesSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.feat_qs_tiles_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
            )
            CompositionLocalProvider(LocalPastelIcons provides true) {
                RoundedCardContainer {
                    QuickTile.entries.forEach { tile ->
                        FeatureCard(
                            title = stringResource(tile.title),
                            iconRes = tile.icon,
                            modifier = Modifier.link(tile.name.lowercase()),
                            onClick = { requestTile(context, tile) },
                        )
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun requestTile(context: Context, tile: QuickTile) {
    context.getSystemService(StatusBarManager::class.java).requestAddTileService(
        ComponentName(context, tile.service(IslandHost.current)),
        context.getString(tile.title),
        Icon.createWithResource(context, tile.icon),
        context.mainExecutor,
    ) { result ->
        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
            Toast.makeText(context, R.string.qs_tile_already_added, Toast.LENGTH_SHORT).show()
        }
    }
}
