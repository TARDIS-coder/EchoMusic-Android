package com.echomusic.android.core

import org.json.JSONObject

/** 更新清单（`update.json`）。除 `versionCode` 外都可缺省，旧清单也能解析。 */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String = "",
    val notes: String = "",
    val apkUrl: String = "",
    /** APK 字节数，0 表示清单没给。 */
    val sizeBytes: Long = 0L,
    /** 发布日期（`yyyy-MM-dd` 之类，原样展示）。 */
    val publishedAt: String = "",
) {
    /** 更新说明按行拆成要点（去掉行首的 `-` / `•` / `·`，丢弃空行）。 */
    val highlights: List<String> get() = AppUpdate.splitNotes(notes)
}

/** 一次「检查更新」的结论。 */
sealed interface UpdateCheckResult {
    /** 远端有更新版本。 */
    data class Available(val info: UpdateInfo) : UpdateCheckResult

    /** 已是最新（[latest] 为远端清单里的 versionCode）。 */
    data class UpToDate(val current: Int, val latest: Int) : UpdateCheckResult

    /** 所有更新源都拿不到可解析的清单。 */
    data class Failed(val reason: String = "") : UpdateCheckResult
}

/**
 * 应用更新检查：依次尝试 [UPDATE_URLS] 里的远程 `update.json`，格式
 * `{"versionCode": 21, "versionName": "1.18.0", "notes": "…", "apkUrl": "https://…",
 *   "sizeBytes": 17259979, "publishedAt": "2026-12-30"}`。
 *
 * 清单放在 GitHub 仓库根目录，三个源（jsDelivr CDN / raw.githubusercontent / GitHub Pages）任一个可达即可；
 * 逐个尝试，第一个能解析出清单的源定结论。只跳浏览器下载，不做应用内安装。
 */
object AppUpdate {

    /**
     * 更新源（按优先顺序）：仓库根目录 `update.json` 的多个镜像。
     * 前几条是国内实测可达的 jsDelivr 节点与 GitHub 加速代理（cdn.jsdelivr.net / raw.githubusercontent
     * 在部分网络下会被重置），最后是官方直连与 GitHub Pages 兜底。
     */
    val UPDATE_URLS: List<String> = listOf(
        "https://fastly.jsdelivr.net/gh/TARDIS-coder/EchoMusic-Android@main/update.json",
        "https://gcore.jsdelivr.net/gh/TARDIS-coder/EchoMusic-Android@main/update.json",
        "https://jsd.onmicrosoft.cn/gh/TARDIS-coder/EchoMusic-Android@main/update.json",
        "https://gh-proxy.com/https://raw.githubusercontent.com/TARDIS-coder/EchoMusic-Android/main/update.json",
        "https://ghproxy.net/https://raw.githubusercontent.com/TARDIS-coder/EchoMusic-Android/main/update.json",
        "https://cdn.jsdelivr.net/gh/TARDIS-coder/EchoMusic-Android@main/update.json",
        "https://raw.githubusercontent.com/TARDIS-coder/EchoMusic-Android/main/update.json",
        "https://tardis-coder.github.io/EchoMusic-Android/update.json",
    )

    fun isNewer(remoteCode: Int, currentCode: Int): Boolean = remoteCode > currentCode

    /** 解析清单；坏 JSON / 缺 `versionCode` / `versionCode <= 0` 一律返回 null。 */
    fun parse(raw: String): UpdateInfo? {
        return try {
            val o = JSONObject(raw)
            val code = o.optInt("versionCode", 0)
            if (code <= 0) return null
            UpdateInfo(
                versionCode = code,
                versionName = o.optString("versionName").trim(),
                notes = o.optString("notes"),
                apkUrl = o.optString("apkUrl").trim(),
                sizeBytes = o.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                publishedAt = o.optString("publishedAt").trim(),
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 更新说明拆条：按行切开，去掉行首的 `-` / `*` / `•` / `·` 与空白，丢弃空行。
     * 没有换行的整段说明会作为一条返回。
     */
    fun splitNotes(notes: String): List<String> {
        if (notes.isBlank()) return emptyList()
        return notes.lineSequence()
            .map { line ->
                line.trim()
                    .removePrefix("-")
                    .removePrefix("*")
                    .removePrefix("•")
                    .removePrefix("·")
                    .trim()
            }
            .filter { it.isNotEmpty() }
            .toList()
    }

    /**
     * 单个源的结论：`raw` 为 null（请求失败）或解析不出清单 → null（换下一个源）；
     * 能解析 → 比 versionCode，给出 [UpdateCheckResult.Available] 或 [UpdateCheckResult.UpToDate]。
     */
    fun decide(raw: String?, currentCode: Int): UpdateCheckResult? {
        val info = parse(raw ?: return null) ?: return null
        return if (isNewer(info.versionCode, currentCode)) {
            UpdateCheckResult.Available(info)
        } else {
            UpdateCheckResult.UpToDate(current = currentCode, latest = info.versionCode)
        }
    }

    /** 汇总所有源的响应（按顺序，第一个能解析的源说了算）；全失败 → [UpdateCheckResult.Failed]。 */
    fun decideAll(responses: List<String?>, currentCode: Int): UpdateCheckResult {
        for (raw in responses) {
            decide(raw, currentCode)?.let { return it }
        }
        return UpdateCheckResult.Failed()
    }
}
