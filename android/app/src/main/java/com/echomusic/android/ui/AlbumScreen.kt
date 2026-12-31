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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.theme.LocalAnime
import androidx.compose.foundation.shape.CircleShape

/** 专辑页：封面、发行信息、简介与曲目列表。 */
@Composable
fun AlbumScreen(
    album: AlbumInfo,
    playback: PlaybackController,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val repo = (context.applicationContext as EchoApp).container.repo
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()

    var info by remember { mutableStateOf(album) }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val anime = LocalAnime.current

    LaunchedEffect(album.albumId, attempt) {
        loading = true
        error = null
        try {
            val detail = runCatching { repo.albumInfo(album.albumId) }.getOrNull()
            if (detail != null) info = detail
            val page = repo.albumSongs(album.albumId, 1)
            songs = page.songs
        } catch (e: Exception) {
            error = Format.friendlyMessage(e)
        }
        loading = false
    }

    GlassPage(
        title = "专辑",
        onBack = onBack,
        animeHero = R.drawable.anime_blue_neko,
        trailing = {
            IconButton(
                onClick = { Share.shareText(context, ShareText.album(album)) },
                modifier = Modifier.focusRing(CircleShape, 1.5.dp),
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "分享专辑",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
            when {
                loading -> LoadingBox("正在加载专辑…")
                error != null && songs.isEmpty() -> ErrorBox(error.orEmpty()) { attempt++ }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = LocalPageTopInset.current + 4.dp,
                        bottom = 28.dp,
                    ),
                ) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                CoverImage(
                                    url = info.coverUrl.ifEmpty { album.coverUrl },
                                    modifier = Modifier.size(132.dp),
                                    shape = RoundedCornerShape(22.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    if (info.singer.isNotBlank()) {
                                        Text(
                                            text = info.singer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    val meta = listOf(
                                        info.publishDate.take(10),
                                        info.language,
                                        if (songs.isNotEmpty()) "${songs.size} 首" else "",
                                    ).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (info.intro.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = info.intro,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            GlassButton(
                                onClick = { if (songs.isNotEmpty()) playback.playAll(songs, 0, "album:${album.albumId}") },
                                enabled = songs.isNotEmpty(),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("播放全部")
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    if (anime) {
                        item(key = "album-anime-quote") {
                            AnimeQuoteCard(
                                art = R.drawable.anime_blue_neko,
                                quote = "整张专辑听完，就像读完一本短短的日记。",
                                speaker = "白猫日和 · 专辑",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }
                    itemsIndexed(songs, key = { i, s -> "$i-${s.id}" }) { i, song ->
                        SongRow(
                            song = song,
                            index = i + 1,
                            isPlaying = playerState.current?.id == song.id,
                            isFavorite = favorites.any { it.id == song.id },
                            onClick = { playback.playAll(songs, i, "album:${album.albumId}") },
                            onFavorite = { playback.toggleFavorite(song) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    if (songs.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "这张专辑暂时没有列出曲目",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
}
