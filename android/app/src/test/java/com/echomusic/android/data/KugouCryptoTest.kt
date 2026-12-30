package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class KugouCryptoTest {
    @Test
    fun aesEncryptMatchesNodeVector() {
        // 向量由 ref/aes-vector.mjs 用同一算法（key=aes-128-cbc, key/iv 取 md5(口令) 前后 16 位）生成
        val plain = "{\"page\":1,\"pagesize\":30,\"getkmr\":1}"
        val expectedHex =
            "de5760385da3d8be0b5157dbdc02a5cde59316890aa96ee5abd3ae7ef85ad43f7840c3e706a8e5fef77e1e19a8699ca8"
        val bytes = KugouCrypto.aesEncrypt(plain, "abcdef")
        assertEquals(expectedHex, bytes.joinToString("") { "%02x".format(it) })
        assertEquals(plain, KugouCrypto.aesDecrypt(bytes, "abcdef"))
    }

    @Test
    fun aesRoundTripWithBase64Vector() {
        val b64 = "3ldgOF2j2L4LUVfb3AKlzeWTFokKqW7lq9Oufvha1D94QMPnBqjl/vd+HhmoaZyo"
        val plain = KugouCrypto.aesDecrypt(Base64.getDecoder().decode(b64), "abcdef")
        assertEquals("{\"page\":1,\"pagesize\":30,\"getkmr\":1}", plain)
    }

    @Test
    fun aesRoundTripWithRandomKey() {
        val key = KugouCrypto.randomAesKey()
        assertEquals(6, key.length)
        assertTrue(key.all { it in 'a'..'z' || it in '0'..'9' })
        val plain = "{\"data\":[{\"kv_id\":123,\"album_audio_id\":456}],\"中文\":\"测试\"}"
        val cipher = KugouCrypto.aesEncrypt(plain, key)
        assertEquals(plain, KugouCrypto.aesDecrypt(cipher, key))
        // 不同口令的密文互不可解（能抛异常即可）
        val other = KugouCrypto.aesEncrypt(plain, "zzzzzz")
        val wrong = runCatching { KugouCrypto.aesDecrypt(cipher, "zzzzzz") }
        assertTrue(wrong.isFailure || wrong.getOrNull() != plain)
        assertTrue(other.isNotEmpty())
    }

    @Test
    fun cloudKeyMatchesUpstreamFormula() {
        // signCloudKey: MD5("musicclound" + hash + pid + 盐)
        val expected = KugouSign.md5("musicclound" + "ABCDEF" + "20026" + "ebd1ac3134c880bda6a2194537843caa0162e2e7")
        assertEquals(expected, KugouCrypto.cloudKey("ABCDEF"))
        assertEquals(32, KugouCrypto.cloudKey("abcdef").length)
    }
}
