package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.ThemeColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 白猫日和与「应用主题」状态机中的纯数据部分。 */
class AnimeThemeTest {

    @Test
    fun appThemeNamesAreStableAndUnknownFallsBackToDefault() {
        assertEquals(AppTheme.DEFAULT, AppTheme.fromName(null))
        assertEquals(AppTheme.DEFAULT, AppTheme.fromName("NOT_AN_APP_THEME"))
        assertEquals(AppTheme.WINTER, AppTheme.fromName("WINTER"))
        assertEquals(AppTheme.ANIME, AppTheme.fromName("ANIME"))
        assertEquals("冬日", AppTheme.WINTER.label)
        assertEquals("白猫日和", AppTheme.ANIME.label)
    }

    @Test
    fun animePaletteIsFixedAndLight() {
        val s = AnimeTheme.scheme()
        assertEquals(0xFF5E83AE.toInt(), s.primary.toArgb())
        assertEquals(0xFF3D4256.toInt(), s.onSurface.toArgb())
        assertTrue("白猫日和固定为浅色界面", s.onSurface.luminance() < 0.5f)
        // 渐变 / 柔光不来自任何主题色
        assertEquals(AnimeTheme.Gradient, AnimeTheme.glass().gradient)
        assertEquals(AnimeTheme.Aurora, AnimeTheme.glass().aurora)
        ThemeColor.entries.forEach { c ->
            assertNotEquals("白猫日和主色不应跟随主题色 ${c.label}", c.seed, AnimeTheme.BlueDeep)
        }
    }

    @Test
    fun animeAndWinterForceLightAndIgnorePureBlackThemeColor() {
        assertFalse(resolveDarkTheme(false, ThemeColor.PURE_BLACK, anime = true))
        assertFalse(resolveDarkTheme(true, ThemeColor.PURE_WHITE, anime = true))
        assertFalse(resolveDarkTheme(true, ThemeColor.PURE_WHITE, winter = true))
        // 非应用主题不受影响
        assertTrue(resolveDarkTheme(true, ThemeColor.PURE_WHITE))
    }

    @Test
    fun appThemeOverridesEveryNormalAppearanceChoice() {
        // AppTheme 的文案明确表达接管关系，避免设置页出现「应用主题 + 旧质感同时生效」的歧义。
        assertTrue(AppTheme.WINTER.desc.contains("接管"))
        assertTrue(AppTheme.ANIME.desc.contains("接管"))
        assertTrue(AppTheme.DEFAULT.desc.contains("主题色"))
    }
}
