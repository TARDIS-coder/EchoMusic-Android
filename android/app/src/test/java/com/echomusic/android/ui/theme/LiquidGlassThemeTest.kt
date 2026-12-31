package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassThemeTest {
    private val seeds = listOf(
        Color(0xFF6D7DFF), Color(0xFFC06A2E), Color(0xFFB23A2F), Color(0xFFC2587E),
        Color(0xFF3F7D53), Color(0xFF3F5F9E), Color(0xFF7A4E9E), Color(0xFF5A6472),
    )

    @Test
    fun everyThemeSeedGetsItsOwnLiquidTokens() {
        val themes = seeds.map { LiquidGlassThemes.from(it, dark = false) }
        assertEquals(seeds.size, themes.map { it.tint }.toSet().size)
        assertEquals(seeds.size, themes.map { it.rim }.toSet().size)
        assertEquals(seeds.size, themes.map { it.glow }.toSet().size)
        for (theme in themes) {
            assertEquals(1f, theme.tint.alpha, 0.001f)
            assertEquals(1f, theme.rim.alpha, 0.001f)
            assertEquals(1f, theme.glow.alpha, 0.001f)
            assertEquals(1f, theme.highlight.alpha, 0.001f)
        }
    }

    @Test
    fun darkTintIsDarkerThanLightTintForSameSeed() {
        for (seed in seeds) {
            val light = LiquidGlassThemes.from(seed, dark = false)
            val dark = LiquidGlassThemes.from(seed, dark = true)
            assertTrue("${seed} 深色 tint 应更暗", dark.tint.luminance() < light.tint.luminance())
            assertNotEquals(light.rim, dark.rim)
            assertNotEquals(light.glow, dark.glow)
        }
    }

    @Test
    fun neutralThemesGetMoreSaturationHelpThanVividOnes() {
        val neutral = LiquidGlassThemes.from(Color(0xFF808080), dark = false)
        val slate = LiquidGlassThemes.from(Color(0xFF5A6472), dark = false)
        val vivid = LiquidGlassThemes.from(Color(0xFFE53935), dark = false)
        assertTrue(neutral.saturationBoost > slate.saturationBoost)
        assertTrue(slate.saturationBoost > vivid.saturationBoost)
        assertTrue(vivid.dispersionBoost > neutral.dispersionBoost)
    }

    @Test
    fun winterThemeUsesFrostedIceTokens() {
        val winter = LiquidGlassThemes.from(WinterTheme.Primary, dark = false, winter = true)
        val normal = LiquidGlassThemes.from(WinterTheme.Primary, dark = false)
        assertTrue(winter.winter)
        assertTrue(winter.tint.luminance() >= normal.tint.luminance())
        assertTrue(winter.glow != normal.glow)
        assertTrue(winter.dispersionBoost <= normal.dispersionBoost)
    }

    @Test
    fun allDerivedNumbersStayInsideSafeRanges() {
        val extremeSeeds = seeds + listOf(Color.Black, Color.White, Color(0xFF00FF00), Color(0xFFFF00FF))
        for (seed in extremeSeeds) {
            for (dark in listOf(false, true)) {
                for (winter in listOf(false, true)) {
                    val theme = LiquidGlassThemes.from(seed, dark, winter)
                    assertTrue(theme.saturationBoost in 0f..0.36f)
                    assertTrue(theme.refractionScale in 0.88f..1.10f)
                    assertTrue(theme.dispersionBoost in 0f..1.20f)
                    assertTrue(theme.rimStrength in 0.90f..1.10f)
                    assertTrue(theme.sheenAlpha in 0f..0.12f)
                }
            }
        }
    }

    @Test
    fun specConsumesThemeTintRimGlowAndAdaptiveStrengths() {
        val theme = LiquidGlassThemes.from(Color(0xFFC06A2E), dark = false)
        val base = echoUltraGlassSpec(strong = true, light = false, dark = false)
        val themed = echoUltraGlassSpec(strong = true, light = false, dark = false, theme = theme)
        assertEquals(theme.tint, themed.tint)
        assertEquals(theme.rim, themed.rimColor)
        assertEquals(theme.glow, themed.glowColor)
        assertEquals(theme.highlight, themed.highlightColor)
        assertEquals(base.saturation + theme.saturationBoost, themed.saturation, 0.0001f)
        assertEquals(base.refractionDp * theme.refractionScale, themed.refractionDp, 0.0001f)
        assertEquals(base.dispersion + theme.dispersionBoost, themed.dispersion, 0.0001f)
        assertEquals(base.rim * theme.rimStrength, themed.rim, 0.0001f)
    }

    @Test
    fun themedSpecRemainsTieredAndSafe() {
        for (seed in seeds) {
            for (dark in listOf(false, true)) {
                val theme = LiquidGlassThemes.from(seed, dark)
                val chip = echoUltraGlassSpec(strong = false, light = true, dark = dark, theme = theme)
                val card = echoUltraGlassSpec(strong = false, light = false, dark = dark, theme = theme)
                val strong = echoUltraGlassSpec(strong = true, light = false, dark = dark, theme = theme)
                assertTrue(chip.tintAlpha < card.tintAlpha && card.tintAlpha < strong.tintAlpha)
                assertTrue(chip.saturation < card.saturation && card.saturation < strong.saturation)
                assertTrue(chip.refractionDp < card.refractionDp && card.refractionDp < strong.refractionDp)
                assertTrue(chip.dispersion < card.dispersion && card.dispersion < strong.dispersion)
                for (spec in listOf(chip, card, strong)) {
                    assertTrue(spec.tintAlpha in 0f..1f)
                    assertTrue(spec.rim in 0f..1f)
                    assertTrue(spec.refractionDp.isFinite() && spec.refractionDp >= 0f)
                    assertTrue(spec.saturation >= 1f && spec.saturation.isFinite())
                }
            }
        }
    }

    @Test
    fun shaderDeclaresAndUsesThemeHighlightUniforms() {
        assertTrue(ECHO_ULTRA_GLASS_SHADER.contains("uniform float3 uRimColor;"))
        assertTrue(ECHO_ULTRA_GLASS_SHADER.contains("uniform float3 uGlowColor;"))
        assertTrue(ECHO_ULTRA_GLASS_SHADER.contains("uRimColor*coverage"))
        assertTrue(ECHO_ULTRA_GLASS_SHADER.contains("uGlowColor*uGlow.z"))
    }
}
