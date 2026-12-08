package com.unshoo.pixelmusic.presentation.screens

import com.unshoo.pixelmusic.presentation.navigation.navigateSafely
import com.unshoo.pixelmusic.presentation.navigation.navigateToTopLevelSafely

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.foundation.layout.*
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.presentation.components.*
import android.content.Intent
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.BetaInfoBottomSheet
import com.unshoo.pixelmusic.presentation.jellyfin.dashboard.JellyfinDashboardViewModel
import com.unshoo.pixelmusic.presentation.navidrome.dashboard.NavidromeDashboardViewModel
import com.unshoo.pixelmusic.presentation.components.HomeOptionsBottomSheet
import com.unshoo.pixelmusic.presentation.components.MiniPlayerHeight
import com.unshoo.pixelmusic.presentation.components.RecentlyPlayedSection
import com.unshoo.pixelmusic.presentation.components.RecentlyPlayedSectionMinSongsToShow
import com.unshoo.pixelmusic.presentation.components.SmartImage
import com.unshoo.pixelmusic.presentation.components.StatsOverviewCard
import com.unshoo.pixelmusic.presentation.components.resolveMainScreenBottomGradientHeight
import com.unshoo.pixelmusic.presentation.model.collectRecentlyPlayedSongIds
import com.unshoo.pixelmusic.presentation.model.mapRecentlyPlayedSongs
import com.unshoo.pixelmusic.presentation.components.subcomps.PlayingEqIcon
import com.unshoo.pixelmusic.presentation.navigation.Screen
import com.unshoo.pixelmusic.presentation.components.StreamingProviderSheet
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import com.unshoo.pixelmusic.presentation.viewmodel.SettingsViewModel
import com.unshoo.pixelmusic.presentation.viewmodel.StatsViewModel
import com.unshoo.pixelmusic.ui.theme.ExpTitleTypography
import com.unshoo.pixelmusic.ui.theme.LocalPixelPlayerDarkTheme
import com.unshoo.pixelmusic.ui.theme.PixelPlayerStatusBarStyle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import com.unshoo.pixelmusic.ui.theme.ShapeCache
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape
import androidx.compose.ui.res.stringResource
import com.unshoo.pixelmusic.presentation.components.rememberModalSheetState

private const val HomeLoadingPlaceholderMinDurationMillis = 1200L

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    paddingValuesParent: PaddingValues,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    navidromeViewModel: NavidromeDashboardViewModel = hiltViewModel(),
    jellyfinViewModel: JellyfinDashboardViewModel = hiltViewModel(),
    onOpenSidebar: () -> Unit
) {
    val announcementView = androidx.compose.ui.platform.LocalView.current
    val refreshingMix = stringResource(R.string.refreshing_daily_mix)
    val context = LocalContext.current
    val isBenchmarkMode = remember {
        (context as? android.app.Activity)?.intent?.getBooleanExtra("is_benchmark", false) ?: false
    }
    val statsViewModel: StatsViewModel = hiltViewModel()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val dailyMixSongs by playerViewModel.dailyMixSongs.collectAsStateWithLifecycle()
    val curatedYourMixSongs by playerViewModel.yourMixSongs.collectAsStateWithLifecycle()
    val homeMixPreviewSongs by playerViewModel.homeMixPreviewSongs.collectAsStateWithLifecycle()
    val playbackHistory by playerViewModel.playbackHistory.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val usesFallbackHomeMix = remember(curatedYourMixSongs, dailyMixSongs) {
        curatedYourMixSongs.isEmpty() && dailyMixSongs.isEmpty()
    }
    val yourMixSongs = remember(curatedYourMixSongs, dailyMixSongs, homeMixPreviewSongs) {
        when {
            curatedYourMixSongs.isNotEmpty() -> curatedYourMixSongs
            dailyMixSongs.isNotEmpty() -> dailyMixSongs
            else -> homeMixPreviewSongs
        }
    }
    var homePlaceholderRefreshGeneration by rememberSaveable { mutableIntStateOf(0) }
    var hasHomeLoadingMinimumElapsed by rememberSaveable(homePlaceholderRefreshGeneration) {
        mutableStateOf(false)
    }

    LaunchedEffect(homePlaceholderRefreshGeneration, yourMixSongs.isEmpty()) {
        if (yourMixSongs.isEmpty()) {
            hasHomeLoadingMinimumElapsed = false
            delay(HomeLoadingPlaceholderMinDurationMillis)
            hasHomeLoadingMinimumElapsed = true
        } else {
            hasHomeLoadingMinimumElapsed = true
        }
    }

    val shouldShowYourMixLoadingPlaceholder = yourMixSongs.isEmpty() && !hasHomeLoadingMinimumElapsed
    val recentSongIds = remember(playbackHistory) {
        collectRecentlyPlayedSongIds(
            playbackHistory = playbackHistory,
            maxItems = 64
        )
    }
    val recentlyPlayedSourceSongsInitialValue = remember(recentSongIds) {
        if (recentSongIds.isEmpty()) persistentListOf<Song>() else null
    }
    val recentlyPlayedSourceSongs by remember(recentSongIds, playerViewModel) {
        playerViewModel.observeSongs(recentSongIds)
            .map<List<Song>, List<Song>?> { it }
    }.collectAsStateWithLifecycle(initialValue = recentlyPlayedSourceSongsInitialValue)
    val latestRecentlyPlayedSongs = remember(playbackHistory, recentlyPlayedSourceSongs) {
        val sourceSongs = recentlyPlayedSourceSongs ?: return@remember emptyList()
        mapRecentlyPlayedSongs(
            playbackHistory = playbackHistory,
            songs = sourceSongs,
            maxItems = 64
        )
    }
    var recentlyPlayedSongs by rememberSaveable { mutableStateOf(latestRecentlyPlayedSongs) }
    val latestRecentlyPlayedSongsState = rememberUpdatedState(latestRecentlyPlayedSongs)

    LaunchedEffect(latestRecentlyPlayedSongs, lifecycleOwner) {
        val isHomeVisible = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (recentlyPlayedSongs.isEmpty() || !isHomeVisible) {
            recentlyPlayedSongs = latestRecentlyPlayedSongs
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                recentlyPlayedSongs = latestRecentlyPlayedSongsState.value
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val recentlyPlayedQueue = remember(recentlyPlayedSongs) {
        recentlyPlayedSongs.map { it.song }.toImmutableList()
    }

    ReportDrawnWhen {
        yourMixSongs.isNotEmpty() || hasHomeLoadingMinimumElapsed || isBenchmarkMode
    }

    val yourMixSong: String = "Today's Mix for you"

    val currentSong by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.currentSong }
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isShuffleEnabled by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState
            .map { it.isShuffleEnabled }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val bottomPadding = if (currentSong != null) MiniPlayerHeight else 0.dp
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val bottomGradientHeight = resolveMainScreenBottomGradientHeight(navBarCompactMode)

    var showOptionsBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalSheetState()
    val scope = rememberCoroutineScope()
    LocalContext.current

    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val favorites by remember(favoriteIds) { playerViewModel.observeSongs(favoriteIds.take(12)) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val navLogged by navidromeViewModel.isLoggedIn.collectAsStateWithLifecycle()
    val jellyLogged by jellyfinViewModel.isLoggedIn.collectAsStateWithLifecycle()
    fun serverLabel(name: String, sync: Long) = if (sync > 0) "$name · ${android.text.format.DateUtils.getRelativeTimeSpanString(sync)}" else name
    fun openLibrary(tab: String) {
        if (navController.navigateToTopLevelSafely(Screen.Library.route)) navController.currentBackStackEntry?.savedStateHandle?.set("openLibraryTab", tab)
    }
    val homeStatsOverview by statsViewModel.homeOverview.collectAsStateWithLifecycle()
    var homeSearchQuery by rememberSaveable { mutableStateOf("") }
    var isHomeSearchFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val searchDensity = LocalDensity.current
    val keyboardInsets = WindowInsets.ime
    LaunchedEffect(focusManager, keyboardInsets, searchDensity) {
        var keyboardWasVisible = false
        snapshotFlow { isHomeSearchFocused to (keyboardInsets.getBottom(searchDensity) > 0) }
            .collect { (focused, keyboardVisible) ->
                if (!focused) {
                    keyboardWasVisible = false
                } else if (keyboardVisible) {
                    keyboardWasVisible = true
                } else if (keyboardWasVisible) {
                    keyboardWasVisible = false
                    focusManager.clearFocus()
                }
            }
    }
    val homeSearchResults by produceState<List<Song>?>(initialValue = null, homeSearchQuery, playerViewModel) {
        value = null
        if (homeSearchQuery.isNotBlank()) {
            playerViewModel.searchSongs(homeSearchQuery.trim())
                .catch { value = emptyList() }
                .collect { value = it }
        }
    }

    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    var savedScrollIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedScrollOffset by rememberSaveable { mutableIntStateOf(0) }
    var needsScrollRestore by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, listState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                savedScrollIndex = listState.firstVisibleItemIndex
                savedScrollOffset = listState.firstVisibleItemScrollOffset
                needsScrollRestore = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        needsScrollRestore,
        yourMixSongs.isNotEmpty(),
        dailyMixSongs.isNotEmpty(),
        recentlyPlayedSongs.size,
        homeStatsOverview
    ) {
        if (!needsScrollRestore) return@LaunchedEffect
        val totalItems = listState.layoutInfo.totalItemsCount
        if (totalItems == 0) return@LaunchedEffect
        val targetIndex = savedScrollIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
        listState.scrollToItem(targetIndex, savedScrollOffset)
        needsScrollRestore = false
    }


    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            0.32f to MaterialTheme.colorScheme.background,
                            1f to MaterialTheme.colorScheme.background
                        )
                    ),
                contentPadding = PaddingValues(
                    start = EditorialSpacing.screen, end = EditorialSpacing.screen,
                    top = innerPadding.calculateTopPadding() + EditorialSpacing.large,
                    bottom = paddingValuesParent.calculateBottomPadding()
                            + EditorialSpacing.section + bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(EditorialSpacing.large)
            ) {
                item("search") {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.pixelmusic_mark),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Music", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                            context.startActivity(intent)
                        }) {
                            Icon(painterResource(R.drawable.rounded_notifications_active_24), contentDescription = "Notification settings")
                        }
                        IconButton(onClick = { navController.navigateSafely(Screen.DailyMixScreen.route) }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Daily Mix")
                        }
                        IconButton(onClick = { navController.navigateSafely(Screen.Accounts.route) }) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = stringResource(R.string.settings_accounts_row_title))
                        }
                    }
                    Spacer(Modifier.height(EditorialSpacing.medium))
                    TextField(
                        value = homeSearchQuery,
                        onValueChange = { homeSearchQuery = it },
                        modifier = Modifier.fillMaxWidth()
                            .onFocusChanged { isHomeSearchFocused = it.isFocused },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.presentation_batch_b_search_songs_label)) },
                        leadingIcon = { Icon(painterResource(R.drawable.rounded_search_24), contentDescription = null) },
                        trailingIcon = {
                            if (homeSearchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    homeSearchQuery = ""
                                    focusManager.clearFocus()
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search_query))
                                }
                            }
                        },
                        shape = RoundedCornerShape(28.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    if (homeSearchQuery.isBlank()) {
                        Spacer(Modifier.height(EditorialSpacing.large))
                        val quickSongs = (recentlyPlayedQueue + yourMixSongs).distinctBy { it.id }.take(6)
                        if (quickSongs.isNotEmpty()) {
                            BoxWithConstraints {
                                val tileSize = (maxWidth - EditorialSpacing.small * 2) / 3
                                Row(horizontalArrangement = Arrangement.spacedBy(EditorialSpacing.small)) {
                                    quickSongs.chunked(2).forEach { column ->
                                        Column(verticalArrangement = Arrangement.spacedBy(EditorialSpacing.small)) {
                                            column.forEach { song ->
                                                Box(
                                                    Modifier.size(tileSize)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            playerViewModel.playSongs(quickSongs, song, "Recently played")
                                                        }
                                                ) {
                                                    EditorialAlbumArt(
                                                        song.albumArtUriString, song.title,
                                                        Modifier.fillMaxSize(), shape = RoundedCornerShape(8.dp),
                                                        placeholderIcon = R.drawable.ic_missing_artwork
                                                    )
                                                    EditorialGradientScrim(
                                                        Modifier.fillMaxSize(),
                                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                                    )
                                                    Text(
                                                        song.title,
                                                        modifier = Modifier.align(Alignment.BottomStart)
                                                            .padding(horizontal = EditorialSpacing.small, vertical = 6.dp),
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (homeSearchQuery.isNotBlank()) {
                    val songs = homeSearchResults
                    if (songs != null && songs.isEmpty()) {
                        item("search-empty") {
                            Text(stringResource(R.string.search_no_results_for_query, homeSearchQuery))
                        }
                    } else if (songs != null) {
                        items(songs, key = { "search-" + it.id }) { song ->
                            EditorialMediaRow(
                                song.albumArtUriString, song.title, song.displayArtist,
                                {
                                    if (songs.size == 1) {
                                        playerViewModel.showAndPlaySongFromLibrary(song)
                                    } else {
                                        playerViewModel.playSongs(songs, song, "Search")
                                    }
                                },
                                isPlaying = currentSong?.id == song.id
                            )
                        }
                    }
                } else {
                if (dailyMixSongs.isNotEmpty()) {
                    item("daily-mixes") {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Song mixes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = { playerViewModel.playSongs(dailyMixSongs, dailyMixSongs.first(), "Daily Mix") },
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) { Text("Play all", style = MaterialTheme.typography.labelMedium) }
                            }
                            BoxWithConstraints {
                                val pageWidth = maxWidth
                                LazyRow(
                                    modifier = Modifier.layout { measurable, constraints ->
                                        val inset = EditorialSpacing.screen.roundToPx()
                                        val fullWidth = constraints.maxWidth + inset * 2
                                        val placeable = measurable.measure(constraints.copy(minWidth = fullWidth, maxWidth = fullWidth))
                                        layout(constraints.maxWidth, placeable.height) {
                                            placeable.placeRelative(-inset, 0)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(dailyMixSongs.chunked(4)) { page ->
                                        Column(Modifier.width(pageWidth)) {
                                            page.forEach { song ->
                                                val isCurrentSong = currentSong?.id == song.id
                                                Row(
                                                    Modifier.fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isCurrentSong) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f) else Color.Transparent)
                                                        .clickable { playerViewModel.playSongs(dailyMixSongs, song, "Daily Mix") }
                                                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                                                        .heightIn(min = 56.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(4.dp))) {
                                                            EditorialAlbumArt(
                                                                song.albumArtUriString, song.title,
                                                                Modifier.fillMaxSize(), shape = RoundedCornerShape(4.dp),
                                                                placeholderIcon = R.drawable.ic_missing_artwork
                                                            )
                                                            if (isCurrentSong && isPlaying) {
                                                                Box(
                                                                    Modifier.align(Alignment.BottomEnd).padding(5.dp)
                                                                ) {
                                                                    PlayingEqIcon(Modifier.size(width = 14.dp, height = 12.dp), color = Color.White)
                                                                }
                                                            }
                                                        }
                                                        Spacer(Modifier.width(16.dp))
                                                        Column(Modifier.weight(1f)) {
                                                            Text(song.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text(song.displayArtist, style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                    var menu by remember(song.id) { mutableStateOf(false) }
                                                    Box {
                                                        IconButton(onClick = { menu = true }) {
                                                            Icon(Icons.Default.MoreVert, stringResource(R.string.cd_player_more_options))
                                                        }
                                                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                                            DropdownMenuItem(text = { Text("Open album") }, onClick = { menu = false; navController.navigateSafely(Screen.AlbumDetail.createRoute(song.albumId)) })
                                                            DropdownMenuItem(text = { Text("Open artist") }, onClick = { menu = false; navController.navigateSafely(Screen.ArtistDetail.createRoute(song.artistId)) })
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (yourMixSongs.isNotEmpty() || dailyMixSongs.isNotEmpty()) item("mix_preview") {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().clickable { expanded = !expanded }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .heightIn(min = 40.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Mix preview", style = MaterialTheme.typography.titleSmall)
                                Text(if (yourMixSongs.isNotEmpty() && dailyMixSongs.isNotEmpty()) "Your mix and daily mix"
                                    else if (yourMixSongs.isNotEmpty()) "Your mix" else "Daily mix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(if (expanded) "Hide" else "Show", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        if (expanded) {
                            if (yourMixSongs.isNotEmpty()) {
                                Text("Your mix", modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(yourMixSongs.take(6), key = { it.id }) { song ->
                                        Column(Modifier.width(88.dp).clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (usesFallbackHomeMix) {
                                                    playerViewModel.showAndPlaySongFromLibrary(song, queueName = "Your Mix")
                                                } else {
                                                    playerViewModel.showAndPlaySong(song, yourMixSongs, "Your Mix")
                                                }
                                            }) {
                                            EditorialAlbumArt(song.albumArtUriString, song.title,
                                                Modifier.fillMaxWidth().aspectRatio(1f), shape = RoundedCornerShape(8.dp),
                                                placeholderIcon = R.drawable.ic_missing_artwork)
                                            Text(song.title, modifier = Modifier.padding(top = 6.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            if (dailyMixSongs.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Daily mix", style = MaterialTheme.typography.titleSmall)
                                        Text("Based on your listening history", style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { navController.navigateSafely(Screen.DailyMixScreen.route) }) {
                                        Text("See all")
                                    }
                                }
                                dailyMixSongs.take(4).forEach { song ->
                                    var menu by remember(song.id) { mutableStateOf(false) }
                                    val isCurrent = currentSong?.id == song.id
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isCurrent) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent)
                                        .clickable { playerViewModel.playSongs(dailyMixSongs, song, "Daily Mix") }
                                        .padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(44.dp)) {
                                            EditorialAlbumArt(song.albumArtUriString, song.title, Modifier.fillMaxSize(),
                                                shape = RoundedCornerShape(6.dp), placeholderIcon = R.drawable.ic_missing_artwork)
                                            if (isCurrent && isPlaying) {
                                                PlayingEqIcon(Modifier.align(Alignment.BottomEnd).padding(4.dp)
                                                    .size(width = 12.dp, height = 10.dp), color = Color.White)
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                            Text(song.title, style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(song.displayArtist, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Box {
                                            IconButton(onClick = { menu = true }) {
                                                Icon(Icons.Default.MoreVert, stringResource(R.string.cd_player_more_options))
                                            }
                                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                                DropdownMenuItem(text = { Text("Open album") }, onClick = { menu = false; navController.navigateSafely(Screen.AlbumDetail.createRoute(song.albumId)) })
                                                DropdownMenuItem(text = { Text("Open artist") }, onClick = { menu = false; navController.navigateSafely(Screen.ArtistDetail.createRoute(song.artistId)) })
                                                song.genre?.let { genre ->
                                                    DropdownMenuItem(text = { Text("Open genre") }, onClick = {
                                                        menu = false
                                                        navController.navigateSafely(Screen.GenreDetail.createRoute(java.net.URLEncoder.encode(genre, "UTF-8")))
                                                    })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
                item("recently-played") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Recently played", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { navController.navigateSafely(Screen.RecentlyPlayed.route) }) {
                                Text("See all")
                            }
                        }
                        if (recentlyPlayedQueue.isEmpty()) {
                            Text("Your recently played songs will appear here.",
                                modifier = Modifier.padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Column(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(vertical = 4.dp)
                            ) {
                                recentlyPlayedQueue.take(5).forEach { song ->
                                    val isCurrent = currentSong?.id == song.id
                                    var menu by remember(song.id) { mutableStateOf(false) }
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isCurrent) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                                .clickable { playerViewModel.playSongs(recentlyPlayedQueue, song, "Recently Played") }
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(Modifier.size(52.dp)) {
                                                EditorialAlbumArt(song.albumArtUriString, song.title, Modifier.fillMaxSize(),
                                                    shape = RoundedCornerShape(6.dp), placeholderIcon = R.drawable.ic_missing_artwork)
                                                if (isCurrent && isPlaying) {
                                                    PlayingEqIcon(Modifier.align(Alignment.BottomEnd).padding(4.dp)
                                                        .size(width = 14.dp, height = 12.dp), color = Color.White)
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(song.title, style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Spacer(Modifier.height(2.dp))
                                                Text(song.displayArtist, style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (song.duration > 0) {
                                                Spacer(Modifier.width(8.dp))
                                                Text(android.text.format.DateUtils.formatElapsedTime(song.duration / 1000),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Box {
                                            IconButton(onClick = { menu = true }) {
                                                Icon(Icons.Default.MoreVert, stringResource(R.string.cd_player_more_options))
                                            }
                                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                                DropdownMenuItem(text = { Text("Open album") }, onClick = { menu = false; navController.navigateSafely(Screen.AlbumDetail.createRoute(song.albumId)) })
                                                DropdownMenuItem(text = { Text("Open artist") }, onClick = { menu = false; navController.navigateSafely(Screen.ArtistDetail.createRoute(song.artistId)) })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item("favorites") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Favorites", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { openLibrary("LIKED") }) { Text("See all") }
                        }
                        if (favorites.isEmpty()) {
                            Text("Songs you favorite will appear here.",
                                modifier = Modifier.padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(favorites, key = { it.id }) { song ->
                                    Column(
                                        Modifier.width(136.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .clickable { playerViewModel.showAndPlaySongFromLibrary(song) }
                                            .padding(8.dp)
                                    ) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                            EditorialAlbumArt(song.albumArtUriString, song.title, Modifier.fillMaxSize(),
                                                shape = RoundedCornerShape(8.dp), placeholderIcon = R.drawable.ic_missing_artwork)
                                            if (currentSong?.id == song.id && isPlaying) {
                                                PlayingEqIcon(Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                                    .size(width = 14.dp, height = 12.dp), color = Color.White)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(song.title, style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(2.dp))
                                        Text(song.displayArtist, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                if (navLogged || jellyLogged) item("servers") {
                    EditorialSectionHeader("Your servers")
                    if (navLogged) AssistChip(onClick = { navController.navigateSafely(Screen.NavidromeDashboard.route) },
                        label = { Text(serverLabel("Navidrome", navidromeViewModel.lastSyncTime)) })
                    if (jellyLogged) AssistChip(onClick = { navController.navigateSafely(Screen.JellyfinDashboard.route) },
                        label = { Text("Jellyfin") })
                }
                if (homeStatsOverview != null) {
                    item(
                        key = "listening_stats_preview",
                        contentType = "listening_stats_preview"
                    ) {
                        StatsOverviewCard(
                            summary = homeStatsOverview,
                            onClick = { navController.navigateSafely(Screen.Stats.route) }
                        )
                    }
                }
                }
            }
        }
        HomeStatusBarScrim(Modifier.align(Alignment.TopCenter))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(bottomGradientHeight)
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.2f to Color.Transparent,
                            0.8f to MaterialTheme.colorScheme.surfaceContainerLowest,
                            1.0f to MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    )
                )
        ) {

        }
    }
    if (showOptionsBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsBottomSheet = false },
            sheetState = sheetState
        ) {
            HomeOptionsBottomSheet(
                onNavigateToMashup = {
                    scope.launch {
                        sheetState.hide()
                    }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            showOptionsBottomSheet = false
                            navController.navigateSafely(Screen.DJSpace.route)
                        }
                    }
                }
            )
        }
    }

}

@Composable
private fun HomeStatusBarScrim(modifier: Modifier = Modifier) {
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val darkTheme = LocalPixelPlayerDarkTheme.current
    val tint = if (darkTheme) Color.Black else Color.White
    PixelPlayerStatusBarStyle(color = tint, useDarkIcons = !darkTheme)
    if (statusInset > 0.dp) {
        val fadeHeight = statusInset + 46.dp
        Box(
            modifier.fillMaxWidth().height(fadeHeight).background(
                Brush.verticalGradient(
                    0f to tint.copy(alpha = .92f),
                    (statusInset / fadeHeight) to tint.copy(alpha = .54f),
                    1f to tint.copy(alpha = 0f),
                ),
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun YourMixLoadingPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(128.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun YourMixEmptyPlaceholder(
    onRefresh: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 256.dp)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(76.dp),
                shape = ShapeCache.expressiveHero,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_empty_placeholder_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.home_empty_placeholder_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FilledTonalButton(
                onClick = onRefresh,
                shape = AbsoluteSmoothCornerShape(
                    cornerRadiusTL = 22.dp,
                    smoothnessAsPercentTR = 60,
                    cornerRadiusBR = 22.dp,
                    smoothnessAsPercentTL = 60,
                    cornerRadiusBL = 22.dp,
                    smoothnessAsPercentBR = 60,
                    cornerRadiusTR = 22.dp,
                    smoothnessAsPercentBL = 60,
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.home_empty_placeholder_refresh))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YourMixHeader(
    song: String,
    isShuffleEnabled: Boolean = false,
    onPlayShuffled: () -> Unit
) {
    val buttonCorners = 68.dp
    val colors = MaterialTheme.colorScheme

    val titleStyle = rememberYourMixTitleStyle()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 48.dp, start = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.home_your_mix_title),
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
            )

            Text(
                text = song,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        LargeExtendedFloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp),
            onClick = onPlayShuffled,
            containerColor = if (isShuffleEnabled) colors.primary else colors.tertiaryContainer,
            contentColor = if (isShuffleEnabled) colors.onPrimary else colors.onTertiaryContainer,
            shape = AbsoluteSmoothCornerShape(
                cornerRadiusTL = buttonCorners,
                smoothnessAsPercentTR = 60,
                cornerRadiusBR = buttonCorners,
                smoothnessAsPercentTL = 60,
                cornerRadiusBL = buttonCorners,
                smoothnessAsPercentBR = 60,
                cornerRadiusTR = buttonCorners,
                smoothnessAsPercentBL = 60,
            )
        ) {
            Icon(
                painter = painterResource(R.drawable.rounded_shuffle_24),
                contentDescription = stringResource(R.string.cd_shuffle_play),
                modifier = Modifier.size(36.dp)
            )
        }
    }
}


@Composable
fun SongListItemFavs(
    modifier: Modifier = Modifier,
    cardCorners: Dp = 12.dp,
    title: String,
    artist: String,
    albumArtUrl: String?,
    isPlaying: Boolean,
    isCurrentSong: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isCurrentSong) colors.primaryContainer.copy(alpha = 0.46f) else colors.surfaceContainer
    val contentColor = if (isCurrentSong) colors.primary else colors.onSurface

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(cardCorners),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(0.9f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmartImage(
                    model = albumArtUrl,
                    contentDescription = stringResource(R.string.cd_album_art_for_title, title),
                    contentScale = ContentScale.Crop,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isCurrentSong) FontWeight.Bold else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist, style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.7f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            if (isCurrentSong) {
                PlayingEqIcon(
                    modifier = Modifier
                        .weight(0.1f)
                        .padding(start = 8.dp)
                        .size(width = 18.dp, height = 16.dp),
                    color = colors.primary,
                    isPlaying = isPlaying
                )
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun SongListItemFavsWrapper(
    song: Song,
    playerViewModel: PlayerViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stablePlayerState by playerViewModel.stablePlayerState.collectAsStateWithLifecycle()

    val isThisSongPlaying = remember(song.id, stablePlayerState.currentSong?.id, stablePlayerState.isPlaying) {
        song.id == stablePlayerState.currentSong?.id
    }

    SongListItemFavs(
        modifier = modifier,
        cardCorners = 0.dp,
        title = song.title,
        artist = song.displayArtist,
        albumArtUrl = song.albumArtUriString,
        isPlaying = stablePlayerState.isPlaying,
        isCurrentSong = song.id == stablePlayerState.currentSong?.id,
        onClick = onClick
    )
}


@OptIn(ExperimentalTextApi::class)
@Composable
private fun rememberYourMixTitleStyle(): TextStyle {
    return remember {
        TextStyle(
            fontFamily = com.unshoo.pixelmusic.ui.theme.ManropeFamily,
            fontWeight = FontWeight(760),
            fontSize = 64.sp,
            lineHeight = 62.sp
        )
    }
}

