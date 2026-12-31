package com.echomusic.android.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 启动动画时间轴的纯函数校验（淡出 / 图标弹出曲线）。 */
class SplashTimelineTest {

    @Test
    fun fadeStaysVisibleUntilHoldEndsThenReachesZero() {
        assertEquals(1f, splashFade(0f), 0.001f)
        assertEquals(1f, splashFade(2.90f), 0.001f)
        assertTrue("淡出中途应当在 0 与 1 之间", splashFade(3.10f) in 0.05f..0.95f)
        assertEquals(0f, splashFade(SPLASH_DURATION), 0.001f)
        assertEquals(0f, splashFade(SPLASH_DURATION + 0.5f), 0.001f)
    }

    @Test
    fun iconAppearsOnlyAfterOrbitPhase() {
        // 环绕阶段（1.9 秒前）图标还没出现
        assertEquals(0f, splashIconAlpha(0f), 0.0001f)
        assertEquals(0f, splashIconAlpha(1.9f), 0.0001f)
        // 2.26 秒后完全显示
        assertEquals(1f, splashIconAlpha(2.30f), 0.001f)
        assertEquals(1f, splashIconAlpha(3.0f), 0.001f)
    }

    @Test
    fun iconPopsWithBounceOvershoot() {
        // 起点比终态小（从 0.62 开始放大）
        assertTrue(splashIconScale(2.02f) in 0.60f..0.66f)
        // 中途过冲：最大值超过 1（回弹感）
        val peak = generateSequence(2.02f) { it + 0.01f }
            .takeWhile { it <= 2.52f }
            .maxOf { splashIconScale(it) }
        assertTrue("应当有明显过冲，实际峰值 $peak", peak > 1.03f)
        // 结束时回落到正好 1
        assertEquals(1f, splashIconScale(2.52f), 0.001f)
        assertEquals(1f, splashIconScale(3.2f), 0.001f)
    }

    @Test
    fun totalDurationIsShortEnoughForSplash() {
        assertTrue(SPLASH_DURATION in 2.5f..4.0f)
    }
}
