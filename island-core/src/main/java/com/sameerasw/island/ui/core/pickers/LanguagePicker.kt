package com.sameerasw.island.ui.core.pickers

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.island.ui.core.cards.ConfigPickerItem
import com.sameerasw.island.utils.LanguageUtils

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun LanguagePicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val locales = remember { context.getSystemService(LocaleManager::class.java) }
    var selected by remember { mutableStateOf(locales.applicationLocales.get(0)?.toLanguageTag()) }

    fun select(code: String?) {
        selected = code
        locales.applicationLocales = if (code == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(code)
    }

    ConfigPickerItem(
        title = stringResource(R.string.label_app_language),
        selectedValue = selected?.let { LanguageUtils.getLanguage(it).nativeName } ?: stringResource(R.string.label_auto),
        iconRes = R.drawable.rounded_globe_24,
        modifier = modifier,
    ) {
        SegmentedDropdownMenuItem(
            text = { Text(stringResource(R.string.label_auto)) },
            onClick = { select(null) },
        )
        LanguageUtils.languages.forEach { language ->
            SegmentedDropdownMenuItem(
                text = { Text("${language.nativeName} (${language.name})") },
                onClick = { select(language.code) },
            )
        }
    }
}
