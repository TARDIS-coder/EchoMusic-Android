package com.echomusic.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EasterEggTest {

    @Test
    fun `连续点击 10 次触发并清零`() {
        var count = 0
        var last = 0L
        var hitAt = -1
        for (i in 1..EasterEgg.TAPS_REQUIRED) {
            val now = 1_000L + i * 200L
            val (next, hit) = EasterEgg.nextTap(count, last, now)
            count = next
            last = now
            if (hit) hitAt = i
        }
        assertEquals(EasterEgg.TAPS_REQUIRED, hitAt)
        assertEquals(0, count)
    }

    @Test
    fun `未满 10 次不触发`() {
        val (count, hit) = EasterEgg.nextTap(EasterEgg.TAPS_REQUIRED - 2, 1_000L, 1_500L)
        assertEquals(EasterEgg.TAPS_REQUIRED - 1, count)
        assertFalse(hit)
    }

    @Test
    fun `间隔超过超时时间重新计数`() {
        val (count, hit) = EasterEgg.nextTap(9, 1_000L, 1_000L + EasterEgg.TAP_TIMEOUT_MS + 1)
        assertEquals(1, count)
        assertFalse(hit)
    }

    @Test
    fun `刚好等于超时时间仍算连续`() {
        val (count, hit) = EasterEgg.nextTap(4, 1_000L, 1_000L + EasterEgg.TAP_TIMEOUT_MS)
        assertEquals(5, count)
        assertFalse(hit)
    }

    @Test
    fun `首次点击从现在开始计数`() {
        val (count, hit) = EasterEgg.nextTap(0, 0L, 9_999L)
        assertEquals(1, count)
        assertFalse(hit)
    }

    @Test
    fun `负计数按 0 处理`() {
        val (count, hit) = EasterEgg.nextTap(-3, 1_000L, 1_200L)
        assertEquals(1, count)
        assertFalse(hit)
    }

    @Test
    fun `彩蛋版本号是 9点9点9 且旋转 3 圈`() {
        assertEquals("9.9.9", EasterEgg.FAKE_VERSION_NAME)
        assertEquals(999, EasterEgg.FAKE_VERSION_CODE)
        assertEquals(EasterEgg.SPINS * 360f, EasterEgg.ROTATION_DEGREES, 0f)
        assertEquals(1080f, EasterEgg.ROTATION_DEGREES, 0f)
        assertEquals(10, EasterEgg.TAPS_REQUIRED)
    }

    @Test
    fun `彩蛋推送的清单：版本号是 9点9点9，下载地址是当前版本`() {
        val info = EasterEgg.pushInfo("1.19.0", 25)
        assertEquals("9.9.9", info.versionName)
        assertEquals(999, info.versionCode)
        assertTrue(info.apkUrl.endsWith("/releases/download/v1.19.0/Frostune-1.19.0-release.apk"))
        // 更新说明是普通更新日志，不能暴露这是彩蛋
        assertTrue(!info.notes.contains("彩蛋"))
        assertTrue(!info.notes.contains("什么新东西都没有"))
        assertTrue(info.notes.contains("优化整体流畅度"))
        assertEquals(3, info.highlights.size)
    }
}
