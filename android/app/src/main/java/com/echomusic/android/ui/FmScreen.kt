package com.echomusic.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Session
import com.echomusic.android.data.Song
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.ErrorBox
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.LoadingBox
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.components.GlassPage

private const val FM_SOURCE = "fm"

/** 私人 FM：免登录可用，播到队尾自动补下一批推荐。 */
@Composable
fun FmScreen(
    playback: PlaybackController,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit = {},
) {
    val repo = (LocalContext.current.applicationContext as EchoApp).container.repo
    val state by playback.state.collectAsStateWithLifecycle()
    val favorites by playback.favorites.collectAsStateWithLifecycle()

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var fetchingMore by remember { mutableStateOf(false) }
    var sessionStarted by remember { mutableStateOf(false) }

    // 初次进入（或重试）：拉一批并开始播放
    LaunchedEffect(attempt) {
        loading = true
        error = null
        try {
            val batch = fetchFmBatch(repo, null)
            if (batch.isEmpty()) {
                error = "私人 FM 暂时没有推荐，请稍后再试"
            } else {
                playback.playAll(batch, 0, FM_SOURCE)
                sessionStarted = true
            }
        } catch (e: Exception) {
            error = Format.friendlyMessage(e)
        }
        loading = false
    }

    // 队列快播完时自动补充下一批
    val remaining = state.queueSize - state.currentIndex - 1
    LaunchedEffect(state.queueSize, state.currentIndex, state.current?.id, sessionStarted) {
        if (!sessionStarted || loading || fetchingMore || state.queueSize == 0) return@LaunchedEffect
        if (remaining > 2) return@LaunchedEffect
        fetchingMore = true
        try {
            val batch = fetchFmBatch(repo, state.current?.hash)
            val existing = playback.queue.value.map { it.id }.toHashSet()
            val fresh = batch.filter { existing.add(it.id) }
            if (fresh.isNotEmpty()) playback.appendToQueue(fresh)
        } catch (e: Exception) {
            // 补批失败不影响当前播放；下次切歌会再试
        }
        fetchingMore = false
    }

    val song = state.current

    GlassPage(
        title = "私人 FM",
        subtitle = "根据口味无限连播",
        onBack = onBack,
        maxWidth = 560.dp,
        modifier = Modifier.navigationBarsPadding(),
    ) {
            when {
                loading -> LoadingBox("正在为你调频…", modifier = Modifier.weight(1f))
                error != null && song == null -> ErrorBox(error.orEmpty(), modifier = Modifier.weight(1f)) { attempt++ }
                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (LocalAnime.current) {
                            AnimeQuoteCard(
                                art = R.drawable.anime_purple_neko,
                                quote = "耳机分你一半，今天的 FM 只放你喜欢的。",
                                speaker = "白猫日和电台",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(18.dp))
                        }
                        if (song == null) {
                            Text(
                                "还没有正在播放的歌曲",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            CoverImage(
                                url = song.coverUrl,
                                modifier = Modifier.size(200.dp),
                                shape = RoundedCornerShape(26.dp),
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = song.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = listOf(song.singer, song.album).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(24.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val liked = favorites.any { it.id == song.id }
                                IconButton(
                                    onClick = { playback.toggleFavorite(song) },
                                    modifier = Modifier.size(52.dp).focusRing(CircleShape),
                                ) {
                                    Icon(
                                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = if (liked) "取消喜欢" else "喜欢",
                                        tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Spacer(Modifier.width(22.dp))
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .focusRing(CircleShape)
                                        .glassBackground(CircleShape, strong = true, elevation = 8.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.60f), CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { playback.togglePlayPause() },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (state.isBuffering) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(26.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.5.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (state.isPlaying) "暂停" else "播放",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(38.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(22.dp))
                                IconButton(
                                    onClick = { playback.next() },
                                    enabled = state.hasNext || fetchingMore,
                                    modifier = Modifier.size(52.dp).focusRing(CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "换一首",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (fetchingMore) "正在补充下一批推荐…"
                                else "队列剩余 ${remaining.coerceAtLeast(0)} 首，快播完时自动续上",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                val s = song
                                if (s != null) {
                                    Session.addFmDislike(s.id)
                                    playback.notify("已减少此类推荐")
                                    playback.next()
                                }
                            },
                            enabled = song != null,
                        ) { Text("不感兴趣") }
                        Spacer(Modifier.weight(1f))
                            GlassButton(
                            onClick = onOpenPlayer,
                            shape = RoundedCornerShape(50),
                        ) { Text("打开播放器") }
                    }
                }
            }
        }
}

/** 拉取一批 FM 推荐并过滤掉「不感兴趣」的歌曲；结果为空时重试一次。 */
private suspend fun fetchFmBatch(repo: MusicRepository, lastHash: String?): List<Song> {
    val disliked = Session.fmDisliked()
    var batch = repo.fm(lastHash).filter { it.id !in disliked }
    if (batch.isEmpty()) {
        batch = repo.fm(lastHash).filter { it.id !in disliked }
    }
    return batch
}
