package com.echomusic.android.player

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Visualizer
import android.os.Build
import android.provider.Settings
import com.echomusic.android.data.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.hypot

data class AudioFxState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bandFreqs: List<Int> = emptyList(),
    val bandLevels: List<Float> = emptyList(),
    val minDb: Float = -15f,
    val maxDb: Float = 15f,
    val bass: Float = 0f,
    val loudness: Float = 0f,
    val spectrumOn: Boolean = false,
    val spectrumSupported: Boolean = true,
    val spectrum: List<Float> = emptyList(),
)

enum class OutputKind(val label: String) {
    BUILTIN_SPEAKER("扬声器"),
    BUILTIN_EARPIECE("听筒"),
    WIRED_HEADPHONES("有线耳机"),
    WIRED_HEADSET("有线耳麦"),
    BLUETOOTH("蓝牙设备"),
    HDMI("HDMI"),
    USB("USB 音频"),
    LINE_ANALOG("模拟线路"),
    LINE_DIGITAL("数字线路"),
    OTHER("其他设备"),
}

data class OutputDevice(val id: Int, val name: String, val kind: OutputKind, val active: Boolean)

/**
 * 音频增强：均衡器 / 低音增强 / 响度增强 / 实时频谱（实验）。
 *
 * 所有 [android.media.audiofx.AudioEffect] 相关调用都做了 try/catch —— ROM 差异很大，
 * 不支持时静默降级为「不可用」，不影响播放。作用对象是 [PlaybackService] 中 ExoPlayer 的
 * audioSessionId（通过 AudioListener 回调传入），与服务处于同一进程，故用单例共享。
 */
object AudioFx {
    private val _state = MutableStateFlow(AudioFxState())
    val state: StateFlow<AudioFxState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudness: LoudnessEnhancer? = null
    private var visualizer: Visualizer? = null

    private var sessionId: Int = 0
    private const val SPECTRUM_BARS = 28

    /** 在 Session 初始化之后调用，恢复上次的开关状态。 */
    fun init() {
        _state.update {
            it.copy(
                enabled = Session.audioFxEnabled,
                preset = EqPreset.fromName(Session.audioFxPreset),
                bass = Session.audioFxBass,
                loudness = Session.audioFxLoudness,
                spectrumOn = Session.audioFxSpectrum,
            )
        }
    }

    /** 数据导入后重新读取 Session 中的音效参数，并立即应用到已经连接的音效实例。 */
    fun reloadFromSession() {
        val preset = EqPreset.fromName(Session.audioFxPreset)
        _state.update {
            it.copy(
                enabled = Session.audioFxEnabled,
                preset = preset,
                bass = Session.audioFxBass,
                loudness = Session.audioFxLoudness,
                spectrumOn = Session.audioFxSpectrum,
                bandLevels = if (preset == EqPreset.CUSTOM) Session.audioFxBands() else it.bandLevels,
            )
        }
        applyAll()
        if (_state.value.spectrumOn) startVisualizer() else stopVisualizer()
    }

    /** PlaybackService 在拿到 audioSessionId 时调用。 */
    fun attach(id: Int) {
        if (id <= 0) return
        if (id == sessionId && _state.value.available) {
            applyAll()
            return
        }
        releaseEffects()
        sessionId = id
        val eq = runCatching { Equalizer(0, id) }.getOrNull()
        if (eq == null) {
            _state.update { it.copy(available = false) }
            return
        }
        equalizer = eq
        bassBoost = runCatching { BassBoost(0, id) }.getOrNull()
        loudness = runCatching { LoudnessEnhancer(id) }.getOrNull()

        val count = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0)
        val range = runCatching { eq.bandLevelRange }.getOrNull()
        val minDb = (range?.getOrNull(0)?.toInt() ?: -1500) / 100f
        val maxDb = (range?.getOrNull(1)?.toInt() ?: 1500) / 100f
        val freqs = (0 until count).map { band ->
            runCatching { eq.getCenterFreq(band.toShort()) / 1000 }.getOrDefault(0)
        }
        _state.update {
            it.copy(
                available = count > 0,
                bandFreqs = freqs,
                bandLevels = List(count) { 0f },
                minDb = minDb,
                maxDb = maxDb,
            )
        }
        applyAll()
        if (_state.value.spectrumOn) startVisualizer() else stopVisualizer()
    }

    fun setEnabled(enabled: Boolean) {
        Session.audioFxEnabled = enabled
        _state.update { it.copy(enabled = enabled) }
        applyAll()
    }

    fun setPreset(preset: EqPreset) {
        Session.audioFxPreset = preset.name
        if (preset == EqPreset.CUSTOM) {
            _state.update { it.copy(preset = preset, bandLevels = Session.audioFxBands()) }
        } else {
            _state.update { it.copy(preset = preset) }
        }
        applyAll()
    }

    /** 手动拖动某个频段 → 自动切到「自定义」。 */
    fun setBand(index: Int, db: Float) {
        val s = _state.value
        if (index !in s.bandLevels.indices) return
        val clamped = EqPreset.clampDb(db, s.minDb, s.maxDb)
        val levels = s.bandLevels.toMutableList().also { it[index] = clamped }
        Session.audioFxPreset = EqPreset.CUSTOM.name
        Session.saveAudioFxBands(levels)
        _state.update { it.copy(preset = EqPreset.CUSTOM, bandLevels = levels) }
        applyEqualizer()
    }

    fun setBass(value: Float) {
        val v = value.coerceIn(0f, 1f)
        Session.audioFxBass = v
        _state.update { it.copy(bass = v) }
        applyBass()
    }

    fun setLoudness(value: Float) {
        val v = value.coerceIn(0f, 1f)
        Session.audioFxLoudness = v
        _state.update { it.copy(loudness = v) }
        applyLoudness()
    }

    /** 开启/关闭实时频谱（需要 RECORD_AUDIO 权限，调用方负责申请）。 */
    fun setSpectrum(on: Boolean) {
        Session.audioFxSpectrum = on
        _state.update { it.copy(spectrumOn = on, spectrum = if (on) it.spectrum else emptyList()) }
        if (on) startVisualizer() else stopVisualizer()
    }

    private fun applyAll() {
        applyEqualizer()
        applyBass()
        applyLoudness()
    }

    private fun applyEqualizer() {
        val eq = equalizer ?: return
        val s = _state.value
        runCatching {
            eq.enabled = s.enabled && s.available
            if (!s.enabled) return@runCatching
            for (i in 0 until eq.numberOfBands.toInt()) {
                val freq = s.bandFreqs.getOrNull(i) ?: 0
                val target = if (s.preset == EqPreset.CUSTOM) {
                    s.bandLevels.getOrNull(i) ?: 0f
                } else {
                    EqPreset.gainDb(s.preset, freq)
                }
                val db = EqPreset.clampDb(target, s.minDb, s.maxDb)
                eq.setBandLevel(i.toShort(), (db * 100).toInt().toShort())
            }
        }
    }

    private fun applyBass() {
        val b = bassBoost ?: return
        val s = _state.value
        runCatching {
            b.enabled = s.enabled && s.bass > 0.001f
            if (b.enabled) b.setStrength((s.bass.coerceIn(0f, 1f) * 1000).toInt().toShort())
        }
    }

    private fun applyLoudness() {
        val l = loudness ?: return
        val s = _state.value
        runCatching {
            l.enabled = s.enabled && s.loudness > 0.001f
            if (l.enabled) l.setTargetGain((s.loudness.coerceIn(0f, 1f) * 1000).toInt())
        }
    }

    private fun startVisualizer() {
        if (sessionId <= 0) return
        if (visualizer != null) return
        val v = runCatching { Visualizer(sessionId) }.getOrNull()
        if (v == null) {
            _state.update { it.copy(spectrumSupported = false, spectrumOn = false) }
            return
        }
        val captureSize = runCatching {
            Visualizer.getCaptureSizeRange()[1].coerceAtMost(512)
        }.getOrDefault(512)
        val ok = runCatching {
            v.captureSize = captureSize
            val rate = (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(5000)
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (fft == null || fft.isEmpty()) return
                        _state.update { it.copy(spectrum = fftToBars(fft, SPECTRUM_BARS)) }
                    }
                },
                rate,
                false,
                true,
            )
            v.enabled = true
        }
        if (ok.isFailure) {
            runCatching { v.release() }
            _state.update { it.copy(spectrumSupported = false, spectrumOn = false) }
            return
        }
        visualizer = v
        _state.update { it.copy(spectrumSupported = true) }
    }

    private fun stopVisualizer() {
        val v = visualizer ?: return
        visualizer = null
        runCatching { v.enabled = false }
        runCatching { v.release() }
        _state.update { it.copy(spectrum = emptyList()) }
    }

    private fun releaseEffects() {
        runCatching { stopVisualizer() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bassBoost = null
        loudness = null
    }

    /** 服务退出时释放底层 effect。 */
    fun detach() {
        releaseEffects()
        sessionId = 0
        _state.update { it.copy(available = false, bandFreqs = emptyList(), bandLevels = emptyList(), spectrum = emptyList()) }
    }
}

/** 把 Visualizer 的 FFT 字节流（real/imag 交替，取值 -128~127）折算成 0..1 的柱子。 */
fun fftToBars(fft: ByteArray, bars: Int): List<Float> {
    if (bars <= 0 || fft.isEmpty()) return emptyList()
    val bins = fft.size / 2
    if (bins <= 1) return List(bars) { 0f }
    val out = ArrayList<Float>(bars)
    for (i in 0 until bars) {
        // 近似对数分布：低频段占更多柱子，符合人耳听感
        val start = ((bins - 1) * Math.pow(i.toDouble() / bars, 2.0)).toInt().coerceIn(1, bins - 1)
        val end = ((bins - 1) * Math.pow((i + 1).toDouble() / bars, 2.0)).toInt()
            .coerceAtLeast(start + 1).coerceAtMost(bins)
        var sum = 0.0
        for (b in start until end) {
            val re = fft[b * 2].toInt().toDouble()
            val im = fft[b * 2 + 1].toInt().toDouble()
            sum += hypot(re, im)
        }
        val mag = sum / (end - start) / 128.0
        out.add(mag.coerceIn(0.0, 1.0).toFloat())
    }
    return out
}

/** 当前系统的音频输出设备列表（内置/蓝牙/HDMI/USB 等）。 */
object AudioOutputs {
    @Suppress("DEPRECATION")
    fun list(context: Context): List<OutputDevice> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptyList()
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull() ?: return emptyList()
        val active = activeOutputIds(am)
        return devices.map { d ->
            OutputDevice(
                id = d.id,
                name = runCatching { d.productName?.toString().orEmpty() }.getOrDefault("").ifBlank { kindLabel(d.type) },
                kind = kindOf(d.type),
                active = active.contains(d.type),
            )
        }.sortedWith(compareByDescending<OutputDevice> { it.active }.thenBy { it.kind.ordinal })
    }

    /** 当前媒体正在使用的输出类型集合（API 23+ 可用 AudioManager.getDevices 对比，简化处理）。 */
    @Suppress("DEPRECATION")
    private fun activeOutputIds(am: AudioManager): Set<Int> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return emptySet()
        val out = HashSet<Int>()
        // API 31+ 推荐 getAudioDevicesForAttributes；旧版本用已废弃的 getDevices 判断当前路由
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val attrs = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                am.getAudioDevicesForAttributes(attrs).forEach { out.add(it.type) }
            }
        }
        if (out.isEmpty()) {
            // 没有可用路由信息时退化为「扬声器 / 已连接的有线耳机」
            if (am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }) {
                out.add(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
            } else {
                out.add(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
            }
        }
        return out
    }

    private fun kindOf(type: Int): OutputKind = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> OutputKind.BUILTIN_SPEAKER
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> OutputKind.BUILTIN_EARPIECE
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> OutputKind.WIRED_HEADPHONES
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> OutputKind.WIRED_HEADSET
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        26 /* TYPE_BLE_SPEAKER */,
        27 /* TYPE_BLE_HEADSET */,
        30 /* TYPE_BLE_BROADCAST */,
        -> OutputKind.BLUETOOTH
        AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> OutputKind.HDMI
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY -> OutputKind.USB
        AudioDeviceInfo.TYPE_LINE_ANALOG -> OutputKind.LINE_ANALOG
        AudioDeviceInfo.TYPE_LINE_DIGITAL -> OutputKind.LINE_DIGITAL
        else -> OutputKind.OTHER
    }

    private fun kindLabel(type: Int): String = kindOf(type).label

    /** 打开系统的「声音」设置页（用于切换输出设备/蓝牙）。 */
    fun openSoundSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
