package com.echomusic.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.echomusic.android.data.Song
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.components.focusRing


@OptIn(ExperimentalMaterial3Api::class)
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = g.glassBgStrong,
        contentColor = g.ink,
        dragHandle = { BottomSheetDefaults.DragHandle(color = g.inkSecondary.copy(alpha = 0.35f)) },
    ) {
        GlassWindow {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "播放队列（${queue.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    color = g.ink,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClear, enabled = queue.isNotEmpty()) {
                    Text("清空", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (queue.isEmpty()) {
                Text(
                    text = "队列是空的",
                    color = g.inkSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 32.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    itemsIndexed(queue, key = { i, s -> "$i-${s.id}" }) { i, song ->
                        val active = song.id == currentId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassBackground(
                                    shape = RoundedCornerShape(12.dp),
                                    strong = active,
                                    light = !active,
                                    elevation = if (active) 6.dp else 2.dp,
                                )
                                .focusRing(RoundedCornerShape(12.dp))
                                .clickable { onPick(i) }
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = (i + 1).toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else g.inkSecondary,
                                modifier = Modifier.width(28.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.name,
                                    color = if (active) MaterialTheme.colorScheme.primary else g.ink,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.singer,
                                    color = g.inkSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(onClick = { onRemove(i) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "移除",
                                    tint = g.inkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
