package com.echomusic.android.core

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRecoveryTest {
    @Test
    fun fadedOutPlaybackRestoresVolumeOnExternalPlay() {
        assertTrue(PlaybackRecovery.shouldFadeInOnPlayEvent(isPlaying = true, fadeFactor = 0f, fadeInActive = false))
        assertTrue(PlaybackRecovery.shouldFadeInOnPlayEvent(isPlaying = true, fadeFactor = 0.5f, fadeInActive = false))
    }

    @Test
    fun doesNotRestartFadeWhenAlreadyAudibleOrFadeInFlight() {
        assertFalse(PlaybackRecovery.shouldFadeInOnPlayEvent(isPlaying = true, fadeFactor = 1f, fadeInActive = false))
        assertFalse(PlaybackRecovery.shouldFadeInOnPlayEvent(isPlaying = true, fadeFactor = 0f, fadeInActive = true))
    }

    @Test
    fun pausedOrStoppedPlaybackDoesNotTriggerFadeIn() {
        assertFalse(PlaybackRecovery.shouldFadeInOnPlayEvent(isPlaying = false, fadeFactor = 0f, fadeInActive = false))
    }

    @Test
    fun onlyIdlePlayerWithMediaNeedsRecovery() {
        assertTrue(PlaybackRecovery.shouldRecoverOnCommand(Player.STATE_IDLE, mediaItemCount = 1))
        assertFalse(PlaybackRecovery.shouldRecoverOnCommand(Player.STATE_IDLE, mediaItemCount = 0))
        assertFalse(PlaybackRecovery.shouldRecoverOnCommand(Player.STATE_READY, mediaItemCount = 1))
        assertFalse(PlaybackRecovery.shouldRecoverOnCommand(Player.STATE_BUFFERING, mediaItemCount = 1))
        assertFalse(PlaybackRecovery.shouldRecoverOnCommand(Player.STATE_ENDED, mediaItemCount = 1))
    }
}
