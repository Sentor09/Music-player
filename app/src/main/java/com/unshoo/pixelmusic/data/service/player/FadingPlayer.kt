package com.unshoo.pixelmusic.data.service.player

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Wraps the session-facing player to fade in playback. Pausing is immediate so the
 * media session reports the requested state without bouncing the play/pause icon.
 *
 * The fade target is captured from the inner player at fade start: ReplayGain writes its
 * normalized volume directly on the engine's master player (not through this wrapper), so
 * tracking only wrapper-side [setVolume] calls would make every fade end at full volume and
 * defeat the normalization. [getVolume] reports the logical volume during a fade rather
 * than the transient mid-ramp value.
 */
class FadingPlayer(
    val innerPlayer: Player,
    private val scope: CoroutineScope,
) : ForwardingPlayer(innerPlayer) {

    private var fadeJob: Job? = null
    // Volume the player should sit at when no fade is running.
    private var logicalVolume = innerPlayer.volume

    override fun setVolume(volume: Float) {
        logicalVolume = volume
        if (fadeJob?.isActive != true) {
            super.setVolume(volume)
        }
    }

    override fun getVolume(): Float {
        return if (fadeJob?.isActive == true) logicalVolume else super.getVolume()
    }

    override fun play() {
        fadeJob?.cancel()
        if (isPlaying) {
            super.play()
            return
        }

        // Capture the volume ReplayGain (or the user) set directly on the engine player.
        logicalVolume = innerPlayer.volume
        val targetVolume = logicalVolume
        super.setVolume(0f)
        super.play()

        fadeJob = scope.launch(Dispatchers.Main) {
            val stepTime = FADE_DURATION_MS / FADE_STEPS
            for (i in 1..FADE_STEPS) {
                if (!isActive) break
                val volume = (i.toFloat() / FADE_STEPS) * targetVolume
                super.setVolume(volume)
                delay(stepTime)
            }
            super.setVolume(targetVolume)
        }
    }

    override fun pause() {
        val interruptedFade = fadeJob?.isActive == true
        fadeJob?.cancel()
        fadeJob = null
        super.pause()
        if (interruptedFade) super.setVolume(logicalVolume)
    }

    private companion object {
        const val FADE_DURATION_MS = 500L
        const val FADE_STEPS = 25
    }
}
