package com.echomusic.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.EchoApp
import com.echomusic.android.core.Format
import com.echomusic.android.core.Share
import com.echomusic.android.core.ShareText
import com.echomusic.android.data.AlbumInfo
import com.echomusic.android.data.ArtistInfo
import com.echomusic.android.data.Playlist
import com.echomusic.android.data.Quality
import com.echomusic.android.data.QualityInfo
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.data.SongDetail
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeQuoteCard
import kotlinx.coroutines.launch
import java.util.Locale
import com.echomusic.android.ui.components.GlassDialog
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.GlassTextField
import com.echomusic.android.ui.components.GlassTonalButton
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.R
import androidx.compose.foundation.shape.CircleShape

/** 歌曲详情 / 档案页：基础信息、专辑发行信息、各音质文件情况。 */
@Composable
fun SongDetailScreen(
    song: Song,
    playback: PlaybackController,
    onBack: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenArtist: (ArtistInfo) -> Unit = {},
    onOpenAlbum: (AlbumInfo) -> Unit = {},
) {
    val repo = (LocalContext.current.applicationContext as EchoApp).container.repo
    val context = LocalContext.current
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<SongDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var showPlaylists by remember { mutableStateOf(false) }
    var myPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var loadingPlaylists by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(showPlaylists) {
        if (!showPlaylists) return@LaunchedEffect
        loadingPlaylists = true
        myPlaylists = runCatching { repo.userPlaylists() }.getOrDefault(emptyList())
        loadingPlaylists = false
    }

    LaunchedEffect(song.id, attempt) {
        loading = true
        error = null
        runCatching { repo.songDetail(song) }
            .onSuccess { detail = it }
            .onFailure { error = Format.friendlyMessage(it) }
        loading = false
    }

    val info = detail ?: SongDetail(
        name = song.name,
        singer = song.singer,
        album = song.album,
        albumId = song.albumId,
        durationMs = song.durationMs,
        albumAudioId = song.albumAudioId,
        qualities = listOf(
            QualityInfo("标准 128k · MP3", 0, 128, song.hashFor(Quality.STANDARD) != null),
            QualityInfo("高品 320k · MP3", 0, 320, song.hashFor(Quality.HIGH) != null),
            QualityInfo("无损 FLAC", 0, 0, song.hashFor(Quality.LOSSLESS) != null),
            QualityInfo("Hi-Res", 0, 0, song.hashFor(Quality.HIRES) != null),
        ),
    )
    val isFavorite = favorites.any { it.id == song.id }

    GlassPage(
        title = "歌曲详情",
        onBack = onBack,
        trailing = {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(
                onClick = { Share.shareText(context, ShareText.song(song)) },
                modifier = Modifier.focusRing(CircleShape, 1.5.dp),
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "分享歌曲",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = LocalPageTopInset.current),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CoverImage(
                    url = song.coverUrl,
                    modifier = Modifier.size(156.dp),
                    shape = RoundedCornerShape(22.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = info.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val singerId = song.singerId.toLongOrNull() ?: 0L
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (singerId > 0) {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                onOpenArtist(ArtistInfo(authorId = singerId, name = info.singer))
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    } else {
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    },
                ) {
                    Text(
                        text = info.singer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (singerId > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (singerId > 0) {
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "查看歌手",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassButton(
                        onClick = { playback.playAll(listOf(song), 0) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("播放")
                    }
                    GlassTonalButton(
                        onClick = { playback.playNext(listOf(song)) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("下一首")
                    }
                    IconButton(onClick = { playback.toggleFavorite(song) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "取消收藏" else "收藏",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenComments) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "查看评论",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (Session.token.isEmpty() || Session.userid == "0") {
                                playback.notify("请先登录酷狗账号（「我的」→ 扫码登录）")
                            } else {
                                showPlaylists = true
                            }
                        },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "收藏到歌单",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (LocalAnime.current) {
                    Spacer(Modifier.height(14.dp))
                    AnimeQuoteCard(
                        art = R.drawable.anime_grey_bow,
                        quote = "这首歌的某一句话，也许正好写的是你。",
                        speaker = "白猫日和乐评",
                    )
                }

                if (error != null && detail == null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { attempt++ }) {
                        Text("档案加载失败：$error（点击重试）", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(Modifier.height(18.dp))
                InfoCard(title = "歌曲档案") {
                    InfoRow(
                        label = "专辑",
                        value = info.album.ifBlank { "—" },
                        onClick = if (info.albumId > 0) {
                            {
                                onOpenAlbum(
                                    AlbumInfo(
                                        albumId = info.albumId,
                                        name = info.album,
                                        singer = info.singer,
                                        singerId = song.singerId,
                                        cover = info.cover.ifEmpty { song.cover },
                                        publishDate = info.albumPublishDate,
                                        language = info.language,
                                    ),
                                )
                            }
                        } else {
                            null
                        },
                    )
                    if (info.albumPublishDate.isNotBlank()) InfoRow("专辑发行", info.albumPublishDate)
                    InfoRow("歌曲发行", info.publishDate.ifBlank { "—" })
                    InfoRow("语言", info.language.ifBlank { "—" })
                    InfoRow("时长", Format.time(info.durationMs))
                    InfoRow("音频 ID", if (info.albumAudioId > 0) info.albumAudioId.toString() else "—")
                    InfoRow("专辑 ID", if (info.albumId > 0) info.albumId.toString() else "—")
                }

                Spacer(Modifier.height(14.dp))
                InfoCard(title = "音质与文件") {
                    info.qualities.forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = q.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val meta = listOf(
                                    if (q.bitrateKbps > 0) "${q.bitrateKbps} kbps" else "",
                                    if (q.sizeBytes > 0) sizeText(q.sizeBytes) else "",
                                ).filter { it.isNotBlank() }.joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = if (q.available) "曲库提供" else "未提供",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (q.available) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "文件大小与码率来自酷狗曲库档案；能否播放取决于账号权益。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                Spacer(Modifier.height(28.dp))
            }
    }

    if (showPlaylists) {
        GlassDialog(
            onDismissRequest = { if (!adding) showPlaylists = false },
            title = { Text("收藏到歌单") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            singleLine = true,
                            placeholder = { Text("新建歌单名称") },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = newPlaylistName.isNotBlank() && !adding,
                            onClick = {
                                val name = newPlaylistName.trim()
                                adding = true
                                scope.launch {
                                    val created = runCatching { repo.createPlaylist(name) }
                                    if (created.isFailure) {
                                        playback.notify(Format.friendlyMessage(created.exceptionOrNull()!!))
                                        adding = false
                                        return@launch
                                    }
                                    val lists = runCatching { repo.userPlaylists() }.getOrDefault(emptyList())
                                    myPlaylists = lists
                                    val target = lists.firstOrNull { it.name == name && it.listId > 0 }
                                    if (target == null) {
                                        playback.notify("歌单《$name》已创建，请在「我的 → 我的歌单」里手动添加")
                                        newPlaylistName = ""
                                    } else {
                                        runCatching { repo.addToPlaylist(target.listId, song) }
                                            .onSuccess {
                                                playback.notify("已收藏到《$name》")
                                                newPlaylistName = ""
                                                showPlaylists = false
                                            }
                                            .onFailure { playback.notify(Format.friendlyMessage(it)) }
                                    }
                                    adding = false
                                }
                            },
                        ) { Text("新建并收藏") }
                    }
                    Spacer(Modifier.height(8.dp))
                    when {
                        loadingPlaylists -> Text("正在读取歌单…", style = MaterialTheme.typography.labelSmall)
                        myPlaylists.isEmpty() -> Text(
                            "还没有酷狗歌单，可以在上面输入名称新建一个",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        else -> Column(
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            myPlaylists.filter { it.listId > 0 }.forEach { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !adding) {
                                            adding = true
                                            scope.launch {
                                                runCatching { repo.addToPlaylist(p.listId, song) }
                                                    .onSuccess {
                                                        playback.notify("已收藏到《${p.name}》")
                                                        showPlaylists = false
                                                    }
                                                    .onFailure { playback.notify(Format.friendlyMessage(it)) }
                                                adding = false
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (p.songCount > 0) {
                                        Text(
                                            text = "${p.songCount} 首",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !adding, onClick = { showPlaylists = false }) { Text("关闭") }
            },
        )
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    GlassPanel {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (onClick != null) {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun sizeText(bytes: Long): String {
    if (bytes <= 0) return ""
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb) else String.format(Locale.US, "%.0f KB", bytes / 1024.0)
}
