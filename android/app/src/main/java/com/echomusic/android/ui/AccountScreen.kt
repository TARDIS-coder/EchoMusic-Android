package com.echomusic.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.echomusic.android.core.Format
import com.echomusic.android.R
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.Session
import com.echomusic.android.data.SessionInfo
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.GlassDialog
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.LocalAnime
import kotlinx.coroutines.launch

/**
 * 「我的」→ 账号 二级页：
 * 顶部是账号横幅（登录后优先展示酷狗账号的背景图，没有就用主题色渐变兜底）+ 头像 / 昵称 / UID / 会员标识，
 * 下面是账号信息与操作（刷新资料、扫码登录、退出登录）。
 * 扫码登录 / 退出登录从「我的」页搬到这一页。
 */
@Composable
fun AccountScreen(
    playback: PlaybackController,
    repo: MusicRepository,
    onBack: () -> Unit,
) {
    val session by Session.info.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var showLogin by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }

    suspend fun loadProfile(notify: Boolean) {
        if (busy || !Session.info.value.loggedIn) return
        busy = true
        runCatching { repo.userDetail() }
            .onSuccess { p ->
                if (p.nickname.isBlank() && p.avatar.isBlank() && p.background.isBlank()) {
                    if (notify) playback.notify("酷狗没有返回资料（可能登录已过期）")
                } else {
                    Session.updateProfile(p.nickname, p.avatar, p.background, p.vipType)
                    if (notify) playback.notify("账号资料已更新")
                }
            }
            .onFailure { if (notify) playback.notify(Format.friendlyMessage(it)) }
        busy = false
    }

    // 进入页面时自动补一次资料（头像 / 背景图）
    LaunchedEffect(session.loggedIn, session.userid) { loadProfile(notify = false) }

    GlassPage(title = "账号", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = LocalPageTopInset.current),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AccountBanner(
                session = session,
                busy = busy,
                onRefresh = { scope.launch { loadProfile(notify = true) } },
            )
            GlassPanel(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                if (session.loggedIn) {
                    SettingRow(
                        title = "昵称",
                        value = session.nickname.ifBlank { "酷狗用户 ${session.userid}" },
                    )
                    SettingRow(title = "UID", value = session.userid)
                    SettingRow(title = "会员", value = if (session.vipType > 0) "VIP 已开通" else "未开通")
                    SettingRow(
                        title = "刷新账号资料",
                        subtitle = "重新拉取昵称、头像与背景图",
                        onClick = { scope.launch { loadProfile(notify = true) } },
                        showChevron = true,
                    )
                    SettingRow(
                        title = "退出登录",
                        subtitle = "清掉本地登录态；本地收藏、播放历史与导入的歌单不受影响",
                        onClick = { showLogout = true },
                        showChevron = true,
                    )
                } else {
                    SettingRow(
                        title = "未登录",
                        subtitle = "扫码登录酷狗概念版，同步昵称、头像、背景图与我的歌单",
                    )
                    SettingRow(
                        title = "扫码登录",
                        onClick = { showLogin = true },
                        showChevron = true,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showLogin) {
        QrLoginDialog(repo, onDismiss = { showLogin = false })
    }

    if (showLogout) {
        GlassDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("退出登录") },
            text = { Text("退出后会清掉登录态：本地收藏、播放历史与导入的歌单不受影响，但无法再访问酷狗会员权益与你的酷狗歌单。") },
            confirmButton = {
                TextButton(onClick = {
                    Session.logout()
                    showLogout = false
                }) { Text("退出") }
            },
            dismissButton = { TextButton(onClick = { showLogout = false }) { Text("取消") } },
        )
    }
}

/** 账号横幅：酷狗背景图（没有则主题色渐变）+ 底部暗角 + 悬挂头像 / 昵称 / UID / VIP + 右上角刷新。 */
@Composable
private fun AccountBanner(
    session: SessionInfo,
    busy: Boolean,
    onRefresh: () -> Unit,
) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(26.dp)
    val hasBg = session.loggedIn && session.background.isNotEmpty()
    val onImage = if (hasBg) Color.White else g.ink

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.66f),
                        g.aurora[0].copy(alpha = 0.46f),
                        g.aurora[1].copy(alpha = 0.36f),
                    ),
                ),
            ),
    ) {
        if (hasBg) {
            AsyncImage(
                model = session.background,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.05f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.62f),
                            ),
                        ),
                    ),
            )
        } else if (LocalAnime.current) {
            Image(
                painter = painterResource(R.drawable.anime_blue_neko),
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
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.30f),
                                Color.White.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )
        } else {
            Text(
                text = if (session.loggedIn) "酷狗未返回背景图，先用主题色渐变" else "登录后同步酷狗用户的背景图",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = g.ink),
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // 右上角刷新
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(if (hasBg) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.42f))
                .focusRing(CircleShape)
                .clickable(enabled = !busy && session.loggedIn, onClick = onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = onImage,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "刷新账号资料",
                    tint = onImage,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 底部：头像 + 昵称 / UID / VIP
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                if (session.loggedIn && session.avatar.isNotEmpty()) {
                    CoverImage(
                        url = session.avatar,
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = onImage,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (session.loggedIn) session.nickname.ifBlank { "酷狗用户 ${session.userid}" } else "未登录",
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = onImage),
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (session.loggedIn) {
                        "UID ${session.userid} · ${if (session.vipType > 0) "VIP 已开通" else "VIP 未开通"}"
                    } else {
                        "登录后显示昵称与 UID"
                    },
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = onImage.copy(alpha = 0.86f)),
                    maxLines = 1,
                )
            }
        }
    }
}
