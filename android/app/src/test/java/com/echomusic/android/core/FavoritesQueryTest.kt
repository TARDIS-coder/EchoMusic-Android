package com.echomusic.android.core

import com.echomusic.android.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Collator
import java.util.Locale

/**
 * 「我的收藏」过滤 + 排序纯函数（[applyFavorites]）的 JVM 单测。
 *
 * 中文排序断言以同一个 `Collator.getInstance(Locale.CHINA)` 为基准（JDK 与 Android ICU 的中文排序表
 * 不一定一致：本机 JDK 17 的 zh 排序表并非拼音序，Android 运行时才是），
 * 另外用拉丁字母名字断言确定的字典序（大小写不敏感），避免把环境相关的排序表写死进测试。
 */
class FavoritesQueryTest {

    private val zh: Collator = Collator.getInstance(Locale.CHINA)

    private fun song(
        id: String,
        name: String,
        singer: String = "",
        album: String = "",
        durationMs: Long = 0L,
    ) = Song(id = id, hash = "h-$id", name = name, singer = singer, album = album, durationMs = durationMs)

    private fun List<Song>.ids() = map { it.id }

    /** 以中文 Collator 为基准的期望顺序（与实现同源，不依赖具体 JDK 的中文排序表）。 */
    private fun expected(key: (Song) -> String, list: List<Song>, descending: Boolean): List<String> =
        list.sortedWith { a, b ->
            val c = zh.compare(key(a), key(b))
            if (descending) -c else c
        }.ids()

    private val sample = listOf(
        song("a", "晴天", singer = "周杰伦", album = "叶惠美", durationMs = 269_000L),
        song("b", "稻香", singer = "周杰伦", album = "魔杰座", durationMs = 223_000L),
        song("c", "告白气球", singer = "周杰伦", album = "周杰伦的床边故事", durationMs = 215_000L),
        song("d", "爱情转移", singer = "陈奕迅", album = "认了吧", durationMs = 259_000L),
        song("e", "修炼爱情", singer = "林俊杰", album = "因你而在", durationMs = 277_000L),
    )

    private val storageOrder = listOf("a", "b", "c", "d", "e")

    // ---------- 默认顺序 ----------

    @Test
    fun defaultKeepsStorageOrder() {
        assertEquals(storageOrder, applyFavorites(sample, "", FavoriteSort.DEFAULT, false).ids())
    }

    @Test
    fun defaultDescendingReversesStorageOrder() {
        assertEquals(listOf("e", "d", "c", "b", "a"), applyFavorites(sample, "", FavoriteSort.DEFAULT, true).ids())
    }

    @Test
    fun defaultWithoutQueryReturnsSameOrderForBlankQuery() {
        assertEquals(sample, applyFavorites(sample, "   ", FavoriteSort.DEFAULT, false))
    }

    @Test
    fun fromNameParsesAndFallsBackToDefault() {
        assertEquals(FavoriteSort.DEFAULT, FavoriteSort.fromName(null))
        assertEquals(FavoriteSort.DEFAULT, FavoriteSort.fromName(""))
        assertEquals(FavoriteSort.DEFAULT, FavoriteSort.fromName("NO_SUCH_SORT"))
        assertEquals(FavoriteSort.DURATION, FavoriteSort.fromName("DURATION"))
        assertEquals(FavoriteSort.SINGER, FavoriteSort.fromName("SINGER"))
        assertEquals(5, FavoriteSort.entries.size)
    }

    // ---------- 按字段排序 ----------

    @Test
    fun sortByNameUsesChineseCollator() {
        val asc = applyFavorites(sample, "", FavoriteSort.NAME, false).ids()
        assertEquals(expected({ it.name }, sample, false), asc)
        // 确实重排了，而不是原样返回收藏顺序
        assertNotEquals(storageOrder, asc)
    }

    @Test
    fun sortByNameDescendingReversesAscending() {
        val asc = applyFavorites(sample, "", FavoriteSort.NAME, false).ids()
        assertEquals(asc.reversed(), applyFavorites(sample, "", FavoriteSort.NAME, true).ids())
    }

    @Test
    fun sortByLatinNameIsAlphabeticalIgnoringCase() {
        val list = listOf(
            song("1", "banana"),
            song("2", "Apple"),
            song("3", "cherry"),
            song("4", "apricot"),
        )
        assertEquals(listOf("2", "4", "1", "3"), applyFavorites(list, "", FavoriteSort.NAME, false).ids())
        assertEquals(listOf("3", "1", "4", "2"), applyFavorites(list, "", FavoriteSort.NAME, true).ids())
    }

    @Test
    fun sortBySingerUsesCollatorAndKeepsSameSingerTogether() {
        val asc = applyFavorites(sample, "", FavoriteSort.SINGER, false).ids()
        assertEquals(expected({ it.singer }, sample, false), asc)
        // 同一歌手的歌保持收藏顺序
        val zhou = sample.filter { it.singer == "周杰伦" }.map { it.id }
        assertEquals(zhou, asc.filter { it in zhou })
    }

    @Test
    fun sortByAlbumUsesCollator() {
        val asc = applyFavorites(sample, "", FavoriteSort.ALBUM, false).ids()
        assertEquals(expected({ it.album }, sample, false), asc)
        assertNotEquals(storageOrder, asc)
        val desc = applyFavorites(sample, "", FavoriteSort.ALBUM, true).ids()
        assertEquals(asc.reversed(), desc)
    }

    @Test
    fun sortByDurationAscendingAndDescending() {
        assertEquals(listOf("c", "b", "d", "a", "e"), applyFavorites(sample, "", FavoriteSort.DURATION, false).ids())
        assertEquals(listOf("e", "a", "d", "b", "c"), applyFavorites(sample, "", FavoriteSort.DURATION, true).ids())
    }

    @Test
    fun equalKeysKeepStorageOrder() {
        val sameSinger = listOf(
            song("1", "乙", singer = "同一人"),
            song("2", "甲", singer = "同一人"),
            song("3", "丙", singer = "同一人"),
        )
        assertEquals(listOf("1", "2", "3"), applyFavorites(sameSinger, "", FavoriteSort.SINGER, false).ids())
        assertEquals(listOf("1", "2", "3"), applyFavorites(sameSinger, "", FavoriteSort.SINGER, true).ids())

        // 时长相同也保持收藏顺序
        val sameDuration = listOf(
            song("x", "X", durationMs = 200_000L),
            song("y", "Y", durationMs = 200_000L),
        )
        assertEquals(listOf("x", "y"), applyFavorites(sameDuration, "", FavoriteSort.DURATION, false).ids())
        assertEquals(listOf("x", "y"), applyFavorites(sameDuration, "", FavoriteSort.DURATION, true).ids())
    }

    // ---------- 空值排最后 ----------

    @Test
    fun emptySingerSortsLast() {
        val mixed = listOf(
            song("e1", "空歌手", singer = ""),
            song("zhou", "晴天", singer = "周杰伦"),
            song("blank", "空白歌手", singer = "  "),
            song("chen", "十年", singer = "陈奕迅"),
            song("lin", "江南", singer = "林俊杰"),
        )
        val asc = applyFavorites(mixed, "", FavoriteSort.SINGER, false).ids()
        assertEquals(listOf("e1", "blank"), asc.takeLast(2))
        // 非空的三首在前，且按 Collator 排
        assertEquals(expected({ it.singer }, mixed.filter { it.singer.isNotBlank() }, false), asc.take(3))
    }

    @Test
    fun emptyAlbumSortsLast() {
        val mixed = listOf(
            song("e1", "空专辑", album = ""),
            song("fan", "星晴", album = "范特西"),
            song("blank", "空白专辑", album = "   "),
            song("ba", "龙卷风", album = "八度空间"),
        )
        val asc = applyFavorites(mixed, "", FavoriteSort.ALBUM, false).ids()
        assertEquals(listOf("e1", "blank"), asc.takeLast(2))
        assertEquals(expected({ it.album }, mixed.filter { it.album.isNotBlank() }, false), asc.take(2))
    }

    @Test
    fun emptySingerAndAlbumStayLastEvenWhenDescending() {
        val bySinger = listOf(
            song("e1", "空歌手", singer = ""),
            song("zhou", "晴天", singer = "周杰伦"),
            song("chen", "十年", singer = "陈奕迅"),
            song("lin", "江南", singer = "林俊杰"),
        )
        val desc = applyFavorites(bySinger, "", FavoriteSort.SINGER, true).ids()
        assertEquals("e1", desc.last())
        assertEquals(
            expected({ it.singer }, bySinger.filter { it.singer.isNotBlank() }, true),
            desc.dropLast(1),
        )

        val byAlbum = listOf(
            song("e1", "空专辑", album = ""),
            song("fan", "星晴", album = "范特西"),
            song("ba", "龙卷风", album = "八度空间"),
        )
        assertEquals("e1", applyFavorites(byAlbum, "", FavoriteSort.ALBUM, false).ids().last())
        assertEquals("e1", applyFavorites(byAlbum, "", FavoriteSort.ALBUM, true).ids().last())
        assertEquals(
            expected({ it.album }, byAlbum.filter { it.album.isNotBlank() }, true),
            applyFavorites(byAlbum, "", FavoriteSort.ALBUM, true).ids().dropLast(1),
        )
    }

    // ---------- 关键词过滤 ----------

    @Test
    fun filterMatchesNameSingerOrAlbum() {
        assertEquals(listOf("a"), applyFavorites(sample, "晴天", FavoriteSort.DEFAULT, false).ids())
        assertEquals(listOf("d", "e"), applyFavorites(sample, "爱", FavoriteSort.DEFAULT, false).ids())
        assertEquals(listOf("b"), applyFavorites(sample, "魔杰座", FavoriteSort.DEFAULT, false).ids())
        assertEquals(listOf("a", "b", "c"), applyFavorites(sample, "周杰伦", FavoriteSort.DEFAULT, false).ids())
    }

    @Test
    fun filterIgnoresCaseAndTrimsQuery() {
        val list = listOf(
            song("1", "Love Story", singer = "Taylor Swift", album = "Fearless"),
            song("2", "晴天", singer = "周杰伦", album = "叶惠美"),
        )
        assertEquals(listOf("1"), applyFavorites(list, "  LOVE  ", FavoriteSort.DEFAULT, false).ids())
        assertEquals(listOf("1"), applyFavorites(list, "taylor", FavoriteSort.DEFAULT, false).ids())
        assertEquals(listOf("1"), applyFavorites(list, "fearless", FavoriteSort.DEFAULT, false).ids())
        // 过滤后保留原相对顺序（默认排序）
        assertEquals(listOf("1", "2"), applyFavorites(list, "   ", FavoriteSort.DEFAULT, false).ids())
    }

    @Test
    fun filterWithNoMatchReturnsEmpty() {
        assertTrue(applyFavorites(sample, "不存在的歌", FavoriteSort.DEFAULT, false).isEmpty())
        assertTrue(applyFavorites(sample, "zzzz", FavoriteSort.NAME, true).isEmpty())
    }

    @Test
    fun filterThenSortCombination() {
        // 只在「周杰伦」的三首（a/b/c）里按歌名排序
        val matched = sample.filter { it.id in setOf("a", "b", "c") }
        val byName = applyFavorites(sample, " 周杰伦 ", FavoriteSort.NAME, false).ids()
        assertEquals(expected({ it.name }, matched, false), byName)
        assertEquals(expected({ it.name }, matched, true), applyFavorites(sample, "周杰伦", FavoriteSort.NAME, true).ids())
        // 过滤 + 专辑
        assertEquals(
            expected({ it.album }, matched, true),
            applyFavorites(sample, "周杰伦", FavoriteSort.ALBUM, true).ids(),
        )
        // 过滤 + 时长：告白气球(215) < 稻香(223) < 晴天(269)
        assertEquals(listOf("c", "b", "a"), applyFavorites(sample, "周杰伦", FavoriteSort.DURATION, false).ids())
    }

    @Test
    fun emptyInputReturnsEmpty() {
        assertTrue(applyFavorites(emptyList(), "", FavoriteSort.DEFAULT, false).isEmpty())
        assertTrue(applyFavorites(emptyList(), "晴天", FavoriteSort.NAME, false).isEmpty())
    }
}
