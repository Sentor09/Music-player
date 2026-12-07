package com.unshoo.pixelmusic.presentation.viewmodel

import androidx.media3.common.Player
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ArtworkPlaybackStateTest {
    @Test
    fun `artwork stays expanded while the next track buffers`() {
        assertTrue(StablePlayerState(isPlaying = false, playWhenReady = true,
            playbackState = Player.STATE_BUFFERING).artworkExpanded)
    }

    @Test
    fun `artwork remains small while paused even during buffering`() {
        assertFalse(StablePlayerState(isPlaying = false, playWhenReady = false,
            playbackState = Player.STATE_BUFFERING).artworkExpanded)
    }

    @Test
    fun `artwork returns to paused size after playback ends`() {
        assertFalse(StablePlayerState(isPlaying = false, playWhenReady = true,
            playbackState = Player.STATE_ENDED).artworkExpanded)
    }
}
