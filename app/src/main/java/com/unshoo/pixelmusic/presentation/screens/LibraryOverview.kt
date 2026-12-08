package com.unshoo.pixelmusic.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.size.Size
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Playlist
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.EditorialAlbumArt
import com.unshoo.pixelmusic.presentation.components.PlaylistCoverPreset
import com.unshoo.pixelmusic.presentation.components.PlaylistPresetArtwork
import com.unshoo.pixelmusic.presentation.components.rememberCollectionCoverArt
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import kotlinx.coroutines.launch
import java.text.Collator

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun LibraryOverview(
    playlists: List<Playlist>,
    dailyMix: List<Song>,
    favoriteCount: Int,
    playerViewModel: PlayerViewModel,
    bottomInset: Dp,
    onOpenFavorites: () -> Unit,
    onOpenDailyMix: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var grid by rememberSaveable { mutableStateOf(true) }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    val orderedPlaylists = remember(playlists, sortByName) {
        if (sortByName) {
            val collator = Collator.getInstance()
            playlists.sortedWith { first, second -> collator.compare(first.name, second.name) }
        } else {
            playlists.sortedByDescending { it.lastModified }
        }
    }
    val scope = rememberCoroutineScope()
    val sortLabel = stringResource(
        if (sortByName) R.string.library_overview_sort_name else R.string.library_overview_sort_updated,
    )

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box {
                    TextButton(onClick = { showSort = true }) {
                        Text(sortLabel)
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.library_overview_sort_updated)) },
                            onClick = { sortByName = false; showSort = false },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.library_overview_sort_name)) },
                            onClick = { sortByName = true; showSort = false },
                        )
                    }
                }
                IconButton(onClick = { grid = !grid }) {
                    Icon(
                        if (grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.ViewModule,
                        contentDescription = stringResource(
                            if (grid) R.string.library_overview_show_list else R.string.library_overview_show_grid,
                        ),
                    )
                }
            }
            LazyVerticalGrid(
                columns = if (grid) GridCells.Adaptive(148.dp) else GridCells.Fixed(1),
                contentPadding = PaddingValues(
                    start = EditorialSpacing.screen, end = EditorialSpacing.screen,
                    top = 8.dp, bottom = bottomInset + 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (grid) 20.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "favorites") {
                    LibraryOverviewTile(
                        title = stringResource(R.string.library_overview_favorites),
                        subtitle = stringResource(
                            R.string.library_overview_favorite_count,
                            pluralStringResource(R.plurals.presentation_batch_f_n_songs, favoriteCount, favoriteCount),
                        ),
                        grid = grid,
                        onOpen = onOpenFavorites,
                        onShuffle = if (favoriteCount > 0) playerViewModel::shuffleFavoriteSongs else null,
                    ) { art ->
                        Box(
                            art.background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(if (grid) 52.dp else 26.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (dailyMix.isNotEmpty()) {
                    item(key = "daily_mix") {
                        LibraryOverviewTile(
                            title = stringResource(R.string.daily_mix_page_title),
                            subtitle = pluralStringResource(R.plurals.presentation_batch_f_n_songs, dailyMix.size, dailyMix.size),
                            grid = grid,
                            onOpen = onOpenDailyMix,
                        ) { art -> LibraryOverviewArt(dailyMix, art) }
                    }
                }
                items(orderedPlaylists, key = { "playlist:${it.id}" }) { playlist ->
                    val previewIds = remember(playlist.songIds) { playlist.songIds.take(12) }
                    val previewSongs by remember(playerViewModel, previewIds) {
                        playerViewModel.observeSongs(previewIds)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    val playPlaylist: (Boolean) -> Unit = { shuffled ->
                        scope.launch {
                            val songsById = playerViewModel.getSongs(playlist.songIds).associateBy(Song::id)
                            val songs = playlist.songIds.mapNotNull(songsById::get)
                            if (songs.isNotEmpty()) {
                                if (shuffled) {
                                    playerViewModel.playSongsShuffled(songs, playlist.name, playlist.id, startAtZero = true)
                                } else {
                                    playerViewModel.playSongs(songs, songs.first(), playlist.name, playlist.id)
                                }
                            }
                        }
                    }
                    LibraryOverviewTile(
                        title = playlist.name,
                        subtitle = stringResource(
                            R.string.library_overview_playlist_count,
                            pluralStringResource(
                                R.plurals.presentation_batch_f_n_songs, playlist.songIds.size, playlist.songIds.size,
                            ),
                        ),
                        grid = grid,
                        onOpen = { onOpenPlaylist(playlist) },
                        onPlay = { playPlaylist(false) }.takeIf { playlist.songIds.isNotEmpty() },
                        onShuffle = { playPlaylist(true) }.takeIf { playlist.songIds.isNotEmpty() },
                    ) { art ->
                        val preset = PlaylistCoverPreset.fromKey(playlist.coverPreset)
                        if (preset != null && playlist.coverImageUri == null && playlist.coverColorArgb == null) {
                            PlaylistPresetArtwork(preset, playlist.name, art, showTitle = grid)
                        } else {
                            LibraryOverviewArt(previewSongs, art, playlist.coverImageUri)
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onCreatePlaylist,
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = EditorialSpacing.screen, bottom = bottomInset + 12.dp),
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.presentation_batch_f_new_playlist)) },
        )
    }
}

@Composable
private fun LibraryOverviewTile(
    title: String,
    subtitle: String,
    grid: Boolean,
    onOpen: () -> Unit,
    onPlay: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
    art: @Composable (Modifier) -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val clickable = Modifier.fillMaxWidth().clip(shape).clickable(role = Role.Button, onClick = onOpen)
    if (grid) {
        Column(clickable) {
            art(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape))
            LibraryOverviewTileDetails(title, subtitle, onOpen, onPlay, onShuffle)
        }
    } else {
        Row(
            modifier = clickable.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            art(Modifier.size(58.dp).clip(MaterialTheme.shapes.small))
            LibraryOverviewTileDetails(title, subtitle, onOpen, onPlay, onShuffle, Modifier.weight(1f).padding(start = 12.dp))
        }
    }
}

@Composable
private fun LibraryOverviewTileDetails(
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
    onPlay: (() -> Unit)?,
    onShuffle: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Rounded.MoreVert, stringResource(R.string.library_overview_collection_options, title))
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.library_overview_open_collection)) },
                    onClick = { showMenu = false; onOpen() },
                )
                if (onPlay != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.play_playback)) },
                        onClick = { showMenu = false; onPlay() },
                    )
                }
                if (onShuffle != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.shortcut_shuffle_short)) },
                        onClick = { showMenu = false; onShuffle() },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryOverviewArt(songs: List<Song>, modifier: Modifier, customCover: String? = null) {
    if (!customCover.isNullOrBlank()) {
        EditorialAlbumArt(customCover, "", modifier, shape = RectangleShape, targetSize = Size(512, 512))
        return
    }
    val covers = rememberCollectionCoverArt(songs, targetSize = Size(256, 256))
    if (covers.size < 2) {
        EditorialAlbumArt(
            covers.firstOrNull()?.let { rememberDrawablePainter(it) }, "", modifier,
            shape = RectangleShape, placeholderIcon = R.drawable.rounded_playlist_play_24,
        )
        return
    }
    Column(modifier) {
        repeat(2) { row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                repeat(2) { column ->
                    EditorialAlbumArt(
                        rememberDrawablePainter(covers[(row * 2 + column) % covers.size]), "",
                        Modifier.weight(1f).fillMaxSize(), shape = RectangleShape, crossfade = false,
                    )
                }
            }
        }
    }
}
