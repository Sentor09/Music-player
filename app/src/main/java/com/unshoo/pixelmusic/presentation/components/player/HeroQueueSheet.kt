package com.unshoo.pixelmusic.presentation.components.player

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.MediaRouter2
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil.size.Size
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.EditorialAlbumArt
import com.unshoo.pixelmusic.presentation.components.rememberModalSheetState
import com.unshoo.pixelmusic.presentation.navigation.LocalPlayerReducedMotion
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeroQueueSheet(
    song: Song,
    queue: List<Song>,
    currentIndex: Int?,
    history: List<Song>,
    continuation: List<Song>,
    seed: Color,
    playing: Boolean,
    buffering: Boolean,
    favorite: Boolean,
    shuffle: Boolean,
    shufflePending: Boolean,
    repeatMode: Int,
    autoPlay: Boolean,
    position: () -> Long,
    duration: Long,
    onPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onFavorite: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onAutoPlay: () -> Unit,
    onClearHistory: () -> Unit,
    onClearQueue: () -> Unit,
    onQueueTrack: (Song, Int) -> Unit,
    onHistoryTrack: (Song) -> Unit,
    onContinuationTrack: (Song) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onLyrics: () -> Unit,
    onOutput: () -> Unit,
    onAlbum: () -> Unit,
    onBookmark: () -> Unit,
    onManageQueue: () -> Unit,
    dismiss: () -> Unit,
    artworkAnchor: Modifier? = null,
) {
    val repeatActive = repeatMode != Player.REPEAT_MODE_OFF
    val content: @Composable ColumnScope.(Boolean) -> Unit = { shortLayout ->
        val header: @Composable () -> Unit = {
            PlayerCompactTrackHeader(
                song, favorite, seed, onFavorite, onAlbum, onBookmark, onManageQueue, artworkAnchor,
                topPadding = if (shortLayout) 8.dp else 32.dp,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QueueModeButton(
                    painterResource(R.drawable.queue_shuffle_rounded), stringResource(R.string.action_shuffle),
                    shuffle, seed, Modifier.weight(1f), enabled = !shufflePending, onClick = onShuffle,
                )
                QueueModeButton(
                    painterResource(
                        if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.queue_repeat_one_rounded
                        else R.drawable.queue_repeat_rounded
                    ),
                    stringResource(if (repeatMode == Player.REPEAT_MODE_ONE) R.string.queue_repeat_one else R.string.cd_repeat),
                    repeatActive, seed, Modifier.weight(1f), onClick = onRepeat,
                )
                QueueModeButton(
                    painterResource(R.drawable.queue_autoplay_rounded), stringResource(R.string.queue_autoplay),
                    autoPlay && !repeatActive, seed, Modifier.weight(1f), enabled = !repeatActive, onClick = onAutoPlay,
                )
            }
        }
        if (!shortLayout) header()
        QueueTrackList(
            modifier = Modifier.weight(1f),
            queue = queue,
            currentIndex = currentIndex,
            history = history,
            continuation = continuation,
            onQueueTrack = onQueueTrack,
            onHistoryTrack = onHistoryTrack,
            onContinuationTrack = onContinuationTrack,
            onReorder = onReorder,
            onClearHistory = onClearHistory,
            onClearQueue = onClearQueue,
            header = header.takeIf { shortLayout },
        )
    }
    if (artworkAnchor != null) {
        Column(Modifier.fillMaxSize()) {
            content(false)
        }
    } else {
        val reducedMotion = LocalPlayerReducedMotion.current
        ModalBottomSheet(
            onDismissRequest = dismiss,
            sheetState = rememberModalSheetState(skipPartiallyExpanded = true),
            dragHandle = null,
            sheetGesturesEnabled = false,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                PlayerAtmosphere(seed, reducedMotion)
                val shortLayout = maxHeight < 580.dp
                val gutter = if (maxWidth < 360.dp || shortLayout) 16.dp else 24.dp
                CompositionLocalProvider(LocalContentColor provides Color.White) {
                    Column(Modifier.fillMaxSize().systemBarsPadding()
                        .padding(start = gutter, end = gutter, bottom = 8.dp)) {
                        content(shortLayout)
                        HorizontalDivider(color = Color.White.copy(alpha = .22f))
                        QueueTransport(
                            song.id, playing, buffering, position, duration, onSeek,
                            onPrevious, onPlay, onNext, onLyrics, onOutput, dismiss, seed, compact = shortLayout,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerCompactTrackHeader(
    song: Song,
    favorite: Boolean,
    seed: Color,
    onFavorite: () -> Unit,
    onAlbum: () -> Unit,
    onBookmark: () -> Unit,
    onManageQueue: () -> Unit,
    artworkAnchor: Modifier?,
    topPadding: Dp,
    onLyricsOptions: (() -> Unit)? = null,
    lyricsModeLabel: String? = null,
    onToggleLyricsMode: (() -> Unit)? = null,
) {
    var menu by remember(song.id) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(top = topPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (artworkAnchor != null) {
            Spacer(Modifier.size(60.dp).then(artworkAnchor))
        } else {
            EditorialAlbumArt(song.albumArtUriString, song.title, Modifier.size(60.dp),
                shape = MaterialTheme.shapes.small, crossfade = false, targetSize = Size(256, 256))
        }
        QueueTrackText(song, Modifier.weight(1f).padding(start = 8.dp, end = 4.dp), nowPlaying = true)
        IconToggleButton(checked = favorite, onCheckedChange = { onFavorite() }) {
            QueueHeaderIcon(
                if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                stringResource(R.string.cd_favorite),
                if (favorite) Color.White else Color.White.copy(alpha = .20f),
                if (favorite) lerp(seed, Color.Black, .48f) else Color.White,
            )
        }
        Box {
            IconButton(onClick = { menu = true }) {
                QueueHeaderIcon(
                    Icons.Rounded.MoreVert,
                    stringResource(R.string.cd_player_more_options),
                    Color.White.copy(alpha = .20f),
                    Color.White,
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (onLyricsOptions != null) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.presentation_batch_g_lyrics_cd_options)) },
                        onClick = { menu = false; onLyricsOptions() })
                }
                if (lyricsModeLabel != null && onToggleLyricsMode != null) {
                    DropdownMenuItem(text = { Text(lyricsModeLabel) },
                        onClick = { menu = false; onToggleLyricsMode() })
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.hero_open_album)) },
                    onClick = { menu = false; onAlbum() })
                DropdownMenuItem(text = { Text(stringResource(R.string.audio_bookmarks_cd_add)) },
                    onClick = { menu = false; onBookmark() })
                DropdownMenuItem(text = { Text(stringResource(R.string.hero_manage_queue)) },
                    onClick = { menu = false; onManageQueue() })
            }
        }
    }
}

@Composable
private fun QueueHeaderIcon(icon: ImageVector, label: String, background: Color, tint: Color) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        Box(
            Modifier.size(28.dp).background(background, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun QueueModeButton(
    icon: Painter,
    label: String,
    active: Boolean,
    seed: Color,
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val reducedMotion = LocalPlayerReducedMotion.current
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else if (pressed) 75 else 150),
        label = "queue mode press",
    )
    val accent = lerp(seed, Color.White, .67f)
    val activeInk = lerp(seed, Color.Black, .55f)
    Box(
        modifier.height(48.dp)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .selectable(
                selected = active,
                enabled = enabled,
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxWidth().height(38.dp)
                .graphicsLayer {
                    if (!reducedMotion) {
                        scaleX = 1f - .045f * pressProgress
                        scaleY = scaleX
                    }
                }
                .background(
                    if (active) lerp(accent, activeInk, .16f * pressProgress)
                    else accent.copy(alpha = .16f + .12f * pressProgress),
                    CircleShape,
                )
                .border(1.dp, if (focused) Color.White else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, contentDescription = null, modifier = Modifier.size(24.dp),
                tint = when {
                    !enabled -> accent.copy(alpha = if (active) .50f else .34f)
                    active -> activeInk
                    else -> Color.White
                },
            )
        }
    }
}

@Composable
private fun QueueTrackList(
    modifier: Modifier,
    queue: List<Song>,
    currentIndex: Int?,
    history: List<Song>,
    continuation: List<Song>,
    onQueueTrack: (Song, Int) -> Unit,
    onHistoryTrack: (Song) -> Unit,
    onContinuationTrack: (Song) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onClearHistory: () -> Unit,
    onClearQueue: () -> Unit,
    header: (@Composable () -> Unit)?,
) {
    val startIndex = currentIndex?.plus(1) ?: queue.size
    var entries by remember(queue, startIndex) {
        mutableStateOf((startIndex until queue.size).map { IndexedValue(it, queue[it]) })
    }
    val listState = rememberLazyListState()
    var dragFrom by remember(queue, startIndex) { mutableStateOf<Int?>(null) }
    var dragTo by remember(queue, startIndex) { mutableStateOf<Int?>(null) }
    val reorderable = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = entries.indexOfFirst { it.index == from.key }
        val toIndex = entries.indexOfFirst { it.index == to.key }
        if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
            entries = entries.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            if (dragFrom == null) dragFrom = startIndex + fromIndex
            dragTo = startIndex + toIndex
        }
    }
    LaunchedEffect(reorderable.isAnyItemDragging, queue, startIndex) {
        val from = dragFrom
        val to = dragTo
        if (!reorderable.isAnyItemDragging && from != null && to != null) {
            dragFrom = null
            dragTo = null
            if (from != to) onReorder(from, to)
        }
    }

    LazyColumn(modifier.fillMaxWidth(), state = listState, contentPadding = PaddingValues(vertical = 8.dp)) {
        if (header != null) item(key = "now-playing") { header() }
        if (history.isNotEmpty()) {
            item(key = "history-header") {
                QueueSectionHeader(R.string.queue_history_title, R.string.queue_clear_history,
                    enabled = true, onClear = onClearHistory)
            }
            items(history) { track ->
                QueueTrackRow(track, onClick = { onHistoryTrack(track) })
            }
        }
        item(key = "queue-header") {
            QueueSectionHeader(R.string.presentation_batch_g_player_cd_queue,
                R.string.presentation_batch_e_action_clear_queue, entries.isNotEmpty(), onClearQueue)
            if (entries.isEmpty()) {
                Text(stringResource(R.string.presentation_batch_e_queue_empty),
                    style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .76f),
                    modifier = Modifier.padding(bottom = 12.dp))
            }
        }
        items(entries, key = { it.index }) { entry ->
            ReorderableItem(reorderable, key = entry.index, enabled = entries.size > 1) { dragging ->
                val up = stringResource(R.string.queue_move_up)
                val down = stringResource(R.string.queue_move_down)
                QueueTrackRow(
                    track = entry.value,
                    onClick = { onQueueTrack(entry.value, entry.index) },
                ) {
                    val reorderLabel = stringResource(R.string.presentation_batch_b_reorder_song)
                    Box(
                        Modifier.size(48.dp)
                            .draggableHandle()
                            .semantics {
                                contentDescription = reorderLabel
                                customActions = buildList {
                                    if (entry.index > startIndex) {
                                        add(CustomAccessibilityAction(up) { onReorder(entry.index, entry.index - 1); true })
                                    }
                                    if (entry.index < queue.lastIndex) {
                                        add(CustomAccessibilityAction(down) { onReorder(entry.index, entry.index + 1); true })
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = null,
                            tint = Color.White.copy(alpha = if (dragging) 1f else .66f),
                            modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        if (continuation.isNotEmpty()) {
            item(key = "continue-playing-header") {
                Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp)) {
                    Text(
                        stringResource(R.string.queue_continue_playing),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.queue_continue_from_library),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = .76f),
                    )
                }
            }
            items(continuation, key = { "continuation:${it.id}" }) { track ->
                QueueTrackRow(track, onClick = { onContinuationTrack(track) })
            }
        }
    }
}

@Composable
private fun QueueSectionHeader(label: Int, clearLabel: Int, enabled: Boolean, onClear: () -> Unit) {
    val actionLabel = stringResource(clearLabel)
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })
        TextButton(onClick = onClear, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)
            .semantics { contentDescription = actionLabel }) {
            Text(stringResource(R.string.queue_clear),
                color = Color.White.copy(alpha = if (enabled) .88f else .48f))
        }
    }
}

@Composable
private fun QueueTrackRow(
    track: Song,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val reducedMotion = LocalPlayerReducedMotion.current
    val contentAlpha by animateFloatAsState(
        targetValue = if (pressed) .72f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else if (pressed) 65 else 140),
        label = "queue track press",
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f)
                .border(1.dp, if (focused) Color.White else Color.Transparent, MaterialTheme.shapes.small)
                .clickable(
                    interactionSource = interactions,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(vertical = 6.dp)
                .graphicsLayer { alpha = contentAlpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorialAlbumArt(track.albumArtUriString, track.title, Modifier.size(48.dp),
                shape = MaterialTheme.shapes.small, crossfade = false, targetSize = Size(160, 160))
            QueueTrackText(track, Modifier.weight(1f))
        }
        trailing()
    }
}

@Composable
private fun QueueTrackText(track: Song, modifier: Modifier, nowPlaying: Boolean = false) {
    Column(modifier) {
        Text(track.title,
            style = if (nowPlaying) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (nowPlaying) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(track.displayArtist,
            style = if (nowPlaying) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = .76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QueueTransport(
    songId: String,
    playing: Boolean,
    buffering: Boolean,
    position: () -> Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    onLyrics: () -> Unit,
    onOutput: () -> Unit,
    dismiss: () -> Unit,
    seed: Color,
    compact: Boolean,
) {
    HeroTimeline(songId, position, duration, onSeek, Modifier, audioInfo = null,
        buffering = buffering, reducedMotion = LocalPlayerReducedMotion.current)
    PlayerTransportControls(
        playing, onPrevious, onPlay, onNext,
        modifier = Modifier.padding(vertical = if (compact) 0.dp else 8.dp),
        compact = compact,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically) {
        PlayerFooterButton(
            painterResource(R.drawable.player_lyrics_quote), stringResource(R.string.lyrics),
            seed, onLyrics, isSelected = false,
        )
        PlayerFooterButton(
            rememberVectorPainter(Icons.Default.Cast), stringResource(R.string.queue_audio_output),
            seed, onOutput,
        )
        PlayerFooterButton(
            painterResource(R.drawable.player_queue_list), stringResource(R.string.queue_return_to_player),
            seed, dismiss, isSelected = true,
        )
    }
}

internal fun openQueueAudioOutput(context: Context) {
    if (Build.VERSION.SDK_INT >= 34 && MediaRouter2.getInstance(context).showSystemOutputSwitcher()) return

    try {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.queue_audio_output_unavailable, Toast.LENGTH_SHORT).show()
    }
}
