package com.echomusic.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.BuildConfig
import com.echomusic.android.core.Format
import com.echomusic.android.core.UpdateCheckResult
import com.echomusic.android.core.UpdateInfo
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.GlassColors
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.unit.Dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/** 「检查更新」页的四个状态。 */
private sealed interface UpdateUi {
    data object Checking : UpdateUi
    data class Available(val info: UpdateInfo) : UpdateUi
    data class UpToDate(val latest: Int) : UpdateUi
    data class Failed(val message: String) : UpdateUi
}

/** 撕页转场的缓动（近似 CSS cubic-bezier(0.4, 0, 0.2, 1)）。 */
private val PeelEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** 检查态至少停留的时长（避免请求太快时「检查中」一闪而过）。 */
private const val MIN_CHECKING_MS = 900L

/** 撕页转场时长（参考页面约 3.4s 含检查与入场，这里撕页本身 2.4s + 其余元素 70ms 交错）。 */
private const val PEEL_MS = 2400

/**
 * 「检查更新」页（1.18.0，参考 OriginOS 系统升级动画的版式与节奏，但画面全部用 Compose 原生重画）。
 *
 * 状态机：进入即检查（转圈 spinner ≥900ms）→
 * - 有新版本：旧版本海报卡从左上角被**斜向撕页/卷起**揭开（二次贝塞尔折线裁剪 + 卷边白纸带 + 投影 + 折痕），
 *   露出下面的新版本区（「发现新版本」大号版本号 / 日期 / 包大小 / chevron）→ 之后「更新内容」「亮点抢先看」
 *   与底部「下载并安装」按 70ms 交错上滑淡入；
 * - 已是最新 / 失败：状态卡 + 「重新检查」。
 */
@Composable
fun UpdateScreen(playback: PlaybackController, repo: MusicRepository, onBack: () -> Unit) {
    val g = LocalGlassColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var attempt by remember { mutableIntStateOf(0) }
    var ui by remember { mutableStateOf<UpdateUi>(UpdateUi.Checking) }
    val peel = remember { Animatable(1f) }
    var revealed by remember { mutableStateOf(false) }

    // 发起检查：至少停留 MIN_CHECKING_MS 的「检查中」，再给出结论
    LaunchedEffect(attempt) {
        ui = UpdateUi.Checking
        revealed = false
        val start = System.currentTimeMillis()
        val result = runCatching { repo.checkUpdate() }
            .getOrElse { UpdateCheckResult.Failed(Format.friendlyMessage(it)) }
        val spent = System.currentTimeMillis() - start
        if (spent < MIN_CHECKING_MS) delay(MIN_CHECKING_MS - spent)
        ui = when (result) {
            is UpdateCheckResult.Available -> {
                // 先把撕页进度归零再切到 Available，避免新版本区在旧海报盖上来之前闪一帧
                peel.snapTo(0f)
                UpdateUi.Available(result.info)
            }
            is UpdateCheckResult.UpToDate -> UpdateUi.UpToDate(result.latest)
            is UpdateCheckResult.Failed -> UpdateUi.Failed(
                result.reason.ifBlank { "检查更新失败，请检查网络后重试" },
            )
        }
    }

    // 有新版本 → 播一次撕页转场；转场结束后其余内容才入场
    LaunchedEffect(ui) {
        val cur = ui
        if (cur is UpdateUi.Available) {
            revealed = false
            peel.snapTo(0f)
            peel.animateTo(1f, tween(durationMillis = PEEL_MS, easing = PeelEasing))
            revealed = true
        } else {
            peel.snapTo(1f)
        }
    }

    GlassPage(title = "检查更新", onBack = onBack) {
        when (val cur = ui) {
            UpdateUi.Checking -> CheckingView(g)
            is UpdateUi.UpToDate -> StatusView(
                g = g,
                ok = true,
                title = "已是最新版本",
                subtitle = "当前版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）" +
                    if (cur.latest > 0) " · 远端版本 ${cur.latest}" else "",
                actionLabel = "重新检查",
                onAction = { attempt++ },
            )
            is UpdateUi.Failed -> StatusView(
                g = g,
                ok = false,
                title = "检查更新失败",
                subtitle = cur.message,
                actionLabel = "重试",
                onAction = { attempt++ },
            )
            is UpdateUi.Available -> AvailableView(
                g = g,
                info = cur.info,
                peel = peel,
                revealed = revealed,
                onDownload = {
                    if (cur.info.apkUrl.isBlank()) {
                        playback.notify("更新源未提供下载地址")
                    } else {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cur.info.apkUrl)))
                        }.onFailure { playback.notify("没有可打开下载链接的浏览器") }
                    }
                },
                onCopyLink = {
                    if (cur.info.apkUrl.isBlank()) {
                        playback.notify("更新源未提供下载地址")
                    } else {
                        scope.launch {
                            runCatching { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("download", cur.info.apkUrl))) }
                        }
                        playback.notify("下载链接已复制")
                    }
                },
                onLater = onBack,
                onRecheck = { attempt++ },
            )
        }
    }
}

// ==================== 检查中 ====================

@Composable
private fun CheckingView(g: GlassColors) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "spinnerAngle",
    )
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(46.dp)) {
                val stroke = 4.dp.toPx()
                drawArc(
                    color = g.ink.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                rotate(angle) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(g.ink, g.aurora[0], g.aurora[0].copy(alpha = 0f)),
                        ),
                        startAngle = 0f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "正在检查更新…",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = g.ink),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "当前版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
            )
        }
    }
}

// ==================== 已是最新 / 失败 ====================

@Composable
private fun StatusView(
    g: GlassColors,
    ok: Boolean,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .glassBackground(CircleShape, strong = ok, elevation = 8.dp)
                    .focusRing(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (ok) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = g.ink,
                        modifier = Modifier.size(34.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = g.ink,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = title,
                style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, color = g.ink),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, color = g.inkSecondary),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            PillButton(
                g = g,
                text = actionLabel,
                filled = true,
                onClick = onAction,
            )
        }
    }
}

@Composable
private fun PillButton(
    g: GlassColors,
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = g.ink.luminance() > 0.5f
    val shape = RoundedCornerShape(50)
    val bg = if (filled) g.ink else g.ink.copy(alpha = 0f)
    val fg = if (filled) (if (dark) Color(0xFF12141C) else Color.White) else g.ink
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(bg, shape) else Modifier.glassBackground(shape, elevation = 6.dp))
            .focusRing(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg))
    }
}

// ==================== 有新版本：撕页转场 + 新版本区 ====================

@Composable
private fun AvailableView(
    g: GlassColors,
    info: UpdateInfo,
    peel: Animatable<Float, AnimationVector1D>,
    revealed: Boolean,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit,
    onLater: () -> Unit,
    onRecheck: () -> Unit,
) {
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cardW = minOf(304.dp, maxWidth - 48.dp)
        val cardH = cardW * 1.414f
        Box(modifier = Modifier.fillMaxSize()) {
            // 新版本内容（一开始就在旧海报下面，被撕开后露出）
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))
                HeroBlock(g = g, info = info, width = cardW, height = cardH)
                if (revealed) {
                    Spacer(Modifier.height(16.dp))
                    NotesCard(g = g, info = info)
                    if (info.highlights.size >= 1) {
                        Spacer(Modifier.height(16.dp))
                        HighlightsRow(g = g, highlights = info.highlights)
                    }
                    Spacer(Modifier.height(22.dp))
                    PillButton(
                        g = g,
                        text = "下载并安装",
                        filled = true,
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillButton(g = g, text = "复制下载链接", filled = false, onClick = onCopyLink)
                        Spacer(Modifier.width(10.dp))
                        PillButton(g = g, text = "稍后再说", filled = false, onClick = onLater)
                    }
                    Spacer(Modifier.height(4.dp))
                    PillButton(g = g, text = "重新检查", filled = false, onClick = onRecheck)
                }
                Spacer(Modifier.height(28.dp))
            }

            // 旧版本海报（撕掉的那张）：只在 peel < 1 时绘制
            if (peel.value < 1f) {
                OldPoster(
                    g = g,
                    peel = peel,
                    width = cardW,
                    height = cardH,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                )
            }
        }
    }
}

/** 新版本「主视觉」块，尺寸与旧海报完全一致（撕开后原地露出）。 */
@Composable
private fun HeroBlock(g: GlassColors, info: UpdateInfo, width: Dp, height: Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .glassBackground(RoundedCornerShape(26.dp), strong = true, elevation = 14.dp)
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "发现新版本",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = g.inkSecondary),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "EchoMusic",
                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
            )
            Text(
                text = info.versionName.ifBlank { "v${info.versionCode}" },
                style = TextStyle(
                    fontSize = 46.sp,
                    lineHeight = 52.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = g.ink,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            // 一道主题色渐变小横条（对应参考卡片里的大号 logo 下方装饰）
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(g.aurora[0], g.aurora[1], g.aurora[2]))),
            )
            Spacer(Modifier.weight(1f))
            val meta = buildList {
                if (info.publishedAt.isNotBlank()) add(info.publishedAt)
                formatSize(info.sizeBytes)?.let { add(it) }
                add("versionCode ${info.versionCode}")
            }
            meta.forEach { line ->
                Text(
                    text = line,
                    style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, color = g.inkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "新版本已就绪",
                    style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .glassBackground(CircleShape, light = true, elevation = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = g.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * 旧版本海报 + 撕页：把「未揭开的部分」按二次贝塞尔折线裁剪后画出来；
 * 折线外侧画卷边白纸带（`p > 0.82` 淡出）与投影，折线上画折痕阴影。
 * 只在 draw 阶段读 `peel.value`（不触发重组）。
 */
@Composable
private fun OldPoster(
    g: GlassColors,
    peel: Animatable<Float, AnimationVector1D>,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .drawWithContent {
                val p = peel.value
                if (p <= 0f) {
                    drawContent()
                    return@drawWithContent
                }
                if (p >= 1f) return@drawWithContent
                val w = size.width
                val h = size.height
                val px = 1.dp.toPx()
                // 折线推进距离：从左上角 (0,0) 斜向扫到右下 (w,h)
                val d = p * (w + h + 90f * px)
                val arch = sin(p * PI).toFloat()
                val bulge = 22f * px * arch
                val cx = d * 0.5f + bulge
                val cy = d * 0.5f + bulge

                // 1) 投在「新版本区」上的柔和投影（折线外侧的左上三角）
                val shadowPath = Path().apply {
                    moveTo(d + 26f * px * arch, -20f * px)
                    quadraticTo(cx + 24f * px * arch, cy + 24f * px * arch, -20f * px, d + 26f * px * arch)
                    lineTo(-20f * px, -20f * px)
                    close()
                }
                drawPath(
                    path = shadowPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x0F0F172A),
                            Color(0x1A0F172A).copy(alpha = 0.10f * arch),
                            Color(0x000F172A),
                        ),
                        start = Offset(d * 0.45f, d * 0.45f),
                        end = Offset(d * 0.58f + 30f * px, d * 0.58f + 30f * px),
                    ),
                )

                // 2) 尚未揭开的前层：按折线裁剪，只画折线右下侧
                val front = Path().apply {
                    moveTo(d, 0f)
                    quadraticTo(cx, cy, 0f, d)
                    lineTo(0f, h)
                    lineTo(w, h)
                    lineTo(w, 0f)
                    close()
                }
                clipPath(front) { this@drawWithContent.drawContent() }

                // 3) 折痕阴影
                val fold = Path().apply {
                    moveTo(d, 0f)
                    quadraticTo(cx, cy, 0f, d)
                }
                drawPath(
                    path = fold,
                    color = Color.Black.copy(alpha = 0.18f * arch),
                    style = Stroke(width = 10f * px, cap = StrokeCap.Round),
                )

                // 4) 卷边白纸带（p > 0.82 时淡出）
                val flapAlpha = if (p > 0.82f) ((1f - (p - 0.82f) / 0.18f).coerceIn(0f, 1f)) else 1f
                if (flapAlpha > 0.01f) {
                    val curl = 36f * px + arch * 78f * px
                    drawPath(
                        path = fold,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.96f * flapAlpha),
                                Color.White.copy(alpha = 0.66f * flapAlpha),
                                Color(0xFFDDE3F0).copy(alpha = 0.30f * flapAlpha),
                            ),
                            start = Offset(d, 0f),
                            end = Offset(0f, d),
                        ),
                        style = Stroke(width = curl * 0.56f, cap = StrokeCap.Round),
                    )
                }
            },
    ) {
        // 旧版本海报：主题色渐变 + 柔光斑 + 「EchoMusic / 当前版本 x.y.z」
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                g.aurora[0].copy(alpha = 0.85f),
                                g.aurora[1].copy(alpha = 0.80f),
                                g.aurora[2].copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .size(width * 0.9f)
                    .align(Alignment.TopEnd)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(0.32f))
                Text(
                    text = "EchoMusic",
                    style = TextStyle(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.4.sp,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(8.dp))
                // 一道白色小弧线（呼应参考海报上 logo 下的签名弧线）
                Canvas(modifier = Modifier.size(width = 92.dp, height = 16.dp)) {
                    val path = Path().apply {
                        moveTo(4f, 3f)
                        quadraticTo(size.width * 0.5f, size.height * 1.25f, size.width - 4f, 3f)
                    }
                    drawPath(path, Color.White.copy(alpha = 0.92f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "当前版本 ${BuildConfig.VERSION_NAME}",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.94f)),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "versionCode ${BuildConfig.VERSION_CODE}",
                    style = TextStyle(fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f)),
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .glassBackground(RoundedCornerShape(50), light = true, elevation = 3.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "轻触撕开，看看新版",
                        style = TextStyle(fontSize = 10.sp, color = Color.White.copy(alpha = 0.92f)),
                    )
                }
            }
        }
    }
}

/** 更新内容：把 notes 按行拆成要点；没有说明时给出占位文案。 */
@Composable
private fun NotesCard(g: GlassColors, info: UpdateInfo) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), elevation = 8.dp) {
        Text(
            text = "更新内容",
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = g.ink),
        )
        Spacer(Modifier.height(10.dp))
        val items = info.highlights
        if (items.isEmpty()) {
            Text(
                text = "本次更新没有提供详细说明",
                style = TextStyle(fontSize = 12.sp, color = g.inkSecondary),
            )
        } else {
            items.forEachIndexed { index, line ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(g.aurora[index % g.aurora.size]),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = line,
                        style = TextStyle(fontSize = 12.5.sp, lineHeight = 19.sp, color = g.ink),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (index != items.lastIndex) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** 亮点抢先看：把更新说明的前两条做成两张横向预览卡。 */
@Composable
private fun HighlightsRow(g: GlassColors, highlights: List<String>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "亮点抢先看",
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = g.ink),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            highlights.take(2).forEachIndexed { index, text ->
                val accent = g.aurora[index % g.aurora.size]
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .glassBackground(RoundedCornerShape(18.dp), light = true, elevation = 6.dp)
                        .padding(12.dp),
                ) {
                    // 角上的柔光圆斑（主题色）
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                Brush.radialGradient(
                                    listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0f)),
                                ),
                            ),
                    )
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "0${index + 1}",
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = text,
                            style = TextStyle(fontSize = 11.5.sp, lineHeight = 16.sp, color = g.ink),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            // 只有一条亮点时补一张「版本号」小卡，保持两列版式
            if (highlights.size == 1) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .glassBackground(RoundedCornerShape(18.dp), light = true, elevation = 6.dp)
                        .padding(12.dp),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "02",
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = g.aurora[1]),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "版本 ${BuildConfig.VERSION_NAME} 已就绪",
                            style = TextStyle(fontSize = 11.5.sp, lineHeight = 16.sp, color = g.ink),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** 字节数 → "12.34 MB"；0 / 非法返回 null。 */
private fun formatSize(bytes: Long): String? {
    if (bytes <= 0L) return null
    return String.format(Locale.US, "%.2f MB", bytes / 1048576.0)
}