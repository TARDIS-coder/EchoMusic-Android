package com.echomusic.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground

/** 排序弹窗里的一行选项：主标题 + 说明。 */
data class SortOption(val label: String, val desc: String)

/**
 * 排序入口胶囊（我的收藏 / 我的歌单共用）：显示当前排序方式（倒序时带 ↓），点击打开 [SortDialog]。
 * 样式与页面里其它玻璃胶囊一致（glassBackground + 焦点描边）。
 */
@Composable
fun GlassSortPill(
    label: String,
    descending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val g = LocalGlassColors.current
    Row(
        modifier = modifier
            .height(40.dp)
            .glassBackground(RoundedCornerShape(50), strong = true, elevation = 8.dp)
            .focusRing(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = "展示顺序：$label${if (descending) "（倒序）" else ""}",
            tint = g.ink,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (descending) "$label ↓" else label,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = g.ink),
            maxLines = 1,
        )
    }
}

/**
 * 展示顺序弹窗（我的收藏 / 我的歌单共用）：玻璃卡片 + 说明式单选 + 倒序开关，选择立即生效。
 */
@Composable
fun SortDialog(
    options: List<SortOption>,
    selected: Int,
    descending: Boolean,
    onSelect: (Int) -> Unit,
    onDescendingChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    title: String = "展示顺序",
    subtitle: String = "选择后立即生效并会记住",
    descendingHint: String = "在所选排序方式上反向排列",
) {
    val g = LocalGlassColors.current
    Dialog(onDismissRequest = onDismiss) {
        GlassWindow {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBackground(RoundedCornerShape(24.dp), strong = true, elevation = 18.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                )
                Spacer(Modifier.height(8.dp))
                options.forEachIndexed { index, option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .focusRing(RoundedCornerShape(12.dp))
                            .clickable { onSelect(index) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                            )
                            Text(
                                text = option.desc,
                                style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                            )
                        }
                        RadioButton(selected = index == selected, onClick = { onSelect(index) })
                    }
                }
                HorizontalDivider(color = g.inkSecondary.copy(alpha = 0.16f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "倒序",
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                        )
                        Text(
                            text = descendingHint,
                            style = TextStyle(fontSize = 11.sp, color = g.inkSecondary),
                        )
                    }
                    Switch(checked = descending, onCheckedChange = onDescendingChange)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("完成", style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = g.ink))
                    }
                }
            }
        }
    }
}
