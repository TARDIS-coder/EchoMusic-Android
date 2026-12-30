package com.echomusic.android.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KrcParserTest {

    /** 由 Node 脚本生成的 KRC 样本：明文 → XOR(key) → zlib deflate → 加 "krc1" 头 → base64。 */
    private val fixtureBase64 =
        "a3JjMTjb6lmXhg7x5M3012cduJ983NxeyBlO9ll/lZ71REWzAICpt54SooER8eXtjhWuhyWEZWxOObY860CLoG9T7+hO31HHJYTCoJTMb4Om8d7xaQPCznd6nr7LAwcN2FaZDReI6vJjbnQdDARB"

    private val fixtureText = "[ti:测试歌曲]\n[ar:测试歌手]\n[0,2000]<0,500,0>逐<500,500,0>字<1000,1000,0>歌词\n[2000,1500]<0,750,0>第<750,750,0>二行\n"

    @Test
    fun decodesRealKrcFixture() {
        val text = KrcDecoder.decodeBase64(fixtureBase64)
        assertEquals(fixtureText, text)
    }

    @Test
    fun rejectsGarbageAndShortInput() {
        assertNull(KrcDecoder.decodeBase64(""))
        assertNull(KrcDecoder.decodeBytes(byteArrayOf(1, 2, 3)))
        assertNull(KrcDecoder.decodeBase64("a3JjMTjb6lmXhg7x5M3012"))
    }

    @Test
    fun parsesLinesAndSegments() {
        val lines = KrcParser.parse(fixtureText)
        assertEquals(2, lines.size)

        val first = lines[0]
        assertEquals(0L, first.timeMs)
        assertEquals(2000L, first.durationMs)
        assertEquals("逐字歌词", first.text)
        assertTrue(first.isWordByWord)
        assertEquals(3, first.segments.size)
        assertEquals("逐", first.segments[0].text)
        assertEquals(0L, first.segments[0].offsetMs)
        assertEquals(500L, first.segments[0].durationMs)
        assertEquals("字", first.segments[1].text)

        val second = lines[1]
        assertEquals(2000L, second.timeMs)
        assertEquals("第二行", second.text)
        assertEquals(2, second.segments.size)
    }

    @Test
    fun ignoresMetadataAndBlankLines() {
        val lines = KrcParser.parse("[ti:歌名]\n[ar:歌手]\n\nnot a krc line\n[1000,1000]<0,100,0>啊\n")
        assertEquals(1, lines.size)
        assertEquals("啊", lines[0].text)
        assertEquals(1000L, lines[0].timeMs)
    }

    @Test
    fun toleratesMissingSegmentFlags() {
        val lines = KrcParser.parse("[0,1000]<0,500>你<500,500,0>好")
        assertEquals(1, lines.size)
        assertEquals("你好", lines[0].text)
        assertEquals(2, lines[0].segments.size)
    }

    @Test
    fun computesLineProgressAndSegmentIndex() {
        val line = LyricLine(
            timeMs = 1000L,
            text = "逐字歌词",
            durationMs = 2000L,
            segments = listOf(
                LyricSegment(0, 500, "逐"),
                LyricSegment(500, 500, "字"),
                LyricSegment(1000, 1000, "歌词"),
            ),
        )
        assertEquals(0f, KrcParser.lineProgress(line, 0L), 0.0001f)
        assertEquals(0.5f, KrcParser.lineProgress(line, 2000L), 0.0001f)
        assertEquals(1f, KrcParser.lineProgress(line, 9999L), 0.0001f)

        assertEquals(-1, KrcParser.segmentIndexAt(line, 999L))
        assertEquals(0, KrcParser.segmentIndexAt(line, 1000L))
        assertEquals(1, KrcParser.segmentIndexAt(line, 1600L))
        assertEquals(2, KrcParser.segmentIndexAt(line, 5000L))
    }

    @Test
    fun lrcLinesAreNotWordByWord() {
        val lines = LrcParser.parse("[00:01.00]第一行\n[00:02.50]第二行\n")
        assertEquals(2, lines.size)
        assertFalse(lines[0].isWordByWord)
        assertEquals(1000L, lines[0].timeMs)
        assertEquals(2500L, lines[1].timeMs)
        assertEquals(-1, LrcParser.indexAt(lines, 500L))
        assertEquals(0, LrcParser.indexAt(lines, 1000L))
        assertEquals(1, LrcParser.indexAt(lines, 3000L))
    }
}
