package com.echomusic.android.core

import com.echomusic.android.data.AlbumInfo
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.Song

/** 分享文案（纯文本，便于单测）。不含链接：酷狗的分享链接格式未做验证，避免给出打不开的地址。 */
object ShareText {
    private const val FOOTER = "—— 分享自 EchoMusic"

    fun song(song: Song): String {
        val head = "在听《${song.name}》" + if (song.singer.isNotBlank()) " - ${song.singer}" else ""
        val album = if (song.album.isNotBlank()) "\n专辑：${song.album}" else ""
        return "$head$album\n$FOOTER"
    }

    fun playlist(name: String, creator: String, songCount: Int): String {
        val head = "歌单《${name.ifBlank { "未命名歌单" }}》"
        val meta = buildList {
            if (creator.isNotBlank()) add("创建者：$creator")
            if (songCount > 0) add("$songCount 首歌")
        }.joinToString(" · ")
        return head + (if (meta.isNotBlank()) "\n$meta" else "") + "\n$FOOTER"
    }

    fun artist(artist: ArtistInfo): String = "歌手：${artist.name}\n$FOOTER"

    fun album(album: AlbumInfo): String {
        val head = "专辑《${album.name}》" + if (album.singer.isNotBlank()) " - ${album.singer}" else ""
        val meta = listOf(album.publishDate, album.language).filter { it.isNotBlank() }.joinToString(" · ")
        return head + (if (meta.isNotBlank()) "\n$meta" else "") + "\n$FOOTER"
    }
}
