package com.echomusic.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.data.ChartBlock
import com.echomusic.android.data.MainFeed
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.RankBoard
import com.echomusic.android.data.Song
import com.echomusic.android.data.storageKey
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.PlayTriangle
import com.echomusic.android.ui.components.Waveform
import com.echomusic.android.ui.components.WinterCircleButton
import com.echomusic.android.ui.components.WinterMark
import com.echomusic.android.ui.components.WinterScene
import com.echomusic.android.ui.components.snowCap
import com.echomusic.android.ui.theme.WinterTheme

/**
 * 冬日应用主题的首页：雪景顶栏 + 冰湖今日推荐大卡 + 雪夜 FM 横卡 + 冰晶榜单大卡 + 雪国歌单画报。
 * 与默认玻璃首页、白猫日和首页完全分叉，只复用数据与播放控制。
 */
@Composable
internal fun WinterHomeContent(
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
            bottom = 24.dp + com.echomusic.android.ui.components.LocalBottomContentInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            WinterHomeHeader(onOpenSearch = onOpenSearch, onMic = { showRecognize = true })
        }
        item {
            WinterDailyCard(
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
        item { WinterFmBanner(onClick = onOpenFm) }
        if (data.charts.any { it.songs.isNotEmpty() }) {
            item {
                WinterChartsSection(
                    charts = data.charts,
                    currentId = playerState.current?.id,
                    onOpenBoard = { b ->
                        onOpenPlaylist(PlaylistSource.Rank(b.rankId, b.name, b.cover, b.update))
                    },
                    onPlay = { block, i -> playback.playAll(block.songs, i, "rank:${block.board.rankId}") },
                )
            }
        }
        if (data.playlists.isNotEmpty()) {
            item {
                WinterPlaylistsSection(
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
private fun WinterHomeHeader(onOpenSearch: () -> Unit, onMic: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(4.dp, CircleShape, clip = false, ambientColor = Color(0x401C4A7D), spotColor = Color(0x301C4A7D))
                .background(Color.White, CircleShape)
                .border(1.5.dp, Color.White, CircleShape)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_full),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Frostune",
                style = TextStyle(fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = WinterTheme.Ink),
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                WinterMark(size = 11.dp, color = WinterTheme.IceDeep, strokeWidth = 1.1.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "冬日 · 雪落时也要好好听歌",
                    style = TextStyle(fontSize = 10.5.sp, color = WinterTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        WinterCircleButton(Icons.Rounded.Search, "搜索", onOpenSearch, size = 38.dp)
        Spacer(Modifier.width(8.dp))
        WinterCircleButton(Icons.Rounded.Mic, "听歌识曲", onMic, size = 38.dp)
    }
}

@Composable
private fun WinterDailyCard(
    daily: List<Song>,
    greeting: String,
    currentInDaily: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onOpenDaily: () -> Unit,
    onPlay: () -> Unit,
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(254.dp)
            .shadow(10.dp, shape, clip = false, ambientColor = Color(0x331C4A7D), spotColor = Color(0x221C4A7D))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFFD3E8FF), Color(0xFFF0F8FF), Color(0xFFDDEEFF))))
            .border(1.dp, Color.White.copy(alpha = 0.95f), shape)
            .clickable(onClick = onOpenDaily),
    ) {
        // 雪景底纹：冰月 / 雪丘 / 冰晶
        WinterScene(
            modifier = Modifier.matchParentSize(),
            showHills = true,
            starCount = 8,
        )
        // 右侧雪地少女插画（半透明融进雪景）
        Image(
            painter = painterResource(R.drawable.anime_blue_snow),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.52f),
        )
        // 左下白雾蒙层，保证文字可读
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFFF4FAFF).copy(alpha = 0.94f),
                        0.50f to Color(0xFFF4FAFF).copy(alpha = 0.78f),
                        0.72f to Color(0xFFF4FAFF).copy(alpha = 0.10f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.60f)
                .padding(start = 20.dp, top = 16.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WinterMark(size = 12.dp, color = WinterTheme.IceDeep, strokeWidth = 1.2.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "TODAY'S MIX",
                    style = TextStyle(
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = WinterTheme.IceDeep,
                    ),
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "今天也来听点什么？",
                style = TextStyle(
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = WinterTheme.Ink,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = greeting,
                style = TextStyle(fontSize = 11.sp, color = WinterTheme.InkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = if (daily.isEmpty()) "每日推荐正在准备中" else "每日推荐 · ${daily.size} 首",
                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = WinterTheme.IceDeep),
                maxLines = 1,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.92f))
                    .border(1.dp, Color.White, RoundedCornerShape(20.dp))
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    isBuffering -> CircularProgressIndicator(
                        color = WinterTheme.IceDeep,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                    currentInDaily && isPlaying -> Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = WinterTheme.IceDeep,
                        modifier = Modifier.size(16.dp),
                    )
                    else -> PlayTriangle(color = WinterTheme.IceDeep, size = 12.dp)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (currentInDaily && isPlaying) "暂停" else "开始播放",
                    style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = WinterTheme.IceDeep),
                )
            }
        }
    }
}

@Composable
private fun WinterFmBanner(onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
            .shadow(8.dp, shape, clip = false, ambientColor = Color(0x331C4A7D), spotColor = Color(0x221C4A7D))
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(Color(0xFFD6E9FF), Color(0xFFF2F9FF), Color(0xFFDCEEFF))),
            )
            .border(1.dp, Color.White.copy(alpha = 0.95f), shape)
            .clickable(onClick = onClick),
    ) {
        WinterScene(
            modifier = Modifier.fillMaxSize(),
            showHills = true,
            starCount = 5,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFFF4FAFF).copy(alpha = 0.95f),
                        0.52f to Color(0xFFF4FAFF).copy(alpha = 0.80f),
                        0.80f to Color(0xFFF4FAFF).copy(alpha = 0.15f),
                        1f to Color.Transparent,
                    ),
                ),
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
                    .shadow(3.dp, CircleShape, clip = false, ambientColor = Color(0x441C4A7D), spotColor = Color(0x221C4A7D))
                    .background(Color.White, CircleShape)
                    .border(1.dp, Color(0xFFD5E9FF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = WinterTheme.IceDeep,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WinterMark(size = 10.dp, color = WinterTheme.IceDeep, strokeWidth = 1.1.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "WINTER RADIO",
                        style = TextStyle(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = WinterTheme.IceDeep,
                        ),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "私人 FM",
                    style = TextStyle(
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = WinterTheme.Ink,
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "无限电台 · 按你的口味一直播",
                    style = TextStyle(fontSize = 10.sp, color = WinterTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WinterChartsSection(
    charts: List<ChartBlock>,
    currentId: String?,
    onOpenBoard: (RankBoard) -> Unit,
    onPlay: (ChartBlock, Int) -> Unit,
) {
    Column {
        WinterSectionTitle(title = "榜单速览", eyebrow = "CHARTS · 今日热播")
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(end = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(charts, key = { it.board.rankId }) { block ->
                WinterChartCard(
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
private fun WinterSectionTitle(title: String, eyebrow: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = eyebrow,
            style = TextStyle(
                fontSize = 9.sp,
                lineHeight = 11.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
                color = WinterTheme.IceDeep,
            ),
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = WinterTheme.Ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WinterChartCard(
    block: ChartBlock,
    currentId: String?,
    onOpenBoard: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .width(256.dp)
            .shadow(6.dp, shape, clip = false, ambientColor = Color(0x291C4A7D), spotColor = Color(0x221C4A7D))
            .clip(shape)
            .background(Color.White.copy(alpha = 0.84f))
            .border(1.dp, Color.White.copy(alpha = 0.95f), shape)
            .snowCap(shape, seed = 31, intensity = 0.7f)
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
                    style = TextStyle(fontSize = 16.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = WinterTheme.Ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (block.board.update.isNotBlank()) {
                    Text(
                        text = block.board.update,
                        style = TextStyle(fontSize = 9.5.sp, color = WinterTheme.InkSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "打开榜单",
                tint = WinterTheme.IceDeep,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        if (block.songs.isEmpty()) {
            Text(
                text = "暂时取不到榜单歌曲",
                style = TextStyle(fontSize = 10.sp, color = WinterTheme.InkSecondary),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                block.songs.take(3).forEachIndexed { i, song ->
                    WinterChartSongRow(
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
private fun WinterChartSongRow(
    song: Song,
    index: Int,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) Color(0xFFD6E9FF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (index == 1) Color(0xFFD6E9FF) else Color(0xFFEAF5FF)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = WinterTheme.IceDeep),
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
                style = TextStyle(fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = WinterTheme.Ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.singer.ifBlank { "未知歌手" },
                style = TextStyle(fontSize = 9.5.sp, color = WinterTheme.InkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Waveform(color = WinterTheme.IceDeep, playing = true, barCount = 3, height = 12.dp)
        } else {
            PlayTriangle(color = WinterTheme.IceDeep, size = 10.dp)
        }
    }
}

@Composable
private fun WinterPlaylistsSection(playlists: List<Playlist>, onOpen: (Playlist) -> Unit) {
    Column {
        WinterSectionTitle(title = "雪国歌单", eyebrow = "PLAYLISTS · 为你挑选")
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(end = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(playlists, key = { it.id }) { p ->
                WinterPlaylistCard(playlist = p, onClick = { onOpen(p) })
            }
        }
    }
}

@Composable
private fun WinterPlaylistCard(playlist: Playlist, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .width(146.dp)
            .shadow(6.dp, shape, clip = false, ambientColor = Color(0x291C4A7D), spotColor = Color(0x221C4A7D))
            .clip(shape)
            .background(Color.White.copy(alpha = 0.86f))
            .border(1.dp, Color.White.copy(alpha = 0.95f), shape)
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
                    .background(Color.White.copy(alpha = 0.90f))
                    .border(1.dp, Color(0xFFD5E9FF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                WinterMark(size = 11.dp, color = WinterTheme.IceDeep, strokeWidth = 1.1.dp)
            }
            if (playlist.playCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.9f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = Format.count(playlist.playCount),
                        style = TextStyle(
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WinterTheme.IceDeep,
                        ),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .background(WinterTheme.IceDeep, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PlayTriangle(color = Color.White, size = 10.dp)
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = playlist.name,
            style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = WinterTheme.Ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = playlist.creator.ifBlank { "酷狗歌单" },
            style = TextStyle(fontSize = 9.5.sp, color = WinterTheme.InkSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
