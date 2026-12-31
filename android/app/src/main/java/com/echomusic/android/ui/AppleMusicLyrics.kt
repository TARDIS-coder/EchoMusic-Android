package com.echomusic.android.ui

import android.os.Build
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.core.view.WindowCompat
import com.echomusic.android.data.Song
import com.echomusic.android.lyrics.LyricLine
import com.echomusic.android.lyrics.LyricSweep
import com.echomusic.android.ui.components.CoverImage
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

// ==================== Apple Music 风格全屏歌词页 ====================

/**
 * 2.2.0：参考 EchoMusic 的 Apple Music Style 歌词页插件（Vue + AMLL）重制。
 *
 * 只借用它的设计规则，不复制插件代码：
 * - 整屏封面大半径模糊 + 压暗（对应 CSS blur(80px) brightness(.65) + 黑色遮罩）；
 * - 大字号、粗体、左对齐歌词（默认 4.2vh、24–52sp 夹取、字重 850、文字阴影）；
 * - 当前行停在视口 48% 高度；非当前行缩放 0.97（仅播放时），越远越模糊（最多约 5dp，紧凑布局 ×0.8）；
 * - 当前行逐字柔和扫光（smoothstep 软边，对应 AMLL 默认 fadeWidth=0.5em），未唱部分保持暗色；
 * - 宽屏（横屏 / 平板 / 桌面窗口）沿用插件双栏：左侧封面 + 歌曲信息 + 进度 + 播放控制，右侧歌词；
 *   竖屏手机改为 Apple Music 手机式紧凑布局：顶部歌词栏 + 封面/歌曲信息 + 歌词 + 进度与控制。
 *
 * 插件原本在 ≤800px 时隐藏右栏，这里不照搬（否则手机上只剩封面没歌词），改为上述响应式适配。
 */
@Composable
fun AppleMusicLyricsPage(
    song: Song,
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    qualityLabel: String,
    isFavorite: Boolean,
    isShuffle: Boolean,
    isRepeatActive: Boolean,
    isRepeatOne: Boolean,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onFavorite: () -> Unit,
    onCycleQuality: () -> Unit,
    onExit: () -> Unit,
    onLyricsOptions: () -> Unit,
) {
    // 这一页始终是深色（对应插件的深色封面背景）；浅色主题下进入时需要把系统栏图标临时切成浅色，
    // 退出时恢复 Activity 原来的明暗设置。
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val oldStatus = controller?.isAppearanceLightStatusBars
        val oldNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null) {
                oldStatus?.let { controller.isAppearanceLightStatusBars = it }
                oldNav?.let { controller.isAppearanceLightNavigationBars = it }
            }
        }
    }
    val actions = AppleLyricActions(
        onSeek = onSeek,
        onTogglePlayPause = onTogglePlayPause,
        onPrevious = onPrevious,
        onNext = onNext,
        onToggleShuffle = onToggleShuffle,
        onToggleRepeat = onToggleRepeat,
        onFavorite = onFavorite,
        onCycleQuality = onCycleQuality,
        onExit = onExit,
        onLyricsOptions = onLyricsOptions,
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color(0xFF101014))) {
        val baseFontSp = (maxHeight.value * APPLE_FONT_VH)
            .coerceIn(APPLE_FONT_MIN_SP, APPLE_FONT_MAX_SP)
        val wide = maxWidth >= 680.dp && maxWidth >= maxHeight * 1.15f
        // 插件会为全屏大封面把酷狗 400 尺寸升级到 800/1600；这里把 {size} 占位改成 800，
        // 其他非占位 URL 原样使用。480 在平板大封面上会被放糊，800 对全屏封面足够清晰。
        val coverUrl = remember(song.cover) { appleHighResCover(song.cover) }
        AppleMusicBackdrop(coverUrl = coverUrl)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            if (wide) {
                AppleWidePageContent(
                    song = song,
                    coverUrl = coverUrl,
                    lines = lines,
                    currentIndex = currentIndex,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    qualityLabel = qualityLabel,
                    isFavorite = isFavorite,
                    isShuffle = isShuffle,
                    isRepeatActive = isRepeatActive,
                    isRepeatOne = isRepeatOne,
                    baseFontSp = baseFontSp,
                    actions = actions,
                )
            } else {
                AppleCompactPageContent(
                    song = song,
                    coverUrl = coverUrl,
                    lines = lines,
                    currentIndex = currentIndex,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    qualityLabel = qualityLabel,
                    isFavorite = isFavorite,
                    isShuffle = isShuffle,
                    isRepeatActive = isRepeatActive,
                    isRepeatOne = isRepeatOne,
                    baseFontSp = baseFontSp,
                    actions = actions,
                )
            }
        }
    }
}

private class AppleLyricActions(
    val onSeek: (Long) -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onToggleRepeat: () -> Unit,
    val onFavorite: () -> Unit,
    val onCycleQuality: () -> Unit,
    val onExit: () -> Unit,
    val onLyricsOptions: () -> Unit,
)

private const val APPLE_FONT_VH = 0.042f
private const val APPLE_FONT_MIN_SP = 24f
private const val APPLE_FONT_MAX_SP = 52f
private const val APPLE_FONT_WEIGHT = 850
private const val APPLE_ALIGN_POSITION = 0.48f
private const val APPLE_DIM_ALPHA = 0.34f
private const val APPLE_INACTIVE_SCALE = 0.97f
private const val APPLE_BLUR_COMPACT = 0.8f
private const val APPLE_BLUR_MAX_DP = 5f
private const val APPLE_LINE_HEIGHT_FACTOR = 1.22f
private const val APPLE_LINE_PADDING_EM = 0.36f

/** AMLL scaleSpringParams: mass 2 / damping 25 / stiffness 100 → stiffness=50、阻尼比≈0.884。 */
private val AppleLineScaleSpring = spring<Float>(
    dampingRatio = 0.884f,
    stiffness = 50f,
    visibilityThreshold = 0.0005f,
)

private val AppleBlurTween = tween<Float>(durationMillis = 400)
private val ApplePressSpring = spring<Float>(dampingRatio = 0.45f, stiffness = 600f)

@Composable
private fun AppleMusicBackdrop(coverUrl: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = coverUrl,
            transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(500)) },
            label = "apple-music-backdrop",
            modifier = Modifier.fillMaxSize(),
        ) { url ->
            if (url.isBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF33343A), Color(0xFF111114)))),
                )
            } else {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.24f
                            scaleY = 1.24f
                        }
                        .blur(64.dp),
                )
            }
        }
        // 对应 brightness(.65) + rgba(0,0,0,.25)：先把封面压暗，再用竖向渐变保护上下文字。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.30f),
                        0.5f to Color.Black.copy(alpha = 0.34f),
                        1f to Color.Black.copy(alpha = 0.52f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.10f)),
        )
    }
}

@Composable
private fun AppleWidePageContent(
    song: Song,
    coverUrl: String,
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    qualityLabel: String,
    isFavorite: Boolean,
    isShuffle: Boolean,
    isRepeatActive: Boolean,
    isRepeatOne: Boolean,
    baseFontSp: Float,
    actions: AppleLyricActions,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val leftWidth = maxWidth * 0.42f
        val hPad = (leftWidth * 0.14f).coerceIn(16.dp, 72.dp)
        val contentWidth = (leftWidth - hPad * 2f).coerceAtLeast(1.dp)
        val titleSp = (maxHeight.value * 0.055f).coerceIn(16f, 22f)
        val artistSp = (titleSp * 0.84f).coerceIn(13f, 19f)
        val infoHeight = (titleSp * 1.35f + artistSp * 1.35f).dp
        val topRow = 40.dp
        val outerPadV = 8.dp
        val contentAvailable = (maxHeight - outerPadV * 2f - topRow).coerceAtLeast(0.dp)
        // 依次给封面留出：封面下方间距 + 歌曲信息 + 进度 + 按钮区；竖屏空间不足时封面自动缩小。
        val fixedBelow = 8.dp + infoHeight + 8.dp + 50.dp + 4.dp + 64.dp
        val coverSize = minOf(contentWidth, (contentAvailable - fixedBelow).coerceAtLeast(72.dp))
        val controlsScale = (contentWidth.value / 320f).coerceIn(0.78f, 1.05f)
        val artShape = RoundedCornerShape(14.dp)

        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .padding(horizontal = hPad, vertical = outerPadV),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(topRow),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    ApplePressIcon(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "收起歌词",
                        onClick = actions.onExit,
                        iconSize = 20.dp,
                        containerSize = 36.dp,
                        background = Color.White.copy(alpha = 0.14f),
                    )
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CoverImage(
                            url = coverUrl,
                            modifier = Modifier
                                .size(coverSize)
                                .shadow(
                                    elevation = 18.dp,
                                    shape = artShape,
                                    clip = false,
                                    ambientColor = Color.Black.copy(alpha = 0.50f),
                                    spotColor = Color.Black.copy(alpha = 0.50f),
                                ),
                            shape = artShape,
                        )
                        Spacer(Modifier.height(8.dp))
                        AppleTrackInfo(
                            title = song.name,
                            artist = song.singer,
                            titleSizeSp = titleSp,
                            artistSizeSp = artistSp,
                            isFavorite = isFavorite,
                            onFavorite = actions.onFavorite,
                            onLyricsOptions = actions.onLyricsOptions,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        AppleSeekBar(
                            pos = positionMs,
                            duration = durationMs,
                            qualityLabel = qualityLabel,
                            onSeek = actions.onSeek,
                            onCycleQuality = actions.onCycleQuality,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        AppleTransportControls(
                            isPlaying = isPlaying,
                            isShuffle = isShuffle,
                            isRepeatActive = isRepeatActive,
                            isRepeatOne = isRepeatOne,
                            actions = actions,
                            compact = false,
                            sizeScale = controlsScale,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            AppleLyricsViewport(
                lines = lines,
                currentIndex = currentIndex,
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                baseFontSp = baseFontSp,
                actions = actions,
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .padding(top = 8.dp, bottom = 8.dp, end = 8.dp),
            )
        }
    }
}

@Composable
private fun AppleCompactPageContent(
    song: Song,
    coverUrl: String,
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    qualityLabel: String,
    isFavorite: Boolean,
    isShuffle: Boolean,
    isRepeatActive: Boolean,
    isRepeatOne: Boolean,
    baseFontSp: Float,
    actions: AppleLyricActions,
) {
    val artShape = RoundedCornerShape(10.dp)
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 10.dp),
        ) {
            ApplePressIcon(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "收起歌词",
                onClick = actions.onExit,
                iconSize = 20.dp,
                containerSize = 36.dp,
                background = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.align(Alignment.CenterStart),
            )
            Text(
                text = "歌词",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.84f),
                    letterSpacing = 0.6.sp,
                ),
                modifier = Modifier.align(Alignment.Center),
            )
            ApplePressIcon(
                icon = Icons.Rounded.Tune,
                contentDescription = "歌词选项",
                onClick = actions.onLyricsOptions,
                iconSize = 18.dp,
                containerSize = 36.dp,
                background = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(
                url = coverUrl,
                modifier = Modifier
                    .size(58.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = artShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.45f),
                    ),
                shape = artShape,
            )
            Spacer(Modifier.width(12.dp))
            AppleTrackInfo(
                title = song.name,
                artist = song.singer,
                titleSizeSp = 19f,
                artistSizeSp = 13.5f,
                isFavorite = isFavorite,
                onFavorite = actions.onFavorite,
                onLyricsOptions = null,
                modifier = Modifier.weight(1f),
            )
        }
        AppleLyricsViewport(
            lines = lines,
            currentIndex = currentIndex,
            positionMs = positionMs,
            durationMs = durationMs,
            isPlaying = isPlaying,
            baseFontSp = baseFontSp,
            actions = actions,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        AppleSeekBar(
            pos = positionMs,
            duration = durationMs,
            qualityLabel = qualityLabel,
            onSeek = actions.onSeek,
            onCycleQuality = actions.onCycleQuality,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        AppleTransportControls(
            isPlaying = isPlaying,
            isShuffle = isShuffle,
            isRepeatActive = isRepeatActive,
            isRepeatOne = isRepeatOne,
            actions = actions,
            compact = true,
            sizeScale = 1f,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        )
        Spacer(Modifier.height(4.dp))
    }
}

/**
 * 参考插件 `amms-track-info`：标题 / 歌手为大号粗体白字（歌手 80% 白），右侧收藏 + 更多（歌词选项）。
 * 标题 / 歌手点击跳转在插件里对应专辑 / 歌手详情；Frostune 此处保持纯展示，避免改变现有导航行为。
 */
@Composable
private fun AppleTrackInfo(
    title: String,
    artist: String,
    titleSizeSp: Float,
    artistSizeSp: Float,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onLyricsOptions: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.ifBlank { "未知歌曲" },
                style = appleInfoStyle(titleSizeSp, FontWeight.Bold, Color.White, density),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist.ifBlank { "未知歌手" },
                style = appleInfoStyle(
                    artistSizeSp,
                    FontWeight.Bold,
                    Color.White.copy(alpha = 0.78f),
                    density,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ApplePressIcon(
            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "取消收藏" else "收藏",
            onClick = onFavorite,
            iconSize = 18.dp,
            containerSize = 38.dp,
            tint = Color.White,
            background = Color.White.copy(alpha = 0.15f),
        )
        if (onLyricsOptions != null) {
            Spacer(Modifier.width(8.dp))
            ApplePressIcon(
                icon = Icons.Rounded.Tune,
                contentDescription = "歌词选项",
                onClick = onLyricsOptions,
                iconSize = 18.dp,
                containerSize = 38.dp,
                tint = Color.White,
                background = Color.White.copy(alpha = 0.15f),
            )
        }
    }
}

/**
 * Apple Music 风格进度条：4dp 白色进度 + 20% 白轨道，拖动时增粗并出现圆点；
 * 左侧当前时间、中间音质胶囊（点击切换）、右侧剩余时间（-m:ss），对应插件渲染的 progress section。
 */
@Composable
private fun AppleSeekBar(
    pos: Long,
    duration: Long,
    qualityLabel: String,
    onSeek: (Long) -> Unit,
    onCycleQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction = when {
        dragging -> dragFraction
        duration > 0L -> (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val shownMs = if (dragging) (dragFraction * duration).toLong() else pos
    val remainingMs = (duration - shownMs).coerceAtLeast(0L)
    val barHeight by animateDpAsState(if (dragging) 6.dp else 4.dp, label = "apple-seek-bar-height")
    val timeStyle = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White.copy(alpha = 0.55f),
        fontFeatureSettings = "tnum",
    )
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        if (duration > 0L) {
                            val f = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeek((f * duration).toLong())
                        }
                    }
                }
                .pointerInput(duration) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            if (duration > 0L) onSeek((dragFraction * duration).toLong())
                            dragging = false
                        },
                        onDragCancel = { dragging = false },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val cy = size.height / 2f
                val h = barHeight.toPx()
                val top = cy - h / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(0f, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
                val fw = w * fraction
                if (fw > 0.5f) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(0f, top),
                        size = Size(fw.coerceAtLeast(h).coerceAtMost(w), h),
                        cornerRadius = CornerRadius(h / 2f, h / 2f),
                    )
                }
                if (dragging) {
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(fw.coerceIn(6.dp.toPx(), (w - 6.dp.toPx()).coerceAtLeast(6.dp.toPx())), cy),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Text(text = appleTime(shownMs), style = timeStyle)
            }
            if (qualityLabel.isNotBlank()) {
                Text(
                    text = qualityLabel,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.85f),
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCycleQuality,
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Text(text = "-" + appleTime(remainingMs), style = timeStyle)
            }
        }
    }
}

/** 参考插件 48px 圆形按钮按压缩放（0.8 → 0.9 → 松手 1.1 回弹）的弹簧近似。 */
@Composable
private fun ApplePressIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    containerSize: Dp = 44.dp,
    tint: Color = Color.White,
    background: Color? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = ApplePressSpring,
        label = "apple-press-scale",
    )
    Box(
        modifier = modifier
            .size(containerSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (background != null) {
                    Modifier.background(background, CircleShape).clip(CircleShape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 参考插件 amms-playback-controls：随机 / 上一首 / 播放暂停 / 下一首 / 循环，无底色白色图标。 */
@Composable
private fun AppleTransportControls(
    isPlaying: Boolean,
    isShuffle: Boolean,
    isRepeatActive: Boolean,
    isRepeatOne: Boolean,
    actions: AppleLyricActions,
    compact: Boolean,
    sizeScale: Float,
    modifier: Modifier = Modifier,
) {
    val baseSmall = if (compact) 40.dp else 44.dp
    val baseSide = if (compact) 46.dp else 52.dp
    val basePlay = if (compact) 54.dp else 58.dp
    val small = baseSmall * sizeScale
    val side = baseSide * sizeScale
    val play = basePlay * sizeScale
    val repeatDescription = when {
        isRepeatOne -> "单曲循环，点击切换"
        isRepeatActive -> "列表循环，点击切换"
        else -> "循环已关闭，点击切换"
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ApplePressIcon(
            icon = Icons.Rounded.Shuffle,
            contentDescription = if (isShuffle) "关闭随机播放" else "随机播放",
            onClick = actions.onToggleShuffle,
            iconSize = small * 0.50f,
            containerSize = small,
            tint = Color.White.copy(alpha = if (isShuffle) 0.95f else 0.55f),
        )
        ApplePressIcon(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "上一首",
            onClick = actions.onPrevious,
            iconSize = side * 0.58f,
            containerSize = side,
            tint = Color.White.copy(alpha = 0.86f),
        )
        ApplePressIcon(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "暂停" else "播放",
            onClick = actions.onTogglePlayPause,
            iconSize = play * 0.58f,
            containerSize = play,
            tint = Color.White,
        )
        ApplePressIcon(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "下一首",
            onClick = actions.onNext,
            iconSize = side * 0.58f,
            containerSize = side,
            tint = Color.White.copy(alpha = 0.86f),
        )
        ApplePressIcon(
            icon = if (isRepeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = repeatDescription,
            onClick = actions.onToggleRepeat,
            iconSize = small * 0.50f,
            containerSize = small,
            tint = Color.White.copy(alpha = if (isRepeatActive) 0.95f else 0.55f),
        )
    }
}

/**
 * 歌词视口（对应 AMLL LyricPlayer + 插件 .amms-right-panel）：
 * - 当前行中心对齐视口 48% 高度；用 TextMeasurer 预先测量当前行（含换行）高度，
 *   再以 scrollOffset = 半行高 调用 animateScrollToItem，使折行后的当前行仍然精确居中；
 * - 逐字扫光只在当前行计算，并使用独立 positionState，60fps 的插值只重组当前行，不重组整个列表；
 * - 非当前行按 AMLL computeLineBlur 的思路：越远越模糊，已唱行比同距离的未唱行多一级（最多 5dp，紧凑 ×0.8）；
 * - 顶部 / 底部 12% 渐隐对应插件歌词容器的 mask-image。
 */
@Composable
private fun AppleLyricsViewport(
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    baseFontSp: Float,
    actions: AppleLyricActions,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.38f),
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "暂无歌词",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.90f),
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "点「歌词选项」搜索其它版本",
                    style = TextStyle(fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = actions.onLyricsOptions,
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val baseStyle = remember(baseFontSp, density) { appleLyricStyle(baseFontSp, density) }
        val horizontalPadding = 20.dp
        val textWidth = (maxWidth - horizontalPadding * 2f)
            .coerceAtMost(680.dp)
            .coerceAtLeast(1.dp)
        val textWidthPx = with(density) { textWidth.roundToPx() }
        val itemVPad = with(density) { (baseFontSp * APPLE_LINE_PADDING_EM).sp.toDp() }
        val itemVPadPx = with(density) { itemVPad.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }
        val anchorPx = viewportHeightPx * APPLE_ALIGN_POSITION
        val topPad = with(density) { anchorPx.toDp() }
        // 给末尾留出足够空间，让最后几行也能滚到 48% 的对齐线。
        val bottomPad = with(density) { (viewportHeightPx - anchorPx + 160.dp.toPx()).toDp() }
        val targetIndex = if (currentIndex in lines.indices) currentIndex else 0

        val activeTextHeightPx = remember(lines, targetIndex, textWidthPx, baseStyle) {
            val line = lines.getOrNull(targetIndex)
            if (line == null) {
                0
            } else {
                measurer.measure(
                    text = AnnotatedString(line.text),
                    style = baseStyle,
                    overflow = TextOverflow.Visible,
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                    constraints = Constraints(maxWidth = textWidthPx.coerceAtLeast(1)),
                ).size.height
            }
        }
        val activeBlockHeightPx = activeTextHeightPx + itemVPadPx.roundToInt() * 2

        val lineEnds = remember(lines, durationMs) {
            LongArray(lines.size) { index ->
                val line = lines[index]
                val byLineDuration = if (line.durationMs > 0L) line.timeMs + line.durationMs else 0L
                val byNextLine = if (index + 1 < lines.size) lines[index + 1].timeMs else 0L
                when {
                    byLineDuration > line.timeMs -> byLineDuration
                    byNextLine > line.timeMs -> byNextLine
                    durationMs > line.timeMs -> durationMs
                    else -> line.timeMs + 5000L
                }
            }
        }

        val listState = rememberLazyListState()
        var firstScroll by remember(lines) { mutableStateOf(true) }
        LaunchedEffect(currentIndex, lines, activeBlockHeightPx, textWidthPx) {
            if (lines.isEmpty()) return@LaunchedEffect
            val target = if (currentIndex in lines.indices) currentIndex else 0
            val offset = (activeBlockHeightPx / 2).coerceAtLeast(0)
            if (firstScroll) {
                // 打开歌词 / 换歌时直接定位到当前行（对应插件初始化时 force 布局，不播放长距离滚动）
                listState.scrollToItem(target, offset)
                firstScroll = false
            } else {
                listState.animateScrollToItem(target, offset)
            }
        }

        val smoothPosState = remember { mutableLongStateOf(positionMs) }
        LaunchedEffect(positionMs) { smoothPosState.longValue = positionMs }
        val latestPos by rememberUpdatedState(positionMs)
        LaunchedEffect(isPlaying) {
            if (!isPlaying) return@LaunchedEffect
            var last = System.nanoTime()
            while (true) {
                delay(16)
                val now = System.nanoTime()
                if (smoothPosState.longValue <= latestPos + 400L) {
                    smoothPosState.longValue += (now - last) / 1_000_000L
                }
                last = now
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // 插件 .amms-lyrics-container：顶部 0→12%、底部 88%→100% 渐隐
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.12f to Color.Black,
                            0.88f to Color.Black,
                            1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
        ) {
            itemsIndexed(lines, key = { index, _ -> index }) { index, line ->
                val active = index == currentIndex
                val distance = if (currentIndex < 0) 99 else abs(index - currentIndex)
                val passed = currentIndex >= 0 && index < currentIndex
                AppleLyricLine(
                    line = line,
                    active = active,
                    passed = passed,
                    distance = distance,
                    isPlaying = isPlaying,
                    positionState = smoothPosState,
                    lineEndMs = lineEnds[index],
                    baseStyle = baseStyle,
                    itemVPad = itemVPad,
                    onSeek = actions.onSeek,
                    modifier = Modifier.width(textWidth),
                )
            }
        }
    }
}

/**
 * 一行 Apple Music 风格歌词：当前行逐字亮起（暗部 34% 白 → 纯白），非当前行统一暗白 + 模糊。
 * 缩放 spring 来自 AMLL（非当前行 0.97，暂停时所有行回到 1.0）；模糊 0.4s 过渡，最大 5dp。
 */
@Composable
private fun AppleLyricLine(
    line: LyricLine,
    active: Boolean,
    passed: Boolean,
    distance: Int,
    isPlaying: Boolean,
    positionState: State<Long>,
    lineEndMs: Long,
    baseStyle: TextStyle,
    itemVPad: Dp,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scaleState = animateFloatAsState(
        targetValue = if (active || !isPlaying) 1f else APPLE_INACTIVE_SCALE,
        animationSpec = AppleLineScaleSpring,
        label = "apple-lyric-scale",
    )
    val blurState = animateFloatAsState(
        targetValue = if (active) 0f else appleBlurDp(passed = passed, distance = distance),
        animationSpec = AppleBlurTween,
        label = "apple-lyric-blur",
    )
    // 对应 AMLL mask alpha 的亮/暗过渡：新当前行淡入亮字，旧当前行淡出到暗白，避免当前行切换时颜色硬切。
    val focusState = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "apple-lyric-focus",
    )
    val focus = focusState.value
    val glyphs = remember(line, lineEndMs) { LyricSweep.glyphs(line, lineEndMs) }
    val text: AnnotatedString = if (active || focus > 0.001f) {
        val position = positionState.value
        val alphas = LyricSweep.alphas(glyphs, position)
        buildAnnotatedString {
            append(line.text)
            glyphs.forEachIndexed { index, glyph ->
                val glow = (alphas.getOrElse(index) { 0f } * focus).coerceIn(0f, 1f)
                val alpha = APPLE_DIM_ALPHA + (1f - APPLE_DIM_ALPHA) * glow
                addStyle(
                    style = SpanStyle(color = Color.White.copy(alpha = alpha.coerceIn(0f, 1f))),
                    start = glyph.startIndex,
                    end = glyph.endIndex,
                )
            }
        }
    } else {
        remember(line.text) { AnnotatedString(line.text) }
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
                // AMLL .lyricLine { transform-origin: left } → 左中
                transformOrigin = TransformOrigin(0f, 0.5f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val blur = blurState.value
                    if (blur > 0.05f) {
                        // 0.5dp 量化，减少纯视觉上无意义的高频 BlurEffect 重建
                        val radius = ((blur * 2f).roundToInt() / 2f).dp.toPx()
                        renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                    } else {
                        renderEffect = null
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onSeek(line.timeMs) }
            .padding(vertical = itemVPad),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = APPLE_DIM_ALPHA),
            style = baseStyle,
            modifier = Modifier.fillMaxWidth(),
            softWrap = true,
            overflow = TextOverflow.Visible,
        )
    }
}

/** 对应 AMLL computeLineBlur：enableBlur、非当前行；已唱行比未唱行多一级，最多 5px，紧凑布局 ×0.8。 */
private fun appleBlurDp(passed: Boolean, distance: Int): Float {
    val level = if (passed) 2f + distance.toFloat() else 1f + distance.toFloat()
    return (level * APPLE_BLUR_COMPACT).coerceIn(0f, APPLE_BLUR_MAX_DP)
}

private fun appleLyricStyle(fontSizeSp: Float, density: Density): TextStyle = TextStyle(
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * APPLE_LINE_HEIGHT_FACTOR).sp,
    fontWeight = FontWeight(APPLE_FONT_WEIGHT),
    letterSpacing = 0.sp,
    color = Color.White.copy(alpha = APPLE_DIM_ALPHA),
    shadow = Shadow(
        color = Color.Black.copy(alpha = 0.34f),
        offset = Offset(0f, with(density) { 2.dp.toPx() }),
        blurRadius = with(density) { 9.dp.toPx() },
    ),
)

/** 全屏页专用：把歌曲封面的 {size} 占位换成 800；空封面返回空串。 */
private fun appleHighResCover(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val withScheme = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
    return withScheme.replace("{size}", "800")
}

private fun appleInfoStyle(
    fontSizeSp: Float,
    weight: FontWeight,
    color: Color,
    density: Density,
): TextStyle = TextStyle(
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.28f).sp,
    fontWeight = weight,
    color = color,
    shadow = Shadow(
        color = Color.Black.copy(alpha = 0.30f),
        offset = Offset(0f, with(density) { 1.5.dp.toPx() }),
        blurRadius = with(density) { 6.dp.toPx() },
    ),
)

private fun appleTime(ms: Long): String {
    val totalSec = (if (ms > 0L) ms else 0L) / 1000L
    return "${totalSec / 60L}:${(totalSec % 60L).toString().padStart(2, '0')}"
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
