package com.unshoo.pixelmusic.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import com.unshoo.pixelmusic.BuildConfig
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.player.PlayerArtworkSize
import com.unshoo.pixelmusic.presentation.components.scoped.FullPlayerVisualState

internal class ArtworkMorphState(
    val progress: Animatable<Float, AnimationVector1D>,
    val fullVisual: FullPlayerVisualState,
    val enabled: Boolean,
) {
    var root: LayoutCoordinates? = null
    var mini by mutableStateOf<Rect?>(null)
    var full by mutableStateOf<Rect?>(null)
    var artworkReady by mutableStateOf(false)

    fun recordMini(coordinates: LayoutCoordinates) {
        val parent = root ?: return
        if (parent.isAttached && coordinates.isAttached) {
            mini = parent.localBoundingBoxOf(coordinates, clipBounds = false)
        }
    }

    fun recordFull(coordinates: LayoutCoordinates) {
        val parent = root ?: return
        if (progress.value <= .01f || !parent.isAttached || !coordinates.isAttached) return
        val bounds = parent.localBoundingBoxOf(coordinates, clipBounds = false)
        full = bounds.translate(androidx.compose.ui.geometry.Offset(0f, -fullVisual.translationY))
    }

    fun isActive(): Boolean = enabled && artworkReady && mini != null && full != null &&
        progress.value > .001f && progress.value < .999f
}

internal val LocalArtworkMorph = staticCompositionLocalOf<ArtworkMorphState?> { null }

@Composable
internal fun ArtworkMorphOverlay(state: ArtworkMorphState, song: Song) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val art = song.albumArtUriString
    val request = remember(context, art) {
        coil.request.ImageRequest.Builder(context)
            .data(art)
            .size(PlayerArtworkSize)
            .memoryCacheKey(albumArtMemoryCacheKey(art, PlayerArtworkSize))
            .crossfade(false)
            .build()
    }
    val painter = coil.compose.rememberAsyncImagePainter(
        model = request,
        onLoading = { state.artworkReady = false },
        onSuccess = { state.artworkReady = true },
        onError = { state.artworkReady = false },
    )
    if (BuildConfig.PLAYER_TRACE_ENABLED) {
        LaunchedEffect(state) {
            snapshotFlow { state.progress.isRunning }.distinctUntilChanged().collectLatest { running ->
                if (running) {
                    var previous = 0L
                    while (true) {
                        withFrameNanos { frame ->
                            if (previous != 0L) android.os.Trace.setCounter("Player frame interval us", (frame - previous) / 1_000L)
                            previous = frame
                        }
                    }
                }
            }
        }
    }
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().zIndex(10f)) {
        if (BuildConfig.PLAYER_TRACE_ENABLED) android.os.Trace.beginSection("Player artwork draw")
        try {
        val start = state.mini
        val end = state.full
        if (start != null && end != null && state.isActive() &&
            end.width > 0f && end.height > 0f && painter.intrinsicSize.width > 0f &&
            painter.intrinsicSize.height > 0f
        ) {
            val fraction = state.progress.value.coerceIn(0f, 1f)
            val width = lerp(start.width, end.width, fraction)
            val height = lerp(start.height, end.height, fraction)
            val left = lerp(start.left, end.left, fraction)
            val top = lerp(start.top, end.top, fraction)
            val intrinsic = painter.intrinsicSize
            val cropScale = maxOf(width / intrinsic.width, height / intrinsic.height)
            val imageWidth = intrinsic.width * cropScale
            val imageHeight = intrinsic.height * cropScale
            val radius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx() * width / end.width)
            val path = androidx.compose.ui.graphics.Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(
                    rect = Rect(left, top, left + width, top + height),
                    cornerRadius = radius,
                ))
            }
            clipPath(path) {
                translate(
                    left = left + (width - imageWidth) / 2f,
                    top = top + (height - imageHeight) / 2f,
                ) {
                    with(painter) { draw(androidx.compose.ui.geometry.Size(imageWidth, imageHeight)) }
                }
            }
        }
        } finally {
            if (BuildConfig.PLAYER_TRACE_ENABLED) android.os.Trace.endSection()
        }
    }
}
