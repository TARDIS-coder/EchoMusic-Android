package com.echomusic.android.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.echomusic.android.R

/**
 * 「白猫日和」应用主题：一套独立于主题色、界面质感与底栏风格的二次元视觉。
 *
 * - 奶白 / 雾蓝 / 淡紫 / 浅粉固定配色，始终保持柔和的亮色界面；
 * - 纸卡、花边、猫爪印和星点作为主要装饰，不使用 glass/液态玻璃/折射底栏；
 * - 角色插画只以圆角相片卡进入界面，不参与背景折射。
 */
object AnimeTheme {

    val Ink = Color(0xFF3D4256)
    val InkSecondary = Color(0xFF787D93)
    val InkFaint = Color(0xFFA0A6B9)

    val Paper = Color(0xFFF8FBFF)
    val PaperWarm = Color(0xFFFCFAF8)
    val Card = Color.White

    val Blue = Color(0xFF8FB5DF)
    val BlueDeep = Color(0xFF5E83AE)
    val BlueDark = Color(0xFF45688A)
    val BluePale = Color(0xFFDFECFB)
    val Lavender = Color(0xFFBEB8E2)
    val LavenderPale = Color(0xFFEDEAF9)
    val Pink = Color(0xFFD9A7BB)
    val PinkPale = Color(0xFFF8E7EF)
    val Mint = Color(0xFFBFDCCF)
    val Butter = Color(0xFFFFF2D8)
    val Gold = Color(0xFFD4BC86)
    val Line = Color(0xFFD8E1EE)
    val Shadow = Color(0x286A87AC)
    val Scrim = Color(0x2E34445C)

    val Gradient = listOf(Color(0xFFF8FBFF), Color(0xFFEDF4FD), Color(0xFFF8F2FC))
    val Aurora = listOf(Color(0xFFB9D5F5), Color(0xFFD0C8F2), Color(0xFFF1D5E4))

    fun scheme(): ColorScheme = lightColorScheme(
        primary = BlueDeep,
        onPrimary = Color.White,
        primaryContainer = BluePale,
        onPrimaryContainer = Color(0xFF29435F),
        secondary = Lavender,
        onSecondary = Color.White,
        secondaryContainer = LavenderPale,
        onSecondaryContainer = Color(0xFF3D3758),
        tertiary = Pink,
        onTertiary = Color.White,
        tertiaryContainer = PinkPale,
        onTertiaryContainer = Color(0xFF5C3447),
        background = Color.Transparent,
        onBackground = Ink,
        surface = Color(0xFAFFFFFF),
        onSurface = Ink,
        surfaceVariant = Color(0xFFF4F9FF),
        onSurfaceVariant = InkSecondary,
        outline = Line,
        outlineVariant = Color(0xFFE9EEF6),
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFEAF1FB),
        surfaceContainer = Color(0xF7FFFFFF),
        surfaceContainerLow = Color(0xFCFFFFFF),
        surfaceContainerLowest = Color.White,
        surfaceContainerHigh = Color(0xF5FAFFFF),
        surfaceContainerHighest = Color(0xEFF5FDFF),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xE6F9DEDC),
        onErrorContainer = Color(0xFF410E0B),
    )

    fun glass(): GlassColors = GlassColors(
        ink = Ink,
        inkSecondary = InkSecondary,
        glassBg = Color(0xF7FFFFFF),
        glassBgStrong = Color.White,
        glassBgLight = Color(0xEEFFFFFF),
        glassBorder = Line,
        placeholder = Color(0x5F8C9AB4),
        track = Color(0x33768AA8),
        shadow = Shadow,
        highlight = Color(0xCCFFFFFF),
        gradient = Gradient,
        aurora = Aurora,
        solid = false,
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp),
    )
}

/** 当前是否处于「白猫日和」应用主题。 */
val LocalAnime = staticCompositionLocalOf { false }

/**
 * 白猫日和的全局背景：奶白底色 + 雾蓝/淡紫柔光 + 稀疏猫爪印与星点。
 * 所有图案都是静态 Canvas，只依赖尺寸，不触发动画或重组。
 */
@Composable
fun AnimeBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(AnimeTheme.Gradient)),
    ) {
        // 角色水印：铺在所有页面最底层，给白猫日和一层持续的二次元底片
        Image(
            painter = painterResource(R.drawable.anime_grey_full),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxHeight(0.62f)
                .fillMaxWidth(0.72f)
                .graphicsLayer { alpha = 0.15f },
        )
        Image(
            painter = painterResource(R.drawable.anime_grey_bow),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxHeight(0.30f)
                .fillMaxWidth(0.44f)
                .graphicsLayer {
                    alpha = 0.10f
                    rotationZ = -8f
                },
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val short = minOf(w, h)
            // 大面积柔光：避免背景变成单调的纯色
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AnimeTheme.Blue.copy(alpha = 0.26f),
                        AnimeTheme.Blue.copy(alpha = 0f),
                    ),
                    center = Offset(w * 0.10f, h * 0.12f),
                    radius = short * 0.62f,
                ),
                radius = short * 0.62f,
                center = Offset(w * 0.10f, h * 0.12f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AnimeTheme.Lavender.copy(alpha = 0.22f),
                        AnimeTheme.Lavender.copy(alpha = 0f),
                    ),
                    center = Offset(w * 0.95f, h * 0.36f),
                    radius = short * 0.72f,
                ),
                radius = short * 0.72f,
                center = Offset(w * 0.95f, h * 0.36f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AnimeTheme.Pink.copy(alpha = 0.16f),
                        AnimeTheme.Pink.copy(alpha = 0f),
                    ),
                    center = Offset(w * 0.28f, h * 0.95f),
                    radius = short * 0.7f,
                ),
                radius = short * 0.7f,
                center = Offset(w * 0.28f, h * 0.95f),
            )
            // 飘带：从画面右侧扫过的淡紫 / 淡粉弧线
            drawArc(
                color = AnimeTheme.Pink.copy(alpha = 0.12f),
                startAngle = -40f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.42f, -h * 0.12f),
                size = Size(w * 0.95f, w * 0.95f),
                style = Stroke(width = short * 0.022f),
            )
            drawArc(
                color = AnimeTheme.Blue.copy(alpha = 0.12f),
                startAngle = 150f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(-w * 0.42f, h * 0.55f),
                size = Size(w * 0.9f, w * 0.9f),
                style = Stroke(width = short * 0.016f),
            )
            // 很淡的点阵：像手帐纸
            val dot = short * 0.0055f
            var yy = short * 0.08f
            while (yy < h) {
                var xx = short * 0.05f
                while (xx < w) {
                    drawCircle(AnimeTheme.Blue.copy(alpha = 0.075f), dot, Offset(xx, yy))
                    xx += short * 0.085f
                }
                yy += short * 0.085f
            }
            // 猫爪印：越靠下越密，作为主题签名
            val paws = listOf(
                Triple(0.12f, 0.23f, 0.036f),
                Triple(0.88f, 0.17f, 0.030f),
                Triple(0.91f, 0.57f, 0.042f),
                Triple(0.07f, 0.61f, 0.030f),
                Triple(0.16f, 0.82f, 0.040f),
                Triple(0.84f, 0.89f, 0.032f),
            )
            paws.forEachIndexed { i, (fx, fy, s) ->
                drawPaw(
                    center = Offset(w * fx, h * fy),
                    unit = short * s,
                    color = (if (i % 2 == 0) AnimeTheme.Blue else AnimeTheme.Lavender)
                        .copy(alpha = 0.15f),
                    rotation = if (i % 2 == 0) -18f else 16f,
                )
            }
            // 星点
            val stars = listOf(
                Triple(0.22f, 0.13f, 0.014f),
                Triple(0.78f, 0.09f, 0.010f),
                Triple(0.93f, 0.30f, 0.012f),
                Triple(0.05f, 0.43f, 0.011f),
                Triple(0.86f, 0.74f, 0.013f),
                Triple(0.28f, 0.91f, 0.010f),
            )
            stars.forEachIndexed { i, (fx, fy, s) ->
                drawSparkle(
                    center = Offset(w * fx, h * fy),
                    radius = short * s,
                    color = (if (i % 2 == 0) Color.White else AnimeTheme.Pink).copy(alpha = 0.65f),
                )
            }
        }
    }
}

private fun DrawScope.drawPaw(center: Offset, unit: Float, color: Color, rotation: Float) {
    rotate(degrees = rotation, pivot = center) {
        // 肉垫
        drawOval(
            color = color,
            topLeft = Offset(center.x - unit * 0.34f, center.y - unit * 0.08f),
            size = Size(unit * 0.68f, unit * 0.56f),
        )
        // 四个脚趾
        val toes = listOf(
            Offset(-0.44f, -0.36f),
            Offset(-0.16f, -0.58f),
            Offset(0.16f, -0.58f),
            Offset(0.44f, -0.36f),
        )
        toes.forEach { (dx, dy) ->
            drawCircle(
                color = color,
                radius = unit * 0.17f,
                center = Offset(center.x + dx * unit, center.y + dy * unit),
            )
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val inner = radius * 0.28f
    val points = listOf(
        Offset(0f, -radius),
        Offset(inner, -inner),
        Offset(radius, 0f),
        Offset(inner, inner),
        Offset(0f, radius),
        Offset(-inner, inner),
        Offset(-radius, 0f),
        Offset(-inner, -inner),
    )
    points.forEachIndexed { i, p ->
        if (i == 0) path.moveTo(center.x + p.x, center.y + p.y)
        else path.lineTo(center.x + p.x, center.y + p.y)
    }
    path.close()
    drawPath(path, color)
}
