package com.unshoo.pixelmusic.presentation.components.player

import android.graphics.Bitmap
import androidx.compose.animation.core.CubicBezierEasing
import com.unshoo.pixelmusic.presentation.components.LocalArtworkMorph
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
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

internal val PlayerArtworkSize = Size(1024, 1024)
private val QueueMorphEasing = CubicBezierEasing(.22f, .72f, .22f, 1f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NowPlayingHero(
    song: Song, nextArtworkSong: Song?, previousArtworkSong: Song?,
    albumColors: Boolean, seed: Color, playing: Boolean, artworkExpanded: Boolean, buffering: Boolean, favorite: Boolean,
    shuffle: Boolean, repeatMode: Int, position: () -> Long, duration: Long, onCollapse: () -> Unit,
    onPlay: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit,
    onSeek: (Long) -> Unit, onFavorite: () -> Unit, onShuffle: () -> Unit,
    onRepeat: () -> Unit, onArtist: () -> Unit, onAlbum: () -> Unit,
    sheetOpen: Boolean, queueOpen: Boolean, queueContent: @Composable (Modifier) -> Unit,
    lyricsContent: (@Composable () -> Unit)?,
    lyricsImmersive: Boolean,
    onQueue: () -> Unit, onLyrics: () -> Unit, onOutput: () -> Unit, onBookmark: () -> Unit,
    onEqualizer: () -> Unit, audioInfo: String?, onManageQueue: () -> Unit
) {
    val morph = LocalArtworkMorph.current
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
    var swipeTarget by remember { mutableStateOf<Song?>(null) }
    val swipeOffset = remember { Animatable(0f) }
    val swipeScope = rememberCoroutineScope()
    LaunchedEffect(song.id) {
        if (swipeTarget?.id == song.id) {
            swipeOffset.snapTo(0f)
            swipeTarget = null
        }
    }
    val violet = EditorialColors.fallbackSeed
    var menu by remember(song.id) { mutableStateOf(false) }
    val ink = Color.White
    val playerSeed = if (albumColors) seed else MaterialTheme.colorScheme.primary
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
    var playerArtworkBounds by remember { mutableStateOf<Rect?>(null) }
    var queueArtworkBounds by remember { mutableStateOf<Rect?>(null) }
    val queueRequested = rememberUpdatedState(queueOpen)
    val queueProgress = animateFloatAsState(
        targetValue = if (queueOpen && playerArtworkBounds != null && queueArtworkBounds != null) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(200, easing = QueueMorphEasing),
        label = "queue artwork morph",
    )
    val showQueueContent by remember {
        derivedStateOf { queueRequested.value || queueProgress.value > 0f }
    }
    val scroll = rememberScrollState()
    val lyricsVisible by rememberUpdatedState(lyricsContent != null)
    val collapse by rememberUpdatedState(onCollapse)
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { heroLayout = it }.pointerInput(scroll) {
        val threshold = 72.dp.toPx()
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val atTop = !queueRequested.value && !lyricsVisible && scroll.value == 0 && !seekBounds.contains(first.position)
            var last = first
            var horizontal = false
            do {
                val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == first.id } ?: break
                last = change
                val delta = last.position - first.position
                if (abs(delta.x) > viewConfiguration.touchSlop && abs(delta.x) > abs(delta.y)) horizontal = true
            } while (last.pressed)
            val delta = last.position - first.position
            if (atTop && !queueRequested.value && !lyricsVisible && !horizontal && delta.y > threshold && delta.y > abs(delta.x) * 1.5f) collapse()
        }
    }.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        PlayerAtmosphere(playerSeed, reducedMotion)
        val artworkSize = minOf(maxWidth - 96.dp, maxHeight * .34f).coerceAtLeast(1.dp)
        val artworkPageWidth = with(LocalDensity.current) { (artworkSize + 16.dp).toPx() }
        val compact = maxHeight < 700.dp
        CompositionLocalProvider(LocalContentColor provides ink) {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 32.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (lyricsContent == null) Column(
                        modifier = Modifier.matchParentSize().verticalScroll(scroll, enabled = !showQueueContent)
                            .semantics { if (queueOpen) hideFromAccessibility() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.graphicsLayer { alpha = 1f - queueProgress.value }) {
                            PlayerCollapseHandle(onCollapse, reducedMotion)
                        }
                        Spacer(Modifier.height(if (compact) 12.dp else 32.dp))
                        Box(Modifier.size(artworkSize).onGloballyPositioned { artwork ->
                            heroLayout?.takeIf { it.isAttached }?.let {
                                playerArtworkBounds = it.localBoundingBoxOf(artwork, clipBounds = false)
                            }
                        }) {
                            Box(Modifier.fillMaxSize()
                                .graphicsLayer { scaleX = artworkScale; scaleY = artworkScale }
                                .onGloballyPositioned { morph?.recordFull(it) }
                                .graphicsLayer {
                                    if (morph?.isActive() == true ||
                                        (showQueueContent && queueArtworkBounds != null && playerArtworkBounds != null)) alpha = 0f
                                }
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
                                    EditorialAlbumArt(song.albumArtUriString, song.title,
                                        Modifier.fillMaxSize(), placeholderSeed = if (albumColors) violet else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp), crossfade = false,
                                        keepPreviousWhileLoading = true, targetSize = PlayerArtworkSize)
                                }
                            }
                        }
                        Spacer(Modifier.height(if (compact) 32.dp else 64.dp))
                        Row(Modifier.fillMaxWidth().graphicsLayer {
                            alpha = (1f - queueProgress.value * queueProgress.value).coerceIn(0f, 1f)
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                PlayerMetadataText(song.title,
                                    Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                                    MaterialTheme.typography.titleLarge.copy(color = ink, fontWeight = FontWeight.SemiBold))
                                PlayerMetadataText(song.displayArtist,
                                    Modifier.fillMaxWidth().clickable(
                                        onClickLabel = stringResource(R.string.hero_open_artist), onClick = onArtist),
                                    MaterialTheme.typography.titleMedium.copy(color = secondary))
                            }
                            PlayerMetadataAction(
                                icon = if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                label = stringResource(R.string.cd_favorite),
                                onClick = onFavorite,
                                modifier = Modifier.semantics { stateDescription = if (favorite) "On" else "Off" },
                                background = if (favorite) Color.White else Color.White.copy(alpha = .20f),
                                tint = if (favorite) lerp(playerSeed, Color.Black, .48f) else ink,
                            )
                            Spacer(Modifier.width(8.dp))
                            Box {
                                PlayerMetadataAction(
                                    icon = Icons.Rounded.MoreVert,
                                    label = stringResource(R.string.cd_player_more_options),
                                    onClick = { menu = true },
                                )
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
                    } else {
                        Box(Modifier.matchParentSize()) { lyricsContent() }
                    }
                    if (showQueueContent && lyricsContent == null) {
                        Box(
                            Modifier.matchParentSize()
                                .graphicsLayer { alpha = queueProgress.value }
                                .semantics { if (!queueOpen) hideFromAccessibility() }
                                .pointerInput(Unit) {
                                    // Keep taps over the queue away from the player content below it.
                                    awaitPointerEventScope {
                                        while (true) awaitPointerEvent()
                                    }
                                },
                        ) {
                            queueContent(Modifier.onGloballyPositioned { anchor ->
                                heroLayout?.takeIf { it.isAttached }?.let {
                                    queueArtworkBounds = it.localBoundingBoxOf(anchor, clipBounds = false)
                                }
                            })
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !lyricsImmersive,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(160)),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(140)),
                ) {
                    Column {
                        Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
                        HeroTimeline(song.id, position, duration, onSeek, Modifier.onGloballyPositioned { slider ->
                            heroLayout?.takeIf { it.isAttached }?.let { seekBounds = it.localBoundingBoxOf(slider) }
                        }, audioInfo.takeUnless { queueOpen }, buffering, reducedMotion)
                        Spacer(Modifier.height(if (compact) 12.dp else 28.dp))
                        PlayerTransportControls(playing, previous, onPlay, next)
                        Spacer(Modifier.height(if (compact) 6.dp else 28.dp))
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 21.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayerFooterButton(
                                painterResource(
                                    if (lyricsContent != null) R.drawable.player_lyrics_quote_filled
                                    else R.drawable.player_lyrics_quote
                                ),
                                stringResource(R.string.lyrics), playerSeed,
                                modifier = Modifier.focusRequester(lyricsFocus),
                                isSelected = sheetOpen && !queueOpen,
                                onClick = {
                                    if (inputMode.inputMode == InputMode.Keyboard) returnFocus = lyricsFocus
                                    onLyrics()
                                },
                            )
                            PlayerFooterButton(
                                rememberVectorPainter(Icons.Default.Cast), stringResource(R.string.queue_audio_output),
                                playerSeed, onOutput,
                            )
                            PlayerFooterButton(
                                painterResource(R.drawable.player_queue_list),
                                stringResource(if (queueOpen) R.string.queue_return_to_player else R.string.presentation_batch_g_player_cd_queue),
                                playerSeed, onQueue, modifier = Modifier.focusRequester(queueFocus), isSelected = queueOpen,
                            )
                        }
                        Spacer(Modifier.height(30.dp))
                    }
                }
            }

            if (showQueueContent && lyricsContent == null) {
                EditorialAlbumArt(
                    song.albumArtUriString, song.title,
                    Modifier.align(AbsoluteAlignment.TopLeft).size(artworkSize).graphicsLayer {
                        val start = playerArtworkBounds
                        val end = queueArtworkBounds
                        if (start == null || end == null || morph?.isActive() == true) {
                            alpha = 0f
                        } else {
                            val progress = queueProgress.value
                            val startSize = start.width * artworkScale
                            val startLeft = start.center.x - startSize / 2f
                            val startTop = start.center.y - startSize / 2f
                            transformOrigin = TransformOrigin(0f, 0f)
                            translationX = startLeft + (end.left - startLeft) * progress
                            translationY = startTop + (end.top - startTop) * progress
                            scaleX = (startSize + (end.width - startSize) * progress) / size.width
                            scaleY = scaleX
                        }
                    },
                    placeholderSeed = if (albumColors) violet else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp), crossfade = false,
                    keepPreviousWhileLoading = true, targetSize = PlayerArtworkSize,
                )
            }
        }
    }
}

@Composable
private fun PlayerCollapseHandle(onCollapse: () -> Unit, reducedMotion: Boolean) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val handleOpacity = animateFloatAsState(
        targetValue = when {
            pressed -> 0.95f
            focused -> 0.75f
            else -> 0.4f
        },
        animationSpec = if (reducedMotion || pressed) snap() else tween(120),
        label = "collapse handle highlight",
    )
    Box(
        modifier = Modifier.fillMaxWidth().height(48.dp).clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClickLabel = stringResource(R.string.presentation_batch_g_player_cd_collapse),
            onClick = onCollapse,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(width = 36.dp, height = 4.dp)
                .graphicsLayer { alpha = handleOpacity.value }
                .background(Color.White, RoundedCornerShape(percent = 50))
        )
    }
}

@Composable
private fun PlayerMetadataText(text: String, modifier: Modifier, style: androidx.compose.ui.text.TextStyle) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        minLines = 1,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun PlayerAtmosphere(seed: Color, reducedMotion: Boolean) {
    val animatedSeed = animateColorAsState(
        targetValue = seed, animationSpec = if (reducedMotion) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "artwork color transition"
    )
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
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(animatedSeed.value.toArgb(), hsv)
        val saturation = hsv[1].coerceIn(.48f, .85f)
        val colors = listOf(
            Color.hsv(hsv[0], saturation, .26f),
            Color.hsv((hsv[0] + 28f) % 360f, saturation, .53f),
            Color.hsv((hsv[0] + 325f) % 360f, saturation, .50f)
        )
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
private fun PlayerMetadataAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Color.White.copy(alpha = .20f),
    tint: Color = Color.White,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier.size(40.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(28.dp).background(background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, label, Modifier.size(20.dp), tint = tint)
            }
        }
    }
}

@Composable
private fun HeroButton(icon: ImageVector, label: String, click: () -> Unit, tint: Color = LocalContentColor.current, state: String? = null, order: Float = 0f) {
    IconButton(onClick = click, modifier = Modifier.semantics { traversalIndex = order; if (state != null) stateDescription = state }) { Icon(icon, label, tint = tint) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeroTimeline(id: String, position: () -> Long, duration: Long, seek: (Long) -> Unit, modifier: Modifier, audioInfo: String?, buffering: Boolean, reducedMotion: Boolean) {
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
    val labelStyle = MaterialTheme.typography.labelSmall
    // Allow for font scaling while keeping the row height independent of audio metadata.
    val infoRowHeight = with(LocalDensity.current) { labelStyle.lineHeight.toDp() }
        .coerceAtLeast(14.dp) + 6.dp
    Layout(
        modifier = Modifier.fillMaxWidth().height(infoRowHeight),
        content = {
            Text(clockTime(now), style = labelStyle, color = Color.White.copy(alpha = .6f), maxLines = 1)
            Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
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
                        if (audioInfo != null) Text(audioInfo, style = labelStyle,
                            color = Color.White.copy(alpha = .7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Text("−" + clockTime(duration - now), style = labelStyle, color = Color.White.copy(alpha = .6f), maxLines = 1)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val clockConstraints = constraints.copy(minWidth = 0, minHeight = 0, maxWidth = width / 3)
        val elapsed = measurables[0].measure(clockConstraints)
        val remaining = measurables[2].measure(clockConstraints)
        // Reserve equal space on both sides, even when the timecodes have different widths.
        val sideWidth = maxOf(elapsed.width, remaining.width)
        val badge = measurables[1].measure(clockConstraints.copy(maxWidth = width - sideWidth * 2))
        layout(width, height) {
            elapsed.placeRelative(0, (height - elapsed.height) / 2)
            badge.placeRelative((width - badge.width) / 2, (height - badge.height) / 2)
            remaining.placeRelative(width - remaining.width, (height - remaining.height) / 2)
        }
    }
}

private fun clockTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

