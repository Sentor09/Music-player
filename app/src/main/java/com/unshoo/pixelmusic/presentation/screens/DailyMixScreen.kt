package com.unshoo.pixelmusic.presentation.screens

import android.content.Intent
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import com.unshoo.pixelmusic.presentation.components.CollectionDetailChrome
import com.unshoo.pixelmusic.presentation.components.CollectionDetailControlSurface
import com.unshoo.pixelmusic.presentation.components.CollectionDetailHeader
import com.unshoo.pixelmusic.presentation.components.CollectionDetailSecondary
import com.unshoo.pixelmusic.presentation.components.CollectionDetailSurface
import com.unshoo.pixelmusic.presentation.components.CollectionPlaybackActions
import com.unshoo.pixelmusic.presentation.components.CollectionSecondaryAction
import com.unshoo.pixelmusic.presentation.components.CollectionTrackRow
import com.unshoo.pixelmusic.presentation.components.rememberCollectionCoverArt
import com.unshoo.pixelmusic.presentation.navigation.navigateSafely

import com.unshoo.pixelmusic.presentation.components.EditorialEmptyState
import com.unshoo.pixelmusic.presentation.components.EditorialLoadingShimmer
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.unshoo.pixelmusic.utils.traceSection
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.MiniPlayerHeight
import com.unshoo.pixelmusic.presentation.components.PlaylistBottomSheet
import com.unshoo.pixelmusic.presentation.components.SongInfoBottomSheet
import com.unshoo.pixelmusic.presentation.components.resolveNavBarOccupiedHeight
import com.unshoo.pixelmusic.presentation.navigation.Screen
import com.unshoo.pixelmusic.presentation.viewmodel.MainViewModel
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import com.unshoo.pixelmusic.presentation.viewmodel.PlaylistViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
    val pageTitle = stringResource(R.string.daily_mix_page_title)
    val context = LocalContext.current
    val refreshLabel = stringResource(R.string.daily_mix_refresh)
    val shareLabel = stringResource(R.string.share_sheet_title)
    val isUpdating by playerViewModel.isDailyMixUpdating.collectAsStateWithLifecycle()
    val refreshFailed by playerViewModel.dailyMixRefreshFailed.collectAsStateWithLifecycle()
    val refreshMix = {
        announcementView.announceForAccessibility(refreshingMix)
        playerViewModel.forceUpdateDailyMix()
    }
    val dailyMixSongs: ImmutableList<Song> by playerViewModel.dailyMixSongs.collectAsStateWithLifecycle()
    val collageCovers = rememberCollectionCoverArt(dailyMixSongs)
    val shareMix = {
        val trackList = dailyMixSongs.joinToString("\n") { "${it.title} — ${it.displayArtist}" }
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "$dailyMixTitle\n\n$trackList")
        context.startActivity(Intent.createChooser(intent, shareLabel))
    }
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

    val surfaceContainer = if (dailyMixSongs.isEmpty()) MaterialTheme.colorScheme.surface else CollectionDetailSurface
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
        val removeFromListTrigger = remember(song.id) {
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
            .background(surfaceContainer)
            .then(if (dailyMixSongs.isEmpty()) Modifier.background(backgroundBrush) else Modifier)
    ) {
        if (dailyMixSongs.isEmpty()) {
            val loading by remember(playerViewModel) {
                playerViewModel.playerUiState.map { it.isLoadingLibrary }.distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = true)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (loading) EditorialLoadingShimmer(Modifier.fillMaxWidth().height(EditorialDimensions.detailArt))
                else EditorialEmptyState(Icons.Rounded.Shuffle, "No Daily Mix yet", "Refresh to generate a mix from your music.") {
                    TextButton(onClick = refreshMix, enabled = !isUpdating) {
                        Text(stringResource(if (isUpdating) R.string.refreshing_daily_mix else R.string.daily_mix_refresh))
                    }
                    if (refreshFailed) Text(stringResource(R.string.daily_mix_refresh_failed))
                }
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp),
            ) {
                item(key = "daily_mix_header") {
                    Column {
                        CollectionDetailHeader(
                            songs = dailyMixSongs,
                            title = pageTitle,
                            verifiedCovers = collageCovers,
                            metadata = java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG)
                                .format(java.util.Date()),
                            actions = {
                                CollectionPlaybackActions(
                                    playLabel = stringResource(R.string.play_playback),
                                    onPlay = {
                                        playerViewModel.playSongs(dailyMixSongs, dailyMixSongs.first(), dailyMixTitle)
                                        if (isShuffleEnabled) playerViewModel.toggleShuffle()
                                    },
                                    onShuffle = {
                                        playerViewModel.playSongsShuffled(dailyMixSongs, dailyMixTitle, startAtZero = true)
                                    },
                                ) {
                                    FilledTonalIconButton(
                                        onClick = refreshMix,
                                        enabled = !isUpdating,
                                        modifier = Modifier.size(48.dp),
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = CollectionDetailControlSurface,
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        if (isUpdating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Sync, refreshLabel)
                                        }
                                    }
                                    CollectionSecondaryAction(Icons.Rounded.Share, shareLabel, shareMix)
                                }
                            },
                        )
                        if (refreshFailed) {
                            Text(
                                stringResource(R.string.daily_mix_refresh_failed),
                                Modifier.fillMaxWidth().padding(horizontal = EditorialSpacing.screen, vertical = 8.dp),
                                color = CollectionDetailSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                itemsIndexed(dailyMixSongs, key = { _, song -> song.id }) { index, song ->
                    CollectionTrackRow(
                        song = song,
                        trackNumber = index + 1,
                        isCurrent = currentSongId == song.id,
                        isPlaying = isPlaying,
                        onPlay = { playerViewModel.showAndPlaySong(song, dailyMixSongs, dailyMixTitle, isVoluntaryPlay = false) },
                        onMore = {
                            playerViewModel.selectSongForInfo(song)
                            showSongInfoSheet = true
                        },
                    )
                }
            }
        }

        CollectionDetailChrome(
            surfaceColor = surfaceContainer,
            listState = lazyListState,
            compactTitle = pageTitle.takeIf { dailyMixSongs.isNotEmpty() },
        ) { navController.popBackStack() }
    }
}
