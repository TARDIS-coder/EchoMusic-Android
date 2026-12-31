package com.echomusic.android.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.echomusic.android.core.Format
import com.echomusic.android.data.MusicRepository
import com.echomusic.android.data.QrKey
import com.echomusic.android.data.Session
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.GlassOutlinedButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.GlassWindow

/**
 * 酷狗扫码登录：请求二维码 → 展示 → 轮询扫码状态（0 过期 / 1 待扫码 / 2 待确认 / 4 成功）。
 */
@Composable
fun QrLoginDialog(repo: MusicRepository, onDismiss: () -> Unit) {
    var qr by remember { mutableStateOf<QrKey?>(null) }
    var status by remember { mutableStateOf("正在生成二维码…") }
    var failed by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(tick) {
        qr = null
        failed = false
        status = "正在生成二维码…"
        try {
            qr = repo.qrKey()
            status = "打开酷狗概念版 App 扫一扫"
        } catch (e: Exception) {
            failed = true
            status = Format.friendlyMessage(e)
        }
    }

    val key = qr?.key
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        while (isActive) {
            delay(2000)
            val r = runCatching { repo.qrCheck(key) }.getOrNull() ?: continue
            when (r.status) {
                0 -> {
                    failed = true
                    status = "二维码已过期，请点击刷新"
                    break
                }
                1 -> status = "打开酷狗概念版 App 扫一扫"
                2 -> status = "已扫码，请在手机上确认登录"
                4 -> {
                    Session.login(r.token, r.userid, r.vipType, r.nickname, r.avatar)
                    // 扫码返回的资料字段经常不全（头像 / 背景图），登录后再向 usercenter 补一次
                    status = "登录成功，正在同步资料…"
                    runCatching { repo.userDetail() }.getOrNull()?.let { p ->
                        Session.updateProfile(p.nickname, p.avatar, p.background, p.vipType)
                    }
                    status = "登录成功"
                    delay(400)
                    onDismiss()
                    break
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassWindow {
            Column(
                modifier = Modifier
                    .glassBackground(RoundedCornerShape(28.dp), strong = true, elevation = 18.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("扫码登录", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "登录后可播放会员歌曲、同步我的歌单",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                val bitmap = remember(qr?.img) { qr?.img?.let { decodeQrImage(it) } }
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .background(Color.White, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        bitmap != null -> Image(
                            bitmap = bitmap,
                            contentDescription = "登录二维码",
                            modifier = Modifier.size(200.dp),
                        )
                        failed -> Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF9A8F80),
                            modifier = Modifier.size(40.dp),
                        )
                        else -> CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassOutlinedButton(onClick = { tick++ }, shape = RoundedCornerShape(50)) {
                        Text("刷新二维码")
                    }
                GlassButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                        Text("关闭")
                    }
                }
            }
        }
    }
}

private fun decodeQrImage(dataUrl: String): ImageBitmap? = try {
    val base64 = dataUrl.substringAfter("base64,", dataUrl)
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
} catch (e: Exception) {
    null
}
