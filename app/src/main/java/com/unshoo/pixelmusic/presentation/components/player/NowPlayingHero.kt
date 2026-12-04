package com.unshoo.pixelmusic.presentation.components.player

import android.graphics.Bitmap
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import com.unshoo.pixelmusic.R
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.*
import com.unshoo.pixelmusic.ui.theme.EditorialColors
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing

// Coil caches the low-pass thumbnail by artwork identity. Scaling the filtered
// bitmap to the fixed viewport keeps blur work out of scrolling and playback frames.
internal object AtmosphereThumbnail : Transformation {
    override val cacheKey = "player-atmosphere-v1"
    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val small = Bitmap.createScaledBitmap(input, 8, 8, true)
        return Bitmap.createScaledBitmap(small, 80, 80, true)
    }
}

@Composable
internal fun NowPlayingHero(
    song: Song, albumColors: Boolean, seed: Color, playing: Boolean, favorite: Boolean,
    shuffle: Boolean, repeatMode: Int, position: () -> Long, duration: Long, onCollapse: () -> Unit,
    onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit,
    onSeek: (Long) -> Unit, onFavorite: () -> Unit, onShuffle: () -> Unit,
    onRepeat: () -> Unit, onArtist: () -> Unit, onAlbum: () -> Unit,
    sheetOpen: Boolean, onQueue: () -> Unit, onLyrics: () -> Unit, onBookmark: () -> Unit,
    onEqualizer: () -> Unit, audioInfo: String?, onManageQueue: () -> Unit
) {
    val context = LocalContext.current
    val inputMode = androidx.compose.ui.platform.LocalInputModeManager.current
    val queueFocus = remember { FocusRequester() }
    val lyricsFocus = remember { FocusRequester() }
    var returnFocus by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(sheetOpen) {
        if (!sheetOpen) {
            returnFocus?.requestFocus()
            returnFocus = null
        }
    }
    val art = song.albumArtUriString
    val backdrop = remember(context, art) {
        ImageRequest.Builder(context).data(art).size(96).allowHardware(false)
            .transformations(AtmosphereThumbnail).build()
    }
    val violet = EditorialColors.fallbackSeed
    var menu by remember(song.id) { mutableStateOf(false) }
    val ink = if (albumColors) Color.White else MaterialTheme.colorScheme.onSurface
    val activeTint = if (albumColors) androidx.compose.ui.graphics.lerp(seed, Color.White, .72f) else MaterialTheme.colorScheme.primary
    val secondary = if (albumColors) Color.White.copy(alpha = .8f) else MaterialTheme.colorScheme.onSurfaceVariant
    var heroLayout by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var seekBounds by remember { mutableStateOf(Rect.Zero) }
    val scroll = rememberScrollState()
    val collapse by rememberUpdatedState(onCollapse)
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { heroLayout = it }.pointerInput(scroll) {
        val threshold = 72.dp.toPx()
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val atTop = scroll.value == 0 && !seekBounds.contains(first.position)
            var last = first
            var horizontal = false
            do {
                val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == first.id } ?: break
                last = change
                val delta = last.position - first.position
                if (abs(delta.x) > viewConfiguration.touchSlop && abs(delta.x) > abs(delta.y)) horizontal = true
            } while (last.pressed)
            val delta = last.position - first.position
            if (atTop && !horizontal && delta.y > threshold && delta.y > abs(delta.x) * 1.5f) collapse()
        }
    }.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        if (albumColors) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(violet, Color.Black, violet.copy(alpha = .42f)))))
            AsyncImage(model = backdrop, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(remember { ColorMatrix().apply { setToSaturation(1.4f) } }))
            EditorialGradientScrim(Modifier.fillMaxSize(), colors = listOf(Color.Black.copy(alpha = .66f),
                Color.Black.copy(alpha = .68f), Color.Black.copy(alpha = .66f)))
        }
        val artworkSize = minOf(maxWidth - 56.dp, maxHeight * .39f).coerceAtLeast(1.dp)
        CompositionLocalProvider(LocalContentColor provides ink) {
            Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(scroll)
                .padding(horizontal = EditorialSpacing.screen), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EditorialSpacing.small)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    HeroButton(Icons.Default.KeyboardArrowDown, stringResource(R.string.presentation_batch_g_player_cd_collapse), onCollapse)
                    Text(stringResource(R.string.setcat_now_playing), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    HeroButton(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, stringResource(R.string.cd_favorite), onFavorite,
                        state = stringResource(if (favorite) R.string.label_on else R.string.label_off))
                    Box {
                        HeroButton(Icons.Default.MoreVert, stringResource(R.string.cd_player_more_options), { menu = true })
                        DropdownMenu(menu, { menu = false }) {
                            listOf(stringResource(R.string.hero_open_album) to onAlbum, stringResource(R.string.audio_bookmarks_cd_add) to onBookmark,
                                stringResource(R.string.settings_category_equalizer_title) to onEqualizer, stringResource(R.string.hero_manage_queue) to onManageQueue).forEach { (name, action) ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { menu = false; action() })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(EditorialSpacing.small))
                EditorialAlbumArt(art, song.title, Modifier.size(artworkSize)
                    .pointerInput(Unit) {
                        var distance = 0f
                        val threshold = 56.dp.toPx()
                        detectHorizontalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                            if (distance < -threshold) next()
                            else if (distance > threshold) previous()
                        }) { change, dx -> change.consume(); distance += dx }
                    }
                    .drawBehind { if (albumColors) drawCircle(brush = Brush.radialGradient(
                        listOf(seed.copy(alpha = .55f), Color.Transparent), radius = size.width * .73f),
                        radius = size.width * .73f) },
                    placeholderSeed = if (albumColors) violet else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(28.dp),
                    crossfade = !com.unshoo.pixelmusic.presentation.navigation.LocalPlayerReducedMotion.current)
                Spacer(Modifier.height(EditorialSpacing.medium))
                Column(Modifier.fillMaxWidth()) {
                    Text(song.title, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.heightIn(min = 48.dp).clickable(onClickLabel = stringResource(R.string.hero_open_artist), onClick = onArtist),
                        contentAlignment = Alignment.CenterStart) {
                        Text(song.artist, style = MaterialTheme.typography.titleMedium, color = secondary)
                    }
                }
                HeroTimeline(song.id, position, duration, onSeek, Modifier.onGloballyPositioned { slider ->
                    heroLayout?.takeIf { it.isAttached }?.let { seekBounds = it.localBoundingBoxOf(slider) }
                })
                if (audioInfo != null) Text(audioInfo, style = MaterialTheme.typography.labelSmall, color = secondary)
                Row(Modifier.fillMaxWidth().semantics { isTraversalGroup = true }, horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    HeroButton(Icons.Default.Shuffle, stringResource(R.string.action_shuffle), onShuffle, if (shuffle) activeTint else ink,
                        stringResource(if (shuffle) R.string.label_on else R.string.label_off), order = 1f)
                    HeroButton(Icons.Default.SkipPrevious, stringResource(R.string.previous_track), onPrevious)
                    EditorialPlayPauseButton(playing, onPlay)
                    HeroButton(Icons.Default.SkipNext, stringResource(R.string.next_track), onNext)
                    HeroButton(if (repeatMode == 1) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        stringResource(R.string.cd_repeat), onRepeat, if (repeatMode != 0) activeTint else ink,
                        stringResource(when (repeatMode) { 1 -> R.string.hero_repeat_one; 2 -> R.string.hero_repeat_all; else -> R.string.label_off }), order = 2f)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(modifier = Modifier.focusRequester(lyricsFocus), onClick = {
                        if (inputMode.inputMode == InputMode.Keyboard) returnFocus = lyricsFocus
                        onLyrics()
                    }) { Text(stringResource(R.string.lyrics), color = ink) }
                    TextButton(modifier = Modifier.focusRequester(queueFocus), onClick = {
                        if (inputMode.inputMode == InputMode.Keyboard) returnFocus = queueFocus
                        onQueue()
                    }) { Text(stringResource(R.string.presentation_batch_g_player_cd_queue), color = ink) }
                }
            }
        }
    }
}

@Composable
private fun HeroButton(icon: ImageVector, label: String, click: () -> Unit, tint: Color = LocalContentColor.current, state: String? = null, order: Float = 0f) {
    IconButton(onClick = click, modifier = Modifier.semantics { traversalIndex = order; if (state != null) stateDescription = state }) { Icon(icon, label, tint = tint) }
}

@Composable
private fun HeroTimeline(id: String, position: () -> Long, duration: Long, seek: (Long) -> Unit, modifier: Modifier) {
    var dragging by remember(id) { mutableStateOf<Float?>(null) }
    val total = duration.coerceAtLeast(0L)
    val now = dragging?.let { (it * total).toLong() } ?: position().coerceIn(0, total)
    EditorialSeekBar(dragging ?: if (total > 0) now.toFloat() / total else 0f,
        onSeek = { dragging = it }, modifier = modifier, onSeekFinished = {
            dragging?.let { seek((it * total).toLong()) }
            dragging = null
        })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(clockTime(now), style = MaterialTheme.typography.labelSmall)
        Text("−" + clockTime(duration - now), style = MaterialTheme.typography.labelSmall)
    }
}

private fun clockTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

