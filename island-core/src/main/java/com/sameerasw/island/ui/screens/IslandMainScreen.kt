package com.sameerasw.island.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.ui.components.IslandFloatingToolbar
import com.sameerasw.island.ui.components.PullTitleHeader
import com.sameerasw.island.ui.components.SeasonalEffectsOverlay
import com.sameerasw.island.ui.components.SplashLogoHandoff
import com.sameerasw.island.ui.components.ToolbarItem
import com.sameerasw.island.ui.components.rememberPullTitleHeaderState
import com.sameerasw.island.ui.core.sheets.GalleryConfigSheet
import com.sameerasw.island.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_NOTCH_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_STATUSBAR_FEATURE_ID
import com.sameerasw.island.ui.features.display.IslandStatusBarSettingsUI
import com.sameerasw.island.ui.features.display.ISLAND_SECONDARY_BUBBLES_FEATURE_ID
import com.sameerasw.island.ui.features.display.ISLAND_VISUALS_FEATURE_ID
import com.sameerasw.island.ui.features.display.IslandBehaviorSettingsUI
import com.sameerasw.island.ui.features.display.IslandBriefSettingsUI
import com.sameerasw.island.ui.features.display.IslandDurationSettingsUI
import com.sameerasw.island.ui.features.display.IslandInteractionsSettingsUI
import com.sameerasw.island.ui.features.display.IslandMediaSettingsUI
import com.sameerasw.island.ui.features.display.IslandNotchSettingsUI
import com.sameerasw.island.ui.features.display.IslandNotificationSettingsUI
import com.sameerasw.island.ui.features.display.IslandPlacementSettingsUI
import com.sameerasw.island.ui.features.display.IslandPluginsUI
import com.sameerasw.island.ui.features.display.IslandSecondaryBubblesSettingsUI
import com.sameerasw.island.ui.features.display.IslandVisualsSettingsUI
import com.sameerasw.island.ui.links.LinkMenuHost
import com.sameerasw.island.ui.links.LinkTarget
import com.sameerasw.island.ui.links.LocalLinkPath
import com.sameerasw.island.ui.links.linkTo
import com.sameerasw.island.ui.modifiers.AppRipple
import com.sameerasw.island.ui.modifiers.BlurDirection
import com.sameerasw.island.ui.modifiers.liquidRipple
import com.sameerasw.island.ui.modifiers.progressiveBlur
import com.sameerasw.island.ui.modifiers.scrollMotionBlur
import com.sameerasw.island.ui.navigation.AppNavDisplay
import com.sameerasw.island.ui.navigation.AppNavTransitions
import com.sameerasw.island.ui.navigation.BottomBarHost
import com.sameerasw.island.ui.navigation.IslandNavigationViewModel
import com.sameerasw.island.ui.navigation.IslandRoute
import com.sameerasw.island.ui.navigation.IslandTab
import com.sameerasw.island.ui.navigation.LinkPlace
import com.sameerasw.island.ui.navigation.LocalBottomBarHost
import com.sameerasw.island.ui.navigation.LocalPaneNavigation
import com.sameerasw.island.ui.navigation.PaneNavigation
import com.sameerasw.island.ui.navigation.ROUTE_METADATA_KEY
import com.sameerasw.island.ui.navigation.TwoPaneScene
import com.sameerasw.island.ui.navigation.TwoPaneSceneStrategy
import com.sameerasw.island.ui.navigation.UnderlayBlur
import com.sameerasw.island.ui.navigation.rememberPaneLayout
import com.sameerasw.island.ui.state.AppAppearance
import com.sameerasw.island.ui.theme.fabContainerColor
import com.sameerasw.island.ui.theme.fabContentColor
import com.sameerasw.island.utils.DeviceUtils
import com.sameerasw.island.utils.HapticUtil
import com.sameerasw.island.utils.IslandPermission
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CancellationException
import kotlin.math.abs

private const val BLUR_RADIUS = 40f
private const val SPLASH_WAIT_MS = 3_000L
private const val LINK_TIMEOUT_MS = 8_000L
private val HOME_BLUR_HEIGHT = 130.dp
private val PAGE_BLUR_HEIGHT = 150.dp
private val TOOLBAR_CLEARANCE = 150.dp

private fun titleOf(route: IslandRoute): Int = when (route) {
    IslandRoute.Home -> R.string.app_name
    IslandRoute.Permissions -> R.string.settings_section_permissions
    is IslandRoute.Page -> when (route.id) {
        ISLAND_PLACEMENT_FEATURE_ID -> R.string.island_section_placement
        ISLAND_STATUSBAR_FEATURE_ID -> R.string.island_section_custom_statusbar
        ISLAND_SECONDARY_BUBBLES_FEATURE_ID -> R.string.island_secondary_bubble_title
        ISLAND_NOTCH_FEATURE_ID -> R.string.island_section_notch
        ISLAND_VISUALS_FEATURE_ID -> R.string.island_section_visuals
        ISLAND_DURATION_FEATURE_ID -> R.string.island_section_duration
        ISLAND_INTERACTIONS_FEATURE_ID -> R.string.island_section_interactions
        ISLAND_NOTIFICATIONS_FEATURE_ID -> R.string.island_section_notifications
        ISLAND_MEDIA_FEATURE_ID -> R.string.duo_show_media_title
        ISLAND_BRIEF_FEATURE_ID -> R.string.island_brief_title
        else -> R.string.island_section_behavior
    }
}

@Composable
fun IslandMainScreen(
    viewModel: IslandViewModel,
    navigation: IslandNavigationViewModel,
    splash: SplashLogoHandoff,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val barHost = remember { BottomBarHost() }
    val backStack = navigation.backStack
    val route = backStack.lastOrNull() ?: IslandRoute.Home
    val isAtHome = route == IslandRoute.Home
    val paneLayout = rememberPaneLayout()
    val paneStrategy = remember(paneLayout) { TwoPaneSceneStrategy(paneLayout) }
    var powerSave by remember { mutableStateOf(DeviceUtils.isPowerSaveMode(context)) }
    val appearance = AppAppearance.settings
    val blurEnabled = appearance.blur && !powerSave
    val motionBlurEnabled = appearance.motionBlur && !powerSave
    SideEffect { navigation.isTwoPane = paneLayout != null }

    LifecycleResumeEffect(viewModel) {
        viewModel.reload()
        viewModel.refreshPermissions()
        SystemBridge.current.connect()
        powerSave = DeviceUtils.isPowerSaveMode(context)
        onPauseOrDispose {}
    }

    val tabs = remember(appearance.duo) { IslandTab.shown(appearance.duo) }
    val defaultPage = tabs.indexOf(IslandTab.from(appearance.defaultTab)).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = defaultPage) { tabs.size }
    val tabSwitchProgress = remember { Animatable(1f) }
    var tabSwitchDirection by remember { mutableFloatStateOf(1f) }
    val jumpToTab: suspend (Int) -> Unit = { target ->
        val current = pagerState.currentPage
        if (abs(target - current) <= 1) {
            pagerState.animateScrollToPage(target)
        } else {
            tabSwitchDirection = if (target > current) 1f else -1f
            tabSwitchProgress.snapTo(0f)
            pagerState.scrollToPage(target)
            tabSwitchProgress.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow))
        }
    }
    TabHaptics(pagerState)

    val backProgress = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = isAtHome && pagerState.currentPage != defaultPage) { progress ->
        try {
            progress.collect { backProgress.snapTo(it.progress) }
            scope.launch { jumpToTab(defaultPage) }
            scope.launch { backProgress.animateTo(0f, tween(400)) }
        } catch (_: CancellationException) {
            scope.launch { backProgress.animateTo(0f, tween(300)) }
        }
    }

    val canPreview = viewModel.isIslandEnabled.value && viewModel.has(IslandPermission.ACCESSIBILITY)
    val onPreview: (Offset) -> Unit = { center ->
        if (canPreview) {
            AppRipple.fire(center)
            viewModel.triggerIslandPreview()
        } else {
            // The switch that turns Island on is at the top of the first tab
            navigation.popToHome()
            scope.launch { jumpToTab(tabs.indexOf(IslandTab.PLUGINS)) }
        }
    }

    LaunchedEffect(navigation.pendingLink, viewModel.isOnboardingDone.value) {
        val link = navigation.pendingLink ?: return@LaunchedEffect
        if (!viewModel.isOnboardingDone.value) return@LaunchedEffect
        // Android can skip the splash, and then nothing says that it ended
        withTimeoutOrNull(SPLASH_WAIT_MS) { snapshotFlow { navigation.isSplashDone }.first { it } }
        val place = LinkPlace.from(link.first()) ?: return@LaunchedEffect
        // Duo's tab is hidden until it is turned on in Settings
        val hidden = place.tab !in tabs
        LinkTarget.follow(if (hidden) LinkPlace.SETTINGS.path + DUO_LINK_KEY else link)
        navigation.popToHome()
        jumpToTab(tabs.indexOf(if (hidden) IslandTab.SETTINGS else place.tab))
        if (!hidden) place.route?.let(navigation::navigate)
        navigation.pendingLink = null
    }
    LaunchedEffect(LinkTarget.path) {
        // The setting can be missing or hidden
        val target = LinkTarget.path ?: return@LaunchedEffect
        delay(LINK_TIMEOUT_MS)
        LinkTarget.finish(target)
    }

    CompositionLocalProvider(
        LocalBottomBarHost provides barHost,
        LocalPaneNavigation provides remember(navigation) { PaneNavigation(navigation::pop) { navigation.lastNavWasPop } },
    ) {
        LinkMenuHost(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
            val density = LocalDensity.current
            val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val blurRadius = if (blurEnabled) BLUR_RADIUS else 0f
            Box(
                Modifier
                    .fillMaxSize()
                    .progressiveBlur(
                        blurRadius = blurRadius,
                        height = with(density) { statusBarHeight.toPx() } * 1.15f,
                        direction = BlurDirection.TOP,
                    ),
            ) {
                DisposableEffect(isAtHome) {
                    if (!isAtHome) splash.targetBounds = null
                    onDispose { splash.targetBounds = null }
                }
                IslandFloatingToolbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(1f),
                    selectedIndex = pagerState.targetPage,
                    title = if (isAtHome) null else stringResource(titleOf(route)),
                    onBackClick = if (isAtHome) null else navigation::pop,
                    showLabels = appearance.toolbarLabels,
                    backCollapsed = !isAtHome && barHost.dismissProgress >= AppNavTransitions.thresholdProgress,
                    items = tabs.map { tab ->
                        val isLogo = tab == IslandTab.PLUGINS
                        ToolbarItem(
                            iconRes = tab.icon,
                            labelRes = tab.title,
                            onClick = { scope.launch { jumpToTab(tabs.indexOf(tab)) } },
                            effect = tab.effect,
                            onIconPlaced = if (isLogo) { bounds -> splash.targetBounds = bounds } else null,
                            iconAlpha = if (isLogo) { { splash.toolbarLogoAlpha.floatValue } } else null,
                            iconSlot = if (isLogo) { { splash.toolbarLogoSlot.floatValue } } else null,
                        )
                    },
                    floatingActionButton = {
                        var center by remember { mutableStateOf(Offset.Zero) }
                        FloatingActionButton(
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onPreview(center)
                            },
                            modifier = Modifier.onGloballyPositioned { center = it.boundsInRoot().center },
                            containerColor = fabContainerColor(),
                            contentColor = fabContentColor(),
                            shape = MaterialTheme.shapes.large,
                            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.rounded_play_arrow_24),
                                contentDescription = stringResource(R.string.action_preview),
                            )
                        }
                    },
                )

                val bottomBlurHeight by animateDpAsState(
                    targetValue = if (isAtHome) HOME_BLUR_HEIGHT else PAGE_BLUR_HEIGHT,
                    label = "bottom_blur_height",
                )
                val contentPadding = PaddingValues(top = statusBarHeight, bottom = TOOLBAR_CLEARANCE)
                AppNavTransitions.TrackPredictiveBackRelease()
                AppNavDisplay(
                    backStack = backStack,
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidRipple(
                            trigger = AppRipple.trigger,
                            origin = AppRipple.origin,
                            enabled = appearance.ripple && !powerSave,
                            durationMillis = 2800,
                            amplitudeDp = 34f,
                        )
                        .progressiveBlur(
                            blurRadius = blurRadius,
                            height = with(density) { bottomBlurHeight.toPx() },
                            direction = BlurDirection.BOTTOM,
                        ),
                    onBack = navigation::pop,
                    sceneStrategies = listOf(paneStrategy),
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        remember { AppNavTransitions.predictiveBackDecorator<IslandRoute>() },
                    ),
                    transitionSpec = {
                        if (initialState is TwoPaneScene || targetState is TwoPaneScene) AppNavTransitions.paneFade() else AppNavTransitions.push()
                    },
                    popTransitionSpec = {
                        if (initialState is TwoPaneScene || targetState is TwoPaneScene) AppNavTransitions.paneFade() else AppNavTransitions.pop()
                    },
                    predictivePopTransitionSpec = { swipeEdge ->
                        if (initialState is TwoPaneScene || targetState is TwoPaneScene) {
                            AppNavTransitions.paneFade()
                        } else {
                            AppNavTransitions.predictivePop(swipeEdge)
                        }
                    },
                    entryProvider = entryProvider<IslandRoute> {
                        entry<IslandRoute.Home>(metadata = mapOf(ROUTE_METADATA_KEY to IslandRoute.Home)) {
                            UnderlayBlur(route = IslandRoute.Home, backStack = backStack, lastNavWasPop = navigation.lastNavWasPop) {
                                val headerState = rememberPullTitleHeaderState()
                                val scrollStates = tabs.map { tab -> key(tab) { rememberScrollState() } }
                                // One header for every tab: it stays put while swiping and only follows the vertical scroll
                                PullTitleHeader(
                                    title = stringResource(R.string.app_name),
                                    caption = "v${IslandHost.current.versionName}",
                                    state = headerState,
                                    modifier = Modifier
                                        .padding(top = statusBarHeight)
                                        .graphicsLayer { translationY = -pagerState.sharedScroll(scrollStates) },
                                )
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val p = tabSwitchProgress.value
                                            val back = backProgress.value
                                            alpha = p.coerceIn(0f, 1f) * (1f - back * 0.3f)
                                            translationX = (1f - p) * tabSwitchDirection * 48.dp.toPx()
                                            val scale = (0.96f + 0.04f * p) * (1f - back * 0.05f)
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .scrollMotionBlur(pagerState, enabled = motionBlurEnabled),
                                    userScrollEnabled = appearance.swipeTabs && (isAtHome || paneLayout != null),
                                    key = { tabs[it].name },
                                ) { page ->
                                    ScrollingPage(
                                        contentPadding = contentPadding,
                                        motionBlurEnabled = motionBlurEnabled,
                                        modifier = Modifier.nestedScroll(headerState.nestedScrollConnection),
                                        scrollState = scrollStates[page],
                                    ) {
                                        // The header itself is behind this
                                        Spacer(Modifier.fillMaxWidth().height(headerState.height).linkTo(LinkPlace.of(tabs[page]).path))
                                        LinkedPlace(LinkPlace.of(tabs[page])) {
                                        when (tabs[page]) {
                                            IslandTab.PLUGINS -> IslandPluginsUI(viewModel, onOpenPage = { navigation.navigate(IslandRoute.Page(it)) })
                                            IslandTab.BEHAVIOR -> BehaviorTab(
                                                viewModel = viewModel,
                                                selectedPage = (route as? IslandRoute.Page)?.id.takeIf { paneLayout != null },
                                                onOpenPage = { navigation.navigate(IslandRoute.Page(it)) },
                                            )
                                            IslandTab.DUO -> DuoTab(viewModel)
                                            IslandTab.SETTINGS -> SettingsTab(
                                                viewModel = viewModel,
                                                onOpenPermissions = { navigation.navigate(IslandRoute.Permissions) },
                                            )
                                        }
                                        }
                                    }
                                }
                            }
                        }
                        entry<IslandRoute.Page>(metadata = { mapOf(ROUTE_METADATA_KEY to it) }) { page ->
                            DetailPage(page, navigation, contentPadding, motionBlurEnabled) { PageContent(page.id, viewModel) }
                        }
                        entry<IslandRoute.Permissions>(metadata = mapOf(ROUTE_METADATA_KEY to IslandRoute.Permissions)) {
                            DetailPage(IslandRoute.Permissions, navigation, contentPadding, motionBlurEnabled) { PermissionsContent(viewModel) }
                        }
                    },
                )
            }

            SeasonalEffectsOverlay(Modifier.fillMaxSize())

            AnimatedVisibility(
                visible = !viewModel.isOnboardingDone.value,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                DisposableEffect(Unit) {
                    onDispose { splash.welcomeBounds = null }
                }
                OnboardingScreen(
                    viewModel = viewModel,
                    onLogoPlaced = { splash.welcomeBounds = it },
                    logoAlpha = { splash.welcomeLogoAlpha.floatValue },
                    onFinish = viewModel::finishOnboarding,
                )
            }

            navigation.galleryConfigId?.takeIf { viewModel.isOnboardingDone.value }?.let { id ->
                GalleryConfigSheet(configId = id, viewModel = viewModel, onDismissRequest = { navigation.galleryConfigId = null })
            }
        }
    }
}

private fun PagerState.sharedScroll(scrollStates: List<ScrollState>): Float {
    val position = (currentPage + currentPageOffsetFraction).coerceIn(0f, scrollStates.lastIndex.toFloat())
    val page = position.toInt()
    val next = (page + 1).coerceAtMost(scrollStates.lastIndex)
    return lerp(scrollStates[page].value.toFloat(), scrollStates[next].value.toFloat(), position - page)
}

@Composable
private fun TabHaptics(pagerState: PagerState) {
    val view = LocalView.current
    LaunchedEffect(pagerState) {
        var page = pagerState.currentPage
        var bucket = 0
        snapshotFlow { pagerState.currentPage to abs(pagerState.currentPageOffsetFraction) }.collect { (current, fraction) ->
            val nextBucket = (fraction * 10).toInt()
            if (current != page) {
                page = current
                HapticUtil.performHeavyHaptic(view)
            } else if (nextBucket != bucket && fraction > 0f) {
                HapticUtil.performSliderHaptic(view)
            }
            bucket = nextBucket
        }
    }
}

@Composable
private fun LinkedPlace(place: LinkPlace?, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalLinkPath provides place?.path, content = content)

@Composable
private fun DetailPage(
    route: IslandRoute,
    navigation: IslandNavigationViewModel,
    contentPadding: PaddingValues,
    motionBlurEnabled: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    UnderlayBlur(route = route, backStack = navigation.backStack, lastNavWasPop = navigation.lastNavWasPop) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
            LinkedPlace(LinkPlace.of(route)) { ScrollingPage(contentPadding, motionBlurEnabled, content = content) }
        }
    }
}

@Composable
private fun ScrollingPage(
    contentPadding: PaddingValues,
    motionBlurEnabled: Boolean,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .scrollMotionBlur(scrollState, enabled = motionBlurEnabled)
            .verticalScroll(scrollState)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(contentPadding)
            .fillMaxWidth(),
        content = content,
    )
}

@Composable
internal fun PageContent(id: String, viewModel: IslandViewModel) {
    when (id) {
        ISLAND_PLACEMENT_FEATURE_ID -> IslandPlacementSettingsUI(viewModel)
        ISLAND_STATUSBAR_FEATURE_ID -> IslandStatusBarSettingsUI(viewModel)
        ISLAND_SECONDARY_BUBBLES_FEATURE_ID -> IslandSecondaryBubblesSettingsUI(viewModel)
        ISLAND_NOTCH_FEATURE_ID -> IslandNotchSettingsUI(viewModel)
        ISLAND_VISUALS_FEATURE_ID -> IslandVisualsSettingsUI(viewModel)
        ISLAND_DURATION_FEATURE_ID -> IslandDurationSettingsUI(viewModel)
        ISLAND_BEHAVIOR_FEATURE_ID -> IslandBehaviorSettingsUI(viewModel)
        ISLAND_INTERACTIONS_FEATURE_ID -> IslandInteractionsSettingsUI(viewModel)
        ISLAND_NOTIFICATIONS_FEATURE_ID -> IslandNotificationSettingsUI(viewModel)
        ISLAND_MEDIA_FEATURE_ID -> IslandMediaSettingsUI(viewModel)
        ISLAND_BRIEF_FEATURE_ID -> IslandBriefSettingsUI(viewModel)
    }
}
