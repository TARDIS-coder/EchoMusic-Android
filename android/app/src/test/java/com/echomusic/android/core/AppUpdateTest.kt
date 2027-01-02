package com.echomusic.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    @Test
    fun cacheBusterRotatesHourlyAndKeepsExistingQuery() {
        val bucket = AppUpdate.cacheBucket(3_600_000L * 5)
        assertEquals(5L, bucket)
        assertEquals(5L, AppUpdate.cacheBucket(3_600_000L * 5 + 3_599_999L))
        assertEquals(
            "https://example.com/update.json?_cb=5",
            AppUpdate.bust("https://example.com/update.json", bucket),
        )
        assertEquals(
            "https://example.com/update.json?a=1&_cb=5",
            AppUpdate.bust("https://example.com/update.json?a=1", bucket),
        )
        // 顺序保持不变，且每条都带上同一个桶
        val urls = listOf("https://a/update.json", "https://b/update-next.json")
        val busted = AppUpdate.busted(urls, bucket)
        assertEquals(urls.size, busted.size)
        busted.forEachIndexed { i, u ->
            assertTrue("第 $i 条应保留原地址", u.startsWith(urls[i]))
            assertTrue(u.endsWith("_cb=5"))
        }
    }
    @Test
    fun parsesValidManifest() {
        val json = """{"versionCode":9,"versionName":"1.9.0","notes":"修复若干问题","apkUrl":"https://example.com/a.apk"}"""
        val info = AppUpdate.parse(json)
        assertNotNull(info)
        assertEquals(9, info!!.versionCode)
        assertEquals("1.9.0", info.versionName)
        assertEquals("修复若干问题", info.notes)
        assertEquals("https://example.com/a.apk", info.apkUrl)
        // 旧清单没有的新字段给默认值
        assertEquals(0L, info.sizeBytes)
        assertEquals("", info.publishedAt)
    }

    @Test
    fun parsesExtendedFields() {
        val json = """{"versionCode":21,"versionName":"1.18.0","notes":"- a\n- b","apkUrl":"https://x/y.apk","sizeBytes":17259979,"publishedAt":"2026-12-30"}"""
        val info = AppUpdate.parse(json)!!
        assertEquals(21, info.versionCode)
        assertEquals("1.18.0", info.versionName)
        assertEquals(17259979L, info.sizeBytes)
        assertEquals("2026-12-30", info.publishedAt)
        assertEquals(listOf("a", "b"), info.highlights)
    }

    @Test
    fun rejectsInvalidOrEmptyManifest() {
        assertNull(AppUpdate.parse(""))
        assertNull(AppUpdate.parse("not json"))
        assertNull(AppUpdate.parse("""{"versionName":"1.9.0"}"""))
        assertNull(AppUpdate.parse("""{"versionCode":0}"""))
        assertNull(AppUpdate.parse("""{"versionCode":-3}"""))
    }

    @Test
    fun versionComparisonUsesCode() {
        assertTrue(AppUpdate.isNewer(9, 8))
        assertFalse(AppUpdate.isNewer(8, 8))
        assertFalse(AppUpdate.isNewer(7, 8))
    }

    @Test
    fun updateSourcesConfigured() {
        // 1.18.0 起接入了 GitHub 更新源（jsDelivr / raw / Pages 三个候选），不再是空串
        assertTrue(AppUpdate.UPDATE_URLS.size >= 2)
        assertTrue(AppUpdate.UPDATE_URLS.all { it.startsWith("https://") && it.endsWith("update.json") })
        assertFalse(AppUpdate.UPDATE_URLS.any { it.isBlank() })
    }

    @Test
    fun bridgeChannelIsSeparateFromLegacyUpdateJson() {
        assertTrue(AppUpdate.NEXT_UPDATE_URLS.size == AppUpdate.UPDATE_URLS.size)
        assertTrue(AppUpdate.NEXT_UPDATE_URLS.all { it.startsWith("https://") && it.endsWith("update-next.json") })
        assertTrue(AppUpdate.CHECK_URLS.containsAll(AppUpdate.NEXT_UPDATE_URLS))
        assertTrue(AppUpdate.CHECK_URLS.containsAll(AppUpdate.UPDATE_URLS))
        // 旧通道 URL 保持不变：旧版 2.1.1 只会看到旧通道最高版本
        assertTrue(AppUpdate.UPDATE_URLS.none { it.endsWith("update-next.json") })
    }

    @Test
    fun manifestCarriesInlineCardAndProtocolRequirement() {
        val json = """{"versionCode":35,"versionName":"2.2.0","minUpdaterProtocol":2,
            "updateCard":{"schema":1,"kind":"major","template":"milestone-frost","headline":"新版本"}}"""
        val info = AppUpdate.parse(json)!!
        assertEquals(2, info.minUpdaterProtocol)
        assertTrue(info.updateCard!!.isMajor)
        assertEquals("milestone-frost", info.updateCard!!.template)
        assertEquals("新版本", info.updateCard!!.headline)
    }

    @Test
    fun protocolGateRejectsManifestTargetingNewerClient() {
        val old = """{"versionCode":34,"versionName":"2.1.2-bridge"}"""
        val future = """{"versionCode":40,"versionName":"2.4.0","minUpdaterProtocol":3}"""
        val oldInfo = AppUpdate.parse(old)!!
        val futureInfo = AppUpdate.parse(future)!!
        assertTrue(AppUpdate.isProtocolSupported(oldInfo))
        assertFalse(AppUpdate.isProtocolSupported(futureInfo))
    }

    @Test
    fun splitNotesDropsBulletsAndBlankLines() {
        val notes = "- 新增检查更新页\n\n• 液态玻璃更通透\n· 修复关于页图标居中\n  * 普通行  \n"
        assertEquals(
            listOf("新增检查更新页", "液态玻璃更通透", "修复关于页图标居中", "普通行"),
            AppUpdate.splitNotes(notes),
        )
        assertEquals(emptyList<String>(), AppUpdate.splitNotes(""))
        assertEquals(emptyList<String>(), AppUpdate.splitNotes("   \n  "))
        // 单行无项目符号 → 一条
        assertEquals(listOf("修复若干问题"), AppUpdate.splitNotes("修复若干问题"))
    }

    @Test
    fun decideReturnsAvailableWhenNewer() {
        val raw = """{"versionCode":30,"versionName":"1.20.0","notes":"x","apkUrl":"https://x/a.apk"}"""
        val r = AppUpdate.decide(raw, currentCode = 21)
        assertTrue(r is UpdateCheckResult.Available)
        assertEquals(30, (r as UpdateCheckResult.Available).info.versionCode)
    }

    @Test
    fun decideReturnsUpToDateWhenSameOrOlder() {
        val same = """{"versionCode":21,"versionName":"1.18.0"}"""
        val older = """{"versionCode":19,"versionName":"1.16.0"}"""
        val a = AppUpdate.decide(same, currentCode = 21)
        assertTrue(a is UpdateCheckResult.UpToDate)
        assertEquals(21, (a as UpdateCheckResult.UpToDate).latest)
        assertTrue(AppUpdate.decide(older, currentCode = 21) is UpdateCheckResult.UpToDate)
    }

    @Test
    fun decideReturnsNullForUnusableSource() {
        assertNull(AppUpdate.decide(null, currentCode = 21))
        assertNull(AppUpdate.decide("", currentCode = 21))
        assertNull(AppUpdate.decide("<html>404</html>", currentCode = 21))
    }

    @Test
    fun decideAllPicksHighestVersionAcrossSources() {
        val a = """{"versionCode":22,"versionName":"1.19.0"}"""
        val b = """{"versionCode":99,"versionName":"2.0.0"}"""
        val r = AppUpdate.decideAll(listOf(null, "not json", a, b), currentCode = 21)
        assertTrue(r is UpdateCheckResult.Available)
        assertEquals(99, (r as UpdateCheckResult.Available).info.versionCode)
        // 顺序不影响结论：最大的那份说了算
        val r2 = AppUpdate.decideAll(listOf(b, a), currentCode = 21)
        assertEquals(99, (r2 as UpdateCheckResult.Available).info.versionCode)
    }

    @Test
    fun decideAllFailsWhenNoSourceIsUsable() {
        val r = AppUpdate.decideAll(listOf(null, "bad", "", null), currentCode = 21)
        assertTrue(r is UpdateCheckResult.Failed)
    }

    @Test
    fun decideAllPrefersFreshManifestOverStaleCache() {
        // 前面的源（CDN 缓存）还停在当前版本，后面的源已经是新版本 → 不能误报「已是最新」
        val stale = """{"versionCode":21,"versionName":"1.18.0"}"""
        val fresh = """{"versionCode":30,"versionName":"1.20.0"}"""
        val r = AppUpdate.decideAll(listOf(stale, fresh), currentCode = 21)
        assertTrue(r is UpdateCheckResult.Available)
        assertEquals(30, (r as UpdateCheckResult.Available).info.versionCode)
        // 所有源都停在当前版本 → 才是 UpToDate
        val same = AppUpdate.decideAll(listOf(stale, stale), currentCode = 21)
        assertTrue(same is UpdateCheckResult.UpToDate)
        assertEquals(21, (same as UpdateCheckResult.UpToDate).latest)
    }
}
