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
 * 纯色主题的背景色板：整个页面只使用**一个平涂底色**（gradient 里三份完全相同，不再有渐变）；
 * 背景也不绘制极光 / 光斑。aurora 只作为同一色相的单色强调色，供按钮、进度条等控件引用，
 * 不再承担背景柔光。
 *
 * 纯白 / 纯黑这类无色相种子在浅色下走中性白 / 近白，深色下走纯黑 / 深灰；
 * 有色种子则用同一个色相派生平涂底色（浅色模式为明亮平色，深色模式为深色平色）。
 */
internal fun paletteForSolid(seed: Color, dark: Boolean): GlassPalette {
    val base = rgbToHsl(seed)
    val neutral = base.s < 0.06f
    val hue = base.h
    val surface = when {
        !dark && seed.luminance() > 0.95f -> Color.White
        !dark && neutral -> hsl(220f, 0.03f, 0.965f)
        !dark -> hsl(hue, (base.s * 0.55f).coerceAtMost(0.58f), 0.90f)
        dark && seed.luminance() < 0.02f -> Color.Black
        dark && neutral -> hsl(220f, 0.04f, 0.065f)
        else -> hsl(hue, (base.s * 0.45f).coerceAtMost(0.48f), 0.10f)
    }
    val accent = when {
        !dark && neutral -> hsl(220f, 0.10f, 0.36f)
        !dark -> hsl(hue, (base.s * 0.82f).coerceAtMost(0.86f), 0.44f)
        dark && neutral -> hsl(220f, 0.08f, 0.78f)
        else -> hsl(hue, (base.s * 0.72f).coerceAtMost(0.78f), 0.68f)
    }
    return GlassPalette(
        gradient = listOf(surface, surface, surface),
        aurora = listOf(accent, accent, accent),
    )
}
