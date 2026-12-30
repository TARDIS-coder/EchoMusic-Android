package com.echomusic.android.core

import java.io.ByteArrayOutputStream

/** 宽松的 Base64 解码器：忽略空白、换行与非法字符，缺少 '=' 填充也能解出。 */
object B64 {
    private val TABLE = IntArray(128) { -1 }.apply {
        for (i in 0..25) {
            this[65 + i] = i
            this[97 + i] = i + 26
        }
        for (i in 0..9) this[48 + i] = 52 + i
        this[43] = 62
        this[47] = 63
    }

    fun decode(text: String): ByteArray {
        val out = ByteArrayOutputStream(text.length * 3 / 4)
        var buffer = 0
        var bits = 0
        for (ch in text) {
            val code = ch.code
            if (code >= 128) continue
            val value = TABLE[code]
            if (value < 0) continue
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }

    fun decodeUtf8(text: String): String = String(decode(text), Charsets.UTF_8)
}
