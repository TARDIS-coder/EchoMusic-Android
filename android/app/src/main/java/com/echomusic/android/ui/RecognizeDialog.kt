package com.echomusic.android.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.echomusic.android.EchoApp
import com.echomusic.android.core.Format
import com.echomusic.android.data.Song
import com.echomusic.android.player.AudioCapture
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.CoverImage
import com.echomusic.android.ui.components.PlayTriangle
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.GlassWindow
import com.echomusic.android.ui.theme.glassBackground
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class RecPhase { Idle, Listening, Matching, Found, NotFound, Failed }

/**
 * 听歌识曲：录 10 秒 8kHz 单声道 PCM → 上传识别 → 展示候选并播放。
 * 触发入口是主界面右上角的麦克风按钮。
 */
@Composable
fun RecognizeDialog(
    playback: PlaybackController,
    onDismiss: () -> Unit,
    onOpenPlayer: () -> Unit = {},
) {
    val context = LocalContext.current
    val repo = remember { (context.applicationContext as EchoApp).container.repo }
    val scope = rememberCoroutineScope()
    val g = LocalGlassColors.current

    var phase by remember { mutableStateOf(RecPhase.Idle) }
    var level by remember { mutableStateOf(0f) }
    var secondsLeft by remember { mutableIntStateOf(AudioCapture.RECORD_SECONDS) }
    var results by remember { mutableStateOf<List<Song>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun close() {
        job?.cancel()
        onDismiss()
    }

    fun start() {
        job?.cancel()
        error = null
        results = emptyList()
        level = 0f
        secondsLeft = AudioCapture.RECORD_SECONDS
        phase = RecPhase.Listening
        job = scope.launch {
            val pcm = try {
                AudioCapture.record(AudioCapture.RECORD_SECONDS) { lvl, left ->
                    level = lvl
                    secondsLeft = left
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                error = "没有麦克风权限，无法听歌识曲"
                phase = RecPhase.Failed
                return@launch
            } catch (e: Throwable) {
                error = Format.friendlyMessage(e)
                phase = RecPhase.Failed
                return@launch
            }
            if (pcm.isEmpty()) {
                error = "没有录到有效声音"
                phase = RecPhase.Failed
                return@launch
            }
            phase = RecPhase.Matching
            runCatching { repo.recognize(pcm) }
                .onSuccess { list ->
                    results = list
                    phase = if (list.isEmpty()) RecPhase.NotFound else RecPhase.Found
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    error = Format.friendlyMessage(e)
                    phase = RecPhase.Failed
                }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            start()
        } else {
            error = "需要麦克风权限才能听歌识曲"
            phase = RecPhase.Failed
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) start() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    DisposableEffect(Unit) {
        onDispose { job?.cancel() }
    }

    val listening = phase == RecPhase.Listening
    val busy = listening || phase == RecPhase.Matching
    val status = when (phase) {
        RecPhase.Idle -> "准备麦克风中…"
        RecPhase.Listening -> "正在聆听… 还有 ${secondsLeft} 秒"
        RecPhase.Matching -> "正在识别…"
        RecPhase.Found -> "识别到 ${results.size} 首，点一首播放"
        RecPhase.NotFound -> "没听出来，靠近声源再试一次"
        RecPhase.Failed -> error ?: "识别失败"
    }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // 弹窗是独立 Window，取不到主界面的背景层：套一层自绘背景，玻璃仍走当前质感
        GlassWindow {
            Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .glassBackground(RoundedCornerShape(22.dp), strong = true, elevation = 18.dp)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "听歌识曲",
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = g.ink),
                )
                Spacer(Modifier.height(12.dp))
                MicPulse(active = busy, level = level)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = status,
                    style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = g.inkSecondary),
                    textAlign = TextAlign.Center,
                )
                if (phase == RecPhase.Found) {
                    Spacer(Modifier.height(12.dp))
                    results.take(3).forEachIndexed { idx, song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .glassBackground(RoundedCornerShape(12.dp), elevation = 4.dp)
                                .focusRing(RoundedCornerShape(12.dp))
                                .clickable {
                                    playback.playAll(results, idx, "recognize")
                                    close()
                                    onOpenPlayer()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CoverImage(song.coverUrl, Modifier.size(38.dp), RoundedCornerShape(9.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.name,
                                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = g.ink),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.singer.ifBlank { "未知歌手" },
                                    style = TextStyle(fontSize = 10.5.sp, color = g.inkSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            PlayTriangle(color = g.ink, size = 10.dp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassActionChip(
                        text = "关闭",
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = { close() },
                    )
                    GlassActionChip(
                        text = if (busy) "正在听…" else if (phase == RecPhase.Idle) "开始识别" else "再听一次",
                        primary = true,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        onClick = { start() },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun MicPulse(active: Boolean, level: Float) {
    val g = LocalGlassColors.current
    val transition = rememberInfiniteTransition(label = "mic-pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1200, easing = LinearEasing)),
        label = "mic-pulse-value",
    )
    Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (active) {
            Canvas(modifier = Modifier.size(96.dp)) {
                val maxR = size.minDimension / 2f
                // 外圈扩散
                drawCircle(
                    color = g.ink.copy(alpha = 0.16f * (1f - pulse)),
                    radius = maxR * (0.52f + 0.48f * pulse),
                )
                // 内圈跟随电平
                drawCircle(
                    color = g.ink.copy(alpha = 0.10f),
                    radius = maxR * (0.5f + 0.35f * level.coerceIn(0f, 1f)),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(g.glassBgLight)
                .border(1.5.dp, g.glassBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = g.ink,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun GlassActionChip(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .glassBackground(shape, strong = primary, light = !primary, elevation = 6.dp)
            .focusRing(shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
                color = if (enabled) g.ink else g.ink.copy(alpha = 0.45f),
            ),
            maxLines = 1,
        )
    }
}
