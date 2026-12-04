package com.unshoo.pixelmusic.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.unshoo.pixelmusic.ui.theme.EditorialDimensions
import com.unshoo.pixelmusic.ui.theme.EditorialSpacing
import com.unshoo.pixelmusic.ui.theme.PixelPlayerTheme

@Preview(name = "Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large text", showBackground = true, fontScale = 2f)
@Composable
internal fun EditorialGalleryPreview() {
    PixelPlayerTheme(darkTheme = isSystemInDarkTheme()) {
        Surface {
            Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                .padding(EditorialSpacing.medium), verticalArrangement = Arrangement.spacedBy(EditorialSpacing.small)) {
                var playing by remember { mutableStateOf(false) }
                var progress by remember { mutableFloatStateOf(.35f) }
                val title = "Midnight radio"
                val artist = "The Satellites"
                EditorialSectionHeader("Recently played", actionLabel = "See all", onAction = {})
                EditorialMediaRow(null, title, artist, {}, isPlaying = playing, onLongClick = {})
                Row(horizontalArrangement = Arrangement.spacedBy(EditorialSpacing.medium)) {
                    EditorialMediaCard(null, "Night drive", artist, {}, Modifier.weight(1f))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(EditorialSpacing.small)) {
                        EditorialAlbumArt(null, title, Modifier.size(EditorialDimensions.playbackButton))
                        EditorialGradientScrim(Modifier.fillMaxWidth().height(EditorialSpacing.section))
                        EditorialLoadingShimmer(Modifier.fillMaxWidth().height(EditorialSpacing.large))
                    }
                }
                EditorialMiniPlayer(null, title, artist, playing, { progress }, {}, { playing = !playing }, {})
                EditorialPlayPauseButton(playing, { playing = !playing })
                EditorialSeekBar(progress, { progress = it })
                EditorialEmptyState(Icons.Default.MusicNote, "No favorites yet", "Songs you favorite appear here.")
            }
        }
    }
}
