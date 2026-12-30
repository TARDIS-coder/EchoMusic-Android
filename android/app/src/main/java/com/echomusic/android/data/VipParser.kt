package com.echomusic.android.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * 会员状态（[VipParser] 的输出）。
 *
 * @property isVip 是否判定为已开通会员（判定条件见 [VipParser] 的类注释）。
 * @property label 人类可读的会员名（如「概念版 SVIP」「概念版 TVIP」「酷狗 VIP」），仅用于展示 / 调试。
 * @property isPaid 数据里是否明确标记为付费会员（`is_paid_vip=1`；试用 / 赠送为 false）。
 * @property expireAtMs 到期时间（毫秒时间戳；取不到或解析失败为 0）。
 * @property resolved 响应里是否至少识别出一个会员信息块（哪怕结论是非会员）。
 *   false 表示这坨数据里根本没有可用的会员字段，调用方可以据此换一个接口再试。
 */
data class VipStatus(
    val isVip: Boolean = false,
    val label: String = "",
    val isPaid: Boolean = false,
    val expireAtMs: Long = 0L,
    val resolved: Boolean = false,
)

/**
 * 酷狗（概念版）会员状态解析：纯函数、无 Android 依赖，JVM 单测可直接跑。
 *
 * 概念版用户的「主站会员」字段在扫码登录 / `/v3/get_my_info` 里经常是 0 或缺失，
 * 所以这里同时消化会员查询接口（`/v1/get_union_vip`、`/v2/batch_union_vipinfo`）的多种响应形态：
 *
 * - `data.busi_vip` 是对象、数组，或 v2 批量接口实测的 `{ userid: [ {产品...} ] }` map；
 * - `data.busi_vip_list[]`（网关 v1 的数组形态）；
 * - `data.main_vip`（对象 / 数组 / `{ userid: {...} }` map）/ `data.main_vip_list[]` / `data.vipinfo` / `data.vip_info`；
 * - `data` 本身直接就是会员对象、数组（每条带 `busi_vip_list` 等），或按 userid 作 key 的 map；
 * - 布尔、数字、字符串（`true` / `1` / `"1"` / `"true"`）形态的 `is_vip` / `vip_type` / `user_type` 都认。
 *
 * **判定为 VIP 的条件（任一满足）**：
 * 1. 概念版业务会员 `busi_vip*`（`busi_type` 为空或 `concept`；`product_type` 为 `svip` / `tvip` / `wvip` 或为空）：
 *    `is_vip` 为真，或 `is_paid_vip` 为真；
 * 2. 主站会员 `main_vip*` / `vipinfo` / `vip_info`（或直接挂在 `data` 上的会员字段）：
 *    `is_vip` 为真，或 `vip_type > 0`，或 `vip_type_new > 0`，
 *    或 `user_type` ∈ {13, 21, 149, 64, 5}（0 = 非会员；13 = 普通(豪华)VIP；21 = 豪华/超级VIP；149 = 双卡超级；64/5 = 边缘编码）。
 *
 * 多块结果同时存在时取「最好的」：已开通 > 未开通；概念版主会员 svip > 随心畅听 wvip > 附赠副会员 tvip > 主站会员；
 * 同档再优先付费会员。
 */
object VipParser {
    /** 主站会员身份码：出现在 `user_type` 里即视为会员（0 = 非会员）。 */
    private val MAIN_VIP_USER_TYPES = setOf(5, 13, 21, 64, 149)

    /** 概念版业务会员的产品线。 */
    private val BUSI_PRODUCTS = setOf("svip", "tvip", "wvip")

    private val TIME_KEYS = listOf(
        "paid_vip_expire_time", "vip_end_time", "vip_y_endtime", "su_vip_end_time",
        "su_vip_y_endtime", "m_y_endtime", "vip_clearday", "expire_time", "end_time",
    )

    private val TIME_PATTERNS = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "yyyy/MM/dd HH:mm:ss")

    /** 酷狗服务端时间按北京时间（UTC+8）解释，保证解析结果与设备时区无关。 */
    private val CHINA_TZ: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")

    /** 解析 JSON 字符串；空串 / 坏数据 / 非 JSON 一律返回未开通（不抛异常）。 */
    fun parse(raw: String?): VipStatus {
        if (raw.isNullOrBlank()) return VipStatus(false)
        return try {
            parse(JSONObject(raw))
        } catch (e: Exception) {
            VipStatus(false)
        }
    }

    /** 解析任意酷狗会员相关 JSON（整包响应或 data 本体均可）；找不到任何会员字段时 `resolved=false`。 */
    fun parse(json: JSONObject?): VipStatus {
        if (json == null) return VipStatus(false)
        val collector = Collector()
        collect(json, collector, depth = 0)
        return collector.result()
    }

    // ---------- 遍历 ----------

    private fun collect(node: Any?, out: Collector, depth: Int) {
        if (node == null || depth > 8) return
        when (node) {
            is JSONObject -> {
                if (looksLikeBlock(node)) blockOf(node)?.let { out.offer(it) }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = node.opt(key)
                    when (key) {
                        "busi_vip" -> addBusi(value, out)
                        "busi_vip_list" -> addBusi(value, out)
                        "main_vip" -> addMain(value, out)
                        "main_vip_list" -> addMain(value, out)
                        "vipinfo", "vip_info" -> addInferred(value, out)
                        else -> collect(value, out, depth + 1)
                    }
                }
            }
            is JSONArray -> for (i in 0 until node.length()) collect(node.opt(i), out, depth + 1)
        }
    }

    private fun looksLikeBlock(o: JSONObject): Boolean =
        o.has("is_vip") || o.has("vip_type") || o.has("vip_type_new") || o.has("user_type") ||
            o.has("is_paid_vip") || o.has("product_type") || o.has("busi_type")

    private fun addBusi(value: Any?, out: Collector) {
        when (value) {
            is JSONObject -> {
                if (looksLikeBlock(value)) {
                    busiBlock(value)?.let { out.offer(it) }
                } else {
                    // v2 批量形态（probe25 实测）：busi_vip 是 { userid: [ {产品...} ] } 的 map
                    eachValueObject(value) { obj ->
                        when (obj) {
                            is JSONArray -> for (i in 0 until obj.length()) {
                                obj.optJSONObject(i)?.let { o -> busiBlock(o)?.let { out.offer(it) } }
                            }
                            is JSONObject -> busiBlock(obj)?.let { out.offer(it) }
                        }
                    }
                }
            }
            is JSONArray -> for (i in 0 until value.length()) {
                value.optJSONObject(i)?.let { o -> busiBlock(o)?.let { out.offer(it) } }
            }
        }
    }

    private fun addMain(value: Any?, out: Collector) {
        when (value) {
            is JSONObject -> {
                if (looksLikeBlock(value)) {
                    mainBlock(value)?.let { out.offer(it) }
                } else {
                    eachValueObject(value) { obj ->
                        when (obj) {
                            is JSONArray -> for (i in 0 until obj.length()) {
                                obj.optJSONObject(i)?.let { o -> mainBlock(o)?.let { out.offer(it) } }
                            }
                            is JSONObject -> mainBlock(obj)?.let { out.offer(it) }
                        }
                    }
                }
            }
            is JSONArray -> for (i in 0 until value.length()) {
                value.optJSONObject(i)?.let { o -> mainBlock(o)?.let { out.offer(it) } }
            }
        }
    }

    private inline fun eachValueObject(o: JSONObject, block: (Any?) -> Unit) {
        val keys = o.keys()
        while (keys.hasNext()) block(o.opt(keys.next()))
    }

    private fun addInferred(value: Any?, out: Collector) {
        when (value) {
            is JSONObject -> {
                blockOf(value)?.let { out.offer(it) }
                // vipinfo 里偶尔还嵌着 busi_vip / main_vip
                if (value.has("busi_vip") || value.has("main_vip")) collect(value, out, depth = 0)
            }
            is JSONArray -> for (i in 0 until value.length()) {
                value.optJSONObject(i)?.let { o -> blockOf(o)?.let { out.offer(it) } }
            }
        }
    }

    private fun blockOf(o: JSONObject): Candidate? {
        val busiType = o.optString("busi_type").trim().lowercase(Locale.ROOT)
        val productType = o.optString("product_type").trim().lowercase(Locale.ROOT)
        val isBusi = busiType == "concept" || productType in BUSI_PRODUCTS
        return if (isBusi) busiBlock(o) else mainBlock(o)
    }

    // ---------- 两类会员块 ----------

    /** 概念版业务会员块；空对象（接口的占位 `{}`）返回 null。 */
    private fun busiBlock(o: JSONObject): Candidate? {
        if (o.length() == 0) return null
        val busiType = o.optString("busi_type").trim().lowercase(Locale.ROOT)
        val productType = o.optString("product_type").trim().lowercase(Locale.ROOT)
        // 只要概念版业务的会员；其它业务线（busi_type 非 concept）或未知产品线不参与判定
        val accepted = (busiType.isEmpty() || busiType == "concept") &&
            (productType.isEmpty() || productType in BUSI_PRODUCTS)
        val isPaid = truthy(o.opt("is_paid_vip"))
        val isVip = accepted && (truthy(o.opt("is_vip")) || isPaid)
        return Candidate(
            isVip = isVip,
            isPaid = isVip && isPaid,
            label = when {
                !accepted -> ""
                productType == "svip" || productType.isEmpty() -> "概念版 SVIP"
                productType == "tvip" -> "概念版 TVIP"
                else -> "随心畅听包"
            },
            rank = when (productType) {
                "svip", "" -> 5
                "wvip" -> 4
                else -> 3 // tvip
            },
            expireAtMs = firstTime(o),
        )
    }

    /** 主站会员块；空对象（接口的占位 `{}`）返回 null。 */
    private fun mainBlock(o: JSONObject): Candidate? {
        if (o.length() == 0) return null
        val vipType = maxOf(intOf(o.opt("vip_type")), intOf(o.opt("vip_type_new")))
        val userType = intOf(o.opt("user_type"))
        val isVip = truthy(o.opt("is_vip")) || vipType > 0 || userType in MAIN_VIP_USER_TYPES
        return Candidate(
            isVip = isVip,
            isPaid = isVip && truthy(o.opt("is_paid_vip")),
            label = if (isVip) "酷狗 VIP" else "",
            rank = 2,
            expireAtMs = firstTime(o),
        )
    }

    // ---------- 取值工具 ----------

    /** 布尔 / 数字 / 字符串形式的开关：true、1、非零数字、"1"、"true" 都算真。 */
    private fun truthy(value: Any?): Boolean = when (value) {
        null, JSONObject.NULL -> false
        is Boolean -> value
        is Number -> value.toDouble() != 0.0
        is String -> {
            val s = value.trim().lowercase(Locale.ROOT)
            s == "true" || s == "yes" || (s.toDoubleOrNull()?.let { it != 0.0 } ?: false)
        }
        else -> false
    }

    private fun intOf(value: Any?): Int = when (value) {
        null, JSONObject.NULL -> 0
        is Number -> value.toInt()
        is Boolean -> if (value) 1 else 0
        is String -> value.trim().toIntOrNull() ?: value.trim().toDoubleOrNull()?.toInt() ?: 0
        else -> 0
    }

    private fun firstTime(o: JSONObject): Long {
        for (k in TIME_KEYS) {
            val t = parseTimeMs(o.opt(k))
            if (t > 0L) return t
        }
        return 0L
    }

    /** 到期时间：支持秒 / 毫秒时间戳与「yyyy-MM-dd HH:mm:ss」字符串（按北京时间解析）；失败为 0。 */
    private fun parseTimeMs(value: Any?): Long {
        val raw = when (value) {
            null, JSONObject.NULL -> return 0L
            is Number -> return normalizeEpoch(value.toLong())
            is String -> value.trim()
            else -> return 0L
        }
        if (raw.isEmpty() || raw == "0" || raw == "null") return 0L
        raw.toLongOrNull()?.let { return normalizeEpoch(it) }
        for (pattern in TIME_PATTERNS) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = CHINA_TZ
                    isLenient = false
                }
                val date = fmt.parse(raw) ?: continue
                return date.time
            } catch (e: Exception) {
                // 尝试下一种格式
            }
        }
        return 0L
    }

    private fun normalizeEpoch(n: Long): Long = when {
        n <= 0L -> 0L
        n > 1_000_000_000_000L -> n
        else -> n * 1000L
    }

    // ---------- 结果选择 ----------

    private data class Candidate(
        val isVip: Boolean,
        val isPaid: Boolean,
        val label: String,
        val rank: Int,
        val expireAtMs: Long,
    )

    private class Collector {
        private var best: Candidate? = null

        fun offer(c: Candidate) {
            val cur = best
            if (cur == null || better(c, cur)) best = c
        }

        private fun better(a: Candidate, b: Candidate): Boolean {
            if (a.isVip != b.isVip) return a.isVip
            if (!a.isVip) return false
            if (a.rank != b.rank) return a.rank > b.rank
            if (a.isPaid != b.isPaid) return a.isPaid
            return a.expireAtMs > b.expireAtMs
        }

        fun result(): VipStatus {
            val b = best ?: return VipStatus(false)
            return VipStatus(
                isVip = b.isVip,
                label = b.label,
                isPaid = b.isPaid,
                expireAtMs = b.expireAtMs,
                resolved = true,
            )
        }
    }
}
