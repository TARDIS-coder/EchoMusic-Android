package com.echomusic.android.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.core.Share
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Session
import com.echomusic.android.data.SessionInfo
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.AnimeTitleFont
import com.echomusic.android.ui.components.WinterMark
import com.echomusic.android.ui.components.GlassSceneScaffold
import com.echomusic.android.ui.components.LocalBottomContentInset
import com.echomusic.android.ui.components.PlayTriangle
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.components.liquidClickable
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.echomusic.android.R
import com.echomusic.android.ui.theme.LocalAnime
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.WinterTheme
import com.echomusic.android.ui.theme.AnimeTheme

/**
 * 「我的」页：按参考设计（我的页面.html）用 Compose 原生重绘 ——
 * 玻璃顶栏（扳手=设置）→ 资料卡（背景条 + 悬挂头像 + 听歌时长 + VIP 徽标 + 登录行）→
 * 最近播放卡（点击进入「最近播放」二级页）+ 状态卡（登录/会员状态 + 听歌时长统计开关）→ 听歌时长柱状图 →
 * 横向功能卡（音乐云盘）→ 细条列表（本地歌曲 / 导入外部歌单 / 关于此软件 / 支持我们）。
 * 我的收藏 / 我的歌单已移到「收藏」页（[FavoritesScreen] 的分段），播放历史移到了 [RecentPlayScreen]。
 */
@Composable
fun MineScreen(
    playback: PlaybackController,
    repo: MusicRepository,
    onOpenRecent: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenImport: () -> Unit = {},
    onOpenLocal: () -> Unit = {},
    onOpenCloud: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
) {
    val context = LocalContext.current
    val session by Session.info.collectAsStateWithLifecycle()
    val listenVersion by Session.listenVersion.collectAsStateWithLifecycle()

    var statEnabled by remember { mutableStateOf(Session.listenStatsEnabled) }

    val buckets = remember(listenVersion) { Session.todayBuckets() }
    val todaySeconds = buckets.sum()
    val anime = LocalAnime.current

    GlassSceneScaffold(
        overlay = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            ) {
                MineTopBar(onOpenSettings)
            }
        },
        content = { topInset ->
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset + 14.dp,
            bottom = 28.dp + LocalBottomContentInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ProfileCard(
                session = session,
                todayMinutes = todaySeconds / 60,
                onClick = onOpenAccount,
            )
        }
        if (anime) {
            item {
                AnimeQuoteCard(
                    art = R.drawable.anime_silver_maid,
                    quote = "今天的歌单，也要和你一起填满。",
                    speaker = "白猫日和",
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().height(108.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RecentPlayCard(onClick = onOpenRecent, modifier = Modifier.weight(0.36f))
                StatusCard(
                    session = session,
                    statEnabled = statEnabled,
                    onStatChange = {
                        statEnabled = it
                        Session.listenStatsEnabled = it
                        playback.notify(if (it) "已开启听歌时长统计" else "已关闭听歌时长统计")
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item { ListeningChartCard(buckets = buckets) }
        item {
            WideActionCard(
                title = "音乐云盘",
                desc = "我上传到酷狗云盘的音乐（需登录）",
                action = "查看",
                onClick = onOpenCloud,
            )
        }
        item {
            ThinListCard(
                icon = Icons.Rounded.MusicNote,
                text = "本地歌曲（导入手机里的音频）",
                onClick = onOpenLocal,
            )
        }
        item {
            ThinListCard(
                icon = Icons.Rounded.Info,
                text = "导入外部歌单",
                onClick = onOpenImport,
            )
        }
        item {
            ThinListCard(
                icon = Icons.Rounded.Info,
                text = "关于此软件",
                onClick = onOpenAbout,
            )
        }
        item {
            ThinListCard(
                icon = Icons.Rounded.FavoriteBorder,
                text = "支持我们就是给予我们最大的鼓励",
                onClick = {
                    Share.shareText(
                        context,
                        "我在用 Frostune 听歌 —— 一个简约的第三方酷狗概念版播放器（开源学习项目）。",
                    )
                },
            )
        }
    }
        },
    )
}

// ==================== 顶栏 ====================

@Composable
private fun MineTopBar(onSettings: () -> Unit) {
    val g = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .height(54.dp)
            .glassBackground(RoundedCornerShape(27.dp), elevation = 10.dp)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalAnime.current) {
            Image(
                painter = painterResource(R.drawable.anime_silver_maid),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(AnimeTheme.Paper),
            )
            Spacer(Modifier.width(10.dp))
        }
        if (LocalWinter.current) {
            WinterMark(size = 22.dp, color = WinterTheme.IceDeep, strokeWidth = 1.8.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = "我的",
            style = TextStyle(
                fontSize = if (LocalAnime.current) 21.sp else 19.sp,
                fontFamily = if (LocalAnime.current) AnimeTitleFont else null,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                color = g.ink,
            ),
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .focusRing(CircleShape)
                .clickable(onClick = onSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = "设置",
                tint = g.ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ==================== 资料卡 ====================

@Composable
private fun ProfileCard(
    session: SessionInfo,
    todayMinutes: Int,
    onClick: () -> Unit,
) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(26.dp)
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassBackground(shape, elevation = 12.dp)
                .liquidClickable(shape, onClick = onClick),
        ) {
            // 背景条：登录后优先展示酷狗账号的背景图，没拿到就用主题色渐变兜底
            ProfileCover(session = session)
            Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(g.ink.copy(alpha = 0.55f)))
            // 下半部分：左让出头像，右边放昵称/听歌时长
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 102.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (session.loggedIn) session.nickname.ifBlank { "酷狗用户 ${session.userid}" } else "未登录",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = g.ink),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (todayMinutes > 0) "听歌时长 ${todayMinutes} 分钟" else "听歌时长 ---",
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                VipBadge(vip = session.vipType > 0)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (session.loggedIn) {
                            "UID ${session.userid} · 查看账号"
                        } else {
                            "点击登录 / 查看账号"
                        },
                        style = TextStyle(fontSize = 12.sp, color = g.ink.copy(alpha = 0.78f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = g.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        // 悬挂头像：压在背景条与下半部分的交界处（背景条 136dp 高，头像顶在 100dp）
        Box(
            modifier = Modifier
                .padding(start = 18.dp, top = 100.dp)
                .size(72.dp)
                .glassBackground(CircleShape, strong = true, elevation = 10.dp)
                .border(width = 1.5.dp, color = g.ink.copy(alpha = 0.8f), shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (session.loggedIn && session.avatar.isNotEmpty()) {
                CoverImage(
                    url = session.avatar,
                    modifier = Modifier.size(66.dp),
                    shape = CircleShape,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = g.ink,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

/**
 * 资料卡上半部分（背景条）：
 * 登录且拿到了酷狗账号背景图 → 铺满 [COVER_HEIGHT] 高并叠一层底部暗角，保证悬挂头像与昵称可读；
 * 没图（未登录 / 接口没返回）→ 主题色渐变 + 提示文案。
 *
 * 1.18.3：背景条由 90dp 加高到 136dp，酷狗背景图能多露出近一半（原来是 90dp 的扁条，
 * `ContentScale.Crop` 下只剩中间一条），悬挂头像的位置随之从 54dp 下移到 100dp。
 */
private val COVER_HEIGHT = 136.dp

@Composable
private fun ProfileCover(session: SessionInfo) {
    val g = LocalGlassColors.current
    val hasBg = session.loggedIn && session.background.isNotEmpty()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(COVER_HEIGHT)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.62f),
                        g.aurora[0].copy(alpha = 0.38f),
                        g.aurora[1].copy(alpha = 0.30f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (hasBg) {
            AsyncImage(
                model = session.background,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.06f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.16f),
                                Color.Black.copy(alpha = 0.46f),
                            ),
                        ),
                    ),
            )
        } else if (LocalAnime.current) {
            Image(
                painter = painterResource(R.drawable.anime_grey_poster),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f),
                            ),
                        ),
                ),
            )
        } else if (LocalWinter.current) {
            // 冬日：没有账号背景图时用雪地插画作资料卡封面
            Image(
                painter = painterResource(R.drawable.anime_blue_snow),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent,
                                Color(0xFFF2F9FF).copy(alpha = 0.55f),
                            ),
                        ),
                    ),
            )
        } else {
            Text(
                text = if (session.loggedIn) "已登录，资料与歌单同步自酷狗账号（暂无背景图）" else "登录同步酷狗用户的背景图",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun VipBadge(vip: Boolean) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .glassBackground(shape, light = true, elevation = 0.dp)
            .border(width = 1.5.dp, color = g.ink.copy(alpha = 0.8f), shape = shape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = if (vip) "VIP 已开通" else "VIP 未开通",
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = g.ink),
        )
    }
}

// ==================== 最近播放卡 ====================

@Composable
private fun RecentPlayCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxHeight()
            .glassBackground(shape, elevation = 10.dp)
            .liquidClickable(shape, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "最近",
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp, color = g.ink),
            )
            Text(
                text = "播放",
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp, color = g.ink),
            )
        }
        PlayTriangle(color = g.ink, size = 20.dp)
    }
}

// ==================== 状态卡 ====================

@Composable
private fun StatusCard(
    session: SessionInfo,
    statEnabled: Boolean,
    onStatChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .glassBackground(shape, elevation = 10.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = g.ink,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (session.loggedIn) "登录：已登录" else "登录：未登录",
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (session.vipType > 0) "会员：已开通" else "会员：未开通",
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "听歌时长统计",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TinySwitch(checked = statEnabled, onChange = onStatChange)
        }
    }
}

/** 参考设计里的胶囊开关（墨色描边 + 墨色圆点）。 */
@Composable
private fun TinySwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val g = LocalGlassColors.current
    val knobOffset by animateDpAsState(if (checked) 16.dp else 0.dp, label = "knob")
    Box(
        modifier = Modifier
            .size(width = 38.dp, height = 22.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked) g.ink.copy(alpha = 0.18f) else g.glassBgLight)
            .border(1.5.dp, g.ink, RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(start = knobOffset)
                .size(14.dp)
                .clip(CircleShape)
                .background(g.ink),
        )
    }
}

// ==================== 听歌时长柱状图 ====================

@Composable
private fun ListeningChartCard(buckets: IntArray) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(20.dp)
    var showPm by remember { mutableStateOf(false) }
    val totalMinutes = buckets.sum() / 60
    val maxValue = (buckets.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassBackground(shape, elevation = 10.dp)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "听歌时长",
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = g.ink),
            )
            Spacer(Modifier.width(10.dp))
            AmpPill(showPm = showPm, onToggle = { showPm = !showPm })
            Spacer(Modifier.weight(1f))
            Text(
                text = if (totalMinutes > 0) "今天一共听了 $totalMinutes 分钟" else "今天还没听歌",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(106.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            for (i in 0 until buckets.size) {
                val seconds = buckets[i]
                val minutes = seconds / 60
                val fraction = seconds.toFloat() / maxValue
                val highlighted = if (showPm) i >= 6 else i < 6
                val alpha = if (highlighted) 1f else 0.4f
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (minutes > 0) {
                        Text(
                            text = "${minutes}分钟",
                            style = TextStyle(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = g.ink.copy(alpha = alpha),
                            ),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    if (seconds > 0) {
                        val h = (94f * fraction).coerceAtLeast(8f)
                        val barShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        Box(
                            modifier = Modifier
                                .width(11.dp)
                                .height(h.dp)
                                .clip(barShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.88f * alpha + 0.1f),
                                            g.aurora[0].copy(alpha = 0.3f * alpha + 0.1f),
                                        ),
                                    ),
                                )
                                .border(1.5.dp, g.ink.copy(alpha = alpha), barShape),
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(g.ink.copy(alpha = 0.8f)),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            for (i in 0 until 12) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = "${i * 2}:00",
                        style = TextStyle(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = g.ink.copy(alpha = if ((if (showPm) i >= 6 else i < 6)) 0.85f else 0.4f),
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun AmpPill(showPm: Boolean, onToggle: () -> Unit) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(width = 34.dp, height = 24.dp)
            .glassBackground(shape, light = true, elevation = 0.dp)
            .border(1.5.dp, g.ink.copy(alpha = 0.85f), shape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "AM",
                style = TextStyle(
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = g.ink.copy(alpha = if (showPm) 0.4f else 1f),
                ),
            )
            Text(
                text = "PM",
                style = TextStyle(
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = g.ink.copy(alpha = if (showPm) 1f else 0.4f),
                ),
            )
        }
    }
}

// ==================== 横条卡片 / 细条列表 ====================

@Composable
private fun WideActionCard(
    title: String,
    desc: String,
    action: String,
    onClick: () -> Unit,
) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassBackground(shape, elevation = 10.dp)
            .liquidClickable(shape, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = g.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = desc,
                style = TextStyle(fontSize = 12.sp, color = g.ink.copy(alpha = 0.82f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = action,
            style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
            maxLines = 1,
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = g.ink,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ThinListCard(icon: ImageVector, text: String, onClick: () -> Unit) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .glassBackground(shape, elevation = 8.dp)
            .liquidClickable(shape, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = g.ink,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = g.ink,
            modifier = Modifier.size(20.dp),
        )
    }
}
