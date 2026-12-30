package com.echomusic.android.player

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.sqrt

/**
 * 听歌识曲的录音采集：16bit 单声道 PCM。
 *
 * 采样率取 8000Hz —— 真实接口探测（ref/probe22.mjs）返回值里 `pcm_second ≈ ceil(bodyBytes / 16000)`，
 * 说明服务端按 8000Hz/16bit（每秒 16000 字节）来理解上传的 PCM。识别成功率仍需真机验证。
 */
object AudioCapture {
    const val SAMPLE_RATE = 8000
    const val RECORD_SECONDS = 10

    /**
     * 录 [seconds] 秒 PCM，返回原始字节（小端 16bit）。协程取消时立即停止并释放麦克风。
     * [onProgress] 回调当前电平（0..1，已做放大）与剩余秒数，用于界面动画。
     */
    @SuppressLint("MissingPermission")
    suspend fun record(
        seconds: Int = RECORD_SECONDS,
        onProgress: (level: Float, secondsLeft: Int) -> Unit = { _, _ -> },
    ): ByteArray = withContext(Dispatchers.IO) {
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferSize = maxOf(minBuffer, SAMPLE_RATE / 5 * 2 * 2)
        val record = AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            .setAudioFormat(format)
            .setBufferSizeInBytes(bufferSize)
            .build()
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { record.release() }
            throw IllegalStateException("麦克风不可用，无法开启录音")
        }

        val chunk = ShortArray((SAMPLE_RATE / 5).coerceAtLeast(800)) // 约 200ms 一块
        val target = SAMPLE_RATE * 2 * seconds
        val out = ByteArrayOutputStream(target)
        val started = SystemClock.elapsedRealtime()
        try {
            record.startRecording()
            while (isActive && out.size() < target) {
                val n = record.read(chunk, 0, chunk.size)
                if (n < 0) break
                if (n == 0) continue
                var sum = 0.0
                val bytes = ByteArray(n * 2)
                for (i in 0 until n) {
                    val v = chunk[i].toInt()
                    sum += v.toDouble() * v
                    bytes[i * 2] = (v and 0xFF).toByte()
                    bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
                }
                out.write(bytes)
                val rms = sqrt(sum / n) / 32768.0
                val left = ((seconds * 1000L - (SystemClock.elapsedRealtime() - started)) / 1000L).coerceAtLeast(0L)
                onProgress((rms * 4.0).coerceIn(0.0, 1.0).toFloat(), left.toInt())
            }
        } finally {
            runCatching { record.stop() }
            runCatching { record.release() }
        }
        out.toByteArray()
    }
}
