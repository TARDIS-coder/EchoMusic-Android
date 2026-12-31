package com.echomusic.android.lyrics

import kotlin.math.max

/**
 * 一个「字」以及它在 [LyricLine.text] 中的 UTF-16 区间（用于 Compose AnnotatedString 的 SpanStyle）。
 * 时间使用与 [LyricLine.timeMs] 相同的绝对毫秒。
 */
data class LyricGlyph(
    val startIndex: Int,
    val endIndex: Int,
    val startMs: Long,
    val endMs: Long,
)

/**
 * Apple Music 风格的逐字高亮时间轴（不依赖 Android / Compose，方便单测）。
 *
 * 对应 Apple Music 风格插件里 AMLL 的 word mask：
 * - 逐字歌词（KRC）按 segments 的 offset / duration 给每个字排时间；一个片段包含多个字时均分该片段时长；
 * - 没有逐字时间（LRC）时，把整行按 [glyphs] 的 lineEndMs 均分给每个字（AMLL 也是把整行当成一个 word 来扫）；
 * - 每个字的亮度用 smoothstep 从 0 过渡到 1，近似 AMLL 默认 fadeWidth=0.5em 的柔和扫光边缘；
 * - 当前行未唱的字仍以暗色显示（由 UI 的底透明度决定），已唱过/正在唱的字渐亮到纯白。
 */
object LyricSweep {

    private data class TimedUnit(
        val text: String,
        val startMs: Long,
        val endMs: Long,
    )

    /**
     * 把一行歌词拆成带时间的字。返回的区间始终按 [LyricLine.text] 的显示文本计算；
     * 如果 KRC 片段拼接后与显示文本对不上，会退回按整行均分，保证索引不越界。
     */
    fun glyphs(line: LyricLine, lineEndMs: Long): List<LyricGlyph> {
        val fromSegments = glyphsFromSegments(line)
        if (fromSegments != null) return fromSegments
        return glyphsFromWholeLine(line, lineEndMs)
    }

    /** 返回每个字在 [positionMs] 时的高亮进度（0..1），与 glyphs 一一对应。 */
    fun alphas(glyphs: List<LyricGlyph>, positionMs: Long): FloatArray =
        FloatArray(glyphs.size) { index -> alphaAt(glyphs[index], positionMs) }

    /**
     * 单个字的扫光进度：起点前 0，终点后 1，中间用 smoothstep 做柔和过渡。
     * 零时长片段在到达起点时直接算已唱完（KRC 里偶发的空片段 / 停顿边界不会卡住整行）。
     */
    fun alphaAt(glyph: LyricGlyph, positionMs: Long): Float {
        if (positionMs < glyph.startMs) return 0f
        if (positionMs >= glyph.endMs) return 1f
        val span = glyph.endMs - glyph.startMs
        if (span <= 0L) return 1f
        val t = ((positionMs - glyph.startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun glyphsFromSegments(line: LyricLine): List<LyricGlyph>? {
        if (line.segments.isEmpty()) return null
        val units = ArrayList<TimedUnit>()
        val fullText = StringBuilder()
        for (segment in line.segments) {
            val codePoints = segment.text.codePoints().toArray()
            val count = codePoints.size
            if (count == 0) continue
            val start = line.timeMs + segment.offsetMs
            val duration = segment.durationMs.coerceAtLeast(0L)
            for (i in codePoints.indices) {
                val text = String(Character.toChars(codePoints[i]))
                units.add(
                    TimedUnit(
                        text = text,
                        startMs = start + duration * i / count,
                        endMs = start + duration * (i + 1) / count,
                    ),
                )
                fullText.append(text)
            }
        }
        if (units.isEmpty()) return null

        // KRC parser 会对拼接文本做 trim；这里同样去掉首尾空白，使字与显示文本严格一一对应。
        var first = 0
        var last = units.size - 1
        while (first <= last && units[first].text.all { it.isWhitespace() }) first++
        while (last >= first && units[last].text.all { it.isWhitespace() }) last--
        if (first > last) {
            return if (line.text.isEmpty()) emptyList() else null
        }
        val trimmed = units.subList(first, last + 1)
        val trimmedText = trimmed.joinToString(separator = "") { it.text }
        if (trimmedText != line.text) return null

        val result = ArrayList<LyricGlyph>(trimmed.size)
        var index = 0
        for (unit in trimmed) {
            val end = index + unit.text.length
            result.add(LyricGlyph(index, end, unit.startMs, unit.endMs))
            index = end
        }
        return result
    }

    private fun glyphsFromWholeLine(line: LyricLine, lineEndMs: Long): List<LyricGlyph> {
        val text = line.text
        if (text.isEmpty()) return emptyList()
        val codePoints = text.codePoints().toArray()
        val count = codePoints.size
        val start = line.timeMs
        val end = when {
            line.durationMs > 0L -> start + line.durationMs
            lineEndMs > start -> lineEndMs
            else -> start + max(1L, count.toLong())
        }
        val duration = (end - start).coerceAtLeast(0L)
        val result = ArrayList<LyricGlyph>(count)
        var index = 0
        for (i in codePoints.indices) {
            val unit = String(Character.toChars(codePoints[i]))
            val unitStart = start + duration * i / count
            val unitEnd = start + duration * (i + 1) / count
            result.add(LyricGlyph(index, index + unit.length, unitStart, unitEnd))
            index += unit.length
        }
        return result
    }
}
