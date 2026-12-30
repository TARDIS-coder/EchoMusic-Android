package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

/**
 * 教材式 RSA（无填充）的向量校验：期望值由 `ref/rsa-raw-vector.mjs` 按 KuGouMusicApi
 * util/crypto.js 的 rsaRawEncrypt 逻辑（BigInt m^e mod n、左补 0 到 128 字节、hex 大写）算出。
 */
class KugouRsaRawTest {

    private val keyDer: ByteArray = Base64.getDecoder().decode(
        "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDECi0Np2UR87scwrvTr72L6oO01rBbbBPriSDFPxr3Z5syug0O24" +
            "QyQO8bg27+0+4kBzTBTBOZ/WWU0WryL1JSXRTXLgFVxtzIY41Pe7lPOgsfTCn5kZcvKhYKJesKnnJDNr5/abvTGf+rHG3YRwsCHcQ08" +
            "/q6ifSioBszvb3QiwIDAQAB",
    )

    @Test
    fun matchesReferenceVectorForLoginInfo() {
        val p = KugouCrypto.rsaRawEncryptWithKey(
            "{\"token\":\"abc\",\"clienttime\":1700000000}",
            keyDer,
        )
        assertEquals(
            "B6CA76D66331CC11BEC7E5BEF25C175F7B57EFEBFB38E9905062D2E2936921E040E6F109B05C50CE5FF058A78C69AB50" +
                "95973328E0BA3FF4C26C88A109804FBBFE917701AEC2CEBF76447916900C7751863089BDEFCC673721146B73D3F313965" +
                "30C57A575305C2E0BA88E3653DF9E947A094525AB2BD629DC39CEE716D0B769",
            p,
        )
    }

    @Test
    fun matchesReferenceVectorForSecondToken() {
        val p = KugouCrypto.rsaRawEncryptWithKey(
            "{\"token\":\"test-token-123\",\"clienttime\":1767000000}",
            keyDer,
        )
        assertEquals(
            "951D8B9D68145816226651D4E569F9DC572C94367545B507AC50BB4692450D3A9D3CFE8E7E18EC11D1F784219EDEC788" +
                "C422E8B4F46C591BB1475E29CAFFF2C48773E5809B002255AAE30E5E8D55A95AC13883F30831325F3BCA99F046247C5C" +
                "901A273473BD38F7334D50957CE4D4B712B4CE2E59943AAD1FEF2CB4207B237D",
            p,
        )
    }

    @Test
    fun outputShapeIsFixedWidthUppercaseHex() {
        val p = KugouCrypto.rsaRawEncryptWithKey("{}", keyDer)
        assertEquals(256, p.length)
        assertTrue(p.all { it in '0'..'9' || it in 'A'..'F' })
    }

    @Test
    fun differentPlaintextsGiveDifferentCiphertexts() {
        val a = KugouCrypto.rsaRawEncryptWithKey("{\"token\":\"a\"}", keyDer)
        val b = KugouCrypto.rsaRawEncryptWithKey("{\"token\":\"b\"}", keyDer)
        assertNotEquals(a, b)
    }
}
