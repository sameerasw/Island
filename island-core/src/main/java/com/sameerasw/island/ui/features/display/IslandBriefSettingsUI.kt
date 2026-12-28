package com.sameerasw.island.ui.features.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.SettingsSlot
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.model.IslandPriorityEntries
import com.sameerasw.island.plugins.brief.BriefPlugin
import com.sameerasw.island.plugins.brief.BriefSections
import com.sameerasw.island.remote.ProviderDiscovery
import com.sameerasw.island.remote.ProviderTrustStore
import com.sameerasw.island.sdk.IslandCardShape
import com.sameerasw.island.ui.components.TranslatableText
import com.sameerasw.island.ui.components.sliders.ConfigSliderItem
import com.sameerasw.island.ui.core.cards.IconToggleItem
import com.sameerasw.island.ui.core.cards.LocalIconToggleStatus
import com.sameerasw.island.ui.core.containers.RoundedCardContainer
import com.sameerasw.island.ui.core.pickers.SegmentedPicker
import com.sameerasw.island.ui.features.display.sheets.IslandModeDropdownItem
import com.sameerasw.island.ui.features.display.sheets.IslandPrefToggle
import com.sameerasw.island.ui.features.display.sheets.IslandVisibilityOptions
import com.sameerasw.island.ui.links.link
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlin.math.roundToInt
import sh.calvin.reorderable.ReorderableColumn

private const val HIDE_LINE = "hide_line"

@Composable
fun IslandBriefSettingsUI(
    viewModel: IslandViewModel,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val settings = remember { IslandSettings(context) }
    var carouselPrefers by remember { mutableStateOf(settings.getIslandBriefCarouselPrefers()) }
    val bridge by SystemBridge.current.status.collectAsState()
    var shadeTheme by remember { mutableStateOf(settings.getIslandShadeTheme()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsHeading(R.string.island_section_visuals)
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            IslandPrefToggle(
                settingKey = IslandSettings.KEY_ISLAND_BRIEF_TRANSLUCENT_CARDS,
                iconRes = R.drawable.rounded_palette_24,
                title = stringResource(R.string.island_brief_translucent_cards_title),
            )
            IslandPrefToggle(
                settingKey = IslandSettings.KEY_ISLAND_BRIEF_WIDE_FONT,
                iconRes = R.drawable.rounded_format_size_24,
                title = stringResource(R.string.island_brief_wide_font_title),
            )
            val shadeAutoLabel = stringResource(R.string.duo_outline_color_auto)
            val shadeLightLabel = stringResource(R.string.duo_outline_color_light)
            val shadeDarkLabel = stringResource(R.string.duo_outline_color_dark)
            SegmentedPicker(
                items = listOf(
                    IslandSettings.ISLAND_SHADE_THEME_AUTO,
                    IslandSettings.ISLAND_SHADE_THEME_LIGHT,
                    IslandSettings.ISLAND_SHADE_THEME_DARK,
                ),
                selectedItem = shadeTheme,
                onItemSelected = {
                    shadeTheme = it
                    settings.setIslandShadeTheme(it)
                },
                labelProvider = {
                    when (it) {
                        IslandSettings.ISLAND_SHADE_THEME_AUTO -> shadeAutoLabel
                        IslandSettings.ISLAND_SHADE_THEME_LIGHT -> shadeLightLabel
                        else -> shadeDarkLabel
                    }
                },
                title = R.string.island_shade_theme_title,
                modifier = Modifier.fillMaxWidth().link("shade_theme"),
            )
        }

        SettingsHeading(R.string.island_section_behavior)
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            IslandPrefToggle(
                settingKey = IslandSettings.KEY_ISLAND_BRIEF_KEEP_EXPANDED,
                iconRes = R.drawable.rounded_timer_24,
                title = stringResource(R.string.island_media_keep_expanded_title),
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_search_24,
                title = stringResource(R.string.island_brief_app_search_title),
                modifier = Modifier.link("brief_app_search"),
                usesEssentials = IslandBridgeContract.FEATURE_BUBBLES in bridge.features,
                isChecked = viewModel.isIslandBriefAppSearch.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBriefAppSearch(checked)
                },
            )
            if (viewModel.isIslandBriefAppSearch.value) {
                IslandPrefToggle(
                    settingKey = IslandSettings.KEY_ISLAND_BRIEF_APP_SEARCH_BUBBLES,
                    iconRes = R.drawable.rounded_bubble_24,
                    title = stringResource(R.string.island_brief_app_search_bubbles_title),
                    usesEssentials = IslandBridgeContract.FEATURE_BUBBLES in bridge.features,
                )
            }
            IslandModeDropdownItem(
                iconRes = R.drawable.rounded_add_24,
                title = stringResource(R.string.island_brief_carousel_prefers_title),
                modifier = Modifier.link("brief_carousel_prefers"),
                selected = carouselPrefers,
                options = listOf(
                    IslandSettings.ISLAND_BRIEF_CAROUSEL_LAST to stringResource(R.string.island_brief_carousel_last),
                    IslandSettings.ISLAND_BRIEF_CAROUSEL_NOTIFICATIONS to stringResource(R.string.island_section_notifications),
                    IslandSettings.ISLAND_BRIEF_CAROUSEL_HIDDEN to stringResource(R.string.island_brief_carousel_hidden_items),
                ),
                onSelected = {
                    carouselPrefers = it
                    settings.setIslandBriefCarouselPrefers(it)
                },
            )
        }

        SettingsHeading(R.string.duo_section_what_to_show)
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            IslandPrefToggle(
                settingKey = IslandSettings.KEY_ISLAND_BRIEF_SHOW_SECONDS,
                iconRes = R.drawable.rounded_schedule_24,
                title = stringResource(R.string.island_time_show_seconds_title),
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_alarm_24,
                title = stringResource(R.string.island_brief_show_alarm_title),
                modifier = Modifier.link("brief_show_alarm"),
                isChecked = viewModel.isIslandBriefShowAlarm.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBriefShowAlarm(checked)
                },
            )
            IslandPrefToggle(
                settingKey = IslandSettings.KEY_ISLAND_BRIEF_PHONE_BATTERY,
                iconRes = R.drawable.rounded_mobile_24,
                title = stringResource(R.string.island_brief_phone_battery_title),
            )
            IslandHost.current.extras.Settings(SettingsSlot.BRIEF)
            ConfigSliderItem(
                title = stringResource(R.string.island_brief_event_count_title),
                modifier = Modifier.link("brief_event_count"),
                value = viewModel.islandBriefEventCount.intValue.toFloat(),
                onValueChange = {
                    val count = it.roundToInt()
                    if (count != viewModel.islandBriefEventCount.intValue) {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandBriefEventCount(count)
                    }
                },
                valueRange = 1f..5f,
                steps = 3,
                increment = 1f,
                iconRes = R.drawable.rounded_calendar_today_24,
            )
        }

        SettingsHeading(R.string.island_brief_sections_title)
        BriefSectionEditor(Modifier.link("brief_section_order"))

        SettingsHeading(R.string.island_brief_availability_title)
        IslandVisibilityOptions(
            entryId = BriefPlugin.ITEM_KEY,
            showChip = false,
            showBriefOnly = false,
            lockTitleRes = R.string.island_available_when_title,
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsHeading(titleRes: Int) {
    TranslatableText(
        stringResId = titleRes,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun BriefSectionEditor(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { IslandSettings(context) }
    val providers = remember {
        val trust = ProviderTrustStore(settings)
        ProviderDiscovery.query(context)
            .filter { trust.isEnabled(it.packageName) && settings.getIslandProviderCardShapes(it.packageName).isNotEmpty() }
            .sortedBy { it.packageName }
            .associateBy { IslandPriorityEntries.providerId(it.packageName) }
    }
    val packages = remember { providers.values.map { it.packageName } }
    var saved by remember { mutableStateOf(BriefSections.ordered(settings.getIslandBriefSectionOrder(), packages)) }
    var hidden by remember { mutableStateOf(BriefSections.hidden(settings.getIslandBriefHiddenSections(), packages)) }
    var shapes by remember { mutableStateOf(settings.getIslandBriefCardShapes()) }
    var editing by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(saved) }

    fun squaresFor(picked: Map<String, String>): Set<String> = providers.filterValues { provider ->
        val shape = picked[provider.packageName]
        if (shape != null) {
            shape == IslandCardShape.SQUARE
        } else {
            settings.getIslandProviderCardShapes(provider.packageName) == setOf(IslandCardShape.SQUARE)
        }
    }.keys + setOfNotNull(BriefSections.LIVE.takeIf { (picked[BriefSections.LIVE] ?: IslandCardShape.SQUARE) == IslandCardShape.SQUARE })
    val squares = squaresFor(shapes)

    val commit = {
        val line = working.indexOf(HIDE_LINE)
        saved = working - HIDE_LINE
        hidden = working.drop(line + 1).toSet()
        settings.setIslandBriefSectionOrder(saved)
        settings.setIslandBriefHiddenSections(hidden)
        editing = false
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(
            visible = editing,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            TranslatableText(
                text = stringResource(R.string.island_brief_square_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            ReorderableColumn(
                list = if (editing) working else BriefSections.grouped(saved, squares - hidden),
                onSettle = { from, to ->
                    val moved = working[from]
                    val wasShown = from < working.indexOf(HIDE_LINE)
                    val next = working.toMutableList().apply { add(to, removeAt(from)) }
                    val others = next.takeWhile { it != HIDE_LINE }.filter { it in squares && it != moved }
                    // A square drags its group along, anything else steps over the whole group
                    val anchor = if (moved in squares) {
                        if (wasShown) moved else others.firstOrNull()
                    } else {
                        if (from > to) others.lastOrNull() else others.firstOrNull()
                    }
                    working = BriefSections.grouped(next, squares, HIDE_LINE, anchor)
                },
                verticalArrangement = Arrangement.spacedBy(2.dp),
                onMove = { HapticUtil.performVirtualKeyHaptic(view) },
            ) { index, id, _ ->
                key(id) {
                    ReorderableItem {
                        if (id == HIDE_LINE) {
                            HideLine()
                            return@ReorderableItem
                        }
                        val provider = providers[id]
                        val below = editing && index > working.indexOf(HIDE_LINE)
                        val live = id == BriefSections.LIVE
                        val pickShape = { key: String, shape: String ->
                            settings.setIslandBriefCardShape(key, shape)
                            shapes = settings.getIslandBriefCardShapes()
                            val updated = squaresFor(shapes)
                            val anchor = working.takeWhile { entry -> entry != HIDE_LINE }.firstOrNull { entry -> entry in updated && entry != id }
                            working = BriefSections.grouped(working, updated, HIDE_LINE, anchor)
                        }
                        val handle: @Composable () -> Unit = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (live) {
                                    CardShapePicker(
                                        selected = shapes[BriefSections.LIVE] ?: IslandCardShape.SQUARE,
                                        onSelected = { pickShape(BriefSections.LIVE, it) },
                                    )
                                }
                                if (provider != null) {
                                    val declared = remember { settings.getIslandProviderCardShapes(provider.packageName) }
                                    CardShapePicker(
                                        selected = shapes[provider.packageName]
                                            ?: if (declared == setOf(IslandCardShape.SQUARE)) IslandCardShape.SQUARE else IslandCardShape.WIDE,
                                        onSelected = { pickShape(provider.packageName, it) },
                                    )
                                }
                                IconButton(modifier = Modifier.draggableHandle(), onClick = {}) {
                                    Icon(
                                        painter = painterResource(R.drawable.rounded_drag_handle_24),
                                        contentDescription = stringResource(R.string.content_desc_drag_reorder),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                        val onChecked = { checked: Boolean ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            hidden = if (checked) hidden - id else hidden + id
                            settings.setIslandBriefHiddenSections(hidden)
                        }
                        val link = if (editing) Modifier else Modifier.link("card_${provider?.packageName ?: id}")
                        Box(Modifier.alpha(if (below) 0.45f else 1f)) {
                            if (provider != null) {
                                val shapeIcon = if (id in squares) R.drawable.rounded_check_box_outline_blank_24 else R.drawable.rounded_crop_16_9_24
                                val status: (@Composable () -> Unit)? = if (editing) {
                                    null
                                } else {
                                    {
                                        Icon(
                                            painter = painterResource(shapeIcon),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                CompositionLocalProvider(LocalIconToggleStatus provides status) {
                                    IconToggleItem(
                                        leadingIcon = ProviderAppIcon(provider.packageName),
                                        title = provider.label,
                                        isChecked = id !in hidden,
                                        onCheckedChange = onChecked,
                                        dragHandle = handle.takeIf { editing },
                                        modifier = link,
                                    )
                                }
                            } else if (live) {
                                val shapeIcon = if (id in squares) R.drawable.rounded_check_box_outline_blank_24 else R.drawable.rounded_crop_16_9_24
                                val status: (@Composable () -> Unit)? = if (editing) {
                                    null
                                } else {
                                    {
                                        Icon(
                                            painter = painterResource(shapeIcon),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                CompositionLocalProvider(LocalIconToggleStatus provides status) {
                                    IconToggleItem(
                                        iconRes = R.drawable.rounded_timer_24,
                                        title = stringResource(R.string.island_brief_live_activities_title),
                                        isChecked = id !in hidden,
                                        onCheckedChange = onChecked,
                                        dragHandle = handle.takeIf { editing },
                                        modifier = link,
                                    )
                                }
                            } else {
                                val (iconRes, titleRes) = when (id) {
                                    BriefSections.BATTERY -> R.drawable.rounded_battery_android_frame_alert_24 to R.string.island_devices_battery_title
                                    BriefSections.CHARGING -> R.drawable.rounded_battery_charging_60_24 to R.string.island_brief_charging_assistant_title
                                    else -> R.drawable.rounded_calendar_today_24 to R.string.diy_category_calendar
                                }
                                IconToggleItem(
                                    iconRes = iconRes,
                                    title = stringResource(titleRes),
                                    isChecked = id !in hidden,
                                    onCheckedChange = onChecked,
                                    dragHandle = handle.takeIf { editing },
                                    modifier = link,
                                )
                            }
                        }
                    }
                }
            }
        }
        IslandPriorityActions(
            editing = editing,
            onStart = {
                val shown = BriefSections.grouped(saved.filterNot { it in hidden }, squares)
                working = shown + HIDE_LINE + saved.filter { it in hidden }
                editing = true
            },
            onSave = { commit() },
            onReset = { working = BriefSections.grouped(BriefSections.ordered(emptyList(), packages), squares) + HIDE_LINE },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardShapePicker(selected: String, onSelected: (String) -> Unit) {
    val view = LocalView.current
    val options = listOf(
        IslandCardShape.WIDE to R.drawable.rounded_crop_16_9_24,
        IslandCardShape.SQUARE to R.drawable.rounded_check_box_outline_blank_24,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { index, (shape, iconRes) ->
            ToggleButton(
                checked = shape == selected,
                onCheckedChange = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onSelected(shape)
                },
                shapes = if (index == 0) ButtonGroupDefaults.connectedLeadingButtonShapes() else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HideLine() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        TranslatableText(
            text = stringResource(R.string.island_reorder_hide_line),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}
