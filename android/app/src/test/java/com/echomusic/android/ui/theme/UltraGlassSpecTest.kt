package com.echomusic.android.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 纯 JVM 单测：只验证超光学材质配方（[echoUltraGlassSpec]）的数值关系与区间，
 * 以及着色器探测在不支持 RuntimeShader 的 JVM 上安全返回 false。
 * 着色器本身在真机 GPU 上的编译/观感不在此覆盖（见 1.17.0 汇报里的未验证项）。
 * 三档：0 = light（小胶囊/chip）、1 = 普通卡片、2 = strong（强卡片）。
 */
class UltraGlassSpecTest {

    private val tiers = listOf(
        Triple(false, true, false),
        Triple(false, false, false),
        Triple(true, false, false),
        Triple(false, true, true),
        Triple(false, false, true),
        Triple(true, false, true),
    )

    @Test
    fun tintAlphaGrowsWithStrengthInBothThemes() {
        for (dark in listOf(false, true)) {
            val chip = echoUltraGlassSpec(strong = false, light = true, dark = dark)
            val card = echoUltraGlassSpec(strong = false, light = false, dark = dark)
            val strong = echoUltraGlassSpec(strong = true, light = false, dark = dark)
            assertTrue("chip < card", chip.tintAlpha < card.tintAlpha)
            assertTrue("card < strong", card.tintAlpha < strong.tintAlpha)
        }
    }

    @Test
    fun saturationGrowsWithStrengthInBothThemes() {
        for (dark in listOf(false, true)) {
            val chip = echoUltraGlassSpec(strong = false, light = true, dark = dark)
            val card = echoUltraGlassSpec(strong = false, light = false, dark = dark)
            val strong = echoUltraGlassSpec(strong = true, light = false, dark = dark)
            assertTrue("chip < card", chip.saturation < card.saturation)
            assertTrue("card < strong", card.saturation < strong.saturation)
        }
    }

    @Test
    fun refractionGrowsWithStrengthInBothThemes() {
        for (dark in listOf(false, true)) {
            val chip = echoUltraGlassSpec(strong = false, light = true, dark = dark)
            val card = echoUltraGlassSpec(strong = false, light = false, dark = dark)
            val strong = echoUltraGlassSpec(strong = true, light = false, dark = dark)
            assertTrue("chip < card", chip.refractionDp < card.refractionDp)
            assertTrue("card < strong", card.refractionDp < strong.refractionDp)
        }
    }

    @Test
    fun lightChipRefractsLessThanNormalCard() {
        for (dark in listOf(false, true)) {
            val chip = echoUltraGlassSpec(strong = false, light = true, dark = dark)
            val card = echoUltraGlassSpec(strong = false, light = false, dark = dark)
            assertTrue(chip.refractionDp < card.refractionDp)
            assertTrue(chip.bevelDp < card.bevelDp)
            // 2.0.3 起小胶囊也带一点边角色散（向底栏靠拢），但比普通卡片弱
            assertTrue(chip.dispersion > 0f)
            assertTrue(chip.dispersion < card.dispersion)
        }
    }

    @Test
    fun darkTintAlphaIsLighterThanLightThemeOfSameTier() {
        for ((strong, light) in listOf(false to true, false to false, true to false)) {
            val lightSpec = echoUltraGlassSpec(strong = strong, light = light, dark = false)
            val darkSpec = echoUltraGlassSpec(strong = strong, light = light, dark = true)
            assertTrue(
                "dark tintAlpha ${darkSpec.tintAlpha} < light ${lightSpec.tintAlpha}",
                darkSpec.tintAlpha < lightSpec.tintAlpha,
            )
            // 深色背景靠更高的饱和度与更薄的覆盖来保持通透
            assertTrue(darkSpec.saturation > lightSpec.saturation)
            assertTrue(darkSpec.rim < lightSpec.rim)
        }
    }

    @Test
    fun adaptiveTintIsPositiveForLightThemeAndNegativeForDarkTheme() {
        for ((strong, light) in listOf(false to true, false to false, true to false)) {
            assertTrue(echoUltraGlassSpec(strong, light, dark = false).adaptiveTint > 0f)
            assertTrue(echoUltraGlassSpec(strong, light, dark = true).adaptiveTint < 0f)
        }
    }

    @Test
    fun everyNumericFieldStaysInsideShaderSafeRange() {
        for ((strong, light, dark) in tiers) {
            val s = echoUltraGlassSpec(strong, light, dark)
            val tag = "strong=$strong light=$light dark=$dark"
            assertTrue("$tag saturation ${s.saturation}", s.saturation >= 1f)
            assertTrue("$tag brightness ${s.brightness}", s.brightness > 0f)
            assertTrue("$tag tintAlpha ${s.tintAlpha}", s.tintAlpha in 0f..1f)
            assertTrue("$tag refraction ${s.refractionDp}", s.refractionDp >= 0f && s.refractionDp.isFinite())
            assertTrue("$tag bevel ${s.bevelDp}", s.bevelDp >= 0f && s.bevelDp.isFinite())
            assertTrue("$tag dispersion ${s.dispersion}", s.dispersion >= 0f)
            assertTrue("$tag rimFrost ${s.rimFrost}", s.rimFrost >= 0f)
            assertTrue("$tag rim ${s.rim}", s.rim in 0f..1f)
            assertTrue("$tag rimWidth ${s.rimWidthDp}", s.rimWidthDp > 0f)
            assertTrue("$tag rimTail ${s.rimTail}", s.rimTail in 0f..1f)
            assertTrue("$tag rimAdded ${s.rimAdded}", s.rimAdded in 0f..1f)
            assertTrue("$tag hairline ${s.hairline}", s.hairline in 0f..1f)
            assertTrue("$tag sideHairline ${s.sideHairline}", s.sideHairline in 0f..1f)
            assertTrue("$tag adaptiveTint ${s.adaptiveTint}", s.adaptiveTint in -1f..1f)
            assertTrue("$tag frostSigma ${s.frostSigmaDp}", s.frostSigmaDp >= 0f)
            assertTrue("$tag fallbackHeight ${s.fallbackRefractionHeightDp}", s.fallbackRefractionHeightDp >= 0f)
            assertTrue("$tag fallbackAmount ${s.fallbackRefractionAmountDp}", s.fallbackRefractionAmountDp >= 0f)
            // 侧边描边始终比基础描边重（着色器按 |normal.x| ³ 从 hairline 插值到 sideHairline）
            assertTrue("$tag sideHairline>=hairline", s.sideHairline >= s.hairline)
        }
    }

    @Test
    fun everyCombinationProducesADistinctSpec() {
        val specs = tiers.map { (strong, light, dark) -> echoUltraGlassSpec(strong, light, dark) }
        assertEquals(tiers.size, specs.toSet().size)
        for (i in specs.indices) {
            for (j in i + 1 until specs.size) {
                assertNotEquals("组合 $i 与 $j 的配方相同", specs[i], specs[j])
            }
        }
    }

    @Test
    fun neutralTintAndBrightnessAreUsedEverywhere() {
        for ((strong, light, dark) in tiers) {
            val s = echoUltraGlassSpec(strong, light, dark)
            assertEquals(Color.White, s.tint)
            // 2.0.3 起玻璃整体略提亮（与底栏胶囊的提亮感一致）
            assertEquals(1.03f, s.brightness, 0f)
            assertEquals(0.17f, s.rimTail, 0f)
            assertEquals(0.38f, s.rimAdded, 0f)
        }
    }

    @Test
    fun strongCardUsesHairlinePairOfTheTheme() {
        val lightCard = echoUltraGlassSpec(strong = true, light = false, dark = false)
        assertEquals(0.25f, lightCard.hairline, 0f)
        assertEquals(0.75f, lightCard.sideHairline, 0f)
        assertEquals(0.40f, lightCard.adaptiveTint, 0f)
        val darkCard = echoUltraGlassSpec(strong = true, light = false, dark = true)
        assertEquals(0.14f, darkCard.hairline, 0f)
        assertEquals(0.40f, darkCard.sideHairline, 0f)
        assertEquals(-0.40f, darkCard.adaptiveTint, 0f)
    }

    @Test
    fun ultraGlassIsUnavailableOnJvmWithoutRuntimeShader() {
        // 单测里 Build.VERSION.SDK_INT == 0，探测必须安全返回 false 且不抛异常
        assertFalse(EchoUltraGlass.isAvailable())
        // 结果被缓存，重复调用同样安全
        assertFalse(EchoUltraGlass.isAvailable())
    }
}
