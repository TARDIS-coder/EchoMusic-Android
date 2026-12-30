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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echomusic.android.data.AppStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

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
        gradient = listOf(Color(0xFFD6E4FF), Color(0xFFEADCFF), Color(0xFFD4F1FF)),
        aurora = listOf(Color(0xFF7EB9FF), Color(0xFFCBA8FF), Color(0xFFFFBADF)),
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
        gradient = listOf(Color(0xFF171B2B), Color(0xFF241F38), Color(0xFF16242F)),
        aurora = listOf(Color(0xFF3F6FB5), Color(0xFF6B4EA8), Color(0xFFA85B86)),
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
    val g = LocalGlassColors.current
    val backdrop = LocalBackdrop.current
    if (LocalGlassStyle.current == AppStyle.LIQUID &&
        backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        return liquidGlass(backdrop, shape, strong, light, elevation, g)
    }
    val bg = when {
        strong -> g.glassBgStrong
        light -> g.glassBgLight
        else -> g.glassBg
    }
    return this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = g.shadow, spotColor = g.shadow)
        .background(bg, shape)
        .background(
            Brush.verticalGradient(
                0f to g.highlight,
                0.22f to Color.Transparent,
            ),
            shape,
        )
        .border(width = 1.5.dp, color = g.glassBorder, shape = shape)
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
): Modifier {
    val dark = g.ink.luminance() > 0.5f
    val base = this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = g.shadow, spotColor = g.shadow)
        .clip(shape)

    if (EchoUltraGlass.isAvailable()) {
        val spec = echoUltraGlassSpec(strong = strong, light = light, dark = dark)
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
            onDrawFront = null,
        )
    }

    // 深色主题下白 tint 减半，避免玻璃发灰
    val tint = when {
        strong -> 0.34f
        light -> 0.12f
        else -> 0.22f
    } * if (dark) 0.5f else 1f
    val borderAlpha = if (dark) 0.22f else 0.72f
    val highlightAlpha = if (dark) 0.45f else 0.85f
    val blurRadius = if (strong) 8.dp else 6.dp
    val refraction = if (strong) 30.dp else 24.dp
    return base.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(radius = blurRadius.toPx())
            // 小胶囊（light）只做模糊，省掉一次 RuntimeShader 折射；大卡片才走镜片 + 边角色散
            if (!light) {
                lens(
                    refractionHeight = 14.dp.toPx(),
                    refractionAmount = refraction.toPx(),
                    depthEffect = true,
                    chromaticAberration = strong,
                )
            }
        },
        highlight = { Highlight(alpha = highlightAlpha) },
        shadow = null,
        onDrawSurface = { drawRect(Color.White.copy(alpha = tint)) },
        onDrawFront = {
            drawShapeBorder(shape, Color.White.copy(alpha = borderAlpha), 1.2.dp.toPx())
        },
    )
}

/** 沿形状描一圈边（液态玻璃的亮边；DrawScope 没有现成的 drawOutline 便捷方法）。 */
private fun DrawScope.drawShapeBorder(shape: Shape, color: Color, strokeWidth: Float) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path()
    when (outline) {
        is Outline.Rectangle -> path.addRect(outline.rect)
        is Outline.Rounded -> path.addRoundRect(outline.roundRect)
        is Outline.Generic -> path.addPath(outline.path)
    }
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth))
}

/**
 * 独立窗口（Dialog / ModalBottomSheet）用的背景层：拿不到主窗口的 `LayerBackdrop`，
 * 这里按当前色板现画一张「三段渐变 + 三块柔光斑」当折射源，尺寸取玻璃卡片自身大小。
 */
@Composable
fun rememberCanvasGlassBackdrop(): Backdrop {
    val g = LocalGlassColors.current
    val liquid = LocalGlassStyle.current == AppStyle.LIQUID
    val onDraw: DrawScope.() -> Unit = remember(g, liquid) {
        {
            drawRect(Brush.linearGradient(g.gradient))
            val w = size.width
            val h = size.height
            val r = maxOf(w, h)
            val k = if (liquid) 1.35f else 1f
            drawAuroraBlob(g.aurora[0], Offset(w * 0.18f, h * 0.16f), r * 0.55f, k)
            drawAuroraBlob(g.aurora[1], Offset(w * 0.86f, h * 0.48f), r * 0.62f, k)
            drawAuroraBlob(g.aurora[2], Offset(w * 0.32f, h * 0.9f), r * 0.55f, k)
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
 * 给 Dialog / ModalBottomSheet 的独立窗口内容套一层自绘背景层：
 * 里面的玻璃卡片就能照常走液态玻璃，而不是退化回磨砂玻璃。
 */
@Composable
fun GlassWindow(content: @Composable () -> Unit) {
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
    val g = LocalGlassColors.current
    val liquid = LocalGlassStyle.current == AppStyle.LIQUID
    val boost = if (liquid) 1.35f else 1f
    val scale = if (liquid) 1.32f else 1f
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(g.gradient)),
    ) {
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
