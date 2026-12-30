package com.echomusic.android.core

import com.echomusic.android.data.LocalPlaylist
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.Song
import java.text.Collator
import java.util.Locale

/**
 * 「我的歌单」列表的展示顺序（本地歌单与我的酷狗歌单两段共用同一个排序方式）。
 * 枚举名即持久化到 Session（prefs 键 `pl_sort`）的值，读到未知值时由 [fromName] 回落到 [DEFAULT]。
 */
enum class PlaylistSort(val label: String, val desc: String) {
    /** 原有顺序（本地歌单：新建 / 导入的在前；酷狗歌单：接口返回顺序）。 */
    DEFAULT("默认", "按原有顺序（新建 / 导入的歌单在前）"),
    NAME("歌单名", "按歌单名拼音 A→Z"),
    COUNT("歌曲数", "按歌单里的歌曲数量从少到多"),
    CREATOR("创建者", "按创建者拼音 A→Z，未填创建者的排最后");

    companion object {
        fun fromName(name: String?): PlaylistSort = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/** 本地歌单（含导入的外部歌单）按 [sort] / [descending] 排序；[PlaylistSort.DEFAULT] 原样返回或整体倒序。 */
fun applyLocalPlaylistSort(
    list: List<LocalPlaylist>,
    sort: PlaylistSort = PlaylistSort.DEFAULT,
    descending: Boolean = false,
): List<LocalPlaylist> = sortPlaylists(
    list = list,
    sort = sort,
    descending = descending,
    name = { it.name },
    creator = { it.creator },
    count = { it.songs.size },
)

/** 我的酷狗歌单按 [sort] / [descending] 排序；规则与 [applyLocalPlaylistSort] 一致。 */
fun applyPlaylistSort(
    list: List<Playlist>,
    sort: PlaylistSort = PlaylistSort.DEFAULT,
    descending: Boolean = false,
): List<Playlist> = sortPlaylists(
    list = list,
    sort = sort,
    descending = descending,
    name = { it.name },
    creator = { it.creator },
    count = { it.songCount },
)

/**
 * 歌单排序的通用实现：
 * - [PlaylistSort.DEFAULT]：保持传入顺序，[descending] 为 true 时整体倒序；
 * - 歌单名 / 创建者用中文 Collator（拼音感）；创建者为空白的**永远排最后**（不受 [descending] 影响）；
 * - 歌曲数按数量比较，[descending] 时从多到少；
 * - 稳定排序：比较相等的条目保持原有顺序。
 */
private fun <T> sortPlaylists(
    list: List<T>,
    sort: PlaylistSort,
    descending: Boolean,
    name: (T) -> String,
    creator: (T) -> String,
    count: (T) -> Int,
): List<T> {
    if (sort == PlaylistSort.DEFAULT) return if (descending) list.reversed() else list
    val collator = playlistCollator()
    val comparator = Comparator<T> { a, b ->
        when (sort) {
            PlaylistSort.DEFAULT -> 0
            PlaylistSort.NAME -> directedText(comparePlaylistText(collator, name(a), name(b)), descending)
            PlaylistSort.COUNT -> if (descending) count(b).compareTo(count(a)) else count(a).compareTo(count(b))
            PlaylistSort.CREATOR -> comparePlaylistOptionalText(collator, creator(a), creator(b), descending)
        }
    }
    return list.sortedWith(comparator)
}

private fun playlistCollator(): Collator? = try {
    Collator.getInstance(Locale.CHINA)
} catch (e: Exception) {
    null
}

private fun directedText(result: Int, descending: Boolean): Int = if (descending) -result else result

private fun comparePlaylistText(collator: Collator?, a: String, b: String): Int {
    if (a == b) return 0
    if (collator != null) {
        val c = try {
            collator.compare(a, b)
        } catch (e: Exception) {
            0
        }
        if (c != 0) return c
    }
    return a.lowercase().compareTo(b.lowercase())
}

private fun comparePlaylistOptionalText(collator: Collator?, a: String, b: String, descending: Boolean): Int {
    val aEmpty = a.isBlank()
    val bEmpty = b.isBlank()
    if (aEmpty != bEmpty) return if (aEmpty) 1 else -1
    if (aEmpty) return 0
    return directedText(comparePlaylistText(collator, a, b), descending)
}

/**
 * 「歌单详情」里歌曲列表的展示顺序（2.0.3）。与「我的收藏」同一套选项与比较规则，
 * 只是默认项的描述写成歌单场景；持久化到 Session（prefs 键 `pl_song_sort` / `pl_song_desc`）。
 */
enum class PlaylistSongSort(val label: String, val desc: String) {
    /** 歌单原有顺序。 */
    DEFAULT("默认", "按歌单里的原有排列顺序"),
    NAME("歌名", "按歌名拼音 A→Z"),
    SINGER("歌手", "按歌手拼音 A→Z，未填歌手的排最后"),
    ALBUM("专辑", "按专辑拼音 A→Z，未填专辑的排最后"),
    DURATION("时长", "按歌曲时长从短到长");

    /** 映射到 [FavoriteSort] 以复用 [applyFavorites] 的比较规则。 */
    fun toFavoriteSort(): FavoriteSort = when (this) {
        DEFAULT -> FavoriteSort.DEFAULT
        NAME -> FavoriteSort.NAME
        SINGER -> FavoriteSort.SINGER
        ALBUM -> FavoriteSort.ALBUM
        DURATION -> FavoriteSort.DURATION
    }

    companion object {
        fun fromName(name: String?): PlaylistSongSort = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/** 歌单详情里的歌曲排序（委托 [applyFavorites]，空查询词不做过过滤）。 */
fun applyPlaylistSongs(
    list: List<Song>,
    sort: PlaylistSongSort = PlaylistSongSort.DEFAULT,
    descending: Boolean = false,
): List<Song> = applyFavorites(list, query = "", sort = sort.toFavoriteSort(), descending = descending)
