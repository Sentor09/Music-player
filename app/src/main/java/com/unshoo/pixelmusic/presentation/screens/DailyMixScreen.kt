package com.unshoo.pixelmusic.presentation.screens

import com.unshoo.pixelmusic.presentation.navigation.navigateSafely

import com.unshoo.pixelmusic.presentation.components.EditorialGradientScrim
import com.unshoo.pixelmusic.presentation.components.EditorialEmptyState
import com.unshoo.pixelmusic.presentation.components.EditorialLoadingShimmer
import com.unshoo.pixelmusic.ui.theme.EditorialColors
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.ui.theme.LocalPixelPlayerDarkTheme
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.unshoo.pixelmusic.utils.traceSection
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.MiniPlayerHeight
import com.unshoo.pixelmusic.presentation.components.subcomps.PlayingEqIcon
import com.unshoo.pixelmusic.presentation.components.PlaylistBottomSheet
import com.unshoo.pixelmusic.presentation.components.SmartImage
import com.unshoo.pixelmusic.presentation.components.SongInfoBottomSheet
import com.unshoo.pixelmusic.presentation.components.threeShapeSwitch
import com.unshoo.pixelmusic.presentation.components.resolveNavBarOccupiedHeight
import com.unshoo.pixelmusic.presentation.navigation.Screen
import com.unshoo.pixelmusic.presentation.navigation.LocalPlayerReducedMotion
import com.unshoo.pixelmusic.presentation.viewmodel.MainViewModel
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import com.unshoo.pixelmusic.presentation.viewmodel.PlaylistViewModel
import com.unshoo.pixelmusic.utils.formatDuration
import com.unshoo.pixelmusic.utils.shapes.RoundedStarShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.unshoo.pixelmusic.presentation.components.subcomps.EnhancedSongListItem
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.persistentListOf

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DailyMixScreen(
    mainViewModel: MainViewModel = hiltViewModel(),
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel,
    navController: NavController,
) = traceSection("DailyMixScreen.Composition") {
    val announcementView = androidx.compose.ui.platform.LocalView.current
    val refreshingMix = stringResource(R.string.refreshing_daily_mix)
    val dailyMixTitle = stringResource(R.string.presentation_batch_b_daily_mix_title)
    val playItLabel = stringResource(R.string.presentation_batch_b_play_it)
    val shuffleLabel = stringResource(R.string.shortcut_shuffle_short)
    val dailyMixSongs: ImmutableList<Song> by playerViewModel.dailyMixSongs.collectAsStateWithLifecycle()
    val currentSongId by remember { playerViewModel.stablePlayerState.map { it.currentSong?.id }.distinctUntilChanged() }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember { playerViewModel.stablePlayerState.map { it.isPlaying }.distinctUntilChanged() }.collectAsStateWithLifecycle(initialValue = false)
    val isShuffleEnabled by remember { playerViewModel.stablePlayerState.map { it.isShuffleEnabled }.distinctUntilChanged() }.collectAsStateWithLifecycle(initialValue = false)
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    val favoriteSongIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()

    var showSongInfoSheet by remember { mutableStateOf(false) }

    val surfaceContainer = MaterialTheme.colorScheme.surface
    val headerColor = MaterialTheme.colorScheme.primary
    val backgroundBrush = remember(surfaceContainer, headerColor) {
        Brush.verticalGradient(
            colors = listOf(
                headerColor.copy(alpha = 0.25f),
                surfaceContainer.copy(alpha = 0.5f),
                surfaceContainer
            ),
            endY = 1200f
        )
    }

    if (showSongInfoSheet && selectedSongForInfo != null) {
        val song = selectedSongForInfo!!
        val removeFromListTrigger = remember(dailyMixSongs) {
            {
                playerViewModel.removeFromDailyMix(song.id)
            }
        }
        SongInfoBottomSheet(
            song = song,
            isFavorite = favoriteSongIds.contains(song.id),
            onToggleFavorite = { playerViewModel.toggleFavoriteSpecificSong(song) },
            onDismiss = { showSongInfoSheet = false },
            onPlaySong = {
                playerViewModel.showAndPlaySong(song, dailyMixSongs, dailyMixTitle, isVoluntaryPlay = false)
                showSongInfoSheet = false
            },
            onAddToQueue = {
                playerViewModel.addSongToQueue(song)
                showSongInfoSheet = false
            },
            onAddNextToQueue = {
                playerViewModel.addSongNextToQueue(song)
                showSongInfoSheet = false
            },
            onAddToPlayList = {
                showPlaylistBottomSheet = true;
            },
            onDeleteFromDevice = playerViewModel::deleteFromDevice,
            onNavigateToAlbum = {
                navController.navigateSafely(Screen.AlbumDetail.createRoute(song.albumId))
                showSongInfoSheet = false
            },
            onNavigateToArtist = {
                navController.navigateSafely(Screen.ArtistDetail.createRoute(song.artistId))
                showSongInfoSheet = false
            },
            onNavigateToArtistById = { artistId ->
                navController.navigateSafely(Screen.ArtistDetail.createRoute(artistId))
                showSongInfoSheet = false
            },
            onNavigateToGenre = {
                song.genre?.let {
                    navController.navigateSafely(Screen.GenreDetail.createRoute(java.net.URLEncoder.encode(it, "UTF-8")))
                }
                showSongInfoSheet = false
            },
            onEditSong = { newTitle, newArtist, newAlbum, newAlbumArtist, newComposer, newGenre, newLyrics, newTrackNumber, newDiscNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate, customMetadataChanges ->
                playerViewModel.editSongMetadata(
                    song,
                    newTitle,
                    newArtist,
                    newAlbum,
                    newAlbumArtist,
                    newComposer,
                    newGenre,
                    newLyrics,
                    newTrackNumber,
                    newDiscNumber,
                    replayGainTrackGainDb,
                    replayGainAlbumGainDb,
                    coverArtUpdate,
                    customMetadataChanges
                )
            },
            removeFromListTrigger = removeFromListTrigger
        )

        if (showPlaylistBottomSheet) {
            val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()

            PlaylistBottomSheet(
                playlistUiState = playlistUiState,
                songs = persistentListOf(song),
                onDismiss = { showPlaylistBottomSheet = false },
                bottomBarHeight = bottomBarHeightDp,
                playerViewModel = playerViewModel,
            )
        }
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (dailyMixSongs.isEmpty()) backgroundBrush else Brush.verticalGradient(listOf(Color(0xFF510016), Color(0xFF510016))))
    ) {
        if (dailyMixSongs.isEmpty()) {
            val loading by remember(playerViewModel) {
                playerViewModel.playerUiState.map { it.isLoadingLibrary }.distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = true)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (loading) EditorialLoadingShimmer(Modifier.fillMaxWidth().height(EditorialDimensions.detailArt))
                else EditorialEmptyState(Icons.Rounded.Shuffle, "No Daily Mix yet", "Refresh to generate a mix from your music.") {
                    TextButton(onClick = { announcementView.announceForAccessibility(refreshingMix); playerViewModel.forceUpdateDailyMix() }) { Text("Refresh mix") }
                }
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "daily_mix_header") {
                    val reducedMotion = LocalPlayerReducedMotion.current
                    val gradientMotion = if (reducedMotion) null else {
                        rememberInfiniteTransition(label = "Daily mix gradient").animateFloat(
                            initialValue = -1f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 5000, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "Gradient movement"
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(420.dp).background(Color(0xFF631627))) {
                        Canvas(Modifier.fillMaxSize()) {
                            val motion = gradientMotion?.value ?: 0f
                            val lightCenter = Offset(size.width * (0.28f + motion * 0.30f),
                                size.height * (0.35f - motion * 0.12f))
                            val redCenter = Offset(size.width * (0.72f - motion * 0.30f),
                                size.height * (0.30f + motion * 0.14f))
                            drawRect(Brush.linearGradient(
                                colors = listOf(Color(0xFF9D1429), Color(0xFFFF6575), Color(0xFF3B0A1B)),
                                start = Offset.Zero, end = Offset(size.width, size.height)
                            ))
                            drawCircle(Brush.radialGradient(
                                colors = listOf(Color(0xFFFFA3A8).copy(alpha = 0.85f), Color.Transparent),
                                center = lightCenter,
                                radius = size.width * 0.55f
                            ), radius = size.width * 0.55f, center = lightCenter)
                            drawCircle(Brush.radialGradient(
                                colors = listOf(Color(0xFFEB173A).copy(alpha = 0.85f), Color.Transparent),
                                center = redCenter,
                                radius = size.width * 0.50f
                            ), radius = size.width * 0.50f, center = redCenter)
                            drawRect(Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.12f),
                                0.45f to Color.Transparent,
                                1f to Color(0xFF510016)
                            ))
                        }
                        Column(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .padding(horizontal = EditorialSpacing.screen, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Your Daily Mix", style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = Color.White)
                            Spacer(Modifier.height(4.dp))
                            Text(pluralStringResource(R.plurals.presentation_batch_f_n_songs, dailyMixSongs.size, dailyMixSongs.size),
                                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.86f),
                                textAlign = TextAlign.Center)
                            Text(java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(java.util.Date()),
                                style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center)
                            Spacer(Modifier.height(16.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    modifier = Modifier.size(48.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.14f), contentColor = Color.White),
                                    onClick = { playerViewModel.playSongsShuffled(dailyMixSongs, dailyMixTitle, startAtZero = true) }
                                ) { Icon(Icons.Rounded.Shuffle, contentDescription = shuffleLabel) }
                                Spacer(Modifier.width(12.dp))
                                Button(
                                    modifier = Modifier.widthIn(min = 160.dp).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4D1424)),
                                    onClick = {
                                        playerViewModel.playSongs(dailyMixSongs, dailyMixSongs.first(), dailyMixTitle)
                                        if (isShuffleEnabled) playerViewModel.toggleShuffle()
                                    }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.play_playback))
                                }
                                Spacer(Modifier.width(12.dp))
                                FilledTonalIconButton(
                                    modifier = Modifier.size(48.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.14f), contentColor = Color.White),
                                    onClick = {
                                        announcementView.announceForAccessibility(refreshingMix)
                                        playerViewModel.forceUpdateDailyMix()
                                    }
                                ) { Icon(Icons.Rounded.Refresh, contentDescription = "Refresh mix") }
                            }
                        }
                    }
                }
                itemsIndexed(dailyMixSongs, key = { _, song -> song.id }) { index, song ->
                    val isCurrent = currentSongId == song.id
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { playerViewModel.showAndPlaySong(song, dailyMixSongs, dailyMixTitle, isVoluntaryPlay = false) }
                            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                            if (isCurrent && isPlaying) {
                                PlayingEqIcon(Modifier.size(width = 16.dp, height = 16.dp), color = Color.White)
                            } else {
                                Text("${index + 1}", style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFF2A0B4))
                            }
                        }
                        Column(Modifier.weight(1f).padding(start = 8.dp, end = 4.dp)) {
                            Text(song.title, style = MaterialTheme.typography.bodyLarge, color = Color.White,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${song.displayArtist} · ${android.text.format.DateUtils.formatElapsedTime(song.duration / 1000)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFF2A0B4),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = {
                            playerViewModel.selectSongForInfo(song)
                            showSongInfoSheet = true
                        }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_player_more_options), tint = Color(0xFFF2A0B4))
                        }
                    }
                }
            }
        }

        FilledIconButton(
            onClick = { navController.popBackStack() },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Color(0xFF5A1425).copy(alpha = 0.82f),
                contentColor = Color.White
            ),
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 10.dp, top = 8.dp)
                .clip(CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.auth_cd_back)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(80.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF510016).copy(alpha = 0.5f),
                            Color(0xFF510016)
                        )
                    )
                )
        ) {

        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .height(50.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(0.5f),
                            Color.Transparent,
                        )
                    )
                )
        ) {

        }
    }
}

