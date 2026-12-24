package com.sameerasw.island.ui.core.sheets

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.data.config.ConfigGallery
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.viewmodels.IslandViewModel

// Loads a config from the website, then lets the user pick what to import
@Composable
fun GalleryConfigSheet(
    configId: String,
    viewModel: IslandViewModel,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    var json by remember(configId) { mutableStateOf<String?>(null) }

    LaunchedEffect(configId) {
        json = ConfigGallery.fetch(configId)
        if (json == null) {
            Toast.makeText(context, R.string.config_gallery_load_failed, Toast.LENGTH_LONG).show()
            onDismissRequest()
        }
    }

    val loaded = json
    if (loaded == null) LoadingSheet(onDismissRequest) else ImportSettingsSheet(loaded, viewModel, onDismissRequest = onDismissRequest)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LoadingSheet(onDismissRequest: () -> Unit) {
    IslandBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TranslatableText(
                stringResId = R.string.config_import_confirm_title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LoadingIndicator()
        }
    }
}
