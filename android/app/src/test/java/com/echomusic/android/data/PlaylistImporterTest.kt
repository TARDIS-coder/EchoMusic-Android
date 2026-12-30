package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistImporterTest {

    @Test
    fun detectsPlatformFromShareLinks() {
        assertEquals(ExtPlatform.NETEASE, PlaylistImporter.detectPlatform("https://music.163.com/#/playlist?id=3778678"))
        assertEquals(ExtPlatform.NETEASE, PlaylistImporter.detectPlatform("https://music.163.com/playlist/3778678"))
        assertEquals(ExtPlatform.QQ, PlaylistImporter.detectPlatform("https://i.y.qq.com/n2/m/share/details/taoge.html?id=8721397941"))
        assertEquals(ExtPlatform.QQ, PlaylistImporter.detectPlatform("https://y.qq.com/n/ryqq/playlist/7012569521"))
        assertEquals(ExtPlatform.KUGOU, PlaylistImporter.detectPlatform("https://www.kugou.com/yy/special/single/collection_3_400251166_22_0.html"))
        assertNull(PlaylistImporter.detectPlatform("https://example.com/playlist?id=1"))
        assertNull(PlaylistImporter.detectPlatform("随便写的一段话"))
    }

    @Test
    fun extractsPlaylistId() {
        assertEquals("3778678", PlaylistImporter.extractId("https://music.163.com/#/playlist?id=3778678", ExtPlatform.NETEASE))
        assertEquals("3778678", PlaylistImporter.extractId("https://music.163.com/playlist/3778678", ExtPlatform.NETEASE))
        assertEquals("3778678", PlaylistImporter.extractId(" 3778678 ", ExtPlatform.NETEASE))
        assertNull(PlaylistImporter.extractId("https://music.163.com/", ExtPlatform.NETEASE))

        assertEquals("8721397941", PlaylistImporter.extractId("https://i.y.qq.com/n2/m/share/details/taoge.html?id=8721397941", ExtPlatform.QQ))
        assertEquals("7012569521", PlaylistImporter.extractId("https://y.qq.com/n/ryqq/playlist/7012569521", ExtPlatform.QQ))
        assertEquals("7012569521", PlaylistImporter.extractId("https://c.y.qq.com/x?disstid=7012569521", ExtPlatform.QQ))

        assertEquals("collection_3_400251166_22_0", PlaylistImporter.extractId("collection_3_400251166_22_0", ExtPlatform.KUGOU))
        assertEquals("collection_3_400251166_22_0", PlaylistImporter.extractId("https://m.kugou.com/plist/collection_3_400251166_22_0.html", ExtPlatform.KUGOU))
        assertNull(PlaylistImporter.extractId("https://www.kugou.com/yy/special/single/12345.html", ExtPlatform.KUGOU))
    }

    @Test
    fun normalizesNames() {
        assertEquals("晴天", PlaylistImporter.normalizeName("晴天 (Live)"))
        assertEquals("athousandyears", PlaylistImporter.normalizeName("A Thousand Years"))
        assertEquals("告白气球", PlaylistImporter.normalizeName("告白气球【伴奏】"))
        assertEquals("天涯任贤齐", PlaylistImporter.normalizeName("天涯 - 任贤齐"))
        assertEquals("", PlaylistImporter.normalizeName("  "))
    }

    @Test
    fun picksBestMatchByNameAndArtist() {
        val wrong = song("1", "晴天", "翻唱歌手")
        val cover = song("2", "晴天 (Live)", "周杰伦")
        val exact = song("3", "晴天", "周杰伦")
        val picked = PlaylistImporter.pickBest(listOf(wrong, cover, exact), ExternalTrack("晴天", "周杰伦"))
        assertEquals("3", picked?.id)

        // 没有同名时退回原曲：歌手命中优先于第一条
        val another = song("4", "晴 天 2", "别人")
        val byArtist = song("5", "另一首", "周杰伦")
        assertEquals("5", PlaylistImporter.pickBest(listOf(another, byArtist), ExternalTrack("晴天", "周杰伦"))?.id)
    }

    @Test
    fun pickBestFallsBackToFirstResult() {
        val first = song("1", "完全不同的歌", "某歌手")
        val second = song("2", "另一首", "另一个人")
        assertEquals("1", PlaylistImporter.pickBest(listOf(first, second), ExternalTrack("找不到", "无名"))?.id)
        assertNull(PlaylistImporter.pickBest(emptyList(), ExternalTrack("找不到", "无名")))
    }

    @Test
    fun pickBestWithEmptyArtistAcceptsNameMatch() {
        val wrong = song("1", "晴天", "周杰伦")
        val target = song("2", "七里香", "周杰伦")
        assertEquals("2", PlaylistImporter.pickBest(listOf(wrong, target), ExternalTrack("七里香", ""))?.id)
    }

    private fun song(id: String, name: String, singer: String) = Song(
        id = id,
        hash = "hash$id",
        name = name,
        singer = singer,
    )
}
