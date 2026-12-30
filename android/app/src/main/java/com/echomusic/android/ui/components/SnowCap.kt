package com.echomusic.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.echomusic.android.ui.theme.LocalWinter
import kotlin.math.sin

/**
 * 冬日主题的「积雪」装饰：在组件玻璃面上沿盖一层有起伏的雪（白 → 淡冰蓝渐变），
 * 雪沿带冷蓝细线与柔光，雪面上有几颗会呼吸闪烁的冰晶星芒。
 *
 * - 只在 [LocalWinter] 为真时生效，其它主题下原样返回（不改布局、不参与绘制）；
 * - 积雪厚度随组件高度变化（小胶囊薄、大卡片厚），再按 [seed]（组件种类）错开，
 *   雪沿由三条不同频率的正弦叠加而成（大起伏 + 中起伏 + 细碎抖动），所以每个组件的雪形都不一样、不单调；
 * - 绘制顺序为「玻璃面之上、组件内容之下」，不会盖住文字和图标；雪形按组件形状裁剪（圆角 / 圆形都贴合）；
 * - 只有冰晶的闪烁读取动画值，其余几何都在绘制阶段一次算完。
 */
@Composable
fun Modifier.snowCap(shape: Shape, seed: Int = 0, intensity: Float = 1f): Modifier {
    if (!LocalWinter.current) return this
    val transition = rememberInfiniteTransition(label = "snow-cap-twinkle")
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "snow-cap-twinkle-value",
    )
    return this.drawBehind {
        drawSnowCap(shape = shape, seed = seed, intensity = intensity, twinkle = twinkle)
    }
}

private const val TAU = 6.2831855f

private fun DrawScope.drawSnowCap(shape: Shape, seed: Int, intensity: Float, twinkle: Float) {
    val w = size.width
    val h = size.height
    if (w < 10f || h < 8f) return
    val outline = shape.createOutline(size, layoutDirection, this)
    val clip = Path()
    when (outline) {
        is Outline.Rectangle -> clip.addRect(outline.rect)
        is Outline.Rounded -> clip.addRoundRect(outline.roundRect)
        is Outline.Generic -> clip.addPath(outline.path)
    }
    val dp = 1.dp.toPx()
    // 积雪厚度：小胶囊薄、大卡片厚；再按组件种类（seed）略作错开，避免所有组件雪高一样
    val seedShift = 0.84f + ((seed * 37) % 29) / 100f
    val cap = (h * 0.20f).coerceIn(4.5f * dp, 11f * dp) * intensity * seedShift
    if (cap <= 0.6f) return

    // 每条雪沿的相位 / 频率都由 seed 与组件尺寸决定：不同组件、不同长宽都长得不一样
    val s = seed * 131 + (w / dp).toInt() * 17 + (h / dp).toInt() * 29
    val ph1 = (s % 628) / 100f
    val ph2 = ((s / 13) % 628) / 100f
    val ph3 = ((s / 31) % 628) / 100f
    val f1 = 2.0f + ((s / 7) % 4) * 0.45f
    val f2 = f1 * 2.05f
    val f3 = f1 * 0.52f
    fun edge(x: Float): Float {
        val u = (x / w).coerceIn(0f, 1f)
        val k = 0.60f +
            0.22f * sin(u * f1 * TAU + ph1) +
            0.11f * sin(u * f2 * TAU + ph2) +
            0.07f * sin(u * f3 * TAU + ph3)
        return cap * k.coerceIn(0.26f, 1f)
    }

    val steps = (w / (7f * dp)).toInt().coerceIn(12, 56)
    val capPath = Path()
    val edgePath = Path()
    val firstY = edge(0f)
    capPath.moveTo(-1f, -cap * 1.6f)
    edgePath.moveTo(0f, firstY)
    for (i in 1..steps) {
        val x = w * i / steps
        val y = edge(x)
        capPath.lineTo(x, y)
        edgePath.lineTo(x, y)
    }
    capPath.lineTo(w + 1f, edge(w))
    capPath.lineTo(w + 1f, -cap * 1.6f)
    capPath.close()

    clipPath(clip) {
        // 1) 雪体：白 → 微冰蓝的纵向渐变
        clipPath(capPath) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFFFFFFFF),
                    0.55f to Color(0xFFF7FCFF),
                    1f to Color(0xFFD9ECFF),
                    startY = -cap,
                    endY = cap,
                ),
                topLeft = Offset(0f, -cap * 1.6f),
                size = Size(w, cap * 2.6f),
            )
            // 雪面左上的柔光（顺着雪堆顶部的亮面）
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.White.copy(alpha = 0.55f),
                    0.45f to Color.Transparent,
                    1f to Color(0xFFB6DAFB).copy(alpha = 0.18f),
                    startX = 0f,
                    endX = w,
                ),
                topLeft = Offset(0f, -cap * 1.6f),
                size = Size(w, cap * 2.6f),
            )
        }
        // 2) 雪沿：一条冷蓝柔光带 + 一条细线，表现积雪的厚度与落影
        drawPath(
            path = edgePath,
            color = Color(0xFF7FB2DC).copy(alpha = 0.18f),
            style = Stroke(width = 3.4f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = edgePath,
            color = Color(0xFF5F9CD1).copy(alpha = 0.40f),
            style = Stroke(width = 1.1f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // 3) 雪面上的冰晶闪点（随动画值呼吸闪烁）
        val count = ((w / (28f * dp)).toInt()).coerceIn(2, 8)
        for (j in 0 until count) {
            val k = j + seed * 19
            val fx = w * (0.06f + 0.88f * snowRand(k, 5))
            val fy = edge(fx) * (0.28f + 0.46f * snowRand(k, 9))
            val tw = 0.5f + 0.5f * sin(twinkle * TAU + j * 1.7f + seed * 0.7f)
            val alpha = (0.45f + 0.5f * tw).coerceAtMost(1f)
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = (0.8f + 0.5f * snowRand(k, 3)) * dp,
                center = Offset(fx, fy),
            )
            if (j % 2 == 0) {
                val r = (1.9f + 0.9f * tw) * dp
                val bc = Color.White.copy(alpha = 0.30f + 0.55f * tw)
                drawLine(bc, Offset(fx - r, fy), Offset(fx + r, fy), strokeWidth = 0.8f * dp, cap = StrokeCap.Round)
                drawLine(bc, Offset(fx, fy - r), Offset(fx, fy + r), strokeWidth = 0.8f * dp, cap = StrokeCap.Round)
            }
        }
    }
}

private fun snowRand(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}
