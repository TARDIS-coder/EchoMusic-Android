package com.echomusic.android.ui

import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.imageLoader
import com.echomusic.android.BuildConfig
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.data.DataExporter
import com.echomusic.android.data.DataImporter
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.Quality
import com.echomusic.android.data.Session
import com.echomusic.android.data.ThemeMode
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassDialog
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.GlassSegmentedTabs
import com.echomusic.android.ui.components.liquidClickable
import com.echomusic.android.ui.theme.LocalWinter
import com.echomusic.android.ui.theme.LocalAnime
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** 设置页：默认音质、主题、内容与存储、账号、关于入口。 */
@OptIn(coil.annotation.ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    playback: PlaybackController,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenLocal: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
) {
    val context = LocalContext.current
    val quality by Session.qualityFlow.collectAsStateWithLifecycle()
    val themeMode by Session.themeModeFlow.collectAsStateWithLifecycle()
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    val session by Session.info.collectAsStateWithLifecycle()
    val speed by Session.speedFlow.collectAsStateWithLifecycle()
    val fadeEnabled by Session.fadeEnabledFlow.collectAsStateWithLifecycle()
    val resumeEnabled by Session.resumeEnabledFlow.collectAsStateWithLifecycle()
    val volume by Session.volumeFlow.collectAsStateWithLifecycle()
    var showQuality by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<DataImporter.ParsedBackup?>(null) }
    var importBusy by remember { mutableStateOf(false) }

    var category by rememberSaveable { mutableStateOf(SettingsCategory.Play) }
    val exportScope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            exportScope.launch {
                try {
                    val bytes = DataExporter.export(context, uri)
                    playback.notify("数据已导出（${(bytes + 1023) / 1024} KB）")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    playback.notify("导出失败：${Format.friendlyMessage(e)}")
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            exportScope.launch {
                importBusy = true
                try {
                    pendingBackup = DataImporter.read(context, uri)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    playback.notify("导入失败：${Format.friendlyMessage(e)}")
                } finally {
                    importBusy = false
                }
            }
        }
    }

    GlassPage(title = "设置", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            // 悬浮玻璃顶栏让位
            Spacer(Modifier.height(LocalPageTopInset.current))

            if (LocalAnime.current) {
                AnimeQuoteCard(
                    art = R.drawable.anime_grey_white_dress,
                    quote = "挑一盏喜欢的颜色，把这里布置成你的日和。",
                    speaker = "白猫日和 · 设置",
                )
                Spacer(Modifier.height(12.dp))
            }

            // 分类切换：播放 / 外观 / 内容 / 账号 / 关于
            GlassSegmentedTabs(
                labels = SettingsCategory.entries.map { it.label },
                selected = category.ordinal,
                onSelect = { category = SettingsCategory.entries[it] },
                elevation = 6.dp,
            )
            AnimatedContent(
                targetState = category,
                transitionSpec = {
                    val dir = if (targetState.ordinal >= initialState.ordinal) 1f else -1f
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { (it * 0.14f * dir).toInt() }) togetherWith
                        (fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { (-it * 0.10f * dir).toInt() })
                },
                label = "settings-category",
            ) { cat ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp),
                ) {
                    when (cat) {
                        SettingsCategory.Play -> {
                            SettingsCard {
                                SettingRow(
                                    title = "默认音质",
                                    value = "${quality.label}（${qualityHint(quality)}）",
                                    onClick = { showQuality = true },
                                    showChevron = true,
                                )
                                SettingRow(
                                    title = "播放倍速",
                                    value = speedLabel(speed),
                                    subtitle = "播放页底部也可以快速切换",
                                    onClick = { showSpeed = true },
                                    showChevron = true,
                                )
                                SettingSwitchRow(
                                    title = "淡入淡出",
                                    subtitle = "播放、暂停与切歌时平滑过渡音量",
                                    checked = fadeEnabled,
                                    onCheckedChange = {
                                        Session.fadeEnabled = it
                                        playback.notify(if (it) "已开启淡入淡出" else "已关闭淡入淡出")
                                    },
                                )
                                SettingSwitchRow(
                                    title = "断点续播",
                                    subtitle = "记住每首歌的播放进度，再次播放时接着听",
                                    checked = resumeEnabled,
                                    onCheckedChange = {
                                        Session.resumeEnabled = it
                                        playback.notify(if (it) "已开启断点续播" else "已关闭断点续播")
                                    },
                                )
                                VolumeRow(
                                    volume = volume,
                                    onVolume = { playback.setVolume(it) },
                                    onCommit = { playback.notify("应用内音量 ${(Session.appVolume * 100).toInt()}%") },
                                )
                                SettingRow(
                                    title = "清除续播记录",
                                    subtitle = "删除所有歌曲的断点位置与队列快照",
                                    onClick = {
                                        Session.clearResumePositions()
                                        playback.notify("续播记录已清除")
                                    },
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            AudioFxSettingsSection(playback)
                        }

                        SettingsCategory.Appearance -> {
                            SettingsCard {
                                SettingRow(
                                    title = "主题",
                                    value = themeMode.label,
                                    subtitle = if (appTheme != AppTheme.DEFAULT) {
                                        "由「${appTheme.label}」接管；切回「默认」后可调整明暗主题与主题色"
                                    } else {
                                        "决定日常明暗；主题色在下方单独选择"
                                    },
                                    onClick = if (appTheme == AppTheme.DEFAULT) ({ showTheme = true }) else null,
                                    showChevron = appTheme == AppTheme.DEFAULT,
                                )
                                ThemeColorSettingRow()
                                PureThemeColorSettingRow()
                            }
                            Spacer(Modifier.height(14.dp))
                            SettingsCard {
                                AppThemeShowcase()
                            }
                            Spacer(Modifier.height(14.dp))
                            SettingsCard {
                                GlassStyleSettingRow()
                                NavBarStyleSettingRow()
                            }
                        }

                        SettingsCategory.Content -> {
                            SettingsCard {
                                SettingRow(
                                    title = "本地歌曲",
                                    subtitle = "导入手机里的音频文件，离线播放",
                                    onClick = onOpenLocal,
                                    showChevron = true,
                                )
                                SettingRow(
                                    title = "导入外部歌单",
                                    subtitle = "网易云音乐 / QQ音乐 / 酷狗",
                                    onClick = onOpenImport,
                                    showChevron = true,
                                )
                                SettingRow(
                                    title = "导出数据",
                                    subtitle = "导出收藏、歌单、历史与偏好设置（不含登录凭证），保存为 JSON 备份",
                                    onClick = { exportLauncher.launch(DataExporter.suggestedFileName()) },
                                    showChevron = true,
                                )
                                SettingRow(
                                    title = "导入数据",
                                    subtitle = if (importBusy) {
                                        "正在读取备份…"
                                    } else {
                                        "从 Frostune JSON 备份恢复收藏、歌单、历史、续播与偏好（不含登录凭证）"
                                    },
                                    onClick = if (importBusy) null else {
                                        { importLauncher.launch(arrayOf("*/*")) }
                                    },
                                    showChevron = !importBusy,
                                )
                                SettingRow(
                                    title = "清空搜索历史",
                                    onClick = {
                                        Session.clearSearchHistory()
                                        playback.notify("搜索历史已清空")
                                    },
                                )
                                SettingRow(
                                    title = "清空播放历史",
                                    onClick = {
                                        playback.clearHistory()
                                        playback.notify("播放历史已清空")
                                    },
                                )
                                SettingRow(
                                    title = "清除图片缓存",
                                    subtitle = "释放封面占用的内存与磁盘缓存",
                                    onClick = {
                                        runCatching {
                                            val loader = context.imageLoader
                                            loader.memoryCache?.clear()
                                            loader.diskCache?.clear()
                                        }
                                        playback.notify("图片缓存已清除")
                                    },
                                )
                            }
                        }

                        SettingsCategory.Account -> {
                            SettingsCard {
                                if (session.loggedIn) {
                                    SettingRow(
                                        title = session.nickname.ifBlank { "酷狗用户 ${session.userid}" },
                                        subtitle = "UID ${session.userid} · 已登录",
                                        value = "退出登录",
                                        onClick = {
                                            Session.logout()
                                            playback.notify("已退出登录")
                                        },
                                    )
                                } else {
                                    SettingRow(
                                        title = "未登录",
                                        subtitle = "在「我的」页面扫码登录酷狗账号",
                                    )
                                }
                            }
                        }

                        SettingsCategory.About -> {
                            SettingsCard {
                                SettingRow(
                                    title = "关于 Frostune",
                                    value = "版本 ${BuildConfig.VERSION_NAME}",
                                    onClick = onOpenAbout,
                                    showChevron = true,
                                )
                                UpdateCheckRow(onOpenUpdate = onOpenUpdate)
                                SettingRow(
                                    title = "版本时间线",
                                    subtitle = "历代版本与更新要点，可下载体验 GitHub 上发布过的旧版本",
                                    onClick = onOpenTimeline,
                                    showChevron = true,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }

    if (showQuality) {
        OptionDialog(
            title = "默认音质",
            options = Quality.entries.toList(),
            selected = quality,
            label = { "${it.label}（${qualityHint(it)}）" },
            onSelect = {
                Session.quality = it
                showQuality = false
                playback.notify("默认音质已设为「${it.label}」，下一首生效")
            },
            onDismiss = { showQuality = false },
        )
    }
    if (showTheme) {
        OptionDialog(
            title = "主题",
            options = ThemeMode.entries.toList(),
            selected = themeMode,
            label = { it.label },
            onSelect = {
                Session.themeMode = it
                showTheme = false
            },
            onDismiss = { showTheme = false },
        )
    }
    if (showSpeed) {
        OptionDialog(
            title = "播放倍速",
            options = SPEEDS,
            selected = SPEEDS.firstOrNull { kotlin.math.abs(it - speed) < 0.001f } ?: 1f,
            label = { speedLabel(it) },
            onSelect = {
                playback.setSpeed(it)
                showSpeed = false
                playback.notify("播放倍速：${speedLabel(it)}")
            },
            onDismiss = { showSpeed = false },
        )
    }

    pendingBackup?.let { backup ->
        val s = backup.summary
        GlassDialog(
            onDismissRequest = { if (!importBusy) pendingBackup = null },
            title = { Text("导入数据") },
            text = {
                Column {
                    Text("来源：Frostune ${backup.sourceAppVersion} · ${backup.exportedAt}")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "将覆盖当前本地数据：收藏 ${s.favorites} 首、历史 ${s.history} 首、" +
                            "搜索历史 ${s.searchHistory} 条、本地/导入歌单 ${s.localPlaylists} 个、" +
                            "本地歌曲 ${s.localSongs} 首、续播位置 ${s.resumePositions} 条、" +
                            "FM 不喜欢 ${s.fmDisliked} 条。",
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "偏好与音效设置${if (s.hasListeningStats) "、听歌时长" else ""}也会恢复。" +
                            "登录状态与酷狗 token 不会恢复；若当前已登录同一账号，只会同步昵称、头像等显示资料。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !importBusy,
                    onClick = {
                        importBusy = true
                        exportScope.launch {
                            try {
                                DataImporter.apply(context, backup, playback)
                                pendingBackup = null
                                playback.notify(
                                    "导入完成：收藏 ${s.favorites} 首、历史 ${s.history} 首、" +
                                        "歌单 ${s.localPlaylists} 个",
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                playback.notify("导入失败：${Format.friendlyMessage(e)}")
                            } finally {
                                importBusy = false
                            }
                        }
                    },
                ) { Text(if (importBusy) "导入中…" else "导入并覆盖") }
            },
            dismissButton = {
                TextButton(enabled = !importBusy, onClick = { pendingBackup = null }) { Text("取消") }
            },
        )
    }
}

/** 设置页顶部分类的 5 个分组。 */
private enum class SettingsCategory(val label: String) {
    Play("播放"),
    Appearance("外观"),
    Content("内容"),
    Account("账号"),
    About("关于"),
}

val SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

fun speedLabel(speed: Float): String =
    if (kotlin.math.abs(speed - speed.toInt()) < 0.001f) "${speed.toInt()}.0x" else "${speed}x"

@Composable
internal fun SettingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidClickable(RoundedCornerShape(10.dp)) { onCheckedChange(!checked) }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }
}

@Composable
internal fun VolumeRow(volume: Float, onVolume: (Float) -> Unit, onCommit: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "应用内音量",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(volume * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = volume,
            onValueChange = onVolume,
            onValueChangeFinished = onCommit,
            valueRange = 0f..1f,
        )
        Text(
            text = "与系统媒体音量相乘生效；调低后所有歌曲都会变轻",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }
}

private fun qualityHint(q: Quality): String = when (q) {
    Quality.STANDARD -> "128k · MP3"
    Quality.HIGH -> "320k · MP3"
    Quality.LOSSLESS -> "FLAC"
    Quality.HIRES -> "FLAC 高解析"
}

@Composable
internal fun GroupTitle(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 冬日主题：分组标题前加一枚小雪花
        if (LocalWinter.current) {
            com.echomusic.android.ui.components.WinterMark(
                size = 12.dp,
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 1.15.dp,
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    GlassPanel(
        shape = RoundedCornerShape(22.dp),
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
internal fun SettingRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
) {
    val clickable = if (onClick != null) {
        Modifier.liquidClickable(RoundedCornerShape(10.dp), onClick = onClick)
    } else {
        Modifier
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickable)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!value.isNullOrBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (onClick != null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showChevron) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }
}

@Composable
internal fun <T> OptionDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidClickable(RoundedCornerShape(10.dp)) { onSelect(option) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = { onSelect(option) })
                        Text(text = label(option), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
