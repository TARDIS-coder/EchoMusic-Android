package com.echomusic.android.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echomusic.android.BuildConfig
import com.echomusic.android.core.Format
import com.echomusic.android.data.AppTheme
import com.echomusic.android.data.AppStyle
import com.echomusic.android.data.NavBarStyle
import com.echomusic.android.data.Session
import com.echomusic.android.data.ThemeColor
import com.echomusic.android.data.ThemeColorGroup
import com.echomusic.android.player.AudioFx
import com.echomusic.android.player.AudioOutputs
import com.echomusic.android.player.EqPreset
import com.echomusic.android.player.OutputDevice
import com.echomusic.android.player.PlaybackController
import com.echomusic.android.ui.components.GlassDialog
import com.echomusic.android.ui.components.liquidClickable
import com.echomusic.android.ui.theme.GlassTokens
import com.echomusic.android.ui.theme.LocalGlassColors
import com.echomusic.android.ui.theme.glassSeed
import com.echomusic.android.ui.theme.paletteForSeed
import com.echomusic.android.ui.theme.seed

private fun formatFreq(hz: Int): String = when {
    hz <= 0 -> "—"
    hz >= 1000 -> {
        val khz = hz / 1000.0
        if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else String.format(java.util.Locale.US, "%.1f kHz", khz)
    }
    else -> "$hz Hz"
}

/** 设置页「音频增强 + 输出设备」分组（B4）。 */
@Composable
fun AudioFxSettingsSection(playback: PlaybackController) {
    val fx by AudioFx.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPreset by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(listOf<OutputDevice>()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            AudioFx.setSpectrum(true)
            playback.notify("已开启实时频谱，播放时在播放页底部显示")
        } else {
            playback.notify("未授予录音权限，无法显示实时频谱")
        }
    }

    LaunchedEffect(Unit) { devices = AudioOutputs.list(context) }

    GroupTitle("音频增强")
    SettingsCard {
        SettingSwitchRow(
            title = "均衡器",
            subtitle = when {
                !fx.available -> "播放开始后可用；设备不支持时自动忽略"
                fx.enabled && fx.preset == EqPreset.CUSTOM -> "自定义 · ${fx.bandFreqs.size} 段"
                fx.enabled -> "预设：${fx.preset.label}"
                else -> "关闭"
            },
            checked = fx.enabled && fx.available,
            onCheckedChange = {
                AudioFx.setEnabled(it)
                playback.notify(if (it) "均衡器已开启" else "均衡器已关闭")
            },
        )
        if (fx.available) {
            SettingRow(
                title = "均衡器预设",
                value = fx.preset.label,
                subtitle = "预设增益按频段中心频率计算，拖动频段会自动切到「自定义」",
                onClick = { showPreset = true },
                showChevron = true,
            )
            if (fx.enabled) {
                fx.bandFreqs.forEachIndexed { index, freq ->
                    FxSliderRow(
                        title = formatFreq(freq),
                        value = fx.bandLevels.getOrElse(index) { 0f },
                        range = fx.minDb..fx.maxDb,
                        display = { String.format(java.util.Locale.US, "%+.1f dB", it) },
                        onChange = { AudioFx.setBand(index, it) },
                    )
                }
            }
        }
        FxSliderRow(
            title = "低音增强",
            value = fx.bass,
            range = 0f..1f,
            display = { "${(it * 100).toInt()}%" },
            onChange = { AudioFx.setBass(it) },
        )
        FxSliderRow(
            title = "响度增强",
            value = fx.loudness,
            range = 0f..1f,
            display = { "${(it * 100).toInt()}%" },
            onChange = { AudioFx.setLoudness(it) },
        )
        SettingSwitchRow(
            title = "实时频谱（实验）",
            subtitle = if (!fx.spectrumSupported) "当前设备不支持频谱采集，已自动关闭"
            else "播放页底部显示频谱柱；需要录音权限，ROM 兼容性差时会自动降级",
            checked = fx.spectrumOn && fx.spectrumSupported,
            onCheckedChange = { on ->
                when {
                    !on -> AudioFx.setSpectrum(false)
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED -> AudioFx.setSpectrum(true)
                    else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
        )
    }
    Spacer(Modifier.height(14.dp))

    GroupTitle("输出设备")
    SettingsCard {
        if (devices.isEmpty()) {
            SettingRow(title = "未获取到输出设备", subtitle = "系统没有上报音频输出路由")
        } else {
            devices.forEach { d ->
                SettingRow(
                    title = d.name.ifBlank { d.kind.label },
                    subtitle = d.kind.label,
                    value = if (d.active) "当前输出" else null,
                )
            }
        }
        SettingRow(
            title = "刷新设备列表",
            subtitle = "插拔耳机/蓝牙后点这里重新读取",
            onClick = { devices = AudioOutputs.list(context) },
        )
        SettingRow(
            title = "打开系统声音设置",
            subtitle = "切换蓝牙 / HDMI / USB 输出；Android 不支持位完美独占输出",
            onClick = { AudioOutputs.openSoundSettings(context) },
            showChevron = true,
        )
    }
    Spacer(Modifier.height(14.dp))

    if (showPreset) {
        OptionDialog(
            title = "均衡器预设",
            options = EqPreset.entries.filter { it != EqPreset.CUSTOM },
            selected = if (fx.preset == EqPreset.CUSTOM) EqPreset.FLAT else fx.preset,
            label = { it.label },
            onSelect = {
                AudioFx.setPreset(it)
                if (!fx.enabled) AudioFx.setEnabled(true)
                showPreset = false
                playback.notify("均衡器预设：${it.label}")
            },
            onDismiss = { showPreset = false },
        )
    }
}

@Composable
private fun FxSliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = display(value),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = LocalGlassColors.current.track,
            ),
        )
    }
}

/** 设置页「渐变主题色」行（原有 8 套多色相配色），选中立即生效。 */
@Composable
fun ThemeColorSettingRow() {
    val color by Session.themeColorFlow.collectAsStateWithLifecycle()
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    val locked = appTheme != AppTheme.DEFAULT
    val gradientActive = color.group == ThemeColorGroup.GRADIENT
    SettingRow(
        title = "渐变主题色",
        value = if (locked) "${appTheme.label}（接管）" else if (gradientActive) color.label else "未启用",
        subtitle = if (locked) {
            "${appTheme.label}应用主题自带固定配色；切回「默认」后恢复所选主题色"
        } else {
            "多色相渐变与彩色柔光，强调液态玻璃的流动感；与下方纯色主题独立"
        },
        onClick = if (locked) null else ({ show = true }),
        showChevron = !locked,
    )
    if (show && !locked) {
        GlassDialog(
            onDismissRequest = { show = false },
            title = { Text("渐变主题色") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ThemeColor.gradientColors.forEach { c ->
                        val preview = remember(c) {
                            if (c == ThemeColor.FROST) {
                                GlassTokens.Light.gradient
                            } else {
                                paletteForSeed(c.glassSeed ?: c.seed, dark = false).gradient
                            }
                        }
                        ThemeColorOptionRow(
                            color = c,
                            selected = c == color,
                            swatch = Brush.linearGradient(preview + preview.first()),
                            onClick = {
                                Session.themeColor = c
                                show = false
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("取消") } },
        )
    }
}

/** 设置页「纯色主题色」行：与渐变主题分开选择，纯白为默认。 */
@Composable
fun PureThemeColorSettingRow() {
    val color by Session.themeColorFlow.collectAsStateWithLifecycle()
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    val locked = appTheme != AppTheme.DEFAULT
    val solidActive = color.group == ThemeColorGroup.SOLID
    SettingRow(
        title = "纯色主题色",
        value = if (locked) "${appTheme.label}（接管）" else if (solidActive) color.label else "未启用",
        subtitle = if (locked) {
            "${appTheme.label}应用主题自带固定配色；切回「默认」后恢复所选主题色"
        } else {
            "整个背景只铺一块平涂纯色，无渐变、无极光光斑；纯白为默认，纯黑自动使用深色界面"
        },
        onClick = if (locked) null else ({ show = true }),
        showChevron = !locked,
    )
    if (show && !locked) {
        GlassDialog(
            onDismissRequest = { show = false },
            title = { Text("纯色主题色") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ThemeColor.solidColors.forEach { c ->
                        ThemeColorOptionRow(
                            color = c,
                            selected = c == color,
                            swatch = Brush.linearGradient(listOf(c.seed, c.seed)),
                            onClick = {
                                Session.themeColor = c
                                show = false
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun ThemeColorOptionRow(
    color: ThemeColor,
    selected: Boolean,
    swatch: Brush,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidClickable(shape = RoundedCornerShape(12.dp), onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(swatch)
                .clip(CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = color.label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        RadioButton(selected = selected, onClick = onClick)
    }
}

/** 设置页「界面质感」行：磨砂玻璃（默认）/ 液态玻璃（io.github.kyant0:backdrop）。 */
@Composable
fun GlassStyleSettingRow() {
    val style by Session.appStyleFlow.collectAsStateWithLifecycle()
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    val locked = appTheme != AppTheme.DEFAULT
    SettingRow(
        title = "界面质感",
        value = if (locked) "由应用主题接管" else style.label,
        subtitle = if (locked) "${appTheme.label}使用自己的界面材质，不再套用玻璃质感" else style.desc,
        onClick = if (locked) null else ({ show = true }),
        showChevron = !locked,
    )
    if (show && !locked) {
        GlassDialog(
            onDismissRequest = { show = false },
            title = { Text("界面质感") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AppStyle.entries.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Session.appStyle = s
                                    show = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = s.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RadioButton(
                                selected = s == style,
                                onClick = {
                                    Session.appStyle = s
                                    show = false
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("取消") } },
        )
    }
}

/** 底栏风格：液态玻璃底栏 / 原版磨砂玻璃导航条（与「界面质感」相互独立）。 */
@Composable
fun NavBarStyleSettingRow() {
    val style by Session.navBarStyleFlow.collectAsStateWithLifecycle()
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    val locked = appTheme != AppTheme.DEFAULT
    SettingRow(
        title = "底栏风格",
        value = if (locked) "由应用主题接管" else style.label,
        subtitle = if (locked) "${appTheme.label}使用自己的底部导航，不再套用玻璃底栏" else style.desc,
        onClick = if (locked) null else ({ show = true }),
        showChevron = !locked,
    )
    if (show && !locked) {
        GlassDialog(
            onDismissRequest = { show = false },
            title = { Text("底栏风格") },
            text = {
                Column {
                    NavBarStyle.entries.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Session.navBarStyle = s
                                    show = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = s.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RadioButton(
                                selected = s == style,
                                onClick = {
                                    Session.navBarStyle = s
                                    show = false
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("取消") } },
        )
    }
}

/** 设置页「应用主题」行：默认 / 冬日 / 白猫日和，选中即接管整套外观。 */
@Composable
fun AppThemeSettingRow() {
    val appTheme by Session.appThemeFlow.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    SettingRow(
        title = "应用主题",
        value = appTheme.label,
        subtitle = appTheme.desc,
        onClick = { show = true },
        showChevron = true,
    )
    if (show) {
        GlassDialog(
            onDismissRequest = { show = false },
            title = { Text("应用主题") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "应用主题是一套完整外观：选中后，主题色、界面质感、底栏风格由它接管；切回「默认」即可恢复普通外观设置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    AppTheme.entries.forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidClickable(RoundedCornerShape(12.dp)) {
                                    Session.appTheme = t
                                    show = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = t == appTheme,
                                onClick = {
                                    Session.appTheme = t
                                    show = false
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = t.desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("关闭") } },
        )
    }
}

/** 设置页「检查更新」行：点击进入独立的「检查更新」页（1.18.0，界面见 UpdateScreen）。 */
@Composable
fun UpdateCheckRow(onOpenUpdate: () -> Unit) {
    SettingRow(
        title = "检查更新",
        subtitle = "当前版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
        onClick = onOpenUpdate,
        showChevron = true,
    )
}
