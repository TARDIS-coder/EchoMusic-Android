package com.echomusic.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.Tab
import com.echomusic.android.ui.theme.WinterTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * 冬日主题的雪景：冰月、极光辉带、三层雪丘与冰晶闪点。
 * 只用 Canvas 绘制，闪烁动画在绘制阶段读取，不触发重组；背景 / 头图 / 空态共用同一套画面语言。
 */
@Composable
fun WinterScene(
    modifier: Modifier = Modifier,
    showHills: Boolean = true,
    starCount: Int = 9,
) {
    val transition = rememberInfiniteTransition(label = "winter-scene")
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "winter-scene-twinkle",
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        // 冰月：右上角柔和月晕 + 实心月轮
        val moon = Offset(w * 0.82f, h * 0.20f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    Color(0xFFCFE9FF).copy(alpha = 0.42f),
                    Color.Transparent,
                ),
                center = moon,
                radius = s * 0.44f,
            ),
            radius = s * 0.44f,
            center = moon,
        )
        drawCircle(color = WinterTheme.Moon.copy(alpha = 0.95f), radius = s * 0.07f, center = moon)
        // 极光：两道淡蓝弧带
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF9FD3FF).copy(alpha = 0.28f),
                    Color(0xFFB7E8FF).copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.45f),
            ),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(-w * 0.15f, -h * 0.35f),
            size = Size(w * 1.3f, h * 0.9f),
            style = Stroke(width = s * 0.035f, cap = StrokeCap.Round),
        )
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFB9E3FF).copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.6f),
            ),
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(-w * 0.05f, -h * 0.42f),
            size = Size(w * 1.25f, h * 0.95f),
            style = Stroke(width = s * 0.014f, cap = StrokeCap.Round),
        )
        // 冰晶闪点
        for (i in 0 until starCount) {
            val fx = 0.06f + 0.82f * winterRand(i + 3, 11)
            val fy = 0.05f + 0.42f * winterRand(i + 3, 13)
            val tw = 0.45f + 0.55f * sin(twinkle * TAU + i * 1.7f)
            winterSparkle(
                color = Color.White.copy(alpha = 0.32f + 0.5f * tw),
                center = Offset(w * fx, h * fy),
                radius = s * (0.006f + 0.008f * winterRand(i + 3, 17)),
            )
        }
        if (showHills) {
            winterHill(w, h, h * 0.74f, h * 0.055f, 0.4f, listOf(Color(0xFFE4F2FF), Color(0xFFCBE4FB)))
            winterHill(w, h, h * 0.83f, h * 0.045f, 2.2f, listOf(Color(0xFFF4FAFF), Color(0xFFDDEEFF)))
            winterHill(w, h, h * 0.92f, h * 0.032f, 4.0f, listOf(Color.White, Color(0xFFEBF6FF)))
        }
    }
}

private fun DrawScope.winterHill(w: Float, h: Float, baseY: Float, amp: Float, phase: Float, colors: List<Color>) {
    val path = Path()
    path.moveTo(-2f, h + 2f)
    path.lineTo(-2f, baseY)
    val steps = 44
    for (i in 0..steps) {
        val u = i.toFloat() / steps
        val x = w * u
        val y = baseY + sin(u * TAU * 1.25f + phase) * amp + sin(u * TAU * 3.1f + phase * 1.7f) * amp * 0.35f
        path.lineTo(x, y)
    }
    path.lineTo(w + 2f, h + 2f)
    path.close()
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = colors,
            startY = baseY - amp,
            endY = h,
        ),
    )
}

private fun DrawScope.winterSparkle(color: Color, center: Offset, radius: Float) {
    val inner = radius * 0.26f
    val path = Path()
    val pts = listOf(
        Offset(0f, -radius), Offset(inner, -inner), Offset(radius, 0f), Offset(inner, inner),
        Offset(0f, radius), Offset(-inner, inner), Offset(-radius, 0f), Offset(-inner, -inner),
    )
    pts.forEachIndexed { i, p ->
        if (i == 0) path.moveTo(center.x + p.x, center.y + p.y) else path.lineTo(center.x + p.x, center.y + p.y)
    }
    path.close()
    drawPath(path, color)
}

private const val TAU = 6.2831855f

private fun winterRand(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}

/** 冬日主题的全局背景：冰蓝渐变 + 雪景（冰月 / 极光 / 雪丘 / 冰晶）。 */
@Composable
fun WinterBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(WinterTheme.Gradient)),
    ) {
        WinterScene(Modifier.fillMaxSize(), showHills = true, starCount = 12)
    }
}

/** 冬日主题的圆形雪纹按钮（返回 / 搜索 / 头图右侧操作共用）。 */
@Composable
fun WinterCircleButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape, clip = false, ambientColor = Color(0x551C4A7D), spotColor = Color(0x331C4A7D))
            .background(Color.White.copy(alpha = 0.86f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.95f), CircleShape)
            .snowCap(CircleShape, seed = 7, intensity = 0.55f)
            .clip(CircleShape)
            .focusRing(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = WinterTheme.Ink,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

/**
 * 冬日的底部导航：结霜玻璃条 + 顶部积雪，选中项是一枚冰蓝胶囊（带雪花标），
 * 不跟随「底栏风格」设置；与默认底栏、白猫日和底栏是三套独立实现。
 */
@Composable
fun WinterNavBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(66.dp)
                .shadow(
                    10.dp,
                    shape,
                    clip = false,
                    ambientColor = Color(0x401C4A7D),
                    spotColor = Color(0x301C4A7D),
                )
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2FFFFFF), Color(0xE0EAF6FF), Color(0xD9D8ECFF)),
                    ),
                    shape,
                )
                .border(1.dp, Color.White.copy(alpha = 0.95f), shape)
                .snowCap(shape, seed = 41, intensity = 0.9f)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Tab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (active) {
                                Brush.verticalGradient(listOf(Color(0xFFCCE6FF), Color(0xFFA9D4FA)))
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = if (active) Color.White.copy(alpha = 0.9f) else Color.Transparent,
                            shape = RoundedCornerShape(18.dp),
                        )
                        .focusRing(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // 选中项的图标换成雪花；未选中沿用各 tab 原图标
                    if (active) {
                        WinterMark(size = 20.dp, color = WinterTheme.IceDeep, strokeWidth = 1.5.dp)
                    } else {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = WinterTheme.InkSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = tab.label,
                        style = TextStyle(
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) WinterTheme.IceDeep else WinterTheme.InkSecondary,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 冬日的迷你播放器：结霜玻璃卡 + 顶部积雪，封面右下角带雪花徽章，
 * 底部是冰蓝进度条，上/下一首与圆形播放键沿用原有交互。
 */
@Composable
fun WinterMiniPlayer(
    playback: PlaybackController,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by playback.state.collectAsStateWithLifecycle()
    val pos by playback.positionMs.collectAsStateWithLifecycle()
    val song = state.current ?: return
    val duration = state.durationMs
    val progress = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shown = dragFraction ?: progress
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, clip = false, ambientColor = Color(0x40204A7A), spotColor = Color(0x301C4A7D))
            .background(
                Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE6EDF7FF))),
                shape,
            )
            .border(1.dp, Color.White.copy(alpha = 0.95f), shape)
            .snowCap(shape, seed = 17, intensity = 0.8f)
            .clip(shape)
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 8.dp, top = 11.dp, bottom = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box {
                CoverImage(song.coverUrl, Modifier.size(48.dp), RoundedCornerShape(14.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(20.dp)
                        .background(Color.White, CircleShape)
                        .border(1.dp, Color(0xFFCFE4FA), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    WinterMark(size = 11.dp, color = WinterTheme.IceDeep, strokeWidth = 1.1.dp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.name,
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = WinterTheme.Ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = song.singer.ifBlank { "未知歌手" },
                    style = TextStyle(fontSize = 11.sp, color = WinterTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { playback.previous() },
                    modifier = Modifier.size(32.dp).focusRing(CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "上一首",
                        tint = WinterTheme.InkSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(3.dp, CircleShape, clip = false, ambientColor = Color(0x552E7BC4), spotColor = Color(0x552E7BC4))
                        .background(Brush.verticalGradient(listOf(Color(0xFF5EA9E4), Color(0xFF2E7BC4))), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        .focusRing(CircleShape)
                        .clickable { playback.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        state.isBuffering -> CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                        state.isPlaying -> Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "暂停",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                        else -> PlayTriangle(color = Color.White, size = 13.dp)
                    }
                }
                IconButton(
                    onClick = { playback.next() },
                    enabled = state.hasNext,
                    modifier = Modifier.size(32.dp).focusRing(CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "下一首",
                        tint = if (state.hasNext) WinterTheme.InkSecondary else WinterTheme.Ice.copy(alpha = 0.5f),
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = Format.time((duration * shown).toLong()),
                style = TextStyle(fontSize = 9.sp, color = WinterTheme.InkSecondary),
                maxLines = 1,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(18.dp)
                    .pointerInput(duration) {
                        if (duration <= 0L) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val width = size.width.toFloat()
                            var fraction = (down.position.x / width).coerceIn(0f, 1f)
                            dragFraction = fraction
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                fraction = (change.position.x / width).coerceIn(0f, 1f)
                                dragFraction = fraction
                                change.consume()
                                if (!change.pressed) break
                            }
                            playback.seekTo((duration * fraction).toLong())
                            dragFraction = null
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFC6DDF4)),
                )
                if (shown > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(shown)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF8EC6F5), Color(0xFF2E7BC4)))),
                    )
                }
                Box(
                    modifier = Modifier
                        .offset(x = (maxWidth - 8.dp) * shown)
                        .size(if (dragFraction != null) 12.dp else 8.dp)
                        .background(WinterTheme.IceDeep, CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                )
            }
            Text(
                text = if (duration > 0) Format.time(duration) else "--:--",
                style = TextStyle(fontSize = 9.sp, color = WinterTheme.InkSecondary),
                maxLines = 1,
            )
        }
    }
}

/**
 * 冬日的页面头图：结霜玻璃卡 + 顶部积雪，右侧是雪地少女插画，
 * 标题前带雪花标；用于全部二级页面，替代默认的玻璃胶囊顶栏。
 */
@Composable
fun WinterPageHero(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    height: Dp = 124.dp,
    tag: String = "WINTER EDITION",
    art: Int = R.drawable.anime_blue_snow,
    onBack: (() -> Unit)? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backDescription: String = "返回",
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(height)
            .shadow(8.dp, shape, clip = false, ambientColor = Color(0x331C4A7D), spotColor = Color(0x221C4A7D))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFFD5E9FF), Color(0xFFF2F9FF), Color(0xFFDDEEFF))))
            .snowCap(shape, seed = 5, intensity = 0.9f),
    ) {
        Image(
            painter = painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.62f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFFF4FAFF).copy(alpha = 0.98f),
                        0.40f to Color(0xFFF4FAFF).copy(alpha = 0.92f),
                        0.68f to Color(0xFFF4FAFF).copy(alpha = 0.28f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        if (onBack != null) {
            WinterCircleButton(
                icon = backIcon,
                description = backDescription,
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp),
            )
        }
        if (trailing != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp, top = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.86f))
                    .border(1.dp, Color.White.copy(alpha = 0.95f), RoundedCornerShape(50))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .fillMaxWidth(0.68f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WinterMark(size = 13.dp, color = WinterTheme.IceDeep, strokeWidth = 1.2.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = tag,
                    style = TextStyle(
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                        color = WinterTheme.IceDeep,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = WinterTheme.Ink,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 10.5.sp, lineHeight = 14.sp, color = WinterTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
