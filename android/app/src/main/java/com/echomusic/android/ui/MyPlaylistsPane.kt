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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.core.Format
import com.echomusic.android.core.PlaylistSort
import com.echomusic.android.core.applyLocalPlaylistSort
import com.echomusic.android.core.applyPlaylistSort
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.PlaylistSource
import com.echomusic.android.data.Session
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.GlassDialog
import com.echomusic.android.ui.components.GlassSortPill
import com.echomusic.android.ui.components.GlassTextField
import com.echomusic.android.ui.components.GlassTonalButton
import com.echomusic.android.ui.components.LocalBottomContentInset
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.SortDialog
import com.echomusic.android.ui.components.SortOption
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.glassBackground
import kotlinx.coroutines.launch

/**
 * 「收藏」页 →「我的歌单」分段：本地歌单 + 我的酷狗歌单（同步/刷新/删除/新建/导入）。
 * 从 1.10.0 的「我的」页 tab 原样搬过来，功能与文案保持不变。
 */
@Composable
fun MyPlaylistsPane(
    playback: PlaybackController,
    repo: MusicRepository,
    onOpenPlaylist: (PlaylistSource) -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val session by Session.info.collectAsStateWithLifecycle()

    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var loadingLists by remember { mutableStateOf(false) }
    var listError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var localPlaylists by remember { mutableStateOf(Session.localPlaylists()) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Playlist?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // 展示顺序（与「我的收藏」同一套交互，持久化在 Session：pl_sort / pl_desc）
    val sort by Session.plSortFlow.collectAsStateWithLifecycle()
    val desc by Session.plDescFlow.collectAsStateWithLifecycle()
    var showSort by remember { mutableStateOf(false) }
    // 排序胶囊在窗口坐标里的位置：弹出菜单从这里形变展开
    var sortAnchor by remember { mutableStateOf<Rect?>(null) }
    // 菜单实际渲染期间隐藏排序胶囊：面板就是从它当前位置长出来的
    var sortMenuVisible by remember { mutableStateOf(false) }
    val sortedLocal = remember(localPlaylists, sort, desc) { applyLocalPlaylistSort(localPlaylists, sort, desc) }
    val sortedKugou = remember(playlists, sort, desc) { applyPlaylistSort(playlists, sort, desc) }

    LaunchedEffect(session.loggedIn, session.userid, reload) {
        localPlaylists = Session.localPlaylists()
        if (!session.loggedIn) {
            playlists = emptyList()
            listError = null
            loadingLists = false
            return@LaunchedEffect
        }
        loadingLists = true
        listError = null
        try {
            playlists = repo.userPlaylists()
        } catch (e: Exception) {
            listError = Format.friendlyMessage(e)
        }
        loadingLists = false
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = LocalPageTopInset.current,
            bottom = 24.dp + LocalBottomContentInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "playlist-actions") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
            GlassTonalButton(onClick = onOpenImport, shape = RoundedCornerShape(50)) {
                        Text("导入外部歌单")
                    }
                    if (session.loggedIn) {
            GlassTonalButton(
                            onClick = {
                                newPlaylistName = ""
                                showCreatePlaylist = true
                            },
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("新建歌单")
                        }
                    }
                }
                if (localPlaylists.isNotEmpty() || playlists.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassSortPill(
                            label = sort.label,
                            descending = desc,
                            onClick = { showSort = true },
                            onBounds = { sortAnchor = it },
                            visible = !sortMenuVisible,
                        )
                    }
                }
            }
        }
        if (sortedLocal.isNotEmpty()) {
            item(key = "local-label") { GroupLabel("本地歌单 · ${sortedLocal.size}") }
            items(sortedLocal, key = { it.id }) { lp ->
                PlaylistRow(
                    name = lp.name,
                    cover = lp.coverUrl,
                    subtitle = listOf(lp.platform, "${lp.songs.size} 首")
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    onClick = {
                        onOpenPlaylist(PlaylistSource.Local(lp.id, lp.name, lp.cover, lp.creator))
                    },
                    trailing = {
                        IconButton(onClick = {
                            Session.removeLocalPlaylist(lp.id)
                            localPlaylists = Session.localPlaylists()
                        }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除本地歌单",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
            }
        }
        if (session.loggedIn) {
            item(key = "kugou-label") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "我的酷狗歌单",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { reload++ },
                        enabled = !loadingLists,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "重新同步酷狗歌单",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            when {
                loadingLists -> item(key = "kugou-loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                }
                listError != null -> item(key = "kugou-error") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(110.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(onClick = { reload++ }) {
                            Text("歌单加载失败，点击重试：$listError")
                        }
                    }
                }
                playlists.isEmpty() -> item(key = "kugou-empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "还没有酷狗歌单",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> items(sortedKugou, key = { it.id + it.listId }) { p ->
                    PlaylistRow(
                        name = p.name,
                        cover = p.coverUrl,
                        subtitle = listOf(
                            p.creator,
                            if (p.songCount > 0) "${p.songCount} 首" else "",
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        onClick = {
                            onOpenPlaylist(
                                if (p.listId > 0) {
                                    PlaylistSource.UserList(p.listId, p.type, p.name, p.cover)
                                } else {
                                    PlaylistSource.Collection(
                                        p.id, p.name, p.cover, p.creator, p.intro, p.playCount,
                                    )
                                },
                            )
                        },
                        trailing = {
                            if (p.listId > 0) {
                                IconButton(onClick = { pendingDelete = p }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除歌单",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        } else if (localPlaylists.isEmpty()) {
            item(key = "playlist-empty") { EmptyHint("登录后可查看你的酷狗歌单\n也可以先导入一个外部歌单") }
        }
    }

    if (showCreatePlaylist) {
        GlassDialog(
            onDismissRequest = { if (!busy) showCreatePlaylist = false },
            title = { Text("新建歌单") },
            text = {
                GlassTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    placeholder = { Text("歌单名称") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.isNotBlank() && !busy,
                    onClick = {
                        val name = newPlaylistName.trim()
                        busy = true
                        scope.launch {
                            runCatching { repo.createPlaylist(name) }
                                .onSuccess {
                                    playback.notify("歌单《$name》已创建")
                                    showCreatePlaylist = false
                                    reload++
                                }
                                .onFailure { playback.notify(Format.friendlyMessage(it)) }
                            busy = false
                        }
                    },
                ) { Text(if (busy) "创建中…" else "创建") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showCreatePlaylist = false }) { Text("取消") }
            },
        )
    }

    pendingDelete?.let { p ->
        GlassDialog(
            onDismissRequest = { if (!busy) pendingDelete = null },
            title = { Text("删除歌单") },
            text = { Text("确定删除《${p.name}》吗？自建歌单会被删除，收藏歌单会被取消收藏。") },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            val type = if (p.type == 0) 0 else 1
                            runCatching { repo.deletePlaylist(p.listId, type) }
                                .onSuccess {
                                    playback.notify("已删除《${p.name}》")
                                    pendingDelete = null
                                    reload++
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

    SortDialog(
        options = PlaylistSort.entries.map { SortOption(it.label, it.desc) },
        selected = sort.ordinal,
        descending = desc,
        onSelect = { Session.plSort = PlaylistSort.entries[it] },
        onDescendingChange = { Session.plDesc = it },
        descendingHint = "在所选排序方式上反向排列（未填创建者的仍排最后）",
        onDismiss = { showSort = false },
        expanded = showSort,
        anchor = sortAnchor,
        onMenuVisibilityChanged = { sortMenuVisible = it },
    )
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun EmptyHint(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PlaylistRow(
    name: String,
    cover: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassBackground(shape, light = true, elevation = 4.dp)
            .focusRing(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(url = cover, modifier = Modifier.size(52.dp), shape = RoundedCornerShape(14.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
