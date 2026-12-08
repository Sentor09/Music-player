package com.unshoo.pixelmusic.presentation.components.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.unshoo.pixelmusic.R

@Composable
internal fun PlayerTransportControls(
    playing: Boolean,
    onPrevious: () -> Unit,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val buttonSize = if (compact) 48.dp else 80.dp
    val skipSize = if (compact) 32.dp else 64.dp
    val playSize = if (compact) 32.dp else 76.dp
    Row(
        modifier.fillMaxWidth().semantics { isTraversalGroup = true },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(buttonSize)) {
            Icon(Icons.Rounded.FastRewind, stringResource(R.string.previous_track), Modifier.size(skipSize))
        }
        IconButton(onClick = onPlay, modifier = Modifier.size(buttonSize)) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (playing) R.string.cd_pause else R.string.cd_play),
                Modifier.size(playSize),
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(buttonSize)) {
            Icon(Icons.Rounded.FastForward, stringResource(R.string.next_track), Modifier.size(skipSize))
        }
    }
}
