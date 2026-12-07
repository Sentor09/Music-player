package com.unshoo.pixelmusic.presentation.components

import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.unshoo.pixelmusic.presentation.components.player.AtmosphereThumbnail
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.ui.theme.LocalAlbumColor

@Composable
fun EditorialAlbumArt(artUrl: Any?, title: String, modifier: Modifier = Modifier,
    placeholderSeed: Color = LocalAlbumColor.current, shape: Shape = MaterialTheme.shapes.large,
    crossfade: Boolean = true, placeholderIcon: Int? = null,
    keepPreviousWhileLoading: Boolean = false, targetSize: Size = Size(512, 512)) {
    Box(modifier.clip(shape).background(Brush.linearGradient(listOf(placeholderSeed.copy(alpha = .6f), MaterialTheme.colorScheme.surfaceContainerHigh)))) {
        OptimizedAlbumArt(uri = artUrl, title = title, modifier = Modifier.fillMaxSize().clearAndSetSemantics { },
            placeholderBackground = placeholderSeed.copy(alpha = .45f), crossfade = crossfade,
            placeholderIcon = placeholderIcon, keepPreviousWhileLoading = keepPreviousWhileLoading,
            targetSize = targetSize)
    }
}

@Composable
fun EditorialMediaRow(art: Any?, title: String, subtitle: String, onClick: (() -> Unit)?,
    modifier: Modifier = Modifier, isPlaying: Boolean = false, onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = EditorialSpacing.small, vertical = EditorialSpacing.small),
    trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
        .background(if (isPlaying) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
        .then(if (onClick == null) Modifier else Modifier.combinedClickable(role = Role.Button,
            onClickLabel = title, onClick = onClick, onLongClickLabel = stringResource(R.string.cd_player_more_options),
            onLongClick = onLongClick).semantics(mergeDescendants = true) { selected = isPlaying }).padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically) {
        EditorialAlbumArt(art, title, Modifier.size(EditorialDimensions.touchTarget), shape = MaterialTheme.shapes.small)
        Spacer(Modifier.width(EditorialSpacing.medium))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
fun EditorialMediaCard(art: Any?, title: String, subtitle: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, aspectRatio: Float = 1f, onLongClick: (() -> Unit)? = null) {
    Column(modifier.sizeIn(minWidth = EditorialDimensions.touchTarget, minHeight = EditorialDimensions.touchTarget)
        .combinedClickable(role = Role.Button, onClickLabel = title, onClick = onClick, onLongClick = onLongClick)) {
        EditorialAlbumArt(art, title, Modifier.fillMaxWidth().aspectRatio(aspectRatio))
        Spacer(Modifier.height(EditorialSpacing.small))
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun EditorialSectionHeader(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        if (actionLabel != null) TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

/** Artwork layer shared by collection headers; the host supplies its existing collapsing chrome. */
@Composable
fun EditorialDetailArt(art: Any?, title: String, modifier: Modifier = Modifier, artist: Boolean = false) {
    val surface = MaterialTheme.colorScheme.surface
    Box(modifier.clip(MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
        val context = LocalContext.current
        val backdrop = remember(context, art) {
            ImageRequest.Builder(context).data(art).size(96).allowHardware(false)
                .transformations(AtmosphereThumbnail).build()
        }
        AsyncImage(backdrop, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        EditorialGradientScrim(Modifier.matchParentSize(), colors = listOf(surface.copy(alpha = .3f), surface.copy(alpha = .92f)))
        EditorialAlbumArt(art, title, Modifier.padding(vertical = EditorialSpacing.small)
            .size(if (artist) EditorialDimensions.artistArt else EditorialDimensions.detailArt),
            shape = if (artist) androidx.compose.foundation.shape.CircleShape else MaterialTheme.shapes.large,
            targetSize = Size(1024, 1024))
        EditorialGradientScrim(Modifier.matchParentSize(), colors = listOf(Color.Transparent, Color.Transparent, surface.copy(alpha = .96f)))
    }
}

@Composable
fun EditorialCollectionActions(enabled: Boolean, onPlay: () -> Unit, onShuffle: () -> Unit,
    onFavoriteTracks: () -> Unit, onQueue: () -> Unit) {
    FlowRow(Modifier.fillMaxWidth().padding(vertical = EditorialSpacing.small), horizontalArrangement = Arrangement.spacedBy(EditorialSpacing.small)) {
        Button(onClick = onPlay, enabled = enabled) { Text("Play") }
        FilledTonalButton(onClick = onShuffle, enabled = enabled) { Text("Shuffle") }
        TextButton(enabled = enabled, onClick = onFavoriteTracks) {
            Text("Favorite tracks")
        }
        var menu by remember { mutableStateOf(false) }
        Box {
            IconButton(enabled = enabled, onClick = { menu = true }) {
                Icon(androidx.compose.material.icons.Icons.Default.MoreVert, "Collection options")
            }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Add tracks to queue") }, onClick = { menu = false; onQueue() })
            }
        }
    }
}
