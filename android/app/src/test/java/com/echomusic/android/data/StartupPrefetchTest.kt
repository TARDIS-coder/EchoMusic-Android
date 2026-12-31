package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 启动页预热：首页封面 URL 的收集、去重与上限。 */
class StartupPrefetchTest {

    private val song = Song(
        id = "song-1",
        hash = "hash-1",
        name = "测试歌曲",
        singer = "测试歌手",
        cover = "https://img.example/{size}.jpg",
    )

    private val board = RankBoard(
        rankId = "rank-1",
        name = "测试榜单",
        cover = "https://img.example/rank/{size}.jpg",
    )

    private val playlist = Playlist(
        id = "list-1",
        name = "测试歌单",
        cover = "https://img.example/list.jpg",
    )

    @Test
    fun coversFromAllHomeSectionsAreNormalizedAndDeduplicated() {
        val feed = MainFeed(
            daily = listOf(song),
            newSongs = listOf(song.copy(id = "song-2")),
            playlists = listOf(playlist),
            ranks = listOf(board),
            charts = listOf(ChartBlock(board = board, songs = listOf(song.copy(id = "song-3")))),
        )

        assertEquals(
            listOf(
                "https://img.example/480.jpg",
                "https://img.example/rank/400.jpg",
                "https://img.example/list.jpg",
            ),
            mainFeedCoverUrls(feed),
        )
    }

    @Test
    fun emptyCoversAreSkippedAndLimitIsRespected() {
        assertTrue(
            mainFeedCoverUrls(
                MainFeed(
                    daily = listOf(song.copy(cover = "")),
                    playlists = listOf(Playlist(id = "empty-list", name = "空封面")),
                ),
            ).isEmpty(),
        )

        val feed = MainFeed(
            daily = listOf(song),
            playlists = listOf(playlist),
            charts = listOf(ChartBlock(board = board)),
        )
        assertEquals(2, mainFeedCoverUrls(feed, limit = 2).size)
        assertTrue(mainFeedCoverUrls(feed, limit = 0).isEmpty())
    }
}
