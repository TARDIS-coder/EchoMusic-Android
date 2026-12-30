package com.echomusic.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 主界面（磨砂玻璃）用到的小构件：波形、播放三角、虚线分隔。
 * 形状与参考设计 index.html 里的 .waveform / .play-triangle / .story-divider 对应。
 */
@Composable
fun Waveform(
    color: Color,
    playing: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    height: Dp = 16.dp,
) {
    val static = listOf(0.55f, 1f, 0.40f, 0.75f)
    val phase = if (playing) {
        val transition = rememberInfiniteTransition(label = "waveform")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1100, easing = LinearEasing)),
            label = "waveform-phase",
        )
        value
    } else {
        0f
    }
    Row(
        modifier = modifier.height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(barCount) { i ->
            val ratio = if (playing) {
                // 播放时四根柱子错相位起伏，暂停时回到设计稿的固定比例
                0.35f + 0.65f * abs(sin((phase + i * 0.23f) * PI)).toFloat()
            } else {
                static[i % static.size]
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(height * ratio.coerceIn(0.12f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

/** 实心播放三角（参考设计的 .play-triangle）。 */
@Composable
fun PlayTriangle(color: Color, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Canvas(modifier = modifier.size(width = size * 0.86f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, h / 2f)
            lineTo(0f, h)
            close()
        }
        drawPath(path, color)
    }
}

/** 虚线分隔（参考设计的 .story-divider）。 */
@Composable
fun DashLine(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(1.5.dp)) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f),
        )
    }
}
