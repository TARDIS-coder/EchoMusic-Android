package com.echomusic.android.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.core.Share
import com.echomusic.android.core.ShareText
import com.echomusic.android.data.AlbumInfo
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.components.focusRing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.GlassSegmentedTabs
import com.echomusic.android.ui.theme.LocalAnime

/** 歌手页：档案头部 + 热门歌曲 / 专辑 / 简介。 */
@Composable
fun ArtistScreen(
    artist: ArtistInfo,
    playback: PlaybackController,
    onBack: () -> Unit,
    onOpenAlbum: (AlbumInfo) -> Unit,
) {
    val context = LocalContext.current
    val repo = (context.applicationContext as EchoApp).container.repo
    val scope = rememberCoroutineScope()
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var info by remember { mutableStateOf(artist) }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var loadingSongs by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var songsError by remember { mutableStateOf<String?>(null) }
    var albums by remember { mutableStateOf<List<AlbumInfo>>(emptyList()) }
    var albumsLoaded by remember { mutableStateOf(false) }
    var albumsLoading by remember { mutableStateOf(false) }
    var albumsError by remember { mutableStateOf<String?>(null) }
    var albumsAttempt by remember { mutableIntStateOf(0) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(artist.authorId, attempt) {
        loadingSongs = true
        songsError = null
        try {
            info = repo.artistInfo(artist.authorId) ?: artist
        } catch (e: Exception) {
            // 详情失败时沿用列表页带过来的基础信息
        }
        try {
            val first = repo.artistSongs(artist.authorId, 1)
            songs = first.songs
            total = maxOf(first.total, first.songs.size)
            page = 1
        } catch (e: Exception) {
            songsError = Format.friendlyMessage(e)
        }
        loadingSongs = false
    }

    LaunchedEffect(tab, albumsAttempt) {
        if (tab == 1 && !albumsLoaded && !albumsLoading) {
            albumsLoading = true
            albumsError = null
            try {
                albums = repo.artistAlbums(artist.authorId, 1)
                albumsLoaded = true
            } catch (e: Exception) {
                albumsError = Format.friendlyMessage(e)
            }
            albumsLoading = false
        }
    }

    val listState = rememberLazyListState()
    val anime = LocalAnime.current
    val loadMore: () -> Unit = {
        if (!loadingMore && songs.size < total) {
            loadingMore = true
            scope.launch {
                try {
                    val next = repo.artistSongs(artist.authorId, page + 1)
                    val seen = songs.map { it.id }.toHashSet()
                    songs = songs + next.songs.filter { seen.add(it.id) }
                    if (next.songs.isEmpty()) total = songs.size else {
                        page += 1
                        total = maxOf(next.total, songs.size)
                    }
                } catch (e: Exception) {
                    // 忽略，允许手动重试
                }
                loadingMore = false
            }
        }
    }

    LaunchedEffect(listState, songs.size, total, tab) {
        if (tab != 0) return@LaunchedEffect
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

    GlassPage(
        title = info.name,
        onBack = onBack,
        animeHero = R.drawable.anime_silver_maid,
        trailing = {
            IconButton(
                onClick = { Share.shareText(context, ShareText.artist(info)) },
                modifier = Modifier.focusRing(CircleShape, 1.5.dp),
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "分享歌手",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = LocalPageTopInset.current + 4.dp,
                    bottom = 28.dp,
                ),
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoverImage(
                                url = info.avatarUrl,
                                modifier = Modifier.size(84.dp),
                                shape = CircleShape,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                val meta = listOf(
                                    if (info.songCount > 0) "${info.songCount} 首歌曲" else "",
                                    if (info.albumCount > 0) "${info.albumCount} 张专辑" else "",
                                    if (info.fansCount > 0) "${Format.count(info.fansCount)} 粉丝" else "",
                                ).filter { it.isNotBlank() }.joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                            GlassButton(
                            onClick = {
                                if (songs.isNotEmpty()) playback.playAll(songs, 0, "artist:${artist.authorId}")
                            },
                            enabled = songs.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("播放热门歌曲")
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }

                item {
                    GlassSegmentedTabs(
                        labels = listOf("热门歌曲", "专辑", "简介"),
                        selected = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (anime) {
                    item(key = "artist-anime-quote") {
                        AnimeQuoteCard(
                            art = R.drawable.anime_silver_maid,
                            quote = "喜欢的声音，会陪着我们走过很长很长的路。",
                            speaker = "白猫日和 · 歌手档案",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }

                when (tab) {
                    0 -> {
                        when {
                            loadingSongs -> item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(160.dp),
                                    contentAlignment = Alignment.Center,
                                ) { LoadingBox("正在加载歌手歌曲…") }
                            }
                            songsError != null -> item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(180.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TextButton(onClick = { attempt++ }) { Text("加载失败：$songsError（点击重试）") }
                                }
                            }
                            songs.isEmpty() -> item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(160.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "这位歌手暂时没有可播放的歌曲",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            else -> {
                                itemsIndexed(songs, key = { i, s -> "$i-${s.id}" }) { i, song ->
                                    SongRow(
                                        song = song,
                                        index = i + 1,
                                        isPlaying = playerState.current?.id == song.id,
                                        isFavorite = favorites.any { it.id == song.id },
                                        onClick = { playback.playAll(songs, i, "artist:${artist.authorId}") },
                                        onFavorite = { playback.toggleFavorite(song) },
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                }
                                if (songs.size < total) {
                                    item {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(16.dp),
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
                    1 -> {
                        when {
                            albumsLoading -> item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(160.dp),
                                    contentAlignment = Alignment.Center,
                                ) { LoadingBox("正在加载专辑…") }
                            }
                            albumsError != null -> item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(180.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TextButton(onClick = { albumsError = null; albumsAttempt++ }) {
                                        Text("专辑加载失败，点击重试")
                                    }
                                }
                            }
                            albums.isEmpty() -> item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(140.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "暂无专辑",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            else -> items(albums, key = { "ab-${it.albumId}" }) { a ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .focusRing(RoundedCornerShape(14.dp))
                                        .clickable { onOpenAlbum(a) }
                                        .padding(horizontal = 4.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CoverImage(a.coverUrl, Modifier.size(56.dp), RoundedCornerShape(14.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = a.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val meta = listOf(a.publishDate.take(10), a.language)
                                            .filter { it.isNotBlank() }.joinToString(" · ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> item {
                        Text(
                            text = info.intro.ifBlank { "这位歌手还没有简介" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
}
