package com.sameerasw.island.ui.core.cards

import com.sameerasw.island.ui.links.translated
import com.sameerasw.island.ui.links.translatable
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.ui.core.controls.Switch
import com.sameerasw.island.ui.links.LinkRow
import com.sameerasw.island.ui.links.LocalLinkRow
import com.sameerasw.island.ui.theme.cardListItemColors
import com.sameerasw.island.utils.HapticUtil

val LocalIconToggleStatus = compositionLocalOf<(@Composable () -> Unit)?> { null }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconToggleItem(
    iconRes: Int = 0,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isChecked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null,
    showToggle: Boolean = true,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    icon: Int? = null,
    checked: Boolean? = null,
    onCheckedChangeWithPosition: ((Boolean, Offset) -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    settingsIconRes: Int = R.drawable.rounded_settings_24,
    trailingContent: (@Composable () -> Unit)? = null,
    infoText: String? = null,
    onInfoClick: (() -> Unit)? = null,
    infoWarning: Boolean = false,
    dragHandle: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    usesEssentials: Boolean = false,
    locked: Boolean = false,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val finalIconRes = icon ?: iconRes
    val finalDescription = subtitle ?: description
    val finalIsChecked = checked ?: isChecked

    // A disabled ListItem still consumes touches, so disabled clicks need a Box on top
    val disabledClickInteractionSource = remember { MutableInteractionSource() }

    val onClickAction = {
        if (enabled) {
            HapticUtil.performVirtualKeyHaptic(view)
            if (onClick != null) {
                onClick()
            } else {
                onCheckedChange(!finalIsChecked)
            }
        } else if (onDisabledClick != null) {
            HapticUtil.performVirtualKeyHaptic(view)
            onDisabledClick()
        }
    }

    val pastel = LocalPastelIcons.current
    val leading: (@Composable () -> Unit)? = when {
        leadingIcon != null && pastel -> {
            { Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { leadingIcon() } }
        }
        leadingIcon != null -> leadingIcon
        finalIconRes == 0 -> null
        else -> {
            { SettingIcon(finalIconRes, contentDescription = title) }
        }
    }

    val linkRow = LinkRow(
        onSettings = onSettingsClick.takeIf { enabled && showToggle && finalIsChecked },
        onClick = onClick.takeIf { enabled },
    )
    CompositionLocalProvider(LocalLinkRow provides linkRow) {
    Box(modifier = modifier.translatable(title, finalDescription, infoText).fillMaxWidth()) {
        if (showToggle) {
            if (onClick != null) {
                ListItem(
                    onClick = {
                        if (enabled) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onClick()
                        } else if (onDisabledClick != null) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onDisabledClick()
                        }
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    leadingContent = leading,
                    supportingContent =
                        if (finalDescription != null) {
                            {
                                Text(
                                    text = translated(finalDescription),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            null
                        },
                    trailingContent = {
                        AnimatedContent(
                            targetState = dragHandle != null,
                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(140)) },
                            label = "trailingSwap",
                        ) { dragging ->
                        if (dragging) {
                            dragHandle?.invoke()
                        } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (infoText != null || onInfoClick != null) {
                                IconButton(
                                    onClick = {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        if (onInfoClick != null) {
                                            onInfoClick()
                                        } else {
                                            Toast.makeText(context, infoText, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.rounded_info_24),
                                        contentDescription = infoText,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (infoWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            VerticalDivider(
                                modifier =
                                    Modifier
                                        .height(32.dp)
                                        .width(1.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Switch(
                                checked = finalIsChecked,
                                onCheckedChange = { c ->
                                    if (enabled) {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        onCheckedChange(c)
                                    }
                                },
                                enabled = enabled,
                            )
                        }
                        }
                    }
                    },
                    colors =
                        cardListItemColors(),
                    content = {
                        ItemTitle(title, usesEssentials)
                    },
                )
            } else {
                var switchCenterOffset by remember { mutableStateOf(Offset.Zero) }

                ListItem(
                    checked = finalIsChecked,
                    onCheckedChange = { c ->
                        if (dragHandle != null) {
                        } else if (enabled && !locked) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onCheckedChange(c)
                            onCheckedChangeWithPosition?.invoke(c, switchCenterOffset)
                        } else if (onDisabledClick != null) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onDisabledClick()
                        }
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    leadingContent = leading,
                    supportingContent =
                        if (finalDescription != null) {
                            {
                                Text(
                                    text = translated(finalDescription),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            null
                        },
                    trailingContent = {
                        AnimatedContent(
                            targetState = dragHandle != null,
                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(140)) },
                            label = "trailingSwap",
                        ) { dragging ->
                        if (dragging) {
                            dragHandle?.invoke()
                        } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (infoText != null || onInfoClick != null) {
                                IconButton(
                                    onClick = {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        if (onInfoClick != null) {
                                            onInfoClick()
                                        } else {
                                            Toast.makeText(context, infoText, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.rounded_info_24),
                                        contentDescription = infoText,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (infoWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            LocalIconToggleStatus.current?.invoke()
                            if (onSettingsClick != null && enabled && finalIsChecked) {
                                IconButton(
                                    onClick = {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        onSettingsClick()
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = settingsIconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                VerticalDivider(
                                    modifier =
                                        Modifier
                                            .height(28.dp)
                                            .width(1.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                            Switch(
                                checked = finalIsChecked,
                                onCheckedChange = null,
                                enabled = enabled && !locked,
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    val size = coords.size
                                    switchCenterOffset = Offset(
                                        x = pos.x + (size.width / 2f),
                                        y = pos.y + (size.height / 2f)
                                    )
                                },
                            )
                        }
                        }
                    }
                    },
                    colors =
                        cardListItemColors(),
                    content = {
                        ItemTitle(title, usesEssentials)
                    },
                )
            }
        } else {
            ListItem(
                onClick = onClickAction,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = leading,
                supportingContent =
                    if (finalDescription != null) {
                        {
                            Text(
                                text = translated(finalDescription),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        null
                    },
                trailingContent = trailingContent,
                colors =
                    cardListItemColors(),
                content = {
                    ItemTitle(title, usesEssentials)
                },
            )
        }

        if (!enabled && onDisabledClick != null) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = disabledClickInteractionSource,
                            indication = ripple(),
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onDisabledClick()
                            },
                        ),
            )
        }
    }
    }
}

@Composable
private fun ItemTitle(title: String, usesEssentials: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = translated(title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (usesEssentials && !IslandHost.current.isEssentials) {
            val bridge by SystemBridge.current.status.collectAsState()
            if (bridge.state == BridgeState.CONNECTED) {
                Icon(
                    painter = painterResource(id = R.drawable.essentials_logo_24),
                    contentDescription = stringResource(R.string.bridge_essentials_title),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
