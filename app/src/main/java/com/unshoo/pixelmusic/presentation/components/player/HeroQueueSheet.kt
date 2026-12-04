package com.unshoo.pixelmusic.presentation.components.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.unshoo.pixelmusic.R
import com.unshoo.pixelmusic.data.model.Song
import com.unshoo.pixelmusic.presentation.components.EditorialAlbumArt
import com.unshoo.pixelmusic.presentation.components.rememberModalSheetState
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeroQueueSheet(queue: List<Song>, currentIndex: Int?, dismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = EditorialSpacing.screen)) {
            Text(stringResource(R.string.presentation_batch_g_player_cd_queue), style = MaterialTheme.typography.headlineSmall)
            if (queue.isEmpty()) Text(stringResource(R.string.presentation_batch_e_queue_empty))
            LazyColumn(state = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex ?: 0),
                contentPadding = PaddingValues(vertical = EditorialSpacing.medium)) {
                itemsIndexed(queue) { index, song ->
                    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { selected = index == currentIndex }
                        .padding(vertical = EditorialSpacing.small), verticalAlignment = Alignment.CenterVertically) {
                        EditorialAlbumArt(song.albumArtUriString, song.title, Modifier.size(EditorialDimensions.miniArtwork))
                        Spacer(Modifier.width(EditorialSpacing.medium))
                        Column {
                            Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (index == currentIndex) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                            Text(song.artist, style = MaterialTheme.typography.bodySmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

