package com.unshoo.pixelmusic.presentation.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil.size.Size
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.data.model.StorageFilter
import com.unshoo.pixelmusic.presentation.components.CollectionArtworkTiles
import com.unshoo.pixelmusic.presentation.components.EditorialAlbumArt
import com.unshoo.pixelmusic.presentation.components.PlaylistCoverPreset
import com.unshoo.pixelmusic.presentation.components.PlaylistPresetArtwork
import com.unshoo.pixelmusic.presentation.components.rememberCollectionCoverArt
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.io.File
import java.io.IOException

internal data class NewPlaylistDraft(
    val name: String,
    val description: String,
    val songIds: List<String>,
    val photoUri: String?,
    val coverPreset: String?,
)

private const val PhotoPage = 0
private const val CollagePage = 1
private const val FirstPresetPage = 2

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun NewPlaylistEditor(
    playerViewModel: PlayerViewModel,
    saving: Boolean,
    onDismiss: () -> Unit,
    onDescribe: () -> Unit,
    onAdvanced: () -> Unit,
    onSave: (NewPlaylistDraft) -> Unit,
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var photoUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var cameraPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var showPhotoOptions by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    val pager = rememberPagerState(initialPage = PhotoPage) { FirstPresetPage + PlaylistCoverPreset.entries.size }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = selectedIds.indexOfFirst { it == from.key }
        val toIndex = selectedIds.indexOfFirst { it == to.key }
        if (fromIndex >= 0 && toIndex >= 0) {
            selectedIds = ArrayList(selectedIds).apply { add(toIndex, removeAt(fromIndex)) }
        }
    }
    val capturePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = pendingCameraPath
        if (path != null && success) {
            cameraPhotoPath?.let { File(it).delete() }
            cameraPhotoPath = path
            photoUri = Uri.fromFile(File(path)).toString()
        } else if (path != null) {
            File(path).delete()
        }
        pendingCameraPath = null
    }
    val choosePhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            cameraPhotoPath?.let { File(it).delete() }
            cameraPhotoPath = null
            photoUri = uri.toString()
        }
    }
    val storage by playerViewModel.playlistPickerStorageFilter.collectAsStateWithLifecycle()
    val favorites by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val browse = if (favoritesOnly) playerViewModel.playlistPickerFavoriteSongs else playerViewModel.playlistPickerSongs
    val pagedSongs = browse.collectAsLazyPagingItems()
    val selectedIdSet = remember(selectedIds) { selectedIds.toSet() }
    val selectedSongsById by remember(selectedIdSet, playerViewModel) {
        playerViewModel.observeSongs(selectedIdSet.toList()).map { songs -> songs.associateBy(Song::id) }
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val selectedSongs = remember(selectedIds, selectedSongsById) { selectedIds.mapNotNull(selectedSongsById::get) }
    val searchSongs by remember(query, storage, favoritesOnly, favorites, playerViewModel) {
        if (query.isBlank()) flowOf(emptyList()) else {
            playerViewModel.searchSongs(query.trim()).map { results ->
                results.filter { song ->
                    val cloud = song.navidromeId != null || song.jellyfinId != null
                    (!favoritesOnly || song.id in favorites) &&
                        when (storage) {
                            StorageFilter.OFFLINE -> !cloud
                            StorageFilter.ONLINE -> cloud
                            else -> true
                        }
                }
            }
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val toggleSong: (String) -> Unit = { id ->
        if (!saving) {
            selectedIds = ArrayList(selectedIds).apply { if (!remove(id)) add(id) }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    ) {
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    enabled = !saving,
                    onClick = {
                        cameraPhotoPath?.let { File(it).delete() }
                        onDismiss()
                    },
                ) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel)) }
                Text(
                    stringResource(R.string.presentation_batch_f_new_playlist),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(start = 6.dp),
                )
                Box {
                    IconButton(enabled = !saving, onClick = { showAdvanced = true }) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.cd_player_more_options))
                    }
                    DropdownMenu(expanded = showAdvanced, onDismissRequest = { showAdvanced = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.presentation_batch_e_creation_mode_describe)) },
                            onClick = {
                                showAdvanced = false
                                onDescribe()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.playlist_editor_advanced)) },
                            onClick = {
                                showAdvanced = false
                                cameraPhotoPath?.let { File(it).delete() }
                                onAdvanced()
                            },
                        )
                    }
                }
                IconButton(
                    enabled = name.isNotBlank() && !saving,
                    onClick = {
                        val coverPage = pager.currentPage
                        onSave(
                            NewPlaylistDraft(
                                name.trim(), description.trim(), selectedIds.toList(),
                                photoUri.takeIf { coverPage == PhotoPage },
                                PlaylistCoverPreset.entries.getOrNull(coverPage - FirstPresetPage)?.key,
                            ),
                        )
                    },
                ) {
                    if (saving) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Check, stringResource(R.string.presentation_batch_f_create))
                    }
                }
            }
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
                item(key = "playlist-editor-form") {
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp)) {
                        val covers = rememberCollectionCoverArt(selectedSongs.take(12), targetSize = Size(256, 256))
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val cardSize = (maxWidth * .54f).coerceAtMost(210.dp)
                            HorizontalPager(
                                state = pager,
                                contentPadding = PaddingValues(horizontal = (maxWidth - cardSize) / 2),
                                pageSpacing = 12.dp,
                                userScrollEnabled = !saving,
                            ) { page ->
                                val card = Modifier.fillMaxWidth().height(cardSize).clip(MaterialTheme.shapes.large)
                                when (page) {
                                    PhotoPage -> {
                                        val photoLabel = stringResource(R.string.playlist_editor_cover_photo)
                                        Box(
                                            card.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                .clickable(enabled = !saving, onClickLabel = photoLabel, role = Role.Button) {
                                                    showPhotoOptions = true
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (photoUri != null) {
                                                EditorialAlbumArt(photoUri, "", Modifier.matchParentSize(), shape = RectangleShape)
                                            }
                                            Box(
                                                Modifier.align(if (photoUri == null) Alignment.Center else Alignment.BottomEnd)
                                                    .padding(12.dp).size(54.dp).clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Rounded.CameraAlt, photoLabel, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                            }
                                        }
                                    }
                                    CollagePage -> if (covers.isEmpty()) {
                                        Box(card.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, Modifier.size(52.dp))
                                        }
                                    } else {
                                        CollectionArtworkTiles(covers, card)
                                    }
                                    else -> PlaylistPresetArtwork(PlaylistCoverPreset.entries[page - FirstPresetPage], name, card)
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(pager.pageCount) { index ->
                                val active = pager.currentPage == index
                                Box(
                                    Modifier.size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                )
                            }
                        }
                        Text(
                            when (pager.currentPage) {
                                PhotoPage -> stringResource(R.string.playlist_editor_cover_photo)
                                CollagePage -> stringResource(R.string.playlist_editor_automatic_cover)
                                else -> stringResource(R.string.playlist_editor_cover_style, pager.currentPage - FirstPresetPage + 1)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(90) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            enabled = !saving,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                            label = { Text(stringResource(R.string.create_playlist_name_label)) },
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(300) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp),
                            enabled = !saving,
                            maxLines = 3,
                            label = { Text(stringResource(R.string.playlist_editor_description)) },
                        )
                    }
                }
                item(key = "playlist-editor-browse") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it }, enabled = !saving,
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text(stringResource(R.string.playlist_editor_search)) },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = storage == StorageFilter.ONLINE,
                                onClick = {
                                    playerViewModel.setPlaylistPickerStorageFilter(
                                        if (storage == StorageFilter.ONLINE) StorageFilter.OFFLINE else StorageFilter.ONLINE,
                                    )
                                },
                                enabled = !saving,
                                label = {
                                    Text(stringResource(
                                        if (storage == StorageFilter.ONLINE) R.string.library_storage_filter_online
                                        else R.string.library_storage_filter_offline,
                                    ))
                                },
                            )
                            FilterChip(
                                selected = favoritesOnly,
                                onClick = { favoritesOnly = !favoritesOnly },
                                enabled = !saving,
                                label = { Text(stringResource(R.string.song_picker_filter_favorites)) },
                            )
                        }
                    }
                }
                if (selectedSongs.isNotEmpty()) {
                    item(key = "playlist-editor-selected") {
                        Text(
                            pluralStringResource(R.plurals.playlist_editor_selected_count, selectedIds.size, selectedIds.size),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
                items(selectedSongs, key = Song::id) { song ->
                    ReorderableItem(reorderState, key = song.id) {
                        PlaylistEditorSongRow(song, true, !saving, { toggleSong(song.id) }) {
                            IconButton(
                                onClick = {},
                                modifier = Modifier.draggableHandle(enabled = !saving),
                            ) {
                                Icon(Icons.Rounded.DragIndicator, stringResource(R.string.presentation_batch_b_reorder_song))
                            }
                        }
                    }
                }
                if (query.isBlank()) {
                    items(pagedSongs.itemCount, key = pagedSongs.itemKey { "browse:${it.id}" }) { index ->
                        val song = pagedSongs[index]
                        if (song != null && song.id !in selectedIdSet) {
                            PlaylistEditorSongRow(song, false, !saving, { toggleSong(song.id) })
                        }
                    }
                    if (pagedSongs.loadState.refresh is LoadState.Error || pagedSongs.loadState.append is LoadState.Error) {
                        item(key = "playlist-editor-retry") {
                            TextButton(onClick = pagedSongs::retry, modifier = Modifier.padding(horizontal = 20.dp)) {
                                Text(stringResource(R.string.library_retry))
                            }
                        }
                    }
                } else {
                    items(searchSongs.filterNot { it.id in selectedIdSet }, key = { "search:${it.id}" }) { song ->
                        PlaylistEditorSongRow(song, false, !saving, { toggleSong(song.id) })
                    }
                }
            }
        }
    }
    if (showPhotoOptions) {
        AlertDialog(
            onDismissRequest = { showPhotoOptions = false },
            title = { Text(stringResource(R.string.playlist_editor_cover_photo)) },
            text = {
                Column {
                    TextButton(onClick = {
                        showPhotoOptions = false
                        try {
                            val file = File.createTempFile("playlist-camera-", ".jpg", context.cacheDir)
                            pendingCameraPath = file.absolutePath
                            capturePhoto.launch(FileProvider.getUriForFile(context, "${context.packageName}.provider", file))
                        } catch (_: ActivityNotFoundException) {
                            pendingCameraPath?.let { File(it).delete() }
                            pendingCameraPath = null
                            Toast.makeText(context, R.string.playlist_editor_camera_unavailable, Toast.LENGTH_SHORT).show()
                        } catch (_: IOException) {
                            Toast.makeText(context, R.string.playlist_editor_camera_unavailable, Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(stringResource(R.string.playlist_editor_take_photo)) }
                    TextButton(onClick = {
                        showPhotoOptions = false
                        choosePhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(stringResource(R.string.playlist_editor_choose_photo)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoOptions = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun PlaylistEditorSongRow(
    song: Song,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Checkbox) { onToggle() }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Checkbox(checked, onCheckedChange = null, enabled = enabled, modifier = Modifier.size(40.dp))
            EditorialAlbumArt(song.albumArtUriString, "", Modifier.size(46.dp), shape = MaterialTheme.shapes.small)
            Column(Modifier.weight(1f)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                Text(
                    song.displayArtist, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            trailing()
        }
        HorizontalDivider(Modifier.padding(start = 106.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
