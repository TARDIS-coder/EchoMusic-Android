package com.echomusic.android.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricSweepTest {

    private fun krcLine() = LyricLine(
        timeMs = 1000L,
        text = "你好世界",
        durationMs = 800L,
        segments = listOf(
            LyricSegment(0L, 200L, "你"),
            LyricSegment(200L, 200L, "好"),
            LyricSegment(400L, 200L, "世"),
            LyricSegment(600L, 200L, "界"),
        ),
    )

    @Test
    fun krcGlyphsFollowSegmentTimingsAndUtf16Ranges() {
        val glyphs = LyricSweep.glyphs(krcLine(), lineEndMs = 9000L)

        assertEquals(4, glyphs.size)
        assertEquals(listOf(1000L, 1200L, 1400L, 1600L), glyphs.map { it.startMs })
        assertEquals(listOf(1200L, 1400L, 1600L, 1800L), glyphs.map { it.endMs })
        assertEquals(listOf(0, 1, 2, 3), glyphs.map { it.startIndex })
        assertEquals(listOf(1, 2, 3, 4), glyphs.map { it.endIndex })
    }

    @Test
    fun krcBrightnessIsSmoothAndClamped() {
        val glyphs = LyricSweep.glyphs(krcLine(), lineEndMs = 9000L)

        val before = LyricSweep.alphas(glyphs, 999L)
        assertEquals(listOf(0f, 0f, 0f, 0f), before.toList())

        val middle = LyricSweep.alphas(glyphs, 1300L)
        assertEquals(1f, middle[0], 0.0001f)
        assertEquals(0.5f, middle[1], 0.0001f)
        assertEquals(0f, middle[2], 0.0001f)
        assertEquals(0f, middle[3], 0.0001f)

        val after = LyricSweep.alphas(glyphs, 1800L)
        assertEquals(listOf(1f, 1f, 1f, 1f), after.toList())
    }

    @Test
    fun multiCharacterSegmentSplitsDurationEvenly() {
        val line = LyricLine(
            timeMs = 1000L,
            text = "你好",
            durationMs = 400L,
            segments = listOf(LyricSegment(0L, 400L, "你好")),
        )

        val glyphs = LyricSweep.glyphs(line, lineEndMs = 9000L)
        assertEquals(2, glyphs.size)
        assertEquals(1000L, glyphs[0].startMs)
        assertEquals(1200L, glyphs[0].endMs)
        assertEquals(1200L, glyphs[1].startMs)
        assertEquals(1400L, glyphs[1].endMs)
        assertEquals(0, glyphs[0].startIndex)
        assertEquals(1, glyphs[0].endIndex)
        assertEquals(1, glyphs[1].startIndex)
        assertEquals(2, glyphs[1].endIndex)
    }

    @Test
    fun lrcLineIsSpreadAcrossLineEnd() {
        val line = LyricLine(timeMs = 2000L, text = "abcd")
        val glyphs = LyricSweep.glyphs(line, lineEndMs = 6000L)

        assertEquals(4, glyphs.size)
        assertEquals(listOf(2000L, 3000L, 4000L, 5000L), glyphs.map { it.startMs })
        assertEquals(listOf(3000L, 4000L, 5000L, 6000L), glyphs.map { it.endMs })
    }

    @Test
    fun lineDurationWinsOverFallbackEnd() {
        val line = LyricLine(timeMs = 1000L, text = "abcd", durationMs = 500L)
        val glyphs = LyricSweep.glyphs(line, lineEndMs = 9999L)

        assertEquals(1000L, glyphs.first().startMs)
        assertEquals(1500L, glyphs.last().endMs)
    }

    @Test
    fun mismatchedSegmentsFallBackToWholeLine() {
        val line = LyricLine(
            timeMs = 2000L,
            text = "HELLO",
            durationMs = 1000L,
            segments = listOf(LyricSegment(0L, 400L, "你")),
        )
        val glyphs = LyricSweep.glyphs(line, lineEndMs = 6000L)

        assertEquals(5, glyphs.size)
        assertEquals(2000L, glyphs.first().startMs)
        assertEquals(3000L, glyphs.last().endMs)
        assertEquals(listOf(0, 1, 2, 3, 4), glyphs.map { it.startIndex })
    }

    @Test
    fun trimmedSegmentWhitespaceIsRemovedBeforeMapping() {
        val line = LyricLine(
            timeMs = 100L,
            text = "你好",
            durationMs = 700L,
            segments = listOf(
                LyricSegment(0L, 100L, " "),
                LyricSegment(100L, 200L, "你"),
                LyricSegment(300L, 200L, "好"),
                LyricSegment(500L, 100L, " "),
            ),
        )
        val glyphs = LyricSweep.glyphs(line, lineEndMs = 9000L)

        assertEquals(2, glyphs.size)
        assertEquals(200L, glyphs[0].startMs)
        assertEquals(400L, glyphs[0].endMs)
        assertEquals(400L, glyphs[1].startMs)
        assertEquals(600L, glyphs[1].endMs)
        assertEquals(0, glyphs[0].startIndex)
        assertEquals(1, glyphs[1].startIndex)
        assertEquals(2, glyphs[1].endIndex)
    }

    @Test
    fun emptyAndWhitespaceOnlyTextsYieldNoGlyphs() {
        assertEquals(0, LyricSweep.glyphs(LyricLine(1000L, ""), 5000L).size)
        assertEquals(
            0,
            LyricSweep.glyphs(
                LyricLine(1000L, "", durationMs = 200L, segments = listOf(LyricSegment(0L, 200L, " "))),
                5000L,
            ).size,
        )
    }

    @Test
    fun zeroDurationGlyphLightsAtItsStart() {
        val glyph = LyricGlyph(0, 1, 1000L, 1000L)
        assertEquals(0f, LyricSweep.alphaAt(glyph, 999L), 0.0001f)
        assertEquals(1f, LyricSweep.alphaAt(glyph, 1000L), 0.0001f)
    }

    @Test
    fun surrogatePairsUseUtf16IndexLengths() {
        val line = LyricLine(timeMs = 0L, text = "A😀B")
        val glyphs = LyricSweep.glyphs(line, lineEndMs = 3000L)

        assertEquals(3, glyphs.size)
        assertEquals(listOf(0, 1, 3), glyphs.map { it.startIndex })
        assertEquals(listOf(1, 3, 4), glyphs.map { it.endIndex })
    }

    @Test
    fun zeroLengthFallbackEndStillProducesNonDecreasingTimes() {
        val line = LyricLine(timeMs = 1000L, text = "ab")
        val glyphs = LyricSweep.glyphs(line, lineEndMs = 1000L)

        assertEquals(2, glyphs.size)
        assertEquals(1000L, glyphs.first().startMs)
        assertEquals(1002L, glyphs.last().endMs)
        assertEquals(0f, LyricSweep.alphaAt(glyphs[0], 999L), 0.0001f)
    }
}
