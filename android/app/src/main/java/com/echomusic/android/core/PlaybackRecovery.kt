package com.echomusic.android.core

import androidx.media3.common.Player

/**
 * 播放器的两个恢复判定：
 * - 外部恢复播放（通知栏 / 锁屏 / 耳机）不会经过 [PlaybackController.togglePlayPause]，
 *   淡出暂停后音量系数还停在 0，收到播放事件时要把音量淡入回来；
 * - 播放出错后 ExoPlayer 会停在 IDLE，此时再点下一首 / 上一首 / 拖进度条需要重新 prepare 并起播。
 */
object PlaybackRecovery {
    /** 音量系数接近 1 即视为已经恢复，避免每次播放事件都开启一次淡入。 */
    const val FADE_COMPLETE_THRESHOLD = 0.999f

    fun shouldFadeInOnPlayEvent(
        isPlaying: Boolean,
        fadeFactor: Float,
        fadeInActive: Boolean,
    ): Boolean = isPlaying && !fadeInActive && fadeFactor < FADE_COMPLETE_THRESHOLD

    fun shouldRecoverOnCommand(playbackState: Int, mediaItemCount: Int): Boolean =
        playbackState == Player.STATE_IDLE && mediaItemCount > 0
}
