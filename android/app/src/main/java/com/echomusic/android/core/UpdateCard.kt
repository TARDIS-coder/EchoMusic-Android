package com.echomusic.android.core

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/** 更新卡片类型：普通更新沿用旧海报；重大更新使用独立卡片。 */
enum class UpdateCardKind { STANDARD, MAJOR }

/**
 * 远程可下发的独立更新卡片描述（不执行任何远程代码，只驱动应用内置的原生渲染器）。
 * 所有文本字段都由 [UpdateCard] 做长度 / 控制字符清洗。
 */
data class UpdateCardSpec(
    val schema: Int = 1,
    val kind: UpdateCardKind = UpdateCardKind.STANDARD,
    val template: String = UpdateCard.DEFAULT_TEMPLATE,
    val badge: String = "",
    val eyebrow: String = "",
    val version: String = "",
    val headline: String = "",
    val subline: String = "",
    val highlights: List<String> = emptyList(),
    val accent: List<Color> = emptyList(),
    val backgroundColors: List<Color> = emptyList(),
    val backgroundImage: String = "",
    val backgroundDim: Float = 0.35f,
    val ornament: String = UpdateCard.DEFAULT_ORNAMENT,
    val animation: String = UpdateCard.DEFAULT_ANIMATION,
    val cardUrl: String = "",
) {
    val isMajor: Boolean get() = kind == UpdateCardKind.MAJOR
}

/**
 * 更新卡片协议 v1：解析、字段白名单与兜底规则。
 * - 未知 kind / schema 高于当前支持版本 / 坏 JSON → null（调用方回退旧卡片）；
 * - 未知 template / ornament / animation 会收敛到内置默认值；
 * - 远程 JSON 不允许再携带 cardUrl，杜绝递归请求。
 */
object UpdateCard {
    const val SCHEMA_VERSION = 1
    const val DEFAULT_TEMPLATE = "milestone-aurora"
    const val DEFAULT_ORNAMENT = "aurora-rings"
    const val DEFAULT_ANIMATION = "reveal-up"
    const val MAX_CARD_URL_LENGTH = 512

    val TEMPLATES = setOf("milestone-aurora", "milestone-frost", "milestone-ember")
    val ORNAMENTS = setOf("aurora-rings", "orbit", "snow", "constellation")
    val ANIMATIONS = setOf("reveal-up", "zoom", "fade")

    fun parse(raw: String, fallback: UpdateCardSpec? = null, allowCardUrl: Boolean = true): UpdateCardSpec? {
        if (raw.isBlank() || raw.length > 64 * 1024) return null
        return try {
            parseObject(JSONObject(raw), fallback, allowCardUrl)
        } catch (e: Exception) {
            null
        }
    }

    /** 解析清单里的内联 updateCard 对象。 */
    fun parseObject(
        o: JSONObject,
        fallback: UpdateCardSpec? = null,
        allowCardUrl: Boolean = true,
    ): UpdateCardSpec? {
        val schema = o.optInt("schema", fallback?.schema ?: SCHEMA_VERSION)
        if (schema <= 0 || schema > SCHEMA_VERSION) return null
        val rawKind = o.optString("kind", "").trim().lowercase()
        val kind = when (rawKind) {
            "major" -> UpdateCardKind.MAJOR
            "standard" -> UpdateCardKind.STANDARD
            "" -> fallback?.kind ?: UpdateCardKind.STANDARD
            else -> return null
        }
        if (kind == UpdateCardKind.STANDARD) {
            return UpdateCardSpec(schema = schema, kind = UpdateCardKind.STANDARD)
        }

        val rawTemplate = o.optString("template", "").trim()
        val template = when {
            rawTemplate in TEMPLATES -> rawTemplate
            fallback != null && fallback.template in TEMPLATES -> fallback.template
            else -> DEFAULT_TEMPLATE
        }
        val rawOrnament = o.optString("ornament", "").trim()
        val ornament = when {
            rawOrnament in ORNAMENTS -> rawOrnament
            fallback != null && fallback.ornament in ORNAMENTS -> fallback.ornament
            else -> DEFAULT_ORNAMENT
        }
        val rawAnimation = o.optString("animation", "").trim()
        val animation = when {
            rawAnimation in ANIMATIONS -> rawAnimation
            fallback != null && fallback.animation in ANIMATIONS -> fallback.animation
            else -> DEFAULT_ANIMATION
        }

        val bg = o.optJSONObject("background")
        val bgColors = when {
            bg?.has("colors") == true -> parseColors(bg.opt("colors")) ?: fallback?.backgroundColors ?: emptyList()
            else -> fallback?.backgroundColors ?: emptyList()
        }
        val bgImage = when {
            bg?.has("image") == true -> safeHttps(bg.optString("image", "")) ?: fallback?.backgroundImage.orEmpty()
            else -> fallback?.backgroundImage.orEmpty()
        }
        val bgDim = when {
            bg?.has("dim") == true -> bg.optDouble("dim", (fallback?.backgroundDim ?: 0.35f).toDouble()).toFloat().coerceIn(0f, 1f)
            else -> fallback?.backgroundDim ?: 0.35f
        }

        val highlights = when {
            o.has("highlights") -> parseHighlights(o.optJSONArray("highlights"))
            else -> fallback?.highlights ?: emptyList()
        }
        val accents = when {
            o.has("accent") -> parseColors(o.opt("accent")) ?: fallback?.accent ?: emptyList()
            else -> fallback?.accent ?: emptyList()
        }

        return UpdateCardSpec(
            schema = schema,
            kind = kind,
            template = template,
            badge = text(o, "badge", fallback?.badge ?: "重大版本", 24),
            eyebrow = text(o, "eyebrow", fallback?.eyebrow ?: "FROSTUNE MAJOR UPDATE", 48),
            version = text(o, "version", fallback?.version ?: "", 24),
            headline = text(o, "headline", fallback?.headline ?: "", 64),
            subline = text(o, "subline", fallback?.subline ?: "", 160),
            highlights = highlights,
            accent = accents,
            backgroundColors = bgColors,
            backgroundImage = bgImage,
            backgroundDim = bgDim,
            ornament = ornament,
            animation = animation,
            cardUrl = if (allowCardUrl && fallback == null) safeHttps(o.optString("cardUrl", "")) ?: "" else "",
        )
    }

    private fun text(o: JSONObject, key: String, fallback: String, max: Int): String {
        if (!o.has(key)) return sanitize(fallback, max)
        return sanitize(o.optString(key, ""), max)
    }

    private fun sanitize(raw: String, max: Int): String =
        raw.filterNot { it.isISOControl() }.trim().take(max)

    private fun parseHighlights(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length())
            .mapNotNull { i -> sanitize(arr.optString(i, ""), 90).takeIf { it.isNotEmpty() } }
            .take(6)
    }

    private fun parseColors(raw: Any?): List<Color>? {
        val arr = raw as? JSONArray ?: return null
        if (arr.length() == 0) return emptyList()
        return (0 until arr.length())
            .mapNotNull { i -> parseHexColor(arr.optString(i, "")) }
            .take(4)
            .ifEmpty { null }
    }

    /** 只接受 https:// 且长度有限的地址，避免远程卡片引用不安全的资源。 */
    private fun safeHttps(raw: String): String? {
        val url = raw.trim()
        return url.takeIf { it.length in 1..MAX_CARD_URL_LENGTH && it.startsWith("https://", ignoreCase = true) }
    }
}

/** 解析 #RRGGBB / #AARRGGBB；非法颜色返回 null。 */
fun parseHexColor(raw: String): Color? {
    val body = raw.trim().removePrefix("#")
    if (body.length != 6 && body.length != 8) return null
    if (!body.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    val argb = (if (body.length == 6) "FF$body" else body).toLongOrNull(16) ?: return null
    return Color(
        alpha = ((argb shr 24) and 0xFF) / 255f,
        red = ((argb shr 16) and 0xFF) / 255f,
        green = ((argb shr 8) and 0xFF) / 255f,
        blue = (argb and 0xFF) / 255f,
    )
}
