package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.echomusic.android.data.ThemeColor
import com.echomusic.android.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 冬日主题的纯数据校验：独立冰雪配色、不受主题色影响、玻璃令牌够亮够冷。 */
class WinterThemeTest {

    @Test
    fun gradientAndAuroraAreIcyBlue() {
        assertEquals(3, WinterTheme.Gradient.size)
        assertEquals(3, WinterTheme.Aurora.size)
        // 渐变是亮色冰蓝（亮且偏蓝）
        WinterTheme.Gradient.forEach { c ->
            assertTrue("渐变应很亮: $c", c.luminance() > 0.7f)
            assertTrue("渐变应偏冷蓝: $c", c.blue >= c.red)
        }
        // 柔光斑也偏冷蓝
        WinterTheme.Aurora.forEach { c ->
            assertTrue("柔光应偏冷蓝: $c", c.blue > c.red)
        }
    }

    @Test
    fun winterGlassTokensAreFrostyAndLight() {
        val g = WinterTheme.glass()
        // 文字墨色是深冰蓝（亮色主题：ink 亮度低 → 玻璃按浅色路径处理）
        assertTrue(g.ink.luminance() < 0.5f)
        assertTrue(g.inkSecondary.luminance() < 0.6f)
        // 玻璃面比默认磨砂更白更亮
        assertTrue(g.glassBg.alpha > GlassTokens.Light.glassBg.alpha)
        assertTrue(g.glassBorder.alpha > 0.9f)
        assertTrue(g.highlight.alpha > 0.7f)
        // 冬天用独立的渐变 / 柔光（不是极光或某个主题色派生的那一套）
        assertEquals(WinterTheme.Gradient, g.gradient)
        assertEquals(WinterTheme.Aurora, g.aurora)
    }

    @Test
    fun schemeUsesFixedIceBluePrimary() {
        val s = WinterTheme.scheme()
        assertEquals(WinterTheme.Primary, s.primary)
        assertEquals(0xFF2E7BC4.toInt(), s.primary.toArgb())
        // 冬日主色与 8 套主题色种子都不相同 → 主题色不再影响冬日外观
        ThemeColor.entries.forEach { c ->
            assertFalse("冬日主色不应等于主题色 ${c.label}", c.seed == WinterTheme.Primary)
        }
        // 表面仍是半透明冷白（玻璃观感）
        assertEquals(0xC2FFFFFF.toInt(), s.surface.toArgb())
        assertTrue(s.surface.blue >= s.surface.red)
        assertTrue(s.onSurface.luminance() < 0.5f)
    }

    @Test
    fun winterModeIsParsedFromStoredName() {
        assertEquals(ThemeMode.WINTER, ThemeMode.fromName("WINTER"))
        assertEquals(ThemeMode.WINTER, ThemeMode.fromName(ThemeMode.WINTER.name))
        assertEquals("冬日", ThemeMode.WINTER.label)
    }
}
