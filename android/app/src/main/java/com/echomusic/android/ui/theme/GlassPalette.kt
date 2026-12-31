package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs

/** 由主题色派生的背景色板：三段线性渐变 + 三个柔光斑颜色。 */
data class GlassPalette(
    val gradient: List<Color>,
    val aurora: List<Color>,
)

/** 极简 HSL（h: 0..360，s/l: 0..1），只为从主题色派生背景，纯函数可单测。 */
internal data class Hsl(val h: Float, val s: Float, val l: Float)

internal fun rgbToHsl(color: Color): Hsl {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    val d = max - min
    if (d <= 0.0001f) return Hsl(0f, 0f, l)
    val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
    val h = when (max) {
        r -> ((g - b) / d + if (g < b) 6f else 0f)
        g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } * 60f
    return Hsl(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

internal fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

/**
 * 按主题色种子派生背景色板：把种子色相做三段偏移（-26° / +14° / +58°），
 * 浅色下取高亮度低饱和做渐变、中亮度做柔光斑；深色下压低亮度，保持与深色玻璃的对比。
 */
internal fun paletteForSeed(seed: Color, dark: Boolean): GlassPalette {
    val base = rgbToHsl(seed)
    val hues = listOf(base.h - 26f, base.h + 14f, base.h + 58f)
    return if (dark) {
        GlassPalette(
            gradient = hues.map { hsl(it, (base.s * 0.72f).coerceAtMost(0.46f), 0.118f) },
            aurora = hues.map { hsl(it, (base.s * 0.78f).coerceAtMost(0.68f), 0.43f) },
        )
    } else {
        GlassPalette(
            gradient = hues.map { hsl(it, (base.s * 0.82f).coerceAtMost(0.68f), 0.925f) },
            aurora = hues.map { hsl(it, (base.s * 0.96f).coerceAtMost(0.92f), 0.73f) },
        )
    }
}

/**
 * 纯色主题的背景色板：只使用种子色的同一个色相，不再做多色相偏移。
 * 纯白 / 纯黑这类无色相种子走轻微偏冷的灰白（深色下为灰黑暗调），
 * 让「纯色主题」也有层次，同时把颜色表现留给玻璃 tint / 高光 / 交互。
 */
internal fun paletteForSolid(seed: Color, dark: Boolean): GlassPalette {
    val base = rgbToHsl(seed)
    val neutral = base.s < 0.06f || seed.luminance() < 0.02f
    val hue = if (neutral) 220f else base.h
    val sat = if (neutral) 0.10f else base.s.coerceIn(0f, 1f)
    return if (dark) {
        GlassPalette(
            gradient = listOf(
                hsl(hue, sat * 0.18f, 0.075f),
                hsl(hue, sat * 0.28f, 0.110f),
                hsl(hue, sat * 0.22f, 0.135f),
            ),
            aurora = listOf(
                hsl(hue, sat * 0.40f, 0.30f),
                hsl(hue, sat * 0.50f, 0.40f),
                hsl(hue, sat * 0.32f, 0.26f),
            ),
        )
    } else {
        GlassPalette(
            gradient = listOf(
                hsl(hue, sat * 0.12f, 0.985f),
                hsl(hue, sat * 0.20f, 0.945f),
                hsl(hue, sat * 0.14f, 0.965f),
            ),
            aurora = listOf(
                hsl(hue, sat * 0.58f, 0.84f),
                hsl(hue, sat * 0.72f, 0.76f),
                hsl(hue, sat * 0.45f, 0.88f),
            ),
        )
    }
}
