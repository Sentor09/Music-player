package com.unshoo.pixelmusic.presentation.components.player

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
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
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import com.unshoo.pixelmusic.R
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.*
import com.unshoo.pixelmusic.ui.theme.EditorialColors
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.presentation.navigation.LocalPlayerReducedMotion
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

// Coil caches the low-pass thumbnail by artwork identity. Scaling the filtered
// bitmap to the fixed viewport keeps blur work out of scrolling and playback frames.
internal object AtmosphereThumbnail : Transformation {
    override val cacheKey = "player-atmosphere-v1"
    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val small = Bitmap.createScaledBitmap(input, 8, 8, true)
        return Bitmap.createScaledBitmap(small, 80, 80, true)
    }
}

private data class ArtworkTransition(val song: Song, val direction: Int)
private val PlayerArtworkSize = Size(1024, 1024)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NowPlayingHero(
    song: Song, nextArtworkSong: Song?, previousArtworkSong: Song?,
    albumColors: Boolean, seed: Color, playing: Boolean, artworkExpanded: Boolean, buffering: Boolean, favorite: Boolean,
    shuffle: Boolean, repeatMode: Int, position: () -> Long, duration: Long, onCollapse: () -> Unit,
    onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit,
    onSeek: (Long) -> Unit, onFavorite: () -> Unit, onShuffle: () -> Unit,
    onRepeat: () -> Unit, onArtist: () -> Unit, onAlbum: () -> Unit,
    sheetOpen: Boolean, onQueue: () -> Unit, onLyrics: () -> Unit, onBookmark: () -> Unit,
    onEqualizer: () -> Unit, audioInfo: String?, onManageQueue: () -> Unit
) {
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
    val context = LocalContext.current
    DisposableEffect(context, nextArtworkSong?.albumArtUriString, previousArtworkSong?.albumArtUriString) {
        val preloads = listOfNotNull(nextArtworkSong?.albumArtUriString, previousArtworkSong?.albumArtUriString)
            .filter { it.isNotBlank() }.distinct().map { art ->
                context.imageLoader.enqueue(ImageRequest.Builder(context).data(art).size(PlayerArtworkSize)
                    .memoryCacheKey(albumArtMemoryCacheKey(art, PlayerArtworkSize)).build())
            }
        onDispose { preloads.forEach { it.dispose() } }
    }
    var artworkDirection by remember { mutableIntStateOf(1) }
    var displayedArtwork by remember { mutableStateOf(ArtworkTransition(song, 1)) }
    var swipeTarget by remember { mutableStateOf<Song?>(null) }
    val swipeOffset = remember { Animatable(0f) }
    val swipeScope = rememberCoroutineScope()
    LaunchedEffect(song.id, song.albumArtUriString) {
        val nextSong = song
        val direction = artworkDirection
        val completedSwipe = swipeTarget?.id == nextSong.id
        displayedArtwork = ArtworkTransition(nextSong, if (completedSwipe) 0 else direction)
        if (completedSwipe) {
            swipeOffset.snapTo(0f)
            swipeTarget = null
        }
        artworkDirection = 1
    }
    LaunchedEffect(displayedArtwork.song.id, song.id, swipeTarget?.id) {
        if (displayedArtwork.song.id != song.id && swipeTarget == null) {
            delay(1600)
            displayedArtwork = ArtworkTransition(song, 0)
        }
    }
    val violet = EditorialColors.fallbackSeed
    var menu by remember(song.id) { mutableStateOf(false) }
    val ink = Color.White
    val reducedMotion = LocalPlayerReducedMotion.current
    val artworkScale by animateFloatAsState(
        targetValue = if (artworkExpanded) 1.18f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(350, easing = FastOutSlowInEasing),
        label = "playback artwork size"
    )
    val activeTint = Color.White
    val secondary = Color.White.copy(alpha = .65f)
    var heroLayout by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var seekBounds by remember { mutableStateOf(Rect.Zero) }
    val scroll = rememberScrollState()
    val collapse by rememberUpdatedState(onCollapse)
    val next by rememberUpdatedState({
        artworkDirection = 1
        if (swipeTarget == null && nextArtworkSong != null && !reducedMotion) {
            displayedArtwork = ArtworkTransition(nextArtworkSong, 1)
        }
        onNext()
    })
    val previous by rememberUpdatedState({
        artworkDirection = -1
        if (swipeTarget == null && previousArtworkSong != null && !reducedMotion) {
            displayedArtwork = ArtworkTransition(previousArtworkSong, -1)
        }
        onPrevious()
    })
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
        PlayerAtmosphere(if (albumColors) seed else MaterialTheme.colorScheme.primary, reducedMotion)
        val artworkSize = minOf(maxWidth - 96.dp, maxHeight * .34f).coerceAtLeast(1.dp)
        val artworkPageWidth = with(LocalDensity.current) { (artworkSize + 16.dp).toPx() }
        val compact = maxHeight < 700.dp
        CompositionLocalProvider(LocalContentColor provides ink) {
            Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(scroll)
                .padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(48.dp).clickable(
                    onClickLabel = stringResource(R.string.presentation_batch_g_player_cd_collapse), onClick = onCollapse),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.width(36.dp).height(4.dp).background(Color.White.copy(alpha = .4f), RoundedCornerShape(50)))
                }
                Spacer(Modifier.height(if (compact) 12.dp else 32.dp))
                Box(Modifier.size(artworkSize)
                    .graphicsLayer { scaleX = artworkScale; scaleY = artworkScale }
                    .pointerInput(nextArtworkSong?.id, previousArtworkSong?.id, reducedMotion) {
                        var distance = 0f
                        val threshold = 56.dp.toPx()
                        detectHorizontalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                            val target = if (distance < -threshold) nextArtworkSong else if (distance > threshold) previousArtworkSong else null
                            if (target != null && !reducedMotion) {
                                val direction = if (distance < 0) 1 else -1
                                swipeTarget = target
                                swipeScope.launch {
                                    swipeOffset.animateTo(-direction * artworkPageWidth, tween(250, easing = FastOutSlowInEasing))
                                    if (direction == 1) next() else previous()
                                    delay(1800)
                                    if (swipeTarget?.id == target.id) {
                                        swipeTarget = null
                                        swipeOffset.animateTo(0f, tween(250))
                                    }
                                }
                            } else {
                                swipeScope.launch { swipeOffset.animateTo(0f, tween(250)) }
                                if (reducedMotion && distance < -threshold) next()
                                else if (reducedMotion && distance > threshold) previous()
                            }
                        }, onDragCancel = { swipeScope.launch { swipeOffset.animateTo(0f, tween(250)) } }) { change, dx ->
                            change.consume()
                            distance += dx
                            if (!reducedMotion && swipeTarget == null) {
                                val min = if (nextArtworkSong != null) -artworkPageWidth else 0f
                                val max = if (previousArtworkSong != null) artworkPageWidth else 0f
                                val targetOffset = distance.coerceIn(min, max)
                                swipeScope.launch { swipeOffset.snapTo(targetOffset) }
                            }
                        }
                    }) {
                    val offset = swipeOffset.value
                    val preview = swipeTarget ?: if (offset < 0f) nextArtworkSong else previousArtworkSong
                    if (preview != null && offset != 0f && !reducedMotion) {
                        val side = if (offset < 0f) 1f else -1f
                        EditorialAlbumArt(preview.albumArtUriString, preview.title,
                            Modifier.fillMaxSize().graphicsLayer { translationX = offset + side * artworkPageWidth },
                            placeholderSeed = if (albumColors) violet else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp), crossfade = false, targetSize = PlayerArtworkSize)
                    }
                    Box(Modifier.fillMaxSize().graphicsLayer { translationX = offset }) {
                    if (reducedMotion) {
                        EditorialAlbumArt(displayedArtwork.song.albumArtUriString, displayedArtwork.song.title,
                            Modifier.fillMaxSize(), placeholderSeed = if (albumColors) violet else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp), crossfade = false, targetSize = PlayerArtworkSize)
                    } else {
                        AnimatedContent(
                            targetState = displayedArtwork,
                            contentKey = { it.song.id },
                            transitionSpec = {
                                val direction = targetState.direction
                                val duration = if (direction == 0) 0 else 350
                                slideInHorizontally(tween(duration, easing = FastOutSlowInEasing)) { it * direction }
                                    .togetherWith(slideOutHorizontally(tween(duration, easing = FastOutSlowInEasing)) { -it * direction })
                                    .using(SizeTransform(clip = false))
                            }, label = "track artwork transition"
                        ) { artwork ->
                            EditorialAlbumArt(artwork.song.albumArtUriString, artwork.song.title,
                                Modifier.fillMaxSize(), placeholderSeed = if (albumColors) violet else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp), crossfade = false, targetSize = PlayerArtworkSize)
                        }
                    }
                    }
                }
                Spacer(Modifier.height(if (compact) 32.dp else 64.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        PlayerScrollingText(song.title,
                            Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                            MaterialTheme.typography.titleLarge.copy(color = ink, fontWeight = FontWeight.SemiBold),
                            reducedMotion)
                        PlayerScrollingText(song.displayArtist,
                            Modifier.fillMaxWidth().clickable(
                                onClickLabel = stringResource(R.string.hero_open_artist), onClick = onArtist),
                            MaterialTheme.typography.titleMedium.copy(color = secondary), reducedMotion)
                    }
                    Surface(onClick = onFavorite, shape = androidx.compose.foundation.shape.CircleShape,
                        color = Color.White.copy(alpha = .18f), modifier = Modifier.size(40.dp)
                            .semantics { stateDescription = if (favorite) "On" else "Off" }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (favorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = stringResource(R.string.cd_favorite), tint = ink,
                                modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box {
                        Surface(onClick = { menu = true }, shape = androidx.compose.foundation.shape.CircleShape,
                            color = Color.White.copy(alpha = .18f), modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_player_more_options),
                                    tint = ink, modifier = Modifier.size(22.dp))
                            }
                        }
                        DropdownMenu(menu, { menu = false }) {
                            listOf(
                                (stringResource(R.string.action_shuffle) + if (shuffle) " · On" else "") to onShuffle,
                                (stringResource(R.string.cd_repeat) + when (repeatMode) { 1 -> " · 1"; 2 -> " · On"; else -> "" }) to onRepeat,
                                stringResource(R.string.hero_open_album) to onAlbum,
                                stringResource(R.string.audio_bookmarks_cd_add) to onBookmark,
                                stringResource(R.string.settings_category_equalizer_title) to onEqualizer,
                                stringResource(R.string.hero_manage_queue) to onManageQueue
                            ).forEach { (name, action) ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { menu = false; action() })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
                HeroTimeline(song.id, position, duration, onSeek, Modifier.onGloballyPositioned { slider ->
                    heroLayout?.takeIf { it.isAttached }?.let { seekBounds = it.localBoundingBoxOf(slider) }
                }, audioInfo, buffering, reducedMotion)
                Spacer(Modifier.height(if (compact) 20.dp else 36.dp))
                Row(Modifier.fillMaxWidth().semantics { isTraversalGroup = true },
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { previous() }, modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Rounded.FastRewind, contentDescription = stringResource(R.string.previous_track),
                            tint = ink, modifier = Modifier.size(44.dp))
                    }
                    IconButton(onClick = onPlay, modifier = Modifier.size(72.dp)) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.cd_pause else R.string.cd_play),
                            tint = ink, modifier = Modifier.size(56.dp))
                    }
                    IconButton(onClick = { next() }, modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Rounded.FastForward, contentDescription = stringResource(R.string.next_track),
                            tint = ink, modifier = Modifier.size(44.dp))
                    }
                }
                Spacer(Modifier.height(if (compact) 20.dp else 42.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(modifier = Modifier.focusRequester(lyricsFocus), onClick = {
                        if (inputMode.inputMode == InputMode.Keyboard) returnFocus = lyricsFocus
                        onLyrics()
                    }) { Icon(Icons.Default.FormatQuote, stringResource(R.string.lyrics), tint = secondary) }
                    IconButton(onClick = onEqualizer) {
                        Icon(Icons.Default.Equalizer, stringResource(R.string.settings_category_equalizer_title), tint = secondary)
                    }
                    IconButton(modifier = Modifier.focusRequester(queueFocus), onClick = {
                        if (inputMode.inputMode == InputMode.Keyboard) returnFocus = queueFocus
                        onQueue()
                    }) { Icon(Icons.Default.QueueMusic, stringResource(R.string.presentation_batch_g_player_cd_queue), tint = secondary) }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PlayerScrollingText(text: String, modifier: Modifier, style: androidx.compose.ui.text.TextStyle, reducedMotion: Boolean) {
    if (reducedMotion) {
        Text(text, modifier = modifier, style = style, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis)
    } else {
        AutoScrollingText(text = text, modifier = modifier, style = style,
            gradientEdgeColor = Color.White, gradientWidth = 14.dp)
    }
}

@Composable
private fun PlayerAtmosphere(seed: Color, reducedMotion: Boolean) {
    val animatedSeed by animateColorAsState(
        targetValue = seed, animationSpec = if (reducedMotion) snap() else tween(500),
        label = "artwork color transition"
    )
    val colors = remember(animatedSeed) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(animatedSeed.toArgb(), hsv)
        val saturation = hsv[1].coerceIn(.48f, .85f)
        listOf(
            Color.hsv(hsv[0], saturation, .26f),
            Color.hsv((hsv[0] + 28f) % 360f, saturation, .53f),
            Color.hsv((hsv[0] + 325f) % 360f, saturation, .50f)
        )
    }
    val phase = if (reducedMotion) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        rememberInfiniteTransition(label = "player atmosphere").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "ambient drift"
        )
    }
    Box(Modifier.fillMaxSize().drawBehind {
        val drift = phase.value
        drawRect(colors[0])
        drawRect(Brush.radialGradient(
            colors = listOf(colors[1], Color.Transparent),
            center = Offset(size.width * (-.25f + 1.5f * drift), size.height * (.2f + .45f * drift)),
            radius = size.maxDimension * .75f
        ))
        drawRect(Brush.radialGradient(
            colors = listOf(colors[2], Color.Transparent),
            center = Offset(size.width * (1.25f - 1.5f * drift), size.height * (.85f - .4f * drift)),
            radius = size.maxDimension * .75f
        ))
    })
}

@Composable
private fun HeroButton(icon: ImageVector, label: String, click: () -> Unit, tint: Color = LocalContentColor.current, state: String? = null, order: Float = 0f) {
    IconButton(onClick = click, modifier = Modifier.semantics { traversalIndex = order; if (state != null) stateDescription = state }) { Icon(icon, label, tint = tint) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeroTimeline(id: String, position: () -> Long, duration: Long, seek: (Long) -> Unit, modifier: Modifier, audioInfo: String?, buffering: Boolean, reducedMotion: Boolean) {
    var dragging by remember(id) { mutableStateOf<Float?>(null) }
    val total = duration.coerceAtLeast(0L)
    val now = dragging?.let { (it * total).toLong() } ?: position().coerceIn(0, total)
    Slider(
        value = dragging ?: if (total > 0) now.toFloat() / total else 0f,
        onValueChange = { dragging = it },
        onValueChangeFinished = { dragging?.let { seek((it * total).toLong()) }; dragging = null },
        modifier = modifier.fillMaxWidth().height(32.dp),
        thumb = {},
        track = { sliderState ->
            Box(Modifier.fillMaxWidth().height(6.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color.White.copy(alpha = .28f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(sliderState.value.coerceIn(0f, 1f))
                    .background(Color.White, androidx.compose.foundation.shape.CircleShape))
            }
        },
        colors = SliderDefaults.colors(activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = .28f))
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(clockTime(now), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .6f))
        Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            if (audioInfo != null || buffering) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = .12f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (buffering) {
                        val loadingLabel = stringResource(R.string.player_buffering)
                        if (reducedMotion) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = loadingLabel,
                                modifier = Modifier.size(14.dp), tint = Color.White.copy(alpha = .7f))
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp).semantics {
                                contentDescription = loadingLabel
                            }, color = Color.White.copy(alpha = .7f), strokeWidth = 1.5.dp)
                        }
                    } else {
                        Icon(Icons.Default.GraphicEq, contentDescription = null,
                            modifier = Modifier.size(14.dp), tint = Color.White.copy(alpha = .7f))
                    }
                    if (audioInfo != null) Text(audioInfo, style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = .7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Text("−" + clockTime(duration - now), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .6f))
    }
}

private fun clockTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

