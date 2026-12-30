package com.echomusic.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 冬日主题的全屏飘雪 + 上下冰霜覆层（只画不接触碰：Canvas 没有 pointerInput，不挡下方点击）。
 *
 * - 雪片用固定伪随机序列（[rand]）生成，每片有各自的横向位置、大小、透明度、下落速度与左右摆幅；
 * - 动画值只在绘制阶段读取（`drawBehind`/Canvas 的 onDraw 里读 `progress.value`），只触发重绘不重组；
 * - 顶部 / 底部各一层很淡的雪白渐隐，像屏幕上结了一层霜边。
 */
@Composable
fun Snowfall(modifier: Modifier = Modifier, count: Int = 56) {
    val transition = rememberInfiniteTransition(label = "snowfall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "snowfall-progress",
    )
    Canvas(modifier = modifier) {
        val t = progress
        val w = size.width
        val h = size.height
        // 上下冰霜渐隐
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.34f),
                1f to Color.Transparent,
                startY = 0f,
                endY = h * 0.12f,
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                1f to Color.White.copy(alpha = 0.24f),
                startY = h * 0.9f,
                endY = h,
            ),
        )
        // 飘雪
        for (i in 0 until count) {
            val baseX = rand(i, 1)
            val phase = rand(i, 2)
            val size01 = rand(i, 3)
            val speed = 0.55f + rand(i, 4) * 0.9f
            val swayAmp = (0.015f + rand(i, 5) * 0.035f) * w
            val radius = (1.4f + size01 * 2.6f) * density
            val alpha = 0.30f + size01 * 0.5f
            val cycle = (t * speed + phase) % 1f
            val y = -24f + cycle * (h + 48f)
            val x = baseX * w + sin((t * 6.2831855f * (1.2f + rand(i, 6)) + phase * 6.2831855f)) * swayAmp
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y),
            )
            // 少数雪片再叠一圈冷白光晕，像结晶
            if (i % 7 == 0) {
                drawCircle(
                    color = Color(0xFFCFEBFF).copy(alpha = alpha * 0.35f),
                    radius = radius * 2.6f,
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * 小雪花标记（冬日主题下用于顶栏标题、弹窗标题、底部面板拖拽条、胶囊按钮前缀等）。
 * 六根主枝 + 每根枝上两对小分叉，纯 Canvas 矢量绘制，不依赖字体里的雪花字符。
 */
@Composable
fun WinterMark(
    modifier: Modifier = Modifier,
    size: Dp = 13.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 1.2.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2f
        val sw = strokeWidth.toPx()
        for (k in 0 until 3) {
            val a = Math.toRadians(k * 60.0)
            val dx = cos(a).toFloat() * r
            val dy = sin(a).toFloat() * r
            drawLine(
                color = color,
                start = Offset(c.x - dx, c.y - dy),
                end = Offset(c.x + dx, c.y + dy),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
        // 每根主枝在 0.98r（枝尖）与 0.58r 处各带两对小分叉
        for (k in 0 until 6) {
            val a = Math.toRadians(k * 60.0)
            val ux = cos(a).toFloat()
            val uy = sin(a).toFloat()
            for ((dist, len, off) in listOf(Triple(0.98f, 0.30f, 42.0), Triple(0.62f, 0.24f, 36.0))) {
                val px = c.x + ux * r * dist
                val py = c.y + uy * r * dist
                for (sign in intArrayOf(-1, 1)) {
                    val ba = Math.toRadians(k * 60.0 + sign * off)
                    drawLine(
                        color = color,
                        start = Offset(px, py),
                        end = Offset(px + cos(ba).toFloat() * r * len, py + sin(ba).toFloat() * r * len),
                        strokeWidth = sw * 0.85f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        drawCircle(color = color, radius = sw * 1.1f, center = c)
    }
}

/** 第 [i] 个雪片 / 元素的确定性伪随机数（0..1），保证每帧位置稳定、可复现。 */
private fun rand(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}
