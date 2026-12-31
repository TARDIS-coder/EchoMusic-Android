package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.echomusic.android.data.ThemeColor
import com.echomusic.android.data.ThemeColorGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorTest {
    @Test
    fun newInstallDefaultsToPureWhite() {
        assertEquals(ThemeColor.PURE_WHITE, ThemeColor.fromName(null))
        assertEquals(ThemeColor.PURE_WHITE, ThemeColor.fromName("NOT_A_THEME"))
        // 已保存的老主题色继续被识别，不强制迁移
        assertEquals(ThemeColor.FROST, ThemeColor.fromName("FROST"))
        assertEquals(ThemeColor.SLATE, ThemeColor.fromName("SLATE"))
    }

    @Test
    fun gradientAndSolidOptionsAreDisjointAndCoverEveryEntry() {
        assertEquals(8, ThemeColor.gradientColors.size)
        assertEquals(10, ThemeColor.solidColors.size)
        assertTrue(ThemeColor.gradientColors.all { it.group == ThemeColorGroup.GRADIENT })
        assertTrue(ThemeColor.solidColors.all { it.group == ThemeColorGroup.SOLID })
        assertTrue(ThemeColor.gradientColors.intersect(ThemeColor.solidColors.toSet()).isEmpty())
        assertEquals(ThemeColor.entries.size, ThemeColor.gradientColors.size + ThemeColor.solidColors.size)
        assertEquals(ThemeColor.entries.size, ThemeColor.entries.map { it.seed }.toSet().size)
    }

    @Test
    fun pureColorBackgroundUsesSingleHue() {
        val red = paletteForSolid(ThemeColor.PURE_RED.seed, dark = false)
        assertEquals("纯色主题的背景必须是单一平色，不能再有第三段渐变", 1, red.gradient.toSet().size)
        assertEquals("纯色主题的强调色也只能是同一颜色", 1, red.aurora.toSet().size)
        for (c in red.gradient + red.aurora) {
            val hsl = rgbToHsl(c)
            assertTrue("纯红背景应保持红色相: ${hsl.h}", hsl.h < 6f || hsl.h > 354f)
        }
        // 纯白 / 纯黑走中性的冷白 — 深色下为灰黑暗调，而不是多色相渐变
        val white = paletteForSolid(ThemeColor.PURE_WHITE.seed, dark = false)
        assertTrue(white.gradient.all { minOf(it.red, it.green, it.blue) > 0.85f })
        val whiteDark = paletteForSolid(ThemeColor.PURE_WHITE.seed, dark = true)
        assertTrue(whiteDark.gradient.all { maxOf(it.red, it.green, it.blue) < 0.25f })
        assertNotEquals(white.gradient, whiteDark.gradient)
    }

    @Test
    fun everySolidThemeIsOneFlatColorInBothModes() {
        ThemeColor.solidColors.forEach { color ->
            listOf(false, true).forEach { dark ->
                val palette = paletteForSolid(color.seed, dark)
                assertEquals(
                    "${color.label} 的背景不能有渐变（dark=$dark）",
                    1,
                    palette.gradient.toSet().size,
                )
                assertEquals(
                    "${color.label} 的强调色也只能是单一颜色（dark=$dark）",
                    1,
                    palette.aurora.toSet().size,
                )
            }
        }
    }

    @Test
    fun solidGlassTokensOnlyReplaceBackdrop() {
        val white = GlassTokens.forSolid(ThemeColor.PURE_WHITE.seed, dark = false)
        val base = GlassTokens.Light
        assertEquals(base.glassBg, white.glassBg)
        assertEquals(base.glassBgStrong, white.glassBgStrong)
        assertEquals(base.glassBorder, white.glassBorder)
        assertEquals(base.ink, white.ink)
        assertTrue(white.solid)
        assertNotEquals(base.gradient, white.gradient)
        assertNotEquals(base.aurora, white.aurora)
    }

    @Test
    fun pureWhiteAccentIsAdjustedForReadabilityInLightMode() {
        val light = schemeFor(ThemeColor.PURE_WHITE, dark = false)
        assertTrue("纯白主题在浅色表面上不能直接用纯白作为图标/文字强调色", light.primary.luminance() < 0.5f)
        val dark = schemeFor(ThemeColor.PURE_WHITE, dark = true)
        assertTrue("纯白主题在深色模式下应有明亮的强调色", dark.primary.luminance() > 0.5f)
    }

    @Test
    fun pureBlackForcesADarkAppearanceWithoutAffectingOtherThemes() {
        assertTrue("纯黑主题在浅色模式下也必须使用深色界面", resolveDarkTheme(false, ThemeColor.PURE_BLACK))
        assertFalse("冬日主题依然是固定的浅色冰雪主题", resolveDarkTheme(false, ThemeColor.PURE_BLACK, winter = true))
        assertFalse("纯白主题在浅色模式下保持浅色", resolveDarkTheme(false, ThemeColor.PURE_WHITE))
        assertTrue("纯白主题在深色模式下保持深色", resolveDarkTheme(true, ThemeColor.PURE_WHITE))
        assertTrue("其他主题色继续跟随深色模式", resolveDarkTheme(true, ThemeColor.PURE_BLUE))
        val black = GlassTokens.forSolid(ThemeColor.PURE_BLACK.seed, dark = true)
        assertEquals(Color.Black, black.gradient.first())
    }
}
