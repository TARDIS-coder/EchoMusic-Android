package com.echomusic.android.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricFilterTest {

    private fun line(time: Long, text: String): LyricLine = LyricLine(time, text)

    @Test
    fun parsesRulesWithAndWithoutReplacement() {
        val rules = LyricFilter.parseRules(
            """
            # 注释行
            作词.*
            作曲.*=>[曲]
           
        
            [谱曲].*
            """.trimIndent(),
        )
        assertEquals(3, rules.size)
        assertEquals("作词.*", rules[0].pattern)
        assertEquals(null, rules[0].replacement)
        assertEquals("作曲.*", rules[1].pattern)
        assertEquals("[曲]", rules[1].replacement)
        assertEquals("[谱曲].*", rules[2].pattern)
    }

    @Test
    fun skipsInvalidRegexAndKeepsValidOnes() {
        val rules = LyricFilter.parseRules("([未闭合=>x\n作词.*")
        assertEquals(1, rules.size)
        assertEquals("作词.*", rules[0].pattern)
    }

    @Test
    fun dropsMatchingLinesWhenNoReplacement() {
        val lines = listOf(line(0, "作词：周杰伦"), line(1000, "故事的小黄花"), line(2000, "作曲：周杰伦"))
        val out = LyricFilter.apply(lines, "作词.*\n作曲.*")
        assertEquals(1, out.size)
        assertEquals("故事的小黄花", out[0].text)
        assertEquals(1000L, out[0].timeMs)
    }

    @Test
    fun replacesMatchedTextAndClearsWordByWordSegments() {
        val krcLine = LyricLine(
            timeMs = 0,
            text = "Hello World",
            durationMs = 1000,
            segments = listOf(LyricSegment(0, 500, "Hello"), LyricSegment(500, 500, " World")),
        )
        val untouched = line(2000, "原样保留")
        val out = LyricFilter.apply(listOf(krcLine, untouched), "World=>世界")
        assertEquals(2, out.size)
        assertEquals("Hello 世界", out[0].text)
        assertTrue(out[0].segments.isEmpty())
        assertEquals(0L, out[0].durationMs)
        // 未命中的行原样保留（逐字信息不丢）
        assertEquals(untouched, out[1])
    }

    @Test
    fun replacementCanUseCaptureGroups() {
        val out = LyricFilter.apply(
            listOf(line(0, "词：周杰伦"), line(1000, "曲：周杰伦")),
            "词：(.*)=>作词：$1\n曲：(.*)=>作曲：$1",
        )
        assertEquals(listOf("作词：周杰伦", "作曲：周杰伦"), out.map { it.text })
    }

    @Test
    fun emptyRulesReturnOriginalList() {
        val lines = listOf(line(0, "a"), line(1000, "b"))
        assertEquals(lines, LyricFilter.apply(lines, ""))
        assertEquals(lines, LyricFilter.apply(lines, "   \n# only comment"))
    }

    @Test
    fun dropsLinesThatBecomeBlankAfterReplacement() {
        val out = LyricFilter.apply(listOf(line(0, "♪♪"), line(1000, "留下")), "♪=>")
        assertEquals(1, out.size)
        assertEquals("留下", out[0].text)
    }
}
