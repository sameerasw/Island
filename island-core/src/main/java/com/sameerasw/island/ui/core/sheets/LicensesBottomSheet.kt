package com.sameerasw.island.ui.core.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.openUrl
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.containers.RoundedCardContainer

private class OpenSourceLibrary(val name: String, val license: String, val url: String)

private val LIBRARIES = listOf(
    OpenSourceLibrary("Android Jetpack", "Apache License 2.0", "https://github.com/androidx/androidx"),
    OpenSourceLibrary("Google Sans Flex", "SIL Open Font License 1.1", "https://fonts.google.com/specimen/Google+Sans+Flex"),
    OpenSourceLibrary("Gson", "Apache License 2.0", "https://github.com/google/gson"),
    OpenSourceLibrary("HiddenApiBypass", "Apache License 2.0", "https://github.com/LSPosed/AndroidHiddenApiBypass"),
    OpenSourceLibrary("Kotlin & Coroutines", "Apache License 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    OpenSourceLibrary("Material Symbols", "Apache License 2.0", "https://github.com/google/material-design-icons"),
    OpenSourceLibrary("MaterialKolor", "MIT License", "https://github.com/jordond/MaterialKolor"),
    OpenSourceLibrary("Reorderable", "Apache License 2.0", "https://github.com/Calvin-LL/Reorderable"),
)

@Composable
fun LicensesBottomSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    IslandBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.licenses_credits_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
            RoundedCardContainer {
                LIBRARIES.forEach { library ->
                    IconToggleItem(
                        iconRes = R.drawable.rounded_code_24,
                        title = library.name,
                        description = library.license,
                        showToggle = false,
                        onClick = { openUrl(context, library.url) },
                    )
                }
            }
        }
    }
}
