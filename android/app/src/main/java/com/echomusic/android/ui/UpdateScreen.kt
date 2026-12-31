package com.echomusic.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.BuildConfig
import com.echomusic.android.core.EasterEgg
import com.echomusic.android.core.Format
import com.echomusic.android.core.AppTimeline
import com.echomusic.android.core.UpdateCheckResult
import com.echomusic.android.core.UpdateInfo
import com.echomusic.android.core.UpdateProgress
import com.echomusic.android.data.ApkDownloadState
import com.echomusic.android.data.ApkDownloader
import com.echomusic.android.data.ApkInstaller
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.WinterMark
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.components.liquidClickable
import com.echomusic.android.ui.theme.GlassColors
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.glassBackground
import android.content.Context
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.Dp
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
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
private const val MIN_CHECKING_MS = 500L

/** 撕页转场时长（参考页面约 3.4s 含检查与入场，这里撕页本身 2.4s + 其余元素 70ms 交错）。 */
private const val PEEL_MS = 2400

/** 检测到新版本后自动翻页前的停留时长（1.19.1 起改为自动翻页，不再需要手动点海报）。 */
private const val AUTO_PEEL_MS = 2000L

/**
 * 撕页进行到这个进度时就开始让下方更新内容入场：卡片最后一小段撕开的同时，
 * 「更新内容 / 亮点」已经往上浮出，两个动画不再是「先完全停住再开始」的硬切换。
 */
private const val CONTENT_REVEAL_PROGRESS = 0.86f

/** 彩蛋卡片旋转的时长（2.0.2 起从 1s 放慢到 2.6s，末尾长缓出、慢慢减速停住）。 */
private const val SPIN_MS = 2600

/** 旋转缓动：起步轻、中段带起来、后半段长距离减速直到停住（不是匀速停）。 */
private val SpinEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

/**
 * 「检查更新」页（1.18.0，参考 OriginOS 系统升级动画的版式与节奏，但画面全部用 Compose 原生重画）。
 *
 * 状态机：进入即检查（转圈 spinner ≥900ms）→
 * - 有新版本：旧版本海报卡停留 [AUTO_PEEL_MS] 后**自动**被斜向撕开（1.19.1 起取消手动翻页；二次贝塞尔折线裁剪 +
 *   卷边白纸带 + 投影 + 折痕），露出下面的新版本区（「发现新版本」大号版本号 / 日期 / 包大小 / chevron）→
 *   撕页进入最后一段（[CONTENT_REVEAL_PROGRESS]）时「更新内容」就提前逐条级联上浮淡入、「亮点抢先看」两张卡依次入场、
 *   底部按钮按 70ms 交错上滑淡入，与卡片撕页尾部重叠，两个动画用同一缓动衔接；
 * - 已是最新：一张当前版本的海报卡 + 「已是最新版本」+ 「重新检查」；
 * - 失败：状态卡 + 「重试」。
 */
@Composable
fun UpdateScreen(playback: PlaybackController, repo: MusicRepository, onBack: () -> Unit) {
    val g = LocalGlassColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    // 应用内更新下载（2.0.3）：进度 / 完成 / 失败都在 ApkDownloader 的单例状态里
    val download by ApkDownloader.state.collectAsStateWithLifecycle()
    var attempt by remember { mutableIntStateOf(0) }
    var ui by remember { mutableStateOf<UpdateUi>(UpdateUi.Checking) }
    val peel = remember { Animatable(1f) }
    var revealed by remember { mutableStateOf(false) }
    // 只在「旧海报是否还该画」翻面时重组，避免 peel.value 每帧读进组合层
    val posterVisible by remember { derivedStateOf { peel.value < 1f } }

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

    // 撕页转场：检测到新版本后停留 AUTO_PEEL_MS 自动翻页（不再需要手动点海报）；翻完下面的内容才依次入场
    LaunchedEffect(ui) {
        val current = ui
        if (current is UpdateUi.Available) {
            if (current.info.updateCard?.isMajor == true) {
                // 重大更新使用独立卡片：不播放旧的撕页等待，直接展示新卡片
                peel.snapTo(1f)
                revealed = true
                return@LaunchedEffect
            }
            delay(AUTO_PEEL_MS)
            // 撕页与内容入场重叠：卡片进入最后一段时先放出内容动画，撕页彻底结束后再无缝交接
            val peelJob = launch {
                peel.animateTo(1f, tween(durationMillis = PEEL_MS, easing = PeelEasing))
            }
            snapshotFlow { peel.value }.first { it >= CONTENT_REVEAL_PROGRESS }
            revealed = true
            peelJob.join()
        } else {
            peel.snapTo(1f)
        }
    }

    GlassPage(title = "检查更新", onBack = onBack) {
        when (val cur = ui) {
            UpdateUi.Checking -> CheckingView(g)
            is UpdateUi.UpToDate -> UpToDateView(
                g = g,
                latest = cur.latest,
                onRecheck = { attempt++ },
                // 彩蛋：连续点击版本卡片 10 次 → 卡片转完 3 圈后「推送」9.9.9（实际就是当前版本）
                onEasterEgg = {
                    scope.launch {
                        peel.snapTo(0f)
                        revealed = false
                        ui = UpdateUi.Available(
                            EasterEgg.pushInfo(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        )
                    }
                },
            )
            is UpdateUi.Failed -> StatusView(
                g = g,
                ok = false,
                title = "检查更新失败",
                subtitle = cur.message,
                actionLabel = "重试",
                onAction = { attempt++ },
            )
            is UpdateUi.Available -> {
                val info = cur.info
                // 只认属于当前展示版本的下载状态（换版本 / 彩蛋 9.9.9 时互不串台）
                val stateForVersion: ApkDownloadState = when (val d = download) {
                    is ApkDownloadState.Done ->
                        if (File(d.path).name == UpdateProgress.fileName(info.versionName)) d else ApkDownloadState.Idle
                    else -> d
                }
                // 下载完成后自动调起系统安装器（每个安装包只自动调一次，失败/缺权限后由按钮手动重试）
                var autoInstallPath by remember(info.versionName) { mutableStateOf<String?>(null) }
                LaunchedEffect(stateForVersion) {
                    val d = stateForVersion
                    if (d is ApkDownloadState.Done && autoInstallPath != d.path) {
                        autoInstallPath = d.path
                        launchApkInstaller(context, playback, d.path)
                    }
                }
                AvailableView(
                g = g,
                info = info,
                peel = peel,
                posterVisible = posterVisible,
                revealed = revealed,
                downloadState = stateForVersion,
                onDownload = {
                    when (val d = stateForVersion) {
                        is ApkDownloadState.Running -> {
                            ApkDownloader.cancel()
                            playback.notify("已取消下载")
                        }
                        is ApkDownloadState.Done -> launchApkInstaller(context, playback, d.path)
                        else -> {
                            if (info.apkUrl.isBlank()) {
                                playback.notify("更新源未提供下载地址")
                            } else {
                                playback.notify("开始下载 ${info.versionName.ifBlank { "更新" }}…")
                                ApkDownloader.start(context, info.apkUrl, info.versionName, info.sizeBytes)
                            }
                        }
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
}

/**
 * 调起系统安装器（2.0.3）：先检查「安装未知应用」权限；没有权限就跳到系统设置页并提示，
 * 用户返回后再点「安装更新」即可。安装包不存在时清掉下载状态让按钮回到「重新下载」。
 */
private fun launchApkInstaller(context: Context, playback: PlaybackController, path: String) {
    val file = File(path)
    if (!file.exists() || file.length() <= 0L) {
        playback.notify("安装包不存在，请重新下载")
        ApkDownloader.clearFailure()
        return
    }
    if (!ApkInstaller.canInstall(context)) {
        playback.notify("请先允许 Frostune 安装应用，返回后再点「安装更新」")
        ApkInstaller.openInstallPermission(context)
        return
    }
    if (!ApkInstaller.install(context, file)) {
        playback.notify("无法调起系统安装器")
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
    val shape = RoundedCornerShape(50)
    // 1.18.3：主按钮改成主题色深渐变胶囊（白字 + 细高光边），次按钮仍是玻璃胶囊
    val fg = if (filled) Color.White else g.ink
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .then(
                if (filled) {
                    Modifier
                        .glassBackground(shape, strong = true, elevation = 8.dp)
                        .background(
                            Brush.horizontalGradient(ctaColors(g).map { it.copy(alpha = 0.86f) }),
                            shape,
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.26f), shape)
                } else {
                    Modifier.glassBackground(shape, elevation = 6.dp)
                },
            )
            .liquidClickable(shape, onClick = onClick)
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg))
    }
}

/**
 * 主按钮 / 徽标 / 进度条用的主题色深渐变：先压暗，再按亮度兜底，
 * 保证浅色 / 纯白 / 纯黄等主题下叠白字仍有足够对比度。
 */
private fun ctaColors(g: GlassColors): List<Color> {
    val deep = Color(0xFF161A2E)
    val mixes = floatArrayOf(0.38f, 0.44f, 0.42f)
    return g.aurora.mapIndexed { i, c -> darkenForWhite(lerp(c, deep, mixes[i])) }
}

/**
 * 浅色玻璃上的主题色文字 / 渐变字：深色模式下把主题强调色提亮，
 * 避免之前「深色渐变字写在深色玻璃上」看不清；浅色模式下复用已压暗的 [ctaColors]。
 */
private fun accentTextColors(g: GlassColors): List<Color> {
    if (g.ink.luminance() <= 0.5f) return ctaColors(g)
    return g.aurora.map { lightenForDarkSurface(it) }
}

/** 把颜色压到足够深，保证叠在上面的白字有可读对比度（目标相对亮度 ≤ 0.14）。 */
private fun darkenForWhite(color: Color, maxLuminance: Float = 0.14f): Color {
    var c = color
    repeat(10) {
        if (c.luminance() <= maxLuminance) return c
        c = lerp(c, Color(0xFF0B1020), 0.20f)
    }
    return c
}

/** 把主题强调色提亮到深色表面上可读的亮度（目标相对亮度 ≥ 0.45）。 */
private fun lightenForDarkSurface(color: Color, minLuminance: Float = 0.45f): Color {
    var c = color
    repeat(10) {
        if (c.luminance() >= minLuminance) return c
        c = lerp(c, Color.White, 0.20f)
    }
    return c
}

// ==================== 有新版本：撕页转场 + 新版本区 ====================

/**
 * 应用内下载进度条（2.0.3）：4dp 玻璃轨道 + 主题色深渐变已下载条；知道总大小时按比例走，
 * 不知道总大小时来回滑动一段不定长光带。
 */
@Composable
private fun DownloadProgressBar(
    g: GlassColors,
    downloaded: Long,
    total: Long,
    modifier: Modifier = Modifier,
) {
    val fraction = UpdateProgress.percent(downloaded, total)?.let { it / 100f }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(5.dp)
            .clip(shape)
            .background(g.ink.copy(alpha = 0.10f)),
    ) {
        if (fraction != null) {
            val animated by animateFloatAsState(
                targetValue = fraction.coerceIn(0f, 1f),
                animationSpec = tween(220),
                label = "dl-progress",
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated.coerceAtLeast(0.02f))
                    .clip(shape)
                    .background(Brush.horizontalGradient(accentTextColors(g))),
            )
        } else {
            val transition = rememberInfiniteTransition(label = "dl-indeterminate")
            val phase by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "dl-phase",
            )
            val colors = remember(g) { accentTextColors(g) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val w = size.width
                        val band = w * 0.36f
                        val x = (w + band) * phase - band
                        drawRoundRect(
                            brush = Brush.horizontalGradient(colors, startX = x, endX = x + band),
                            topLeft = Offset(x, 0f),
                            size = Size(band, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                    },
            )
        }
    }
}

@Composable
private fun AvailableView(
    g: GlassColors,
    info: UpdateInfo,
    peel: Animatable<Float, AnimationVector1D>,
    posterVisible: Boolean,
    revealed: Boolean,
    downloadState: ApkDownloadState,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit,
    onLater: () -> Unit,
    onRecheck: () -> Unit,
) {
    if (info.updateCard?.isMajor == true) {
        MajorAvailableView(
            g = g,
            info = info,
            downloadState = downloadState,
            onDownload = onDownload,
            onCopyLink = onCopyLink,
            onLater = onLater,
            onRecheck = onRecheck,
        )
        return
    }
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cardW = minOf(304.dp, maxWidth - 48.dp)
        val cardH = cardW * 1.414f
        Box(modifier = Modifier.fillMaxSize()) {
            // 新版本内容（一开始就在旧海报下面，被撕开后露出）
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // 撕页结束前锁定滚动，避免新卡片在旧海报下方被滚走导致两张卡错位
                    .verticalScroll(scroll, enabled = !posterVisible)
                    .padding(horizontal = 20.dp)
                    .padding(top = LocalPageTopInset.current),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))
                HeroBlock(
                    g = g,
                    info = info,
                    width = cardW,
                    height = cardH,
                )
                // 下面的内容全部常驻组合，撕页末段起按 70ms 交错上滑淡入（未到入场时机时 alpha = 0）
                Spacer(Modifier.height(16.dp))
                NotesCard(
                    g = g,
                    info = info,
                    ready = revealed,
                    modifier = Modifier.updateEnter(0, ready = revealed),
                )
                if (info.highlights.size >= 1) {
                    Spacer(Modifier.height(16.dp))
                    HighlightsRow(
                        g = g,
                        highlights = info.highlights,
                        ready = revealed,
                        modifier = Modifier.updateEnter(1, ready = revealed),
                    )
                }
                Spacer(Modifier.height(22.dp))
                UpdateActions(
                    g = g,
                    info = info,
                    downloadState = downloadState,
                    ready = revealed,
                    onDownload = onDownload,
                    onCopyLink = onCopyLink,
                    onLater = onLater,
                    onRecheck = onRecheck,
                )
                Spacer(Modifier.height(28.dp))
            }

            // 旧版本海报（等着自动翻开的那张）：只在 peel < 1 时画
            if (posterVisible) {
                OldPoster(
                    g = g,
                    peel = peel,
                    width = cardW,
                    height = cardH,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        // 与下方 HeroBlock 使用同一个顶栏让位 + 10dp 起点，否则旧海报会比新卡片高约 66dp
                        .padding(top = LocalPageTopInset.current + 10.dp),
                )
            }
        }
    }
}

/**
 * 重大更新独立卡片视图：主视觉由 updateCard 描述驱动，更新内容 / 下载 / 安装沿用普通更新的组件。
 */
@Composable
private fun MajorAvailableView(
    g: GlassColors,
    info: UpdateInfo,
    downloadState: ApkDownloadState,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit,
    onLater: () -> Unit,
    onRecheck: () -> Unit,
) {
    val card = info.updateCard ?: return
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cardW = minOf(348.dp, maxWidth - 36.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 18.dp)
                .padding(top = LocalPageTopInset.current),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            MajorUpdateCard(
                g = g,
                info = info,
                card = card,
                width = cardW,
                modifier = Modifier.updateEnter(0, ready = true),
            )
            Spacer(Modifier.height(16.dp))
            NotesCard(
                g = g,
                info = info,
                ready = true,
                modifier = Modifier.updateEnter(1, ready = true),
            )
            Spacer(Modifier.height(18.dp))
            UpdateActions(
                g = g,
                info = info,
                downloadState = downloadState,
                ready = true,
                onDownload = onDownload,
                onCopyLink = onCopyLink,
                onLater = onLater,
                onRecheck = onRecheck,
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

/**
 * 更新操作区：下载 / 取消 / 重试 / 安装 / 复制链接 / 稍后 / 重新检查。
 * 普通更新与重大更新共用，确保两种卡片下的下载和安装行为完全一致。
 */
@Composable
private fun UpdateActions(
    g: GlassColors,
    info: UpdateInfo,
    downloadState: ApkDownloadState,
    ready: Boolean,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit,
    onLater: () -> Unit,
    onRecheck: () -> Unit,
) {
    val dl = downloadState
    val primaryLabel = when {
        dl is ApkDownloadState.Running -> "下载中 ${UpdateProgress.label(dl.downloaded, dl.total)} · 点击取消"
        dl is ApkDownloadState.Done -> "安装更新"
        dl is ApkDownloadState.Failed -> "重新下载"
        else -> "下载并安装"
    }
    PillButton(
        g = g,
        text = primaryLabel,
        filled = true,
        onClick = onDownload,
        modifier = Modifier
            .fillMaxWidth()
            .updateEnter(2, ready = ready),
    )
    // 下载中：细进度条 + 已下载 / 总大小；失败：错误原因
    if (dl is ApkDownloadState.Running) {
        Spacer(Modifier.height(10.dp))
        DownloadProgressBar(
            g = g,
            downloaded = dl.downloaded,
            total = dl.total,
            modifier = Modifier
                .fillMaxWidth()
                .updateEnter(2, ready = ready),
        )
        Spacer(Modifier.height(6.dp))
        val total = dl.total
        Text(
            text = "正在应用内下载安装包 · 已下载 ${UpdateProgress.mb(dl.downloaded)} MB" +
                if (total > 0L) " / ${UpdateProgress.mb(total)} MB" else "",
            style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.updateEnter(2, ready = ready),
        )
    } else if (dl is ApkDownloadState.Done) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "下载完成（${UpdateProgress.mb(dl.size)} MB）· 将调起系统安装器",
            style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.updateEnter(2, ready = ready),
        )
    } else if (dl is ApkDownloadState.Failed) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "下载失败：${dl.message}",
            style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.updateEnter(2, ready = ready),
        )
    }
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .updateEnter(3, ready = ready),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(g = g, text = "复制下载链接", filled = false, onClick = onCopyLink)
        Spacer(Modifier.width(10.dp))
        PillButton(g = g, text = "稍后再说", filled = false, onClick = onLater)
    }
    Spacer(Modifier.height(4.dp))
    PillButton(
        g = g,
        text = "重新检查",
        filled = false,
        onClick = onRecheck,
        modifier = Modifier.updateEnter(4, ready = ready),
    )
}

/** 新版本「主视觉」块，尺寸与旧海报完全一致（撕开后原地露出）。1.18.3 重排视觉层次。 */
@Composable
private fun HeroBlock(
    g: GlassColors,
    info: UpdateInfo,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    if (LocalAnime.current) {
        AnimeUpdateHero(info = info, width = width, height = height, modifier = modifier)
        return
    }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .glassBackground(shape, strong = true, elevation = 14.dp),
    ) {
        // 右上 / 左下两团主题色柔光，让卡面有层次
        Box(
            modifier = Modifier
                .size(width * 0.78f)
                .align(Alignment.TopEnd)
                .offset(x = 30.dp, y = (-26).dp)
                .background(
                    Brush.radialGradient(
                        listOf(g.aurora[2].copy(alpha = 0.40f), g.aurora[2].copy(alpha = 0f)),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .size(width * 0.62f)
                .align(Alignment.BottomStart)
                .offset(x = (-26).dp, y = 26.dp)
                .background(
                    Brush.radialGradient(
                        listOf(g.aurora[0].copy(alpha = 0.34f), g.aurora[0].copy(alpha = 0f)),
                    ),
                ),
        )
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "发现新版本",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp,
                        color = g.inkSecondary,
                    ),
                )
                Spacer(Modifier.weight(1f))
                // NEW 徽标（主题色深渐变胶囊 + 白字）
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(ctaColors(g)))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "NEW",
                        style = TextStyle(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = Color.White,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Frostune",
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = g.ink.copy(alpha = 0.86f)),
            )
            Spacer(Modifier.height(2.dp))
            // 版本号用渐变字（主题色深渐变），比纯墨色更有质感
            Text(
                text = info.versionName.ifBlank { "v${info.versionCode}" },
                style = TextStyle(
                    brush = Brush.linearGradient(accentTextColors(g), start = Offset.Zero, end = Offset(520f, 60f)),
                    fontSize = 48.sp,
                    lineHeight = 54.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            // 一道主题色渐变小横条（对应参考卡片里的大号 logo 下方装饰）
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(g.aurora[0], g.aurora[1], g.aurora[2]))),
            )
            Spacer(Modifier.weight(1f))
            // 元信息改成三枚小玻璃标签：日期 / 包大小 / versionCode
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val meta = buildList {
                    if (info.publishedAt.isNotBlank()) add(info.publishedAt)
                    formatSize(info.sizeBytes)?.let { add(it) }
                    add("code ${info.versionCode}")
                }
                meta.forEach { line ->
                    Box(
                        modifier = Modifier
                            .glassBackground(RoundedCornerShape(50), light = true, elevation = 2.dp)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = line,
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = g.inkSecondary),
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "新版本已就绪",
                    style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .glassBackground(CircleShape, light = true, elevation = 4.dp)
                        .border(1.dp, g.glassBorder.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = g.ink,
                        modifier = Modifier.size(22.dp),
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
    // 等待自动翻页的这 2 秒里，海报极轻微地「呼吸」，提示它马上会被翻开
    val breath = rememberInfiniteTransition(label = "poster-breath")
    val breathScale by breath.animateFloat(
        initialValue = 1f,
        targetValue = 1.008f,
        animationSpec = infiniteRepeatable(tween(1080, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "poster-breath-scale",
    )
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                // 呼吸幅度随撕页进度收回到 1.0：旧海报消失时，新主视觉不需要再「缩一下」接住
                val remaining = (1f - peel.value).coerceIn(0f, 1f)
                val s = 1f + (breathScale - 1f) * remaining
                scaleX = s
                scaleY = s
            }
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
        PosterFace(
            g = g,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            hint = "即将翻开新版本…",
            width = width,
        )
    }
}

/**
 * 版本卡片（旧版本海报与「已是最新」卡共用）。
 *
 * 2.0.4 之后重新设计为「版本档案卡」：深色主题色渐变底 + 三团柔光 + 同心细环 +
 * 斜向高光 + 星芒点缀；左上品牌字标、右上「当前版本」玻璃小标、中间超大版本号 + 签名弧线、
 * 底部 versionCode 与提示胶囊。冬日主题下自动换成独立的 [WinterPosterFace]（雪夜冰湖 + 落雪 + 雪丘）。
 *
 * 卡面仍是不透明的（1.18.2 起）：海报撕页时不会透出下方的新版本区。
 */
@Composable
private fun PosterFace(
    g: GlassColors,
    versionName: String,
    versionCode: Int,
    hint: String,
    width: Dp,
) {
    if (LocalAnime.current) {
        AnimePosterFace(versionName = versionName, versionCode = versionCode, hint = hint)
    } else if (LocalWinter.current) {
        WinterPosterFace(versionName = versionName, versionCode = versionCode, hint = hint, width = width)
    } else {
        VersionCardFace(g = g, versionName = versionName, versionCode = versionCode, hint = hint, width = width)
    }
}

/** 通用主题下的版本档案卡（主题色深渐变 + 柔光 + 版本号大字）。 */
@Composable
private fun VersionCardFace(
    g: GlassColors,
    versionName: String,
    versionCode: Int,
    hint: String,
    width: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(posterColors(g))),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val px = 1.dp.toPx()
            // 柔光斑也用压暗后的海报底色，避免纯白 / 纯黄等亮主题把白字冲淡
            val soft = posterColors(g)
            // 右上 / 左下两团主题色柔光（不透明底上的色彩层次）
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(soft[1].copy(alpha = 0.82f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.14f),
                    radius = w * 0.80f,
                ),
                radius = w * 0.80f,
                center = Offset(w * 0.88f, h * 0.14f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(soft[2].copy(alpha = 0.52f), Color.Transparent),
                    center = Offset(w * 0.06f, h * 0.92f),
                    radius = w * 0.74f,
                ),
                radius = w * 0.74f,
                center = Offset(w * 0.06f, h * 0.92f),
            )
            // 右上同心细环
            val cx = w * 1.02f
            val cy = h * 0.2f
            listOf(
                Triple(0.42f, 0.16f, 0.011f),
                Triple(0.60f, 0.10f, 0.008f),
                Triple(0.80f, 0.06f, 0.006f),
            ).forEach { (r, alpha, stroke) ->
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = w * r,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * stroke),
                )
            }
            // 斜向高光
            val sheen = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.74f, 0f)
                lineTo(0f, h * 0.5f)
                close()
            }
            drawPath(
                path = sheen,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(w * 0.62f, h * 0.42f),
                ),
            )
            // 底部地平线弧
            val horizon = Path().apply {
                moveTo(-2f, h * 0.76f)
                quadraticTo(w * 0.5f, h * 0.70f, w + 2f, h * 0.78f)
            }
            drawPath(horizon, Color.White.copy(alpha = 0.12f), style = Stroke(width = 1.2f * px))
            // 星芒点缀
            listOf(
                Offset(w * 0.16f, h * 0.30f) to 0.9f,
                Offset(w * 0.84f, h * 0.44f) to 0.7f,
                Offset(w * 0.28f, h * 0.62f) to 0.55f,
                Offset(w * 0.70f, h * 0.10f) to 0.6f,
                Offset(w * 0.12f, h * 0.48f) to 0.45f,
            ).forEach { (c, k) ->
                drawSparkle(Color.White.copy(alpha = 0.55f * k + 0.15f), c, 5.5f * px * k + 2.5f * px)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            // 左上品牌
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Frostune",
                        style = TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.2.sp,
                        ),
                    )
                    Text(
                        text = "VERSION CARD",
                        style = TextStyle(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.55f),
                            letterSpacing = 1.8.sp,
                        ),
                    )
                }
            }
            // 右上「当前版本」玻璃小标
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .height(26.dp)
                    // 这张卡是不透明的深色海报，小标不能采样卡片外的主背景（浅色主题下会把白字冲没）
                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "当前版本",
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.95f),
                        letterSpacing = 0.6.sp,
                    ),
                )
            }
            // 中间：超大版本号 + 签名弧线 + versionCode
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "CURRENT BUILD",
                    style = TextStyle(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.55f),
                        letterSpacing = 2.6.sp,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "v",
                        style = TextStyle(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.72f),
                        ),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = versionName,
                        style = TextStyle(
                            // 正式版号（如 2.0.4）用大字，带后缀的调试版自动缩小避免溢出
                            fontSize = (54 - (versionName.length - 5).coerceAtLeast(0) * 6).coerceAtLeast(26).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (-0.8).sp,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                // 签名弧线
                Canvas(modifier = Modifier.size(width = 76.dp, height = 13.dp)) {
                    val path = Path().apply {
                        moveTo(3f, 2f)
                        quadraticTo(size.width * 0.5f, size.height * 1.3f, size.width - 3f, 2f)
                    }
                    drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "versionCode $versionCode",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.76f),
                        letterSpacing = 0.4.sp,
                    ),
                )
            }
            // 底部提示胶囊
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(30.dp)
                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = hint,
                    style = TextStyle(fontSize = 10.sp, color = Color.White.copy(alpha = 0.95f)),
                )
            }
        }
    }
}

/**
 * 冬日主题专属版本卡：雪夜冰湖 —— 深蓝到冰蓝的夜空渐变、右上冰月光晕、落雪与闪烁冰晶、
 * 低透明的大雪花底纹、底部三层起伏雪丘；顶部还沿卡片上沿堆了一层不规则积雪。
 * 白色版本号直接压在夜空中；底部提示胶囊落在雪地上，所以用深冰蓝文字保证可读。
 */
@Composable
private fun WinterPosterFace(
    versionName: String,
    versionCode: Int,
    hint: String,
    width: Dp,
) {
    val g = LocalGlassColors.current
    val transition = rememberInfiniteTransition(label = "winter-card")
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5600, easing = LinearEasing), RepeatMode.Restart),
        label = "winter-card-twinkle",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF12304F),
                    0.34f to Color(0xFF1F4F7E),
                    0.62f to Color(0xFF3A78AB),
                    0.82f to Color(0xFF74B4DC),
                    1f to Color(0xFFA9D6F2),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val px = 1.dp.toPx()
            // 1) 右上冰月光晕 + 月牙圆
            val moon = Offset(w * 0.77f, h * 0.2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFEAF7FF).copy(alpha = 0.60f), Color(0xFFBFE4FF).copy(alpha = 0.16f), Color.Transparent),
                    center = moon,
                    radius = w * 0.62f,
                ),
                radius = w * 0.62f,
                center = moon,
            )
            drawCircle(Color(0xFFF4FCFF).copy(alpha = 0.94f), radius = w * 0.082f, center = moon)
            drawCircle(Color.White.copy(alpha = 0.28f), radius = w * 0.15f, center = moon, style = Stroke(width = w * 0.007f))
            // 2) 大雪花底纹（低透明）
            drawSnowflakeGlyph(
                color = Color.White.copy(alpha = 0.14f),
                center = Offset(w * 0.5f, h * 0.47f),
                radius = w * 0.36f,
                strokeWidth = w * 0.014f,
            )
            // 3) 落雪（确定性伪随机）
            for (i in 0 until 46) {
                val fx = w * cardRand(i, 1)
                val fy = h * cardRand(i, 2)
                val r = w * (0.005f + 0.012f * cardRand(i, 3))
                val alpha = 0.22f + 0.55f * cardRand(i, 4)
                drawCircle(Color.White.copy(alpha = alpha), radius = r, center = Offset(fx, fy))
            }
            // 4) 冰晶闪点（随动画呼吸）
            for (i in 0 until 9) {
                val k = i + 41
                val c = Offset(w * cardRand(k, 5), h * (0.06f + 0.62f * cardRand(k, 6)))
                val tw = 0.5f + 0.5f * sin(twinkle * TAU + i * 1.9f)
                val r = (2.1f + 1.6f * tw) * px
                drawSparkle(Color.White.copy(alpha = 0.35f + 0.55f * tw), c, r)
            }
            // 5) 顶部积雪（沿卡片上沿，起伏不规则）
            val cap = h * 0.085f
            val top = Path()
            top.moveTo(-2f, -2f)
            top.lineTo(-2f, cap * (0.88f + 0.12f * sin(0.6f)))
            val steps = 34
            for (i in 0..steps) {
                val x = w * i / steps
                val u = x / w
                val k = 0.62f + 0.26f * sin(u * TAU * 1.7f + 0.8f) + 0.11f * sin(u * TAU * 3.3f + 2.1f) + 0.06f * sin(u * TAU * 6.1f + 0.4f)
                top.lineTo(x, cap * k.coerceIn(0.24f, 1f))
            }
            top.lineTo(w + 2f, cap * 0.8f)
            top.lineTo(w + 2f, -2f)
            top.close()
            drawPath(
                path = top,
                brush = Brush.verticalGradient(
                    0f to Color.White,
                    0.65f to Color(0xFFF2FAFF),
                    1f to Color(0xFFD6EBFF),
                    startY = 0f,
                    endY = cap,
                ),
            )
            val topEdge = Path().apply {
                for (i in 0..steps) {
                    val x = w * i / steps
                    val u = x / w
                    val k = 0.62f + 0.26f * sin(u * TAU * 1.7f + 0.8f) + 0.11f * sin(u * TAU * 3.3f + 2.1f) + 0.06f * sin(u * TAU * 6.1f + 0.4f)
                    val y = cap * k.coerceIn(0.24f, 1f)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(topEdge, Color(0xFF7FB2DC).copy(alpha = 0.22f), style = Stroke(width = 3.2f * px, cap = StrokeCap.Round))
            drawPath(topEdge, Color(0xFF5F9CD1).copy(alpha = 0.42f), style = Stroke(width = 1.1f * px, cap = StrokeCap.Round))
            // 6) 底部三层雪丘（远 → 近，越近越白）
            drawSnowHill(w, h, baseY = h * 0.80f, amp = h * 0.034f, phase = 0.6f, colors = listOf(Color(0xFFCDE7FB), Color(0xFFB6D9F4)))
            drawSnowHill(w, h, baseY = h * 0.87f, amp = h * 0.028f, phase = 2.3f, colors = listOf(Color(0xFFF0F9FF), Color(0xFFD8EDFD)))
            drawSnowHill(w, h, baseY = h * 0.935f, amp = h * 0.022f, phase = 4.1f, colors = listOf(Color(0xFFFFFFFF), Color(0xFFE8F5FF)))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            // 左上品牌（带雪花标）
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WinterMark(size = 16.dp, color = Color.White, strokeWidth = 1.4.dp)
                Spacer(Modifier.width(7.dp))
                Column {
                    Text(
                        text = "Frostune",
                        style = TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.2.sp,
                        ),
                    )
                    Text(
                        text = "WINTER EDITION",
                        style = TextStyle(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.62f),
                            letterSpacing = 1.8.sp,
                        ),
                    )
                }
            }
            // 右上「冬日限定」玻璃小标
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .height(26.dp)
                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "❄ 冬日限定",
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.96f),
                        letterSpacing = 0.4.sp,
                    ),
                )
            }
            // 中间：版本号（压夜空中）
            Column(
                modifier = Modifier.align(Alignment.Center).offset(y = (-14).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "CURRENT BUILD",
                    style = TextStyle(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.62f),
                        letterSpacing = 2.6.sp,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "v",
                        style = TextStyle(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.78f),
                        ),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = versionName,
                        style = TextStyle(
                            fontSize = (54 - (versionName.length - 5).coerceAtLeast(0) * 6).coerceAtLeast(26).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (-0.8).sp,
                            shadow = Shadow(
                                color = Color(0xFF0E2C4C).copy(alpha = 0.55f),
                                offset = Offset(0f, 4f),
                                blurRadius = 12f,
                            ),
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Canvas(modifier = Modifier.size(width = 76.dp, height = 13.dp)) {
                    val path = Path().apply {
                        moveTo(3f, 2f)
                        quadraticTo(size.width * 0.5f, size.height * 1.3f, size.width - 3f, 2f)
                    }
                    drawPath(path, Color.White.copy(alpha = 0.92f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "versionCode $versionCode",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f),
                        letterSpacing = 0.4.sp,
                    ),
                )
            }
            // 底部：提示胶囊压在雪地上 → 深冰蓝文字
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .glassBackground(RoundedCornerShape(50), strong = true, elevation = 4.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = hint,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = g.ink.copy(alpha = 0.92f),
                        ),
                    )
                }
                Spacer(Modifier.height(6.dp))
                WinterMark(size = 11.dp, color = g.inkSecondary.copy(alpha = 0.65f), strokeWidth = 1.0.dp)
            }
        }
    }
}

/** 小星芒（四角星）：两条交叉细线 + 中心小圆点。 */
private fun DrawScope.drawSparkle(color: Color, center: Offset, radius: Float) {
    drawLine(color, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = radius * 0.34f, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = radius * 0.34f, cap = StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = color.alpha), radius = radius * 0.30f, center = center)
}

/** 六枝雪花底纹（大号，低透明）。 */
private fun DrawScope.drawSnowflakeGlyph(color: Color, center: Offset, radius: Float, strokeWidth: Float) {
    for (k in 0 until 3) {
        val a = k * PI / 3.0
        val dx = kotlin.math.cos(a).toFloat() * radius
        val dy = sin(a).toFloat() * radius
        drawLine(color, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    }
    for (k in 0 until 6) {
        val a = k * PI / 3.0
        val ux = kotlin.math.cos(a).toFloat()
        val uy = sin(a).toFloat()
        for ((dist, len, off) in listOf(Triple(0.96f, 0.30f, 42.0), Triple(0.60f, 0.24f, 36.0))) {
            val px = center.x + ux * radius * dist
            val py = center.y + uy * radius * dist
            for (sign in intArrayOf(-1, 1)) {
                val ba = k * PI / 3.0 + Math.toRadians(sign * off)
                drawLine(
                    color,
                    Offset(px, py),
                    Offset(px + kotlin.math.cos(ba).toFloat() * radius * len, py + sin(ba).toFloat() * radius * len),
                    strokeWidth = strokeWidth * 0.8f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** 底部雪丘：上沿为两条正弦叠加的起伏曲线，下沿贴到卡片底。 */
private fun DrawScope.drawSnowHill(w: Float, h: Float, baseY: Float, amp: Float, phase: Float, colors: List<Color>) {
    val path = Path().apply {
        moveTo(-2f, h + 2f)
        lineTo(-2f, baseY)
        val steps = 40
        for (i in 0..steps) {
            val x = w * i / steps
            val u = x / w
            val y = baseY + sin(u * TAU * 1.35f + phase) * amp + sin(u * TAU * 3.2f + phase * 1.7f) * amp * 0.35f
            lineTo(x, y)
        }
        lineTo(w + 2f, h + 2f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = colors,
            startY = baseY - amp,
            endY = h,
        ),
    )
}

/** 卡片内落雪 / 闪点用的确定性伪随机（0..1）。 */
private fun cardRand(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}

private const val TAU = 6.2831855f

/** 海报底色：主题色柔光斑（aurora）压暗成不透明的深色渐变，保证白字可读、卡面不透。 */
private fun posterColors(g: GlassColors): List<Color> {
    val deep = Color(0xFF161A2E)
    return g.aurora.map { darkenForWhite(lerp(it, deep, 0.52f).copy(alpha = 1f)) }
}

/**
 * 「已是最新」页：一张当前版本的海报卡 + 说明 + 重新检查（1.18.2，替代原来的对勾状态页）。
 *
 * 1.19.0 彩蛋：连续点击海报卡（版本卡片）10 次（两次间隔 ≤1.5s），卡片做伪 3D 翻转 3 圈
 * （绕 Y 轴带透视旋转，转到侧面时略暗 + 轻微放大抬起；2.0.2 起放慢到 [SPIN_MS] 并缓慢减速停住），
 * 然后由 [onEasterEgg] 切到「发现新版本 9.9.9」——实际上就是当前版本。
 */
@Composable
private fun UpToDateView(g: GlassColors, latest: Int, onRecheck: () -> Unit, onEasterEgg: () -> Unit) {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ready = true }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // 彩蛋状态：连击计数 / 上次点击时间 / 旋转角度 / 旋转中（旋转期间忽略点击）
    var taps by remember { mutableIntStateOf(0) }
    var lastTapAt by remember { mutableLongStateOf(0L) }
    var spinning by remember { mutableStateOf(false) }
    val spin = remember { Animatable(0f) }
    // 「已是最新」时也展示本版本自己的更新说明：与版本时间线的 2.2.0 条目共用同一份清单。
    val currentRelease = remember {
        AppTimeline.entries.firstOrNull { it.versionCode == BuildConfig.VERSION_CODE }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cardW = minOf(304.dp, maxWidth - 48.dp)
        val cardH = cardW * 1.414f
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp)
                .padding(top = LocalPageTopInset.current),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .updateEnter(0, ready = ready)
                    .width(cardW)
                    .height(cardH)
                    .graphicsLayer {
                        // 伪 3D：绕竖直 Y 轴翻转 3 圈（0 → 1080°），带透视（cameraDistance 收近一点，
                        // 让卡片转到接近侧面时明显变窄且有近大远小的透视），中段轻微抬起 + 放大，
                        // 并带一点点 Z 轴摇摆，不是平面打转
                        val deg = spin.value
                        val t = (deg / EasterEgg.ROTATION_DEGREES).coerceIn(0f, 1f)
                        rotationY = deg
                        rotationZ = 4f * sin(t * PI).toFloat()
                        cameraDistance = 12f * density
                        val s = 1f + 0.06f * sin(t * PI).toFloat()
                        scaleX = s
                        scaleY = s
                        translationY = -6.dp.toPx() * sin(t * PI).toFloat()
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .focusRing(RoundedCornerShape(26.dp))
                    .clickable(enabled = !spinning) {
                        val now = System.currentTimeMillis()
                        val (count, hit) = EasterEgg.nextTap(taps, lastTapAt, now)
                        taps = count
                        lastTapAt = now
                        if (hit) {
                            spinning = true
                            scope.launch {
                                spin.animateTo(
                                    targetValue = EasterEgg.ROTATION_DEGREES,
                                    animationSpec = tween(durationMillis = SPIN_MS, easing = SpinEasing),
                                )
                                onEasterEgg()
                            }
                        }
                    },
            ) {
                PosterFace(
                    g = g,
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    hint = "已是最新版本",
                    width = cardW,
                )
                // 伪 3D 光影：卡片越接近侧面（|sin(rotationY)| 越大）整体越暗一点，
                // 像转到背光面；正对屏幕时完全透明，不影响海报原貌
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val deg = spin.value
                            val edge = abs(sin(deg * PI / 180.0)).toFloat()
                            if (edge > 0.01f) {
                                drawRect(Color.Black.copy(alpha = 0.22f * edge))
                            }
                        },
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.updateEnter(1, ready = ready),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(ctaColors(g))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "已是最新版本",
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "当前版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）" +
                    if (latest > 0) " · 远端 versionCode $latest" else "",
                style = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, color = g.inkSecondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.updateEnter(2, ready = ready),
            )
            if (currentRelease != null && currentRelease.highlights.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                NotesCard(
                    g = g,
                    info = UpdateInfo(
                        versionCode = BuildConfig.VERSION_CODE,
                        versionName = BuildConfig.VERSION_NAME,
                        notes = currentRelease.highlights.joinToString("\n"),
                    ),
                    ready = ready,
                    modifier = Modifier
                        .fillMaxWidth()
                        .updateEnter(3, ready = ready),
                )
                Spacer(Modifier.height(20.dp))
            } else {
                Spacer(Modifier.height(20.dp))
            }
            PillButton(
                g = g,
                text = "重新检查",
                filled = true,
                onClick = onRecheck,
                modifier = Modifier.updateEnter(
                    if (currentRelease != null && currentRelease.highlights.isNotEmpty()) 4 else 3,
                    ready = ready,
                ),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

/**
 * 更新页的入场动画（1.18.2）：第 [index] 个元素延迟 `index * 70ms` 后淡入 + 上滑；
 * 只改 `graphicsLayer` 的 alpha / translationY。[ready] 为 false 时保持 alpha 0（还没撕开）。
 */
@Composable
private fun Modifier.updateEnter(index: Int, ready: Boolean, distanceDp: Int = 20): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index, ready) {
        if (!ready) return@LaunchedEffect
        delay(index * 70L)
        progress.animateTo(1f, tween(durationMillis = 420, easing = PeelEasing))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * distanceDp.dp.toPx()
    }
}

/**
 * 更新内容 / 亮点卡的逐条级联入场（1.19.1）：`baseDelayMs` 之后每隔 `stepMs` 依次
 * 淡入 + 上浮 + 轻微缩放（0.965 → 1），比整块淡入更有层次。
 */
@Composable
private fun Modifier.cascadeEnter(
    ready: Boolean,
    index: Int,
    baseDelayMs: Long = 320L,
    stepMs: Long = 70L,
    distanceDp: Int = 14,
): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index, ready) {
        if (!ready) return@LaunchedEffect
        delay(baseDelayMs + index * stepMs)
        progress.animateTo(1f, tween(durationMillis = 460, easing = PeelEasing))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * distanceDp.dp.toPx()
        val s = 0.965f + 0.035f * p
        scaleX = s
        scaleY = s
    }
}

/** 分隔线的「生长」入场：从左侧 0% 宽度长到 100%（配合级联节奏）。 */
@Composable
private fun Modifier.cascadeDivider(
    ready: Boolean,
    index: Int,
    baseDelayMs: Long = 320L,
    stepMs: Long = 70L,
): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index, ready) {
        if (!ready) return@LaunchedEffect
        delay(baseDelayMs + index * stepMs)
        progress.animateTo(1f, tween(durationMillis = 420, easing = PeelEasing))
    }
    return graphicsLayer {
        transformOrigin = TransformOrigin(0f, 0.5f)
        val p = progress.value
        alpha = p
        scaleX = p
    }
}

/** 更新内容：把 notes 按行拆成要点；没有说明时给出占位文案。1.19.1 逐条级联入场 + 分隔线生长。 */
@Composable
private fun NotesCard(
    g: GlassColors,
    info: UpdateInfo,
    ready: Boolean = true,
    modifier: Modifier = Modifier,
) {
    GlassPanel(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), elevation = 8.dp) {
        val items = info.highlights
        Row(
            modifier = Modifier.fillMaxWidth().cascadeEnter(ready, index = 0, baseDelayMs = 180L),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(ctaColors(g))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "更新内容",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = g.ink),
            )
            Spacer(Modifier.weight(1f))
            if (items.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .glassBackground(RoundedCornerShape(50), light = true, elevation = 2.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${items.size} 项更新",
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = g.inkSecondary),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text(
                text = "本次更新没有提供详细说明",
                style = TextStyle(fontSize = 12.sp, color = g.inkSecondary),
                modifier = Modifier.cascadeEnter(ready, index = 1),
            )
        } else {
            for (index in items.indices) {
                val line = items[index]
                val accent = accentTextColors(g)[index % 3]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cascadeEnter(ready, index = index + 1, baseDelayMs = 320L, stepMs = 75L),
                ) {
                    // 序号（主题色深渐变，浅底上够清楚）
                    Text(
                        text = (index + 1).toString().padStart(2, '0'),
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent),
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .width(22.dp),
                    )
                    Text(
                        text = line,
                        style = TextStyle(fontSize = 12.5.sp, lineHeight = 19.sp, color = g.ink),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (index != items.lastIndex) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(
                        color = g.ink.copy(alpha = 0.07f),
                        modifier = Modifier.cascadeDivider(ready, index = index + 1, baseDelayMs = 320L, stepMs = 75L),
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/** 亮点抢先看：把更新说明的前两条做成两张横向预览卡。1.19.1 标题与两张卡依次级联入场。 */
@Composable
private fun HighlightsRow(
    g: GlassColors,
    highlights: List<String>,
    ready: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.cascadeEnter(ready, index = 0, baseDelayMs = 140L),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(accentTextColors(g))),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "亮点抢先看",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = g.ink),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            highlights.take(2).forEachIndexed { index, text ->
                HighlightCard(
                    g = g,
                    index = index,
                    text = text,
                    modifier = Modifier
                        .weight(1f)
                        .cascadeEnter(ready, index = index + 1, baseDelayMs = 220L, stepMs = 110L, distanceDp = 18),
                )
            }
            // 只有一条亮点时补一张「版本号」小卡，保持两列版式
            if (highlights.size == 1) {
                HighlightCard(
                    g = g,
                    index = 1,
                    text = "版本 ${BuildConfig.VERSION_NAME} 已就绪",
                    modifier = Modifier
                        .weight(1f)
                        .cascadeEnter(ready, index = 2, baseDelayMs = 220L, stepMs = 110L, distanceDp = 18),
                )
            }
        }
    }
}

/** 亮点小卡：主题色柔光斑 + 半透明大号水印序号 + 底部渐变短线。 */
@Composable
private fun HighlightCard(g: GlassColors, index: Int, text: String, modifier: Modifier = Modifier) {
    val accent = g.aurora[index % g.aurora.size]
    val deep = accentTextColors(g)[index % 3]
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(122.dp)
            .glassBackground(shape, light = true, elevation = 6.dp)
            .border(1.dp, g.glassBorder.copy(alpha = 0.45f), shape),
    ) {
        // 角上的柔光圆斑（主题色）
        Box(
            modifier = Modifier
                .size(84.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.60f), accent.copy(alpha = 0f)),
                    ),
                ),
        )
        // 大号水印序号
        Text(
            text = "0${index + 1}",
            style = TextStyle(
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = deep.copy(alpha = 0.20f),
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 2.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
        ) {
            Spacer(Modifier.weight(1f))
            Text(
                text = text,
                style = TextStyle(fontSize = 11.5.sp, lineHeight = 16.sp, color = g.ink),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(deep, accent))),
            )
        }
    }
}

/** 字节数 → "12.34 MB"；0 / 非法返回 null。 */
private fun formatSize(bytes: Long): String? {
    if (bytes <= 0L) return null
    return String.format(Locale.US, "%.2f MB", bytes / 1048576.0)
}
