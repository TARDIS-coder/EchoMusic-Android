package com.echomusic.android.lyrics

/**
 * 酷狗 KRC 逐字歌词解析器。
 *
 * KRC 文本（解码后）形如：
 * ```
 * [ti:晴天]
 * [ar:周杰伦]
 * [0,2250]<0,160,0>晴<160,160,0>天<320,160,0> ...
 * [2250,2250]<0,450,0>词<450,450,0>：<900,450,0>周<1350,450,0>杰<1800,450,0>伦
 * ```
 * 行格式为 `[startMs,durationMs]` 后跟若干 `<offsetMs,durationMs,flags>text` 片段。
 */
object KrcParser {
    private val LINE = Regex("^\\[(-?\\d+),(\\d+)\\](.*)$")
    private val SEGMENT = Regex("<(-?\\d+),(\\d+)(?:,-?\\d+)?>([^<]*)")

    fun parse(text: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val m = LINE.matchEntire(line) ?: continue
            val start = m.groupValues[1].toLongOrNull() ?: continue
            val duration = m.groupValues[2].toLongOrNull() ?: 0L
            val body = m.groupValues[3]
            val segments = ArrayList<LyricSegment>()
            val sb = StringBuilder()
            for (sm in SEGMENT.findAll(body)) {
                val offset = sm.groupValues[1].toLongOrNull() ?: 0L
                val segDuration = sm.groupValues[2].toLongOrNull() ?: 0L
                val segText = sm.groupValues[3]
                segments.add(LyricSegment(offset, segDuration, segText))
                sb.append(segText)
            }
            val content = sb.toString().trim()
            if (content.isEmpty()) continue
            out.add(LyricLine(start.coerceAtLeast(0L), content, duration, segments))
        }
        out.sortBy { it.timeMs }
        return out
    }

    /** 根据毫秒位置换算当前行内已演唱进度（0..1），用于逐字高亮。 */
    fun lineProgress(line: LyricLine, positionMs: Long): Float {
        if (line.durationMs <= 0L) return if (positionMs >= line.timeMs) 1f else 0f
        return ((positionMs - line.timeMs).toFloat() / line.durationMs.toFloat()).coerceIn(0f, 1f)
    }

    /** 返回某行在 positionMs 时刻正在演唱的片段下标；未开始返回 -1，已结束返回最后一个。 */
    fun segmentIndexAt(line: LyricLine, positionMs: Long): Int {
        if (line.segments.isEmpty()) return -1
        val elapsed = positionMs - line.timeMs
        var index = -1
        for (i in line.segments.indices) {
            if (line.segments[i].offsetMs <= elapsed) index = i else break
        }
        return index
    }
}
