package com.echomusic.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.core.FavoriteSort
import com.echomusic.android.core.applyFavorites
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.GlassSegmentedTabs
import com.echomusic.android.ui.components.PlayTriangle
import com.echomusic.android.ui.components.Waveform
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground

/** 「收藏」页内的两个分段：我的收藏 / 我的歌单（歌单从「我的」页搬来）。 */
private enum class LibraryTab(val label: String) {
    Favorites("我的收藏"),
    Playlists("我的歌单"),
}

private const val FAVORITES_SOURCE = "favorites"

/**
 * 「收藏」页（底部导航「收藏」）：分段切换「我的收藏」与「我的歌单」。
 * 我的收藏仍是本地收藏列表；我的歌单沿用 1.10.0「我的」页里的本地歌单 + 酷狗歌单（见 [MyPlaylistsPane]）。
 */
@Composable
fun FavoritesScreen(
    playback: PlaybackController,
    repo: MusicRepository,
    onOpenPlaylist: (PlaylistSource) -> Unit,
    onOpenImport: () -> Unit,
    onOpenPlayer: () -> Unit = {},
) {
    val g = LocalGlassColors.current
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(LibraryTab.Favorites) }
    // 搜索词是页面局部状态（不持久化）；排序方式持久化在 Session（fav_sort / fav_desc）
    var query by remember { mutableStateOf("") }
    val sort by Session.favSortFlow.collectAsStateWithLifecycle()
    val desc by Session.favDescFlow.collectAsStateWithLifecycle()
    var showSort by remember { mutableStateOf(false) }
    val visible = remember(favorites, query, sort, desc) { applyFavorites(favorites, query, sort, desc) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "收藏",
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = g.ink),
                )
                Text(
                    text = when (tab) {
                        LibraryTab.Favorites -> if (query.isNotBlank()) {
                            "匹配 ${visible.size} / 共 ${favorites.size} 首"
                        } else {
                            "${favorites.size} 首歌曲 · 本地收藏"
                        }
                        LibraryTab.Playlists -> "本地歌单与酷狗歌单"
                    },
                    style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                )
            }
            if (tab == LibraryTab.Favorites && visible.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .glassBackground(RoundedCornerShape(10.dp), elevation = 8.dp)
                        .focusRing(RoundedCornerShape(10.dp))
                        .clickable {
                            // 播放全都用「当前显示出来」的列表（过滤 + 排序后）
                            playback.playAll(visible, 0, FAVORITES_SOURCE)
                            onOpenPlayer()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayTriangle(color = g.ink, size = 10.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "播放全部",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = g.ink),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassSegmentedTabs(
            labels = LibraryTab.entries.map { it.label },
            selected = tab.ordinal,
            onSelect = { tab = LibraryTab.entries[it] },
            elevation = 6.dp,
        )
        Spacer(Modifier.height(10.dp))

        when (tab) {
            LibraryTab.Favorites -> FavoritesList(
                playback = playback,
                favorites = visible,
                total = favorites.size,
                query = query,
                onQueryChange = { query = it },
                sort = sort,
                descending = desc,
                onOpenSort = { showSort = true },
            )
            LibraryTab.Playlists -> MyPlaylistsPane(
                playback = playback,
                repo = repo,
                onOpenPlaylist = onOpenPlaylist,
                onOpenImport = onOpenImport,
            )
        }
    }

    if (showSort) {
        FavoriteSortDialog(
            sort = sort,
            descending = desc,
            onSelectSort = { Session.favSort = it },
            onToggleDescending = { Session.favDesc = it },
            onDismiss = { showSort = false },
        )
    }
}

@Composable
private fun FavoritesList(
    playback: PlaybackController,
    favorites: List<Song>,
    total: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    sort: FavoriteSort,
    descending: Boolean,
    onOpenSort: () -> Unit,
) {
    val g = LocalGlassColors.current
    val playerState by playback.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        if (total > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FavoriteSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                FavoriteSortPill(sort = sort, descending = descending, onClick = onOpenSort)
            }
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                total == 0 -> item(key = "fav-empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "还没有收藏歌曲，在播放页点 ♥ 收藏吧",
                            style = TextStyle(fontSize = 12.sp, color = g.inkSecondary),
                        )
                    }
                }
                favorites.isEmpty() -> item(key = "fav-no-match") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "没有找到相关歌曲",
                            style = TextStyle(fontSize = 12.sp, color = g.inkSecondary),
                        )
                    }
                }
                else -> itemsIndexed(favorites, key = { _, s -> "fav-${s.id}" }) { i, song ->
                    FavoriteRow(
                        index = i,
                        song = song,
                        isCurrent = playerState.current?.id == song.id,
                        isPlaying = playerState.isPlaying,
                        onClick = { playback.playAll(favorites, i, FAVORITES_SOURCE) },
                        onUnfavorite = { playback.toggleFavorite(song) },
                    )
                }
            }
        }
    }
}

/** 玻璃胶囊搜索框：实时过滤歌名 / 歌手 / 专辑，右侧带清除按钮。 */
@Composable
private fun FavoriteSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val g = LocalGlassColors.current
    Row(
        modifier = modifier
            .height(40.dp)
            .glassBackground(RoundedCornerShape(50), strong = true, elevation = 8.dp)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = g.inkSecondary,
            modifier = Modifier.size(18.dp),
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp, color = g.ink),
            cursorBrush = SolidColor(g.ink),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索歌名、歌手、专辑",
                            style = TextStyle(fontSize = 13.sp, color = g.inkSecondary.copy(alpha = 0.75f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .focusRing(CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "清空搜索",
                    tint = g.inkSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** 排序入口：胶囊按钮，显示当前排序方式（倒序时带 ↓），点击打开玻璃弹窗。 */
@Composable
private fun FavoriteSortPill(
    sort: FavoriteSort,
    descending: Boolean,
    onClick: () -> Unit,
) {
    val g = LocalGlassColors.current
    Row(
        modifier = Modifier
            .height(40.dp)
            .glassBackground(RoundedCornerShape(50), strong = true, elevation = 8.dp)
            .focusRing(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = "展示顺序：${sort.label}${if (descending) "（倒序）" else ""}",
            tint = g.ink,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (descending) "${sort.label} ↓" else sort.label,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = g.ink),
            maxLines = 1,
        )
    }
}

/** 展示顺序弹窗：玻璃卡片 + 说明式单选（默认 / 歌名 / 歌手 / 专辑 / 时长）+ 倒序开关，选择立即生效。 */
@Composable
private fun FavoriteSortDialog(
    sort: FavoriteSort,
    descending: Boolean,
    onSelectSort: (FavoriteSort) -> Unit,
    onToggleDescending: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val g = LocalGlassColors.current
    Dialog(onDismissRequest = onDismiss) {
        GlassWindow {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBackground(RoundedCornerShape(24.dp), strong = true, elevation = 18.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Text(
                    text = "展示顺序",
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "选择后立即生效并会记住",
                    style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                )
                Spacer(Modifier.height(8.dp))
                FavoriteSort.entries.forEach { s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .focusRing(RoundedCornerShape(12.dp))
                            .clickable { onSelectSort(s) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.label,
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                            )
                            Text(
                                text = s.desc,
                                style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                            )
                        }
                        RadioButton(selected = s == sort, onClick = { onSelectSort(s) })
                    }
                }
                HorizontalDivider(color = g.inkSecondary.copy(alpha = 0.16f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "倒序",
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                        )
                        Text(
                            text = "在所选排序方式上反向排列（空歌手 / 空专辑仍排最后）",
                            style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                        )
                    }
                    Switch(checked = descending, onCheckedChange = onToggleDescending)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("完成", style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = g.ink))
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    index: Int,
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onUnfavorite: () -> Unit,
) {
    val g = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .glassBackground(RoundedCornerShape(14.dp), elevation = 6.dp)
            .focusRing(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (isCurrent) {
                Waveform(color = g.ink, playing = isPlaying, barCount = 3, height = 14.dp)
            } else {
                Text(
                    text = (index + 1).toString(),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = g.inkSecondary),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .glassBackground(RoundedCornerShape(10.dp), light = true, elevation = 2.dp)
                .padding(2.dp),
        ) {
            CoverImage(
                url = song.coverUrl,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(8.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.name,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = g.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = listOf(song.singer, song.album).filter { it.isNotBlank() }.joinToString(" · ")
                    .ifBlank { "未知歌手" },
                style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onUnfavorite,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .focusRing(CircleShape),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "取消收藏",
                tint = g.ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
