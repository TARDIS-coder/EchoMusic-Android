package com.echomusic.android.lyrics

/** 逐字片段：offsetMs 相对行首，durationMs 为该片段时长。 */
data class LyricSegment(val offsetMs: Long, val durationMs: Long, val text: String)

/**
 * 一行歌词。LRC 只有 timeMs + text；KRC 逐字歌词额外带 durationMs 与 segments。
 */
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val durationMs: Long = 0L,
    val segments: List<LyricSegment> = emptyList(),
) {
    val isWordByWord: Boolean get() = segments.isNotEmpty() && durationMs > 0L
}

/** 逐行 LRC 解析器：支持 [mm:ss.xx] / [mm:ss:xx] / [mm:ss] 以及一行多个时间标签。 */
object LrcParser {
    private val TAG = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")

    fun parse(raw: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        for (line in raw.lineSequence()) {
            val tags = TAG.findAll(line).toList()
            if (tags.isEmpty()) continue
            val text = line.substring(tags.last().range.last + 1).trim()
            if (text.isEmpty()) continue
            for (t in tags) {
                val minutes = t.groupValues[1].toLongOrNull() ?: continue
                val seconds = t.groupValues[2].toLongOrNull() ?: continue
                val frac = fractionMs(t.groupValues[3])
                out.add(LyricLine(minutes * 60_000L + seconds * 1000L + frac, text))
            }
        }
        out.sortBy { it.timeMs }
        return out
    }

    private fun fractionMs(raw: String): Long = when (raw.length) {
        0 -> 0L
        1 -> (raw.toLongOrNull() ?: 0L) * 100L
        2 -> (raw.toLongOrNull() ?: 0L) * 10L
        else -> (raw.take(3).toLongOrNull() ?: 0L)
    }

    /** 返回 positionMs 对应的歌词行下标；尚无歌词命中时返回 -1。 */
    fun indexAt(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.size - 1
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }
}
