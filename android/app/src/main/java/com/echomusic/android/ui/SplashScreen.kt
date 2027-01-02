package com.echomusic.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.R
import com.echomusic.android.ui.components.AnimePill
import com.echomusic.android.ui.components.AnimeTitleFont
import com.echomusic.android.ui.components.WinterMark
import com.echomusic.android.ui.components.WinterScene
import com.echomusic.android.ui.theme.AnimeBackdrop
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.WinterTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * 启动动画（2.1.1）：参考稿「Logo 轨道动效还原.html」的轨道动画用 Compose 原生 Canvas 重画，
 * 配色改成跟随当前主题（主题色 / 玻璃令牌 / 冬日冰雪配色），环绕动画结束后在中心弹出一枚圆形应用图标。
 *
 * 时间轴（秒，总长 [SPLASH_DURATION] = 3.30）：
 * 1. 0.00–0.34 中心粗圆环淡入（半径 290→210 单位，环宽 12→16 单位）；
 * 2. 0.34–1.62 圆环收紧成粗环（半径 →82、环宽 →28）；
 * 3. 0.36–1.78 立体倾斜椭圆轨道上的彗星弧（粗彩色 + 淡色幽灵弧 + 两颗白色火花点），
 *    绕 4.45 圈并随进度收紧到环边；颜色从「主题色偏紫 → 主题色 → 主题色偏靛 → 主题色偏青」渐变；
 * 4. 1.66–1.98 一枚青色光点从右上方蓄力再猛然撞向中心（拉伸 + 拖影），
 *    1.98 撞击：圆环后坐 / 弹性放大 / 闪光，冲击波双环 + 放射火花，光点挤压回弹；
 * 5. 1.74–2.90 圆环先开缺口、再收成右半圆并顺时针转到 12 点→6 点位置（同时淡出），
 *    两道同心扫光弧（主题色渐变 + 淡色幽灵）绕着中心收尾；
 * 6. 2.02–2.52 圆形应用图标（[R.drawable.ic_launcher_full] 裁圆）带回弹放大 + 主题色柔光出现；
 * 7. 2.92–3.30 整屏淡出，收尾后回调 [onFinished]。
 * 8. 为避免主界面首次组合 / 绘制拖慢启动动画：启动页先独立播放，到 2.92 秒淡出起点时调用
 *    [onFadeReady] 让宿主开始组合主界面，并等待 [contentReady] 变为 true 后才继续淡出。
 *
 * 所有动画值都在绘制阶段（Canvas 的 onDraw / graphicsLayer 的 lambda）读取，每帧只重绘不重组。
 * 背景柔光预先缓存（drawWithCache），不会每帧重建径向渐变。
 */
@Composable
fun SplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    contentReady: Boolean = true,
    onFadeReady: () -> Unit = {},
) {
    if (LocalAnime.current) {
        AnimeSplashOverlay(
            onFinished = onFinished,
            modifier = modifier,
            contentReady = contentReady,
            onFadeReady = onFadeReady,
        )
        return
    }
    if (LocalWinter.current) {
        WinterSplashOverlay(
            onFinished = onFinished,
            modifier = modifier,
            contentReady = contentReady,
            onFadeReady = onFadeReady,
        )
        return
    }
    val g = LocalGlassColors.current
    val scheme = MaterialTheme.colorScheme
    // 主题配色：主色作为轨道主色，两端各偏紫 / 偏青一点（参考稿的 紫→靛→青 色带）
    val c0 = lerp(scheme.primary, Color(0xFFAA0AF0), 0.45f)
    val c1 = scheme.primary
    val c2 = lerp(scheme.primary, Color(0xFF4078F7), 0.40f)
    val c3 = lerp(scheme.primary, Color(0xFF189FFB), 0.55f)
    val ink = g.ink
    val ghost = g.inkSecondary

    var t by remember { mutableFloatStateOf(0f) }
    val latestContentReady by rememberUpdatedState(contentReady)
    val latestOnFadeReady by rememberUpdatedState(onFadeReady)
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var clockStart = start
        var holdingAtFade = false
        var fadeSignalSent = false
        while (true) {
            val now = withFrameNanos { it }
            if (holdingAtFade) {
                if (!latestContentReady) {
                    t = SPLASH_FADE_START
                    continue
                }
                // 从淡出起点继续计时；等待主界面就绪的时间不算进动画，避免淡出被时间追着跳完。
                clockStart = now - (SPLASH_FADE_START * 1_000_000_000f).toLong()
                holdingAtFade = false
            }
            val elapsed = (now - clockStart) / 1_000_000_000f
            if (!holdingAtFade && elapsed >= SPLASH_FADE_START && !latestContentReady) {
                holdingAtFade = true
                t = SPLASH_FADE_START
                if (!fadeSignalSent) {
                    fadeSignalSent = true
                    latestOnFadeReady()
                }
                continue
            }
            if (elapsed >= SPLASH_DURATION) {
                t = SPLASH_DURATION
                break
            }
            t = elapsed
        }
        onFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = splashFade(t) }
            .background(Brush.verticalGradient(g.gradient)),
    ) {
        // 用最短边当基准单位，比例与参考稿（1080 画布）一致
        val unitDp = minOf(maxWidth, maxHeight) / 1080f
        val iconSize = unitDp * 190f
        val aurora = g.aurora
        // 固定柔光背景：与时间无关，放在单独节点里只绘制一次；径向渐变在 drawWithCache 中缓存。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val unit = min(size.width, size.height) / 1080f
                    val glowR = 820f * unit
                    val centers = List(aurora.size) { i ->
                        Offset(
                            x = cx + AURORA_OFFSET_X[i % AURORA_OFFSET_X.size] * size.width * 0.7f,
                            y = cy + AURORA_OFFSET_Y[i % AURORA_OFFSET_Y.size] * size.height * 0.42f,
                        )
                    }
                    val brushes = List(aurora.size) { i ->
                        Brush.radialGradient(
                            colors = listOf(
                                aurora[i].copy(alpha = 0.42f),
                                aurora[i].copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                            center = centers[i],
                            radius = glowR * 0.9f,
                        )
                    }
                    onDrawBehind {
                        for (i in brushes.indices) {
                            drawCircle(
                                brush = brushes[i],
                                radius = glowR * 0.9f,
                                center = centers[i],
                            )
                        }
                    }
                },
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSplashScene(
                t = t,
                ink = ink,
                ghost = ghost,
                c0 = c0,
                c1 = c1,
                c2 = c2,
                c3 = c3,
            )
        }
        // 圆形应用图标（环绕结束后弹出）
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(iconSize)
                .graphicsLayer {
                    val a = splashIconAlpha(t)
                    alpha = a
                    val s = splashIconScale(t)
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(g.glassBgStrong),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_full),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.6.dp, Color.White.copy(alpha = 0.55f), CircleShape),
            )
        }
    }
}

/**
 * 白猫日和的启动画面：紫发猫耳少女全屏插画 + 日和标题。
 * 时间轴与淡出交接完全沿用 [SplashOverlay]：仍会在 [SPLASH_FADE_START] 时通知宿主开始组合主界面，
 * 并等待 [contentReady] 后才继续淡出，因此不会破坏上一轮修好的首帧交接。
 */
@Composable
private fun AnimeSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    contentReady: Boolean = true,
    onFadeReady: () -> Unit = {},
) {
    var t by remember { mutableFloatStateOf(0f) }
    val latestContentReady by rememberUpdatedState(contentReady)
    val latestOnFadeReady by rememberUpdatedState(onFadeReady)
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var clockStart = start
        var holdingAtFade = false
        var fadeSignalSent = false
        while (true) {
            val now = withFrameNanos { it }
            if (holdingAtFade) {
                if (!latestContentReady) {
                    t = SPLASH_FADE_START
                    continue
                }
                clockStart = now - (SPLASH_FADE_START * 1_000_000_000f).toLong()
                holdingAtFade = false
            }
            val elapsed = (now - clockStart) / 1_000_000_000f
            if (!holdingAtFade && elapsed >= SPLASH_FADE_START && !latestContentReady) {
                holdingAtFade = true
                t = SPLASH_FADE_START
                if (!fadeSignalSent) {
                    fadeSignalSent = true
                    latestOnFadeReady()
                }
                continue
            }
            if (elapsed >= SPLASH_DURATION) {
                t = SPLASH_DURATION
                break
            }
            t = elapsed
        }
        onFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = splashFade(t) }
            .background(Brush.verticalGradient(AnimeTheme.Gradient)),
    ) {
        AnimeBackdrop(Modifier.fillMaxSize())
        // 主视觉：紫发猫耳少女，缓慢放大进入
        Image(
            painter = painterResource(R.drawable.anime_purple_neko),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = (t / 1.1f).coerceIn(0f, 1f)
                    alpha = p
                    val s = 1.06f - 0.06f * p
                    scaleX = s
                    scaleY = s
                },
        )
        // 上下奶白渐隐：让标题一直可读，同时保留画面的柔和感
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to AnimeTheme.Paper.copy(alpha = 0.18f),
                        0.50f to Color.Transparent,
                        0.74f to AnimeTheme.Paper.copy(alpha = 0.62f),
                        1f to AnimeTheme.Paper.copy(alpha = 0.98f),
                    ),
                ),
        )
        // 左上角小标
        AnimePill(
            text = "FROSTUNE · MUSIC DIARY",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 64.dp)
                .graphicsLayer {
                    alpha = ((t - 0.30f) / 0.5f).coerceIn(0f, 1f)
                },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "白猫日和",
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = AnimeTitleFont,
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = AnimeTheme.Ink,
                ),
                modifier = Modifier.graphicsLayer {
                    val p = ((t - 0.45f) / 0.7f).coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * 18.dp.toPx()
                },
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "今天也要好好听歌",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 13.sp,
                    letterSpacing = 2.4.sp,
                    color = AnimeTheme.BlueDeep,
                    fontWeight = FontWeight.SemiBold,
                ),
                modifier = Modifier.graphicsLayer {
                    alpha = ((t - 0.60f) / 0.7f).coerceIn(0f, 1f)
                },
            )
            Spacer(Modifier.height(20.dp))
            // 进度条：细线随启动时间推进
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(3.dp)
                    .background(AnimeTheme.Line, CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((t / SPLASH_FADE_START).coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(AnimeTheme.BlueDeep, CircleShape),
                )
            }
        }
    }
}

/**
 * 冬日启动画面：雪景（冰月 / 极光 / 雪丘）+ 中央大雪花 + 冬日标题。
 * 与白猫日和一致，沿用 [SplashOverlay] 的 3.30s 时间轴与 2.92s 淡出交接。
 */
@Composable
private fun WinterSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    contentReady: Boolean = true,
    onFadeReady: () -> Unit = {},
) {
    var t by remember { mutableFloatStateOf(0f) }
    val latestContentReady by rememberUpdatedState(contentReady)
    val latestOnFadeReady by rememberUpdatedState(onFadeReady)
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var clockStart = start
        var holdingAtFade = false
        var fadeSignalSent = false
        while (true) {
            val now = withFrameNanos { it }
            if (holdingAtFade) {
                if (!latestContentReady) {
                    t = SPLASH_FADE_START
                    continue
                }
                clockStart = now - (SPLASH_FADE_START * 1_000_000_000f).toLong()
                holdingAtFade = false
            }
            val elapsed = (now - clockStart) / 1_000_000_000f
            if (!holdingAtFade && elapsed >= SPLASH_FADE_START && !latestContentReady) {
                holdingAtFade = true
                t = SPLASH_FADE_START
                if (!fadeSignalSent) {
                    fadeSignalSent = true
                    latestOnFadeReady()
                }
                continue
            }
            if (elapsed >= SPLASH_DURATION) {
                t = SPLASH_DURATION
                break
            }
            t = elapsed
        }
        onFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = splashFade(t) }
            .background(Brush.verticalGradient(WinterTheme.Gradient)),
    ) {
        WinterScene(Modifier.fillMaxSize(), showHills = true, starCount = 14)
        val localDensity = LocalDensity.current
        val hPx = with(localDensity) { maxHeight.toPx() }
        // 大片雪花从顶部飘落（30 片：大小 / 速度 / 摆幅 / 透明度各不相同）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val s = minOf(w, h)
            for (i in 0 until 30) {
                val baseX = winterRand(i, 1)
                val phase = winterRand(i, 2)
                val speed = 0.26f + winterRand(i, 3) * 0.34f
                val radius = s * (0.022f + 0.030f * winterRand(i, 4))
                val swing = s * (0.02f + 0.05f * winterRand(i, 5))
                val cycle = ((t * speed + phase) % 1f + 1f) % 1f
                val y = -radius * 2f + cycle * (h + radius * 4f)
                val x = baseX * w + sin(t * 2.1f + phase * 6.28f) * swing
                val alpha = 0.30f + 0.55f * winterRand(i, 6)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha * 0.55f), Color.Transparent),
                        center = Offset(x, y),
                        radius = radius * 2.4f,
                    ),
                    radius = radius * 2.4f,
                    center = Offset(x, y),
                )
                drawWinterFlake(
                    center = Offset(x, y),
                    radius = radius,
                    color = Color.White.copy(alpha = alpha),
                    strokeWidth = radius * 0.16f,
                )
            }
        }
        // 主角雪花：从上方落到正中央，随后翻转 360°，中途变成应用图标
        val heroFlip = ((t - 1.25f) / 0.72f).coerceIn(0f, 1f)
        val heroEase = heroFlip * heroFlip * (3f - 2f * heroFlip)
        val heroRotation = heroEase * 360f
        val fall = (t / 1.15f).coerceIn(0f, 1f)
        val fallEase = 1f - (1f - fall) * (1f - fall)
        val heroAppear = (t / 0.28f).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(140.dp)
                .graphicsLayer {
                    translationY = (1f - fallEase) * (-0.46f) * hPx
                    rotationY = heroRotation
                    cameraDistance = 12f * density
                    alpha = heroAppear
                    val base = 0.70f + 0.30f * fallEase
                    val flipLift = 1f + 0.08f * sin(PI.toFloat() * heroFlip)
                    scaleX = base * flipLift
                    scaleY = base * flipLift
                },
            contentAlignment = Alignment.Center,
        ) {
            if (heroRotation < 180f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.42f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                            center = center,
                            radius = r * 1.6f,
                        ),
                        radius = r * 1.6f,
                        center = center,
                    )
                    drawWinterFlake(
                        center = center,
                        radius = r,
                        color = WinterTheme.IceDeep,
                        strokeWidth = r * 0.14f,
                    )
                }
            } else {
                // 翻到背面（≥180°）后换成应用图标
                Image(
                    painter = painterResource(R.drawable.ic_launcher_full),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
        }
        // 图标落定后的两圈扩散雪环
        val ringT = ((t - 1.85f) / 0.9f).coerceIn(0f, 1f)
        if (ringT > 0f && ringT < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseR = with(localDensity) { 70.dp.toPx() }
                for (k in 0..1) {
                    val rt = ((ringT - k * 0.18f) / (1f - k * 0.18f)).coerceIn(0f, 1f)
                    if (rt <= 0f) continue
                    val r = baseR * (1f + rt * 1.4f)
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - rt) * 0.7f),
                        radius = r,
                        center = center,
                        style = Stroke(width = with(localDensity) { 3.dp.toPx() } * (1f - rt * 0.5f)),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Frostune",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 34.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = WinterTheme.Ink,
                ),
                modifier = Modifier.graphicsLayer {
                    val p = ((t - 1.95f) / 0.55f).coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * 18.dp.toPx()
                },
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "冬日 · 雪落时也要好好听歌",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 13.sp,
                    letterSpacing = 2.2.sp,
                    color = WinterTheme.IceDeep,
                    fontWeight = FontWeight.SemiBold,
                ),
                modifier = Modifier.graphicsLayer {
                    alpha = ((t - 2.05f) / 0.55f).coerceIn(0f, 1f)
                },
            )
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(3.dp)
                    .background(WinterTheme.FrostDeep, CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((t / SPLASH_FADE_START).coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(WinterTheme.IceDeep, CircleShape),
                )
            }
        }
    }
}

/** 大雪花：六根主枝 + 每枝两对小分叉，用于冬日启动页飘落与翻转。 */
private fun DrawScope.drawWinterFlake(center: Offset, radius: Float, color: Color, strokeWidth: Float) {
    for (k in 0 until 6) {
        val a = k * PI / 3.0
        val dx = cos(a).toFloat() * radius
        val dy = sin(a).toFloat() * radius
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        for (sign in intArrayOf(-1, 1)) {
            val ba = a + sign * 0.9
            val px = center.x + dx * 0.62f
            val py = center.y + dy * 0.62f
            drawLine(
                color = color,
                start = Offset(px, py),
                end = Offset(px + cos(ba).toFloat() * radius * 0.30f, py + sin(ba).toFloat() * radius * 0.30f),
                strokeWidth = strokeWidth * 0.8f,
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(color = color, radius = strokeWidth * 0.9f, center = center)
}

/** 启动页雪花的确定性伪随机（0..1）。 */
private fun winterRand(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}

// ==================== 时间轴（纯函数，单测覆盖） ====================

/** 启动动画总时长（秒）。 */
internal const val SPLASH_DURATION = 3.30f

/** 整屏淡出的起点（秒）；启动页会在这里等待主界面首次布局完成。 */
internal const val SPLASH_FADE_START = 2.92f

/** 撞击时刻（秒）。 */
private const val IMPACT = 1.98f

private val AURORA_OFFSET_X = floatArrayOf(-0.42f, 0.5f, -0.1f)
private val AURORA_OFFSET_Y = floatArrayOf(-0.34f, 0.2f, 0.48f)

private fun prog(t: Float, t0: Float, t1: Float): Float =
    ((t - t0) / (t1 - t0)).coerceIn(0f, 1f)

private fun easeOutCubic(x: Float): Float = 1f - (1f - x).pow(3)

private fun easeInCubic(x: Float): Float = x * x * x

private fun easeInOutCubic(x: Float): Float =
    if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f

private fun easeOutQuart(x: Float): Float = 1f - (1f - x).pow(4)

private fun lerpF(a: Float, b: Float, x: Float): Float = a + (b - a) * x

/** 整屏淡出：2.92 秒前完全显示，3.30 秒完全透明。 */
internal fun splashFade(t: Float): Float =
    1f - easeInOutCubic(prog(t, SPLASH_FADE_START, SPLASH_DURATION))

/** 圆形图标的出现透明度：2.02 秒开始，2.26 秒全显。 */
internal fun splashIconAlpha(t: Float): Float = easeOutCubic(prog(t, 2.02f, 2.26f))

/** 圆形图标的缩放：0.62 → 1，带回弹过冲（easeOutBack，约 2.05 秒处冲到最大）。 */
internal fun splashIconScale(t: Float): Float {
    val p = prog(t, 2.02f, 2.52f)
    val c1 = 1.70158f
    val k = p - 1f
    val back = 1f + (c1 + 1f) * k * k * k + c1 * k * k
    return 0.62f + 0.38f * back
}

/** 轨道彗星的颜色：主题色偏紫 → 主题色 → 偏靛 → 偏青（0.40–1.78 秒）。 */
private fun orbitColor(t: Float, c0: Color, c1: Color, c2: Color, c3: Color): Color {
    val p = prog(t, 0.40f, 1.78f)
    return when {
        p < 0.4f -> lerp(c0, c1, p / 0.4f)
        p < 0.72f -> lerp(c1, c2, (p - 0.4f) / 0.32f)
        else -> lerp(c2, c3, (p - 0.72f) / 0.28f)
    }
}

// ==================== 绘制 ====================

private class OrbitPoint(val x: Float, val y: Float, val z: Float, val scale: Float)

private class SplashSparkSpec(
    val angle: Float,
    val distance: Float,
    val radius: Float,
    /** 0 = ink, 1 = c3, 2 = ink/c3 半混合, 3 = c2 */
    val tint: Int,
)

/** 冲击波火花参数（与时间无关，避免每帧创建 Triple 列表触发 GC）。 */
private val SplashSparks = arrayOf(
    SplashSparkSpec(-2.85f, 148f, 4.5f, 0),
    SplashSparkSpec(-2.30f, 118f, 3.6f, 1),
    SplashSparkSpec(2.72f, 156f, 4.2f, 0),
    SplashSparkSpec(2.15f, 112f, 3.4f, 2),
    SplashSparkSpec(-1.45f, 102f, 3.0f, 3),
    SplashSparkSpec(1.42f, 108f, 3.2f, 1),
    SplashSparkSpec(-0.58f, 94f, 2.8f, 0),
    SplashSparkSpec(0.62f, 96f, 3.0f, 2),
    SplashSparkSpec(3.08f, 168f, 3.5f, 1),
)

/** 倾斜椭圆轨道上的一点：先绕 X 轴倾斜、再绕 Z 轴斜切，最后做轻微透视缩放。 */
private fun projectOrbit(theta: Float, rx: Float, ry: Float, tiltX: Float, rollZ: Float): OrbitPoint {
    val lx = rx * cos(theta)
    val lz = ry * sin(theta)
    val y1 = -lz * sin(tiltX)
    val z1 = lz * cos(tiltX)
    val x2 = lx * cos(rollZ) - y1 * sin(rollZ)
    val y2 = lx * sin(rollZ) + y1 * cos(rollZ)
    val s = 720f / (720f - z1 * 0.45f)
    return OrbitPoint(x2 * s, y2 * s, z1, s)
}

private fun DrawScope.drawSplashScene(
    t: Float,
    ink: Color,
    ghost: Color,
    c0: Color,
    c1: Color,
    c2: Color,
    c3: Color,
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = min(size.width, size.height) / 1080f
    val fade = splashFade(t)

    // ---- 撞击后的物理：圆环后坐 / 弹性放大 / 闪光 ----
    val dtImp = t - IMPACT
    var recoilX = 0f
    var recoilY = 0f
    var scalePop = 1f
    var flash = 0f
    if (dtImp >= 0f && dtImp < 0.72f) {
        val damp = exp(-dtImp * 8.5f)
        recoilX = -sin(dtImp * 26f) * damp * 14f * unit
        recoilY = sin(dtImp * 26f) * damp * 1.4f * unit
        scalePop = 1f + sin(dtImp * 24f) * exp(-dtImp * 7.8f) * 0.085f
        flash = exp(-dtImp * 12f)
    }

    // ---- 1. 中心圆环几何 ----
    var ringAlpha = 1f
    var ringRadius = 82f * unit
    var ringStroke = 28f * unit
    var ringStart = 0f
    var ringSpan = (2f * PI).toFloat()
    if (t < 0.34f) {
        val p = prog(t, 0.10f, 0.34f)
        ringAlpha = easeOutCubic(p)
        ringRadius = lerpF(290f, 210f, easeOutCubic(p)) * unit
        ringStroke = lerpF(12f, 16f, p) * unit
    } else if (t < 1.72f) {
        val p = easeOutCubic(prog(t, 0.34f, 1.62f))
        ringRadius = lerpF(210f, 82f, p) * unit
        ringStroke = lerpF(16f, 28f, p) * unit
    }
    // 撞击前开缺口，撞击后收成右半圆并顺时针旋转
    if (t >= 1.74f) {
        val maxGap = 1.18f
        val full = (2f * PI).toFloat()
        if (t < 2.02f) {
            val gap = maxGap * easeInOutCubic(prog(t, 1.74f, 2.02f))
            ringSpan = full - gap
            ringStart = gap * 0.5f
        } else {
            ringSpan = lerpF(full - maxGap, PI.toFloat(), easeInOutCubic(prog(t, 2.02f, 2.30f)))
            ringStart = lerpF(maxGap * 0.5f, (PI * 1.5).toFloat(), easeInOutCubic(prog(t, 2.02f, 2.90f)))
        }
    }
    // 圆环在图标出现时淡出
    val ringFade = 1f - easeInOutCubic(prog(t, 2.02f, 2.30f))
    val ringVisible = ringAlpha * ringFade

    // ---- 2. 立体轨道参数（0.36–1.78 推进，1.52 后收尾）----
    var primary: OrbitArcSpec? = null
    var ghostArc: OrbitArcSpec? = null
    var spark1: OrbitDotSpec? = null
    var spark2: OrbitDotSpec? = null
    val orbitActive = t >= 0.36f && t <= 1.86f
    if (orbitActive) {
        val pOrbit = prog(t, 0.36f, 1.78f)
        val envIn = easeOutCubic(prog(t, 0.36f, 0.52f))
        val envOut = 1f - easeInCubic(prog(t, 1.52f, 1.82f))
        val orbitAlpha = envIn * envOut
        val shrink = easeInOutCubic(pOrbit)
        val rx = lerpF(315f, 130f, shrink) * unit
        val ry = lerpF(195f, 76f, shrink) * unit
        val tiltX = lerpF(0.55f, 0.40f, pOrbit)
        val rollZ = lerpF(-0.34f, 0.14f, shrink)
        val head = 2.4f + pOrbit * (PI * 4.45).toFloat()
        val span = lerpF(0.45f, 0.92f, sin(pOrbit * PI.toFloat())) * 0.95f
        val col = orbitColor(t, c0, c1, c2, c3)
        primary = OrbitArcSpec(
            rx = rx, ry = ry, tiltX = tiltX, rollZ = rollZ,
            head = head, span = span,
            strokeWidth = lerpF(22f, 16f, pOrbit) * unit,
            color = col,
            alpha = orbitAlpha * 0.98f,
        )
        ghostArc = OrbitArcSpec(
            rx = rx * 1.16f, ry = ry * 1.08f, tiltX = -tiltX * 0.85f, rollZ = rollZ + 0.28f,
            head = head - 2.1f + pOrbit * 0.9f, span = 0.72f,
            strokeWidth = lerpF(12f, 8f, pOrbit) * unit,
            color = ghost,
            alpha = orbitAlpha * 0.42f,
        )
        val sparkAlpha = easeOutCubic(prog(t, 0.60f, 0.80f)) * (1f - easeInCubic(prog(t, 1.50f, 1.80f)))
        spark1 = OrbitDotSpec(
            rx = rx * 1.38f, ry = ry * 1.25f, tiltX = 0.35f, rollZ = -0.25f + pOrbit * 0.4f,
            angle = -0.6f + pOrbit * (PI * 3.1).toFloat(),
            radius = 10f * unit, color = ink, alpha = sparkAlpha * 0.95f,
        )
        spark2 = OrbitDotSpec(
            rx = rx * 0.95f, ry = ry * 1.15f, tiltX = -0.42f, rollZ = 0.45f,
            angle = 2.3f + pOrbit * (PI * 2.4).toFloat(),
            radius = 5.5f * unit, color = lerp(ink, c3, 0.35f), alpha = sparkAlpha * 0.55f,
        )
    }

    // ---- 3. 后层（在圆环后面）----
    ghostArc?.let { drawOrbitArc(cx, cy, it, back = true) }
    primary?.let { drawOrbitArc(cx, cy, it, back = true) }
    spark2?.let { drawOrbitDot(cx, cy, it, back = true) }
    spark1?.let { drawOrbitDot(cx, cy, it, back = true) }

    // ---- 4. 中心圆环 ----
    if (ringVisible * fade > 0.005f) {
        val rr = ringRadius * scalePop
        val stroke = Stroke(width = ringStroke * (1f + flash * 0.14f), cap = StrokeCap.Butt)
        if (flash > 0.01f) {
            // 撞击瞬间的青色外发光（用更宽、更淡的一圈模拟）
            drawArc(
                color = c3.copy(alpha = flash * 0.30f * ringVisible * fade),
                startAngle = Math.toDegrees(ringStart.toDouble()).toFloat(),
                sweepAngle = Math.toDegrees(ringSpan.toDouble()).toFloat(),
                useCenter = false,
                topLeft = Offset(cx + recoilX - rr, cy + recoilY - rr),
                size = androidx.compose.ui.geometry.Size(rr * 2f, rr * 2f),
                style = Stroke(width = stroke.width * 1.9f, cap = StrokeCap.Butt),
            )
        }
        drawArc(
            color = ink.copy(alpha = ringVisible * fade),
            startAngle = Math.toDegrees(ringStart.toDouble()).toFloat(),
            sweepAngle = Math.toDegrees(ringSpan.toDouble()).toFloat(),
            useCenter = false,
            topLeft = Offset(cx + recoilX - rr, cy + recoilY - rr),
            size = androidx.compose.ui.geometry.Size(rr * 2f, rr * 2f),
            style = stroke,
        )
    }

    // ---- 5. 前层（在圆环前面）----
    ghostArc?.let { drawOrbitArc(cx, cy, it, back = false) }
    primary?.let { drawOrbitArc(cx, cy, it, back = false) }
    spark2?.let { drawOrbitDot(cx, cy, it, back = false) }
    spark1?.let { drawOrbitDot(cx, cy, it, back = false) }

    // ---- 6. 飞向中心的青色光点（撞击 + 撞击后挤压回弹）----
    if (t >= 1.66f) {
        val dotAlpha = easeOutCubic(prog(t, 1.66f, 1.76f)) * fade
        val dotR = lerpF(18f, 46f, easeOutQuart(prog(t, 1.66f, 2.10f))) * unit
        val flyAngle = atan2(28f, -260f)
        var dx = 0f
        var dy = 0f
        var sx = 1f
        var sy = 1f
        var glow = 0f
        if (t < IMPACT) {
            if (t < 1.76f) {
                val pAnt = easeOutCubic(prog(t, 1.66f, 1.76f))
                dx = lerpF(245f, 272f, pAnt) * unit
                dy = lerpF(-24f, -27f, pAnt) * unit
                sx = lerpF(1f, 0.92f, pAnt)
                sy = lerpF(1f, 1.08f, pAnt)
            } else {
                val pSlam = easeInCubic(prog(t, 1.76f, IMPACT))
                dx = lerpF(272f, 0f, pSlam) * unit
                dy = lerpF(-27f, 0f, pSlam) * unit
                val stretch = pSlam.pow(1.35f) * 0.34f
                sx = 1f + stretch
                sy = 1f - stretch * 0.48f
                glow = lerpF(6f, 22f, pSlam) * unit
                // 速度拖影：先画几层越来越淡的残影
                for (k in 5 downTo 1) {
                    val pTrail = easeInCubic(((t - k * 0.014f - 1.76f) / (IMPACT - 1.76f)).coerceIn(0f, 1f))
                    val tx = cx + lerpF(272f, 0f, pTrail) * unit
                    val ty = cy + lerpF(-27f, 0f, pTrail) * unit
                    val trAlpha = dotAlpha * (0.28f * (1f - k / 6f)) * pSlam
                    if (trAlpha > 0.004f) {
                        drawOvalBlob(
                            center = Offset(tx, ty),
                            rx = dotR * lerpF(0.95f, 0.62f, k / 5f) * (1f + stretch * 0.85f),
                            ry = dotR * lerpF(0.95f, 0.62f, k / 5f) * (1f - stretch * 0.45f),
                            rotationDeg = Math.toDegrees(flyAngle.toDouble()).toFloat(),
                            color = c3.copy(alpha = trAlpha),
                        )
                    }
                }
            }
        } else {
            val damp = exp(-dtImp * 8.2f)
            val squash = 0.24f * cos(dtImp * 28f) * damp
            sx = 1f - squash
            sy = 1f + squash * 0.85f
            dx = -sin(dtImp * 26f) * damp * 6f * unit
            dy = sin(dtImp * 26f) * damp * 0.6f * unit
            glow = exp(-dtImp * 7.5f) * 28f * unit
        }
        val px = cx + dx
        val py = cy + dy
        if (dotAlpha > 0.004f) {
            if (glow > 0.3f) {
                drawCircle(
                    color = c3.copy(alpha = dotAlpha * 0.16f),
                    radius = dotR * 2.2f,
                    center = Offset(px, py),
                )
            }
            val rot = if (t < IMPACT) Math.toDegrees(flyAngle.toDouble()).toFloat() else 0f
            drawOvalBlob(
                center = Offset(px, py),
                rx = dotR * sx,
                ry = dotR * sy,
                rotationDeg = rot,
                color = c3.copy(alpha = dotAlpha),
            )
            // 撞击瞬间的亮核
            if (dtImp in 0f..0.16f) {
                val core = exp(-dtImp * 22f) * 0.55f * fade
                drawCircle(
                    color = lerp(Color.White, c3, 0.25f).copy(alpha = core),
                    radius = dotR * 0.72f,
                    center = Offset(px, py),
                )
            }
        }
    }

    // ---- 6b. 冲击波双环 + 放射火花（撞击后 0.58 秒内）----
    if (dtImp >= 0f && dtImp < 0.58f) {
        val pWave1 = easeOutCubic(prog(dtImp, 0f, 0.38f))
        val aWave1 = (1f - easeOutCubic(prog(dtImp, 0.02f, 0.38f))) * 0.72f * fade
        if (aWave1 > 0.005f) {
            drawCircle(
                color = c3.copy(alpha = aWave1),
                radius = lerpF(46f, 188f, pWave1) * unit,
                center = Offset(cx, cy),
                style = Stroke(width = lerpF(6f, 0.8f, pWave1) * unit),
            )
        }
        val pWave2 = easeOutQuart(prog(dtImp, 0.03f, 0.28f))
        val aWave2 = (1f - easeOutCubic(prog(dtImp, 0.03f, 0.28f))) * 0.48f * fade
        if (aWave2 > 0.005f) {
            drawCircle(
                color = ink.copy(alpha = aWave2),
                radius = lerpF(42f, 134f, pWave2) * unit,
                center = Offset(cx, cy),
                style = Stroke(width = lerpF(3f, 0.5f, pWave2) * unit),
            )
        }
        val pSpark = easeOutQuart(prog(dtImp, 0f, 0.44f))
        val aSpark = (1f - easeInCubic(prog(dtImp, 0.08f, 0.44f))) * fade
        if (aSpark > 0.005f) {
            for (spark in SplashSparks) {
                val color = when (spark.tint) {
                    0 -> ink
                    1 -> c3
                    2 -> lerp(ink, c3, 0.5f)
                    else -> c2
                }
                val dist = lerpF(42f, 42f + spark.distance, pSpark) * unit
                drawCircle(
                    color = color.copy(alpha = aSpark * 0.92f),
                    radius = (spark.radius * lerpF(1f, 0.25f, pSpark) * unit).coerceAtLeast(0.8f),
                    center = Offset(cx + cos(spark.angle) * dist, cy + sin(spark.angle) * dist),
                )
            }
        }
    }

    // ---- 7. 同心收尾扫光弧（2.02–2.92）----
    if (t >= 2.02f && t <= 2.95f) {
        val pSweep = prog(t, 2.02f, 2.92f)
        val env = easeOutCubic(prog(t, 2.02f, 2.16f)) * (1f - easeInCubic(prog(t, 2.62f, 2.92f)))
        // 内圈：主题色渐变弧
        val innerHead = -(PI * 0.20).toFloat() + easeInOutCubic(pSweep) * (PI * 2.15).toFloat()
        val innerSpan = lerpF(1.55f, 2.65f, sin(pSweep * PI.toFloat()))
        val innerColor = lerp(c2, c0, (pSweep * 1.15f).coerceIn(0f, 1f))
        drawSweepArc(cx, cy, 122f * unit, innerHead, innerSpan, 7.5f * unit, innerColor, env * 0.94f * fade)
        // 外圈：淡色幽灵弧
        val outerAlpha = easeOutCubic(prog(t, 2.06f, 2.22f)) * (1f - easeInCubic(prog(t, 2.50f, 2.90f)))
        if (outerAlpha > 0.005f) {
            val outerHead = (PI * 0.85).toFloat() +
                easeInOutCubic(prog(t, 2.06f, 2.90f)) * (PI * 1.75).toFloat()
            drawSweepArc(cx, cy, 152f * unit, outerHead, 2.05f, 3.5f * unit, ghost, outerAlpha * 0.40f * fade)
        }
    }

    // ---- 8. 图标背后的主题色柔光 ----
    val iconA = splashIconAlpha(t)
    if (iconA > 0.005f) {
        val r = 300f * unit * (0.9f + 0.1f * progressIn(t, 2.02f, 2.52f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c1.copy(alpha = 0.34f * iconA * fade),
                    c3.copy(alpha = 0.12f * iconA * fade),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }
}

private fun progressIn(t: Float, t0: Float, t1: Float): Float = prog(t, t0, t1)

/** 轨道彗星弧的参数。 */
private class OrbitArcSpec(
    val rx: Float,
    val ry: Float,
    val tiltX: Float,
    val rollZ: Float,
    val head: Float,
    val span: Float,
    val strokeWidth: Float,
    val color: Color,
    val alpha: Float,
)

/** 轨道上的火花点参数。 */
private class OrbitDotSpec(
    val rx: Float,
    val ry: Float,
    val tiltX: Float,
    val rollZ: Float,
    val angle: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float,
)

/** 画一段立体轨道彗星弧：按前后半区分层，尾部渐细渐淡，头部带柔光。 */
private fun DrawScope.drawOrbitArc(cx: Float, cy: Float, spec: OrbitArcSpec, back: Boolean) {
    if (spec.alpha <= 0.005f || spec.span <= 0.01f) return
    val segments = 44
    for (i in 0 until segments) {
        val u0 = i / segments.toFloat()
        val u1 = (i + 1) / segments.toFloat()
        val a0 = spec.head - spec.span * (1f - u0)
        val a1 = spec.head - spec.span * (1f - u1)
        val p0 = projectOrbit(a0, spec.rx, spec.ry, spec.tiltX, spec.rollZ)
        val p1 = projectOrbit(a1, spec.rx, spec.ry, spec.tiltX, spec.rollZ)
        val zMid = (p0.z + p1.z) * 0.5f
        if (back && zMid >= 0f) continue
        if (!back && zMid < 0f) continue
        val tailFade = u1.pow(0.72f)
        val segAlpha = spec.alpha * tailFade
        if (segAlpha <= 0.005f) continue
        val width = spec.strokeWidth * lerpF(0.55f, 1f, u1) * ((p0.scale + p1.scale) * 0.5f)
        val start = Offset(cx + p0.x, cy + p0.y)
        val end = Offset(cx + p1.x, cy + p1.y)
        // 柔光：更宽更淡的一层垫在下面
        drawLine(
            color = spec.color.copy(alpha = segAlpha * 0.18f),
            start = start,
            end = end,
            strokeWidth = width * 2.6f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = spec.color.copy(alpha = segAlpha),
            start = start,
            end = end,
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }
}

/** 画轨道上的一个火花点（含柔和外晕）。 */
private fun DrawScope.drawOrbitDot(cx: Float, cy: Float, spec: OrbitDotSpec, back: Boolean) {
    if (spec.alpha <= 0.005f) return
    val p = projectOrbit(spec.angle, spec.rx, spec.ry, spec.tiltX, spec.rollZ)
    if (back && p.z >= 0f) return
    if (!back && p.z < 0f) return
    val r = (spec.radius * p.scale).coerceAtLeast(1.2f)
    val c = Offset(cx + p.x, cy + p.y)
    drawCircle(color = spec.color.copy(alpha = spec.alpha * 0.18f), radius = r * 2.4f, center = c)
    drawCircle(color = spec.color.copy(alpha = spec.alpha), radius = r, center = c)
}

/** 画一段带尾到头渐变的同心扫光弧（用分段插值 alpha 模拟径向渐变描边）。 */
private fun DrawScope.drawSweepArc(
    cx: Float,
    cy: Float,
    radius: Float,
    head: Float,
    span: Float,
    lineWidth: Float,
    color: Color,
    alpha: Float,
) {
    if (alpha <= 0.005f || span <= 0.01f) return
    val segments = 40
    val tail = head - span
    for (i in 0 until segments) {
        val u0 = i / segments.toFloat()
        val u1 = (i + 1) / segments.toFloat()
        val a0 = tail + span * u0
        val a1 = tail + span * u1
        val k = when {
            u1 < 0.32f -> lerpF(0f, 0.45f, u1 / 0.32f)
            else -> lerpF(0.45f, 1f, (u1 - 0.32f) / 0.68f)
        }
        drawLine(
            color = color.copy(alpha = alpha * k),
            start = Offset(cx + cos(a0) * radius, cy + sin(a0) * radius),
            end = Offset(cx + cos(a1) * radius, cy + sin(a1) * radius),
            strokeWidth = lineWidth,
            cap = StrokeCap.Round,
        )
    }
}

/** 画一个可旋转的椭圆团（用来做被挤压 / 拉伸的光点）。 */
private fun DrawScope.drawOvalBlob(center: Offset, rx: Float, ry: Float, rotationDeg: Float, color: Color) {
    // 直接旋转画布后画标准椭圆，避免每帧分配 Path 引发 GC 卡顿。
    rotate(degrees = rotationDeg, pivot = center) {
        drawOval(
            color = color,
            topLeft = Offset(center.x - rx, center.y - ry),
            size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
        )
    }
}
