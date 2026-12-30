package com.echomusic.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.data.Song
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.GlassSheet
import com.echomusic.android.ui.components.Waveform
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground

/**
 * 播放队列面板（2.0.3 统一到全局外观）：
 * - 外壳走 [GlassSheet]（透明 sheet + 自己画玻璃底板，与全局玻璃卡片同源）；
 * - 列表行改成与「我的收藏」同一套玻璃行卡：序号 / 播放中波形 + 玻璃封面 + 歌名歌手 + 移除按钮；
 *   当前播放项用主题色文字与更亮的行卡。
 */
@Composable
fun QueueSheet(
    queue: List<Song>,
    currentId: String?,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
) {
    val g = LocalGlassColors.current
    GlassSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "播放队列",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = g.ink,
                    )
                    Text(
                        text = if (queue.isEmpty()) "队列是空的" else "${queue.size} 首 · 点一首立即播放",
                        style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                    )
                }
                TextButton(onClick = onClear, enabled = queue.isNotEmpty()) {
                    Text("清空", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "队列是空的",
                        color = g.inkSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    itemsIndexed(queue, key = { i, s -> "$i-${s.id}" }) { i, song ->
                        val active = song.id == currentId
                        QueueRow(
                            index = i,
                            song = song,
                            active = active,
                            onClick = { onPick(i) },
                            onRemove = { onRemove(i) },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    index: Int,
    song: Song,
    active: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .glassBackground(
                shape = shape,
                strong = active,
                light = !active,
                elevation = if (active) 8.dp else 4.dp,
            )
            .focusRing(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (active) {
                Waveform(color = g.ink, playing = true, barCount = 3, height = 14.dp)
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
                color = if (active) MaterialTheme.colorScheme.primary else g.ink,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                ),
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
            onClick = onRemove,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .focusRing(CircleShape),
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "移除",
                tint = g.inkSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
