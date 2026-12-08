package com.unshoo.pixelmusic.presentation.navigation

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.unshoo.pixelmusic.BottomNavItem
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.preferences.NavBarStyle
import com.unshoo.pixelmusic.data.preferences.UserPreferencesRepository
import com.unshoo.pixelmusic.data.preferences.sanitizeNavBarCornerRadius
import com.unshoo.pixelmusic.presentation.components.AppSidebarDrawer
import com.unshoo.pixelmusic.presentation.components.DismissUndoBar
import com.unshoo.pixelmusic.presentation.components.DrawerDestination
import com.unshoo.pixelmusic.presentation.components.MiniPlayerBottomSpacer
import com.unshoo.pixelmusic.presentation.components.FloatingNavBarBottomMargin
import com.unshoo.pixelmusic.presentation.components.MiniPlayerHeight
import com.unshoo.pixelmusic.presentation.components.PlayerInternalNavigationBar
import com.unshoo.pixelmusic.presentation.components.UnifiedPlayerSheetV2
import com.unshoo.pixelmusic.presentation.components.calculatePlayerSheetCollapsedTargetY
import com.unshoo.pixelmusic.presentation.components.resolveNavBarOccupiedHeight
import com.unshoo.pixelmusic.presentation.components.resolveNavBarSurfaceHeight
import com.unshoo.pixelmusic.presentation.components.sanitizeNavigationBarBottomInset
import com.unshoo.pixelmusic.presentation.utils.AppHapticsConfig
import com.unshoo.pixelmusic.presentation.utils.LocalAppHapticsConfig
import com.unshoo.pixelmusic.presentation.utils.NoOpHapticFeedback
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerSheetState
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import com.unshoo.pixelmusic.utils.traceSection
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

private data class DismissUndoBarSlice(
    val isVisible: Boolean = false,
    val durationMillis: Long = 4000L
)

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PixelMusicShell(
    playerViewModel: PlayerViewModel,
    navController: NavHostController,
    userPreferencesRepository: UserPreferencesRepository
) = traceSection("PixelMusicShell") {
    ShellPlayerEvents(playerViewModel)
    val home = stringResource(R.string.tab_home)
    val library = stringResource(R.string.tab_library)
    val search = stringResource(R.string.search)
    val settings = stringResource(R.string.presentation_batch_g_topbar_cd_settings)
    val commonNavItems = remember(home, library, search, settings) {
        persistentListOf(
            BottomNavItem(home, R.drawable.rounded_home_24, R.drawable.home_24_rounded_filled, Screen.Home),
            BottomNavItem(library, R.drawable.rounded_library_music_24, R.drawable.round_library_music_24, Screen.Library),
            BottomNavItem(search, R.drawable.rounded_search_24, R.drawable.shell_search_filled, Screen.Search),
            BottomNavItem(settings, R.drawable.rounded_settings_24, R.drawable.shell_settings_filled, Screen.Settings)
        )
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var isSearchBarActive by remember { mutableStateOf(false) }
    val routesWithHiddenNavigationBar = remember {
        setOf(
            Screen.Player.route,
            Screen.Accounts.route,
            Screen.PlaylistDetail.route,
            Screen.DailyMixScreen.route,
            Screen.RecentlyPlayed.route,
            Screen.GenreDetail.route,
            Screen.AlbumDetail.route,
            Screen.ArtistDetail.route,
            Screen.DJSpace.route,
            Screen.NavBarCrRad.route,
            Screen.About.route,
            Screen.Stats.route,
            Screen.EditTransition.route,
            Screen.Experimental.route,
            Screen.ArtistSettings.route,
            Screen.Equalizer.route,
            Screen.SettingsCategory.route,
            Screen.DelimiterConfig.route,
            Screen.PaletteStyle.route,
            Screen.RecentlyPlayed.route,
            Screen.DeviceCapabilities.route,
            Screen.EasterEgg.route,
            Screen.WordDelimiterConfig.route,
            Screen.AudioBookmarks.route,
            Screen.AudioBookmarkFolder.route
        )
    }
    val shouldHideNavigationBar by remember(currentRoute, isSearchBarActive) {
        derivedStateOf {
            if (currentRoute == Screen.Search.route && isSearchBarActive) {
                true
            } else {
                currentRoute?.let { route ->
                    routesWithHiddenNavigationBar.any { hiddenRoute ->
                        if (hiddenRoute.contains("{")) {
                            route.startsWith(hiddenRoute.substringBefore("{"))
                        } else {
                            route == hiddenRoute
                        }
                    }
                } ?: false
            }
        }
    }

    val sheetState by playerViewModel.sheetState.collectAsStateWithLifecycle()
    var playerOverlayMounted by remember { mutableStateOf(false) }
    var previousOverlayRoute by remember { mutableStateOf(currentRoute) }
    LaunchedEffect(currentRoute) {
        if (previousOverlayRoute != currentRoute && playerOverlayMounted) {
            playerViewModel.collapsePlayerSheet()
        }
        previousOverlayRoute = currentRoute
    }
    LaunchedEffect(sheetState, currentRoute) {
        if (currentRoute == Screen.Player.route) {
            playerOverlayMounted = false
        } else if (sheetState == PlayerSheetState.EXPANDED) {
            playerOverlayMounted = true
        } else if (playerOverlayMounted) {
            playerViewModel.awaitPlayerCollapse(threshold = 0.001f, timeoutMillis = 1200L)
            if (playerViewModel.sheetState.value == PlayerSheetState.COLLAPSED) {
                playerOverlayMounted = false
            }
        }
    }

    val navBarStyle by playerViewModel.navBarStyle.collectAsStateWithLifecycle()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val navBarCornerRadiusRaw by playerViewModel.navBarCornerRadius.collectAsStateWithLifecycle()
    val navBarCornerRadius = sanitizeNavBarCornerRadius(navBarCornerRadiusRaw)
    val useSmoothCorners by playerViewModel.useSmoothCorners.collectAsStateWithLifecycle()
    val isMiniPlayerDismissing by playerViewModel.isMiniPlayerDismissing.collectAsStateWithLifecycle()
    val hapticsEnabled by playerViewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val rootView = LocalView.current
    val platformHapticFeedback = LocalHapticFeedback.current
    val appHapticsConfig = remember(hapticsEnabled) {
        AppHapticsConfig(enabled = hapticsEnabled)
    }
    val scopedHapticFeedback = remember(platformHapticFeedback, appHapticsConfig.enabled) {
        if (appHapticsConfig.enabled) platformHapticFeedback else NoOpHapticFeedback
    }

    val systemNavBarInset = sanitizeNavigationBarBottomInset(
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    )

    LaunchedEffect(hapticsEnabled, rootView) {
        rootView.isHapticFeedbackEnabled = hapticsEnabled
        rootView.rootView?.isHapticFeedbackEnabled = hapticsEnabled
    }

    val horizontalPadding = if (navBarStyle == NavBarStyle.DEFAULT) {
        if (systemNavBarInset > 30.dp) 14.dp else systemNavBarInset
    } else {
        0.dp
    }.coerceAtLeast(12.dp)
    val animatedBottomBarPadding by animateDpAsState(
        targetValue = systemNavBarInset + FloatingNavBarBottomMargin,
        animationSpec = tween(400),
        label = "BottomBarPadding"
    )
    val bottomBarPadding = animatedBottomBarPadding
    val navBarHeight = resolveNavBarSurfaceHeight(NavBarStyle.DEFAULT, systemNavBarInset, navBarCompactMode)
    val navBarOccupiedHeight = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode) + FloatingNavBarBottomMargin
    val navBarVisibilityProgressState = animateFloatAsState(
        targetValue = if (shouldHideNavigationBar) 0f else 1f,
        animationSpec = tween(
            durationMillis = 220,
            easing = LinearOutSlowInEasing
        ),
        label = "NavBarVisibilityProgress"
    )
    val navBarVisibilityProgress by navBarVisibilityProgressState
    val hiddenNavMiniPlayerMargin = systemNavBarInset + 12.dp
    val miniPlayerBottomMargin = androidx.compose.ui.unit.lerp(
        hiddenNavMiniPlayerMargin,
        navBarOccupiedHeight.coerceAtLeast(systemNavBarInset),
        navBarVisibilityProgress
    )
    val shouldRenderNavigationBar by remember(shouldHideNavigationBar, navBarVisibilityProgress) {
        derivedStateOf {
            !shouldHideNavigationBar || navBarVisibilityProgress > 0.01f
        }
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(userPreferencesRepository) {
        userPreferencesRepository.clearDeprecatedPlayerSheetPreference()
    }

    CompositionLocalProvider(
        LocalPlayerReducedMotion provides playerReducedMotion(),
        LocalAppHapticsConfig provides appHapticsConfig,
        LocalHapticFeedback provides scopedHapticFeedback
    ) {
        AppSidebarDrawer(
            drawerState = drawerState,
            selectedRoute = currentRoute ?: Screen.Home.route,
            onDestinationSelected = { destination ->
                scope.launch { drawerState.close() }
                when (destination) {
                    DrawerDestination.Home -> navController.navigateSafely(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                    DrawerDestination.Equalizer -> navController.navigateSafely(Screen.Equalizer.route)
                    DrawerDestination.Settings -> navController.navigateSafely(Screen.Settings.route)
                }
            }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val overlayContainerHeight = maxHeight
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (shouldRenderNavigationBar) {
                    val currentSongId by remember {
                        playerViewModel.stablePlayerState
                            .map { it.currentSong?.id }
                            .distinctUntilChanged()
                    }.collectAsStateWithLifecycle(initialValue = null)
                    val showPlayerContentArea = currentSongId != null
                    val navBarElevation = 3.dp

                    val animatedNavBarCornerRadius = animateDpAsState(
                        targetValue = navBarCornerRadius.dp,
                        animationSpec = tween(400),
                        label = "NavBarCornerRadius"
                    )

                    val animatedDefaultTopCornerRadius = animateDpAsState(
                        targetValue = if (showPlayerContentArea && !isMiniPlayerDismissing) 10.dp else navBarCornerRadius.dp,
                        animationSpec = tween(400),
                        label = "NavBarDefaultTopCornerRadius"
                    )

                    var componentHeightPx by remember { mutableStateOf(0) }
                    val density = LocalDensity.current
                    val shadowOverflowPx = remember(navBarElevation, density) {
                        with(density) { (navBarElevation * 8).toPx() }
                    }
                    val bottomBarPaddingPx = remember(bottomBarPadding, density) {
                        with(density) { bottomBarPadding.toPx() }
                    }
                    val navBarElevationPx = remember(navBarElevation, density) {
                        with(density) { navBarElevation.toPx() }
                    }
                    val navBarShapeCache = remember { NavBarShapeCache() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(navBarOccupiedHeight)
                            .clipToBounds()
                    ) {
                        val onSearchIconDoubleTap = remember(playerViewModel) {
                            { playerViewModel.onSearchNavIconDoubleTapped() }
                        }

                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = bottomBarPadding)
                                .onSizeChanged { componentHeightPx = it.height }
                                .graphicsLayer {
                                    val hideFraction = 1f - navBarVisibilityProgressState.value
                                    translationY = (componentHeightPx + shadowOverflowPx + bottomBarPaddingPx) * hideFraction
                                    alpha = 1f
                                }
                                .height(navBarHeight)
                                .padding(horizontal = horizontalPadding)
                                .graphicsLayer {
                                    val topDp = (if (navBarStyle == NavBarStyle.DEFAULT) {
                                        animatedDefaultTopCornerRadius.value
                                    } else {
                                        animatedNavBarCornerRadius.value
                                    }).coerceAtLeast(24.dp)
                                    val bottomDp = animatedNavBarCornerRadius.value.coerceAtLeast(24.dp)
                                    shape = navBarShapeCache.get(this, topDp.toPx(), bottomDp.toPx(), useSmoothCorners)
                                    clip = true
                                    shadowElevation = navBarElevationPx
                                },
                            color = NavigationBarDefaults.containerColor
                        ) {
                            PlayerInternalNavigationBar(
                                navController = navController,
                                navItems = commonNavItems,
                                currentRoute = currentRoute,
                                navBarStyle = navBarStyle,
                                compactMode = navBarCompactMode,
                                bottomBarPadding = bottomBarPadding,
                                onSearchIconDoubleTap = onSearchIconDoubleTap,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
            ) { innerPadding ->
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val containerHeight = this.maxHeight
                    val screenHeightPx = remember(containerHeight, density) {
                        with(density) { containerHeight.toPx() }
                    }

                    val showPlayerContentInitially by remember(playerViewModel) {
                        playerViewModel.stablePlayerState
                            .map { it.currentSong?.id != null }
                            .distinctUntilChanged()
                    }.collectAsStateWithLifecycle(initialValue = playerViewModel.stablePlayerState.value.currentSong != null)
                    val routesWithHiddenMiniPlayer = remember { setOf(Screen.NavBarCrRad.route) }
                    val shouldHideMiniPlayer by remember(currentRoute) {
                        derivedStateOf { currentRoute in routesWithHiddenMiniPlayer }
                    }

                    val miniPlayerH = with(density) { MiniPlayerHeight.toPx() }
                    val totalSheetHeightWhenContentCollapsedPx = if (showPlayerContentInitially && !shouldHideMiniPlayer) miniPlayerH else 0f

                    val spacerPx = with(density) { MiniPlayerBottomSpacer.toPx() }
                    val bottomMarginPx = with(density) { miniPlayerBottomMargin.toPx() }
                    val sheetCollapsedTargetY = calculatePlayerSheetCollapsedTargetY(
                        containerHeightPx = screenHeightPx,
                        collapsedContentHeightPx = totalSheetHeightWhenContentCollapsedPx,
                        bottomMarginPx = bottomMarginPx,
                        bottomSpacerPx = spacerPx
                    )

                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        AppNavigation(
                            playerViewModel = playerViewModel,
                            navController = navController,
                            paddingValues = innerPadding,
                            userPreferencesRepository = userPreferencesRepository,
                            onSearchBarActiveChange = { isSearchBarActive = it },
                            onOpenSidebar = { scope.launch { drawerState.open() } },
                            playerContent = {
                                LaunchedEffect(Unit) {
                                    playerViewModel.expandPlayerSheet()
                                    playerViewModel.sheetState.first { it == PlayerSheetState.COLLAPSED }
                                    playerViewModel.awaitPlayerCollapse()
                                    if (navController.currentDestination?.route == Screen.Player.route) {
                                        navController.popBackStack()
                                    }
                                }
                                LaunchedEffect(showPlayerContentInitially) {
                                    if (!showPlayerContentInitially && navController.currentDestination?.route == Screen.Player.route) {
                                        navController.popBackStack()
                                    }
                                }
                                DisposableEffect(Unit) {
                                    onDispose { playerViewModel.collapsePlayerSheet() }
                                }
                                UnifiedPlayerSheetV2(
                                    playerViewModel = playerViewModel,
                                    sheetCollapsedTargetY = sheetCollapsedTargetY,
                                    collapsedStateHorizontalPadding = horizontalPadding,
                                    containerHeight = containerHeight,
                                    navController = navController,
                                    isNavBarHidden = true
                                )
                            }
                        )
                    }

                    ShellMiniPlayer(
                        playerViewModel = playerViewModel,
                        visible = !shouldHideMiniPlayer && currentRoute != Screen.Player.route,
                        onExpand = { playerViewModel.expandPlayerSheet() },
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .padding(start = horizontalPadding.coerceAtLeast(8.dp), end = horizontalPadding.coerceAtLeast(8.dp),
                                bottom = miniPlayerBottomMargin + MiniPlayerBottomSpacer)
                    )

                    val dismissUndoBarSlice by remember {
                        playerViewModel.playerUiState
                            .map { state ->
                                DismissUndoBarSlice(
                                    isVisible = state.showDismissUndoBar,
                                    durationMillis = state.undoBarVisibleDuration
                                )
                            }
                            .distinctUntilChanged()
                    }.collectAsStateWithLifecycle(initialValue = DismissUndoBarSlice())
                    val onUndoDismissPlaylist = remember(playerViewModel) {
                        { playerViewModel.undoDismissPlaylist() }
                    }
                    val onCloseDismissUndoBar = remember(playerViewModel) {
                        { playerViewModel.hideDismissUndoBar() }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = dismissUndoBarSlice.isVisible,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = innerPadding.calculateBottomPadding() + MiniPlayerBottomSpacer)
                            .padding(horizontal = horizontalPadding)
                    ) {
                        DismissUndoBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(MiniPlayerHeight)
                                .padding(horizontal = 14.dp),
                            onUndo = onUndoDismissPlaylist,
                            onClose = onCloseDismissUndoBar,
                            durationMillis = dismissUndoBarSlice.durationMillis
                        )
                    }
                }
            }
        if (playerOverlayMounted && currentRoute != Screen.Player.route) {
            val overlayDensity = LocalDensity.current
            val overlayCollapsedY = with(overlayDensity) {
                calculatePlayerSheetCollapsedTargetY(
                    containerHeightPx = overlayContainerHeight.toPx(),
                    collapsedContentHeightPx = MiniPlayerHeight.toPx(),
                    bottomMarginPx = miniPlayerBottomMargin.toPx(),
                    bottomSpacerPx = MiniPlayerBottomSpacer.toPx()
                )
            }
            UnifiedPlayerSheetV2(
                playerViewModel = playerViewModel,
                sheetCollapsedTargetY = overlayCollapsedY,
                collapsedStateHorizontalPadding = horizontalPadding,
                containerHeight = overlayContainerHeight,
                navController = navController,
                isNavBarHidden = shouldHideNavigationBar
            )
        }
        }
        }
    }
}

/**
 * Returns a cached Shape instance for a quantized (top, bottom) radius pair.
 * Because the instance identity is stable while the radii don't move past a
 * sub-pixel threshold, the graphics layer reuses its cached Outline between
 * frames and only re-clips when the radius actually changes.
 */
private class NavBarShapeCache {
    private var lastTopPx: Float = Float.NaN
    private var lastBottomPx: Float = Float.NaN
    private var lastSmooth: Boolean = true
    private var cached: androidx.compose.ui.graphics.Shape = RectangleShape

    fun get(
        density: androidx.compose.ui.unit.Density,
        topPx: Float,
        bottomPx: Float,
        smooth: Boolean
    ): androidx.compose.ui.graphics.Shape {
        if (smooth == lastSmooth &&
            !lastTopPx.isNaN() &&
            kotlin.math.abs(topPx - lastTopPx) < 0.5f &&
            kotlin.math.abs(bottomPx - lastBottomPx) < 0.5f
        ) {
            return cached
        }
        lastTopPx = topPx
        lastBottomPx = bottomPx
        lastSmooth = smooth
        cached = with(density) {
            DynamicSmoothCornerShape(
                useSmoothCorners = smooth,
                topRadius = topPx.toDp(),
                bottomRadius = bottomPx.toDp()
            )
        }
        return cached
    }
}

/**
 * Fixed-radius corner shape. Swaps AbsoluteSmoothCornerShape for a plain
 * RoundedCornerShape when smooth corners are disabled in settings. The radius
 * values are identical in both branches, so the animated radius behavior is
 * unchanged regardless of which delegate is active. The resulting Outline is
 * cached per (size, layoutDirection) so repeated draws are cheap.
 */
private class DynamicSmoothCornerShape(
    private val useSmoothCorners: Boolean,
    private val topRadius: androidx.compose.ui.unit.Dp,
    private val bottomRadius: androidx.compose.ui.unit.Dp
) : androidx.compose.ui.graphics.Shape {

    private var cachedSize: androidx.compose.ui.geometry.Size =
        androidx.compose.ui.geometry.Size.Unspecified
    private var cachedLayoutDirection: androidx.compose.ui.unit.LayoutDirection? = null
    private var cachedOutline: androidx.compose.ui.graphics.Outline? = null

    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        cachedOutline?.let {
            if (cachedSize == size && cachedLayoutDirection == layoutDirection) return it
        }

        val delegate: androidx.compose.ui.graphics.Shape = if (useSmoothCorners) {
            AbsoluteSmoothCornerShape(
                cornerRadiusTL = topRadius,
                smoothnessAsPercentTL = 60,
                cornerRadiusTR = topRadius,
                smoothnessAsPercentTR = 60,
                cornerRadiusBL = bottomRadius,
                smoothnessAsPercentBL = 60,
                cornerRadiusBR = bottomRadius,
                smoothnessAsPercentBR = 60
            )
        } else {
            RoundedCornerShape(
                topStart = topRadius,
                topEnd = topRadius,
                bottomEnd = bottomRadius,
                bottomStart = bottomRadius
            )
        }

        return delegate.createOutline(size, layoutDirection, density).also {
            cachedSize = size
            cachedLayoutDirection = layoutDirection
            cachedOutline = it
        }
    }
}
