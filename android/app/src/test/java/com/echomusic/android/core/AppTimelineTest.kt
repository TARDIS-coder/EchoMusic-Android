package com.echomusic.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 软件时间线（关于 → 版本时间线）的纯数据校验。 */
class AppTimelineTest {

    @Test
    fun entriesAreNewestFirstAndUnique() {
        val codes = AppTimeline.entries.map { it.versionCode }
        assertEquals(codes.sortedDescending(), codes)
        assertEquals(codes.size, codes.toSet().size)
        val names = AppTimeline.entries.map { it.versionName }
        assertEquals(names.size, names.toSet().size)
        assertEquals("2.2.0", AppTimeline.entries.first().versionName)
        assertEquals("1.0.0", AppTimeline.entries.last().versionName)
        assertEquals(30, AppTimeline.entries.size)
    }

    @Test
    fun currentVersionIsOnTheTimeline() {
        val entry = AppTimeline.byCode(35)
        assertNotNull(entry)
        assertEquals("2.2.0", entry!!.versionName)
        assertTrue(entry.releasedOnGithub)
        assertNull(AppTimeline.byCode(999))
    }

    @Test
    fun githubReleasedEntriesPointToTheirOwnTagAndAsset() {
        val released = AppTimeline.entries.filter { it.releasedOnGithub }
        // 1.18.0（code 21）起在 GitHub 发过 Release
        assertEquals(listOf(35, 33, 32, 31, 30, 29, 28, 27, 26, 25, 24, 23, 22, 21), released.map { it.versionCode })
        released.forEach { e ->
            assertEquals("v${e.versionName}", e.releaseTag)
            assertNotNull(e.date)
            assertTrue(e.assetName!!.startsWith("EchoMusic-Android-") || e.assetName!!.startsWith("Frostune-"))
            assertTrue(e.assetName!!.endsWith("-release.apk"))
            assertTrue(e.assetName!!.contains(e.versionName))
            assertTrue(
                e.apkUrl == "https://github.com/TARDIS-coder/Frostune/releases/download/" +
                    "v${e.versionName}/${e.assetName}",
            )
        }
    }

    @Test
    fun internalEntriesHaveNoDownload() {
        val internal = AppTimeline.entries.filter { !it.releasedOnGithub }
        assertTrue(internal.isNotEmpty())
        internal.forEach { e ->
            assertTrue(e.versionCode < 21)
            assertNull(e.releaseTag)
            assertNull(e.assetName)
            assertNull(e.apkUrl)
            assertNull(e.date)
            assertTrue(e.highlights.isNotEmpty())
        }
    }

    @Test
    fun everyEntryHasTitleAndHighlights() {
        AppTimeline.entries.forEach { e ->
            assertTrue("${e.versionName} 缺标题", e.title.isNotBlank())
            assertTrue("${e.versionName} 缺更新要点", e.highlights.isNotEmpty())
            assertTrue(e.highlights.all { it.isNotBlank() })
        }
    }

    @Test
    fun legacyPackageNameIsUniquePerVersion() {
        val names = AppTimeline.entries.map { AppTimeline.legacyPackageName(it.versionCode) }
        assertEquals(names.size, names.toSet().size)
        assertEquals("com.echomusic.android.v29", AppTimeline.legacyPackageName(29))
        names.forEach { n ->
            assertTrue(n.startsWith("com.echomusic.android.v"))
            assertFalse(n.contains(" "))
        }
    }

    @Test
    fun legacyLabelUsesTheOldAppName() {
        // 1.20.0（code 26）起应用改名 Frostune，之前叫 EchoMusic
        assertEquals("EchoMusic", AppTimeline.originalLabel(25))
        assertEquals("EchoMusic", AppTimeline.originalLabel(21))
        assertEquals("Frostune", AppTimeline.originalLabel(26))
        assertEquals("Frostune", AppTimeline.originalLabel(30))
        assertEquals(
            "EchoMusic 1.19.0",
            AppTimeline.legacyLabel(AppTimeline.byCode(25)!!),
        )
        assertEquals(
            "Frostune 2.0.2",
            AppTimeline.legacyLabel(AppTimeline.byCode(29)!!),
        )
    }
}
