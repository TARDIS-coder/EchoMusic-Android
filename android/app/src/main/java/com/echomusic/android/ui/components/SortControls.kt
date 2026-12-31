package com.echomusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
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
 *
 * [onBounds] 在胶囊的位置 / 尺寸变化时回调（窗口坐标），供独立窗口里的锚点弹出菜单把起点精确贴合到胶囊。
 */
@Composable
fun GlassSortPill(
    label: String,
    descending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBounds: ((Rect) -> Unit)? = null,
    visible: Boolean = true,
) {
    val g = LocalGlassColors.current
    Row(
        modifier = modifier
            .height(40.dp)
            // 菜单展开期间保留布局位置，但让按钮隐藏：面板从这个矩形展开，相当于按钮本身变成了菜单。
            .graphicsLayer { alpha = if (visible) 1f else 0f }
            .onGloballyPositioned { coordinates -> onBounds?.invoke(coordinates.boundsInWindow()) }
            .glassBackground(RoundedCornerShape(50), strong = true, elevation = 8.dp)
            .liquidClickable(shape = RoundedCornerShape(50), onClick = onClick)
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
 * 展示顺序菜单（我的收藏 / 我的歌单共用）：
 * - 传入 [anchor] 时走 2.2.0 的锚点玻璃弹出菜单（[GlassAnchoredMenu]）：从排序胶囊形变展开，
 *   选中某项立即生效并收起；倒序开关留在菜单内即时生效；
 * - 没有锚点时保留原来的居中玻璃对话框（兜底，带「完成」按钮）。
 *
 * 调用方需始终组合本函数并传入 `expanded`，这样收起动画结束时才会从组合树移除菜单。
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
    expanded: Boolean = true,
    anchor: Rect? = null,
    onMenuVisibilityChanged: ((Boolean) -> Unit)? = null,
) {
    if (anchor != null) {
        GlassAnchoredMenu(
            expanded = expanded,
            anchor = anchor,
            onDismiss = onDismiss,
            width = 250.dp,
            onVisibilityChanged = onMenuVisibilityChanged,
        ) {
            SortMenuContent(
                options = options,
                selected = selected,
                descending = descending,
                onSelect = onSelect,
                onDescendingChange = onDescendingChange,
                onDismiss = onDismiss,
                title = title,
                descendingHint = descendingHint,
            )
        }
    } else if (expanded) {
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
                                .liquidClickable(RoundedCornerShape(12.dp)) { onSelect(index) }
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
}

/**
 * 锚点菜单里的紧凑排序内容（参考只音 250dp 宽菜单：内容区留白 10dp、逐项可点、当前项高亮 + 对勾）。
 * 首次进入时内容由 [GlassAnchoredMenu] 统一淡入，这里负责排版与交互。
 */
@Composable
private fun SortMenuContent(
    options: List<SortOption>,
    selected: Int,
    descending: Boolean,
    onSelect: (Int) -> Unit,
    onDescendingChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    title: String,
    descendingHint: String,
) {
    val g = LocalGlassColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Text(
            text = title,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = g.inkSecondary),
            modifier = Modifier.padding(start = 12.dp, top = 2.dp, bottom = 4.dp),
        )
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isSelected) g.ink.copy(alpha = 0.07f) else Color.Transparent)
                    .liquidClickable(RoundedCornerShape(22.dp)) {
                        onSelect(index)
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.label,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = g.ink,
                        ),
                    )
                    Text(
                        text = option.desc,
                        style = TextStyle(fontSize = 10.5.sp, color = g.inkSecondary, lineHeight = 14.sp),
                        maxLines = 2,
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "当前排序",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Spacer(Modifier.size(18.dp))
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = g.inkSecondary.copy(alpha = 0.14f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "倒序",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                )
                Text(
                    text = descendingHint,
                    style = TextStyle(fontSize = 10.5.sp, color = g.inkSecondary, lineHeight = 14.sp),
                )
            }
            Switch(checked = descending, onCheckedChange = onDescendingChange)
        }
    }
}
