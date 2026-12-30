package com.echomusic.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 应用内更新下载（2.0.3）的纯函数：文件名 / 进度百分比 / 进度文案。 */
class UpdateProgressTest {

    @Test
    fun fileNameKeepsVersionAndWrapsInReleaseName() {
        assertEquals("Frostune-2.0.3-release.apk", UpdateProgress.fileName("2.0.3"))
        assertEquals("Frostune-9.9.9-release.apk", UpdateProgress.fileName("9.9.9"))
        assertEquals("Frostune-2.0.3-release.apk", UpdateProgress.fileName("  2.0.3  "))
    }

    @Test
    fun fileNameSanitisesUnsafeCharactersAndFallsBack() {
        assertEquals("Frostune-2_0_3_release-release.apk", UpdateProgress.fileName("2/0:3 release"))
        assertEquals("Frostune-evil-release.apk", UpdateProgress.fileName("..evil"))
        assertEquals("Frostune-update-release.apk", UpdateProgress.fileName(""))
        assertEquals("Frostune-update-release.apk", UpdateProgress.fileName("   "))
        assertEquals("Frostune-update-release.apk", UpdateProgress.fileName("..."))
    }

    @Test
    fun percentIsClampedAndNullWhenTotalUnknown() {
        assertEquals(0, UpdateProgress.percent(0L, 100L))
        assertEquals(50, UpdateProgress.percent(50L, 100L))
        assertEquals(100, UpdateProgress.percent(100L, 100L))
        assertEquals(100, UpdateProgress.percent(250L, 100L))
        assertEquals(0, UpdateProgress.percent(-30L, 100L))
        assertNull(UpdateProgress.percent(50L, 0L))
        assertNull(UpdateProgress.percent(50L, -1L))
    }

    @Test
    fun labelShowsPercentOrMegabytes() {
        assertEquals("42%", UpdateProgress.label(42L, 100L))
        assertEquals("0.0 MB", UpdateProgress.label(0L, 0L))
        assertEquals("1.0 MB", UpdateProgress.label(1024L * 1024L, 0L))
    }

    @Test
    fun megabyteFormattingKeepsOneDecimal() {
        // mb() 只返回数字（" MB" 由调用方拼）
        assertEquals("0.0", UpdateProgress.mb(0L))
        assertEquals("1.5", UpdateProgress.mb(1024L * 1024L * 3L / 2L))
        assertEquals("16.6", UpdateProgress.mb(17374663L))
        assertEquals("0.0", UpdateProgress.mb(-5L))
    }
}
