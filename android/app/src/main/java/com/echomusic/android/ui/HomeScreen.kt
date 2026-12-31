package com.echomusic.android.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.LocalWinter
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
                    onOpenBoard = { b -> onOpenPlaylist(PlaylistSource.Rank(b.rankId, b.name, b.cover, b.update)) },
                    onPlay = { block, i -> playback.playAll(block.songs, i, "rank:${block.board.rankId}") },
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
    val listState = rememberLazyListState()
    // 唱片机卡槽（左侧方形卡片）的位置：contentPadding 44dp + 唱片半径 43dp = 唱片对齐时的圆心
    val slotCenterPx = with(LocalDensity.current) { 87.dp.toPx() }
    // 手势松手后，若最近的唱片离槽位圆心不超过这个距离就认为已经对齐（避免抖动式微调）
    val snapThresholdPx = with(LocalDensity.current) { 2.dp.toPx() }
    val dailyState = rememberUpdatedState(daily)
    val currentIdState = rememberUpdatedState(currentId)
    val playAtState = rememberUpdatedState(onPlayAt)

    // 唱片机口当前对准的唱片下标：取离槽位圆心最近的可见唱片；没有可见项时回退到当前曲目（不在 daily 则 0）
    val alignedIndex by remember(daily, slotCenterPx) {
        derivedStateOf {
            val items = listState.layoutInfo.visibleItemsInfo
            var best = -1
            var bestDist = Float.MAX_VALUE
            for (item in items) {
                val center = item.offset + item.size / 2f
                val d = kotlin.math.abs(center - slotCenterPx)
                if (d < bestDist) {
                    bestDist = d
                    best = item.index
                }
            }
            if (best >= 0) {
                best
            } else {
                val id = currentIdState.value
                val cur = if (id == null) -1 else daily.indexOfFirst { it.id == id }
                if (cur >= 0) cur else 0
            }
        }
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
            listState.scrollToItem(if (currentIndex in daily.indices) currentIndex else 0)
        } else if (currentIndex in daily.indices) {
            listState.animateScrollToItem(currentIndex)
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
            val items = listState.layoutInfo.visibleItemsInfo
            var best = -1
            var bestDist = Float.MAX_VALUE
            for (item in items) {
                val center = item.offset + item.size / 2f
                val d = kotlin.math.abs(center - slotCenterPx)
                if (d < bestDist) {
                    bestDist = d
                    best = item.index
                }
            }
            val song = dailyState.value.getOrNull(best) ?: return@collect
            if (song.id != currentIdState.value) {
                // 对准的是另一首歌：起播（currentId 变化后由上面的吸附动画精确吸回槽位）
                playAtState.value(best)
            } else if (bestDist > snapThresholdPx) {
                listState.animateScrollToItem(best)
            }
        }
    }

    Column {
        SectionHeaderRow(title = "每日推荐", greeting = greeting, onAction = onOpenDaily)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // 唱片机底座也做成一块玻璃托盘，圆片与方形卡槽浮在玻璃上
                .glassBackground(RoundedCornerShape(26.dp), light = true, elevation = 12.dp)
                .padding(vertical = 8.dp)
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
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 44.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(daily, key = { i, s -> "daily-$i-${s.id}" }) { i, song ->
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .glassBackground(CircleShape, elevation = 8.dp)
                                .liquidClickable(CircleShape) { onPlayAt(i) },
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
            .glassBackground(RoundedCornerShape(16.dp), elevation = 12.dp)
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
