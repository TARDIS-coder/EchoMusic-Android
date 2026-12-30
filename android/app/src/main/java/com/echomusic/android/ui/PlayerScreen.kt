package com.echomusic.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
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
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.echomusic.android.EchoApp
import com.echomusic.android.core.Format
import com.echomusic.android.core.Share
import com.echomusic.android.core.ShareText
import com.echomusic.android.player.AudioFx
import com.echomusic.android.data.LyricBundle
import com.echomusic.android.data.LyricCandidate
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.lyrics.KrcParser
import com.echomusic.android.lyrics.LrcParser
import com.echomusic.android.lyrics.LyricFilter
import com.echomusic.android.lyrics.LyricLine
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.player.PlayerUiState
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.focusRing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.echomusic.android.ui.theme.glass
import com.echomusic.android.ui.theme.LocalGlassStyle
import com.echomusic.android.ui.theme.LocalBackdrop
import com.echomusic.android.data.AppStyle
import androidx.compose.runtime.CompositionLocalProvider
import android.os.Build

private val PlayerText = Color(0xFFEEF1FA)
private val PlayerSub = Color(0xFFB7BED2)
// 强调色不写死：各处直接用 MaterialTheme.colorScheme.primary，跟随主题色
private val PlayerInk = Color(0xFF141826)
private val PlayerSheet = Color(0xF2141826)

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
    val song = state.current
    // 液态玻璃：把封面模糊背景录成 backdrop，底部控制区做成折射它的玻璃面板
    val liquid = LocalGlassStyle.current == AppStyle.LIQUID && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val playerBackdrop = rememberLayerBackdrop()

    var showQueue by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E18)),
    ) {
        // 封面氛围背景：液态玻璃时整层录进 backdrop，底部控制面板从中取折射源
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (liquid) Modifier.layerBackdrop(playerBackdrop) else Modifier),
        ) {
            if (song != null && song.coverUrl.isNotEmpty()) {
                AsyncImage(
                    model = song.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(48.dp)
                        .background(Color.Transparent),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC161B2C),
                                Color(0xF20C0E18),
                                Color(0xFF080A12),
                            ),
                        ),
                    ),
            )
        }

        if (immersive) {
            ImmersiveLyrics(
                lines = lines,
                currentIndex = currentIndex,
                positionMs = pos,
                isPlaying = state.isPlaying,
                onExit = { immersive = false },
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "收起", tint = PlayerText)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("正在播放", style = MaterialTheme.typography.labelMedium, color = PlayerSub)
                            Text(
                                text = song?.album?.ifBlank { "EchoMusic" }?.takeIf { it.isNotBlank() } ?: "EchoMusic",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlayerSub.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { showLyricsSheet = true }, enabled = song != null) {
                            Icon(
                                Icons.Rounded.Subtitles,
                                contentDescription = "歌词选项",
                                tint = if (song != null) PlayerText else PlayerText.copy(alpha = 0.3f),
                            )
                        }
                        IconButton(onClick = { song?.let(onOpenComments) }, enabled = song != null) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "歌曲评论",
                                tint = if (song != null) PlayerText else PlayerText.copy(alpha = 0.3f),
                            )
                        }
                        IconButton(onClick = { showQueue = true }) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "播放队列", tint = PlayerText)
                        }
                    }

                    if (song == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = PlayerSub,
                                    modifier = Modifier.size(64.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("还没有正在播放的歌曲", color = PlayerSub, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                Text("去发现页挑一首喜欢的歌吧", color = PlayerSub.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CoverImage(
                                    url = song.coverUrl,
                                    modifier = Modifier
                                        .size(188.dp)
                                        .shadow(16.dp, RoundedCornerShape(26.dp), clip = false),
                                    shape = RoundedCornerShape(26.dp),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = song.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = PlayerText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = song.singer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PlayerSub,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (lyricError != null) {
                                Text(
                                    text = lyricError ?: "",
                                    color = Color(0xFFFFB59E),
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { if (lines.isNotEmpty()) immersive = true },
                                    ),
                            ) {
                                LyricsPane(
                                    lines = lines,
                                    currentIndex = currentIndex,
                                    loading = lyricLoading,
                                    positionMs = pos,
                                    isPlaying = state.isPlaying,
                                    modifier = Modifier
                                        .fillMaxSize(),
                                )
                            }
                        }

                        val error = state.error
                        if (error != null) {
                            Text(
                                text = error,
                                color = Color(0xFFFF9E8A),
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            )
                        }

                        if (fx.spectrumOn && fx.spectrum.isNotEmpty()) {
                            SpectrumBars(
                                bars = fx.spectrum,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .padding(horizontal = 8.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        // 液态玻璃：进度 / 主控件 / 底部工具合成一块折射封面背景的玻璃面板；磨砂玻璃模式保持原样
                        val controls: @Composable () -> Unit = {
                            ProgressRow(pos = pos, duration = state.durationMs, onSeek = playback::seekTo)
                            Spacer(Modifier.height(2.dp))
                            ControlsRow(state = state, playback = playback)
                            Spacer(Modifier.height(4.dp))
                            BottomRow(
                                isFavorite = favorites.any { it.id == song.id },
                                onFavorite = { playback.toggleFavorite(song) },
                                qualityLabel = quality.label,
                                onQuality = { playback.cycleQuality() },
                                speedLabel = speedLabel(state.speed),
                                onSpeed = { showSpeed = true },
                                onDetail = { onOpenDetail(song) },
                                onShare = { Share.shareText(context, ShareText.song(song)) },
                            )
                        }
                        if (liquid) {
                            CompositionLocalProvider(LocalBackdrop provides playerBackdrop) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glass(shape = RoundedCornerShape(24.dp), light = true, elevation = 12.dp)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                ) { controls() }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) { controls() }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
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

    if (showSpeed) {
        AlertDialog(
            onDismissRequest = { showSpeed = false },
            containerColor = PlayerSheet,
            titleContentColor = PlayerText,
            textContentColor = PlayerSub,
            title = { Text("播放倍速") },
            text = {
                Column {
                    SPEEDS.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playback.setSpeed(s)
                                    showSpeed = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = speedLabel(s),
                                color = if (kotlin.math.abs(s - state.speed) < 0.001f) MaterialTheme.colorScheme.primary else PlayerText,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (kotlin.math.abs(s - state.speed) < 0.001f) {
                                Spacer(Modifier.weight(1f))
                                Text("当前", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeed = false }) { Text("关闭", color = MaterialTheme.colorScheme.primary) }
            },
        )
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

/** 普通歌词面板（含加载中 / 暂无歌词占位）。 */
@Composable
private fun LyricsPane(
    lines: List<LyricLine>,
    currentIndex: Int,
    loading: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = "暂无歌词，点右上角歌词按钮可手动搜索",
                    color = PlayerSub.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }
    LyricsList(
        lines = lines,
        currentIndex = currentIndex,
        positionMs = positionMs,
        isPlaying = isPlaying,
        activeSize = 18.sp,
        inactiveSize = 15.sp,
        modifier = modifier,
    )
}

@Composable
private fun LyricsList(
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    isPlaying: Boolean,
    activeSize: TextUnit,
    inactiveSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val verticalPad = (maxHeight / 2 - 26.dp).coerceAtLeast(0.dp)
        val listState = rememberLazyListState()
        LaunchedEffect(currentIndex) {
            if (currentIndex in lines.indices) {
                listState.animateScrollToItem(index = currentIndex)
            }
        }
        // 播放控制器每 250ms 上报一次位置，这里用 50ms 的本地插值让逐字高亮更顺滑；
        // 每次收到新位置时以权威值为准，避免漂移。
        var smoothPos by remember { mutableLongStateOf(positionMs) }
        LaunchedEffect(positionMs) { smoothPos = positionMs }
        val latestPos by rememberUpdatedState(positionMs)
        LaunchedEffect(isPlaying) {
            if (!isPlaying) return@LaunchedEffect
            var last = System.nanoTime()
            while (true) {
                delay(50)
                val now = System.nanoTime()
                if (smoothPos <= latestPos + 400) {
                    smoothPos += (now - last) / 1_000_000
                }
                last = now
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(vertical = verticalPad),
        ) {
            itemsIndexed(lines) { i, line ->
                LyricLineText(
                    line = line,
                    active = i == currentIndex,
                    positionMs = if (i == currentIndex) smoothPos else positionMs,
                    activeSize = activeSize,
                    inactiveSize = inactiveSize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                )
            }
        }
    }
}

/** 单行歌词：当前行用强调色；KRC 逐字行按进度从左到右扫色。 */
@Composable
private fun LyricLineText(
    line: LyricLine,
    active: Boolean,
    positionMs: Long,
    activeSize: TextUnit,
    inactiveSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val style = TextStyle(
        fontSize = if (active) activeSize else inactiveSize,
        lineHeight = if (active) activeSize * 1.45f else inactiveSize * 1.45f,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = TextAlign.Center,
    )
    val karaoke = active && line.isWordByWord
    if (!karaoke) {
        Text(
            text = line.text,
            color = if (active) MaterialTheme.colorScheme.primary else PlayerSub.copy(alpha = 0.72f),
            style = style,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }
    val progress = KrcParser.lineProgress(line, positionMs)
    Box(modifier = modifier) {
        Text(
            text = line.text,
            color = PlayerSub.copy(alpha = 0.55f),
            style = style,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = line.text,
            color = MaterialTheme.colorScheme.primary,
            style = style,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    val width = size.width * progress
                    if (width > 0f) {
                        clipRect(right = width) { this@drawWithContent.drawContent() }
                    }
                },
        )
    }
}

/** 全屏歌词（沉浸模式）：只保留大号歌词，点击任意处退出。 */
@Composable
private fun ImmersiveLyrics(
    lines: List<LyricLine>,
    currentIndex: Int,
    positionMs: Long,
    isPlaying: Boolean,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExit,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = "全屏歌词 · 点击任意处退出",
                style = MaterialTheme.typography.labelSmall,
                color = PlayerSub.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
            )
            if (lines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("暂无歌词", color = PlayerSub, style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                LyricsList(
                    lines = lines,
                    currentIndex = currentIndex,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    activeSize = 24.sp,
                    inactiveSize = 18.sp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var keyword by remember { mutableStateOf(listOf(song.name, song.singer).filter { it.isNotBlank() }.joinToString(" ")) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayerSheet,
        contentColor = PlayerText,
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
                    color = PlayerText,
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
                        color = PlayerSub,
                    )
                }
            }

            val candidates = bundle?.candidates.orEmpty()
            if (candidates.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("歌词版本", style = MaterialTheme.typography.titleSmall, color = PlayerText)
                Spacer(Modifier.height(4.dp))
                candidates.take(8).forEach { c ->
                    val selected = c.id == bundle?.selectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(c) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${c.song.ifEmpty { song.name }} - ${c.singer.ifEmpty { song.singer }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else PlayerText,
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
                                color = PlayerSub,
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
            Text("搜索其他歌词", style = MaterialTheme.typography.titleSmall, color = PlayerText)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PlayerText),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (keyword.isNotBlank()) onSearch(keyword) }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (keyword.isEmpty()) {
                                Text("输入歌名 / 歌手", color = PlayerSub.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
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
                    color = PlayerText,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearFilter) { Text("清空", color = MaterialTheme.colorScheme.primary) }
            }
            Text(
                text = "每行一条规则：正则=>替换文本；不带 => 表示删除匹配行；# 开头为注释。例如 作词|作曲 删除制作信息行。",
                style = MaterialTheme.typography.labelSmall,
                color = PlayerSub,
            )
            Spacer(Modifier.height(8.dp))
            BasicTextField(
                value = filterText,
                onValueChange = onFilterText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = PlayerText),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                minLines = 3,
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.TopStart) {
                        if (filterText.isEmpty()) {
                            Text(
                                "作词[：:].*|作曲[：:].*",
                                color = PlayerSub.copy(alpha = 0.5f),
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

@Composable
private fun ProgressRow(pos: Long, duration: Long, onSeek: (Long) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val progress = when {
        dragging -> dragValue
        duration > 0 -> (pos.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = {
                dragging = true
                dragValue = it
            },
            onValueChangeFinished = {
                if (duration > 0) onSeek((dragValue * duration).toLong())
                dragging = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRing(RoundedCornerShape(50)),
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        ) {
            Text(
                text = Format.time(if (dragging) (dragValue * duration).toLong() else pos),
                color = PlayerSub,
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = Format.time(duration),
                color = PlayerSub,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun ControlsRow(state: PlayerUiState, playback: PlaybackController) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { playback.toggleRepeat() },
            modifier = Modifier.focusRing(CircleShape),
        ) {
            Icon(
                imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "循环模式",
                tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) PlayerSub else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(
            onClick = { playback.previous() },
            modifier = Modifier
                .size(52.dp)
                .focusRing(CircleShape),
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "上一首",
                tint = PlayerText,
                modifier = Modifier.size(36.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .focusRing(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable { playback.togglePlayPause() },
            contentAlignment = Alignment.Center,
        ) {
            if (state.isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = PlayerInk,
                    strokeWidth = 2.5.dp,
                )
            } else {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                    tint = PlayerInk,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        IconButton(
            onClick = { playback.next() },
            enabled = state.hasNext,
            modifier = Modifier
                .size(52.dp)
                .focusRing(CircleShape),
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "下一首",
                tint = if (state.hasNext) PlayerText else PlayerText.copy(alpha = 0.3f),
                modifier = Modifier.size(36.dp),
            )
        }
        IconButton(
            onClick = { playback.toggleShuffle() },
            modifier = Modifier.focusRing(CircleShape),
        ) {
            Icon(
                Icons.Rounded.Shuffle,
                contentDescription = "随机播放",
                tint = if (state.shuffle) MaterialTheme.colorScheme.primary else PlayerSub,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun BottomRow(
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    qualityLabel: String,
    onQuality: () -> Unit,
    speedLabel: String,
    onSpeed: () -> Unit,
    onDetail: () -> Unit,
    onShare: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onFavorite, modifier = Modifier.focusRing(CircleShape)) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "取消收藏" else "收藏",
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else PlayerSub,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = onDetail, modifier = Modifier.focusRing(CircleShape)) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "歌曲详情",
                tint = PlayerSub,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = onShare, modifier = Modifier.focusRing(CircleShape)) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "分享",
                tint = PlayerSub,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        PlayerChip(
            text = "倍速 · $speedLabel",
            onClick = onSpeed,
        )
        Spacer(Modifier.width(8.dp))
        PlayerChip(
            text = "音质 · $qualityLabel",
            onClick = onQuality,
        )
    }
}

@Composable
private fun PlayerChip(text: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .focusRing(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            color = PlayerSub,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** 实时频谱柱（B4 实验功能）：0..1 的柱子高度。 */
@Composable
private fun SpectrumBars(bars: List<Float>, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val n = bars.size
        if (n == 0) return@Canvas
        val gap = size.width * 0.008f
        val w = (size.width - gap * (n - 1)) / n
        for (i in 0 until n) {
            val level = bars[i].coerceIn(0f, 1f)
            val h = (size.height * level).coerceAtLeast(1.5f)
            drawRoundRect(
                color = accent.copy(alpha = 0.5f + 0.5f * level),
                topLeft = androidx.compose.ui.geometry.Offset(i * (w + gap), size.height - h),
                size = androidx.compose.ui.geometry.Size(w, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2f, w / 2f),
            )
        }
    }
}
