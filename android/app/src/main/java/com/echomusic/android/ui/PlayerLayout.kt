package com.echomusic.android.ui

/** 播放页的自适应尺寸规则（纯计算，便于在 JVM 单测里覆盖边界）。 */
object PlayerLayout {
    const val MAX_COVER_SIDE_DP = 300f
    const val MIN_COVER_SIDE_DP = 120f

    /**
     * 封面舞台边长：给两侧扇出的后层卡片留 28dp，底部留 10dp，
     * 高度不足时优先缩小封面，保证底部控制台始终能完整放下。
     */
    fun coverSideDp(maxWidthDp: Float, maxHeightDp: Float): Float {
        val byWidth = maxWidthDp - 28f
        val byHeight = maxHeightDp - 10f
        return minOf(MAX_COVER_SIDE_DP, byWidth, byHeight).coerceAtLeast(MIN_COVER_SIDE_DP)
    }

    /** 宽且矮的屏幕使用左右双栏（手机横屏 / 平板横屏 / 大屏）。 */
    fun isWideLandscape(maxWidthDp: Float, maxHeightDp: Float): Boolean =
        maxWidthDp >= 720f && maxWidthDp > maxHeightDp * 1.15f
}
