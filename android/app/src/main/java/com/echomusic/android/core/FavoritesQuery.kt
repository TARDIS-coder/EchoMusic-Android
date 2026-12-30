package com.echomusic.android.core

import com.echomusic.android.data.Song
import java.text.Collator
import java.util.Locale

/**
 * 「我的收藏」列表的展示顺序。枚举名即持久化到 Session（prefs 键 `fav_sort`）的值，
 * 读到未知值时由 [fromName] 回落到 [DEFAULT]。
 */
enum class FavoriteSort(val label: String, val desc: String) {
    /** 收藏（存储）顺序：最近收藏的在最前。 */
    DEFAULT("默认", "按收藏的先后顺序（最近收藏的在前）"),
    NAME("歌名", "按歌名拼音 A→Z"),
    SINGER("歌手", "按歌手拼音 A→Z，未填歌手的排最后"),
    ALBUM("专辑", "按专辑拼音 A→Z，未填专辑的排最后"),
    DURATION("时长", "按歌曲时长从短到长");

    companion object {
        fun fromName(name: String?): FavoriteSort = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/**
 * 收藏列表的「过滤 + 排序」纯函数（不依赖 Android / Session，JVM 单测可直接跑）。
 *
 * - 过滤：[query] 去掉首尾空白后，歌名 / 歌手 / 专辑 任一包含关键词即命中（忽略大小写）；
 *   空关键词不过滤。
 * - 排序：[FavoriteSort.DEFAULT] 保持传入（收藏）顺序；歌名 / 歌手 / 专辑用中文 Collator
 *   （拼音感排序，Collator 不可用时回退 `lowercase()` 比较），时长按毫秒数。
 *   空歌手 / 空专辑**永远排在最后**（不受 [descending] 影响，也不与其它非空条目比较）；
 *   其余字段的排序结果在 [descending] 为 true 时反向。
 * - 稳定排序：比较相等的条目保持收藏顺序；[FavoriteSort.DEFAULT] + [descending] 即整体倒序。
 */
fun applyFavorites(
    list: List<Song>,
    query: String = "",
    sort: FavoriteSort = FavoriteSort.DEFAULT,
    descending: Boolean = false,
): List<Song> {
    val q = query.trim()
    val filtered = if (q.isEmpty()) {
        list
    } else {
        list.filter { s ->
            s.name.contains(q, ignoreCase = true) ||
                s.singer.contains(q, ignoreCase = true) ||
                s.album.contains(q, ignoreCase = true)
        }
    }
    if (sort == FavoriteSort.DEFAULT) {
        return if (descending) filtered.reversed() else filtered
    }
    val collator = defaultCollator()
    val comparator = Comparator<Song> { a, b ->
        when (sort) {
            FavoriteSort.DEFAULT -> 0
            FavoriteSort.NAME -> directed(compareText(collator, a.name, b.name), descending)
            FavoriteSort.SINGER -> compareOptionalText(collator, a.singer, b.singer, descending)
            FavoriteSort.ALBUM -> compareOptionalText(collator, a.album, b.album, descending)
            FavoriteSort.DURATION -> directed(a.durationMs.compareTo(b.durationMs), descending)
        }
    }
    return filtered.sortedWith(comparator)
}

/** 中文 Collator；极少数环境拿不到时返回 null，由 [compareText] 回落为小写比较。 */
private fun defaultCollator(): Collator? = try {
    Collator.getInstance(Locale.CHINA)
} catch (e: Exception) {
    null
}

private fun directed(result: Int, descending: Boolean): Int = if (descending) -result else result

/** 文本比较：优先中文 Collator（拼音序）；Collator 不可用或判等时回退小写字典序。 */
private fun compareText(collator: Collator?, a: String, b: String): Int {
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

/** 可空（空白视为缺失）文本比较：空值恒排最后，非空值按 [descending] 决定方向。 */
private fun compareOptionalText(collator: Collator?, a: String, b: String, descending: Boolean): Int {
    val aEmpty = a.isBlank()
    val bEmpty = b.isBlank()
    if (aEmpty != bEmpty) return if (aEmpty) 1 else -1
    if (aEmpty) return 0
    return directed(compareText(collator, a, b), descending)
}
