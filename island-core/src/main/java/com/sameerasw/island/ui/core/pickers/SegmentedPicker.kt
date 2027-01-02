package com.sameerasw.island.ui.core.pickers

import com.sameerasw.island.ui.links.translated
import com.sameerasw.island.ui.links.translatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.island.ui.modifiers.appMarquee
import com.sameerasw.island.utils.HapticUtil

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> SegmentedPicker(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    iconProvider: (@Composable (T) -> Unit)? = null,
    textStyleProvider: ((T) -> TextStyle)? = null,
    modifier: Modifier = Modifier,
    cornerShape: CornerSize = MaterialTheme.shapes.extraSmall.bottomEnd,
    containerColor: Color = MaterialTheme.colorScheme.surfaceBright,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    title: Any? = null,
    description: Any? = null,
    enabled: Boolean = true,
) {
    Box(propagateMinConstraints = true, modifier = modifier) {
        SegmentedPickerContent(
            items = items,
            selectedItem = selectedItem,
            onItemSelected = onItemSelected,
            labelProvider = labelProvider,
            iconProvider = iconProvider,
            textStyleProvider = textStyleProvider,
            cornerShape = cornerShape,
            containerColor = containerColor,
            contentPadding = contentPadding,
            title = title,
            description = description,
            enabled = enabled,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> SegmentedPickerContent(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    iconProvider: (@Composable (T) -> Unit)? = null,
    textStyleProvider: ((T) -> TextStyle)? = null,
    modifier: Modifier = Modifier,
    cornerShape: CornerSize = MaterialTheme.shapes.extraSmall.bottomEnd,
    containerColor: Color = MaterialTheme.colorScheme.surfaceBright,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    title: Any? = null,
    description: Any? = null,
    enabled: Boolean = true,
) {
    val view = LocalView.current

    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(cornerShape))
                .background(color = containerColor)
                .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        items.forEachIndexed { index, item ->
            val label = labelProvider(item)

            Box(modifier = Modifier.weight(1f).translatable(label)) {
                ToggleButton(
                    checked = selectedItem == item,
                    enabled = enabled,
                    onCheckedChange = {
                        HapticUtil.performUIHaptic(view)
                        onItemSelected(item)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton },
                    shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (iconProvider != null) {
                            iconProvider(item)
                        }
                        if (label.isNotEmpty()) {
                            if (iconProvider != null) {
                                Spacer(Modifier.padding(end = 8.dp))
                            }
                            val customStyle = textStyleProvider?.invoke(item) ?: TextStyle.Default
                            Text(
                                translated(label),
                                fontSize = 14.sp,
                                style = customStyle,
                                modifier = Modifier.appMarquee(),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
