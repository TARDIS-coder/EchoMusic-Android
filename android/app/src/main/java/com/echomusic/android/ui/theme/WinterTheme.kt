package com.echomusic.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 冬日应用主题（设置 → 外观 → 应用主题 → 冬日）：
 *
 * - 一整套独立的冰雪配色，**不受「主题色」影响**（选中冬日应用主题时，主题色、界面质感和底栏风格都由它接管）；
 * - 亮色冰蓝底：冰蓝渐变 + 三块冰白 / 淡蓝柔光，玻璃卡片加厚白霜面 + 雪白亮边；
 * - 主色 / 次色 / 容器色 / 描边全部换成冰雪蓝白；配合 `ui/components/Winter.kt` 的飘雪与冰霜边缘，
 *   全应用所有页面、卡片、弹窗、底部面板与按键都会拿到同一套冬日外观。
 *
 * 纯数据 + 纯函数，JVM 单测可直接校验（见 `WinterThemeTest`）。
 */
object WinterTheme {

    /** 冬日主色：冰蓝（不随主题色变化）。 */
    val Primary = Color(0xFF2E7BC4)

    /** 冬日文字墨色（深冰蓝，浅色玻璃上保证可读性）。 */
    val Ink = Color(0xFF13263F)
    val InkSecondary = Color(0xFF47658A)

    /** 雪白、霜白、冰蓝与夜空色：冬日前端（底栏 / 迷你播放器 / 头图 / 雪景）共用。 */
    val Snow = Color(0xFFFFFFFF)
    val Frost = Color(0xFFEAF5FF)
    val FrostDeep = Color(0xFFC4E0FA)
    val Ice = Color(0xFF93C7F2)
    val IceDeep = Color(0xFF2E7BC4)
    val Night = Color(0xFF0E2A47)
    val NightDeep = Color(0xFF071A2E)
    val Moon = Color(0xFFF6FCFF)

    /** 天空 / 雪地渐变的三个色标。 */
    val Gradient = listOf(Color(0xFFD3E8FF), Color(0xFFF0F8FF), Color(0xFFDDEEFF))

    /** 背景柔光斑：淡蓝、冰蓝、雪白。 */
    val Aurora = listOf(Color(0xFF7EC8FF), Color(0xFFA9DCFF), Color(0xFFD9F1FF))

    /** 冬日玻璃令牌：比默认磨砂更白更「霜」，阴影偏冷蓝，亮边接近雪白。 */
    fun glass(): GlassColors = GlassColors(
        ink = Ink,
        inkSecondary = InkSecondary,
        glassBg = Color(0xA6FFFFFF),
        glassBgStrong = Color(0xD9FFFFFF),
        glassBgLight = Color(0x78FFFFFF),
        glassBorder = Color(0xF2FFFFFF),
        placeholder = Color(0x4D5B7FA6),
        track = Color(0x4D6E93BA),
        shadow = Color(0x401C4A7D),
        highlight = Color(0xCCFFFFFF),
        gradient = Gradient,
        aurora = Aurora,
    )

    /** 冬日 Material 配色：冰蓝主色 + 冷白半透明表面（与玻璃背景同源）。 */
    fun scheme(): ColorScheme = lightColorScheme(
        primary = Primary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEDFF).copy(alpha = 0.78f),
        onPrimaryContainer = Color(0xFF0B3A63),
        secondary = Color(0xFF5C8FBF),
        onSecondary = Color.White,
        secondaryContainer = Color(0x66FFFFFF),
        onSecondaryContainer = Ink,
        tertiary = Color(0xFF7FB5DB),
        onTertiary = Color.White,
        tertiaryContainer = Color(0x4DFFFFFF),
        onTertiaryContainer = Ink,
        background = Color.Transparent,
        onBackground = Ink,
        surface = Color(0xC2FFFFFF),
        onSurface = Ink,
        surfaceVariant = Color(0xA6FFFFFF),
        onSurfaceVariant = InkSecondary,
        outline = Color(0x4047668A),
        outlineVariant = Color(0x1F47658A),
        surfaceBright = Color(0xE6FFFFFF),
        surfaceDim = Color(0x80FFFFFF),
        surfaceContainer = Color(0xB8FFFFFF),
        surfaceContainerLow = Color(0xCCFFFFFF),
        surfaceContainerLowest = Color(0xE0FFFFFF),
        surfaceContainerHigh = Color(0xA6FFFFFF),
        surfaceContainerHighest = Color(0x96FFFFFF),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xE6F9DEDC),
        onErrorContainer = Color(0xFF410E0B),
    )
}

/** 当前是否处于冬日主题（弹窗雪花、顶栏雪花标、飘雪覆层等冬日活动用）。 */
val LocalWinter = staticCompositionLocalOf { false }
