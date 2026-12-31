package com.echomusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glass

/**
 * 底部迷你播放器（磨砂玻璃）：对应参考设计 .mini-player ——
 * 顶部细进度条（墨色已播段 + 圆点）、封面、歌名/歌手、上一首 / 播放暂停 / 下一首。
 */
@Composable
fun MiniPlayer(playback: PlaybackController, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val state by playback.state.collectAsStateWithLifecycle()
    val pos by playback.positionMs.collectAsStateWithLifecycle()
    val song = state.current ?: return
    val g = LocalGlassColors.current
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(24.dp)
    val duration = state.durationMs
    val progress = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    // 拖动进度时用本地值覆盖显示位置，松手才真正 seek
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shown = dragFraction ?: progress

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glass(shape = shape, strong = true, elevation = 10.dp)
            .clip(shape)
            .liquidClickable(shape = shape, onClick = onOpen)
            .padding(start = 13.dp, end = 13.dp, top = 9.dp, bottom = 11.dp),
    ) {
        // 进度条：轨道 + 已播段 + 末端圆点（支持点击定位与按住拖动）
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .pointerInput(duration) {
                    if (duration <= 0L) return@pointerInput
                    // 按下即定位（圆点跟到手指/鼠标），拖动过程中只更新本地进度，松手才 seek；
                    // 抬手事件也消费掉，避免穿透到整卡的 clickable 把播放页打开。
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat()
                        var fraction = (down.position.x / width).coerceIn(0f, 1f)
                        dragFraction = fraction
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            fraction = (change.position.x / width).coerceIn(0f, 1f)
                            dragFraction = fraction
                            change.consume()
                            if (!change.pressed) break
                        }
                        playback.seekTo((duration * fraction).toLong())
                        dragFraction = null
                    }
                },
        ) {
            val trackHeight = 4.dp
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(g.track),
            )
            if (shown > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(shown)
                        .height(trackHeight)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (maxWidth - 10.dp) * shown)
                    .size(if (dragFraction != null) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CoverImage(song.coverUrl, Modifier.size(42.dp), RoundedCornerShape(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.name,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = g.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = song.singer.ifBlank { "未知歌手" },
                    style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { playback.previous() },
                    modifier = Modifier
                        .size(36.dp)
                        .focusRing(CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "上一首",
                        tint = g.ink,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .focusRing(CircleShape)
                        .clickable { playback.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        state.isBuffering -> CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = g.ink,
                        )
                        state.isPlaying -> Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "暂停",
                            tint = g.ink,
                            modifier = Modifier.size(22.dp),
                        )
                        else -> PlayTriangle(color = g.ink, size = 13.dp)
                    }
                }
                IconButton(
                    onClick = { playback.next() },
                    enabled = state.hasNext,
                    modifier = Modifier
                        .size(36.dp)
                        .focusRing(CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "下一首",
                        tint = if (state.hasNext) g.ink else g.ink.copy(alpha = 0.3f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
