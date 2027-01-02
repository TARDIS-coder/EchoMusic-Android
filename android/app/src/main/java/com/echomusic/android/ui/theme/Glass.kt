package com.echomusic.android.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echomusic.android.data.AppStyle
import com.echomusic.android.ui.components.snowCap
import com.echomusic.android.ui.components.WinterBackdrop
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow

/**
 * 磨砂玻璃主界面的配色令牌（对应参考设计 index.html 里的 :root 变量）。
 * 浅色为默认（粉蓝紫渐变 + 白色半透明卡片），深色模式下换成深色玻璃，保持可读性。
 */
data class GlassColors(
    val ink: Color,
    val inkSecondary: Color,
    val glassBg: Color,
    val glassBgStrong: Color,
    val glassBgLight: Color,
    val glassBorder: Color,
    val placeholder: Color,
    val track: Color,
    val shadow: Color,
    /** 卡片顶部内高光（模拟 CSS 的 inset 0 1px 1px white）。 */
    val highlight: Color,
    val gradient: List<Color>,
    val aurora: List<Color>,
    /** 纯色主题：背景为单一平涂色，不绘制渐变与极光柔光斑。 */
    val solid: Boolean = false,
)

object GlassTokens {
    val Light = GlassColors(
        ink = Color(0xFF1F2330),
        inkSecondary = Color(0xFF454B5E),
        glassBg = Color(0x8FFFFFFF),       // rgba(255,255,255,.56)
        glassBgStrong = Color(0xC2FFFFFF), // rgba(255,255,255,.76)
        glassBgLight = Color(0x6BFFFFFF),  // rgba(255,255,255,.42)
        glassBorder = Color(0xDBFFFFFF),   // rgba(255,255,255,.86)
        placeholder = Color(0x42545C78),   // rgba(84,92,120,.26)
        track = Color(0x476E7896),         // rgba(110,120,150,.28)
        shadow = Color(0x3D222D5A),        // rgba(34,45,90,.10) 的可见化
        highlight = Color(0x8CFFFFFF),
        // 2.2.0：极光配色的渐变与柔光略加深、加饱和，给液态玻璃的折射 / 色散留出更明显的明暗与色差
        gradient = listOf(Color(0xFFC9DCFF), Color(0xFFE8CEFF), Color(0xFFC4EBFF)),
        aurora = listOf(Color(0xFF5CA8FF), Color(0xFFB185FF), Color(0xFFFFA3CE)),
    )

    val Dark = GlassColors(
        ink = Color(0xFFEEF1FA),
        inkSecondary = Color(0xFFB7BED2),
        glassBg = Color(0x1FFFFFFF),
        glassBgStrong = Color(0x2EFFFFFF),
        glassBgLight = Color(0x14FFFFFF),
        glassBorder = Color(0x38FFFFFF),
        placeholder = Color(0x24FFFFFF),
        track = Color(0x33FFFFFF),
        shadow = Color(0x66000000),
        highlight = Color(0x22FFFFFF),
        gradient = listOf(Color(0xFF141A2D), Color(0xFF241C3C), Color(0xFF132733)),
        aurora = listOf(Color(0xFF3F76C9), Color(0xFF7750C2), Color(0xFFC06294)),
    )

    fun of(dark: Boolean): GlassColors = if (dark) Dark else Light

    /**
     * 按主题色派生玻璃令牌。[seed] 为 null 表示默认「极光」风格 —— 设计稿固定的粉蓝紫渐变；
     * 其它主题色用 [paletteForSeed] 从种子色派生渐变与柔光斑（卡片/文字/描边仍保持中性玻璃）。
     */
    fun forTheme(seed: Color?, dark: Boolean): GlassColors {
        val base = of(dark)
        if (seed == null) return base
        val palette = paletteForSeed(seed, dark)
        return base.copy(gradient = palette.gradient, aurora = palette.aurora)
    }

    /** 纯色主题：单一色相的干净背景，不混入其它色相。 */
    fun forSolid(seed: Color, dark: Boolean): GlassColors {
        val palette = paletteForSolid(seed, dark)
        return of(dark).copy(gradient = palette.gradient, aurora = palette.aurora, solid = true)
    }
}

val LocalGlassColors = staticCompositionLocalOf { GlassTokens.Light }

/** 当前界面质感：磨砂玻璃（默认）/ 液态玻璃。 */
val LocalGlassStyle = staticCompositionLocalOf { AppStyle.GLASS }

/**
 * 液态玻璃用的背景层（由 AppRoot 用 `layerBackdrop` 录制渐变背景后提供；
 * 独立窗口里的弹窗/底部面板用 [rememberCanvasGlassBackdrop] 现画一张）。
 * 为 null（例如在预览里）或系统低于 Android 12 时退化回自绘磨砂玻璃。
 */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * 玻璃卡片：柔和投影 + 半透明白底 + 顶部内高光 + 细白描边。
 * 对应 CSS 的 background / border / box-shadow 组合。
 *
 * 选液态玻璃时改走 io.github.kyant0:backdrop：把背景层按形状裁出 → 提饱和 → 模糊 → 镜片折射，
 * 再叠一层薄白 tint、镜片高光与描边。
 */
@Composable
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(16.dp),
    strong: Boolean = false,
    light: Boolean = false,
    elevation: Dp = 10.dp,
): Modifier {
    // 白猫日和：整套卡片改为纸质相片卡，完全绕过玻璃 / 液态材质。
    if (LocalAnime.current) {
        return animePaper(shape = shape, strong = strong, light = light, elevation = elevation)
    }
    val g = LocalGlassColors.current
    val backdrop = LocalBackdrop.current
    val liquidTheme = LocalLiquidGlassTheme.current
    // 冬日：每个玻璃组件上沿都盖一层有起伏的积雪（非冬日时 snowCap 原样返回）
    val snowSeed = elevation.value.toInt() * 7 + (if (strong) 11 else 0) + (if (light) 3 else 0)
    val snowIntensity = when {
        strong -> 1f
        light -> 0.82f
        else -> 0.92f
    }
    if (LocalGlassStyle.current == AppStyle.LIQUID &&
        backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        return liquidGlass(backdrop, shape, strong, light, elevation, g, liquidTheme)
            .snowCap(shape, seed = snowSeed, intensity = snowIntensity)
    }
    val dark = g.ink.luminance() > 0.5f
    val bg = when {
        strong -> g.glassBgStrong
        light -> g.glassBgLight
        else -> g.glassBg
    }
    // 质感优化：玻璃面改为「顶高光 → 中部通透 → 底部微暗」的三段纵向渐变，
    // 描边也换成上亮下暗的渐变亮边（替代原来整圈同亮度的纯色描边），更像一块有厚度的玻璃。
    val winter = LocalWinter.current
    val body = if (winter) {
        // 冬日：玻璃面顶部叠一层偏冷的雪霜高光，底部只留很淡的冷蓝暗部
        Brush.verticalGradient(
            0f to Color(0xFFF4FAFF).copy(alpha = 0.72f),
            0.2f to Color(0xFFEAF5FF).copy(alpha = 0.22f),
            0.5f to Color.Transparent,
            1f to Color(0xFF2F5E8E).copy(alpha = 0.08f),
        )
    } else {
        Brush.verticalGradient(
            0f to g.highlight,
            0.16f to g.highlight.copy(alpha = g.highlight.alpha * 0.28f),
            0.46f to Color.Transparent,
            1f to Color.Black.copy(alpha = if (dark) 0.16f else 0.05f),
        )
    }
    val rim = Brush.verticalGradient(
        0f to g.glassBorder,
        0.55f to g.glassBorder.copy(alpha = g.glassBorder.alpha * 0.7f),
        1f to g.glassBorder.copy(alpha = g.glassBorder.alpha * 0.42f),
    )
    return this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = g.shadow, spotColor = g.shadow)
        .background(bg, shape)
        .background(body, shape)
        .border(width = 1.2.dp, brush = rim, shape = shape)
        .snowCap(shape, seed = snowSeed, intensity = snowIntensity)
}

/**
 * 白猫日和的纸张卡片：奶白底 + 淡雾蓝描边 + 很轻的投影，不读取主题色、不使用 backdrop。
 * 保留调用方传入的形状，圆形按钮 / 胶囊 / 大卡片都能直接复用。
 */
@Composable
private fun Modifier.animePaper(
    shape: Shape,
    strong: Boolean,
    light: Boolean,
    elevation: Dp,
): Modifier {
    val top = if (strong) Color.White else Color(0xFFFBFDFF)
    val bottom = when {
        strong -> Color(0xFFF3F8FF)
        light -> Color(0xFFF8FBFF)
        else -> Color(0xFFF5F9FF)
    }
    val border = if (strong) AnimeTheme.Blue.copy(alpha = 0.42f) else AnimeTheme.Line
    return this
        .shadow(
            elevation = elevation * 0.45f,
            shape = shape,
            clip = false,
            ambientColor = AnimeTheme.Shadow,
            spotColor = AnimeTheme.Shadow,
        )
        .background(Brush.verticalGradient(listOf(top, bottom)), shape)
        .border(width = if (strong) 1.25.dp else 1.dp, color = border, shape = shape)
}

/**
 * 液态玻璃实现：投影（裁剪外）→ 按形状裁剪 → drawBackdrop。
 *
 * 1.17.0 起优先走「超光学」着色器（[applyEchoUltraGlass]）：背景层 → 饱和度 → 模糊 → 圆角 SDF 折射 +
 * 边缘色散 + 自适应 tint + 定向轮廓高光 + 描边细线，一次光学处理完成；此时**不再**叠 Highlight /
 * 白 tint / 边框（rim、tint、hairline 都在着色器里）。
 * 不可用（Android 12 / 12L 没有 RuntimeShader，或着色器编译失败）时保持 1.16 的实现：
 * 提饱和 → 模糊 → 镜片折射 + Highlight + 薄白 tint + 1.2dp 亮边。
 * 着色器中途抛异常（例如 uniform 不匹配）则在该效果链里退回 Kyant 的 lens() 折射，仍然可用。
 *
 * 外层显式 `clip(shape)` 是为了保证玻璃本体（背景层 + tint）一定被圆角裁切，不依赖库内部的裁剪时机。
 */
private fun Modifier.liquidGlass(
    backdrop: Backdrop,
    shape: Shape,
    strong: Boolean,
    light: Boolean,
    elevation: Dp,
    g: GlassColors,
    theme: LiquidGlassTheme,
): Modifier {
    val dark = g.ink.luminance() > 0.5f
    val base = this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = g.shadow, spotColor = g.shadow)
        .clip(shape)

    if (EchoUltraGlass.isAvailable()) {
        val spec = echoUltraGlassSpec(strong = strong, light = light, dark = dark, theme = theme)
        return base.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                // 着色器采样坐标以 padding 为原点，模糊/霜化需要先外围留出 2σ 的余量
                padding = maxOf(padding, spec.frostSigmaDp.dp.toPx() * 2f)
                colorControls(saturation = spec.saturation)
                blur(radius = spec.frostSigmaDp.dp.toPx())
                try {
                    applyEchoUltraGlass(shape, spec)
                } catch (t: Throwable) {
                    // 着色器不可用时的兜底：至少保留镜片折射（没有 tint，可接受）
                    lens(
                        refractionHeight = spec.fallbackRefractionHeightDp.dp.toPx(),
                        refractionAmount = spec.fallbackRefractionAmountDp.dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = strong,
                    )
                }
            },
            highlight = null,
            shadow = null,
            onDrawSurface = null,
            // 超光学材质之上再叠一层很薄的主题色斜向光泽（不遮文字，只随主题色变冷暖）
            onDrawFront = {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            theme.highlight.copy(alpha = theme.sheenAlpha),
                            Color.Transparent,
                            theme.glow.copy(alpha = theme.sheenAlpha * 0.42f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
            },
        )
    }

    // 兜底路径（Android 12 / 着色器不可用）：与底栏胶囊同一套 Kyant 效果链 ——
    // 提饱和 → 模糊 → 镜片折射（带景深 + 边角色散）→ 轮廓高光 → 内阴影 → 薄白 tint → 亮边。
    // 2.0.3 起小胶囊也不再跳过折射（与底栏一致），tint 更薄更通透。
    val tint = when {
        strong -> 0.30f
        light -> 0.10f
        else -> 0.18f
    } * if (dark) 0.5f else 1f
    val borderAlpha = if (dark) 0.22f else 0.72f
    val highlightAlpha = if (dark) 0.45f else 0.85f
    // 兜底路径的薄白把深色主题的暗 tint 提亮，避免变成一块深色玻璃；亮边用主题化 rim 色。
    val surfaceTint = if (dark) lerp(theme.tint, Color.White, 0.72f) else theme.tint
    val blurRadius = if (strong) 6.dp else 4.dp
    val refraction = if (strong) 30.dp else 22.dp
    return base.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(radius = blurRadius.toPx())
            lens(
                refractionHeight = 12.dp.toPx(),
                refractionAmount = refraction.toPx(),
                depthEffect = true,
                chromaticAberration = true,
            )
        },
        highlight = { Highlight(alpha = highlightAlpha) },
        shadow = null,
        innerShadow = {
            InnerShadow(
                radius = if (strong) 14.dp else 10.dp,
                color = Color.Black.copy(alpha = 0.12f),
                alpha = if (dark) 0.5f else 0.35f,
            )
        },
        onDrawSurface = {
            // 薄白 tint 也做成上亮下淡的渐变，避免整块玻璃「一片平白」
            drawRect(
                Brush.verticalGradient(
                    0f to surfaceTint.copy(alpha = (tint * 1.35f).coerceAtMost(1f)),
                    0.45f to surfaceTint.copy(alpha = tint),
                    1f to surfaceTint.copy(alpha = tint * 0.62f),
                ),
            )
        },
        onDrawFront = {
            drawShapeBorder(
                shape = shape,
                brush = Brush.verticalGradient(
                    0f to theme.rim.copy(alpha = borderAlpha),
                    0.55f to theme.rim.copy(alpha = borderAlpha * 0.7f),
                    1f to theme.rim.copy(alpha = borderAlpha * 0.42f),
                ),
                strokeWidth = 1.2.dp.toPx(),
            )
        },
    )
}

/** 沿形状描一圈边（液态玻璃的亮边；DrawScope 没有现成的 drawOutline 便捷方法）。 */
private fun DrawScope.drawShapeBorder(shape: Shape, color: Color, strokeWidth: Float) {
    drawShapeBorder(shape, SolidColor(color), strokeWidth)
}

private fun DrawScope.drawShapeBorder(shape: Shape, brush: Brush, strokeWidth: Float) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path()
    when (outline) {
        is Outline.Rectangle -> path.addRect(outline.rect)
        is Outline.Rounded -> path.addRoundRect(outline.roundRect)
        is Outline.Generic -> path.addPath(outline.path)
    }
    drawPath(path = path, brush = brush, style = Stroke(width = strokeWidth))
}

/**
 * 独立窗口（Dialog / ModalBottomSheet）用的背景层：拿不到主窗口的 `LayerBackdrop`，
 * 这里现画一张「灰阶渐变 + 主题色轻染的柔光」当折射源，尺寸取玻璃卡片自身大小。
 *
 * 2.1.1 液态玻璃重构：中性灰阶底上加入非常淡的主题色 rim / glow 柔光，
 * 让独立窗口里的玻璃也能跟随主题色变化，同时不抢主界面背景的视觉重心。
 */
@Composable
fun rememberCanvasGlassBackdrop(): Backdrop {
    val g = LocalGlassColors.current
    val dark = g.ink.luminance() > 0.5f
    val solid = g.solid
    val solidColor = g.gradient.first()
    val theme = LocalLiquidGlassTheme.current
    val onDraw: DrawScope.() -> Unit = remember(dark, theme, solid, solidColor) {
        {
            if (solid) {
                // 纯色主题的独立窗口同样只铺一块平色，不画渐变 / 柔光斑
                drawRect(solidColor)
            } else {
                val base = if (dark) {
                    listOf(Color(0xFF10131B), Color(0xFF181C26), Color(0xFF0C0F16))
                } else {
                    listOf(Color(0xFFE6EAF3), Color(0xFFF3F5FA), Color(0xFFDFE4EF))
                }
                drawRect(Brush.linearGradient(base))
                val w = size.width
                val h = size.height
                val r = maxOf(w, h)
                val light = lerp(if (dark) Color(0xFF8E9DBB) else Color.White, theme.rim, 0.35f)
                val shade = lerp(if (dark) Color(0xFF272D3C) else Color(0xFFC6CFE2), theme.tint, 0.45f)
                drawAuroraBlob(light, Offset(w * 0.16f, h * 0.12f), r * 0.62f, if (dark) 0.5f else 0.9f)
                drawAuroraBlob(shade, Offset(w * 0.88f, h * 0.86f), r * 0.7f, if (dark) 0.85f else 0.5f)
                drawAuroraBlob(theme.glow, Offset(w * 0.82f, h * 0.08f), r * 0.5f, if (dark) 0.28f else 0.20f)
            }
        }
    }
    return rememberCanvasBackdrop(onDraw)
}

private fun DrawScope.drawAuroraBlob(color: Color, center: Offset, radius: Float, intensity: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = (0.62f * intensity).coerceAtMost(0.92f)),
                color.copy(alpha = (0.34f * intensity).coerceAtMost(0.8f)),
                color.copy(alpha = 0f),
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * 给 Dialog / ModalBottomSheet 的独立窗口内容套一层背景层：
 * 里面的玻璃卡片照常走液态玻璃的折射 / 高光，折射源是灰阶底加很淡的主题色柔光（[rememberCanvasGlassBackdrop]），
 * 既跟随主题色，又不会抢主界面背景的视觉重心。
 */
@Composable
fun GlassWindow(content: @Composable () -> Unit) {
    if (LocalAnime.current) {
        content()
        return
    }
    val backdrop = rememberCanvasGlassBackdrop()
    CompositionLocalProvider(LocalBackdrop provides backdrop) { content() }
}

/** 背景柔光色块：径向渐变模拟 48px 模糊的彩色光斑（不依赖 RenderEffect，全版本可用）。 */
@Composable
fun AuroraBlob(color: Color, size: Dp, modifier: Modifier = Modifier, intensity: Float = 1f) {
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val radius = this.size.minDimension / 2f
                drawAuroraBlob(color, center, radius, intensity)
            },
    )
}

/**
 * 主界面背景：斜向渐变 + 三个柔光色块（对应参考设计的 body 渐变与 .bg-aurora）。
 * 液态玻璃模式下把柔光斑放大、加浓一点——折射/色散要有颜色和明暗差才看得出来；
 * 磨砂玻璃保持设计稿原样。
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    if (LocalAnime.current) {
        AnimeBackdrop(modifier)
        return
    }
    // 冬日主题：独立的雪景背景（冰月 / 极光 / 雪丘 / 冰晶），不再使用默认渐变 + 柔光斑
    if (LocalWinter.current) {
        WinterBackdrop(modifier)
        return
    }
    val g = LocalGlassColors.current
    val liquid = LocalGlassStyle.current == AppStyle.LIQUID
    val theme = LocalLiquidGlassTheme.current
    val boost = if (liquid) 1.35f else 1f
    val scale = if (liquid) 1.32f else 1f
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (g.solid) SolidColor(g.gradient.first()) else Brush.linearGradient(g.gradient)),
    ) {
        // 纯色主题：只保留一块平涂底色，不铺任何极光 / 主题色柔光斑
        if (!g.solid) {
            AuroraBlob(
                color = g.aurora[0],
                size = 220.dp * scale,
                intensity = boost,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-50).dp, y = 50.dp),
            )
            AuroraBlob(
                color = g.aurora[1],
                size = 240.dp * scale,
                intensity = boost,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 60.dp, y = 290.dp),
            )
            AuroraBlob(
                color = g.aurora[2],
                size = 220.dp * scale,
                intensity = boost,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 25.dp, y = (-160).dp),
            )
            // 液态玻璃下再加一团完全由主题色派生的光晕：换主题色时玻璃的折射内容与高光一起联动
            if (liquid) {
                AuroraBlob(
                    color = theme.glow,
                    size = 300.dp,
                    intensity = 0.42f,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = 40.dp, y = (-110).dp),
                )
            }
        }
    }
}

/** 把圆角/圆形背景裁切后叠加玻璃效果（顺序：glass → clip，保证内容被裁切）。 */
@Composable
fun Modifier.glassBackground(
    shape: Shape,
    strong: Boolean = false,
    light: Boolean = false,
    elevation: Dp = 10.dp,
): Modifier = this.glass(shape = shape, strong = strong, light = light, elevation = elevation).clip(shape)
