package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPaletteTest {

    @Test
    fun hslProducesPrimaryAndNeutralColors() {
        assertEquals(Color.Red, hsl(0f, 1f, 0.5f))
        assertEquals(Color.Green, hsl(120f, 1f, 0.5f))
        assertEquals(Color.Blue, hsl(240f, 1f, 0.5f))
        assertEquals(Color.White, hsl(0f, 0f, 1f))
        assertEquals(Color.Black, hsl(0f, 0f, 0f))
    }

    @Test
    fun hslWrapsHueOutsideRange() {
        assertEquals(Color.Red, hsl(360f, 1f, 0.5f))
        assertEquals(Color.Red, hsl(-360f, 1f, 0.5f))
        assertEquals(hsl(120f, 1f, 0.5f), hsl(480f, 1f, 0.5f))
    }

    @Test
    fun rgbToHslReadsHueSaturationLightness() {
        val red = rgbToHsl(Color.Red)
        assertEquals(0f, red.h, 0.01f)
        assertEquals(1f, red.s, 0.01f)
        assertEquals(0.5f, red.l, 0.01f)
        val grey = rgbToHsl(Color(0xFF808080))
        assertEquals(0f, grey.s, 0.01f)
        assertEquals(0.502f, grey.l, 0.01f)
        val blue = rgbToHsl(Color.Blue)
        assertEquals(240f, blue.h, 0.01f)
    }

    @Test
    fun lightPaletteIsPaleAndHasThreeDistinctStops() {
        val palette = paletteForSeed(Color(0xFFC06A2E), dark = false)
        assertEquals(3, palette.gradient.size)
        assertEquals(3, palette.aurora.size)
        for (c in palette.gradient) {
            assertTrue("渐变应很浅: ${c.red},${c.green},${c.blue}", minOf(c.red, c.green, c.blue) > 0.78f)
        }
        for (c in palette.aurora) {
            assertTrue("柔光斑应中亮: ${c.red},${c.green},${c.blue}", minOf(c.red, c.green, c.blue) in 0.4f..0.92f)
        }
        assertNotEquals(palette.gradient[0], palette.gradient[1])
        assertNotEquals(palette.gradient[1], palette.gradient[2])
    }

    @Test
    fun darkPaletteIsDeepWithVisibleAurora() {
        val palette = paletteForSeed(Color(0xFF3F5F9E), dark = true)
        for (c in palette.gradient) {
            assertTrue("深色渐变应很暗", maxOf(c.red, c.green, c.blue) < 0.25f)
        }
        for (c in palette.aurora) {
            assertTrue("深色极光应可见但不刺眼", maxOf(c.red, c.green, c.blue) in 0.25f..0.75f)
        }
    }

    @Test
    fun differentSeedsGiveDifferentPalettes() {
        val orange = paletteForSeed(Color(0xFFC06A2E), dark = false)
        val indigo = paletteForSeed(Color(0xFF3F5F9E), dark = false)
        assertNotEquals(orange.gradient, indigo.gradient)
        assertNotEquals(orange.aurora, indigo.aurora)
    }

    @Test
    fun everyChannelStaysInRangeForAllThemeSeeds() {
        val seeds = listOf(
            0xFF6D7DFF, 0xFFC06A2E, 0xFFB23A2F, 0xFFC2587E,
            0xFF3F7D53, 0xFF3F5F9E, 0xFF7A4E9E, 0xFF5A6472,
            0xFF00FF00, 0xFFFFFFFF, 0xFF000000,
        ).map { Color(it) }
        for (seed in seeds) {
            for (dark in listOf(false, true)) {
                val p = paletteForSeed(seed, dark)
                for (c in p.gradient + p.aurora) {
                    assertTrue(c.red in 0f..1f && c.green in 0f..1f && c.blue in 0f..1f)
                    assertEquals(1f, c.alpha, 0.001f)
                }
            }
        }
    }

    @Test
    fun frostThemeUsesEnhancedAuroraPalette() {
        assertEquals(GlassTokens.Light, GlassTokens.forTheme(null, dark = false))
        assertEquals(GlassTokens.Dark, GlassTokens.forTheme(null, dark = true))
        // 2.2.0：极光仍是固定粉蓝紫，但渐变与柔光加深、加饱和，让液态玻璃的折射 / 色散更明显
        assertEquals(listOf(Color(0xFFC9DCFF), Color(0xFFE8CEFF), Color(0xFFC4EBFF)), GlassTokens.Light.gradient)
        assertEquals(listOf(Color(0xFF5CA8FF), Color(0xFFB185FF), Color(0xFFFFA3CE)), GlassTokens.Light.aurora)
        assertEquals(listOf(Color(0xFF141A2D), Color(0xFF241C3C), Color(0xFF132733)), GlassTokens.Dark.gradient)
    }

    @Test
    fun themeSeedOnlyReplacesBackdropNotGlassSurfaces() {
        val themed = GlassTokens.forTheme(Color(0xFFC06A2E), dark = false)
        val base = GlassTokens.Light
        assertEquals(base.glassBg, themed.glassBg)
        assertEquals(base.glassBgStrong, themed.glassBgStrong)
        assertEquals(base.glassBorder, themed.glassBorder)
        assertEquals(base.ink, themed.ink)
        assertEquals(base.inkSecondary, themed.inkSecondary)
        assertNotEquals(base.gradient, themed.gradient)
        assertNotEquals(base.aurora, themed.aurora)
    }

    @Test
    fun darkThemeSeedKeepsDarkGlassSurfaces() {
        val themed = GlassTokens.forTheme(Color(0xFF3F7D53), dark = true)
        assertEquals(GlassTokens.Dark.glassBg, themed.glassBg)
        assertNotEquals(GlassTokens.Dark.gradient, themed.gradient)
        assertNotEquals(GlassTokens.Light.gradient, themed.gradient)
    }
}
