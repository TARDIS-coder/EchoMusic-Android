package com.echomusic.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.echomusic.android.core.UpdateCardSpec
import com.echomusic.android.core.UpdateInfo
import com.echomusic.android.ui.theme.GlassColors

/**
 * 重大更新独立卡片（更新协议 v1 的原生渲染器）。
 *
 * 版式与旧的「版本海报」不同：深色全幅渐变 + 轨道 / 极光 / 星点 / 雪花装饰 + 眉题 + 大版本号 +
 * 标题 / 副标题 + 最多三条亮点 + 底部元信息。卡片内容全部来自 [UpdateCardSpec]，
 * 模板决定默认配色，远程 accent / background / ornament / animation 可覆盖；
 * 没有远程配置时由内置 milestone-aurora 模板兜底。
 */
@Composable
fun MajorUpdateCard(
    g: GlassColors,
    info: UpdateInfo,
    card: UpdateCardSpec,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)
    val template = card.template
    val defaultColors = when (template) {
        "milestone-frost" -> listOf(Color(0xFF061A2E), Color(0xFF0B3D63), Color(0xFF1D7A9E))
        "milestone-ember" -> listOf(Color(0xFF210A0C), Color(0xFF6A1E1E), Color(0xFFB45A28))
        else -> listOf(Color(0xFF090D27), Color(0xFF2A1C62), Color(0xFF0B5C89))
    }
    val bgColors = if (card.backgroundColors.size >= 2) card.backgroundColors.take(3) else defaultColors
    val defaultAccents = when (template) {
        "milestone-frost" -> listOf(Color(0xFF9DE6FF), Color(0xFFD6F4FF), Color(0xFF66BFFF))
        "milestone-ember" -> listOf(Color(0xFFFFC777), Color(0xFFFF8B70), Color(0xFFFFE0A8))
        else -> listOf(Color(0xFFA6B4FF), Color(0xFFE0A7FF), Color(0xFF7CDFFF))
    }
    val accents = if (card.accent.isNotEmpty()) card.accent else defaultAccents
    val accent = accents.first()
    val ink = Color.White

    val transition = rememberInfiniteTransition(label = "major-update-card")
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "major-orbit",
    )

    Box(
        modifier = modifier
            .width(width)
            .heightIn(min = width * 1.34f)
            .clip(shape)
            .background(Brush.linearGradient(bgColors))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ink.copy(alpha = 0.46f),
                        accent.copy(alpha = 0.20f),
                        ink.copy(alpha = 0.12f),
                    ),
                ),
                shape = shape,
            ),
    ) {
        if (card.backgroundImage.isNotBlank()) {
            AsyncImage(
                model = card.backgroundImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 0.56f },
            )
        }
        // 统一压暗底图 / 渐变，保证任何远程配色下白色文字都能读清
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.08f),
                        0.52f to Color.Black.copy(alpha = card.backgroundDim.coerceIn(0f, 1f) * 0.45f),
                        1f to Color.Black.copy(alpha = 0.46f),
                    ),
                ),
        )

        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val px = 1.dp.toPx()
            // 两团模板色柔光（所有模板都带）
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accents[0].copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.12f),
                    radius = w * 0.70f,
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.86f, h * 0.12f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf((accents.getOrElse(1) { accent }).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.04f, h * 0.86f),
                    radius = w * 0.62f,
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.04f, h * 0.86f),
            )

            when (card.ornament) {
                "orbit" -> {
                    rotate(orbit, pivot = Offset(w * 0.84f, h * 0.26f)) {
                        listOf(0.27f to 0.12f, 0.40f to 0.16f, 0.54f to 0.08f).forEach { (rx, alpha) ->
                            drawOval(
                                color = accent.copy(alpha = alpha),
                                topLeft = Offset(w * 0.84f - w * rx, h * 0.26f - w * rx * 0.40f),
                                size = Size(w * rx * 2f, w * rx * 0.80f),
                                style = Stroke(width = 1.1f * px),
                            )
                        }
                    }
                    drawCircle(color = accent.copy(alpha = 0.92f), radius = w * 0.036f, center = Offset(w * 0.86f, h * 0.10f))
                    drawCircle(color = ink.copy(alpha = 0.72f), radius = w * 0.012f, center = Offset(w * 0.70f, h * 0.33f))
                }
                "snow" -> {
                    val points = listOf(
                        0.14f to 0.16f, 0.28f to 0.08f, 0.52f to 0.14f, 0.76f to 0.09f,
                        0.90f to 0.22f, 0.18f to 0.38f, 0.66f to 0.30f, 0.86f to 0.44f,
                        0.34f to 0.52f, 0.10f to 0.72f, 0.56f to 0.64f, 0.78f to 0.74f,
                    )
                    points.forEachIndexed { i, (x, y) ->
                        val r = (if (i % 3 == 0) 2.8f else 1.8f) * px
                        drawCircle(ink.copy(alpha = if (i % 2 == 0) 0.62f else 0.34f), radius = r, center = Offset(w * x, h * y))
                    }
                }
                "constellation" -> {
                    val points = listOf(
                        Offset(w * 0.10f, h * 0.16f), Offset(w * 0.30f, h * 0.10f),
                        Offset(w * 0.46f, h * 0.24f), Offset(w * 0.68f, h * 0.12f),
                        Offset(w * 0.88f, h * 0.28f), Offset(w * 0.74f, h * 0.44f),
                        Offset(w * 0.90f, h * 0.58f),
                    )
                    for (i in 0 until points.lastIndex) {
                        drawLine(ink.copy(alpha = 0.16f), points[i], points[i + 1], strokeWidth = 1f * px)
                    }
                    points.forEachIndexed { i, p ->
                        drawCircle(accent.copy(alpha = 0.78f), radius = (if (i == 2 || i == 4) 3.6f else 2.2f) * px, center = p)
                    }
                }
                else -> {
                    // aurora-rings：右上同心细环 + 弧光
                    val cx = w * 1.02f
                    val cy = h * 0.22f
                    listOf(0.32f to 0.22f, 0.46f to 0.14f, 0.62f to 0.08f).forEach { (r, alpha) ->
                        drawCircle(
                            color = accent.copy(alpha = alpha),
                            radius = w * r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.2f * px),
                        )
                    }
                    drawArc(
                        color = ink.copy(alpha = 0.34f),
                        startAngle = 20f + orbit * 0.16f,
                        sweepAngle = 76f,
                        useCenter = false,
                        topLeft = Offset(cx - w * 0.39f, cy - w * 0.39f),
                        size = Size(w * 0.78f, w * 0.78f),
                        style = Stroke(width = 2.2f * px),
                    )
                }
            }

            // 左上斜向玻璃高光
            val sheen = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.70f, 0f)
                lineTo(0f, h * 0.44f)
                close()
            }
            drawPath(
                path = sheen,
                brush = Brush.linearGradient(
                    colors = listOf(ink.copy(alpha = 0.15f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(w * 0.60f, h * 0.38f),
                ),
            )
            // 稀疏星芒
            listOf(
                Offset(w * 0.18f, h * 0.24f) to 0.9f,
                Offset(w * 0.78f, h * 0.52f) to 0.6f,
                Offset(w * 0.38f, h * 0.68f) to 0.45f,
            ).forEach { (c, k) ->
                drawCircle(ink.copy(alpha = 0.48f * k + 0.12f), radius = 2.2f * px * k + 1f * px, center = c)
            }
        }

        Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
            // 品牌 + 重大版本徽标
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Frostune",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink.copy(alpha = 0.9f), letterSpacing = 0.5.sp),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .widthIn(max = 148.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ink.copy(alpha = 0.14f))
                        .border(1.dp, ink.copy(alpha = 0.28f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = card.badge.ifBlank { "重大版本" },
                        style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = ink, letterSpacing = 1.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            val eyebrow = card.eyebrow.ifBlank { "FROSTUNE MAJOR UPDATE" }
            Text(
                text = eyebrow.uppercase(),
                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = accent, letterSpacing = 2.2.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val versionText = card.version.ifBlank { info.versionName.ifBlank { "v${info.versionCode}" } }
            val versionSize = when {
                versionText.length > 9 -> 38.sp
                versionText.length > 6 -> 46.sp
                else -> 58.sp
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = versionText,
                style = TextStyle(fontSize = versionSize, lineHeight = versionSize * 1.08f, fontWeight = FontWeight.Bold, color = ink, letterSpacing = (-1).sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(accents)),
            )
            if (card.headline.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = card.headline,
                    style = TextStyle(fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, color = ink, letterSpacing = 0.2.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (card.subline.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = card.subline,
                    style = TextStyle(fontSize = 12.5.sp, lineHeight = 19.sp, color = ink.copy(alpha = 0.76f), letterSpacing = 0.2.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (card.highlights.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    card.highlights.take(3).forEachIndexed { index, line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(accents[index % accents.size]),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = line,
                                style = TextStyle(fontSize = 11.5.sp, lineHeight = 16.sp, color = ink.copy(alpha = 0.90f)),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = ink.copy(alpha = 0.13f))
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val meta = buildList {
                    if (info.publishedAt.isNotBlank()) add(info.publishedAt)
                    add("code ${info.versionCode}")
                }
                meta.forEach { label ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ink.copy(alpha = 0.10f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = label,
                            style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = ink.copy(alpha = 0.72f), letterSpacing = 0.4.sp),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "MAJOR RELEASE",
                    style = TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 1.2.sp),
                    maxLines = 1,
                )
            }
        }
    }
}
