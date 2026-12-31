package com.echomusic.android.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.R
import com.echomusic.android.data.LocalLibrary
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.AnimeSongGrid
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.theme.LocalAnime
import kotlinx.coroutines.launch

/**
 * 本地歌曲页（2.1.1）：用系统文件选择器挑手机里的音频文件导入（不复制文件，只记下 SAF 授权的 URI
 * 与元数据），列表里可以逐首播放 / 收藏 / 移除，也可以「播放全部」。
 *
 * - 导入入口：右上「导入」文字按钮（多选），空列表时中间也有一个同样的大按钮；
 * - 导入后立刻读元数据（标题 / 歌手 / 专辑 / 时长 / 内嵌封面），同一首歌重复选择会跳过；
 * - 播放时 PlaybackService 直接用 content:// 地址喂给 ExoPlayer（见 [PlaybackService]）。
 */
@Composable
fun LocalSongsScreen(playback: PlaybackController, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()
    var songs by remember { mutableStateOf(LocalLibrary.songs(context)) }
    var importing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            importing = true
            // 长期保留读取权限，否则重启后 content:// 就打不开了
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            val result = LocalLibrary.import(context, uris)
            songs = LocalLibrary.songs(context)
            importing = false
            playback.notify(result.message)
        }
    }

    fun pick() = picker.launch(arrayOf("audio/*"))

    GlassPage(
        title = "本地歌曲",
        subtitle = if (songs.isEmpty()) "还没有本地歌曲" else "共 ${songs.size} 首",
        onBack = onBack,
        trailing = {
            if (importing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                TextButton(onClick = { pick() }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("导入")
                }
            }
        },
    ) {
        if (LocalAnime.current) {
            AnimeQuoteCard(
                art = R.drawable.anime_grey_pawpin,
                quote = "手机里的宝藏歌曲，也值得有一个软软的首页。",
                speaker = "白猫日和 · 本地听歌",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (songs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "还没有本地歌曲",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "选手机里的 MP3 / FLAC / M4A 等音频文件导入，不复制文件、只记录路径与元数据",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { pick() }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("选择音频文件")
                    }
                }
            }
        } else if (LocalAnime.current) {
            AnimeSongGrid(
                songs = songs,
                currentId = playerState.current?.id,
                favorites = favorites,
                modifier = Modifier.weight(1f),
                header = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "共 ${songs.size} 首",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { pick() }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("导入")
                        }
                        TextButton(onClick = { playback.playAll(songs, 0, LOCAL_SOURCE_KEY) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部")
                        }
                    }
                },
                onClick = { i -> playback.playAll(songs, i, LOCAL_SOURCE_KEY) },
                onFavorite = { playback.toggleFavorite(it) },
                onRemove = { song ->
                    LocalLibrary.remove(context, song)
                    songs = LocalLibrary.songs(context)
                    playback.notify("已移除《${song.name}》")
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = LocalPageTopInset.current + 4.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item(key = "local-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "共 ${songs.size} 首",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { pick() }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("导入")
                        }
                        TextButton(onClick = { playback.playAll(songs, 0, LOCAL_SOURCE_KEY) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部")
                        }
                    }
                }
                itemsIndexed(songs, key = { i, s -> "local-$i-${s.id}" }) { i, song ->
                    SongRow(
                        song = song,
                        index = i + 1,
                        isPlaying = playerState.current?.id == song.id,
                        isFavorite = favorites.any { it.id == song.id },
                        showCover = true,
                        onClick = { playback.playAll(songs, i, LOCAL_SOURCE_KEY) },
                        onFavorite = { playback.toggleFavorite(song) },
                        onRemove = {
                            LocalLibrary.remove(context, song)
                            songs = LocalLibrary.songs(context)
                            playback.notify("已移除《${song.name}》")
                        },
                    )
                }
            }
        }
    }
}

/** 本地歌曲队列的来源标识（用于歌单维度续播）。 */
private const val LOCAL_SOURCE_KEY = "local"
