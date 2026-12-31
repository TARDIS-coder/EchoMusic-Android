package com.echomusic.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.BuildConfig
import com.echomusic.android.R
import com.echomusic.android.core.AppTimeline
import com.echomusic.android.core.TimelineEntry
import com.echomusic.android.core.UpdateProgress
import com.echomusic.android.data.LegacyInstallState
import com.echomusic.android.data.LegacyInstaller
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.focusRing
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassBackground
import com.echomusic.android.ui.theme.LocalAnime

/**
 * 软件时间线（关于 → 版本时间线）：按版本从新到旧列出 Frostune（原 EchoMusic Android）历代版本，
 * 包括没在 GitHub 上发布过的内部版本（只显示更新要点），以及发布过的版本（可「体验此版本」）。
 *
 * 「体验此版本」= 从 GitHub Release 下载该版本 APK → 本地改包名（`com.echomusic.android.v<versionCode>`）
 * 并重签 → 调起系统安装器，可与当前版本同时安装（新旧共存），详见 [LegacyInstaller] / [com.echomusic.android.data.ApkRepackager]。
 */
@Composable
fun TimelineScreen(playback: PlaybackController, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by LegacyInstaller.state.collectAsStateWithLifecycle()
    val entries = remember { AppTimeline.entries }
    val currentCode = BuildConfig.VERSION_CODE
    val g = LocalGlassColors.current

    GlassPage(title = "版本时间线", onBack = onBack, subtitle = "共 ${entries.size} 个版本") {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp + LocalPageTopInset.current, bottom = 28.dp),
        ) {
            if (LocalAnime.current) {
                AnimeQuoteCard(
                    art = R.drawable.anime_blue_neko,
                    quote = "从第一首歌到现在，每一次更新都是一段新的日和。",
                    speaker = "白猫日和 · 版本时间线",
                )
                Spacer(Modifier.height(12.dp))
            }
            Text(
                text = "从 1.0.0 到 ${BuildConfig.VERSION_NAME} 的历代版本。圆点亮起的版本在 GitHub 上发过 Release，" +
                    "可以点「体验此版本」下载：本机会把它改成独立包名（com.echomusic.android.v<版本号>）并重新签名后安装，" +
                    "所以能和当前版本同时装在手机上；首次需允许「安装未知应用」。",
                style = MaterialTheme.typography.bodySmall,
                color = g.inkSecondary,
            )
            Spacer(Modifier.height(12.dp))
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                entries.forEachIndexed { index, entry ->
                    TimelineRow(
                        entry = entry,
                        isLast = index == entries.lastIndex,
                        currentCode = currentCode,
                        state = state,
                        busy = LegacyInstaller.isBusy,
                        onTry = {
                            when (val s = state) {
                                is LegacyInstallState.Downloading -> {
                                    if (s.versionCode == entry.versionCode) {
                                        LegacyInstaller.cancel()
                                        playback.notify("已取消下载 ${entry.versionName}")
                                    }
                                }
                                is LegacyInstallState.Preparing -> Unit
                                is LegacyInstallState.Ready -> {
                                    val file = java.io.File(s.path)
                                    if (s.versionCode == entry.versionCode) {
                                        if (!file.exists()) {
                                            LegacyInstaller.clearFailure()
                                            LegacyInstaller.start(context, entry)
                                        } else if (LegacyInstaller.installReady(context, file)) {
                                            playback.notify("已调起系统安装器")
                                        } else {
                                            playback.notify("安装器没能打开，请稍后重试")
                                        }
                                    }
                                }
                                is LegacyInstallState.Failed -> {
                                    LegacyInstaller.clearFailure()
                                    LegacyInstaller.start(context, entry)
                                    playback.notify("开始下载 ${entry.versionName}")
                                }
                                LegacyInstallState.Idle -> {
                                    LegacyInstaller.start(context, entry)
                                    playback.notify("开始下载 ${entry.versionName}")
                                }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "内部版本（没在 GitHub 发布过的）只保留更新要点，没有可下载的安装包；" +
                    "旧版体验包用完可以像普通应用一样卸载。",
                style = MaterialTheme.typography.labelSmall,
                color = g.inkSecondary.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun TimelineRow(
    entry: TimelineEntry,
    isLast: Boolean,
    currentCode: Int,
    state: LegacyInstallState,
    busy: Boolean,
    onTry: () -> Unit,
) {
    val g = LocalGlassColors.current
    val accent = MaterialTheme.colorScheme.primary
    val dotColor = if (entry.releasedOnGithub) accent else g.inkSecondary.copy(alpha = 0.45f)
    val mine = when (state) {
        is LegacyInstallState.Downloading -> state.versionCode == entry.versionCode
        is LegacyInstallState.Preparing -> state.versionCode == entry.versionCode
        is LegacyInstallState.Ready -> state.versionCode == entry.versionCode
        is LegacyInstallState.Failed -> state.versionCode == entry.versionCode
        LegacyInstallState.Idle -> false
    }
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(bottom = if (isLast) 0.dp else 18.dp)
        .then(
            if (isLast) Modifier else Modifier.drawBehind {
                // 时间轴竖线：从圆点下方一点一直画到本行底部（接到下一行）
                val x = 5.dp.toPx()
                val top = 22.dp.toPx()
                drawLine(
                    color = g.track,
                    start = Offset(x, top),
                    end = Offset(x, size.height),
                    strokeWidth = 1.5.dp.toPx(),
                )
            },
        )
    Row(modifier = rowModifier) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "v${entry.versionName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = g.ink,
                )
                Spacer(Modifier.width(8.dp))
                Badge(if (entry.releasedOnGithub) "GitHub 已发布" else "内部版本", active = entry.releasedOnGithub)
                if (entry.versionCode == currentCode) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "当前版本",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                if (entry.date != null) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = entry.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = g.inkSecondary.copy(alpha = 0.75f),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                color = g.ink,
            )
            entry.highlights.forEach { line ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "· $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.inkSecondary,
                )
            }
            if (entry.releasedOnGithub && entry.versionCode != currentCode) {
                Spacer(Modifier.height(8.dp))
                LegacyAction(
                    entry = entry,
                    state = state,
                    mine = mine,
                    busy = busy,
                    onTry = onTry,
                )
            }
        }
    }
}

@Composable
private fun Badge(text: String, active: Boolean) {
    val g = LocalGlassColors.current
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) accent.copy(alpha = 0.16f) else g.inkSecondary.copy(alpha = 0.12f),
            )
            .padding(horizontal = 7.dp, vertical = 1.5.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accent else g.inkSecondary,
        )
    }
}

@Composable
private fun LegacyAction(
    entry: TimelineEntry,
    state: LegacyInstallState,
    mine: Boolean,
    busy: Boolean,
    onTry: () -> Unit,
) {
    val g = LocalGlassColors.current
    val accent = MaterialTheme.colorScheme.primary
    when {
        mine && state is LegacyInstallState.Downloading -> Column {
            val total = state.total
            val fraction = UpdateProgress.percent(state.downloaded, total)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActionPill(
                    text = "下载中 ${UpdateProgress.label(state.downloaded, total)} · 点击取消",
                    enabled = true,
                    onClick = onTry,
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(g.ink.copy(alpha = 0.10f)),
            ) {
                val fill = (fraction?.toFloat() ?: 6f) / 100f
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill.coerceIn(0.02f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.85f)),
                )
            }
        }

        mine && state is LegacyInstallState.Preparing -> Column {
            Text(
                text = "正在改包名并重新签名…",
                style = MaterialTheme.typography.labelMedium,
                color = g.inkSecondary,
            )
        }

        mine && state is LegacyInstallState.Ready -> ActionPill(
            text = "正在调起系统安装器 · 没弹出点这里",
            enabled = true,
            onClick = onTry,
        )

        mine && state is LegacyInstallState.Failed -> Column {
            Text(
                text = state.message,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(6.dp))
            ActionPill(text = "重试", enabled = !busy, onClick = onTry)
        }

        else -> ActionPill(
            text = if (busy) "正在准备其它版本…" else "体验此版本",
            enabled = !busy,
            onClick = onTry,
        )
    }
}

@Composable
private fun ActionPill(text: String, enabled: Boolean, onClick: () -> Unit) {
    val g = LocalGlassColors.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .height(32.dp)
            .glassBackground(shape, elevation = 5.dp)
            .focusRing(shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) g.ink else g.inkSecondary.copy(alpha = 0.6f),
        )
    }
}
