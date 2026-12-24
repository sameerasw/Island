package com.sameerasw.island.ui.core.cards

import com.sameerasw.island.ui.links.translated
import com.sameerasw.island.ui.links.translatable
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.R
import com.sameerasw.island.ui.components.menus.LocalDropdownMenuDismiss
import com.sameerasw.island.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.island.ui.theme.cardListItemColors
import com.sameerasw.island.utils.HapticUtil

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConfigPickerItem(
    title: String,
    selectedValue: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    iconRes: Int? = null,
    isEnabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null,
    infoText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val view = LocalView.current
    val context = LocalContext.current

    var isMenuExpanded by remember { mutableStateOf(false) }

    ListItem(
        onClick = {
            if (isEnabled) {
                HapticUtil.performVirtualKeyHaptic(view)
                isMenuExpanded = true
            } else if (onDisabledClick != null) {
                HapticUtil.performVirtualKeyHaptic(view)
                onDisabledClick()
            }
        },
        enabled = isEnabled,
        modifier = modifier.translatable(title, description, selectedValue, infoText).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent =
            if (iconRes != null && iconRes != 0) {
                {
                    SettingIcon(iconRes, contentDescription = title)
                }
            } else {
                null
            },
        contentPadding =
            PaddingValues(
                horizontal = 16.dp,
                vertical = 16.dp,
            ),
        supportingContent =
            if (description != null) {
                {
                    Text(
                        text = translated(description),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                null
            },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (infoText != null) {
                IconButton(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        Toast.makeText(context, infoText, Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_info_24),
                        contentDescription = infoText,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Box {
                Surface(
                    onClick = {
                        if (isEnabled) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            isMenuExpanded = true
                        }
                    },
                    enabled = isEnabled,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = translated(selectedValue),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }

                SegmentedDropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = {
                        isMenuExpanded = false
                    },
                ) {
                    CompositionLocalProvider(
                        LocalDropdownMenuDismiss provides { isMenuExpanded = false },
                    ) {
                        content()
                    }
                }
            }
            }
        },
        colors =
            cardListItemColors(),
        content = {
            Text(
                text = translated(title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
    )
}
