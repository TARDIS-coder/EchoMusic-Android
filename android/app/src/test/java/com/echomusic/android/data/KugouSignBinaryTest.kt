package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Test

class KugouSignBinaryTest {

    /** 向量由 ref/sign-binary-vector.mjs 用 Node 生成：MD5(salt + 排序参数串 + body 字节 + salt)。 */
    @Test
    fun binaryBodySignatureMatchesNodeVector() {
        val params = mapOf<String, Any>(
            "b" to "x",
            "a" to 1,
            "fpid" to 1700000000000L,
            "useid" to 0L,
        )
        val body = byteArrayOf(0x01, 0x02, 0x03, 0xff.toByte(), 0x10, 0x20)
        assertEquals("742c98be3a55c343330f22a513c590bc", KugouSign.signature(params, body))
    }

    @Test
    fun binarySignatureHandlesEmptyBody() {
        val params = mapOf<String, Any>("a" to "1")
        // MD5("LnT6xpN3khm36zse0QzvmgTZ3waWdRSA" + "a=1" + "" + salt)，与字符串版签名一致
        assertEquals(KugouSign.signature(params, ""), KugouSign.signature(params, ByteArray(0)))
    }

    @Test
    fun binarySignatureReactsToBodyContent() {
        val params = mapOf<String, Any>("area_code" to 1)
        val a = KugouSign.signature(params, byteArrayOf(1, 2, 3))
        val b = KugouSign.signature(params, byteArrayOf(1, 2, 4))
        assertEquals(32, a.length)
        assert(a != b)
    }
}
