package com.unshoo.pixelmusic.presentation.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.unshoo.pixelmusic.presentation.components.EditorialMiniPlayer
import com.unshoo.pixelmusic.presentation.viewmodel.PlayerViewModel
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpring

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun ShellMiniPlayer(
    playerViewModel: PlayerViewModel,
    visible: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playback by playerViewModel.stablePlayerState.collectAsStateWithLifecycle()
    val song = playback.currentSong
    var hidden by rememberSaveable { mutableStateOf(false) }
    var lastSong by remember { mutableStateOf(song) }
    SideEffect { if (song != null) lastSong = song }
    val slide = spring<androidx.compose.ui.unit.IntOffset>(
        dampingRatio = EditorialSpring.dampingRatio, stiffness = EditorialSpring.stiffness
    )
    AnimatedVisibility(
        visible = visible && song != null && !hidden,
        modifier = modifier,
        enter = slideInVertically(slide) { it } + fadeIn(EditorialSpring),
        exit = slideOutVertically(slide) { it } + fadeOut(EditorialSpring)
    ) {
        val displayed = song ?: lastSong ?: return@AnimatedVisibility
        val position by playerViewModel.currentPlaybackPosition.collectAsStateWithLifecycle()
        val palette by playerViewModel.currentAlbumArtColorSchemePair.collectAsStateWithLifecycle()
        val artworkKey by playerViewModel.currentThemedAlbumArtUri.collectAsStateWithLifecycle()
        val artworkColor = palette?.dark?.primaryContainer
            ?.takeIf { !displayed.albumArtUriString.isNullOrBlank() && displayed.albumArtUriString == artworkKey }
        val targetColor = artworkColor?.let { lerp(it, Color.Black, 0.24f) }
            ?: MaterialTheme.colorScheme.surfaceContainerHigh
        val backgroundColor by animateColorAsState(
            targetValue = targetColor,
            animationSpec = if (LocalPlayerReducedMotion.current) snap() else tween(500, easing = FastOutSlowInEasing),
            label = "mini player artwork color"
        )
        val contentColor = if (artworkColor != null) Color.White else MaterialTheme.colorScheme.onSurface
        val openPlayer by rememberUpdatedState(onExpand)
        EditorialMiniPlayer(
            art = displayed.albumArtUriString,
            title = displayed.title,
            artist = displayed.artist,
            isPlaying = playback.isPlaying,
            progress = { if (displayed.duration > 0) position.toFloat() / displayed.duration else 0f },
            onExpand = onExpand,
            onPlayPause = playerViewModel::playPause,
            onNext = playerViewModel::nextSongFromMiniPlayer,
            seedColor = artworkColor ?: MaterialTheme.colorScheme.primary,
            contentColor = contentColor,
            containerColor = backgroundColor.copy(alpha = 0.96f),
            modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                var distance = 0f
                val threshold = EditorialDimensions.touchTarget.toPx()
                detectVerticalDragGestures(
                    onDragStart = { distance = 0f },
                    onDragEnd = {
                        if (distance < -threshold) openPlayer()
                        if (distance > threshold) hidden = true
                    }
                ) { change, delta ->
                    change.consume()
                    distance += delta
                }
            }
        )
    }
}

