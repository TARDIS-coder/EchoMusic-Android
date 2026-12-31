package com.echomusic.android.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.echomusic.android.EchoApp
import com.echomusic.android.R
import com.echomusic.android.core.Format
import com.echomusic.android.data.ImportedPlaylist
import com.echomusic.android.data.LocalPlaylist
import com.echomusic.android.data.PlaylistImporter
import com.echomusic.android.data.Session
import kotlinx.coroutines.launch
import com.echomusic.android.ui.components.GlassPanel
import com.echomusic.android.ui.components.AnimeQuoteCard
import com.echomusic.android.ui.components.GlassButton
import com.echomusic.android.ui.components.GlassPage
import com.echomusic.android.ui.components.GlassTextField
import com.echomusic.android.ui.components.LocalPageTopInset
import com.echomusic.android.ui.theme.LocalAnime
import androidx.compose.foundation.layout.PaddingValues

/** 外部歌单导入页：解析链接 → 酷狗曲库匹配 → 保存为本地歌单。 */
@Composable
fun ImportScreen(
    onBack: () -> Unit,
    onImported: (LocalPlaylist) -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { (context.applicationContext as EchoApp).container.repo }
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var stage by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(0 to 0) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ImportedPlaylist?>(null) }
    val detected = remember(input) { PlaylistImporter.detectPlatform(input) }

    val startImport = {
        if (input.isNotBlank() && !busy) {
            busy = true
            error = null
            result = null
            progress = 0 to 0
            stage = "正在解析歌单…"
            scope.launch {
                val outcome = runCatching {
                    repo.importPlaylist(input, null) { done, total ->
                        scope.launch {
                            progress = done to total
                            stage = "正在导入 $done/$total"
                        }
                    }
                }
                outcome.onSuccess { imported ->
                    Session.addLocalPlaylist(imported.playlist)
                    result = imported
                    stage = ""
                }.onFailure {
                    error = Format.friendlyMessage(it)
                    stage = ""
                }
                busy = false
            }
        }
    }

    GlassPage(title = "导入外部歌单", onBack = onBack) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = LocalPageTopInset.current),
            ) {
                if (LocalAnime.current) {
                    AnimeQuoteCard(
                        art = R.drawable.anime_silver_maid,
                        quote = "把别的平台的歌单带回来，喜欢的声音一首都不想落下。",
                        speaker = "白猫日和 · 歌单搬家",
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Text(
                    text = "粘贴网易云音乐 / QQ音乐 / 酷狗音乐的歌单分享链接或歌单 ID。" +
                        "应用会读取歌单曲目，在酷狗曲库中匹配后保存为本地歌单（最多 ${PlaylistImporter.MAX_TRACKS} 首）。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "酷我 / 汽水 / Spotify / Apple Music 暂不支持。酷狗歌单需要包含 collection_ 的 ID。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(16.dp))
                GlassTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        error = null
                        result = null
                    },
                    label = { Text("歌单链接 / ID") },
                    placeholder = { Text("https://music.163.com/playlist?id=…") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                )
                if (input.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "识别为：${detected?.label ?: "未识别到来源平台"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (detected != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
                GlassButton(
                    onClick = startImport,
                    enabled = !busy && input.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (busy) "导入中…" else "开始导入")
                }
                if (busy) {
                    Spacer(Modifier.height(14.dp))
                    val total = progress.second
                    if (total > 0) {
                        LinearProgressIndicator(
                            progress = { progress.first.toFloat() / total.toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stage,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                val imported = result
                if (imported != null) {
                    Spacer(Modifier.height(16.dp))
                    GlassPanel(contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "导入完成",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = imported.playlist.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "来源：${imported.playlist.platform} · 匹配 ${imported.matched}/${imported.total} 首",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                    GlassButton(
                        onClick = { onImported(imported.playlist) },
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("查看歌单")
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
    }
}
