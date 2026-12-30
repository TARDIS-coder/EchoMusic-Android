package com.echomusic.android.data

import java.util.concurrent.ConcurrentHashMap

/** 进程内歌曲信息登记表：MediaItem 的 mediaId -> Song，供播放服务解析地址与 UI 还原队列。 */
object SongRegistry {
    private val map = ConcurrentHashMap<String, Song>()

    fun put(song: Song) {
        map[song.id] = song
    }

    fun putAll(songs: List<Song>) {
        songs.forEach { map[it.id] = it }
    }

    fun get(id: String?): Song? = if (id == null) null else map[id]
}
