package com.echomusic.android.lyrics

/**
 * 歌词正则过滤：每行一条规则，`正则=>替换文本`；不带 `=>` 的规则表示删除匹配行。
 * 替换文本支持 `$1` 等分组引用。非法正则会被跳过（不计入错误，避免界面崩溃）。
 */
object LyricFilter {

    data class Rule(val pattern: String, val regex: Regex?, val replacement: String?)

    fun parseRules(raw: String): List<Rule> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line ->
                val idx = line.indexOf("=>")
                val pattern = if (idx >= 0) line.substring(0, idx).trim() else line
                val replacement = if (idx >= 0) line.substring(idx + 2) else null
                val regex = try {
                    Regex(pattern)
                } catch (e: Exception) {
                    null
                }
                Rule(pattern, regex, replacement)
            }
            .filter { it.regex != null }
            .toList()
    }

    /** 应用规则：删除 / 替换命中行；被修改的行会清空逐字片段（避免文本与时间轴不一致）。 */
    fun apply(lines: List<LyricLine>, raw: String): List<LyricLine> {
        val rules = parseRules(raw)
        if (rules.isEmpty()) return lines
        val out = ArrayList<LyricLine>(lines.size)
        for (line in lines) {
            var text = line.text
            var dropped = false
            var changed = false
            for (rule in rules) {
                val regex = rule.regex ?: continue
                if (!regex.containsMatchIn(text)) continue
                if (rule.replacement == null) {
                    dropped = true
                    break
                }
                val next = regex.replace(text, rule.replacement)
                if (next != text) {
                    text = next
                    changed = true
                }
            }
            if (dropped) continue
            val trimmed = text.trim()
            if (trimmed.isEmpty()) continue
            out.add(
                if (changed) LyricLine(line.timeMs, trimmed) else line,
            )
        }
        return out
    }
}
