package com.unshoo.pixelmusic.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.ui.theme.LocalAlbumColor

@Composable
fun EditorialEmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(EditorialSpacing.section), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(EditorialDimensions.touchTarget))
        Spacer(Modifier.height(EditorialSpacing.medium))
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(EditorialSpacing.small))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) { Spacer(Modifier.height(EditorialSpacing.medium)); action() }
    }
}

@Composable
fun EditorialGradientScrim(modifier: Modifier = Modifier, seedColor: Color = LocalAlbumColor.current,
    colors: List<Color> = listOf(seedColor.copy(alpha = .45f), MaterialTheme.colorScheme.background)) {
    Box(modifier.background(Brush.verticalGradient(colors)))
}

@Composable
fun EditorialLoadingShimmer(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.editorial_loading)
    if (com.unshoo.pixelmusic.presentation.navigation.LocalPlayerReducedMotion.current) {
        Box(modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics { contentDescription = label })
        return
    }
    val transition = rememberInfiniteTransition(label = "Loading")
    val offset by transition.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "Highlight"
    )
    val colors = MaterialTheme.colorScheme
    Box(modifier.clip(MaterialTheme.shapes.medium).background(colors.surfaceContainerHigh)
        .drawBehind {
            val start = size.width * offset
            if (size.width > 0f) drawRect(Brush.horizontalGradient(
                listOf(Color.Transparent, colors.surfaceVariant, Color.Transparent),
                startX = start, endX = start + size.width
            ))
        }
        .semantics { contentDescription = label })
}
