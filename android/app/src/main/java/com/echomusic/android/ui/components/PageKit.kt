package com.echomusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echomusic.android.ui.theme.glassBackground

/** 详情类页面的最大内容宽度（大屏居中，与主界面一致）。 */
val PAGE_MAX_WIDTH: Dp = 640.dp

/**
 * 统一页面顶栏：56dp 高 + 返回按钮（带遥控器焦点环）+ 标题 + 可选副标题 / 右侧操作。
 * 收敛了此前 About / Album / Artist / Cloud / Comments / Fm / Import / Settings / SongDetail / Playlist / RankList
 * 十一个页面里各自复制的 `Row { IconButton(ArrowBack) + Text(title) }`。
 */
@Composable
fun PageTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backDescription: String = "返回",
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.focusRing(CircleShape, 1.5.dp),
            ) {
                Icon(
                    imageVector = backIcon,
                    contentDescription = backDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Spacer(Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke(this)
    }
}

/**
 * 详情页统一外壳：居中 + 最大宽度 + 状态栏留白 + 顶栏，下面直接放内容。
 * 页面背景来自 AppRoot 统一铺的渐变（不在这里重复铺背景）。
 */
@Composable
fun GlassPage(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backDescription: String = "返回",
    trailing: (@Composable RowScope.() -> Unit)? = null,
    maxWidth: Dp = PAGE_MAX_WIDTH,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = modifier
                .widthIn(max = maxWidth)
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            PageTopBar(
                title = title,
                onBack = onBack,
                subtitle = subtitle,
                backIcon = backIcon,
                backDescription = backDescription,
                trailing = trailing,
            )
            content()
        }
    }
}

/**
 * 玻璃分段切换条（搜索类型 / 歌手页 tab）：胶囊玻璃底 + 选中项实心并染主题色。
 * 之前 SearchScreen 与 ArtistScreen 各自内联了一份一模一样的实现。
 */
@Composable
fun GlassSegmentedTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassBackground(RoundedCornerShape(50), elevation = elevation)
            .padding(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .focusRing(RoundedCornerShape(50), 1.dp)
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 统一的玻璃卡片容器：`glassBackground`（磨砂 / 液态随全局「界面质感」）+ 内边距。
 * 替代 AboutCard / InfoCard / SettingsCard 里各自包一层的 `Surface(color = Transparent)`。
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    strong: Boolean = false,
    light: Boolean = false,
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassBackground(shape, strong = strong, light = light, elevation = elevation)
            .padding(contentPadding),
        content = content,
    )
}
