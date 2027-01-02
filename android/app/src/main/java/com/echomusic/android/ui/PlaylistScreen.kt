package com.echomusic.android.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.AsyncState
import com.echomusic.android.core.Format
import com.echomusic.android.core.PlaylistSongSort
import com.echomusic.android.core.Share
import com.echomusic.android.core.ShareText
import com.echomusic.android.core.applyPlaylistSongs
import com.echomusic.android.data.PlaylistInfo
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.data.TrackPage
import com.echomusic.android.data.storageKey
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.GlassSortPill
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.components.SortDialog
import com.echomusic.android.ui.components.SortOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalAnime

@Composable
fun PlaylistScreen(
    source: PlaylistSource,
    playback: PlaybackController,
    onBack: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = (context.applicationContext as EchoApp).container.repo
    var state by remember(source) { mutableStateOf<AsyncState<TrackPage>>(AsyncState.Loading) }
    var attempt by remember(source) { mutableIntStateOf(0) }
    var songs by remember(source) { mutableStateOf<List<Song>>(emptyList()) }
    var total by remember(source) { mutableIntStateOf(0) }
    var page by remember(source) { mutableIntStateOf(1) }
    var info by remember(source) { mutableStateOf<PlaylistInfo?>(null) }
    var loadingMore by remember(source) { mutableStateOf(false) }

    // 歌单内歌曲的展示顺序（2.0.3，与「我的收藏」同一套排序胶囊，持久化在 Session：pl_song_sort / pl_song_desc）
    val g = LocalGlassColors.current
    val songSort by Session.plSongSortFlow.collectAsStateWithLifecycle()
    val songDesc by Session.plSongDescFlow.collectAsStateWithLifecycle()
    var showSongSort by remember { mutableStateOf(false) }
    // 排序胶囊在窗口坐标里的位置：弹出菜单从这里形变展开
    var sortAnchor by remember { mutableStateOf<Rect?>(null) }
    // 菜单实际渲染期间隐藏排序胶囊：面板就是从它当前位置长出来的
    var sortMenuVisible by remember { mutableStateOf(false) }
    val shown = remember(songs, songSort, songDesc) { applyPlaylistSongs(songs, songSort, songDesc) }

    val scope = rememberCoroutineScope()
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()
    val sourceKey = remember(source) { source.storageKey() }
    val resumeTarget: Pair<Song, Long>? = remember(songs, playerState.current?.id, playerState.queueSize, source) {
        val qs = Session.queueState()
        val songId = qs?.songs?.getOrNull(qs.index)?.id
        if (qs != null && qs.sourceKey == sourceKey && qs.positionMs > 5000L && songId != null) {
            songs.firstOrNull { it.id == songId }?.let { it to qs.positionMs }
        } else {
            null
        }
    }

    LaunchedEffect(source, attempt) {
        state = AsyncState.Loading
        songs = emptyList()
        total = 0
        page = 1
        info = null
        try {
            val first = repo.page(source, 1)
            songs = first.songs
            total = maxOf(first.total, first.songs.size)
            info = first.info
            state = AsyncState.Ready(first)
        } catch (e: Exception) {
            state = AsyncState.Failed(Format.friendlyMessage(e))
        }
    }

    val listState = rememberLazyListState()
    val loadMore: () -> Unit = {
        if (!loadingMore && state is AsyncState.Ready && songs.size < total) {
            loadingMore = true
            scope.launch {
                try {
                    val next = repo.page(source, page + 1)
                    val seen = songs.map { it.id }.toHashSet()
                    songs = songs + next.songs.filter { seen.add(it.id) }
                    if (next.songs.isEmpty()) {
                        // 服务端无更多数据时停止继续翻页
                        total = songs.size
                    } else {
                        total = maxOf(next.total, songs.size)
                        page += 1
                    }
                    if (next.info != null && info == null) info = next.info
                } catch (e: Exception) {
                    // 增量加载失败不打断浏览，用户可再次触底重试
                } finally {
                    loadingMore = false
                }
            }
        }
    }

    LaunchedEffect(listState, songs.size, total, source) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collect { last ->
                val count = listState.layoutInfo.totalItemsCount
                if (count > 0 && last >= count - 4 && songs.size < total) {
                    delay(180)
                    loadMore()
                }
            }
    }
    val anime = LocalAnime.current

    GlassPage(
        title = source.title,
        onBack = onBack,
        backIcon = Icons.Rounded.ChevronLeft,
        animeHero = R.drawable.anime_purple_neko,
        trailing = {
            IconButton(
                onClick = {
                    val creator = when (source) {
                        is PlaylistSource.Collection -> source.creator.ifEmpty { info?.creator.orEmpty() }
                        is PlaylistSource.UserList -> info?.creator.orEmpty()
                        is PlaylistSource.Local -> source.creator
                        else -> ""
                    }
                    Share.shareText(context, ShareText.playlist(source.title, creator, maxOf(total, songs.size)))
                },
                modifier = Modifier.focusRing(CircleShape, 1.5.dp),
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "分享歌单",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
            when (val s = state) {
                AsyncState.Loading -> LoadingBox("正在加载歌曲…")
                is AsyncState.Failed -> ErrorBox(s.message) { attempt++ }
                is AsyncState.Ready -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = LocalPageTopInset.current + 4.dp,
                            bottom = 28.dp,
                        ),
                    ) {
                        item {
                            PlaylistHeader(
                                source = source,
                                info = info,
                                songCount = maxOf(total, songs.size),
                                resumeTarget = resumeTarget,
                                onPlayAll = { if (shown.isNotEmpty()) playback.playAll(shown, 0, sourceKey) },
                                onResume = {
                                    val target = resumeTarget
                                    if (target != null) {
                                        val idx = shown.indexOfFirst { it.id == target.first.id }
                                        if (idx >= 0) {
                                            playback.playAll(shown, idx, sourceKey)
                                            playback.seekTo(target.second)
                                        }
                                    }
                                },
                            )
                        }
                        if (anime) {
                            item(key = "playlist-anime-quote") {
                                AnimeQuoteCard(
                                    art = R.drawable.anime_purple_neko,
                                    quote = "把这张歌单当作今天的心情 BGM 吧。",
                                    speaker = "白猫日和 · 歌单",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }
                        if (songs.isNotEmpty()) {
                            item(key = "playlist-sort-row") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "已加载 ${shown.size} / 共 ${maxOf(total, songs.size)} 首",
                                        style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                                        modifier = Modifier.weight(1f),
                                    )
                                    GlassSortPill(
                                        label = songSort.label,
                                        descending = songDesc,
                                        onClick = { showSongSort = true },
                                        onBounds = { sortAnchor = it },
                                        visible = !sortMenuVisible,
                                    )
                                }
                            }
                        }
                        itemsIndexed(shown, key = { i, song -> "$i-${song.id}" }) { i, song ->
                            SongRow(
                                song = song,
                                index = i + 1,
                                isPlaying = playerState.current?.id == song.id,
                                isFavorite = favorites.any { it.id == song.id },
                                showCover = true,
                                onClick = { playback.playAll(shown, i, sourceKey) },
                                onFavorite = { playback.toggleFavorite(song) },
                                onRemove = if (source is PlaylistSource.UserList &&
                                    Session.token.isNotEmpty() && song.fileId > 0
                                ) {
                                    {
                                        scope.launch {
                                            runCatching { repo.removeFromPlaylist(source.listId, song.fileId) }
                                                .onSuccess {
                                                    songs = songs.filterNot { it.id == song.id }
                                                    total = (total - 1).coerceAtLeast(0)
                                                    playback.notify("已从歌单移除《${song.name}》")
                                                }
                                                .onFailure { playback.notify(Format.friendlyMessage(it)) }
                                        }
                                    }
                                } else {
                                    null
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                        if (songs.size < total) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (loadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        TextButton(onClick = loadMore) {
                                            Text("加载更多（${songs.size}/$total）")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
    }

    SortDialog(
        options = PlaylistSongSort.entries.map { SortOption(it.label, it.desc) },
        selected = songSort.ordinal,
        descending = songDesc,
        onSelect = { Session.plSongSort = PlaylistSongSort.entries[it] },
        onDescendingChange = { Session.plSongDesc = it },
        descendingHint = "在所选排序方式上反向排列（空歌手 / 空专辑仍排最后）",
        onDismiss = { showSongSort = false },
        expanded = showSongSort,
        anchor = sortAnchor,
        onMenuVisibilityChanged = { sortMenuVisible = it },
    )
}

@Composable
private fun PlaylistHeader(
    source: PlaylistSource,
    info: PlaylistInfo?,
    songCount: Int,
    resumeTarget: Pair<Song, Long>?,
    onPlayAll: () -> Unit,
    onResume: () -> Unit,
) {
    val cover = info?.cover?.takeIf { it.isNotEmpty() } ?: source.cover
    val creator = when (source) {
        is PlaylistSource.Collection -> source.creator.ifEmpty { info?.creator.orEmpty() }
        is PlaylistSource.Rank -> source.update
        is PlaylistSource.Daily -> "根据你的口味每日更新"
        is PlaylistSource.UserList -> info?.creator.orEmpty()
        is PlaylistSource.Local -> listOf(source.creator, "本地歌单").filter { it.isNotBlank() }.joinToString(" · ")
    }
    val intro = info?.intro?.takeIf { it.isNotBlank() } ?: when (source) {
        is PlaylistSource.Collection -> source.intro
        else -> ""
    }
    val playCount = info?.playCount?.takeIf { it > 0 }
        ?: (source as? PlaylistSource.Collection)?.playCount
        ?: 0L

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(
                url = cover.replace("{size}", "360"),
                modifier = Modifier.size(132.dp),
                shape = RoundedCornerShape(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                // 白猫日和的页面头图已经显示了歌单名，这里不再重复一遍。
                if (!LocalAnime.current) {
                    Text(
                        text = source.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                if (creator.isNotBlank()) {
                    Text(
                        text = creator,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = "$songCount 首歌",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (playCount > 0) {
                    Text(
                        text = "播放 ${Format.count(playCount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (intro.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = intro,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassButton(
                onClick = onPlayAll,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(50),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("播放全部")
            }
            if (resumeTarget != null) {
                Spacer(Modifier.width(10.dp))
                TextButton(
                    onClick = onResume,
                    modifier = Modifier.height(46.dp),
                ) {
                    Text("继续 ${Format.time(resumeTarget.second)}", maxLines = 1)
                }
            }
        }
    }
}
