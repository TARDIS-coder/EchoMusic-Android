package com.echomusic.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.core.Format
import com.echomusic.android.R
import com.echomusic.android.data.AlbumInfo
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.SearchType
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeChapterTitle
import com.echomusic.android.ui.components.AnimeSongGrid
import com.echomusic.android.ui.components.EmptyBox
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassSceneScaffold
import com.echomusic.android.ui.components.LocalBottomContentInset
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.PillText
import com.echomusic.android.ui.components.SectionHeader
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.WinterTheme
import kotlinx.coroutines.launch
import com.echomusic.android.ui.components.GlassSegmentedTabs
import com.echomusic.android.ui.components.WinterMark

@Composable
fun SearchScreen(
    playback: PlaybackController,
    repo: MusicRepository,
    onOpenArtist: (ArtistInfo) -> Unit = {},
    onOpenAlbum: (AlbumInfo) -> Unit = {},
    onOpenPlaylist: (PlaylistSource) -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(SearchType.SONG) }
    var attempt by remember { mutableIntStateOf(0) }
    var hot by remember { mutableStateOf<List<String>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var history by remember { mutableStateOf(Session.searchHistory()) }

    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var artists by remember { mutableStateOf<List<ArtistInfo>>(emptyList()) }
    var albums by remember { mutableStateOf<List<AlbumInfo>>(emptyList()) }
    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        hot = runCatching { repo.hotKeywords() }.getOrDefault(emptyList())
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        if (query == submitted) return@LaunchedEffect
        kotlinx.coroutines.delay(280)
        suggestions = runCatching { repo.suggest(query) }.getOrDefault(emptyList())
    }

    LaunchedEffect(submitted, type, attempt) {
        if (submitted.isBlank()) {
            songs = emptyList()
            artists = emptyList()
            albums = emptyList()
            playlists = emptyList()
            error = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        page = 1
        hasMore = false
        songs = emptyList()
        artists = emptyList()
        albums = emptyList()
        playlists = emptyList()
        try {
            when (type) {
                SearchType.SONG -> {
                    val list = repo.searchSongs(submitted, 1)
                    songs = list
                    hasMore = list.size >= PAGE_SIZE
                }
                SearchType.ARTIST -> artists = repo.searchArtists(submitted, 1)
                SearchType.ALBUM -> albums = repo.searchAlbums(submitted, 1)
                SearchType.PLAYLIST -> playlists = repo.searchPlaylists(submitted, 1)
            }
        } catch (e: Exception) {
            error = Format.friendlyMessage(e)
        }
        loading = false
    }

    val loadMore: () -> Unit = {
        if (!loadingMore && hasMore && submitted.isNotBlank()) {
            loadingMore = true
            scope.launch {
                try {
                    val list = repo.searchSongs(submitted, page + 1)
                    if (list.isEmpty()) {
                        hasMore = false
                    } else {
                        songs = (songs + list).distinctBy { it.id }
                        page += 1
                        hasMore = list.size >= PAGE_SIZE
                    }
                } catch (e: Exception) {
                    // 增量加载失败不打断浏览
                }
                loadingMore = false
            }
        }
    }

    fun submit(keyword: String) {
        val k = keyword.trim()
        if (k.isEmpty()) return
        query = k
        submitted = k
        suggestions = emptyList()
        Session.addSearchHistory(k)
        history = Session.searchHistory()
        focusManager.clearFocus()
        keyboard?.hide()
    }

    // 标题 / 搜索框 / 类型分段悬浮在结果列表上方；结果列表从玻璃下面滚过并被实时采样
    GlassSceneScaffold(
        overlay = {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (LocalAnime.current) {
                    AnimeChapterTitle(
                        title = "搜索",
                        eyebrow = "SEARCH & DISCOVER",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else if (LocalWinter.current) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WinterMark(size = 24.dp, color = WinterTheme.IceDeep, strokeWidth = 1.9.dp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "WINTER EDITION",
                                style = TextStyle(
                                    fontSize = 9.sp,
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WinterTheme.IceDeep,
                                ),
                            )
                            Text(
                                text = "搜索",
                                style = MaterialTheme.typography.headlineMedium,
                                color = WinterTheme.Ink,
                            )
                        }
                    }
                } else {
                    Text("搜索", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBackground(RoundedCornerShape(50), light = true, elevation = 8.dp)
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    BasicTextField(
                        value = query,
                        onValueChange = { v ->
                            query = v
                            if (v != submitted) submitted = ""
                        },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        "搜索音乐、歌手、专辑、歌单",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                query = ""
                                submitted = ""
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "清空",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (query.isNotBlank()) {
                        TextButton(onClick = { submit(query) }) { Text("搜索") }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (submitted.isNotBlank()) {
                    // 搜索类型切换
                    GlassSegmentedTabs(
                        labels = SearchType.entries.map { it.label },
                        selected = SearchType.entries.indexOf(type),
                        onSelect = { type = SearchType.entries[it] },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        content = {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                if (submitted.isBlank()) {
                    SearchDiscover(
                        query = query,
                        history = history,
                        hot = hot,
                        suggestions = suggestions,
                        onPick = { submit(it) },
                        onClearHistory = {
                            Session.clearSearchHistory()
                            history = emptyList()
                        },
                    )
                } else {
                    when {
                        loading -> LoadingBox("正在搜索…")
                        error != null -> ErrorBox(error.orEmpty()) { attempt++ }
                        else -> when (type) {
                            SearchType.SONG -> SongsResult(
                                songs = songs,
                                playback = playback,
                                favorites = favorites,
                                currentId = playerState.current?.id,
                                hasMore = hasMore,
                                loadingMore = loadingMore,
                                onLoadMore = loadMore,
                            )
                            SearchType.ARTIST -> ArtistResults(artists, onOpenArtist)
                            SearchType.ALBUM -> AlbumResults(albums, onOpenAlbum)
                            SearchType.PLAYLIST -> PlaylistResults(playlists, onOpenPlaylist)
                        }
                    }
                }
            }
        },
    )
}

private const val PAGE_SIZE = 30

@Composable
private fun SongsResult(
    songs: List<Song>,
    playback: PlaybackController,
    favorites: List<Song>,
    currentId: String?,
    hasMore: Boolean,
    loadingMore: Boolean,
    onLoadMore: () -> Unit,
) {
    if (songs.isEmpty()) {
        EmptyBox("没有找到相关歌曲，换个关键词或切换到其他类型试试")
        return
    }
    if (LocalAnime.current) {
        AnimeSongGrid(
            songs = songs,
            currentId = currentId,
            favorites = favorites,
            contentPadding = PaddingValues(
                top = LocalPageTopInset.current,
                bottom = 24.dp + LocalBottomContentInset.current,
            ),
            header = {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "找到 ${songs.size} 首相关歌曲",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { playback.playAll(songs, 0) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("播放全部")
                    }
                }
            },
            footer = {
                if (hasMore) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (loadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            TextButton(onClick = onLoadMore) { Text("加载更多歌曲") }
                        }
                    }
                }
            },
            onClick = { i -> playback.playAll(songs, i) },
            onFavorite = { playback.toggleFavorite(it) },
        )
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalPageTopInset.current, bottom = 24.dp + LocalBottomContentInset.current)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "找到 ${songs.size} 首相关歌曲",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { playback.playAll(songs, 0) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("播放全部")
                }
            }
        }
        itemsIndexed(songs, key = { index, song -> "$index-${song.id}" }) { i, song ->
            SongRow(
                song = song,
                index = i + 1,
                isPlaying = currentId == song.id,
                isFavorite = favorites.any { it.id == song.id },
                showCover = true,
                onClick = { playback.playAll(songs, i) },
                onFavorite = { playback.toggleFavorite(song) },
            )
        }
        if (hasMore) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (loadingMore) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        TextButton(onClick = onLoadMore) { Text("加载更多歌曲") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistResults(artists: List<ArtistInfo>, onOpenArtist: (ArtistInfo) -> Unit) {
    if (artists.isEmpty()) {
        EmptyBox("没有找到相关歌手")
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalPageTopInset.current, bottom = 24.dp + LocalBottomContentInset.current)) {
        items(artists, key = { "artist-${it.authorId}" }) { a ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .focusRing(RoundedCornerShape(14.dp))
                    .clickable { onOpenArtist(a) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(a.avatarUrl, Modifier.size(54.dp), CircleShape)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = a.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOf(
                        if (a.songCount > 0) "${a.songCount} 首歌曲" else "",
                        if (a.albumCount > 0) "${a.albumCount} 张专辑" else "",
                        if (a.fansCount > 0) "${Format.count(a.fansCount)} 粉丝" else "",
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
        }
    }
}

@Composable
private fun AlbumResults(albums: List<AlbumInfo>, onOpenAlbum: (AlbumInfo) -> Unit) {
    if (albums.isEmpty()) {
        EmptyBox("没有找到相关专辑")
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalPageTopInset.current, bottom = 24.dp + LocalBottomContentInset.current)) {
        items(albums, key = { "album-${it.albumId}" }) { a ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .focusRing(RoundedCornerShape(14.dp))
                    .clickable { onOpenAlbum(a) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(a.coverUrl, Modifier.size(54.dp), RoundedCornerShape(14.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = a.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOf(
                        a.singer,
                        a.publishDate.take(10),
                        if (a.songCount > 0) "${a.songCount} 首" else "",
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistResults(playlists: List<Playlist>, onOpenPlaylist: (PlaylistSource) -> Unit) {
    if (playlists.isEmpty()) {
        EmptyBox("没有找到相关歌单")
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalPageTopInset.current, bottom = 24.dp + LocalBottomContentInset.current)) {
        items(playlists, key = { "pl-${it.id}" }) { p ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .focusRing(RoundedCornerShape(14.dp))
                    .clickable {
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
                    }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(p.coverUrl, Modifier.size(54.dp), RoundedCornerShape(14.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOf(
                        p.creator,
                        if (p.songCount > 0) "${p.songCount} 首" else "",
                        if (p.playCount > 0) "播放 ${Format.count(p.playCount)}" else "",
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchDiscover(
    query: String,
    history: List<String>,
    hot: List<String>,
    suggestions: List<String>,
    onPick: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val anime = LocalAnime.current
    if (query.isNotBlank() && suggestions.isNotEmpty()) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalPageTopInset.current, bottom = 24.dp + LocalBottomContentInset.current)) {
            items(suggestions) { s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(s) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(s, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = LocalPageTopInset.current, bottom = 24.dp + LocalBottomContentInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (anime) {
            item(key = "anime-search-hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(AnimeTheme.BluePale, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                            ),
                        ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(start = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "今天想听什么？",
                                style = androidx.compose.ui.text.TextStyle(
                                    fontSize = 19.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = AnimeTheme.Ink,
                                ),
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "白猫日和 · 音乐、歌手、专辑都可以搜",
                                style = androidx.compose.ui.text.TextStyle(
                                    fontSize = 11.sp,
                                    color = AnimeTheme.InkSecondary,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Image(
                            painter = painterResource(R.drawable.anime_white_crystal),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(112.dp)
                                .fillMaxHeight()
                                .padding(end = 4.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        )
                    }
                }
            }
        }
        if (history.isNotEmpty()) {
            item {
                Column {
                    SectionHeader("搜索历史", action = "清空", onAction = onClearHistory)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        history.forEach { h ->
                            PillText(h, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onPick(h) })
                        }
                    }
                }
            }
        }
        if (hot.isNotEmpty()) {
            item { SectionHeader("酷狗热搜") }
            itemsIndexed(hot) { i, kw ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(kw) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = (i + 1).toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (i < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(28.dp),
                    )
                    Text(kw, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (history.isEmpty() && hot.isEmpty()) {
            item { EmptyBox("输入歌名、歌手或专辑开始搜索", modifier = Modifier.height(240.dp)) }
        }
    }
}
