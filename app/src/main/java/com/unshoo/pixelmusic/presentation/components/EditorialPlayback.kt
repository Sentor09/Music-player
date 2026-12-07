package com.unshoo.pixelmusic.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.ui.theme.EditorialSpring
import com.unshoo.pixelmusic.ui.theme.LocalAlbumColor

@Composable
fun EditorialPlayPauseButton(isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = EditorialDimensions.playbackButton) {
    val interaction = remember { MutableInteractionSource() }
    val playbackState = stringResource(if (isPlaying) R.string.presentation_batch_g_cast_playing else R.string.presentation_batch_g_cast_paused)
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .92f else 1f, EditorialSpring, label = "play button")
    FilledIconButton(onClick = onClick, modifier = modifier.size(size.coerceAtLeast(EditorialDimensions.touchTarget)).semantics { stateDescription = playbackState },
        shape = CircleShape, interactionSource = interaction) {
        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play), modifier = Modifier.size(EditorialDimensions.playbackIcon).graphicsLayer { scaleX = scale; scaleY = scale })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorialSeekBar(progress: Float, onSeek: (Float) -> Unit, modifier: Modifier = Modifier,
    onSeekFinished: (() -> Unit)? = null) {
    val seekLabel = stringResource(R.string.editorial_seek)
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Slider(
        value = progress.coerceIn(0f, 1f),
        onValueChange = { value ->
            if (onSeekFinished != null && (progress * 10).toInt() != (value * 10).toInt()) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onSeek(value)
        },
        modifier = modifier.semantics { contentDescription = seekLabel },
        interactionSource = interaction,
        thumb = {
            Box(Modifier.height(EditorialDimensions.touchTarget), contentAlignment = Alignment.Center) {
                SliderDefaults.Thumb(interactionSource = interaction)
            }
        },
        onValueChangeFinished = {
            onSeekFinished?.invoke()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    )
}

@Composable
fun EditorialMiniPlayer(art: Any?, title: String, artist: String, isPlaying: Boolean, progress: () -> Float,
    onExpand: () -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier,
    seedColor: Color = LocalAlbumColor.current,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    onPrevious: (() -> Unit)? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface) {
    val playbackState = stringResource(if (isPlaying) R.string.presentation_batch_g_cast_playing else R.string.presentation_batch_g_cast_paused)
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(containerColor)) {
        Row(Modifier.fillMaxWidth().height(62.dp).clickable(role = Role.Button, onClickLabel = stringResource(R.string.editorial_expand), onClick = onExpand).padding(horizontal = EditorialSpacing.small),
            verticalAlignment = Alignment.CenterVertically) {
            EditorialAlbumArt(art, title, Modifier.size(48.dp), placeholderSeed = seedColor, shape = RoundedCornerShape(4.dp), placeholderIcon = R.drawable.ic_missing_artwork)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }.padding(vertical = EditorialSpacing.small)) {
                AutoScrollingText(
                    text = title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge.copy(color = contentColor),
                    gradientEdgeColor = containerColor,
                    gradientWidth = 12.dp
                )
                Text(artist, style = MaterialTheme.typography.labelSmall, color = contentColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.SkipNext, tint = contentColor, contentDescription = stringResource(R.string.next_track))
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.semantics { stateDescription = playbackState }) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    tint = contentColor, contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play))
            }
        }
        // A passive track draws outside the controls' accessibility bounds.
        val trackColor = contentColor.copy(alpha = 0.25f)
        val progressColor = contentColor
        Canvas(Modifier.fillMaxWidth().height(EditorialDimensions.progressStroke)) {
            drawRect(trackColor)
            val width = size.width * progress().coerceIn(0f, 1f)
            val start = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - width else 0f
            drawRect(progressColor, androidx.compose.ui.geometry.Offset(start, 0f),
                androidx.compose.ui.geometry.Size(width, size.height))
        }
    }
}
