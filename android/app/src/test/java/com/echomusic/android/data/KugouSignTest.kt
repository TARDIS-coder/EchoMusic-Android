package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 签名算法的参考向量由 Node 按 KuGouMusicApi（lite 模式）同一算法独立计算得出，
 * 用于防止签名实现与协议发生漂移。
 */
class KugouSignTest {
    @Test
    fun md5MatchesKnownVector() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", KugouSign.md5("abc"))
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", KugouSign.md5(""))
    }

    @Test
    fun androidSignatureMatchesReference() {
        val params = androidParams()
        assertEquals("ddefbd761d75d9d672b5384e76751cb4", KugouSign.signature(params))
        assertEquals("fe707bd1926f4634304baac546eda233", KugouSign.signature(params, "{\"a\":1,\"b\":\"x\"}"))
    }

    @Test
    fun webSignatureMatchesReference() {
        val params: Map<String, Any> = linkedMapOf(
            "dfid" to "-",
            "mid" to "123456789",
            "uuid" to "-",
            "appid" to 1001,
            "clientver" to 11440,
            "clienttime" to 1700000000L,
            "plat" to 4,
            "type" to 1,
        )
        assertEquals("99a0a850fa85ba5e6e83e2aac6fe9e69", KugouSign.signature(params, web = true))
    }

    @Test
    fun integralNumbersAreStringifiedLikeJavaScript() {
        assertEquals("1", KugouSign.stringify(1))
        assertEquals("1", KugouSign.stringify(1.0))
        assertEquals("1.5", KugouSign.stringify(1.5))
        assertEquals("true", KugouSign.stringify(true))
        val asInt = androidParams()
        val asDouble = androidParams().toMutableMap().apply { put("page", 1.0) }
        assertEquals(KugouSign.signature(asInt), KugouSign.signature(asDouble))
    }

    @Test
    fun calcMidMatchesReference() {
        // mid = BigInteger(MD5(guid), 16)；guid 本身是 MD5(UUID)
        assertEquals("313718693266822028106200207867953330315", KugouSign.calcMid("900150983cd24fb0d6963f7d28e17f72"))
        assertEquals("308741372901437977228425563242293240765", KugouSign.calcMid("550e8400-e29b-41d4-a716-446655440000"))
    }

    @Test
    fun signKeyMatchesReference() {
        assertEquals(
            "4e35c6504ede6131e2b7c9f43a3459ed",
            KugouSign.signKey("b3a52a7a958bf0aed0ebfba2e9a818b7", "123456789", "0"),
        )
    }

    @Test
    fun signParamsKeyMatchesReference() {
        assertEquals("bad0ee207bf429bd91402b77fc8f7a5b", KugouSign.signParamsKey("1700000000"))
    }

    private fun androidParams(): Map<String, Any> = linkedMapOf(
        "dfid" to "-",
        "mid" to "123456789",
        "uuid" to "-",
        "appid" to 3116L,
        "clientver" to 11440,
        "clienttime" to 1700000000L,
        "keyword" to "周杰伦",
        "page" to 1,
        "pagesize" to 30,
    )
}
