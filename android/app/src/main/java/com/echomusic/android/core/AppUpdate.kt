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
    /** 更新清单协议要求的最低客户端协议版本；旧客户端会忽略这个字段。 */
    val minUpdaterProtocol: Int = 1,
    /** 可选的更新卡片描述（内联或带 cardUrl 的远程入口）。 */
    val updateCard: UpdateCardSpec? = null,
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
 * 清单放在 GitHub 仓库根目录，[UPDATE_URLS] 里的镜像任一个可达即可；并发拉取后取
 * **versionCode 最大**的那份清单定结论（CDN 有缓存，可能还留着旧清单，不能拿第一个可解析的就下结论）。
 * 2.0.3 起下载改走应用内（[com.echomusic.android.data.ApkDownloader]）并交给系统安装器，不再跳浏览器。
 */
object AppUpdate {

    /** 当前桥接版内置的更新协议版本：用于识别支持新通道 / 新卡片的客户端。 */
    const val UPDATE_PROTOCOL_VERSION = 2

    /**
     * 更新源（按优先顺序）：仓库根目录 `update.json` 的多个镜像。
     * 前几条是国内实测可达的 jsDelivr 节点与 GitHub 加速代理（cdn.jsdelivr.net / raw.githubusercontent
     * 在部分网络下会被重置），最后是官方直连与 GitHub Pages 兜底。
     */
    val UPDATE_URLS: List<String> = listOf(
        "https://fastly.jsdelivr.net/gh/TARDIS-coder/Frostune@main/update.json",
        "https://gcore.jsdelivr.net/gh/TARDIS-coder/Frostune@main/update.json",
        "https://jsd.onmicrosoft.cn/gh/TARDIS-coder/Frostune@main/update.json",
        "https://gh-proxy.com/https://raw.githubusercontent.com/TARDIS-coder/Frostune/main/update.json",
        "https://ghproxy.net/https://raw.githubusercontent.com/TARDIS-coder/Frostune/main/update.json",
        "https://cdn.jsdelivr.net/gh/TARDIS-coder/Frostune@main/update.json",
        "https://raw.githubusercontent.com/TARDIS-coder/Frostune/main/update.json",
        "https://tardis-coder.github.io/Frostune/update.json",
    )

    /**
     * 新通道：仅桥接版（2.1.2）及后续版本内置这些地址。
     * 旧版 2.1.1 不认识 update-next.json，也就无法看到只对新通道发布的 2.2.0。
     */
    val NEXT_UPDATE_URLS: List<String> = UPDATE_URLS.map { it.replace("/update.json", "/update-next.json") }

    /** 桥接版同时检查新通道与旧通道：新通道失败时仍能回退到旧通道的桥接版清单。 */
    val CHECK_URLS: List<String> = NEXT_UPDATE_URLS + UPDATE_URLS

    /**
     * 清单 URL 的防缓存分桶宽度：1 小时。
     *
     * jsDelivr 等 CDN 以完整 URL（含查询参数）作为缓存键，`@main` 分支引用可能长时间返回旧清单：
     * 实测发布 2.1.2-bridge 后，fastly / gcore 节点仍返回 2.1.1 的 versionCode 33。
     * 每次请求带一个按小时轮换的参数，即可让 CDN 每小时内复用同一份缓存、跨小时取到最新清单，
     * 既避免旧清单长期滞留，也不会因为「每次请求都不同」而完全击穿缓存。
     */
    const val CACHE_BUST_BUCKET_MS: Long = 60 * 60 * 1000L

    /** 当前时间所在的防缓存分桶。 */
    fun cacheBucket(nowMs: Long = System.currentTimeMillis()): Long = nowMs / CACHE_BUST_BUCKET_MS

    /** 给单个清单 URL 追加防缓存参数（已有查询串时用 `&` 连接）。 */
    fun bust(url: String, bucket: Long): String {
        val sep = if (url.contains('?')) '&' else '?'
        return "$url${sep}_cb=$bucket"
    }

    /** 批量追加防缓存参数，保持顺序不变。 */
    fun busted(urls: List<String>, bucket: Long = cacheBucket()): List<String> =
        urls.map { bust(it, bucket) }

    /** 清单要求的最低协议版本是否已被当前客户端支持。 */
    fun isProtocolSupported(info: UpdateInfo, clientProtocol: Int = UPDATE_PROTOCOL_VERSION): Boolean =
        info.minUpdaterProtocol <= clientProtocol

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
                minUpdaterProtocol = o.optInt("minUpdaterProtocol", 1).coerceAtLeast(1),
                updateCard = o.optJSONObject("updateCard")?.let { UpdateCard.parseObject(it) },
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

    /**
     * 汇总所有源的响应：在所有能解析的清单里取 versionCode 最大的那份（相同时靠前的源优先），
     * 再和 [currentCode] 比较；一个都解析不出来 → [UpdateCheckResult.Failed]。
     *
     * 之所以不「第一个可解析的源说了算」：jsDelivr 等 CDN 会缓存旧清单，新版本刚发布时前几个源
     * 可能还返回旧 versionCode，若直接采用就会误报「已是最新」。
     */
    fun decideAll(responses: List<String?>, currentCode: Int): UpdateCheckResult {
        val best = responses.asSequence()
            .mapNotNull { parse(it ?: return@mapNotNull null) }
            .fold(null as UpdateInfo?) { acc, cur ->
                if (acc == null || cur.versionCode > acc.versionCode) cur else acc
            }
            ?: return UpdateCheckResult.Failed()
        return if (isNewer(best.versionCode, currentCode)) {
            UpdateCheckResult.Available(best)
        } else {
            UpdateCheckResult.UpToDate(current = currentCode, latest = best.versionCode)
        }
    }
}
