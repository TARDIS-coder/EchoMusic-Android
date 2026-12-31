package com.echomusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.core.Format
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.Tab
import com.echomusic.android.ui.theme.AnimeTheme

/**
 * 白猫日和的底部导航：奶白纸卡 + 顶部猫爪徽章 + 雾蓝选中胶囊。
 * 固定使用 [AnimeTheme]，完全不读取 NavBarStyle / AppStyle / 主题色。
 */
@Composable
fun AnimeNavBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .height(66.dp)
                .shadow(10.dp, barShape, clip = false, ambientColor = AnimeTheme.Shadow, spotColor = AnimeTheme.Shadow)
                .background(AnimeTheme.Card, barShape)
                .border(1.dp, AnimeTheme.Line, barShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Tab.entries.forEach { tab ->
                val active = tab == selected
                val bg = if (active) AnimeTheme.BluePale else Color.Transparent
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg)
                        .focusRing(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) AnimeTheme.BlueDark else AnimeTheme.InkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = tab.label,
                        style = TextStyle(
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) AnimeTheme.BlueDark else AnimeTheme.InkSecondary,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
        // 书签式的小猫爪：压在导航条上沿中央
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(32.dp)
                .shadow(5.dp, CircleShape, clip = false, ambientColor = AnimeTheme.Shadow, spotColor = AnimeTheme.Shadow)
                .background(AnimeTheme.Card, CircleShape)
                .border(1.dp, AnimeTheme.Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Pets,
                contentDescription = null,
                tint = AnimeTheme.BlueDeep,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/**
 * 白猫日和的迷你播放器：
 * 左侧是圆角封面，中间是歌名/歌手和底部细进度条，右侧是上一首 / 主播放 / 下一首。
 * 进度条仍可点按和拖动定位，整体点击进入播放页。
 */
@Composable
fun AnimeMiniPlayer(
    playback: PlaybackController,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by playback.state.collectAsStateWithLifecycle()
    val pos by playback.positionMs.collectAsStateWithLifecycle()
    val song = state.current ?: return
    val duration = state.durationMs
    val progress = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shown = dragFraction ?: progress
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, clip = false, ambientColor = AnimeTheme.Shadow, spotColor = AnimeTheme.Shadow)
            .background(AnimeTheme.Card, shape)
            .border(1.dp, AnimeTheme.Line, shape)
            .clip(shape)
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box {
                CoverImage(song.coverUrl, Modifier.size(48.dp), RoundedCornerShape(14.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(18.dp)
                        .background(AnimeTheme.Card, CircleShape)
                        .border(1.dp, AnimeTheme.Line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = AnimeTheme.BlueDeep,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.name,
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = AnimeTheme.Ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = song.singer.ifBlank { "未知歌手" },
                    style = TextStyle(fontSize = 11.sp, color = AnimeTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { playback.previous() },
                    modifier = Modifier.size(32.dp).focusRing(CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "上一首",
                        tint = AnimeTheme.InkSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(AnimeTheme.BlueDeep, CircleShape)
                        .focusRing(CircleShape)
                        .clickable { playback.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        state.isBuffering -> CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                        state.isPlaying -> Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "暂停",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                        else -> PlayTriangle(color = Color.White, size = 13.dp)
                    }
                }
                IconButton(
                    onClick = { playback.next() },
                    enabled = state.hasNext,
                    modifier = Modifier.size(32.dp).focusRing(CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "下一首",
                        tint = if (state.hasNext) AnimeTheme.InkSecondary else AnimeTheme.InkFaint.copy(alpha = 0.5f),
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = Format.time((duration * shown).toLong()),
                style = TextStyle(fontSize = 9.sp, color = AnimeTheme.InkFaint),
                maxLines = 1,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(18.dp)
                    .pointerInput(duration) {
                        if (duration <= 0L) return@pointerInput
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
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AnimeTheme.Line),
                )
                if (shown > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(shown)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AnimeTheme.Blue),
                    )
                }
                Box(
                    modifier = Modifier
                        .offset(x = (maxWidth - 8.dp) * shown)
                        .size(if (dragFraction != null) 12.dp else 8.dp)
                        .background(AnimeTheme.BlueDeep, CircleShape),
                )
            }
            Text(
                text = if (duration > 0) Format.time(duration) else "--:--",
                style = TextStyle(fontSize = 9.sp, color = AnimeTheme.InkFaint),
                maxLines = 1,
            )
        }
    }
}
