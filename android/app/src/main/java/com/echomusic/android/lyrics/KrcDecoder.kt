package com.echomusic.android.lyrics

import com.echomusic.android.core.B64
import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

/**
 * KRC 歌词解码：base64 → 去掉 4 字节 "krc1" 头 → 循环 XOR 密钥 → zlib 解压 → UTF-8 文本。
 * 算法与 KuGouMusicApi 的 decodeLyrics 一致。
 */
object KrcDecoder {
    private val KEY = intArrayOf(64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, 206, 210, 110, 105)

    /** 防御损坏数据导致解压体积异常。 */
    private const val MAX_OUTPUT = 4 * 1024 * 1024

    fun decodeBase64(base64: String): String? = decodeBytes(B64.decode(base64))

    fun decodeBytes(raw: ByteArray): String? {
        if (raw.size <= 4) return null
        return try {
            val body = ByteArray(raw.size - 4)
            for (i in body.indices) {
                body[i] = (raw[i + 4].toInt() xor KEY[i % KEY.size]).toByte()
            }
            val inflater = Inflater()
            try {
                inflater.setInput(body)
                val out = ByteArrayOutputStream(body.size * 2)
                val buf = ByteArray(4096)
                while (!inflater.finished()) {
                    val n = try {
                        inflater.inflate(buf)
                    } catch (e: java.util.zip.DataFormatException) {
                        return null
                    }
                    if (n > 0) {
                        out.write(buf, 0, n)
                        if (out.size() > MAX_OUTPUT) return null
                    } else if (inflater.needsInput() || inflater.needsDictionary()) {
                        return null
                    }
                }
                return String(out.toByteArray(), Charsets.UTF_8).ifBlank { null }
            } finally {
                inflater.end()
            }
        } catch (e: Exception) {
            null
        }
    }
}
