package com.echomusic.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.R
import com.echomusic.android.core.AsyncState
import com.echomusic.android.core.Format
import com.echomusic.android.data.ChartBlock
import com.echomusic.android.data.MainFeed
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.RankBoard
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.data.storageKey
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeChapterTitle
import com.echomusic.android.ui.components.AnimeMiniTag
import com.echomusic.android.ui.components.AnimeTitleFont
import com.echomusic.android.ui.components.DashLine
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassSceneScaffold
import com.echomusic.android.ui.components.LocalBottomContentInset
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.PlayTriangle
import com.echomusic.android.ui.components.Waveform
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.components.liquidClickable
import com.echomusic.android.ui.components.WinterMark
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalBackdrop
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.LocalWinter
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CancellationException

/**
 * 主界面（磨砂玻璃风格）：对应参考设计 index.html 的原生实现。
 * 顶栏（品牌 + 搜索胶囊 + 麦克风）→ 每日推荐舞台（方形卡片 + 横向滑动唱片）→
 * 新歌故事（横向卡片）→ 双榜单（两列，各 3 首）→ 推荐歌单。
 */
@Composable
fun HomeScreen(
    playback: PlaybackController,
    repo: MusicRepository,
    onOpenSearch: () -> Unit,
    onOpenPlaylist: (PlaylistSource) -> Unit,
    onOpenFm: () -> Unit = {},
    onOpenPlayer: () -> Unit = {},
) {
    var state by remember {
        mutableStateOf<AsyncState<MainFeed>>(
            repo.cachedMainFeed()?.let { AsyncState.Ready(it) } ?: AsyncState.Loading,
        )
    }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        // 切回首页时若仍有有效缓存，直接复用内容，不闪加载、不重复请求 6 个接口。
        if (attempt == 0 && state is AsyncState.Ready) return@LaunchedEffect
        state = AsyncState.Loading
        state = try {
            AsyncState.Ready(repo.mainFeed(forceRefresh = attempt > 0))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AsyncState.Failed(Format.friendlyMessage(e))
        }
    }

    when (val s = state) {
        AsyncState.Loading -> LoadingBox("正在为你准备内容…")
        is AsyncState.Failed -> ErrorBox(s.message) { attempt++ }
        is AsyncState.Ready -> HomeContent(
            data = s.data,
            playback = playback,
            onOpenSearch = onOpenSearch,
            onOpenPlaylist = onOpenPlaylist,
            onOpenFm = onOpenFm,
            onOpenPlayer = onOpenPlayer,
        )
    }
}

@Composable
private fun HomeContent(
    data: MainFeed,
    playback: PlaybackController,
    onOpenSearch: () -> Unit,
    onOpenPlaylist: (PlaylistSource) -> Unit,
    onOpenFm: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val session by Session.info.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()
    var showRecognize by remember { mutableStateOf(false) }
    val daily = data.daily
    val dailyKey = PlaylistSource.Daily().storageKey()
    val greeting = if (session.nickname.isBlank()) {
        "Hi，${Format.greeting()}！"
    } else {
        "Hi，${session.nickname}，${Format.greeting()}！"
    }

    if (LocalAnime.current) {
        AnimeHomeContent(
            data = data,
            playback = playback,
            greeting = greeting,
            onOpenSearch = onOpenSearch,
            onOpenPlaylist = onOpenPlaylist,
            onOpenFm = onOpenFm,
            onOpenPlayer = onOpenPlayer,
        )
        return
    }

    // 冬日应用主题：独立的雪景首页（雪景今日推荐 + FM + 榜单 + 歌单），不复用默认玻璃首页
    if (LocalWinter.current) {
        WinterHomeContent(
            data = data,
            playback = playback,
            greeting = greeting,
            onOpenSearch = onOpenSearch,
            onOpenPlaylist = onOpenPlaylist,
            onOpenFm = onOpenFm,
            onOpenPlayer = onOpenPlayer,
        )
        return
    }

    GlassSceneScaffold(
        overlay = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp),
            ) {
                BrandHeader(
                    onOpenSearch = onOpenSearch,
                    onMic = { showRecognize = true },
                )
            }
        },
        content = { topInset ->
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset + 22.dp,
            bottom = 24.dp + LocalBottomContentInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            DailySection(
                daily = daily,
                currentId = playerState.current?.id,
                playerIsPlaying = playerState.isPlaying,
                playerIsBuffering = playerState.isBuffering,
                greeting = greeting,
                onOpenDaily = { onOpenPlaylist(PlaylistSource.Daily()) },
                onPlayAt = { i -> playback.playAll(daily, i, dailyKey) },
                onTogglePlayPause = { playback.togglePlayPause() },
                onEmptyDaily = { playback.notify("每日推荐暂时为空，稍后再试") },
                onOpenPlayer = {
                    if (playerState.current == null && daily.isNotEmpty()) {
                        playback.playAll(daily, 0, dailyKey)
                    }
                    onOpenPlayer()
                },
            )
        }
        item {
            StorySection(
                newSongs = data.newSongs,
                onOpenFm = onOpenFm,
                onPlayAt = { i -> playback.playAll(data.newSongs, i) },
                onPlayAll = {
                    if (data.newSongs.isNotEmpty()) playback.playAll(data.newSongs, 0)
                },
            )
        }
        if (data.charts.any { it.songs.isNotEmpty() }) {
            item {
                ChartsSection(
                    charts = data.charts,
                    currentId = playerState.current?.id,
                    onOpenBoard = { b ->
                        onOpenPlaylist(PlaylistSource.Rank(b.rankId, b.name, b.cover, b.update))
                    },
                    onPlay = { block, i ->
                        playback.playAll(block.songs, i, "rank:${block.board.rankId}")
                    },
                )
            }
        }
        if (data.playlists.isNotEmpty()) {
            item {
                PlaylistsSection(
                    playlists = data.playlists,
                    onOpen = { p ->
                        onOpenPlaylist(
                            PlaylistSource.Collection(
                                id = p.id,
                                title = p.name,
                                cover = p.cover,
                                creator = p.creator,
                                intro = p.intro,
                                playCount = p.playCount,
                            ),
                        )
                    },
                )
            }
        }
    }
        },
    )

    if (showRecognize) {
        RecognizeDialog(
            playback = playback,
            onDismiss = { showRecognize = false },
            onOpenPlayer = onOpenPlayer,
        )
    }
}

// ==================== 白猫日和首页 ====================

/**
 * 白猫日和的首页布局：软件图标顶栏 + 今日推荐大卡 + 独立私人 FM 卡 + 横向榜单大卡 + 歌单画报。
 * 与旧版磁盘机舞台完全分叉，不复用旧背景和玻璃顶栏；也不包含「新歌故事」区块。
 */
@Composable
private fun AnimeHomeContent(
    data: MainFeed,
    playback: PlaybackController,
    greeting: String,
    onOpenSearch: () -> Unit,
    onOpenPlaylist: (PlaylistSource) -> Unit,
    onOpenFm: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val playerState by playback.state.collectAsStateWithLifecycle()
    var showRecognize by remember { mutableStateOf(false) }
    val daily = data.daily
    val dailyKey = PlaylistSource.Daily().storageKey()
    val currentInDaily = playerState.current?.id?.let { id -> daily.any { it.id == id } } == true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 24.dp + LocalBottomContentInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            AnimeHomeHeader(
                onOpenSearch = onOpenSearch,
                onMic = { showRecognize = true },
            )
        }
        item {
            AnimeDailyCard(
                daily = daily,
                greeting = greeting,
                currentInDaily = currentInDaily,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering,
                onOpenDaily = { onOpenPlaylist(PlaylistSource.Daily()) },
                onPlay = {
                    when {
                        daily.isEmpty() -> playback.notify("每日推荐暂时为空，稍后再试")
                        currentInDaily -> playback.togglePlayPause()
                        else -> playback.playAll(daily, 0, dailyKey)
                    }
                },
            )
        }
        item {
            AnimeFmBanner(onClick = onOpenFm)
        }
        if (data.charts.any { it.songs.isNotEmpty() }) {
            item {
                AnimeChartsSection(
                    charts = data.charts,
                    currentId = playerState.current?.id,
                    onOpenBoard = { b ->
                        onOpenPlaylist(PlaylistSource.Rank(b.rankId, b.name, b.cover, b.update))
                    },
                    onPlay = { block, i ->
                        playback.playAll(block.songs, i, "rank:${block.board.rankId}")
                    },
                )
            }
        }
        if (data.playlists.isNotEmpty()) {
            item {
                AnimePlaylistsSection(
                    playlists = data.playlists,
                    onOpen = { p ->
                        onOpenPlaylist(
                            PlaylistSource.Collection(
                                id = p.id,
                                title = p.name,
                                cover = p.cover,
                                creator = p.creator,
                                intro = p.intro,
                                playCount = p.playCount,
                            ),
                        )
                    },
                )
            }
        }
    }

    if (showRecognize) {
        RecognizeDialog(
            playback = playback,
            onDismiss = { showRecognize = false },
            onOpenPlayer = onOpenPlayer,
        )
    }
}

@Composable
private fun AnimeHomeHeader(
    onOpenSearch: () -> Unit,
    onMic: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_full),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(AnimeTheme.Paper)
                .border(1.5.dp, AnimeTheme.Card, CircleShape)
                .border(1.dp, AnimeTheme.Line, CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Frostune",
                style = TextStyle(
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                    color = AnimeTheme.Ink,
                ),
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = AnimeTheme.BlueDeep,
                    modifier = Modifier.size(11.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "白猫日和 · 今天也要好好听歌",
                    style = TextStyle(fontSize = 10.5.sp, color = AnimeTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AnimeHeaderAction(Icons.Rounded.Search, "搜索", onOpenSearch)
        Spacer(Modifier.width(8.dp))
        AnimeHeaderAction(Icons.Rounded.Mic, "听歌识曲", onMic)
    }
}

@Composable
private fun AnimeHeaderAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(AnimeTheme.Card)
            .border(1.dp, AnimeTheme.Line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = AnimeTheme.Ink,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun AnimeDailyCard(
    daily: List<Song>,
    greeting: String,
    currentInDaily: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onOpenDaily: () -> Unit,
    onPlay: () -> Unit,
) {
    val cardShape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(254.dp)
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    listOf(AnimeTheme.BluePale, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                ),
            )
            .border(1.dp, AnimeTheme.Card.copy(alpha = 0.9f), cardShape)
            .clickable(onClick = onOpenDaily),
    ) {
        // 背景猫爪和右下角的白色圆形，给透明立绘一个柔和的落点
        Icon(
            imageVector = Icons.Rounded.Pets,
            contentDescription = null,
            tint = AnimeTheme.Card.copy(alpha = 0.50f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 18.dp)
                .size(58.dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 2.dp, bottom = 2.dp)
                .size(190.dp)
                .clip(CircleShape)
                .background(AnimeTheme.Card.copy(alpha = 0.56f)),
        )
        Image(
            painter = painterResource(R.drawable.anime_grey_full),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp)
                .height(246.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.63f)
                .padding(start = 20.dp, top = 16.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = AnimeTheme.BlueDeep,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "TODAY'S MIX",
                    style = TextStyle(
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.BlueDeep,
                    ),
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "今天也来听点什么？",
                style = TextStyle(
                    fontFamily = AnimeTitleFont,
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = AnimeTheme.Ink,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = greeting,
                style = TextStyle(fontSize = 11.sp, color = AnimeTheme.InkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = if (daily.isEmpty()) "每日推荐正在准备中" else "每日推荐 · ${daily.size} 首",
                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = AnimeTheme.BlueDark),
                maxLines = 1,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(AnimeTheme.Card)
                    .border(1.dp, AnimeTheme.Card, RoundedCornerShape(20.dp))
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    isBuffering -> CircularProgressIndicator(
                        color = AnimeTheme.BlueDeep,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                    currentInDaily && isPlaying -> Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = AnimeTheme.BlueDeep,
                        modifier = Modifier.size(16.dp),
                    )
                    else -> PlayTriangle(color = AnimeTheme.BlueDeep, size = 12.dp)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (currentInDaily && isPlaying) "暂停" else "开始播放",
                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AnimeTheme.BlueDeep),
                )
            }
        }
    }
}

// ==================== 白猫日和：私人 FM / 榜单 / 歌单 ====================

/** 白猫日和首页的私人 FM 横卡（替代原「新歌故事」里的 FM 小卡）。 */
@Composable
private fun AnimeFmBanner(onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(AnimeTheme.BluePale, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                ),
            )
            .border(1.dp, AnimeTheme.Card.copy(alpha = 0.92f), shape)
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(R.drawable.anime_blue_neko),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.44f),
        )
        // 左侧纸感蒙层：让标题与说明不被右侧立绘抢走可读性
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to AnimeTheme.Paper.copy(alpha = 0.98f),
                        0.45f to AnimeTheme.Paper.copy(alpha = 0.92f),
                        0.70f to AnimeTheme.Paper.copy(alpha = 0.25f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        AnimeMiniTag(
            text = "ON AIR",
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            background = AnimeTheme.Card.copy(alpha = 0.90f),
            contentColor = AnimeTheme.BlueDeep,
        )
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp, end = 96.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AnimeTheme.Card)
                    .border(1.dp, AnimeTheme.Line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = AnimeTheme.BlueDeep,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = AnimeTheme.BlueDeep,
                        modifier = Modifier.size(10.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "WHITE CAT RADIO",
                        style = TextStyle(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = AnimeTheme.BlueDeep,
                        ),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "私人 FM",
                    style = TextStyle(
                        fontFamily = AnimeTitleFont,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.Ink,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "无限电台 · 按你的口味一直播",
                    style = TextStyle(fontSize = 10.sp, color = AnimeTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 白猫日和首页的榜单区：横向大卡轮播，替代原来的两列窄卡。 */
@Composable
private fun AnimeChartsSection(
    charts: List<ChartBlock>,
    currentId: String?,
    onOpenBoard: (RankBoard) -> Unit,
    onPlay: (ChartBlock, Int) -> Unit,
) {
    Column {
        AnimeChapterTitle(
            title = "榜单速览",
            eyebrow = "CHARTS · 今日热播",
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(end = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(charts, key = { it.board.rankId }) { block ->
                AnimeChartBoardCard(
                    block = block,
                    currentId = currentId,
                    onOpenBoard = { onOpenBoard(block.board) },
                    onPlay = { i -> onPlay(block, i) },
                )
            }
        }
    }
}

@Composable
private fun AnimeChartBoardCard(
    block: ChartBlock,
    currentId: String?,
    onOpenBoard: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .width(256.dp)
            .clip(shape)
            .background(AnimeTheme.Card)
            .border(1.dp, AnimeTheme.Line, shape)
            .clickable(onClick = onOpenBoard)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(
                url = block.board.coverUrl,
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.board.name,
                    style = TextStyle(
                        fontFamily = AnimeTitleFont,
                        fontSize = 16.5.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.Ink,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (block.board.update.isNotBlank()) {
                    Text(
                        text = block.board.update,
                        style = TextStyle(fontSize = 9.5.sp, color = AnimeTheme.InkSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "打开榜单",
                tint = AnimeTheme.BlueDeep,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        if (block.songs.isEmpty()) {
            Text(
                text = "暂时取不到榜单歌曲",
                style = TextStyle(fontSize = 10.sp, color = AnimeTheme.InkSecondary),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                block.songs.take(3).forEachIndexed { i, song ->
                    AnimeChartSongRow(
                        song = song,
                        index = i + 1,
                        isCurrent = song.id == currentId,
                        onClick = { onPlay(i) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeChartSongRow(
    song: Song,
    index: Int,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) AnimeTheme.BluePale else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (index == 1) AnimeTheme.PinkPale else AnimeTheme.LavenderPale),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (index == 1) AnimeTheme.BlueDark else AnimeTheme.InkSecondary,
                ),
            )
        }
        Spacer(Modifier.width(8.dp))
        CoverImage(
            url = song.coverUrl,
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(9.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.name,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AnimeTheme.Ink,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.singer.ifBlank { "未知歌手" },
                style = TextStyle(fontSize = 9.5.sp, color = AnimeTheme.InkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Waveform(color = AnimeTheme.BlueDeep, playing = true, barCount = 3, height = 12.dp)
        } else {
            PlayTriangle(color = AnimeTheme.BlueDeep, size = 10.dp)
        }
    }
}

/** 白猫日和首页的歌单区：带播放量的画报卡。 */
@Composable
private fun AnimePlaylistsSection(playlists: List<Playlist>, onOpen: (Playlist) -> Unit) {
    Column {
        AnimeChapterTitle(
            title = "日和歌单",
            eyebrow = "PLAYLISTS · 为你挑选",
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(end = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(playlists, key = { it.id }) { p ->
                AnimePlaylistCard(playlist = p, onClick = { onOpen(p) })
            }
        }
    }
}

@Composable
private fun AnimePlaylistCard(playlist: Playlist, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .width(146.dp)
            .clip(shape)
            .background(AnimeTheme.Card)
            .border(1.dp, AnimeTheme.Line, shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box {
            CoverImage(
                url = playlist.coverUrl,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                shape = RoundedCornerShape(16.dp),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(AnimeTheme.Card.copy(alpha = 0.90f))
                    .border(1.dp, AnimeTheme.Line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = AnimeTheme.BlueDeep,
                    modifier = Modifier.size(11.dp),
                )
            }
            if (playlist.playCount > 0) {
                AnimeMiniTag(
                    text = Format.count(playlist.playCount),
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .background(AnimeTheme.BlueDeep, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PlayTriangle(color = Color.White, size = 10.dp)
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = playlist.name,
            style = TextStyle(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AnimeTheme.Ink,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = playlist.creator.ifBlank { "酷狗歌单" },
            style = TextStyle(fontSize = 9.5.sp, color = AnimeTheme.InkSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ==================== 顶栏 ====================

@Composable
private fun BrandHeader(onOpenSearch: () -> Unit, onMic: () -> Unit) {
    val g = LocalGlassColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalWinter.current) {
            WinterMark(size = 15.dp, color = g.ink, strokeWidth = 1.3.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = "Frostune",
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp, color = g.ink),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .widthIn(max = 152.dp)
                .height(34.dp)
                .glassBackground(RoundedCornerShape(10.dp), light = true, elevation = 8.dp)
                .liquidClickable(RoundedCornerShape(10.dp), onClick = onOpenSearch)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "搜索音乐、歌手",
                style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "搜索",
                tint = g.ink,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .glassBackground(CircleShape, light = true, elevation = 2.dp)
                .liquidClickable(CircleShape, onClick = onMic),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "听歌识曲",
                tint = g.ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// ==================== 区块标题 ====================

@Composable
private fun SectionHeaderRow(
    title: String,
    onAction: () -> Unit,
    greeting: String? = null,
    actionLabel: String = "查看$title",
) {
    val g = LocalGlassColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
            maxLines = 1,
        )
        if (greeting != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .glassBackground(RoundedCornerShape(8.dp), light = true, elevation = 2.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = greeting,
                    style = TextStyle(fontSize = 11.sp, color = g.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .glassBackground(CircleShape, light = true, elevation = 2.dp)
                .liquidClickable(CircleShape, onClick = onAction),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = actionLabel,
                tint = g.ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// ==================== 每日推荐舞台 ====================

/** 无限唱片流的锚点：取一个足够大的、按唱片数量对齐的中点，左右都能一直滑。 */
private fun loopCenterFor(size: Int): Int =
    if (size <= 0) 0 else (Int.MAX_VALUE / 2 / size) * size

/** 在环形唱片序列里从 [from] 到 [to] 的最短位移（正向 +，反向 -）。 */
private fun shortestLoopDelta(from: Int, to: Int, size: Int): Int {
    if (size <= 0) return 0
    val forward = (((to - from) % size) + size) % size
    return if (forward <= size / 2) forward else forward - size
}

/** 当前离唱片机卡槽圆心最近的可见唱片：返回虚拟下标与距离（像素）。 */
private fun nearestVisibleItem(state: LazyListState, slotCenterPx: Float): Pair<Int, Float>? {
    var best = -1
    var bestDist = Float.MAX_VALUE
    for (item in state.layoutInfo.visibleItemsInfo) {
        val center = item.offset + item.size / 2f
        val d = kotlin.math.abs(center - slotCenterPx)
        if (d < bestDist) {
            bestDist = d
            best = item.index
        }
    }
    return if (best >= 0) best to bestDist else null
}

@Composable
private fun DailySection(
    daily: List<Song>,
    currentId: String?,
    playerIsPlaying: Boolean,
    playerIsBuffering: Boolean,
    greeting: String,
    onOpenDaily: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onEmptyDaily: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val g = LocalGlassColors.current
    // 环形唱片流：内容按 daily.size 重复无限份，锚点放在中段，左右都滑不到尽头
    val loopCenter = remember(daily.size) { loopCenterFor(daily.size) }
    val initialLoopIndex = remember {
        val real = daily.indexOfFirst { it.id == currentId }
        if (daily.isEmpty()) 0 else loopCenter + (if (real >= 0) real else 0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialLoopIndex)
    // 唱片机卡槽（左侧方形卡片）的位置：contentPadding 44dp + 唱片半径 43dp = 唱片对齐时的圆心
    val slotCenterPx = with(LocalDensity.current) { 87.dp.toPx() }
    // 手势松手后，若最近的唱片离槽位圆心不超过这个距离就认为已经对齐（避免抖动式微调）
    val snapThresholdPx = with(LocalDensity.current) { 2.dp.toPx() }
    val dailyState = rememberUpdatedState(daily)
    val currentIdState = rememberUpdatedState(currentId)
    val playAtState = rememberUpdatedState(onPlayAt)

    // 唱片机口当前对准的唱片下标：取离槽位圆心最近的可见唱片（虚拟下标映射回 daily）
    val alignedVirtual by remember(daily, slotCenterPx) {
        derivedStateOf { nearestVisibleItem(listState, slotCenterPx)?.first ?: -1 }
    }
    val alignedIndex = if (daily.isNotEmpty() && alignedVirtual >= 0) {
        alignedVirtual % daily.size
    } else {
        val cur = daily.indexOfFirst { it.id == currentIdState.value }
        if (cur >= 0) cur else 0
    }
    // 卡片 = 唱片机口对准的那张唱片（而不是播放器里正在播的那首），两者身份一致时才镜像播放状态
    val stageSong = daily.getOrNull(alignedIndex) ?: daily.firstOrNull()
    val stageIsCurrent = stageSong != null && stageSong.id == currentId

    // 数据刷新：当前曲目在 daily 中就定位到它，否则回到 0（瞬时定位，避免刷新后卡片与唱片错位）；
    // 外部切歌（迷你条下一首、从榜单/歌单播放等）→ 对应唱片动画吸附到唱片机。
    // 两个触发合并到同一个 effect，刷新时不会和吸附动画互相打架。
    val dailyIds = remember(daily) { daily.map { it.id } }
    val currentIndex = if (currentId == null) -1 else daily.indexOfFirst { it.id == currentId }
    var settledIds by remember { mutableStateOf(dailyIds) }
    LaunchedEffect(dailyIds, currentIndex) {
        val dataChanged = dailyIds != settledIds
        settledIds = dailyIds
        if (daily.isEmpty()) return@LaunchedEffect
        if (dataChanged) {
            // 新数据 / 新长度：回到新环形锚点，瞬时定位避免错位
            listState.scrollToItem(loopCenter + if (currentIndex in daily.indices) currentIndex else 0)
        } else if (currentIndex in daily.indices) {
            // 外部切歌 / 手动选中的唱片：沿最短方向吸附到它的虚拟副本
            val anchor = nearestVisibleItem(listState, slotCenterPx)?.first ?: listState.firstVisibleItemIndex
            val anchorReal = anchor % daily.size
            val delta = shortestLoopDelta(anchorReal, currentIndex, daily.size)
            listState.animateScrollToItem(anchor + delta)
        }
    }

    // 手动把唱片滑到唱片机口 → 停下时对准的那张唱片立即播放；
    // 若对准的正是当前播放曲目：只做一次精确吸附回槽位（不重新起播），已经完全对齐则跳过。
    LaunchedEffect(listState) {
        var scrolling = false
        snapshotFlow { listState.isScrollInProgress }.collect { busy ->
            if (busy) {
                scrolling = true
                return@collect
            }
            if (!scrolling) return@collect // 初始态、数据变更导致的非手势滚动不触发
            scrolling = false
            val (best, bestDist) = nearestVisibleItem(listState, slotCenterPx) ?: return@collect
            val dailyNow = dailyState.value
            if (dailyNow.isEmpty()) return@collect
            val real = best % dailyNow.size
            val song = dailyNow.getOrNull(real) ?: return@collect
            if (song.id != currentIdState.value) {
                // 对准的是另一首歌：起播（currentId 变化后由上面的吸附动画精确吸回槽位）
                playAtState.value(real)
            } else if (bestDist > snapThresholdPx) {
                listState.animateScrollToItem(best)
            }
        }
    }

    // 唱片列单独录进内容采样层：上面的播放卡片玻璃实时透出并折射下方的唱片
    val ambientBackdrop = LocalBackdrop.current
    val recordBackdrop = rememberLayerBackdrop()
    val cardBackdrop = if (ambientBackdrop != null) {
        rememberCombinedBackdrop(ambientBackdrop, recordBackdrop)
    } else {
        null
    }

    Column {
        SectionHeaderRow(title = "每日推荐", greeting = greeting, onAction = onOpenDaily)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
        ) {
            if (daily.isEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(start = 116.dp)
                        .align(Alignment.CenterStart),
                ) {
                    Text(
                        text = "今日推荐暂时为空，下拉重试",
                        style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                    )
                }
            } else {
                // 下层：横向滑动的圆形唱片（首个缩进 44dp，进入唱片机位时被方形卡片压住大半）
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(recordBackdrop),
                    contentPadding = PaddingValues(start = 44.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 无限循环：每次只渲染当前可见的唱片，虚拟下标映射回 daily 的真实下标
                    items(count = Int.MAX_VALUE, key = { "daily-loop-$it" }) { virtual ->
                        val real = virtual % daily.size
                        val song = daily[real]
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .glassBackground(CircleShape, light = true, elevation = 10.dp)
                                .liquidClickable(CircleShape) { onPlayAt(real) },
                            contentAlignment = Alignment.Center,
                        ) {
                            CoverImage(
                                url = song.coverUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                                shape = CircleShape,
                            )
                        }
                    }
                }
            }
            // 上层：固定的方形唱片机卡片（显示唱片机口对准的那张唱片）
            CompositionLocalProvider(LocalBackdrop provides (cardBackdrop ?: ambientBackdrop)) {
                DailyMainCard(
                    song = stageSong,
                    isPlaying = stageIsCurrent && playerIsPlaying,
                    isBuffering = stageIsCurrent && playerIsBuffering,
                    onToggle = {
                        when {
                            stageIsCurrent -> onTogglePlayPause()
                            daily.isNotEmpty() -> onPlayAt(alignedIndex.coerceIn(0, daily.lastIndex))
                            else -> onEmptyDaily()
                        }
                    },
                    onOpen = onOpenPlayer,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }
        }
    }
}

@Composable
private fun DailyMainCard(
    song: Song?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val g = LocalGlassColors.current
    Column(
        modifier = modifier
            .size(104.dp)
            // 轻玻璃层：下方唱片列会通过内容采样层实时透出来
            .glassBackground(RoundedCornerShape(16.dp), light = true, elevation = 14.dp)
            .liquidClickable(RoundedCornerShape(16.dp), onClick = onOpen)
            .padding(10.dp),
    ) {
        Column(modifier = Modifier.widthIn(max = 78.dp)) {
            Text(
                text = song?.name ?: "每日推荐",
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = g.ink,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song?.singer?.ifBlank { "未知歌手" } ?: "为你准备",
                style = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, color = g.inkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Waveform(color = g.ink, playing = isPlaying, height = 16.dp)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .glassBackground(CircleShape, light = true, elevation = 2.dp)
                    .liquidClickable(CircleShape, onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isBuffering -> CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 1.8.dp,
                        color = g.ink,
                    )
                    isPlaying -> Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = "暂停",
                        tint = g.ink,
                        modifier = Modifier.size(18.dp),
                    )
                    else -> PlayTriangle(color = g.ink, size = 12.dp)
                }
            }
        }
    }
}

// ==================== 新歌故事 ====================

@Composable
private fun StorySection(
    newSongs: List<Song>,
    onOpenFm: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onPlayAll: () -> Unit,
) {
    Column {
        SectionHeaderRow(title = "新歌故事", onAction = onPlayAll, actionLabel = "播放全部新歌")
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "story-fm") { FmStoryCard(onClick = onOpenFm) }
            itemsIndexed(
                newSongs.take(6),
                key = { i, s -> "story-$i-${s.id}" },
            ) { i, song ->
                StoryCard(song = song, onClick = { onPlayAt(i) })
            }
        }
    }
}

@Composable
private fun StoryCard(song: Song, onClick: () -> Unit) {
    val g = LocalGlassColors.current
    Column(
        modifier = Modifier
            .width(205.dp)
            .height(196.dp)
            .glassBackground(RoundedCornerShape(14.dp), elevation = 10.dp)
            .liquidClickable(RoundedCornerShape(14.dp), onClick = onClick)
            .padding(11.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = song.name,
                    style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = g.ink),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.singer.ifBlank { "未知歌手" },
                    style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, color = g.inkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (song.durationMs > 0) "时长 ${Format.time(song.durationMs)}" else "新歌速递",
                    style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, color = g.inkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .fillMaxHeight()
                    .glassBackground(RoundedCornerShape(8.dp), light = true, elevation = 3.dp)
                    .padding(3.dp),
            ) {
                CoverImage(
                    url = song.coverUrl,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(6.dp),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        DashLine(color = g.inkSecondary.copy(alpha = 0.28f))
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "专辑",
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song.album.ifBlank { "新歌速递" },
                style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, color = g.ink),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FmStoryCard(onClick: () -> Unit) {
    val g = LocalGlassColors.current
    Column(
        modifier = Modifier
            .width(205.dp)
            .height(196.dp)
            .glassBackground(RoundedCornerShape(14.dp), elevation = 10.dp)
            .liquidClickable(RoundedCornerShape(14.dp), onClick = onClick)
            .padding(11.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "私人 FM",
                    style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = g.ink),
                    maxLines = 1,
                )
                Text(
                    text = "根据你的口味无限连播",
                    style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, color = g.inkSecondary),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "随时换一首",
                    style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, color = g.inkSecondary),
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .fillMaxHeight()
                    .glassBackground(RoundedCornerShape(8.dp), light = true, elevation = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = g.ink,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        DashLine(color = g.inkSecondary.copy(alpha = 0.28f))
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "无限电台",
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "打开私人 FM，自动连播并补充下一批推荐",
                style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, color = g.ink),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ==================== 双榜单 ====================

@Composable
private fun ChartsSection(
    charts: List<ChartBlock>,
    currentId: String?,
    onOpenBoard: (RankBoard) -> Unit,
    onPlay: (ChartBlock, Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        charts.forEach { block ->
            ChartColumn(
                block = block,
                currentId = currentId,
                modifier = Modifier.weight(1f),
                onOpenBoard = { onOpenBoard(block.board) },
                onPlay = { i -> onPlay(block, i) },
            )
        }
    }
}

@Composable
private fun ChartColumn(
    block: ChartBlock,
    currentId: String?,
    modifier: Modifier = Modifier,
    onOpenBoard: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    val g = LocalGlassColors.current
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .focusRing(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenBoard)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = block.board.name,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "打开${block.board.name}",
                tint = g.ink,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        if (block.songs.isEmpty()) {
            Text(
                text = "暂时取不到榜单歌曲",
                style = TextStyle(fontSize = 10.sp, color = g.inkSecondary),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.songs.forEachIndexed { i, song ->
                    ChartRowCard(
                        song = song,
                        isCurrent = song.id == currentId,
                        onClick = { onPlay(i) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartRowCard(song: Song, isCurrent: Boolean, onClick: () -> Unit) {
    val g = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .glassBackground(RoundedCornerShape(12.dp), elevation = 6.dp)
            .liquidClickable(RoundedCornerShape(12.dp), onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .glassBackground(RoundedCornerShape(8.dp), light = true, elevation = 2.dp)
                .padding(2.dp),
        ) {
            CoverImage(
                url = song.coverUrl,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(6.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.name,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = g.ink,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.singer.ifBlank { "未知歌手" },
                style = TextStyle(fontSize = 10.sp, color = g.inkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Waveform(color = g.ink, playing = true, barCount = 3, height = 12.dp)
        } else {
            PlayTriangle(color = g.ink, size = 10.dp)
        }
    }
}

// ==================== 推荐歌单 ====================

@Composable
private fun PlaylistsSection(playlists: List<Playlist>, onOpen: (Playlist) -> Unit) {
    val g = LocalGlassColors.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "推荐歌单",
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(end = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(playlists, key = { it.id }) { p ->
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .glassBackground(RoundedCornerShape(16.dp), elevation = 6.dp)
                        .liquidClickable(RoundedCornerShape(16.dp)) { onOpen(p) }
                        .padding(8.dp),
                ) {
                    CoverImage(
                        url = p.coverUrl,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = p.name,
                        style = TextStyle(fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    val meta = listOf(
                        p.creator,
                        if (p.playCount > 0) "${Format.count(p.playCount)} 播放" else "",
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                    Text(
                        text = meta.ifBlank { "歌单" },
                        style = TextStyle(fontSize = 10.sp, color = g.inkSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
