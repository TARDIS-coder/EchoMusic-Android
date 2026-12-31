package com.echomusic.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.R
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.AnimeSongGrid
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.SongRow
import com.echomusic.android.ui.theme.LocalAnime

/**
 * 「我的 → 最近播放」的二级页：把原来嵌在「我的」页 tab 里的播放历史搬到这里，
 * 列表与清空/播放全部能力保持不变。
 */
@Composable
fun RecentPlayScreen(playback: PlaybackController, onBack: () -> Unit) {
    val history by playback.history.collectAsStateWithLifecycle()
    val favorites by playback.favorites.collectAsStateWithLifecycle()
    val playerState by playback.state.collectAsStateWithLifecycle()

    GlassPage(
        title = "最近播放",
        subtitle = if (history.isEmpty()) "还没有播放记录" else "共 ${history.size} 首",
        onBack = onBack,
    ) {
        if (LocalAnime.current) {
            AnimeQuoteCard(
                art = R.drawable.anime_grey_full,
                quote = "最近循环的旋律，是这段时间的心情存档。",
                speaker = "白猫日和 · 最近播放",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (history.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "还没有播放记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else if (LocalAnime.current) {
            AnimeSongGrid(
                songs = history,
                currentId = playerState.current?.id,
                favorites = favorites,
                modifier = Modifier.weight(1f),
                header = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "共 ${history.size} 首",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { playback.clearHistory() }) { Text("清空") }
                        TextButton(onClick = { playback.playAll(history, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部")
                        }
                    }
                },
                onClick = { i -> playback.playAll(history, i) },
                onFavorite = { playback.toggleFavorite(it) },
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
                item(key = "recent-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "共 ${history.size} 首",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { playback.clearHistory() }) { Text("清空") }
                        TextButton(onClick = { playback.playAll(history, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放全部")
                        }
                    }
                }
                itemsIndexed(history, key = { i, s -> "his-$i-${s.id}" }) { i, song ->
                    SongRow(
                        song = song,
                        index = i + 1,
                        isPlaying = playerState.current?.id == song.id,
                        isFavorite = favorites.any { it.id == song.id },
                        onClick = { playback.playAll(history, i) },
                        onFavorite = { playback.toggleFavorite(song) },
                    )
                }
            }
        }
    }
}
