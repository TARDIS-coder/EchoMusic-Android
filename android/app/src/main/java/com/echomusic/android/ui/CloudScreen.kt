package com.echomusic.android.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.EmptyBox
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.AnimeSongGrid
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassDialog
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.theme.LocalAnime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset

private const val CLOUD_PAGE_SIZE = 30
private const val CLOUD_SOURCE = "cloud"

/** 音乐云盘：登录后查看自己上传到酷狗云盘的音乐，可播放、删除（B6）。 */
@Composable
fun CloudScreen(playback: PlaybackController, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = (context.applicationContext as EchoApp).container.repo
    val session by Session.info.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()
    val favorites by playback.favorites.collectAsStateWithLifecycle()

    var songs by remember { mutableStateOf(listOf<Song>()) }
    var page by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<Song?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(session.loggedIn, session.userid, attempt) {
        if (!session.loggedIn || session.userid == "0") {
            songs = emptyList()
            page = 0
            hasMore = false
            error = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        songs = emptyList()
        page = 0
        hasMore = false
        runCatching { repo.cloudSongs(1) }
            .onSuccess {
                songs = it
                page = 1
                hasMore = it.size >= CLOUD_PAGE_SIZE
            }
            .onFailure { error = Format.friendlyMessage(it) }
        loading = false
    }

    val listState = rememberLazyListState()
    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        scope.launch {
            runCatching { repo.cloudSongs(page + 1) }
                .onSuccess { list ->
                    val seen = songs.map { it.id }.toHashSet()
                    songs = songs + list.filter { seen.add(it.id) }
                    page += 1
                    hasMore = list.size >= CLOUD_PAGE_SIZE
                }
            loadingMore = false
        }
    }

    LaunchedEffect(listState, hasMore, loadingMore, loading, songs.size) {
        if (!hasMore || loading) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collect { last ->
                if (last >= songs.size - 3) loadMore()
            }
    }

    GlassPage(
        title = "音乐云盘",
        subtitle = if (songs.isEmpty()) "我上传到酷狗云盘的音乐" else "${songs.size} 首",
        onBack = onBack,
    ) {
            if (LocalAnime.current) {
                AnimeQuoteCard(
                    art = R.drawable.anime_blue_neko,
                    quote = "把喜欢的歌都收进云端，换一台设备也能遇见。",
                    speaker = "白猫日和 · 音乐云盘",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            when {
                !session.loggedIn -> EmptyBox("登录酷狗账号后可查看音乐云盘\n（「我的」页面 → 扫码登录）", modifier = Modifier.fillMaxSize())
                loading -> LoadingBox("正在读取云盘…", modifier = Modifier.fillMaxSize())
                error != null && songs.isEmpty() -> ErrorBox(error.orEmpty(), modifier = Modifier.fillMaxSize()) { attempt++ }
                songs.isEmpty() -> EmptyBox(
                    "云盘里还没有音乐\n当前版本只支持查看/播放/删除，上传请在酷狗概念版 App 里完成",
                    modifier = Modifier.fillMaxSize(),
                )
                else -> if (LocalAnime.current) {
                    AnimeSongGrid(
                        songs = songs,
                        currentId = playerState.current?.id,
                        favorites = favorites,
                        modifier = Modifier.weight(1f),
                        onClick = { i -> playback.playAll(songs, i, CLOUD_SOURCE) },
                        onFavorite = { playback.toggleFavorite(it) },
                        onRemove = { pendingDelete = it },
                        footer = {
                            if (hasMore) {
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
                                        TextButton(onClick = { loadMore() }) { Text("加载更多") }
                                    }
                                }
                            }
                        },
                    )
                } else LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = LocalPageTopInset.current + 4.dp,
                        bottom = 28.dp,
                    ),
                ) {
                    itemsIndexed(songs, key = { i, s -> "$i-${s.id}" }) { i, song ->
                        SongRow(
                            song = song,
                            index = i + 1,
                            isPlaying = playerState.current?.id == song.id,
                            isFavorite = favorites.any { it.id == song.id },
                            onClick = { playback.playAll(songs, i, CLOUD_SOURCE) },
                            onFavorite = { playback.toggleFavorite(song) },
                            onRemove = { pendingDelete = song },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    if (hasMore) {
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
                                    TextButton(onClick = { loadMore() }) { Text("加载更多") }
                                }
                            }
                        }
                    }
                }
            }
    }

    pendingDelete?.let { song ->
        GlassDialog(
            onDismissRequest = { if (!busy) pendingDelete = null },
            title = { Text("删除云盘文件") },
            text = { Text("确定从云盘删除《${song.name}》吗？删除后无法恢复。") },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching { repo.cloudDelete(song) }
                                .onSuccess {
                                    songs = songs.filterNot { it.id == song.id }
                                    playback.notify("已删除《${song.name}》")
                                    pendingDelete = null
                                }
                                .onFailure { playback.notify(Format.friendlyMessage(it)) }
                            busy = false
                        }
                    },
                ) { Text(if (busy) "删除中…" else "删除") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { pendingDelete = null }) { Text("取消") }
            },
        )
    }
}
