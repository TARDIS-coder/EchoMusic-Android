package com.echomusic.android.core

import com.echomusic.android.data.LocalPlaylist
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Collator
import java.util.Locale

/**
 * 「我的歌单」排序纯函数（[applyLocalPlaylistSort] / [applyPlaylistSort]）的 JVM 单测。
 * 中文排序断言以本机 `Collator.getInstance(Locale.CHINA)` 为基准，另用拉丁字母名字断言确定字典序。
 */
class PlaylistsQueryTest {

    private val zh: Collator = Collator.getInstance(Locale.CHINA)

    private fun local(id: String, name: String, creator: String = "", songs: Int = 0) = LocalPlaylist(
        id = id,
        name = name,
        creator = creator,
        songs = List(songs) { Song(id = "$id-$it", hash = "h-$id-$it", name = "s$it", singer = "x") },
    )

    private fun kugou(id: String, name: String, creator: String = "", songCount: Int = 0) =
        Playlist(id = id, name = name, creator = creator, songCount = songCount)

    private fun List<LocalPlaylist>.localIds() = map { it.id }

    private fun List<Playlist>.ids() = map { it.id }

    private val locals = listOf(
        local("a", "周杰伦精选", creator = "小明", songs = 3),
        local("b", "Alpha", creator = "", songs = 1),
        local("c", "beta", creator = "Zed", songs = 5),
    )

    private val kugous = listOf(
        kugou("k1", "最爱", creator = "我", songCount = 12),
        kugou("k2", "Gym", creator = "", songCount = 4),
        kugou("k3", "workout", creator = "me", songCount = 30),
    )

    @Test
    fun defaultKeepsOrder() {
        assertEquals(listOf("a", "b", "c"), applyLocalPlaylistSort(locals).localIds())
        assertEquals(listOf("k1", "k2", "k3"), applyPlaylistSort(kugous).ids())
    }

    @Test
    fun defaultDescendingReverses() {
        assertEquals(listOf("c", "b", "a"), applyLocalPlaylistSort(locals, PlaylistSort.DEFAULT, true).localIds())
        assertEquals(listOf("k3", "k2", "k1"), applyPlaylistSort(kugous, PlaylistSort.DEFAULT, true).ids())
    }

    @Test
    fun nameSortLatinIsCaseInsensitiveAndDescendingReverses() {
        // 拉丁字母名字：大小写不敏感字典序（Alpha < beta），与 JDK 的中文排序表无关
        assertEquals(listOf("b", "c"), applyLocalPlaylistSort(locals.filter { it.id != "a" }, PlaylistSort.NAME).localIds())
        assertEquals(listOf("c", "b"), applyLocalPlaylistSort(locals.filter { it.id != "a" }, PlaylistSort.NAME, true).localIds())
        // 中文名以 Collator 为基准
        val expected = locals.sortedWith { x, y -> zh.compare(x.name, y.name) }.localIds()
        assertEquals(expected, applyLocalPlaylistSort(locals, PlaylistSort.NAME).localIds())
    }

    @Test
    fun countSortsBySongCountBothWays() {
        assertEquals(listOf("b", "a", "c"), applyLocalPlaylistSort(locals, PlaylistSort.COUNT).localIds())
        assertEquals(listOf("c", "a", "b"), applyLocalPlaylistSort(locals, PlaylistSort.COUNT, true).localIds())
        assertEquals(listOf("k2", "k1", "k3"), applyPlaylistSort(kugous, PlaylistSort.COUNT).ids())
        assertEquals(listOf("k3", "k1", "k2"), applyPlaylistSort(kugous, PlaylistSort.COUNT, true).ids())
    }

    @Test
    fun creatorSortPutsBlankLastRegardlessOfDirection() {
        // 创建者用拉丁字母名字（避免 JDK 与 Android 的中文排序表差异）；空创建者永远排最后
        val byCreator = listOf(
            local("p", "P", creator = "Amy"),
            local("q", "Q", creator = "Zed"),
            local("r", "R", creator = ""),
        )
        assertEquals(listOf("p", "q", "r"), applyLocalPlaylistSort(byCreator, PlaylistSort.CREATOR).localIds())
        assertEquals(listOf("q", "p", "r"), applyLocalPlaylistSort(byCreator, PlaylistSort.CREATOR, true).localIds())

        val kugouByCreator = listOf(
            kugou("k1", "一", creator = "me"),
            kugou("k3", "三", creator = "Zoe"),
            kugou("k2", "二", creator = ""),
        )
        assertEquals(listOf("k1", "k3", "k2"), applyPlaylistSort(kugouByCreator, PlaylistSort.CREATOR).ids())
        assertEquals(listOf("k3", "k1", "k2"), applyPlaylistSort(kugouByCreator, PlaylistSort.CREATOR, true).ids())
    }

    @Test
    fun sortIsStableForEqualKeys() {
        val ties = listOf(local("x", "Same", songs = 2), local("y", "Same", songs = 2), local("z", "Same", songs = 2))
        assertEquals(listOf("x", "y", "z"), applyLocalPlaylistSort(ties, PlaylistSort.COUNT).localIds())
        assertEquals(listOf("x", "y", "z"), applyLocalPlaylistSort(ties, PlaylistSort.NAME).localIds())
    }

    @Test
    fun fromNameFallsBackToDefault() {
        assertEquals(PlaylistSort.NAME, PlaylistSort.fromName("NAME"))
        assertEquals(PlaylistSort.DEFAULT, PlaylistSort.fromName(null))
        assertEquals(PlaylistSort.DEFAULT, PlaylistSort.fromName("nope"))
        assertEquals(4, PlaylistSort.entries.size)
    }

    // ---------- 歌单内歌曲排序（PlaylistSongSort / applyPlaylistSongs） ----------

    private fun song(id: String, name: String, singer: String = "", album: String = "", durationMs: Long = 0L) =
        Song(id = id, hash = "h-$id", name = name, singer = singer, album = album, durationMs = durationMs)

    private val playlistSongs = listOf(
        song("s1", "Beta", singer = "Zed", album = "A1", durationMs = 200_000L),
        song("s2", "alpha", singer = "", album = "", durationMs = 90_000L),
        song("s3", "Gamma", singer = "Amy", album = "B2", durationMs = 320_000L),
    )

    private fun List<Song>.songIds() = map { it.id }

    @Test
    fun playlistSongsDefaultKeepsOrderAndDescendingReverses() {
        assertEquals(listOf("s1", "s2", "s3"), applyPlaylistSongs(playlistSongs).songIds())
        assertEquals(listOf("s3", "s2", "s1"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.DEFAULT, true).songIds())
    }

    @Test
    fun playlistSongsNameSortIsCaseInsensitive() {
        assertEquals(listOf("s2", "s1", "s3"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.NAME).songIds())
        assertEquals(listOf("s3", "s1", "s2"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.NAME, true).songIds())
    }

    @Test
    fun playlistSongsDurationSortBothWays() {
        assertEquals(listOf("s2", "s1", "s3"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.DURATION).songIds())
        assertEquals(listOf("s3", "s1", "s2"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.DURATION, true).songIds())
    }

    @Test
    fun playlistSongsBlankSingerOrAlbumStaysLast() {
        assertEquals(listOf("s3", "s1", "s2"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.SINGER).songIds())
        assertEquals(listOf("s1", "s3", "s2"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.SINGER, true).songIds())
        assertEquals(listOf("s1", "s3", "s2"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.ALBUM).songIds())
        assertEquals(listOf("s3", "s1", "s2"), applyPlaylistSongs(playlistSongs, PlaylistSongSort.ALBUM, true).songIds())
    }

    @Test
    fun playlistSongSortFromNameAndMapping() {
        assertEquals(PlaylistSongSort.SINGER, PlaylistSongSort.fromName("SINGER"))
        assertEquals(PlaylistSongSort.DEFAULT, PlaylistSongSort.fromName("unknown"))
        assertEquals(5, PlaylistSongSort.entries.size)
        assertTrue(PlaylistSongSort.entries.all { it.toFavoriteSort().name == it.name })
    }
}
