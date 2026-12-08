package com.unshoo.pixelmusic.presentation.components

import android.graphics.drawable.Drawable
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.subcomps.PlayingEqIcon
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.utils.LocalArtworkUri
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal val CollectionDetailSurface = Color(0xFF030303)
internal val CollectionDetailControlSurface = Color(0xFF242424)
internal val CollectionDetailSecondary = Color.White.copy(alpha = .68f)
internal val CollectionDetailToolbarHeight = 64.dp
internal const val CollectionDetailCompactThreshold = .9f
private const val CollectionDetailToolbarFadeMillis = 180

@Composable
internal fun CollectionDetailHeader(
    songs: List<Song>,
    title: String,
    metadata: String? = null,
    verifiedCovers: List<Drawable>,
    artwork: (@Composable BoxScope.() -> Unit)? = null,
    description: String? = null,
    actions: (@Composable () -> Unit)? = null,
) {
    Column {
        if (artwork != null) {
            CollectionHeaderArtwork(CollectionDetailSurface, artwork)
        } else if (songs.isEmpty()) {
            Spacer(Modifier.statusBarsPadding().height(64.dp))
        } else {
            CollectionCollage(CollectionDetailSurface, verifiedCovers)
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = EditorialSpacing.screen, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.White,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                pluralStringResource(R.plurals.presentation_batch_f_n_songs, songs.size, songs.size),
                style = MaterialTheme.typography.bodyMedium,
                color = CollectionDetailSecondary,
                textAlign = TextAlign.Center,
            )
            if (metadata != null) {
                Text(metadata, style = MaterialTheme.typography.bodySmall,
                    color = CollectionDetailSecondary, textAlign = TextAlign.Center)
            }
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    description, style = MaterialTheme.typography.bodyMedium,
                    color = CollectionDetailSecondary, textAlign = TextAlign.Center,
                )
            }
            if (actions != null) {
                Spacer(Modifier.height(16.dp))
                actions()
            }
        }
    }
}

@Composable
internal fun CollectionPlaybackActions(
    playLabel: String,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    leadingActions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingActions()
        Spacer(Modifier.weight(1f))
        CollectionSecondaryAction(Icons.Rounded.Shuffle, stringResource(R.string.shortcut_shuffle_short), onShuffle)
        CollectionPlayAction(playLabel, onPlay)
    }
}

@Composable
internal fun CollectionPlayAction(label: String, onClick: () -> Unit) {
    FilledIconButton(
        modifier = Modifier.size(56.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Color.White, contentColor = CollectionDetailSurface,
        ),
        onClick = onClick,
    ) {
        Icon(Icons.Rounded.PlayArrow, label, Modifier.size(30.dp))
    }
}

@Composable
internal fun CollectionTrackRow(
    song: Song,
    trackNumber: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) CollectionDetailControlSurface else Color.Transparent)
            .clickable(onClick = onPlay)
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
            if (isCurrent && isPlaying) {
                PlayingEqIcon(Modifier.size(16.dp), color = Color.White)
            } else {
                Text(trackNumber.toString(), style = MaterialTheme.typography.bodyMedium,
                    color = CollectionDetailSecondary)
            }
        }
        EditorialAlbumArt(song.albumArtUriString, song.title, Modifier.size(48.dp),
            shape = MaterialTheme.shapes.small)
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
            Text(song.title, style = MaterialTheme.typography.bodyLarge, color = Color.White,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${song.displayArtist} · ${DateUtils.formatElapsedTime(song.duration / 1000)}",
                style = MaterialTheme.typography.bodyMedium, color = CollectionDetailSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) {
            trailing()
        } else {
            IconButton(onClick = onMore) {
                Icon(Icons.Default.MoreVert, stringResource(R.string.cd_player_more_options),
                    tint = CollectionDetailSecondary)
            }
        }
    }
}

@Composable
internal fun BoxScope.CollectionDetailChrome(
    surfaceColor: Color,
    listState: LazyListState,
    compactTitle: String?,
    toolbarActions: @Composable RowScope.() -> Unit = {},
    onBack: () -> Unit,
) {
    val density = LocalDensity.current
    val toolbarBottomPx = WindowInsets.statusBars.getTop(density) +
        with(density) { CollectionDetailToolbarHeight.roundToPx() }
    val headerScrolledAway by remember(listState, toolbarBottomPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                true
            } else {
                val header = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }
                header != null && header.offset + header.size <= toolbarBottomPx
            }
        }
    }
    Box(
        Modifier.fillMaxWidth().align(Alignment.BottomCenter).height(80.dp)
            .background(Brush.verticalGradient(
                listOf(Color.Transparent, surfaceColor.copy(alpha = .5f), surfaceColor),
            )),
    )
    Box(
        Modifier.fillMaxWidth().align(Alignment.TopCenter).height(50.dp)
            .background(Brush.verticalGradient(listOf(surfaceColor.copy(alpha = .5f), Color.Transparent))),
    )
    CollectionDetailToolbar(
        surfaceColor = surfaceColor,
        title = compactTitle,
        collapsed = headerScrolledAway,
        onBack = onBack,
        modifier = Modifier.align(Alignment.TopCenter),
        actions = toolbarActions,
    )
}

@Composable
internal fun CollectionDetailToolbar(
    surfaceColor: Color,
    title: String?,
    collapsed: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    backButtonColor: Color = Color.Black.copy(alpha = .44f),
    actions: @Composable RowScope.() -> Unit = {},
) {
    val showCompactTitle = title != null && collapsed
    val toolbarAlpha = animateFloatAsState(
        targetValue = if (showCompactTitle) 1f else 0f,
        animationSpec = tween(CollectionDetailToolbarFadeMillis),
        label = "Collection toolbar",
    )
    Row(
        modifier = modifier.fillMaxWidth()
            .drawBehind { drawRect(surfaceColor, alpha = toolbarAlpha.value) }
            .statusBarsPadding().height(CollectionDetailToolbarHeight)
            .padding(start = 10.dp, end = EditorialSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledIconButton(
            onClick = onBack,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = backButtonColor.copy(alpha = backButtonColor.alpha * (1f - toolbarAlpha.value)),
                contentColor = contentColor,
            ),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.auth_cd_back))
        }
        Column(Modifier.weight(1f)) {
            if (title != null) {
                AnimatedVisibility(
                    visible = showCompactTitle,
                    enter = fadeIn(tween(CollectionDetailToolbarFadeMillis)),
                    exit = fadeOut(tween(CollectionDetailToolbarFadeMillis)),
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(start = 8.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        actions()
    }
}

// Several local artwork URIs are assigned before the app knows if a cover can be decoded.
@Composable
internal fun rememberCollectionCoverArt(
    songs: List<Song>,
    targetSize: Size = Size(512, 512),
): List<Drawable> {
    val context = LocalContext.current
    val candidates = remember(songs) {
        songs.mapNotNull { it.albumArtUriString?.takeIf(String::isNotBlank) }.distinct()
    }
    return key(context, candidates, targetSize) {
        produceState(emptyList<Drawable>()) {
            val selected = mutableListOf<Drawable>()
            for (batch in candidates.asSequence().chunked(4)) {
                val loaded = coroutineScope {
                    batch.map { uri ->
                        async {
                            val cacheKey = albumArtMemoryCacheKey(uri, targetSize)
                            val request = ImageRequest.Builder(context)
                                .data(uri)
                                .size(targetSize)
                                .memoryCacheKey("${cacheKey}:${CollectionArtworkCrop.cacheKey}")
                                .allowHardware(false)
                                .transformations(CollectionArtworkCrop)
                                .diskCachePolicy(
                                    if (LocalArtworkUri.isLocalArtworkUri(uri)) CachePolicy.DISABLED
                                    else CachePolicy.ENABLED,
                                )
                                .build()
                            (context.imageLoader.execute(request) as? SuccessResult)?.drawable
                        }
                    }.awaitAll()
                }
                selected.addAll(loaded.filterNotNull().take(4 - selected.size))
                if (selected.size == 4) break
            }
            value = selected.toList()
        }.value
    }
}

@Composable
private fun CollectionCollage(surfaceColor: Color, verifiedCovers: List<Drawable>) {
    CollectionHeaderArtwork(surfaceColor) {
        CollectionArtworkTiles(verifiedCovers, Modifier.fillMaxSize())
    }
}

@Composable
internal fun CollectionArtworkTiles(verifiedCovers: List<Drawable>, modifier: Modifier) {
        Column(modifier) {
            repeat(2) { row ->
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    repeat(2) { column ->
                        val slot = row * 2 + column
                        val tile = Modifier.weight(1f).fillMaxSize()
                        if (verifiedCovers.isNotEmpty()) {
                            EditorialAlbumArt(
                                artUrl = rememberDrawablePainter(verifiedCovers[slot % verifiedCovers.size]),
                                title = "",
                                modifier = tile,
                                shape = RectangleShape,
                                crossfade = false,
                            )
                        } else {
                            Box(tile.background(CollectionDetailControlSurface))
                        }
                    }
                }
            }
        }
}

@Composable
private fun CollectionHeaderArtwork(surfaceColor: Color, artwork: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().aspectRatio(1.22f)) {
        artwork()
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.48f),
            0.25f to Color.Transparent,
            0.52f to Color.Transparent,
            0.88f to surfaceColor.copy(alpha = 0.86f),
            1f to surfaceColor,
        )))
    }
}

@Composable
internal fun CollectionSecondaryAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = CollectionDetailControlSurface,
            contentColor = Color.White,
        ),
        onClick = onClick,
    ) {
        Icon(icon, contentDescription = label)
    }
}
