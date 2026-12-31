package com.echomusic.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echomusic.android.R
import com.echomusic.android.data.Song
import com.echomusic.android.ui.theme.AnimeTheme
import com.echomusic.android.ui.theme.glassBackground

/** 白猫日和标题使用的衬线字体，标题更有轻小说 / 日系画报的味道。 */
val AnimeTitleFont: FontFamily = FontFamily.Serif

/** 全部 12 张角色插画（原 9 张 + 用户新提供的 3 张）。用于画集与页面头图轮换。 */
val ANIME_ARTWORKS: List<Int> = listOf(
    R.drawable.anime_grey_white_dress,
    R.drawable.anime_grey_bow,
    R.drawable.anime_blonde_maid,
    R.drawable.anime_grey_pawpin,
    R.drawable.anime_grey_full,
    R.drawable.anime_grey_poster,
    R.drawable.anime_blue_snow,
    R.drawable.anime_blonde_cat,
    R.drawable.anime_white_crystal,
    R.drawable.anime_purple_neko,
    R.drawable.anime_silver_maid,
    R.drawable.anime_blue_neko,
)

/** 画集/设置页展示用的短注释。 */
val ANIME_ART_LABELS: List<String> = listOf(
    "灰白裙 · 猫耳少女",
    "蓝蝴蝶结 · 灰卫衣",
    "女仆装 · 金发",
    "猫爪发夹 · 灰卫衣",
    "灰卫衣 · 全幅立绘",
    "灰卫衣 · 海报",
    "雪地蓝裙",
    "金发猫耳 · 森林",
    "白蓝水晶",
    "紫发猫耳 · 午睡",
    "银发女仆 · 教室",
    "蓝发猫耳 · 猫玩偶",
)

/**
 * 为每个二级页面挑一张合适的角色头图。未知标题（歌手名 / 歌单名等动态标题）
 * 走稳定的标题哈希，保证每次进入同一页面看到的都是同一张图。
 */
@DrawableRes
fun animePageArt(title: String): Int = when {
    title.startsWith("关于") -> R.drawable.anime_silver_maid
    title.startsWith("账号") -> R.drawable.anime_blue_neko
    title.startsWith("专辑") -> R.drawable.anime_purple_neko
    title.startsWith("音乐云盘") -> R.drawable.anime_blue_neko
    title.startsWith("私人 FM") -> R.drawable.anime_purple_neko
    title.startsWith("导入外部歌单") -> R.drawable.anime_silver_maid
    title.startsWith("本地歌曲") -> R.drawable.anime_grey_pawpin
    title.startsWith("最近播放") -> R.drawable.anime_grey_full
    title.startsWith("歌曲详情") -> R.drawable.anime_grey_bow
    title.startsWith("版本时间线") -> R.drawable.anime_blue_neko
    title.startsWith("检查更新") -> R.drawable.anime_silver_maid
    title.startsWith("设置") -> R.drawable.anime_grey_white_dress
    title.startsWith("评论") -> R.drawable.anime_grey_bow
    else -> ANIME_ARTWORKS[(title.hashCode() and 0x7fffffff) % ANIME_ARTWORKS.size]
}

/**
 * 白猫日和的二级页面头图：
 * 圆角大插画 + 左侧奶白渐变遮罩 + 标题 / 副标题 + 返回与右侧操作。
 * 它替代旧版的小玻璃顶栏，是「每个页面都有二次元角色」的入口。
 */
@Composable
fun AnimePageHero(
    @DrawableRes art: Int,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp,
    tag: String = "WHITE CAT DAYS",
    onBack: (() -> Unit)? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backDescription: String = "返回",
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(height)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(AnimeTheme.BluePale, AnimeTheme.LavenderPale, AnimeTheme.PinkPale),
                ),
            )
            .border(1.dp, AnimeTheme.Card.copy(alpha = 0.85f), shape),
    ) {
        Image(
            painter = painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.62f),
        )
        // 左侧奶白蒙层：让标题在任何插画上都清楚
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        0f to AnimeTheme.Paper.copy(alpha = 0.98f),
                        0.38f to AnimeTheme.Paper.copy(alpha = 0.92f),
                        0.66f to AnimeTheme.Paper.copy(alpha = 0.30f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AnimeTheme.Card.copy(alpha = 0.90f))
                    .border(1.dp, AnimeTheme.Line, CircleShape)
                    .focusRing(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = backIcon,
                    contentDescription = backDescription,
                    tint = AnimeTheme.Ink,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (trailing != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp, top = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AnimeTheme.Card.copy(alpha = 0.86f))
                    .border(1.dp, AnimeTheme.Line, RoundedCornerShape(50))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .fillMaxWidth(0.68f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(AnimeTheme.BlueDeep, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(9.dp),
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = tag,
                    style = TextStyle(
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimeTheme.BlueDeep,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = AnimeTitleFont,
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = AnimeTheme.Ink,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 10.5.sp, lineHeight = 14.sp, color = AnimeTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 日和风的小标签（奶白纸底 + 雾蓝描边 + 猫爪）。 */
@Composable
fun AnimePill(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = AnimeTheme.Card,
    contentColor: Color = AnimeTheme.BlueDark,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, AnimeTheme.Line.copy(alpha = 0.9f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Pets,
            contentDescription = null,
            tint = contentColor.copy(alpha = 0.8f),
            modifier = Modifier.size(11.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = TextStyle(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, color = contentColor),
            maxLines = 1,
        )
    }
}

/** 关于页的插画墙：横向滑动的相片卡，把 12 张图全部展示出来。 */
@Composable
fun AnimeArtGalleryRow(
    modifier: Modifier = Modifier,
    artworks: List<Int> = ANIME_ARTWORKS,
    labels: List<String> = ANIME_ART_LABELS,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(artworks.indices.toList(), key = { artworks[it] }) { i ->
            Column(modifier = Modifier.width(132.dp)) {
                AnimeArtCard(
                    art = artworks[i],
                    modifier = Modifier.size(width = 132.dp, height = 184.dp),
                    contentDescription = labels.getOrNull(i),
                    frame = 5.dp,
                    shape = RoundedCornerShape(22.dp),
                    showPaw = i % 3 == 0,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = labels.getOrNull(i).orEmpty(),
                    style = TextStyle(fontSize = 10.sp, lineHeight = 13.sp, color = AnimeTheme.InkSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

/** 日和画报式引言卡：角色圆头像 + 对话气泡。给没有现成空态的页面增加角色存在感。 */
@Composable
fun AnimeQuoteCard(
    @DrawableRes art: Int,
    quote: String,
    speaker: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AnimeTheme.Card)
            .border(1.dp, AnimeTheme.Line, shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(AnimeTheme.BluePale)
                .border(2.dp, AnimeTheme.Card, CircleShape)
                .border(1.dp, AnimeTheme.Line, CircleShape),
        ) {
            Image(
                painter = painterResource(art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "「$quote」",
                style = TextStyle(
                    fontFamily = AnimeTitleFont,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AnimeTheme.Ink,
                ),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "— $speaker",
                style = TextStyle(fontSize = 10.sp, color = AnimeTheme.InkSecondary),
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Rounded.Pets,
            contentDescription = null,
            tint = AnimeTheme.Pink.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 白猫日和的小标题（画报式）：英文副标 + 衬线中文标题，与 SectionHeader 配合使用。 */
@Composable
fun AnimeChapterTitle(
    title: String,
    eyebrow: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = eyebrow,
            style = TextStyle(
                fontSize = 9.sp,
                lineHeight = 11.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
                color = AnimeTheme.BlueDeep,
            ),
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = AnimeTitleFont,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = AnimeTheme.Ink,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 很小的描边胶囊（用于封面角标 / 数量）。 */
@Composable
fun AnimeMiniTag(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = AnimeTheme.Card.copy(alpha = 0.92f),
    contentColor: Color = AnimeTheme.BlueDark,
) {
    Text(
        text = text,
        style = TextStyle(fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = contentColor),
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/**
 * 白猫日和的歌曲画报卡：大封面 + 歌名 / 歌手 + 收藏 / 移除。
 * 它不是旧的横条 SongRow，而是用于「收藏 / 云盘 / 本地 / 最近播放」的双列卡片。
 */
@Composable
fun AnimeSongCard(
    song: Song,
    index: Int,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFavorite: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .glassBackground(
                shape,
                strong = isCurrent,
                light = !isCurrent,
                elevation = if (isCurrent) 8.dp else 4.dp,
            )
            .liquidClickable(shape = shape, onClick = onClick)
            .padding(8.dp),
    ) {
        Box {
            CoverImage(
                url = song.coverUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                shape = RoundedCornerShape(16.dp),
            )
            AnimeMiniTag(
                text = (index + 1).toString().padStart(2, '0'),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.34f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "当前歌曲",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = song.name,
            style = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = AnimeTheme.Ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = song.singer.ifBlank { "未知歌手" },
            style = TextStyle(fontSize = 10.5.sp, lineHeight = 14.sp, color = AnimeTheme.InkSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Pets,
                contentDescription = null,
                tint = AnimeTheme.BlueDeep.copy(alpha = 0.65f),
                modifier = Modifier.size(11.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = if (isCurrent) "当前歌曲" else "点击播放",
                style = TextStyle(fontSize = 9.5.sp, color = AnimeTheme.BlueDark),
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (onFavorite != null) {
                IconButton(
                    onClick = onFavorite,
                    modifier = Modifier.size(28.dp).focusRing(CircleShape, 1.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "取消收藏" else "收藏",
                        tint = if (isFavorite) AnimeTheme.Pink else AnimeTheme.InkFaint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(28.dp).focusRing(CircleShape, 1.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RemoveCircleOutline,
                        contentDescription = "移除",
                        tint = AnimeTheme.InkFaint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * 白猫日和的歌曲双列网格。列表页面可放一个整行宽的 [header] / [footer]。
 */
@Composable
fun AnimeSongGrid(
    songs: List<Song>,
    currentId: String?,
    favorites: List<Song>,
    onClick: (Int) -> Unit,
    onFavorite: (Song) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    onRemove: ((Song) -> Unit)? = null,
) {
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toHashSet() }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxWidth().fillMaxHeight(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (header != null) {
            item(key = "anime-grid-header", span = { GridItemSpan(maxLineSpan) }) { header() }
        }
        itemsIndexed(songs, key = { i, song -> "anime-song-$i-${song.id}" }) { i, song ->
            AnimeSongCard(
                song = song,
                index = i,
                isCurrent = currentId == song.id,
                isFavorite = song.id in favoriteIds,
                onClick = { onClick(i) },
                onFavorite = { onFavorite(song) },
                onRemove = onRemove?.let { remove -> { remove(song) } },
            )
        }
        if (footer != null) {
            item(key = "anime-grid-footer", span = { GridItemSpan(maxLineSpan) }) { footer() }
        }
    }
}
