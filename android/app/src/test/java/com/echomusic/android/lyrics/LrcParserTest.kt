package com.echomusic.android.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {
    private val sample = """
        [ti:测试歌曲]
        [ar:歌手]
        [offset:0]
        [00:00.00]第一行
        [00:02.25]第二行
        [00:04.5]第三行
        [00:06]第四行
        [00:08.500]重复行
        [00:10.00][00:20.00]副歌
        [00:12.34]
        没有时间标签的行
    """.trimIndent()

    @Test
    fun parsesLrcLinesAndSortsByTime() {
        val lines = LrcParser.parse(sample)
        assertEquals(7, lines.size)
        assertEquals(listOf(0L, 2250L, 4500L, 6000L, 8500L, 10000L, 20000L), lines.map { it.timeMs })
        assertEquals("第一行", lines[0].text)
        assertEquals("第二行", lines[1].text)
        assertEquals("第三行", lines[2].text)
        assertEquals("第四行", lines[3].text)
        assertEquals("重复行", lines[4].text)
        assertEquals("副歌", lines[5].text)
        assertEquals("副歌", lines[6].text)
    }

    @Test
    fun ignoresMetadataAndEmptyLines() {
        val lines = LrcParser.parse("[ti:标题]\n[ar:歌手]\n[00:01.00]\n")
        assertEquals(0, lines.size)
        assertEquals(0, LrcParser.parse("").size)
    }

    @Test
    fun handlesCrlfAndBom() {
        val lines = LrcParser.parse("\uFEFF[00:01.00]你好\r\n[00:03.50]世界\r\n")
        assertEquals(2, lines.size)
        assertEquals("你好", lines[0].text)
        assertEquals(3500L, lines[1].timeMs)
    }

    @Test
    fun indexAtFindsCurrentLine() {
        val lines = LrcParser.parse(sample)
        assertEquals(-1, LrcParser.indexAt(emptyList(), 1000))
        assertEquals(0, LrcParser.indexAt(lines, 0))
        assertEquals(0, LrcParser.indexAt(lines, 2249))
        assertEquals(1, LrcParser.indexAt(lines, 2250))
        assertEquals(4, LrcParser.indexAt(lines, 9000))
        assertEquals(6, LrcParser.indexAt(lines, 999_999))
    }
}
