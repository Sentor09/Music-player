package com.unshoo.pixelmusic.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class PlaylistCoverPreset(val key: String, val colors: List<Color>) {
    PLUM("plum", listOf(Color(0xFF201932), Color(0xFF523378), Color(0xFF985C9F))),
    TIDE("tide", listOf(Color(0xFF0C2332), Color(0xFF075060), Color(0xFF249C91))),
    EMBER("ember", listOf(Color(0xFF3D2028), Color(0xFF8A3835), Color(0xFFCA704B))),
    MOSS("moss", listOf(Color(0xFF192923), Color(0xFF355945), Color(0xFF7E8C52))),
    INDIGO("indigo", listOf(Color(0xFF181D42), Color(0xFF354982), Color(0xFF667ECE))),
    INK("ink", listOf(Color(0xFF252333), Color(0xFF514754), Color(0xFF8C7385))),
    ;

    companion object {
        fun fromKey(key: String?): PlaylistCoverPreset? = entries.firstOrNull { it.key == key }
    }
}

@Composable
internal fun PlaylistPresetArtwork(
    preset: PlaylistCoverPreset,
    title: String,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    inset: Dp = 16.dp,
) {
    val background = remember(preset) { Brush.linearGradient(preset.colors) }
    Box(
        modifier.background(background).drawBehind {
            val center = Offset(size.width * .82f, size.height * .22f)
            drawCircle(Color.White.copy(alpha = .10f), size.minDimension * .34f, center)
            drawCircle(Color.White.copy(alpha = .10f), size.minDimension * .23f, center)
        },
    ) {
        if (showTitle && title.isNotBlank()) {
            Text(
                text = title,
                modifier = Modifier.align(Alignment.BottomStart).padding(inset),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = if (inset < 10.dp) 10.sp else 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
