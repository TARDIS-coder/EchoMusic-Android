package com.echomusic.android.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.echomusic.android.EchoApp
import com.echomusic.android.core.Format
import com.echomusic.android.core.Share
import com.echomusic.android.core.ShareText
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
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.AuroraBlob
import com.echomusic.android.ui.theme.GlassColors
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.LocalGlassColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 播放页（1.19.0 按 HyperOS / MIUI 风格的原生 Compose 重写，不是 WebView 套壳）。
 *
 * 版式（自上而下）：
 * 1. 流光背景：竖向渐变 + 四块缓慢漂浮的柔光斑 + 一道斜向流光（全部在原绘制阶段读动画值，不触发重组）；
 * 2. 顶栏：收起（下箭头）·「正在播放 · 歌名」· 歌曲详情（ⓘ）；
 * 3. 叠层封面：四张圆角封面卡叠放（后三张取队列里接下来的歌），前卡可点按切下一首、
 *    横向拖动跟手位移并轻微倾斜，松手超过 50dp 判定上一首 / 下一首，换歌时前卡 pop 回弹；
 * 4. 信息区：歌名 / 歌手左对齐，右侧音质胶囊（点击切换音质）；下方一行迷你歌词（当前行高亮，
 *    KRC 逐字行按进度扫色，换行时上下滑动；点击展开全屏歌词，无歌词时点击打开歌词选项）；
 * 5. 进度条：自绘 4dp 轨道 + 渐变已播条 + 流光扫过 + 白色圆点（拖动放大），支持点按 / 拖动定位；
 * 6. 工具行：收藏 / 评论 / 音效 / 音量 / 分享 / 队列；
 * 7. 控制行：随机 + 循环模式 / 上一首 / 圆形渐变主按钮（播放时外圈涟漪）/ 下一首 / 倍速胶囊（点击循环切换）；
 * 8. 底部提示：「滑动封面切歌 · 点小歌词看全屏」；
 * 9. 全屏歌词层：半透明磨砂底 + 居中歌词列表（当前行加粗放大 1.04、相邻行半透明，KRC 逐字扫色），
 *    顶栏带「歌词选项」与收起按钮；系统返回键/Esc 先退出全屏歌词。
 *
 * 配色全部来自应用主题：磨砂/液态玻璃配色令牌（[GlassColors]，含深浅色）+ 主题色派生的强调色渐变、
 * 柔光斑与流光强度，8 套主题色与深浅模式都能自适应。
 */
@Composable
fun PlayerScreen(
    playback: PlaybackController,
    onBack: () -> Unit,
    onOpenComments: (Song) -> Unit = {},
    onOpenDetail: (Song) -> Unit = {},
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
    var lyricSearching by remember { mutableStateOf(false) }
    var filterRules by remember { mutableStateOf(Session.lyricFilter) }
    var filterText by remember { mutableStateOf(Session.lyricFilter) }

    LaunchedEffect(song?.id) {
        lyric = null
        lyricError = null
        if (song == null) {
            immersive = false
            return@LaunchedEffect
        }
        lyricLoading = true
        lyric = runCatching { repo.lyric(song) }.getOrNull()
        lyricLoading = false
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

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 流光背景
        PlayerAurora(p = p, modifier = Modifier.fillMaxSize())

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp),
            ) {
                PlayerTopBar(
                    song = song,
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
                                    .size(84.dp)
                                    .glassPill(p.g, CircleShape, elevation = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = p.ink2,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "还没有正在播放的歌曲",
                                style = TextStyle(fontSize = 15.sp, color = p.ink2),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "去发现页挑一首喜欢的歌吧",
                                style = TextStyle(fontSize = 12.sp, color = p.ink3),
                            )
                        }
                    }
                } else {
                    // 3. 叠层封面（占剩余高度，尺寸自适应）
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 6.dp)
                            .pageEnter(1, entered),
                        contentAlignment = Alignment.Center,
                    ) {
                        val side = minOf(232.dp, maxWidth - 56.dp, maxHeight - 30.dp).coerceAtLeast(120.dp)
                        val behind = remember(queue, song.id) {
                            val index = queue.indexOfFirst { it.id == song.id }
                            if (index < 0 || queue.size <= 1) {
                                emptyList()
                            } else {
                                (1..3).map { k -> queue[(index + k) % queue.size] }
                            }
                        }
                        PlayerCoverStack(
                            song = song,
                            behind = behind,
                            side = side,
                            p = p,
                            onNext = { playback.next() },
                            onPrev = { playback.previous() },
                        )
                    }

                    // 4. 信息区 + 迷你歌词
                    PlayerInfoRow(
                        song = song,
                        quality = quality,
                        p = p,
                        onQuality = { playback.cycleQuality() },
                        modifier = Modifier.pageEnter(2, entered),
                    )
                    Spacer(Modifier.height(7.dp))
                    MiniLyricBar(
                        lines = lines,
                        currentIndex = currentIndex,
                        positionMs = pos,
                        loading = lyricLoading,
                        p = p,
                        onExpand = { immersive = true },
                        onOpenOptions = { showLyricsSheet = true },
                        modifier = Modifier.pageEnter(3, entered),
                    )

                    val notice = state.error ?: lyricError
                    if (notice != null) {
                        Text(
                            text = notice,
                            color = MaterialTheme.colorScheme.error,
                            style = TextStyle(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }

                    if (fx.spectrumOn && fx.spectrum.isNotEmpty()) {
                        SpectrumBars(
                            bars = fx.spectrum,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .padding(horizontal = 6.dp)
                                .padding(top = 6.dp),
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    // 5. 进度
                    PlayerProgress(
                        pos = pos,
                        duration = state.durationMs,
                        p = p,
                        onSeek = playback::seekTo,
                        modifier = Modifier.pageEnter(4, entered),
                    )
                    Spacer(Modifier.height(6.dp))
                    // 6. 工具行
                    PlayerTools(
                        isFavorite = favorites.any { it.id == song.id },
                        fxActive = fx.enabled || fx.spectrumOn,
                        p = p,
                        onFavorite = { playback.toggleFavorite(song) },
                        onComments = { onOpenComments(song) },
                        onFx = { showFx = true },
                        onVolume = { showVolume = true },
                        onShare = { Share.shareText(context, ShareText.song(song)) },
                        onQueue = { showQueue = true },
                        modifier = Modifier.pageEnter(5, entered),
                    )
                    Spacer(Modifier.height(2.dp))
                    // 7. 控制行
                    PlayerControls(
                        state = state,
                        p = p,
                        playback = playback,
                        modifier = Modifier.pageEnter(6, entered),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "滑动封面切歌 · 点小歌词看全屏",
                        style = TextStyle(fontSize = 9.sp, color = p.ink3.copy(alpha = 0.75f), letterSpacing = 1.sp),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().pageEnter(7, entered),
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        // 9. 全屏歌词层
        AnimatedVisibility(
            visible = immersive && song != null,
            enter = fadeIn(tween(280)),
            exit = fadeOut(tween(200)),
        ) {
            if (song != null) {
                ImmersiveLyrics(
                    song = song,
                    lines = lines,
                    currentIndex = currentIndex,
                    positionMs = pos,
                    isPlaying = state.isPlaying,
                    p = p,
                    onExit = { immersive = false },
                    onLyricsOptions = { showLyricsSheet = true },
                )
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
        FxSheet(p = p, playback = playback, onDismiss = { showFx = false })
    }

    if (showLyricsSheet && song != null) {
        LyricsSheet(
            song = song,
            bundle = lyric,
            loading = lyricLoading || lyricSearching,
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
                    val result = runCatching {
                        repo.lyricByCandidate(candidate, lyric?.candidates?.ifEmpty { null } ?: listOf(candidate))
                    }.getOrNull()
                    if (result != null) {
                        lyric = result
                    } else {
                        lyricError = "该版本歌词加载失败，已保留当前歌词"
                    }
                    lyricLoading = false
                }
            },
            onSearch = { keyword ->
                scope.launch {
                    lyricSearching = true
                    lyricError = null
                    val result = runCatching { repo.searchLyrics(song, keyword) }.getOrNull()
                    if (result != null) {
                        lyric = result
                    } else {
                        lyricError = "没有找到「$keyword」的可用歌词"
                    }
                    lyricSearching = false
                }
            },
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
    val sheenAlpha: Float,
    val shadow: Color,
    val track: Color,
    /** 顶部中心的大范围径向高光（对应参考页面 `radial-gradient(120% 80% at 50% 0%)`）。 */
    val glow: Color,
    /** 封面玻璃高光强度。 */
    val gloss: Float,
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
        val accentB = lerp(primary, Color(0xFF8B5CFF), 0.62f)
        val accentC = lerp(primary, Color(0xFFFF5B9C), 0.62f)
        if (dark) {
            PlayerPalette(
                g = g,
                dark = true,
                ink = g.ink,
                ink2 = g.inkSecondary,
                ink3 = g.inkSecondary.copy(alpha = 0.62f),
                bg = listOf(g.gradient[0], g.gradient[1], g.gradient[2]),
                blob = listOf(g.aurora[0], g.aurora[1], g.aurora[2], lerp(g.aurora[2], Color(0xFFFF9A3D), 0.5f)),
                blobIntensity = 1.15f,
                accent = primary,
                accentGrad = listOf(primary, accentB, accentC),
                playGrad = listOf(primary, accentB),
                scrim = Color(0xF2141726),
                sheenAlpha = 0.10f,
                shadow = Color(0x66000000),
                track = Color(0x33FFFFFF),
                glow = primary.copy(alpha = 0.20f),
                gloss = 0.20f,
            )
        } else {
            PlayerPalette(
                g = g,
                dark = false,
                ink = g.ink,
                ink2 = g.inkSecondary,
                ink3 = lerp(g.inkSecondary, Color.White, 0.42f),
                bg = listOf(
                    Color(0xFFFFFFFF),
                    lerp(g.gradient[0], Color.White, 0.55f),
                    lerp(g.gradient[2], Color.White, 0.50f),
                ),
                blob = listOf(g.aurora[0], g.aurora[1], g.aurora[2], lerp(g.aurora[2], Color(0xFFFF9A3D), 0.55f)),
                blobIntensity = 1.05f,
                accent = primary,
                accentGrad = listOf(primary, accentB, accentC),
                playGrad = listOf(primary, accentB),
                scrim = Color(0xF2F5F6FA),
                sheenAlpha = 0.40f,
                shadow = Color(0x3D222D5A),
                track = Color(0x1A1E283C),
                glow = Color.White.copy(alpha = 0.85f),
                gloss = 0.50f,
            )
        }
    }
}

// ==================== 流光背景 ====================

@Composable
private fun PlayerAurora(p: PlayerPalette, modifier: Modifier = Modifier) {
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
    Box(modifier = modifier.background(Brush.verticalGradient(p.bg))) {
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

// ==================== 顶栏 ====================

@Composable
private fun PlayerTopBar(
    song: Song?,
    p: PlayerPalette,
    onBack: () -> Unit,
    onDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(Icons.Rounded.KeyboardArrowDown, "收起", p.ink, onClick = onBack)
        // 换歌时标题淡入淡出，不硬切
        AnimatedContent(
            targetState = song,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
            label = "player-title",
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) { s ->
            Text(
                text = if (s != null) "正在播放 · ${s.name}" else "正在播放",
                style = TextStyle(fontSize = 13.5.sp, color = p.ink2, letterSpacing = 1.5.sp, textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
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
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .size(side)
            .pointerInput(side) {
                val threshold = 50.dp.toPx()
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
                onClick = onNext,
            ),
    ) {
        // 后三层：从最远到最近（队列里接下来的歌；不够就用玻璃底占位）
        CoverLayer(song = behind.getOrNull(2), p = p, shape = shape, tx = 24.dp, ty = 28.dp, scale = 0.86f, alpha = 0.50f)
        CoverLayer(song = behind.getOrNull(1), p = p, shape = shape, tx = 14.dp, ty = 16.dp, scale = 0.92f, alpha = 0.72f)
        CoverLayer(song = behind.getOrNull(0), p = p, shape = shape, tx = 6.dp, ty = 7.dp, scale = 0.96f, alpha = 0.88f)

        // 前卡：跟手位移 + 轻微旋转 + 轻抬；换歌 pop；玻璃斜向高光 + 底部暗角 + 细描边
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
                .shadow(16.dp, shape, clip = false, ambientColor = p.shadow, spotColor = p.shadow)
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
                    .border(1.dp, Color.White.copy(alpha = 0.34f), shape),
            )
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
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = tx.toPx()
                translationY = ty.toPx()
                scaleX = scale
                scaleY = scale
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
    p: PlayerPalette,
    onQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipShape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        // 切歌时歌名 / 歌手轻微上滑淡入替换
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
                        fontSize = 22.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        color = p.ink,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = s.singer.ifBlank { "未知歌手" },
                    style = TextStyle(fontSize = 12.5.sp, color = p.ink2, letterSpacing = 0.6.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .padding(bottom = 2.dp)
                .height(24.dp)
                .glassPill(p.g, chipShape, elevation = 0.dp)
                .focusRing(chipShape)
                .clickable(onClick = onQuality)
                .padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = quality.label,
                style = TextStyle(fontSize = 9.5.sp, color = p.ink2, letterSpacing = 0.6.sp),
                maxLines = 1,
            )
        }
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
    p: PlayerPalette,
    onExpand: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasLyrics = lines.isNotEmpty()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .focusRing(RoundedCornerShape(6.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { if (hasLyrics) onExpand() else onOpenOptions() },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (!hasLyrics) {
            Text(
                text = if (loading) "歌词加载中…" else "暂无歌词 · 点这里搜索歌词",
                style = miniLyricStyle(active = false),
                color = p.ink3,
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
    isFavorite: Boolean,
    fxActive: Boolean,
    p: PlayerPalette,
    onFavorite: () -> Unit,
    onComments: () -> Unit,
    onFx: () -> Unit,
    onVolume: () -> Unit,
    onShare: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    // 收藏按钮点一下轻微「弹一下」再回落，反馈更明确
    val favScale = remember { Animatable(1f) }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolIcon(
            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            tint = if (isFavorite) p.accent else p.ink2,
            desc = if (isFavorite) "取消收藏" else "收藏",
            onClick = {
                scope.launch {
                    favScale.animateTo(1.3f, tween(110))
                    favScale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
                }
                onFavorite()
            },
            modifier = Modifier.graphicsLayer {
                scaleX = favScale.value
                scaleY = favScale.value
            },
        )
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
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .focusRing(CircleShape)
                    .clickable { playback.toggleShuffle() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "随机播放",
                    tint = if (state.shuffle) p.accent else p.ink2,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .focusRing(CircleShape)
                    .clickable { playback.toggleRepeat() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "循环模式",
                    tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) p.ink2 else p.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .focusRing(CircleShape)
                .clickable { playback.previous() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "上一首",
                tint = p.ink,
                modifier = Modifier.size(32.dp),
            )
        }
        PlayButton(state = state, p = p, onToggle = { playback.togglePlayPause() })
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .focusRing(CircleShape)
                .clickable(enabled = state.hasNext) { playback.next() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "下一首",
                tint = if (state.hasNext) p.ink else p.ink.copy(alpha = 0.28f),
                modifier = Modifier.size(32.dp),
            )
        }
        SpeedChip(speed = state.speed, p = p, onCycle = { playback.setSpeed(nextSpeed(state.speed)) })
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
    Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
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
                .size(60.dp)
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
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedChip(speed: Float, p: PlayerPalette, onCycle: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .height(26.dp)
            .widthIn(min = 46.dp)
            .glassPill(p.g, shape, elevation = 0.dp)
            .focusRing(shape)
            .clickable(onClick = onCycle)
            .padding(horizontal = 8.dp),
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

// ==================== 全屏歌词 ====================

@Composable
private fun ImmersiveLyrics(
    song: Song,
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    isPlaying: Boolean,
    p: PlayerPalette,
    onExit: () -> Unit,
    onLyricsOptions: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(p.scrim)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${song.name} · 歌词",
                    style = TextStyle(fontSize = 12.sp, color = p.ink2, letterSpacing = 1.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                CircleIcon(Icons.Rounded.Tune, "歌词选项", p.ink, onClick = onLyricsOptions)
                Spacer(Modifier.width(4.dp))
                CircleIcon(Icons.Rounded.KeyboardArrowDown, "收起歌词", p.ink, onClick = onExit)
            }
            Spacer(Modifier.height(4.dp))
            if (lines.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("暂无歌词", style = TextStyle(fontSize = 15.sp, color = p.ink3))
                }
            } else {
                ImmersiveLyricList(
                    lines = lines,
                    currentIndex = currentIndex,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    p = p,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ImmersiveLyricList(
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    isPlaying: Boolean,
    p: PlayerPalette,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val listState = rememberLazyListState()
        val density = LocalDensity.current
        // 当前行落在约 40% 高度处（参考页面是 42%）
        val anchorPx = with(density) { (maxHeight * 0.40f).roundToPx() }
        val anchor = with(density) { anchorPx.toDp() }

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

        LaunchedEffect(currentIndex, lines) {
            if (lines.isEmpty()) return@LaunchedEffect
            val target = if (currentIndex in lines.indices) currentIndex else 0
            listState.animateScrollToItem(index = target, scrollOffset = -anchorPx)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = anchor, bottom = maxHeight * 0.48f),
        ) {
            itemsIndexed(lines, key = { i, _ -> i }) { i, line ->
                PlayerLyricLine(
                    line = line,
                    active = i == currentIndex,
                    near = currentIndex >= 0 && abs(i - currentIndex) == 1,
                    positionMs = if (i == currentIndex) smoothPos else positionMs,
                    p = p,
                    fontSize = 17.sp,
                    lineHeight = 35.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp, horizontal = 4.dp),
                )
            }
        }
    }
}

/** 全屏歌词单行：当前行墨色加粗放大 1.04，相邻行半透明，其余更淡；KRC 逐字行按进度从左到右描墨。 */
@Composable
private fun PlayerLyricLine(
    line: LyricLine,
    active: Boolean,
    near: Boolean,
    positionMs: Long,
    p: PlayerPalette,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    modifier: Modifier = Modifier,
) {
    val style = TextStyle(
        fontSize = if (active) fontSize else fontSize * 0.95f,
        lineHeight = lineHeight,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        letterSpacing = 1.sp,
    )
    // 当前行放大 / 颜色变化都做平滑过渡，切行不再硬跳
    val activeScale by animateFloatAsState(
        targetValue = if (active) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
        label = "lyric-scale",
    )
    val scale = Modifier.graphicsLayer {
        scaleX = activeScale
        scaleY = activeScale
    }
    if (active && line.isWordByWord) {
        val progress = KrcParser.lineProgress(line, positionMs)
        Box(modifier = modifier.then(scale)) {
            Text(
                text = line.text,
                color = p.ink.copy(alpha = 0.42f),
                style = style,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = line.text,
                color = p.ink,
                style = style,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        val w = size.width * progress.coerceIn(0f, 1f)
                        if (w > 0f) clipRect(right = w) { this@drawWithContent.drawContent() }
                    },
            )
        }
    } else {
        val targetColor = when {
            active -> p.ink
            near -> p.ink.copy(alpha = 0.68f)
            else -> p.ink.copy(alpha = 0.34f)
        }
        val color by animateColorAsState(
            targetValue = targetColor,
            animationSpec = tween(280),
            label = "lyric-color",
        )
        Text(
            text = line.text,
            color = color,
            style = style,
            textAlign = TextAlign.Center,
            modifier = modifier.then(scale),
        )
    }
}

// ==================== 弹层 ====================

/** 音量面板：应用内音量（与系统媒体音量相乘生效）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeSheet(
    volume: Float,
    p: PlayerPalette,
    onVolume: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val g = p.g
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = g.glassBgStrong,
        contentColor = g.ink,
        dragHandle = { BottomSheetDefaults.DragHandle(color = g.inkSecondary.copy(alpha = 0.35f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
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

/** 音效面板：复用设置页的「音频增强 + 输出设备」分组。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FxSheet(p: PlayerPalette, playback: PlaybackController, onDismiss: () -> Unit) {
    val g = p.g
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = g.glassBgStrong,
        contentColor = g.ink,
        dragHandle = { BottomSheetDefaults.DragHandle(color = g.inkSecondary.copy(alpha = 0.35f)) },
    ) {
        GlassWindow {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                AudioFxSettingsSection(playback)
            }
        }
    }
}

/** 歌词选项面板：当前版本、候选切换、手动搜索、正则过滤。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSheet(
    song: Song,
    bundle: LyricBundle?,
    loading: Boolean,
    filterText: String,
    onFilterText: (String) -> Unit,
    onApplyFilter: () -> Unit,
    onClearFilter: () -> Unit,
    onPick: (LyricCandidate) -> Unit,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val g = LocalGlassColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var keyword by remember { mutableStateOf(listOf(song.name, song.singer).filter { it.isNotBlank() }.joinToString(" ")) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = g.glassBgStrong,
        contentColor = g.ink,
        dragHandle = { BottomSheetDefaults.DragHandle(color = g.inkSecondary.copy(alpha = 0.35f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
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
                        .clip(RoundedCornerShape(50))
                        .background(g.glassBgLight)
                        .border(1.dp, g.glassBorder, RoundedCornerShape(50))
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
                Button(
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(g.glassBgLight)
                    .border(1.dp, g.glassBorder, RoundedCornerShape(12.dp))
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
            Button(onClick = onApplyFilter, shape = RoundedCornerShape(50)) { Text("应用过滤规则") }
        }
    }
}

// ==================== 小构件 ====================

/** 玻璃小胶囊：半透明主题玻璃底 + 细描边 + 可选投影（不依赖 backdrop，深浅色 / 液体玻璃下都稳定）。 */
@Composable
private fun Modifier.glassPill(g: GlassColors, shape: Shape, elevation: Dp): Modifier {
    val base = if (elevation > 0.dp) {
        Modifier.shadow(elevation, shape, clip = false, ambientColor = g.shadow, spotColor = g.shadow)
    } else {
        Modifier
    }
    return base
        .clip(shape)
        .background(g.glassBg, shape)
        .border(1.dp, g.glassBorder, shape)
}

/** 实时频谱柱（B4 实验功能）：0..1 的柱子高度。 */
@Composable
private fun SpectrumBars(bars: List<Float>, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val second = lerp(accent, Color(0xFF8B5CFF), 0.62f)
    val third = lerp(accent, Color(0xFFFF5B9C), 0.62f)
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
