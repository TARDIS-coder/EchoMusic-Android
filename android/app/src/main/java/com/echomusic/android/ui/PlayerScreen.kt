package com.echomusic.android.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.core.Share
import com.echomusic.android.core.ShareText
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.LyricBundle
import com.echomusic.android.data.LyricCandidate
import com.echomusic.android.data.Quality
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.lyrics.KrcParser
import com.echomusic.android.lyrics.LrcParser
import com.echomusic.android.lyrics.LyricFilter
import com.echomusic.android.lyrics.LyricLine
import com.echomusic.android.player.AudioFx
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.player.PlayerUiState
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.GlassSheet
import com.echomusic.android.ui.components.WinterBackdrop
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.AuroraBlob
import com.echomusic.android.ui.theme.AnimeBackdrop
import com.echomusic.android.ui.theme.GlassColors
import com.echomusic.android.ui.theme.LocalBackdrop
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.WinterTheme
import com.echomusic.android.ui.theme.glass
import com.echomusic.android.ui.theme.glassBackground
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** 全屏歌词：460ms 景深基准（模糊 230ms）、520ms 透明度，按距离错峰 0–140ms；缩放用分层弹簧。 */
private val LyricMotionEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
private const val LYRIC_DEPTH_MS = 460
private const val LYRIC_ALPHA_MS = 520
private const val LYRIC_STAGGER_MS = 140f

// 全屏歌词的显示规格：比旧版更大、更易读，同时保留「当前行突出、远处行退后」的层次。
private const val LYRIC_FONT_SP = 20f
private const val LYRIC_LINE_HEIGHT_SP = 36f
private const val LYRIC_ITEM_VPAD_DP = 10f
private const val LYRIC_ACTIVE_SCALE = 1.06f
private const val LYRIC_INACTIVE_SCALE_FLOOR = 0.90f
private const val LYRIC_INACTIVE_SCALE_DEPTH = 0.08f
private const val LYRIC_PLAYED_ALPHA_FLOOR = 0.84f
private const val LYRIC_PLAYED_ALPHA_DEPTH = 0.12f
private const val LYRIC_UNPLAYED_ALPHA_FLOOR = 0.50f
private const val LYRIC_UNPLAYED_ALPHA_DEPTH = 0.20f
private const val LYRIC_MAX_BLUR_DP = 7f
private const val LYRIC_BLUR_BASE_DP = 0.35f
private const val LYRIC_SETTLE_DP = 5f

// 全屏歌词页固定配色：不读取主题色 / 主题墨色。页面始终是深色，白字与灰字在任何主题下都保持对比度。
private val LyricPlayedColor = Color.White
private val LyricUnplayedColor = Color(0xFFA6A9B2)
/** 逐字行里当前行「还没唱到」的字：比普通未播放行更暗一档，和纯白已唱部分形成明显反差。 */
private val LyricActiveUnsungColor = Color(0xFF7B7F8B)
private val LyricChromePrimary = Color(0xFFF4F5F7)
private val LyricChromeSecondary = Color(0xFFB8BBC3)
private val LyricChromeFaint = Color(0xFF8E929B)
private val LyricGlowColor = Color(0xFFC9D7F2)
private val LyricPageDarkTop = Color(0xFF12151C)
private val LyricPageDarkBottom = Color(0xFF090A0E)
private val LyricBlobPalette = listOf(
    Color(0xFFAFC0DD),
    Color(0xFFC9B9D8),
    Color(0xFFD6BAC4),
    Color(0xFF9FB4D1),
)

/**
 * 分层弹性：新当前行用阻尼 0.58 / 刚度 280，有可见但克制的过冲；
 * 离开当前行和周围行用阻尼 0.9 / 刚度 240，稳稳落位，不再所有行一起做同一种低阻尼弹跳。
 */
private val LyricEnterSpring = spring<Float>(
    dampingRatio = 0.58f,
    stiffness = 280f,
    visibilityThreshold = 0.001f,
)
private val LyricLeaveSpring = spring<Float>(
    dampingRatio = 0.90f,
    stiffness = 240f,
    visibilityThreshold = 0.001f,
)

/** 只作用于当前行文本的轻量回稳：相邻单步换行时反向滞后 5dp 再弹回，不再移动整列歌词。 */
private val LyricSettleSpring = spring<Float>(
    dampingRatio = 0.66f,
    stiffness = 320f,
    visibilityThreshold = 0.01f,
)

private val LyricIndicatorSpring = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 280f,
    visibilityThreshold = 0.001f,
)

private fun lyricTextStyle(active: Boolean) = TextStyle(
    fontSize = LYRIC_FONT_SP.sp,
    lineHeight = LYRIC_LINE_HEIGHT_SP.sp,
    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
    textAlign = TextAlign.Center,
    letterSpacing = 0.5.sp,
)

/** 只音式的远近权重：相邻约 0.95，第三条约 0.90，更远迅速趋于 0。 */
private fun lyricDepthWeight(distance: Int): Float {
    if (distance > 8) return 0f
    val d = distance.toFloat()
    return exp(-(d * d) / 9.68f)
}

/** 逐行错峰延迟：当前行立即动，越远的行越晚启动（最多 140ms）。 */
private fun lyricStaggerMs(distance: Int): Int {
    val t = 1f - min(distance, 5) / 5f
    return ((1f - t * t) * LYRIC_STAGGER_MS).roundToInt()
}

/**
 * 播放页（全面重构版，Compose 原生）。
 *
 * 版式（自上而下）：
 * 1. 氛围背景：当前封面放大 + 模糊后的环境底图，叠主题色渐变、柔光斑与斜向流光；
 *    单独录制为页面级 LayerBackdrop，液态玻璃卡片/控制台折射的就是这层画面；
 * 2. 顶栏：收起 ·「正在播放」状态胶囊（播放时呼吸圆点）· 歌曲详情；
 * 3. 封面舞台：大圆角主封面 + 向两侧扇开的队列后卡 + 主题色呼吸光晕；
 *    点按封面播放/暂停，左右拖动超过 56dp 切歌，换歌 pop 回弹，缓冲时右上角显示进度；
 * 4. 信息区：歌名 / 歌手（点歌手进主页）+ 音质胶囊 + 右侧快速收藏；
 * 5. 迷你歌词卡：主题色短竖条 + 单行歌词（KRC 逐字扫色）+ 上滑展开；
 * 6. 底部一体化玻璃控制台：可选实时频谱 + 进度条（点按/拖动定位）+ 顺序/上一首/播放/下一首/倍速 + 评论/音效/音量/分享/队列；
 * 7. 全屏歌词层：固定深色流体封面背景（不跟随主题）+ 封面缩略图顶栏 + 居中歌词（固定白 / 灰配色、20sp 大字号、按距离缩放 / 模糊、当前行局部回稳、进入 / 离开分层弹簧与逐字扫光）
 *    + 底部进度条与播放/暂停按钮。
 *
 * 颜色全部由 [PlayerPalette] 从主题推导，支持深浅色、8 套主题色、冬日雪顶与两种玻璃质感。
 */
@Composable
fun PlayerScreen(
    playback: PlaybackController,
    onBack: () -> Unit,
    onOpenComments: (Song) -> Unit = {},
    onOpenDetail: (Song) -> Unit = {},
    onOpenArtist: (ArtistInfo) -> Unit = {},
) {
    val repo = (LocalContext.current.applicationContext as EchoApp).container.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by playback.state.collectAsStateWithLifecycle()
    val fx by AudioFx.state.collectAsStateWithLifecycle()
    val pos by playback.positionMs.collectAsStateWithLifecycle()
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val queue by playback.queue.collectAsStateWithLifecycle()
    val quality by Session.qualityFlow.collectAsStateWithLifecycle()
    val volume by Session.volumeFlow.collectAsStateWithLifecycle()
    val p = rememberPlayerPalette()
    val song = state.current
    val anime = LocalAnime.current

    // 1.19.1：进入播放页时的交错入场（各区块延迟 55ms 依次淡入 + 上浮）
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    var showQueue by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showFx by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var immersive by remember { mutableStateOf(false) }
    var lyric by remember { mutableStateOf<LyricBundle?>(null) }
    var lyricLoading by remember { mutableStateOf(false) }
    var lyricError by remember { mutableStateOf<String?>(null) }
    var lyricRetryable by remember { mutableStateOf(false) }
    var lyricAttempt by remember { mutableIntStateOf(0) }
    var lyricSearching by remember { mutableStateOf(false) }
    var filterRules by remember { mutableStateOf(Session.lyricFilter) }
    var filterText by remember { mutableStateOf(Session.lyricFilter) }

    LaunchedEffect(song?.id, lyricAttempt) {
        lyric = null
        lyricError = null
        lyricRetryable = false
        if (song == null) {
            lyricLoading = false
            immersive = false
            return@LaunchedEffect
        }
        if (song.isLocal) {
            // 本地导入的歌曲没有在线歌词（也没有酷狗 hash），直接当作无歌词，避免白跑一次请求
            lyricLoading = false
            return@LaunchedEffect
        }
        lyricLoading = true
        try {
            lyric = repo.lyric(song)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 保留 CancellationException 给协程取消；网络 / 解析错误显式反馈，不再伪装成“暂无歌词”
            lyricError = "歌词加载失败：${Format.friendlyMessage(e)} · 点按重试"
            lyricRetryable = true
        } finally {
            lyricLoading = false
        }
    }

    val lines = remember(lyric, filterRules) {
        val bundle = lyric
        if (bundle == null) {
            emptyList()
        } else {
            val parsed = if (bundle.wordByWord) KrcParser.parse(bundle.raw) else LrcParser.parse(bundle.raw)
            LyricFilter.apply(parsed, filterRules)
        }
    }
    val currentIndex = remember(lines, pos) { LrcParser.indexAt(lines, pos) }

    BackHandler(enabled = immersive) { immersive = false }

    // 播放页自己的背景层：包含模糊封面与主题柔光。液态玻璃卡片/控制台折射的就是这一层，
    // 不再复用 AppRoot 的全局渐变背景，避免玻璃和底层画面脱节。
    val playerBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (anime) Modifier else Modifier.layerBackdrop(playerBackdrop)),
        ) {
            PlayerAurora(p = p, song = song, modifier = Modifier.fillMaxSize())
        }

        CompositionLocalProvider(LocalBackdrop provides if (anime) null else playerBackdrop) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                // 宽且矮的横屏改为左右双栏：左侧封面舞台，右侧信息 + 歌词 + 控制台（可滚动）
                val wideLandscape = PlayerLayout.isWideLandscape(maxWidth.value, maxHeight.value)
                Column(
                    modifier = Modifier
                        .widthIn(max = if (wideLandscape) 1040.dp else 560.dp)
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp),
                ) {
                    PlayerTopBar(
                        song = song,
                        isPlaying = state.isPlaying,
                        p = p,
                        onBack = onBack,
                        onDetail = { song?.let(onOpenDetail) },
                        modifier = Modifier.pageEnter(0, entered),
                    )

                    if (song == null) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .glass(shape = CircleShape, strong = true, elevation = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = p.ink2,
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    "还没有正在播放的歌曲",
                                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.ink),
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    "去发现页挑一首喜欢的歌吧",
                                    style = TextStyle(fontSize = 12.sp, color = p.ink3),
                                )
                            }
                        }
                    } else {
                        val metaPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                            PlayerMetaPanel(
                                song = song,
                                quality = quality,
                                isFavorite = favorites.any { it.id == song.id },
                                lines = lines,
                                currentIndex = currentIndex,
                                positionMs = pos,
                                state = state,
                                spectrum = fx.spectrum,
                                spectrumOn = fx.spectrumOn,
                                fxActive = fx.enabled || fx.spectrumOn,
                                lyricLoading = lyricLoading,
                                lyricRetryable = lyricRetryable,
                                lyricError = lyricError,
                                p = p,
                                playback = playback,
                                entered = entered,
                                enterBase = 2,
                                onQuality = { playback.cycleQuality() },
                                onArtist = onOpenArtist,
                                onFavorite = { playback.toggleFavorite(song) },
                                onExpandLyrics = { immersive = true },
                                onOpenLyricsOptions = { showLyricsSheet = true },
                                onRetryLyric = { lyricAttempt++ },
                                onComments = { onOpenComments(song) },
                                onFx = { showFx = true },
                                onVolume = { showVolume = true },
                                onShare = { Share.shareText(context, ShareText.song(song)) },
                                onQueue = { showQueue = true },
                                modifier = panelModifier,
                            )
                        }

                        if (wideLandscape) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerCoverStage(
                                    playback = playback,
                                    song = song,
                                    queue = queue,
                                    isPlaying = state.isPlaying,
                                    isBuffering = state.isBuffering,
                                    p = p,
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .fillMaxHeight()
                                        .pageEnter(1, entered),
                                )
                                Spacer(Modifier.width(28.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    metaPanel(Modifier)
                                }
                            }
                        } else {
                            // 竖屏：封面舞台占剩余高度，信息 / 歌词 / 控制台固定在下方
                            PlayerCoverStage(
                                playback = playback,
                                song = song,
                                queue = queue,
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                p = p,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 10.dp)
                                    .pageEnter(1, entered),
                            )
                            metaPanel(Modifier)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            // 全屏歌词层（覆盖在主播放页之上）
            AnimatedVisibility(
                visible = immersive && song != null,
                enter = fadeIn(tween(320)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.70f, stiffness = 300f),
                ),
                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.985f, animationSpec = tween(200)),
            ) {
                if (song != null) {
        ImmersiveLyrics(
                        song = song,
                        lines = lines,
                        currentIndex = currentIndex,
                        positionMs = pos,
            durationMs = state.durationMs,
            isPlaying = state.isPlaying,
            onSeek = playback::seekTo,
                        onTogglePlayPause = { playback.togglePlayPause() },
                        onExit = { immersive = false },
                        onLyricsOptions = { showLyricsSheet = true },
                    )
                }
            }
        }
    }

    if (showQueue) {
        QueueSheet(
            queue = queue,
            currentId = song?.id,
            onDismiss = { showQueue = false },
            onPick = { playback.jumpTo(it) },
            onRemove = { playback.removeAt(it) },
            onClear = {
                playback.clearQueue()
                showQueue = false
            },
        )
    }

    if (showVolume) {
        VolumeSheet(
            volume = volume,
            p = p,
            onVolume = { playback.setVolume(it) },
            onDismiss = { showVolume = false },
        )
    }

    if (showFx) {
        FxSheet(playback = playback, onDismiss = { showFx = false })
    }

    if (showLyricsSheet && song != null) {
        LyricsSheet(
            song = song,
            bundle = lyric,
            loading = lyricLoading || lyricSearching,
            error = lyricError,
            errorRetryable = lyricRetryable,
            filterText = filterText,
            onFilterText = { filterText = it },
            onApplyFilter = {
                Session.lyricFilter = filterText
                filterRules = filterText
            },
            onClearFilter = {
                Session.lyricFilter = ""
                filterText = ""
                filterRules = ""
            },
            onPick = { candidate ->
                scope.launch {
                    lyricLoading = true
                    lyricError = null
                    lyricRetryable = false
                    try {
                        val result = repo.lyricByCandidate(
                            candidate,
                            lyric?.candidates?.ifEmpty { null } ?: listOf(candidate),
                        )
                        if (result != null) {
                            lyric = result
                        } else {
                            lyricError = "该版本歌词加载失败，已保留当前歌词"
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lyricError = "该版本歌词加载失败：${Format.friendlyMessage(e)}"
                    } finally {
                        lyricLoading = false
                    }
                }
            },
            onSearch = { keyword ->
                scope.launch {
                    lyricSearching = true
                    lyricError = null
                    lyricRetryable = false
                    try {
                        val result = repo.searchLyrics(song, keyword)
                        if (result != null) {
                            lyric = result
                        } else {
                            lyricError = "没有找到「$keyword」的可用歌词"
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lyricError = "歌词搜索失败：${Format.friendlyMessage(e)}"
                    } finally {
                        lyricSearching = false
                    }
                }
            },
            onRetry = { lyricAttempt++ },
            onDismiss = { showLyricsSheet = false },
        )
    }
}

// ==================== 配色 ====================

/** 播放页配色：全部由主题（[GlassColors] + 主题色 primary）派生，深浅色 / 8 套主题色自适应。 */
private class PlayerPalette(
    val g: GlassColors,
    val dark: Boolean,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val bg: List<Color>,
    val blob: List<Color>,
    val blobIntensity: Float,
    val accent: Color,
    val accentGrad: List<Color>,
    val playGrad: List<Color>,
    val scrim: Color,
    /** 全屏歌词磨砂背景的竖向渐变（半透明，能透出模糊后的全局背景）。 */
    val scrimGrad: List<Color>,
    val sheenAlpha: Float,
    val shadow: Color,
    val track: Color,
    /** 顶部中心的大范围径向高光（对应参考页面 `radial-gradient(120% 80% at 50% 0%)`）。 */
    val glow: Color,
    /** 封面玻璃高光强度。 */
    val gloss: Float,
    /** 当前封面作为氛围底图时的强度（深色更明显，浅色只留一点色彩）。 */
    val artworkAlpha: Float,
)

/** 播放页各区块的入场：第 [index] 个区块延迟 `index * 55ms` 后淡入 + 上浮。 */
@Composable
private fun Modifier.pageEnter(index: Int, ready: Boolean, distanceDp: Int = 18): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index, ready) {
        if (!ready) return@LaunchedEffect
        delay(index * 55L)
        progress.animateTo(1f, tween(durationMillis = 460, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)))
    }
    return graphicsLayer {
        val k = progress.value
        alpha = k
        translationY = (1f - k) * distanceDp.dp.toPx()
    }
}

@Composable
private fun rememberPlayerPalette(): PlayerPalette {
    val g = LocalGlassColors.current
    val primary = MaterialTheme.colorScheme.primary
    return remember(g, primary) {
        val dark = g.ink.luminance() > 0.5f
        // 强调色渐变：主题色 → 紫 → 粉（对应参考页面进度条 / 主按钮的蓝紫粉渐变）
        // 纯色主题不混入紫 / 粉，保持单一主题色
        val accentB = if (g.solid) primary else lerp(primary, Color(0xFF8B5CFF), 0.62f)
        val accentC = if (g.solid) primary else lerp(primary, Color(0xFFFF5B9C), 0.62f)
        if (dark) {
            PlayerPalette(
                g = g,
                dark = true,
                ink = g.ink,
                ink2 = g.inkSecondary,
                ink3 = g.inkSecondary.copy(alpha = 0.62f),
                // 半透明蒙层：直接透出 AppRoot 统一的全局背景（渐变 + 柔光斑），不再自铺一层不透明底
                bg = listOf(Color(0x59141726), Color(0x26141726), Color(0x73141726)),
                blob = if (g.solid) {
                    List(4) { g.aurora[0] }
                } else {
                    listOf(g.aurora[0], g.aurora[1], g.aurora[2], lerp(g.aurora[2], Color(0xFFFF9A3D), 0.5f))
                },
                blobIntensity = 0.72f,
                accent = primary,
                accentGrad = listOf(primary, accentB, accentC),
                playGrad = listOf(primary, accentB),
                scrim = Color(0xE6141726),
                scrimGrad = listOf(Color(0xBF141726), Color(0x8C141726), Color(0xCC141726)),
                sheenAlpha = 0.08f,
                shadow = Color(0x66000000),
                track = Color(0x33FFFFFF),
                glow = primary.copy(alpha = 0.20f),
                gloss = 0.20f,
                artworkAlpha = 0.42f,
            )
        } else {
            PlayerPalette(
                g = g,
                dark = false,
                ink = g.ink,
                ink2 = g.inkSecondary,
                ink3 = lerp(g.inkSecondary, Color.White, 0.42f),
                bg = listOf(Color(0x99FFFFFF), Color(0x4DFFFFFF), Color(0x8CFFFFFF)),
                blob = if (g.solid) {
                    List(4) { g.aurora[0] }
                } else {
                    listOf(g.aurora[0], g.aurora[1], g.aurora[2], lerp(g.aurora[2], Color(0xFFFF9A3D), 0.55f))
                },
                blobIntensity = 0.66f,
                accent = primary,
                accentGrad = listOf(primary, accentB, accentC),
                playGrad = listOf(primary, accentB),
                scrim = Color(0xD9F5F6FA),
                scrimGrad = listOf(Color(0xD9F5F6FA), Color(0xB8F5F6FA), Color(0xE3F5F6FA)),
                sheenAlpha = 0.26f,
                shadow = Color(0x3D222D5A),
                track = Color(0x1A1E283C),
                glow = Color.White.copy(alpha = 0.85f),
                gloss = 0.50f,
                artworkAlpha = 0.22f,
            )
        }
    }
}

// ==================== 流光背景 ====================

/** 封面舞台：根据分到的可用宽高自适应尺寸，竖屏与横屏双栏共用。 */
@Composable
private fun PlayerCoverStage(
    playback: PlaybackController,
    song: Song,
    queue: List<Song>,
    isPlaying: Boolean,
    isBuffering: Boolean,
    p: PlayerPalette,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val side = PlayerLayout.coverSideDp(maxWidth.value, maxHeight.value).dp
        val behind = remember(queue, song.id) {
            val index = queue.indexOfFirst { it.id == song.id }
            if (index < 0 || queue.size <= 1) {
                emptyList()
            } else {
                (1..2).map { k -> queue[(index + k) % queue.size] }
            }
        }
        PlayerCoverStack(
            song = song,
            behind = behind,
            side = side,
            p = p,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onTap = { playback.togglePlayPause() },
            onNext = { playback.next() },
            onPrev = { playback.previous() },
        )
    }
}

/**
 * 把当前歌曲封面做成一张放大、模糊、低透明度的氛围底图。
 * 模糊放在 graphicsLayer 缩放之后；换歌时交叉淡化，避免背景突然跳色。
 */
@Composable
private fun ArtworkAtmosphere(
    url: String?,
    alpha: Float,
    blurRadius: Dp,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = url.orEmpty(),
        transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(420)) },
        label = "artwork-atmosphere",
        modifier = modifier,
    ) { cover ->
        if (cover.isBlank()) {
            Box(modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.26f
                        scaleY = 1.26f
                        this.alpha = alpha
                    }
                    .blur(blurRadius),
            )
        }
    }
}

/**
 * 只音式「流体封面」氛围层：整张封面缓慢左右摇摆旋转，并随呼吸轻微放大缩小；
 * 模糊放在缩放之后，换歌时交叉淡化（900ms 进入 / 700ms 退出）。
 * 旋转与缩放只在 graphicsLayer 中读取动画值，不触发重组。缩放 ≥1.6 保证竖屏旋转时四角不会露底。
 */
@Composable
private fun FluidCoverAtmosphere(
    url: String?,
    alpha: Float,
    blurRadius: Dp,
    sway: State<Float>,
    breath: State<Float>,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = url.orEmpty(),
        transitionSpec = { fadeIn(tween(900)) togetherWith fadeOut(tween(700)) },
        label = "fluid-cover-atmosphere",
        modifier = modifier,
    ) { cover ->
        if (cover.isBlank()) {
            Box(modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 0 → +12° → 0 → -12° → 0，一圈 48s
                        rotationZ = sin(sway.value * 2f * PI.toFloat()) * 12f
                        val s = 1.62f + 0.12f * breath.value
                        scaleX = s
                        scaleY = s
                        this.alpha = alpha
                    }
                    .blur(blurRadius),
            )
        }
    }
}

@Composable
private fun PlayerAurora(p: PlayerPalette, song: Song?, modifier: Modifier = Modifier) {
    if (LocalAnime.current) {
        AnimePlayerAurora(song = song, modifier = modifier)
        return
    }
    if (LocalWinter.current) {
        WinterPlayerAurora(song = song, modifier = modifier)
        return
    }
    val transition = rememberInfiniteTransition(label = "player-aurora")
    val t1 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "blob1",
    )
    val t2 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(19000, easing = LinearEasing), RepeatMode.Reverse),
        label = "blob2",
    )
    val t3 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Reverse),
        label = "blob3",
    )
    val t4 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(25000, easing = LinearEasing), RepeatMode.Reverse),
        label = "blob4",
    )
    val sheen = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "sheen",
    )
    Box(modifier = modifier) {
        // 先把当前封面铺成模糊的环境底图，再叠主题色蒙层与柔光，画面会随歌曲变化
        ArtworkAtmosphere(
            url = song?.coverUrl,
            alpha = p.artworkAlpha,
            blurRadius = 52.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(p.bg)))
        // 顶部中心的大范围径向高光：让背景从「上亮下暗」过渡，卡面更有空间感
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(p.glow, Color.Transparent),
                            center = Offset(size.width * 0.5f, -size.height * 0.06f),
                            radius = size.height * 0.86f,
                        ),
                    )
                },
        )
        FloatingBlob(
            color = p.blob[0],
            size = 300.dp,
            phase = t1,
            intensity = p.blobIntensity,
            modifier = Modifier.align(Alignment.TopStart).offset(x = (-80).dp, y = (-90).dp),
        )
        FloatingBlob(
            color = p.blob[1],
            size = 320.dp,
            phase = t2,
            intensity = p.blobIntensity,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 90.dp, y = 40.dp),
        )
        FloatingBlob(
            color = p.blob[2],
            size = 280.dp,
            phase = t3,
            intensity = p.blobIntensity,
            modifier = Modifier.align(Alignment.BottomStart).offset(x = (-80).dp, y = (-110).dp),
        )
        FloatingBlob(
            color = p.blob[3],
            size = 250.dp,
            phase = t4,
            intensity = p.blobIntensity * 0.75f,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 70.dp, y = (-30).dp),
        )
        // 底部渐暗托底：压住柔光斑与封面底图，保证歌词卡与控制台文字始终清晰
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to if (p.dark) Color(0x66080C1A) else Color(0x66FFFFFF),
                    ),
                ),
        )
        // 斜向流光：一条很淡的白色光带循环扫过（在 draw 阶段读动画值，不引起重组）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val ph = sheen.value
                    val w = size.width
                    val h = size.height
                    val band = w * 0.55f
                    val x = -band + (w + band * 2f) * ph
                    rotate(degrees = 16f, pivot = Offset(w / 2f, h / 2f)) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = p.sheenAlpha),
                                    Color.White.copy(alpha = p.sheenAlpha * 0.12f),
                                    Color.Transparent,
                                ),
                                startX = x,
                                endX = x + band,
                            ),
                            topLeft = Offset(x, -h * 0.5f),
                            size = Size(band, h * 2f),
                        )
                    }
                },
        )
    }
}

@Composable
private fun FloatingBlob(
    color: Color,
    size: Dp,
    phase: State<Float>,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    AuroraBlob(
        color = color,
        size = size,
        intensity = intensity,
        modifier = modifier.graphicsLayer {
            val a = phase.value * 2f * PI.toFloat()
            translationX = sin(a) * 18.dp.toPx()
            translationY = cos(a) * 24.dp.toPx()
            val s = 1f + 0.08f * sin(a + 0.9f)
            scaleX = s
            scaleY = s
        },
    )
}

/** 白猫日和播放页背景：柔和纸感底 + 当前歌曲对应的透明角色插画。 */
@Composable
private fun AnimePlayerAurora(song: Song?, modifier: Modifier = Modifier) {
    val arts = listOf(
        R.drawable.anime_grey_bow,
        R.drawable.anime_grey_pawpin,
        R.drawable.anime_blonde_maid,
        R.drawable.anime_grey_full,
    )
    val art = remember(song?.id) {
        arts[((song?.id?.hashCode() ?: 0) and 0x7fffffff) % arts.size]
    }
    Box(modifier = modifier) {
        AnimeBackdrop(Modifier.fillMaxSize())
        Image(
            painter = painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.78f)
                .graphicsLayer { alpha = 0.22f },
        )
    }
}

/**
 * 冬日播放页背景：冰蓝雪景（冰月 / 极光 / 雪丘 / 冰晶）+ 一层很淡的封面色彩氛围。
 * 与默认「流体封面 + 柔光斑」和白猫日和「纸感底 + 角色立绘」是三套完全不同的氛围。
 */
@Composable
private fun WinterPlayerAurora(song: Song?, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        WinterBackdrop(Modifier.fillMaxSize())
        ArtworkAtmosphere(
            url = song?.coverUrl,
            alpha = 0.10f,
            blurRadius = 64.dp,
            modifier = Modifier.fillMaxSize(),
        )
        // 顶部冷白高光，让封面舞台从雪景里浮出来
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(size.width * 0.5f, -size.height * 0.05f),
                            radius = size.height * 0.72f,
                        ),
                    )
                },
        )
    }
}

// ==================== 顶栏 ====================

@Composable
private fun PlayerTopBar(
    song: Song?,
    isPlaying: Boolean,
    p: PlayerPalette,
    onBack: () -> Unit,
    onDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(Icons.Rounded.KeyboardArrowDown, "收起", p.ink, onClick = onBack)
        // 顶栏只保留状态胶囊（歌名已在下方信息区展示，不再重复占一行）
        Row(
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .glass(shape = RoundedCornerShape(50), light = true, elevation = 1.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LocalAnime.current) {
                    Image(
                        painter = painterResource(R.drawable.anime_grey_pawpin),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                PlayingDot(active = isPlaying && song != null, p = p)
                Spacer(Modifier.width(7.dp))
                AnimatedContent(
                    targetState = song != null,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                    label = "playing-state",
                ) { hasSong ->
                    Text(
                        text = if (hasSong) "正在播放" else "暂无播放",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.ink2,
                            letterSpacing = 1.8.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
        CircleIcon(
            icon = Icons.Rounded.Info,
            desc = "歌曲详情",
            tint = if (song != null) p.ink else p.ink.copy(alpha = 0.3f),
            onClick = onDetail,
            enabled = song != null,
        )
    }
}

/** 顶栏播放状态的小圆点：播放时缓慢呼吸，暂停时安静常亮。 */
@Composable
private fun PlayingDot(active: Boolean, p: PlayerPalette) {
    val transition = rememberInfiniteTransition(label = "playing-dot")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "playing-dot-pulse",
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .graphicsLayer {
                val k = if (active) pulse else 0.55f
                alpha = k
                scaleX = 0.82f + 0.18f * k
                scaleY = 0.82f + 0.18f * k
            }
            .background(if (active) p.accent else p.ink3, CircleShape),
    )
}

@Composable
private fun CircleIcon(
    icon: ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .glass(shape = CircleShape, light = true, elevation = 2.dp)
            .clip(CircleShape)
            .focusRing(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

// ==================== 叠层封面 ====================

@Composable
private fun PlayerCoverStack(
    song: Song,
    behind: List<Song>,
    side: Dp,
    p: PlayerPalette,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTap: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    // 拖动位移（px）；松手用 spring 回弹
    var dragX by remember(song.id) { mutableFloatStateOf(0f) }
    // 换歌时的 pop：0.94 缩小 + 略微下移淡入 → 1
    val pop = remember(song.id) { Animatable(0f) }
    LaunchedEffect(song.id) {
        pop.snapTo(0f)
        pop.animateTo(1f, tween(durationMillis = 520, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)))
    }
    // 封面背后的主题色呼吸光晕：播放时缓慢明暗，暂停时安静收住
    val glowTransition = rememberInfiniteTransition(label = "cover-halo")
    val glowPulse by glowTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
        label = "cover-halo-pulse",
    )
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = Modifier
            .size(side)
            .pointerInput(side) {
                val threshold = 56.dp.toPx()
                var crossed = false
                detectDragGestures(
                    onDragStart = { crossed = false },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                        // 越过切歌阈值时给一次触感反馈，让「松手就切」有确认感
                        if (!crossed && abs(dragX) >= threshold) {
                            crossed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragEnd = {
                        val dx = dragX
                        scope.launch {
                            animate(
                                initialValue = dragX,
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ) { value, _ -> dragX = value }
                        }
                        if (dx <= -threshold) onNext() else if (dx >= threshold) onPrev()
                    },
                    onDragCancel = {
                        scope.launch {
                            animate(
                                initialValue = dragX,
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ) { value, _ -> dragX = value }
                        }
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            )
            .semantics { contentDescription = "专辑封面，点按播放或暂停，左右滑动切歌" },
        contentAlignment = Alignment.Center,
    ) {
        // 1. 主题色柔光：把封面从背景里「托」出来
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.30f
                    scaleY = 1.30f
                }
                .drawBehind {
                    val k = if (isPlaying) glowPulse else 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                p.accent.copy(alpha = if (p.dark) 0.30f * k else 0.22f * k),
                                p.accent.copy(alpha = 0.06f * k),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 0.62f,
                        ),
                        radius = size.minDimension * 0.62f,
                        center = center,
                    )
                },
        )

        // 2. 后两层：向左右轻轻扇开（队列里接下来的歌；不够就用玻璃底占位）
        CoverLayer(
            song = behind.getOrNull(1),
            p = p,
            shape = shape,
            tx = (-18).dp,
            ty = 4.dp,
            scale = 0.90f,
            alpha = 0.40f,
            rotationZ = -7f,
        )
        CoverLayer(
            song = behind.getOrNull(0),
            p = p,
            shape = shape,
            tx = 18.dp,
            ty = 2.dp,
            scale = 0.93f,
            alpha = 0.62f,
            rotationZ = 6f,
        )

        // 3. 前卡：跟手位移 + 轻微旋转 + 轻抬；换歌 pop；玻璃斜向高光 + 底部暗角 + 渐变亮边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val k = pop.value
                    translationX = dragX * 0.4f
                    rotationZ = dragX * 0.03f
                    // 拖动幅度越大，卡片轻轻「抬起」一点点（缩小 2% 以内），像被捏起来
                    val lift = (abs(dragX) / 620f).coerceIn(0f, 1f)
                    val s = (0.94f + 0.06f * k) * (1f - 0.02f * lift)
                    scaleX = s
                    scaleY = s
                    alpha = 0.35f + 0.65f * k
                    translationY = (1f - k) * 8.dp.toPx() - 4.dp.toPx() * lift
                }
                .shadow(22.dp, shape, clip = false, ambientColor = p.shadow, spotColor = p.accent.copy(alpha = 0.35f))
                .clip(shape)
                .background(p.g.glassBgStrong),
        ) {
            CoverImage(url = song.coverUrl, modifier = Modifier.fillMaxSize(), shape = shape)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = p.gloss),
                                Color.White.copy(alpha = p.gloss * 0.18f),
                                Color.Transparent,
                            ),
                            start = Offset.Zero,
                            end = Offset(900f, 640f),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.26f),
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.4.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f),
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.28f),
                            ),
                        ),
                        shape = shape,
                    ),
            )
            if (isBuffering) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(34.dp)
                        .glass(shape = CircleShape, strong = true, elevation = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        color = p.ink,
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverLayer(
    song: Song?,
    p: PlayerPalette,
    shape: Shape,
    tx: Dp,
    ty: Dp,
    scale: Float,
    alpha: Float,
    rotationZ: Float = 0f,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = tx.toPx()
                translationY = ty.toPx()
                scaleX = scale
                scaleY = scale
                this.rotationZ = rotationZ
                this.alpha = alpha
            }
            .shadow(10.dp, shape, clip = false, ambientColor = p.shadow, spotColor = p.shadow)
            .clip(shape),
    ) {
        if (song != null && song.coverUrl.isNotEmpty()) {
            CoverImage(url = song.coverUrl, modifier = Modifier.fillMaxSize(), shape = shape)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(p.g.glassBgStrong, p.g.glassBgLight))),
            )
        }
        // 后层也补一圈淡描边，和玻璃背景融在一起不显生硬
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        )
    }
}

// ==================== 信息区 ====================

@Composable
private fun PlayerInfoRow(
    song: Song,
    quality: Quality,
    isFavorite: Boolean,
    p: PlayerPalette,
    onQuality: () -> Unit,
    onArtist: (ArtistInfo) -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 切歌时歌名 / 歌手 / 音质整体轻微上滑淡入替换
        AnimatedContent(
            targetState = song,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(tween(340, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f))) { it / 5 }) togetherWith
                    (fadeOut(tween(160)) + slideOutVertically(tween(220)) { -it / 7 })
            },
            label = "song-info",
            modifier = Modifier.weight(1f),
        ) { s ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = s.name,
                    style = TextStyle(
                        fontSize = 23.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = p.ink,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val singerId = s.singerId.toLongOrNull() ?: 0L
                val singerName = s.singer.ifBlank { "未知歌手" }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 点歌手名 / 小箭头进入歌手主页；整段剩余区域都是点击热区
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .focusRing(RoundedCornerShape(50))
                            .clickable(enabled = singerId > 0L) {
                                onArtist(ArtistInfo(authorId = singerId, name = singerName))
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = singerName,
                            style = TextStyle(fontSize = 12.5.sp, color = p.ink2, letterSpacing = 0.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (singerId > 0L) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = p.ink3,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    QualityChip(quality = quality, p = p, onClick = onQuality)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        PlayerFavoriteButton(isFavorite = isFavorite, p = p, onClick = onFavorite)
    }
}

/** 音质胶囊：放在歌手行右侧，告诉用户当前音质并可直接点击切换。 */
@Composable
private fun QualityChip(quality: Quality, p: PlayerPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .height(23.dp)
            .glass(shape = shape, light = true, elevation = 1.dp)
            .focusRing(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = quality.label,
            style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = p.ink2, letterSpacing = 0.4.sp),
            maxLines = 1,
        )
    }
}

/** 信息区右侧的快速收藏：点按有弹性反馈，已收藏时用主题色高亮。 */
@Composable
private fun PlayerFavoriteButton(isFavorite: Boolean, p: PlayerPalette, onClick: () -> Unit) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val tint by animateColorAsState(
        targetValue = if (isFavorite) p.accent else p.ink2,
        animationSpec = tween(220),
        label = "favorite-tint",
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .glass(shape = CircleShape, strong = isFavorite, elevation = 5.dp)
            .clip(CircleShape)
            .focusRing(CircleShape)
            .clickable {
                scope.launch {
                    scale.snapTo(0.82f)
                    scale.animateTo(1.14f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
                    scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
                }
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "取消收藏" else "收藏",
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

// ==================== 迷你歌词 ====================

private fun miniLyricStyle(active: Boolean) = TextStyle(
    fontSize = 11.5.sp,
    lineHeight = 20.sp,
    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
    letterSpacing = 0.8.sp,
)

@Composable
private fun MiniLyricBar(
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    loading: Boolean,
    failed: Boolean,
    p: PlayerPalette,
    onExpand: () -> Unit,
    onOpenOptions: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasLyrics = lines.isNotEmpty()
    val shape = RoundedCornerShape(18.dp)
    val barBrush = if (failed) {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)))
    } else {
        Brush.verticalGradient(p.accentGrad)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .glass(shape = shape, light = true, elevation = 2.dp)
            .clip(shape)
            .focusRing(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                when {
                    hasLyrics -> onExpand()
                    failed -> onRetry()
                    else -> onOpenOptions()
                }
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧主题色短竖条：一眼区分「当前歌词」
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .background(barBrush, RoundedCornerShape(50)),
        )
        Spacer(Modifier.width(9.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (!hasLyrics) {
                Text(
                    text = when {
                        loading -> "歌词加载中…"
                        failed -> "歌词加载失败 · 点按重试"
                        else -> "暂无歌词 · 点这里搜索歌词"
                    },
                    style = miniLyricStyle(active = false),
                    color = if (failed) MaterialTheme.colorScheme.error else p.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                val idx = if (currentIndex >= 0) currentIndex else 0
                AnimatedContent(
                    targetState = idx,
                    transitionSpec = {
                        (slideInVertically(tween(450, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f))) { it } + fadeIn(tween(320))) togetherWith
                            (slideOutVertically(tween(280)) { -it } + fadeOut(tween(220)))
                    },
                    label = "mini-lyric",
                ) { i ->
                    val line = lines.getOrNull(i)
                    if (line != null) {
                        val active = i == currentIndex
                        if (active && line.isWordByWord) {
                            // KRC 逐字：底色淡 + 主题色按进度从左扫到右
                            val progress = KrcParser.lineProgress(line, positionMs)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = line.text,
                                    color = p.ink3,
                                    style = miniLyricStyle(active = true),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = line.text,
                                    color = p.accent,
                                    style = miniLyricStyle(active = true),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .drawWithContent {
                                            val w = size.width * progress.coerceIn(0f, 1f)
                                            if (w > 0f) clipRect(right = w) { this@drawWithContent.drawContent() }
                                        },
                                )
                            }
                        } else {
                            Text(
                                text = line.text,
                                color = if (active) p.accent else p.ink3,
                                style = miniLyricStyle(active = active),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = if (hasLyrics) "展开歌词" else "歌词选项",
            tint = p.ink3.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp),
        )
    }
}

// ==================== 底部控制台 ====================

/**
 * 一体化玻璃控制台：把原本分散的进度条、主控制行与工具行收进同一块面板，
 * 让页面下半部只有一个视觉焦点，也给封面留出更稳定的空间。
 */
@Composable
private fun PlayerControlDeck(
    state: PlayerUiState,
    pos: Long,
    duration: Long,
    spectrum: List<Float>,
    spectrumOn: Boolean,
    fxActive: Boolean,
    p: PlayerPalette,
    playback: PlaybackController,
    onSeek: (Long) -> Unit,
    onComments: () -> Unit,
    onFx: () -> Unit,
    onVolume: () -> Unit,
    onShare: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glass(shape = shape, strong = true, elevation = 14.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        if (spectrumOn && spectrum.isNotEmpty()) {
            SpectrumBars(
                bars = spectrum,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .padding(horizontal = 6.dp)
                    .padding(bottom = 3.dp),
            )
        }
        PlayerProgress(pos = pos, duration = duration, p = p, onSeek = onSeek)
        Spacer(Modifier.height(2.dp))
        PlayerControls(state = state, p = p, playback = playback)
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(p.ink.copy(alpha = if (p.dark) 0.10f else 0.07f)),
        )
        Spacer(Modifier.height(3.dp))
        PlayerTools(
            fxActive = fxActive,
            p = p,
            onComments = onComments,
            onFx = onFx,
            onVolume = onVolume,
            onShare = onShare,
            onQueue = onQueue,
        )
    }
}

/**
 * 信息区 + 歌词卡 + 底部控制台。竖屏时紧跟在封面下方，横屏双栏时放在右侧可滚动面板里。
 */
@Composable
private fun PlayerMetaPanel(
    song: Song,
    quality: Quality,
    isFavorite: Boolean,
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    state: PlayerUiState,
    spectrum: List<Float>,
    spectrumOn: Boolean,
    fxActive: Boolean,
    lyricLoading: Boolean,
    lyricRetryable: Boolean,
    lyricError: String?,
    p: PlayerPalette,
    playback: PlaybackController,
    entered: Boolean,
    enterBase: Int,
    onQuality: () -> Unit,
    onArtist: (ArtistInfo) -> Unit,
    onFavorite: () -> Unit,
    onExpandLyrics: () -> Unit,
    onOpenLyricsOptions: () -> Unit,
    onRetryLyric: () -> Unit,
    onComments: () -> Unit,
    onFx: () -> Unit,
    onVolume: () -> Unit,
    onShare: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PlayerInfoRow(
            song = song,
            quality = quality,
            isFavorite = isFavorite,
            p = p,
            onQuality = onQuality,
            onArtist = onArtist,
            onFavorite = onFavorite,
            modifier = Modifier.pageEnter(enterBase, entered),
        )
        Spacer(Modifier.height(8.dp))
        MiniLyricBar(
            lines = lines,
            currentIndex = currentIndex,
            positionMs = positionMs,
            loading = lyricLoading,
            failed = lyricRetryable,
            p = p,
            onExpand = onExpandLyrics,
            onOpenOptions = onOpenLyricsOptions,
            onRetry = onRetryLyric,
            modifier = Modifier.pageEnter(enterBase + 1, entered),
        )
        val notice = state.error ?: lyricError
        if (notice != null) {
            val retryLyric = state.error == null && lyricRetryable
            Spacer(Modifier.height(5.dp))
            Text(
                text = notice,
                color = MaterialTheme.colorScheme.error,
                style = TextStyle(fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .then(
                        if (retryLyric) {
                            Modifier.clickable(onClick = onRetryLyric)
                        } else {
                            Modifier
                        },
                    ),
            )
        }
        Spacer(Modifier.height(10.dp))
        PlayerControlDeck(
            state = state,
            pos = positionMs,
            duration = state.durationMs,
            spectrum = spectrum,
            spectrumOn = spectrumOn,
            fxActive = fxActive,
            p = p,
            playback = playback,
            onSeek = playback::seekTo,
            onComments = onComments,
            onFx = onFx,
            onVolume = onVolume,
            onShare = onShare,
            onQueue = onQueue,
            modifier = Modifier.pageEnter(enterBase + 2, entered),
        )
    }
}

// ==================== 进度条 ====================

@Composable
private fun PlayerProgress(
    pos: Long,
    duration: Long,
    p: PlayerPalette,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    // 圆点半径平滑过渡（拖动时放大），不再瞬间跳变
    val knobRadius by animateDpAsState(if (dragging) 8.dp else 6.dp, label = "knob-radius")
    val shownFraction = when {
        dragging -> dragFraction
        duration > 0 -> (pos.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
    val transition = rememberInfiniteTransition(label = "progress-sheen")
    val shimmer = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        if (duration > 0) {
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
                            if (duration > 0) onSeek((dragFraction * duration).toLong())
                            dragging = false
                        },
                        onDragCancel = { dragging = false },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val cy = size.height / 2f
                val trackH = 4.dp.toPx()
                val cr = CornerRadius(trackH, trackH)
                val top = cy - trackH / 2f

                // 轨道
                drawRoundRect(
                    color = p.track,
                    topLeft = Offset(0f, top),
                    size = Size(w, trackH),
                    cornerRadius = cr,
                )

                // 已播放：主题色渐变 + 流光
                val fillW = w * shownFraction
                if (fillW > 0.5f) {
                    val fillWClamped = fillW.coerceIn(trackH, w)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(p.accentGrad, startX = 0f, endX = w),
                        topLeft = Offset(0f, top),
                        size = Size(fillWClamped, trackH),
                        cornerRadius = cr,
                    )
                    val ph = shimmer.value
                    val bandW = (fillWClamped * 0.65f).coerceAtLeast(24.dp.toPx())
                    val x = -bandW + (fillWClamped + bandW) * ph
                    clipRect(left = 0f, top = top, right = fillWClamped, bottom = top + trackH) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.62f), Color.Transparent),
                                startX = x,
                                endX = x + bandW,
                            ),
                            topLeft = Offset(x, top),
                            size = Size(bandW, trackH),
                        )
                    }
                }

                // 圆点（拖动时放大）
                val knobR = knobRadius.toPx()
                val kx = (w * shownFraction).coerceIn(knobR, (w - knobR).coerceAtLeast(knobR))
                if (dragging) {
                    // 拖动时圆点外圈带一圈主题色光晕
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(p.accent.copy(alpha = 0.40f), p.accent.copy(alpha = 0f)),
                            center = Offset(kx, cy),
                            radius = knobR * 2.6f,
                        ),
                        radius = knobR * 2.6f,
                        center = Offset(kx, cy),
                    )
                }
                drawCircle(
                    color = Color.Black.copy(alpha = 0.16f),
                    radius = knobR + 1.5.dp.toPx(),
                    center = Offset(kx, cy + 0.5.dp.toPx()),
                )
                drawCircle(color = Color.White, radius = knobR, center = Offset(kx, cy))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timeStyle = TextStyle(
                fontSize = 10.5.sp,
                fontWeight = if (dragging) FontWeight.SemiBold else FontWeight.Normal,
                color = if (dragging) p.accent else p.ink2.copy(alpha = 0.85f),
                letterSpacing = 0.6.sp,
                fontFeatureSettings = "tnum",
            )
            Text(
                text = Format.time(if (dragging) (dragFraction * duration).toLong() else pos),
                style = timeStyle,
            )
            Spacer(Modifier.weight(1f))
            Text(text = Format.time(duration), style = timeStyle)
        }
    }
}

// ==================== 工具行 ====================

@Composable
private fun PlayerTools(
    fxActive: Boolean,
    p: PlayerPalette,
    onComments: () -> Unit,
    onFx: () -> Unit,
    onVolume: () -> Unit,
    onShare: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolIcon(Icons.Rounded.ChatBubbleOutline, p.ink2, "评论", onComments)
        ToolIcon(Icons.Rounded.GraphicEq, if (fxActive) p.accent else p.ink2, "音效", onFx)
        ToolIcon(Icons.AutoMirrored.Rounded.VolumeUp, p.ink2, "音量", onVolume)
        ToolIcon(Icons.Rounded.Share, p.ink2, "分享", onShare)
        ToolIcon(Icons.AutoMirrored.Rounded.QueueMusic, p.ink2, "播放队列", onQueue)
    }
}

@Composable
private fun ToolIcon(
    icon: ImageVector,
    tint: Color,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tintColor by animateColorAsState(
        targetValue = tint,
        animationSpec = tween(220),
        label = "tool-tint",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "tool-press",
    )
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .focusRing(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tintColor, modifier = Modifier.size(20.dp))
    }
}

// ==================== 控制行 ====================

/** 下一个倍速（在 [SPEEDS] 里循环）。 */
private fun nextSpeed(current: Float): Float {
    val list = SPEEDS
    val index = list.indexOfFirst { abs(it - current) < 0.001f }
    return list[(index + 1).mod(list.size)]
}

@Composable
private fun PlayerControls(
    state: PlayerUiState,
    p: PlayerPalette,
    playback: PlaybackController,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayModeChip(
            state = state,
            p = p,
            onCycle = { playback.cyclePlayMode() },
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        SkipButton(
            icon = Icons.Rounded.SkipPrevious,
            desc = "上一首",
            tint = p.ink,
            enabled = true,
            onClick = { playback.previous() },
        )
        Spacer(Modifier.width(2.dp))
        PlayButton(state = state, p = p, onToggle = { playback.togglePlayPause() })
        Spacer(Modifier.width(2.dp))
        SkipButton(
            icon = Icons.Rounded.SkipNext,
            desc = "下一首",
            tint = if (state.hasNext) p.ink else p.ink.copy(alpha = 0.28f),
            enabled = state.hasNext,
            onClick = { playback.next() },
        )
        Spacer(Modifier.width(4.dp))
        SpeedChip(
            speed = state.speed,
            p = p,
            onCycle = { playback.setSpeed(nextSpeed(state.speed)) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SkipButton(
    icon: ImageVector,
    desc: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .focusRing(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = tint,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun PlayButton(state: PlayerUiState, p: PlayerPalette, onToggle: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "play-ripple")
    val ripple = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "play-press",
    )
    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r0 = size.minDimension / 2f
            if (state.isPlaying) {
                val f = ripple.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(p.accent.copy(alpha = 0.36f * (1f - f)), p.accent.copy(alpha = 0f)),
                        center = center,
                        radius = r0 * (0.74f + 0.24f * f),
                    ),
                    radius = r0 * (0.74f + 0.24f * f),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            } else {
                drawCircle(
                    color = p.accent.copy(alpha = 0.22f),
                    radius = r0 * 0.92f,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = p.accent.copy(alpha = 0.55f),
                    spotColor = p.accent.copy(alpha = 0.55f),
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(p.playGrad))
                .focusRing(CircleShape)
                .clickable(interactionSource = interaction, indication = null, onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (state.isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                )
            } else {
                // 播放 / 暂停图标切换带缩放淡入，不硬切
                AnimatedContent(
                    targetState = state.isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(initialScale = 0.6f, animationSpec = tween(220))) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.6f, animationSpec = tween(160)))
                    },
                    label = "play-icon",
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedChip(
    speed: Float,
    p: PlayerPalette,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(32.dp)
            .glass(shape = shape, light = true, elevation = 1.dp)
            .focusRing(shape)
            .clickable(onClick = onCycle)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = speedLabel(speed),
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.8f))
            },
            label = "speed-label",
        ) { label ->
            Text(
                text = label,
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.ink2),
                maxLines = 1,
            )
        }
    }
}

/** 播放顺序（随机 + 循环合并后的四种状态）。 */
private enum class PlayOrder(val label: String, val icon: ImageVector) {
    ListLoop("循环", Icons.Rounded.Repeat),
    Single("单曲", Icons.Rounded.RepeatOne),
    Order("顺序", Icons.Rounded.Repeat),
    Shuffle("随机", Icons.Rounded.Shuffle),
}

/**
 * 播放顺序胶囊（2.0.2）：把原来的「随机」与「循环模式」两个小圆钮融合为一枚玻璃胶囊，
 * 点一下按 循环 → 单曲 → 顺序 → 随机 轮换，图标 + 文字一起切换，与右侧倍速胶囊同高同样式。
 */
@Composable
private fun PlayModeChip(
    state: PlayerUiState,
    p: PlayerPalette,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = when {
        state.shuffle -> PlayOrder.Shuffle
        state.repeatMode == Player.REPEAT_MODE_ONE -> PlayOrder.Single
        state.repeatMode == Player.REPEAT_MODE_OFF -> PlayOrder.Order
        else -> PlayOrder.ListLoop
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(32.dp)
            .glass(shape = shape, light = true, elevation = 1.dp)
            .focusRing(shape)
            .clickable(onClick = onCycle)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.8f))
            },
            label = "play-mode",
        ) { m ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = m.icon,
                    contentDescription = "播放顺序：${m.label}",
                    tint = if (m == PlayOrder.Order) p.ink2 else p.accent,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = m.label,
                    style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = p.ink2),
                    maxLines = 1,
                )
            }
        }
    }
}

// ==================== 全屏歌词 ====================

/**
 * 全屏歌词背景（固定深色）：
 * - 页面始终是固定的深色底，不再读取主题背景 / 主题蒙层；这样固定的白字、灰字在浅色和深色主题下都清楚。
 * - 中层 [FluidCoverAtmosphere] 让当前封面缓慢摇摆旋转、呼吸缩放，换歌交叉淡化；封面仍会带来歌曲自身的色彩。
 * - 四团光斑与顶部光晕使用固定冷灰配色（不随主题色变化），所有动画值只在绘制 / 图层阶段读取，不触发重组。
 */
@Composable
private fun LyricsBackdrop(
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    if (LocalAnime.current) {
        AnimeLyricsBackdrop(coverUrl = coverUrl, modifier = modifier)
        return
    }
    if (LocalWinter.current) {
        WinterLyricsBackdrop(coverUrl = coverUrl, modifier = modifier)
        return
    }
    val transition = rememberInfiniteTransition(label = "lyrics-backdrop")
    val b1 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics-fluid1",
    )
    val b2 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(21000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics-fluid2",
    )
    val b3 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(27000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics-fluid3",
    )
    val b4 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(34000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics-fluid4",
    )
    val sway = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(48000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics-sway",
    )
    val breath = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics-breath",
    )
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(LyricPageDarkTop, LyricPageDarkBottom)),
        ),
    ) {
        // 流体封面：缓慢摇摆旋转 + 呼吸缩放 + 大半径模糊
        FluidCoverAtmosphere(
            url = coverUrl,
            alpha = 0.42f,
            blurRadius = 42.dp,
            sway = sway,
            breath = breath,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    // 固定暗幕：不随主题变化，压住封面颜色，保证白字 / 灰字对比度
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color(0xCC08090D),
                            0.45f to Color(0x9908090D),
                            1f to Color(0xD908090D),
                        ),
                    )
                    // 顶部固定中性光晕
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LyricGlowColor.copy(alpha = 0.12f),
                                Color.Transparent,
                            ),
                            center = Offset(w * 0.5f, -h * 0.03f),
                            radius = h * 0.62f,
                        ),
                    )
                    val blobColor = 0.12f
                    val blobMid = 0.05f
                    val blobs = LyricBlobPalette
                    val blend = BlendMode.Screen
                    // 流体光斑 1：左上
                    val c1 = Offset(w * (0.24f + 0.20f * b1.value), h * (0.30f + 0.10f * b2.value))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                blobs[0].copy(alpha = blobColor),
                                blobs[0].copy(alpha = blobMid),
                                Color.Transparent,
                            ),
                            center = c1,
                            radius = w * 0.92f,
                        ),
                        radius = w * 0.92f,
                        center = c1,
                        blendMode = blend,
                    )
                    // 流体光斑 2：右上
                    val c2 = Offset(w * (0.80f - 0.16f * b2.value), h * (0.32f + 0.16f * b3.value))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                blobs[1].copy(alpha = blobColor),
                                blobs[1].copy(alpha = blobMid),
                                Color.Transparent,
                            ),
                            center = c2,
                            radius = w * 0.82f,
                        ),
                        radius = w * 0.82f,
                        center = c2,
                        blendMode = blend,
                    )
                    // 流体光斑 3：左下
                    val c3 = Offset(w * (0.30f + 0.18f * b3.value), h * (0.74f - 0.10f * b1.value))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                blobs[2].copy(alpha = blobColor),
                                blobs[2].copy(alpha = blobMid),
                                Color.Transparent,
                            ),
                            center = c3,
                            radius = w * 0.86f,
                        ),
                        radius = w * 0.86f,
                        center = c3,
                        blendMode = blend,
                    )
                    // 流体光斑 4：右下
                    val c4 = Offset(w * (0.76f + 0.12f * b4.value), h * (0.70f + 0.12f * b2.value))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                blobs[3].copy(alpha = blobColor * 0.9f),
                                blobs[3].copy(alpha = blobMid * 0.9f),
                                Color.Transparent,
                            ),
                            center = c4,
                            radius = w * 0.76f,
                        ),
                        radius = w * 0.76f,
                        center = c4,
                        blendMode = blend,
                    )
                    // 斜向流光：让整块背景有方向性的通透高光
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(
                                LyricGlowColor.copy(alpha = 0.06f),
                                Color.Transparent,
                                LyricGlowColor.copy(alpha = 0.04f),
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h),
                        ),
                        blendMode = blend,
                    )
                    // 上下渐隐：顶栏 / 底部进度条区域压一点，保证文字可读
                    val edge = Color(0xF208090D)
                    val edgeSoft = Color(0x9908090D)
                    drawRect(
                        Brush.verticalGradient(
                            0f to edge,
                            0.10f to edgeSoft,
                            0.30f to Color.Transparent,
                            0.80f to Color.Transparent,
                            1f to edge,
                        ),
                    )
                },
        )
    }
}

/**
 * 冬日的沉浸歌词背景：固定深蓝雪夜 —— 冰月、极光弧带、缓慢飘落的雪与星点。
 * 仍是固定深色页面，歌词保持已播放白 / 未播放灰的语义；雪花 / 极光只在绘制阶段读动画值。
 */
@Composable
private fun WinterLyricsBackdrop(coverUrl: String?, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "winter-lyrics")
    val slow by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(17000, easing = LinearEasing), RepeatMode.Restart),
        label = "winter-lyrics-slow",
    )
    val fast by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "winter-lyrics-fast",
    )
    val twinkle by transition.animateFloat(
        0.35f, 0.9f,
        infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "winter-lyrics-twinkle",
    )
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF0B2036), Color(0xFF12314F), Color(0xFF0A1B2E))),
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val s = minOf(w, h)
            // 冰月
            val moon = Offset(w * 0.80f, h * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE8F6FF).copy(alpha = 0.42f),
                        Color(0xFF9FD3FF).copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = moon,
                    radius = s * 0.44f,
                ),
                radius = s * 0.44f,
                center = moon,
            )
            drawCircle(color = Color(0xFFEAF7FF).copy(alpha = 0.86f), radius = s * 0.062f, center = moon)
            // 极光弧带（随 slow 缓慢起伏）
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF7FD0FF).copy(alpha = 0.20f),
                        Color(0xFF9AE4FF).copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h * 0.5f),
                ),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(-w * 0.20f, -h * 0.40f + slow * 28f),
                size = Size(w * 1.4f, h * 0.95f),
                style = Stroke(width = s * 0.05f, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xFFB9E3FF).copy(alpha = 0.12f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(w, h * 0.6f),
                ),
                startAngle = 198f,
                sweepAngle = 146f,
                useCenter = false,
                topLeft = Offset(-w * 0.08f, -h * 0.46f + slow * 20f),
                size = Size(w * 1.3f, h * 0.98f),
                style = Stroke(width = s * 0.018f, cap = StrokeCap.Round),
            )
            // 星点
            for (i in 0 until 22) {
                val fx = winterUnit(i, 1)
                val fy = winterUnit(i, 2) * 0.68f
                drawCircle(
                    color = Color(0xFFEAF7FF).copy(alpha = twinkle * (0.35f + 0.5f * winterUnit(i, 3))),
                    radius = s * (0.0022f + 0.0028f * winterUnit(i, 4)),
                    center = Offset(w * fx, h * fy),
                )
            }
            // 飘雪：两组不同速度，避免同时落下的整齐感
            for (i in 0 until 54) {
                val fx = winterUnit(i + 40, 11)
                val phase = winterUnit(i + 40, 12)
                val speedMix = winterUnit(i + 40, 13)
                val cycle = ((if (speedMix > 0.55f) fast else slow) * (0.8f + speedMix * 0.6f) + phase) % 1f
                val radius = s * (0.004f + 0.006f * winterUnit(i + 40, 14))
                val x = w * fx + sin(cycle * TAU * 1.2f + phase * TAU) * s * 0.02f
                val y = -s * 0.05f + cycle * h * 1.05f
                drawCircle(
                    color = Color(0xFFDFF2FF).copy(alpha = 0.35f + 0.45f * winterUnit(i + 40, 15)),
                    radius = radius,
                    center = Offset(x, y),
                )
            }
        }
        // 固定深色幕，保证白 / 灰歌词对比度
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x990A1420),
                        0.42f to Color(0x660A1420),
                        1f to Color(0x990A1420),
                    ),
                ),
        )
    }
}

private const val TAU = 6.2831855f

private fun winterUnit(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}

/**
 * 白猫日和的沉浸歌词背景：
 * 保留全屏歌词固定的深色底与白 / 灰歌词语义，只把后面的流体封面换成
 * 深蓝紫夜空 + 缓慢呼吸的透明角色插画 + 星点，保证可读性的同时继续有主题存在感。
 */
@Composable
private fun AnimeLyricsBackdrop(coverUrl: String?, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "anime-lyrics-backdrop")
    val drift = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "anime-lyrics-drift",
    )
    val twinkle = transition.animateFloat(
        0.35f, 0.9f,
        infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "anime-lyrics-twinkle",
    )
    val arts = listOf(
        R.drawable.anime_grey_full,
        R.drawable.anime_grey_bow,
        R.drawable.anime_grey_pawpin,
        R.drawable.anime_blonde_maid,
    )
    val art = arts[((coverUrl?.hashCode() ?: 0) and 0x7fffffff) % arts.size]
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(Color(0xFF1A1D33), Color(0xFF262340), Color(0xFF161D2E)),
            ),
        ),
    ) {
        Image(
            painter = painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drift.value
                    alpha = 0.52f + 0.08f * p
                    scaleX = 1.04f + 0.035f * p
                    scaleY = 1.04f + 0.035f * p
                    translationY = (-8.dp.toPx()) + p * 12.dp.toPx()
                },
        )
        // 固定深色幕：保证白 / 灰歌词在任何插画上都清楚
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xE60A0C14),
                        0.38f to Color(0xB30A0C14),
                        0.62f to Color(0xA60A0C14),
                        1f to Color(0xF20A0C14),
                    ),
                ),
        )
        // 星点与猫爪印装饰（绘制阶段读取动画值，不触发重组）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stars = listOf(
                Triple(0.12f, 0.16f, 0.006f),
                Triple(0.86f, 0.20f, 0.008f),
                Triple(0.22f, 0.34f, 0.004f),
                Triple(0.78f, 0.72f, 0.005f),
                Triple(0.10f, 0.84f, 0.007f),
                Triple(0.90f, 0.90f, 0.004f),
            )
            val a = twinkle.value
            stars.forEachIndexed { i, (fx, fy, s) ->
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFFFFE6F2).copy(alpha = a) else Color(0xFFD8EEFF).copy(alpha = a * 0.85f),
                    radius = shortSide(w, h) * s,
                    center = Offset(w * fx, h * fy),
                )
            }
            // 右上与左下各一枚很淡的爪印
            val unit = shortSide(w, h) * 0.045f
            listOf(
                Triple(0.90f, 0.12f, -18f),
                Triple(0.07f, 0.90f, 18f),
            ).forEach { (fx, fy, rot) ->
                rotate(degrees = rot, pivot = Offset(w * fx, h * fy)) {
                    val c = Offset(w * fx, h * fy)
                    drawOval(
                        color = Color.White.copy(alpha = 0.10f),
                        topLeft = Offset(c.x - unit * 0.34f, c.y - unit * 0.08f),
                        size = androidx.compose.ui.geometry.Size(unit * 0.68f, unit * 0.56f),
                    )
                    listOf(
                        Offset(-0.44f, -0.36f),
                        Offset(-0.16f, -0.58f),
                        Offset(0.16f, -0.58f),
                        Offset(0.44f, -0.36f),
                    ).forEach { (dx, dy) ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = unit * 0.17f,
                            center = Offset(c.x + dx * unit, c.y + dy * unit),
                        )
                    }
                }
            }
        }
    }
}

private fun shortSide(w: Float, h: Float): Float = minOf(w, h)

/** 全屏歌词页专用的固定样式圆钮（深色底 + 白图标），不跟随主题玻璃材质。 */
@Composable
private fun LyricCircleButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(Color.White.copy(alpha = 0.14f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = LyricChromePrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 全屏歌词页固定深色，临时把系统状态栏 / 导航栏图标设为浅色，退出时恢复原值。 */
@Composable
private fun LyricSystemBars() {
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
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ImmersiveLyrics(
    song: Song,
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onExit: () -> Unit,
    onLyricsOptions: () -> Unit,
) {
    // 全屏歌词页固定为深色：进入时把系统栏图标临时切到浅色，退出恢复主题设置。
    LyricSystemBars()
    Box(modifier = Modifier.fillMaxSize()) {
        // 1+2. 背景：固定深色底 + 流体封面（缓慢摇摆旋转 / 呼吸缩放）+ 固定冷灰色光斑 + 上下渐隐
        LyricsBackdrop(coverUrl = song.coverUrl, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            // 顶栏：歌名 + 歌手，右侧歌词选项 / 收起（玻璃圆钮）
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(
                                elevation = 5.dp,
                                shape = artShape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.45f),
                                spotColor = Color.Black.copy(alpha = 0.45f),
                            )
                            .clip(artShape),
                    ) {
                        CoverImage(
                            url = song.coverUrl,
                            modifier = Modifier.fillMaxSize(),
                            shape = artShape,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.name,
                            style = TextStyle(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LyricChromePrimary,
                                letterSpacing = 0.3.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = listOf(song.singer.ifBlank { "未知歌手" }, "歌词").joinToString(" · "),
                            style = TextStyle(fontSize = 10.5.sp, color = LyricChromeSecondary, letterSpacing = 1.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                LyricCircleButton(Icons.Rounded.Tune, "歌词选项", onLyricsOptions)
                Spacer(Modifier.width(8.dp))
                LyricCircleButton(Icons.Rounded.KeyboardArrowDown, "收起歌词", onExit)
            }
            Spacer(Modifier.height(2.dp))
            if (lines.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color.White.copy(alpha = 0.08f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = LyricChromeSecondary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("暂无歌词", style = TextStyle(fontSize = 15.sp, color = LyricChromePrimary))
                        Spacer(Modifier.height(4.dp))
                        Text("点右上角「歌词选项」搜索其它版本", style = TextStyle(fontSize = 11.5.sp, color = LyricChromeFaint))
                    }
                }
            } else {
                ImmersiveLyricList(
                    lines = lines,
                    currentIndex = currentIndex,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    onSeek = onSeek,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            // 底部细进度条：时间 + 可点按 / 拖动定位
            LyricSeekStrip(
                pos = positionMs,
                duration = durationMs,
                onSeek = onSeek,
                isPlaying = isPlaying,
                onTogglePlayPause = onTogglePlayPause,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
            )
        }
    }
}

@Composable
private fun ImmersiveLyricList(
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val listState = rememberLazyListState()
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        // 阅读锚点：让当前行的**中心**落在列表区约 40% 高度处（上方留给已唱歌词、下方留给副歌预告）。
        val anchor = maxHeight * 0.40f
        // 当前行可能折行：用与 PlayerLyricLine 相同的字号 / 字重 / 行高先量出实际高度，
        // 再按半行高设置上下 padding，让折行后的当前行中心仍精确落在锚点上。
        val activeLineIndex = if (currentIndex in lines.indices) currentIndex else 0
        val activeTextStyle = remember { lyricTextStyle(active = true) }
        val textWidthPx = with(density) {
            (maxWidth - 12.dp).coerceAtLeast(1.dp).roundToPx()
        }
        val activeTextHeightPx = remember(activeLineIndex, lines, textWidthPx) {
            val line = lines.getOrNull(activeLineIndex)
            if (line == null) {
                0
            } else {
                measurer.measure(
                    text = AnnotatedString(line.text),
                    style = activeTextStyle,
                    overflow = TextOverflow.Visible,
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                    constraints = Constraints(maxWidth = textWidthPx),
                ).size.height
            }
        }
        val halfLine = with(density) {
            ((activeTextHeightPx + LYRIC_ITEM_VPAD_DP.dp.toPx() * 2f) / 2f).toDp()
        }
        val topPad = (anchor - halfLine).coerceAtLeast(0.dp)
        val bottomPad = (maxHeight - anchor - halfLine).coerceAtLeast(0.dp)
        val edgeFade = 46.dp

        // 播放控制器每 250ms 上报一次位置，这里 50ms 本地插值让 KRC 逐字扫色更顺滑
        var smoothPos by remember { mutableLongStateOf(positionMs) }
        LaunchedEffect(positionMs) { smoothPos = positionMs }
        val latestPos by rememberUpdatedState(positionMs)
        LaunchedEffect(isPlaying) {
            if (!isPlaying) return@LaunchedEffect
            var last = System.nanoTime()
            while (true) {
                delay(50)
                val now = System.nanoTime()
                if (smoothPos <= latestPos + 400) smoothPos += (now - last) / 1_000_000
                last = now
            }
        }

        // 换行：滚动把当前行送到阅读锚点；不再对整列做固定 22dp 的橡皮筋拉动。
        // 只给「当前行文本」一个 5dp、只对相邻单步换行生效的局部回稳；大跨度 seek / 换歌不触发。
        val settle = remember { Animatable(0f) }
        val settlePx = with(LocalDensity.current) { LYRIC_SETTLE_DP.dp.toPx() }
        val initialIndex = if (currentIndex in lines.indices) currentIndex else 0
        var lastIndex by remember { mutableIntStateOf(initialIndex) }
        var lastSettleAtNanos by remember { mutableLongStateOf(0L) }
        var lastLines by remember { mutableStateOf(lines) }
        LaunchedEffect(currentIndex, lines, topPad) {
            if (lines.isEmpty()) return@LaunchedEffect
            val target = if (currentIndex in lines.indices) currentIndex else 0
            val sameSong = lines === lastLines
            val prev = lastIndex
            lastLines = lines
            lastIndex = target
            if (isPlaying && sameSong && abs(target - prev) == 1) {
                val dir = if (target > prev) 1f else -1f
                // 连续快速切行时逐次减弱（太快时几乎只剩一点余韵），避免每行都做同一幅度的弹跳；
                // 向前播放比回退稍明显，长时间停在同一行后再次换行恢复完整幅度。
                val now = System.nanoTime()
                val gapMs = (now - lastSettleAtNanos) / 1_000_000L
                lastSettleAtNanos = now
                val continuity = when {
                    gapMs in 0L..220L -> 0.35f
                    gapMs in 221L..700L -> 0.65f
                    else -> 1f
                }
                val direction = if (dir > 0f) 1f else 0.7f
                settle.snapTo(dir * settlePx * continuity * direction)
                launch { settle.animateTo(0f, LyricSettleSpring) }
            } else {
                settle.snapTo(0f)
            }
            // contentPadding.top 已经把当前行中心让到锚点；偏移量用 0 就能让当前行落在阅读锚点上
            listState.animateScrollToItem(index = target, scrollOffset = 0)
        }

        // 当前行背后的固定冷白柔光：播放时缓慢呼吸，暂停时安静下来
        val breathe = rememberInfiniteTransition(label = "lyric-glow")
        val glow by breathe.animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
            label = "lyric-glow-breathe",
        )
        if (currentIndex in lines.indices) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    // 画布放大到 240dp，并把渐变半径设为画布高度的一半：
                    // 柔光在画布上下边缘精确衰减到全透明，避免被 200dp 矩形裁成半透明方框。
                    .offset(y = (anchor - 120.dp).coerceAtLeast(0.dp))
                    .fillMaxWidth()
                    .height(240.dp)
                    .graphicsLayer { alpha = if (isPlaying) glow else 0.55f }
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LyricGlowColor.copy(alpha = 0.16f),
                                    LyricGlowColor.copy(alpha = 0.07f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = minOf(size.width, size.height) * 0.5f,
                            ),
                        )
                    },
            )
        }

        // 进入全屏歌词时整列轻微淡入 + 上浮，避免一打开就「糊」在屏幕上
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            appear.animateTo(
                1f,
                tween(460, easing = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)),
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    alpha = appear.value
                    translationY = (1f - appear.value) * 18.dp.toPx()
                }
                .drawWithContent {
                    drawContent()
                    // 上下边缘渐隐：滚出阅读区的行溶进磨砂背景里
                    val f = edgeFade.toPx()
                    val h = size.height.coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            (f / h).coerceIn(0f, 0.45f) to Color.Black,
                            (1f - f / h).coerceIn(0.55f, 1f) to Color.Black,
                            1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
        ) {
            itemsIndexed(lines, key = { i, _ -> i }) { i, line ->
                val distance = if (currentIndex < 0) 99 else abs(i - currentIndex)
                PlayerLyricLine(
                    line = line,
                    active = i == currentIndex,
                    distance = distance,
                    positionMs = if (i == currentIndex) smoothPos else positionMs,
                    played = i < currentIndex,
                    isPlaying = isPlaying,
                    settle = settle,
                    onSeek = onSeek,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * 全屏歌词单行：
 * - 歌词使用固定黑白灰配色，不读取主题色：已播放（已经过）的行白色（α 约 0.84–0.96），
 *   未播放（后面）的行固定灰色（α 约 0.50–0.68）；当前行未唱部分灰、逐字扫光部分纯白；
 * - 20sp / 36sp 行高（旧版 18sp / 32sp），当前行字重 SemiBold、其余 Medium；
 * - 层次由距离决定：当前行 1.06 倍、零模糊、完全不透明；相邻行约 0.97 倍 / 1dp 模糊 / 0.78 透明度，
 *   第三行约 0.93 倍 / 4.6dp / 0.69，五条以外收缩到 0.90 倍、最多约 7dp 模糊、0.62 透明度；
 * - 缩放不再是所有行共用的低阻尼弹簧：进入当前行用 [LyricEnterSpring]（0.58 / 280，有克制过冲），
 *   离开当前行与周围行用 [LyricLeaveSpring]（0.9 / 240，稳稳落位），并保留 0–140ms 错峰；
 * - 当前行文本还会随单步换行做 5dp 的局部回稳（[LyricSettleSpring]），但整列歌词不再一起上下弹跳；
 * - 当前行下方有一条固定白色短指示条；KRC 逐字行从固定灰底用白色柔和扫光（不再使用主题渐变）；
 * - 点按任意一行可直接跳转到该行时间。
 */
@Composable
private fun PlayerLyricLine(
    line: LyricLine,
    active: Boolean,
    distance: Int,
    positionMs: Long,
    played: Boolean,
    isPlaying: Boolean,
    settle: Animatable<Float, *>,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val textStyle = remember(active, density) {
        lyricTextStyle(active).copy(
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.55f),
                offset = Offset(0f, with(density) { 2.dp.toPx() }),
                blurRadius = with(density) { 8.dp.toPx() },
            ),
        )
    }
    // 只音式逐行景深：距离越远，缩放越小、模糊越强（高斯衰减 exp(-d²/9.68)）
    val depth = lyricDepthWeight(distance)
    val stagger = lyricStaggerMs(distance)
    // 进入 / 离开用不同弹簧：新当前行有克制的过冲，其余行稳稳落位；延迟仍按距离错峰。
    val targetScale = if (active) LYRIC_ACTIVE_SCALE else LYRIC_INACTIVE_SCALE_FLOOR + LYRIC_INACTIVE_SCALE_DEPTH * depth
    // 当前行首次进入组合（打开全屏歌词 / 滚动回到当前行）时从 0.94 弹到 1.06；普通行直接落在目标值
    val scale = remember { Animatable(if (active) 0.94f else targetScale) }
    LaunchedEffect(targetScale, stagger, active) {
        if (stagger > 0) delay(stagger.toLong())
        scale.animateTo(
            targetValue = targetScale,
            animationSpec = if (active) LyricEnterSpring else LyricLeaveSpring,
        )
    }
    // 模糊在原实现里只跑一半时长（460 / 2 = 230ms），先于缩放收干净，换行更利落
    val blurDp by animateFloatAsState(
        targetValue = if (active) 0f else (1f - depth) * LYRIC_MAX_BLUR_DP + LYRIC_BLUR_BASE_DP,
        animationSpec = tween(LYRIC_DEPTH_MS / 2, delayMillis = stagger, easing = LyricMotionEasing),
        label = "lyric-blur",
    )
    val alpha by animateFloatAsState(
        targetValue = when {
            active -> 1f
            played -> LYRIC_PLAYED_ALPHA_FLOOR + LYRIC_PLAYED_ALPHA_DEPTH * depth
            else -> LYRIC_UNPLAYED_ALPHA_FLOOR + LYRIC_UNPLAYED_ALPHA_DEPTH * depth
        },
        animationSpec = tween(LYRIC_ALPHA_MS, delayMillis = stagger, easing = LyricMotionEasing),
        label = "lyric-alpha",
    )
    val activePresence by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = LyricIndicatorSpring,
        label = "lyric-active-presence",
    )
    // 播放中当前行轻微「呼吸」：3.6s 一个来回的 0.8% 缩放，让定格的高亮行保持一点生命力。
    val breathe = rememberInfiniteTransition(label = "lyric-breathe")
    val breatheValue by breathe.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyric-breathe-value",
    )
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .focusRing(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onSeek(line.timeMs) }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        val layer = Modifier.graphicsLayer {
            val breath = 1f + 0.008f * breatheValue * (if (active && isPlaying) activePresence else 0f)
            scaleX = scale.value * breath
            scaleY = scale.value * breath
            this.alpha = alpha
            // 只有当前行在单步换行时做一个 5dp 的局部回稳，旧当前行和其他行完全不动
            translationY = if (active) settle.value else 0f
            transformOrigin = TransformOrigin(0.5f, 0.5f)
            // Android 12 起用 BlurEffect 做真实高斯模糊；半径量化到 0.25dp，减少无意义的图层重建
            renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.08f) {
                val radius = ((blurDp * 4f).roundToInt() / 4f).dp.toPx()
                BlurEffect(radius, radius, TileMode.Decal)
            } else {
                null
            }
        }
        if (active && line.isWordByWord) {
            val progress = KrcParser.lineProgress(line, positionMs)
            Box(modifier = Modifier.padding(vertical = 10.dp).then(layer)) {
                Text(
                    text = line.text,
                    color = LyricActiveUnsungColor,
                    style = textStyle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = line.text,
                    color = LyricPlayedColor,
                    style = textStyle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                            // 扫光边缘：亮部前沿保留约 7dp 的短渐隐 —— 既有柔边又不至于把「唱到哪」糊掉。
                            // Offscreen 只包住这一层渐变文字，DstIn 遮罩不会影响底下的淡墨色全文。
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                val w = size.width.coerceAtLeast(1f)
                                val edge = 7.dp.toPx().coerceAtMost(w * 0.40f)
                            val front = (w + edge) * progress.coerceIn(0f, 1f)
                            val fadeStart = ((front - edge) / w).coerceIn(0f, 1f)
                            val fadeEnd = (front / w).coerceIn(0f, 1f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Black,
                                    fadeStart to Color.Black,
                                    fadeEnd to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                )
                // 扫光前沿高光带：以已唱到的位置为峰值做一条柔和高光，强化逐字「点亮」的瞬间
                Text(
                    text = line.text,
                    color = Color(0xFFF4FBFF),
                    style = textStyle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            this.alpha = 0.95f
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            val w = size.width.coerceAtLeast(1f)
                            val front = progress.coerceIn(0f, 1f)
                            val s = front.coerceIn(0.001f, 0.999f)
                            val band = (30.dp.toPx() / w).coerceIn(0.02f, 0.45f)
                            val lo = (s - band).coerceAtLeast(0f)
                            val hi = (s + band).coerceAtMost(1f)
                            val stops = buildList {
                                add(0f to Color.Transparent)
                                if (lo > 0.0015f) add(lo to Color.Transparent)
                                add(s to Color.White)
                                if (hi < 0.9985f) add(hi to Color.Transparent)
                                add(1f to Color.Transparent)
                            }
                            drawRect(
                                brush = Brush.horizontalGradient(*stops.toTypedArray()),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                )
            }
        } else {
            Text(
                text = line.text,
                color = if (active || played) LyricPlayedColor else LyricUnplayedColor,
                style = textStyle,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .then(layer),
            )
        }
        // 当前行下方的固定白色短指示条（从中心轻微展开；失活时淡出而不突然消失）
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .width(22.dp)
                .height(3.dp)
                .graphicsLayer {
                    this.alpha = activePresence
                    val puls = 0.92f + 0.08f * breatheValue
                    scaleX = (0.6f + 0.4f * activePresence) * (if (active && isPlaying) puls else 1f)
                }
                .background(Color.White, RoundedCornerShape(50)),
        )
    }
}

/** 全屏歌词底部的极简进度条：固定浅色时间 + 白色轨道 / 已播条 + 白色圆点，可点按 / 拖动定位。 */
@Composable
private fun LyricSeekStrip(
    pos: Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction = when {
        dragging -> dragFraction
        duration > 0 -> (pos.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
    val timeStyle = TextStyle(
        fontSize = 11.sp,
        color = LyricChromeSecondary,
        letterSpacing = 0.6.sp,
        fontFeatureSettings = "tnum",
    )
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = Format.time(if (dragging) (dragFraction * duration).toLong() else pos),
            style = timeStyle,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .height(28.dp)
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        if (duration > 0) {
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
                            if (duration > 0) onSeek((dragFraction * duration).toLong())
                            dragging = false
                        },
                        onDragCancel = { dragging = false },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val cy = size.height / 2f
                val h = 3.dp.toPx()
                val top = cy - h / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(0f, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h, h),
                )
                val fw = w * fraction
                if (fw > 0.5f) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(0f, top),
                        size = Size(fw.coerceAtLeast(h), h),
                        cornerRadius = CornerRadius(h, h),
                    )
                }
                val r = (if (dragging) 6.dp else 4.dp).toPx()
                val kx = fw.coerceIn(r, (w - r).coerceAtLeast(r))
                if (dragging) {
                    val halo = Color.White.copy(alpha = 0.30f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(halo, Color.Transparent),
                            center = Offset(kx, cy),
                            radius = r * 3.2f,
                        ),
                        radius = r * 3.2f,
                        center = Offset(kx, cy),
                    )
                }
                drawCircle(
                    color = Color.Black.copy(alpha = 0.18f),
                    radius = r + 1.2.dp.toPx(),
                    center = Offset(kx, cy + 0.5.dp.toPx()),
                )
                drawCircle(color = Color.White, radius = r, center = Offset(kx, cy))
            }
        }
        Text(text = Format.time(duration), style = timeStyle)
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Color.White.copy(alpha = 0.14f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clip(CircleShape)
                .clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = LyricChromePrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

// ==================== 弹层 ====================

/** 音量面板：应用内音量（与系统媒体音量相乘生效）。 */
@Composable
private fun VolumeSheet(
    volume: Float,
    p: PlayerPalette,
    onVolume: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val g = p.g
    GlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "应用内音量",
                    style = MaterialTheme.typography.titleMedium,
                    color = g.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = g.inkSecondary,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "与系统媒体音量相乘生效；实际大小还取决于手机音量键",
                style = MaterialTheme.typography.labelSmall,
                color = g.inkSecondary,
            )
            Slider(
                value = volume,
                onValueChange = onVolume,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = p.accent,
                    activeTrackColor = p.accent,
                    inactiveTrackColor = g.track,
                ),
            )
        }
    }
}

/** 音效面板：复用设置页的「音频增强 + 输出设备」分组；外壳走统一的 [GlassSheet]。 */
@Composable
private fun FxSheet(playback: PlaybackController, onDismiss: () -> Unit) {
    GlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            AudioFxSettingsSection(playback)
        }
    }
}

/** 歌词选项面板：当前版本、候选切换、手动搜索、正则过滤；外壳走统一的 [GlassSheet]。 */
@Composable
private fun LyricsSheet(
    song: Song,
    bundle: LyricBundle?,
    loading: Boolean,
    error: String?,
    errorRetryable: Boolean,
    filterText: String,
    onFilterText: (String) -> Unit,
    onApplyFilter: () -> Unit,
    onClearFilter: () -> Unit,
    onPick: (LyricCandidate) -> Unit,
    onSearch: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val g = LocalGlassColors.current
    var keyword by remember { mutableStateOf(listOf(song.name, song.singer).filter { it.isNotBlank() }.joinToString(" ")) }
    GlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "歌词",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = g.ink,
                    modifier = Modifier.weight(1f),
                )
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = when {
                            bundle == null -> "无歌词"
                            bundle.wordByWord -> "当前：KRC 逐字"
                            else -> "当前：LRC 逐行"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = g.inkSecondary,
                    )
                }
            }

            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    if (errorRetryable) {
                        TextButton(onClick = onRetry) { Text("重试") }
                    }
                }
            }

            val candidates = bundle?.candidates.orEmpty()
            if (candidates.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("歌词版本", style = MaterialTheme.typography.titleSmall, color = g.ink)
                Spacer(Modifier.height(4.dp))
                candidates.take(8).forEach { c ->
                    val selected = c.id == bundle?.selectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .focusRing(RoundedCornerShape(10.dp))
                            .clickable { onPick(c) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${c.song.ifEmpty { song.name }} - ${c.singer.ifEmpty { song.singer }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else g.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = listOf(
                                    c.source.ifEmpty { "用户上传" },
                                    if (c.durationMs > 0) Format.time(c.durationMs) else "",
                                    "候选 ${c.id}",
                                ).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = g.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (selected) {
                            Text("使用中", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("搜索其他歌词", style = MaterialTheme.typography.titleSmall, color = g.ink)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    modifier = Modifier
                        .weight(1f)
                        .glassBackground(RoundedCornerShape(50), light = true, elevation = 4.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = g.ink),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (keyword.isNotBlank()) onSearch(keyword) }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (keyword.isEmpty()) {
                                Text("输入歌名 / 歌手", color = g.inkSecondary.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                            }
                            inner()
                        }
                    },
                )
                Spacer(Modifier.width(8.dp))
                GlassButton(
                    onClick = { if (keyword.isNotBlank()) onSearch(keyword) },
                    enabled = keyword.isNotBlank() && !loading,
                    shape = RoundedCornerShape(50),
                ) { Text("搜索") }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "正则过滤",
                    style = MaterialTheme.typography.titleSmall,
                    color = g.ink,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearFilter) { Text("清空", color = MaterialTheme.colorScheme.primary) }
            }
            Text(
                text = "每行一条规则：正则=>替换文本；不带 => 表示删除匹配行；# 开头为注释。例如 作词|作曲 删除制作信息行。",
                style = MaterialTheme.typography.labelSmall,
                color = g.inkSecondary,
            )
            Spacer(Modifier.height(8.dp))
            BasicTextField(
                value = filterText,
                onValueChange = onFilterText,
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBackground(RoundedCornerShape(12.dp), light = true, elevation = 4.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = g.ink),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                minLines = 3,
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.TopStart) {
                        if (filterText.isEmpty()) {
                            Text(
                                "作词[：:].*|作曲[：:].*",
                                color = g.inkSecondary.copy(alpha = 0.5f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        inner()
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            GlassButton(onClick = onApplyFilter, shape = RoundedCornerShape(50)) { Text("应用过滤规则") }
        }
    }
}

// ==================== 小构件 ====================

/** 实时频谱柱（B4 实验功能）：0..1 的柱子高度。 */
@Composable
private fun SpectrumBars(bars: List<Float>, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val solid = LocalGlassColors.current.solid
    val second = if (solid) accent else lerp(accent, Color(0xFF8B5CFF), 0.62f)
    val third = if (solid) accent else lerp(accent, Color(0xFFFF5B9C), 0.62f)
    Canvas(modifier = modifier) {
        val n = bars.size
        if (n == 0) return@Canvas
        val gap = size.width * 0.008f
        val w = (size.width - gap * (n - 1)) / n
        for (i in 0 until n) {
            val level = bars[i].coerceIn(0f, 1f)
            val h = (size.height * level).coerceAtLeast(1.5f)
            val t = i.toFloat() / (n - 1).coerceAtLeast(1)
            val color = when {
                t < 0.5f -> lerp(accent, second, t * 2f)
                else -> lerp(second, third, (t - 0.5f) * 2f)
            }
            drawRoundRect(
                color = color.copy(alpha = 0.45f + 0.55f * level),
                topLeft = Offset(i * (w + gap), size.height - h),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f, w / 2f),
            )
        }
    }
}
