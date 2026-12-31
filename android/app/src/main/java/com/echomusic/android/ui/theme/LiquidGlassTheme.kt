package com.echomusic.android.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * 液态玻璃的主题化材质令牌（非磨砂玻璃；只影响 AppStyle.LIQUID）。
 *
 * 以前所有主题色在液态玻璃里都只改变背景渐变，玻璃面仍是纯白 tint + 白色高光，
 * 换成暖色 / 森绿 / 石墨后玻璃与背景像两套材质。这里由同一个种子色派生：
 * - [tint]：玻璃面薄染的颜色（浅色近白带主题色，深色偏深并保留主题色冷暖）；
 * - [rim] / [glow] / [highlight]：轮廓高光、边缘辉光、按压高光的主题色；
 * - [saturationBoost] / [refractionScale] / [dispersionBoost]：低饱和主题自动补饱和度与色散，
 *   高饱和主题略微收敛，让所有主题色在液态玻璃下保持一致的「通透但有存在感」；
 * - [rimStrength] / [sheenAlpha]：亮边强度与表面的主题色光泽强度。
 *
 * 所有换算都是纯函数（见 [LiquidGlassThemes.from]），便于单测固定在安全区间。
 */
data class LiquidGlassTheme(
    val seed: Color,
    val dark: Boolean,
    val winter: Boolean,
    val tint: Color,
    val rim: Color,
    val glow: Color,
    val highlight: Color,
    val saturationBoost: Float,
    val refractionScale: Float,
    val dispersionBoost: Float,
    val rimStrength: Float,
    val sheenAlpha: Float,
)

object LiquidGlassThemes {
    /** 与新的默认主题色 ThemeColor.PURE_WHITE 一致，作为没有 CompositionLocal 时的安全默认值。 */
    const val DEFAULT_SEED_ARGB: Long = 0xFFFFFFFF

    val Default: LiquidGlassTheme = from(Color(DEFAULT_SEED_ARGB), dark = false)

    /**
     * 由主题色种子派生液态玻璃令牌。
     * [winter] 为 true 时在冰蓝种子的基础上再偏雪白一点，保持冬日主题的霜感。
     */
    fun from(seed: Color, dark: Boolean, winter: Boolean = false): LiquidGlassTheme {
        val hsl = rgbToHsl(seed)
        val sat = hsl.s.coerceIn(0f, 1f)
        val lum = hsl.l.coerceIn(0f, 1f)

        var tint = if (dark) {
            lerp(Color(0xFF0B1020), seed, 0.10f + 0.10f * sat)
        } else {
            lerp(Color.White, seed, 0.055f + 0.05f * sat)
        }
        var rim = if (dark) {
            lerp(Color.White, seed, 0.32f + 0.16f * sat)
        } else {
            lerp(Color.White, seed, 0.18f + 0.14f * sat)
        }
        var glow = if (dark) {
            lerp(seed, Color.White, 0.22f)
        } else {
            lerp(seed, Color.White, 0.12f)
        }
        var highlight = if (dark) {
            lerp(Color.White, seed, 0.16f + 0.10f * sat)
        } else {
            lerp(Color.White, seed, 0.06f + 0.05f * sat)
        }

        var saturationBoost = 0.06f + (1f - sat) * 0.26f
        var refractionScale = 0.94f + sat * 0.12f
        var dispersionBoost = 0.20f + sat * 0.80f
        var rimStrength = 0.96f + sat * 0.08f
        var sheenAlpha = 0.045f + sat * 0.035f + (if (dark) 0.01f else 0f)

        if (winter) {
            tint = lerp(tint, Color.White, 0.35f)
            rim = lerp(rim, Color(0xFFEAF6FF), 0.55f)
            glow = lerp(glow, Color(0xFF9AD7FF), 0.35f)
            highlight = lerp(highlight, Color.White, 0.20f)
            saturationBoost *= 0.85f
            dispersionBoost *= 0.80f
            rimStrength = (rimStrength + 0.04f).coerceAtMost(1.08f)
            sheenAlpha += 0.01f
        }
        sheenAlpha += lum * 0.01f

        return LiquidGlassTheme(
            seed = seed,
            dark = dark,
            winter = winter,
            tint = tint,
            rim = rim,
            glow = glow,
            highlight = highlight,
            saturationBoost = saturationBoost.coerceIn(0f, 0.36f),
            refractionScale = refractionScale.coerceIn(0.88f, 1.10f),
            dispersionBoost = dispersionBoost.coerceIn(0f, 1.20f),
            rimStrength = rimStrength.coerceIn(0.90f, 1.10f),
            sheenAlpha = sheenAlpha.coerceIn(0f, 0.12f),
        )
    }
}

/** 当前生效的液态玻璃主题令牌，由 EchoTheme 统一提供。 */
val LocalLiquidGlassTheme = staticCompositionLocalOf { LiquidGlassThemes.Default }
