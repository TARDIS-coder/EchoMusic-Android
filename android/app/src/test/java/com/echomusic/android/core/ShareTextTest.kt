package com.echomusic.android.core

import com.echomusic.android.data.AlbumInfo
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.Song
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareTextTest {
    @Test
    fun songTextContainsNameSingerAlbumAndFooter() {
        val song = Song(id = "1", hash = "h", name = "晴天", singer = "周杰伦", album = "叶惠美")
        val text = ShareText.song(song)
        assertTrue(text.contains("《晴天》"))
        assertTrue(text.contains("周杰伦"))
        assertTrue(text.contains("叶惠美"))
        assertTrue(text.endsWith("分享自 EchoMusic"))
    }

    @Test
    fun songTextSkipsEmptyFields() {
        val text = ShareText.song(Song(id = "1", hash = "h", name = "无歌手", singer = "", album = ""))
        assertTrue(text.startsWith("在听《无歌手》"))
        assertFalse(text.contains("专辑："))
        assertFalse(text.contains(" - "))
        assertTrue(text.endsWith("分享自 EchoMusic"))
    }

    @Test
    fun playlistTextHasCountAndCreator() {
        val text = ShareText.playlist("我的歌单", "小明", 12)
        assertTrue(text.contains("歌单《我的歌单》"))
        assertTrue(text.contains("小明"))
        assertTrue(text.contains("12 首歌"))
        assertTrue(text.endsWith("分享自 EchoMusic"))
    }

    @Test
    fun playlistTextFallsBackWhenEmpty() {
        val text = ShareText.playlist("", "", 0)
        assertTrue(text.contains("未命名歌单"))
        assertFalse(text.contains("首歌"))
        assertTrue(text.endsWith("分享自 EchoMusic"))
    }

    @Test
    fun artistAndAlbumTexts() {
        val artist = ShareText.artist(ArtistInfo(authorId = 1L, name = "陈奕迅"))
        assertTrue(artist.startsWith("歌手：陈奕迅"))
        assertTrue(artist.endsWith("分享自 EchoMusic"))

        val album = ShareText.album(
            AlbumInfo(albumId = 2L, name = "U87", singer = "陈奕迅", publishDate = "2005-06-07", language = "粤语"),
        )
        assertTrue(album.contains("专辑《U87》"))
        assertTrue(album.contains("陈奕迅"))
        assertTrue(album.contains("2005-06-07 · 粤语"))
        assertTrue(album.endsWith("分享自 EchoMusic"))
    }
}
