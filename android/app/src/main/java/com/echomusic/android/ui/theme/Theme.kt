package com.echomusic.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.echomusic.android.data.ThemeColor
import com.echomusic.android.data.ThemeColorGroup

/** 各主题色的种子色。FROST（极光）= 主界面磨砂玻璃风格的默认配色。 */
val ThemeColor.seed: Color
    get() = when (this) {
        ThemeColor.FROST -> Color(0xFF6D7DFF)
        ThemeColor.AMBER -> Color(0xFFC06A2E)
        ThemeColor.CRIMSON -> Color(0xFFB23A2F)
        ThemeColor.PEACH -> Color(0xFFC2587E)
        ThemeColor.FOREST -> Color(0xFF3F7D53)
        ThemeColor.INDIGO -> Color(0xFF3F5F9E)
        ThemeColor.VIOLET -> Color(0xFF7A4E9E)
        ThemeColor.SLATE -> Color(0xFF5A6472)
        ThemeColor.PURE_WHITE -> Color(0xFFFFFFFF)
        ThemeColor.PURE_BLACK -> Color(0xFF000000)
        ThemeColor.PURE_RED -> Color(0xFFFF3B30)
        ThemeColor.PURE_ORANGE -> Color(0xFFFF9F0A)
        ThemeColor.PURE_YELLOW -> Color(0xFFFFD60A)
        ThemeColor.PURE_GREEN -> Color(0xFF30D158)
        ThemeColor.PURE_CYAN -> Color(0xFF00C7BE)
        ThemeColor.PURE_BLUE -> Color(0xFF0A84FF)
        ThemeColor.PURE_PURPLE -> Color(0xFFBF5AF2)
        ThemeColor.PURE_PINK -> Color(0xFFFF2D92)
    }

/** 玻璃背景色板的种子：极光用设计稿固定色板（null），其它主题色按种子色派生。 */
val ThemeColor.glassSeed: Color?
    get() = if (this == ThemeColor.FROST) null else seed

private val Ink = Color(0xFF1F2330)
private val InkSecondary = Color(0xFF454B5E)
private val DarkInk = Color(0xFFEEF1FA)
private val DarkInkSecondary = Color(0xFFB7BED2)

private fun mix(seed: Color, base: Color, t: Float): Color = lerp(seed, base, t)

/**
 * 纯色主题的强调色说明：纯白 / 纯黄等极亮颜色在浅色页面上会看不清，
 * 纯黑在深色页面上同理。这里只为 Material 的 primary 做可读性校正；
 * 背景 / 液态玻璃仍然使用原始纯色种子（纯白就是纯白玻璃）。
 */
private fun ThemeColor.readableSolidSeed(dark: Boolean): Color {
    if (group != ThemeColorGroup.SOLID) return seed
    val lum = seed.luminance()
    return when {
        !dark && lum > 0.65f -> mix(seed, Ink, 0.78f)
        !dark && lum > 0.38f -> mix(seed, Ink, 0.45f)
        dark && lum < 0.12f -> mix(seed, Color.White, 0.58f)
        else -> seed
    }
}

/**
 * 按种子色派生浅色配色。
 *
 * 配色方案本身也是「玻璃」的：background 透明（透出 GlassBackdrop 的渐变与柔光斑），
 * surface / surfaceContainer* 全是带 alpha 的白色。这样仍用 `MaterialTheme.colorScheme.surface*`
 * 的旧页面（搜索/我的/榜单/播放器/评论/设置…）会自动变成同一种磨砂观感，文字统一为深墨色。
 */
fun lightSchemeFor(seed: Color): ColorScheme = lightColorScheme(
    primary = seed,
    onPrimary = Color.White,
    primaryContainer = mix(seed, Color.White, 0.74f).copy(alpha = 0.55f),
    onPrimaryContainer = mix(seed, Color.Black, 0.72f),
    secondary = mix(seed, InkSecondary, 0.45f),
    onSecondary = Color.White,
    secondaryContainer = Color(0x66FFFFFF),
    onSecondaryContainer = Ink,
    tertiary = mix(seed, Color(0xFFC9A227), 0.4f),
    onTertiary = Color.White,
    tertiaryContainer = Color(0x4DFFFFFF),
    onTertiaryContainer = Ink,
    background = Color.Transparent,
    onBackground = Ink,
    surface = Color(0xB8FFFFFF),
    onSurface = Ink,
    surfaceVariant = Color(0x99FFFFFF),
    onSurfaceVariant = InkSecondary,
    outline = Color(0x3D454B5E),
    outlineVariant = Color(0x1F454B5E),
    surfaceBright = Color(0xD9FFFFFF),
    surfaceDim = Color(0x80FFFFFF),
    surfaceContainer = Color(0xB3FFFFFF),
    surfaceContainerLow = Color(0xC4FFFFFF),
    surfaceContainerLowest = Color(0xD9FFFFFF),
    surfaceContainerHigh = Color(0x9EFFFFFF),
    surfaceContainerHighest = Color(0x8AFFFFFF),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xE6F9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

/** 按种子色派生深色配色（同样半透明，深色玻璃观感）。 */
fun darkSchemeFor(seed: Color): ColorScheme = darkColorScheme(
    primary = mix(seed, Color.White, 0.42f),
    onPrimary = mix(seed, Color.Black, 0.68f),
    primaryContainer = mix(seed, Color.Black, 0.45f).copy(alpha = 0.55f),
    onPrimaryContainer = Color(0xE6FFFFFF),
    secondary = mix(seed, Color.White, 0.55f),
    onSecondary = mix(seed, Color.Black, 0.72f),
    secondaryContainer = Color(0x2EFFFFFF),
    onSecondaryContainer = DarkInk,
    tertiary = mix(seed, Color.White, 0.5f),
    onTertiary = mix(seed, Color.Black, 0.72f),
    tertiaryContainer = Color(0x29FFFFFF),
    onTertiaryContainer = DarkInk,
    background = Color.Transparent,
    onBackground = DarkInk,
    surface = Color(0x24FFFFFF),
    onSurface = DarkInk,
    surfaceVariant = Color(0x1FFFFFFF),
    onSurfaceVariant = DarkInkSecondary,
    outline = Color(0x59FFFFFF),
    outlineVariant = Color(0x24FFFFFF),
    surfaceBright = Color(0x3DFFFFFF),
    surfaceDim = Color(0x14FFFFFF),
    surfaceContainer = Color(0x1FFFFFFF),
    surfaceContainerLow = Color(0x1AFFFFFF),
    surfaceContainerLowest = Color(0x14FFFFFF),
    surfaceContainerHigh = Color(0x29FFFFFF),
    surfaceContainerHighest = Color(0x33FFFFFF),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xE68C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

fun schemeFor(color: ThemeColor, dark: Boolean): ColorScheme =
    if (dark) darkSchemeFor(color.readableSolidSeed(true)) else lightSchemeFor(color.readableSolidSeed(false))

/**
 * 纯黑主题是一套完整的深色主题：即使系统 / 用户当前选的是浅色，也强制按深色方案渲染，
 * 否则纯黑只会变成黑色强调色 + 近白背景，看起来像「没生效」。
 * 其他主题色仍严格跟随传入的明暗模式；应用主题（冬日 / 白猫日和）单独接管外观。
 */
fun resolveDarkTheme(
    darkTheme: Boolean,
    color: ThemeColor,
    winter: Boolean = false,
    anime: Boolean = false,
): Boolean {
    if (winter || anime) return false
    return darkTheme || color == ThemeColor.PURE_BLACK
}

private val EchoTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
)

/** 白猫日和的排版：标题用衬线体，正文保持无衬线以保证可读性。 */
private val AnimeTypography = Typography(
    displayLarge = EchoTypography.displayLarge.copy(fontFamily = FontFamily.Serif),
    displayMedium = EchoTypography.displayMedium.copy(fontFamily = FontFamily.Serif),
    displaySmall = EchoTypography.displaySmall.copy(fontFamily = FontFamily.Serif),
    headlineLarge = EchoTypography.headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = EchoTypography.headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = EchoTypography.headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = EchoTypography.titleLarge.copy(fontFamily = FontFamily.Serif),
    titleMedium = EchoTypography.titleMedium.copy(fontFamily = FontFamily.Serif),
    titleSmall = EchoTypography.titleSmall.copy(fontFamily = FontFamily.Serif),
    bodyLarge = EchoTypography.bodyLarge,
    bodyMedium = EchoTypography.bodyMedium,
    bodySmall = EchoTypography.bodySmall,
    labelLarge = EchoTypography.labelLarge,
    labelMedium = EchoTypography.labelMedium,
    labelSmall = EchoTypography.labelSmall,
)

@Composable
fun EchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    color: ThemeColor = ThemeColor.PURE_WHITE,
    winter: Boolean = false,
    anime: Boolean = false,
    content: @Composable () -> Unit,
) {
    val effectiveDark = resolveDarkTheme(darkTheme, color, winter, anime)
    // 玻璃令牌跟随明暗与主题色：极光用设计稿色板，其它配色由种子色派生出渐变与柔光斑。
    // 冬日主题是一套独立的冰雪配色，忽略主题色（color）与深色模式。
    val glass = remember(color, effectiveDark, winter, anime) {
        if (anime) {
            AnimeTheme.glass()
        } else if (winter) {
            WinterTheme.glass()
        } else {
            when (color.group) {
                ThemeColorGroup.GRADIENT -> GlassTokens.forTheme(color.glassSeed, effectiveDark)
                ThemeColorGroup.SOLID -> GlassTokens.forSolid(color.seed, effectiveDark)
            }
        }
    }
    val scheme = remember(color, effectiveDark, winter, anime) {
        when {
            anime -> AnimeTheme.scheme()
            winter -> WinterTheme.scheme()
            else -> schemeFor(color, effectiveDark)
        }
    }
    // 液态玻璃的主题化令牌：冬日使用固定的冰蓝种子；其它主题跟随所选主题色与明暗。
    val liquidGlass = remember(color, effectiveDark, winter, anime) {
        LiquidGlassThemes.from(
            seed = when {
                anime -> AnimeTheme.BlueDeep
                winter -> WinterTheme.Primary
                else -> color.seed
            },
            dark = if (winter || anime) false else effectiveDark,
            winter = winter,
        )
    }
    CompositionLocalProvider(
        LocalGlassColors provides glass,
        LocalLiquidGlassTheme provides liquidGlass,
        LocalWinter provides winter,
        LocalAnime provides anime,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = if (anime) AnimeTypography else EchoTypography,
            shapes = if (anime) AnimeTheme.shapes else MaterialTheme.shapes,
            content = content,
        )
    }
}
