package com.echomusic.android.data

import android.util.Base64
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random
import java.security.interfaces.RSAPublicKey
import java.math.BigInteger

/**
 * 云盘 / 云歌单接口用到的加解密（对应 KuGouMusicApi util/crypto.js 的 playlistAesEncrypt /
 * playlistAesDecrypt / rsaEncrypt2 与 helper.js 的 signCloudKey）。
 *
 * - 业务 JSON 用 AES-128-CBC/PKCS7：key = md5(随机口令) 的前 16 个 hex 字符、iv = 后 16 个 hex 字符
 * - 随机口令（6 位）与 uid/token 一起做 RSA(PKCS#1 v1.5) 加密，放进 query 的 `p`
 * - 响应同口令 AES 解密
 */
object KugouCrypto {
    /** 概念版（lite）RSA 公钥（1024-bit，PKCS#1 v1.5）。 */
    private const val LITE_PUBLIC_KEY =
        "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDECi0Np2UR87scwrvTr72L6oO01rBbbBPriSDFPxr3Z5syug0O24QyQO8bg27+0+4kBzTBTBOZ/WWU0WryL1JSXRTXLgFVxtzIY41Pe7lPOgsfTCn5kZcvKhYKJesKnnJDNr5/abvTGf+rHG3YRwsCHcQ08/q6ifSioBszvb3QiwIDAQAB"

    private const val CLOUD_SALT = "ebd1ac3134c880bda6a2194537843caa0162e2e7"

    /** 云盘播放地址接口的 key：MD5("musicclound" + hash + pid + 盐)。 */
    fun cloudKey(hash: String, pid: Int = CLOUD_PID): String =
        KugouSign.md5("musicclound$hash$pid$CLOUD_SALT")

    const val CLOUD_PID = 20026

    /** 随机 6 位小写字母数字口令（对应上游 randomString(6).toLowerCase()）。 */
    fun randomAesKey(length: Int = 6): String {
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        return (1..length).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    private fun keyIv(key: String): Pair<ByteArray, ByteArray> {
        val hash = KugouSign.md5(key)
        return hash.substring(0, 16).toByteArray(Charsets.UTF_8) to hash.substring(16, 32).toByteArray(Charsets.UTF_8)
    }

    fun aesEncrypt(plain: String, key: String): ByteArray {
        val (k, iv) = keyIv(key)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(k, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    }

    fun aesDecrypt(cipherBytes: ByteArray, key: String): String {
        val (k, iv) = keyIv(key)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(k, "AES"), IvParameterSpec(iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    /** RSA 加密 `{"aes":"<口令>","uid":"<userid>","token":"<token>"}`，返回大写 hex。 */
    fun rsaEncrypt2(aesKey: String, uid: String, token: String): String {
        val plain = "{\"aes\":\"$aesKey\",\"uid\":\"$uid\",\"token\":\"$token\"}"
        val keySpec = X509EncodedKeySpec(Base64.decode(LITE_PUBLIC_KEY, Base64.DEFAULT))
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec)
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        val out = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(out.size * 2)
        for (b in out) sb.append(String.format(Locale.US, "%02x", b))
        return sb.toString().uppercase(Locale.US)
    }

    /**
     * 教材式 RSA（**不填充**）：明文右侧留空、左侧补 0 到模长，做 m^e mod n，返回大写 hex。
     * 对应上游 `util/crypto.js` 的 `cryptoRSAEncrypt`（usercenter 的 `p` 参数用它，而不是 PKCS#1 v1.5）。
     */
    fun rsaRawEncrypt(plain: String): String =
        rsaRawEncryptWithKey(plain, Base64.decode(LITE_PUBLIC_KEY, Base64.DEFAULT))

    /** 供单测用的入口：直接传 X.509 DER 公钥字节。 */
    internal fun rsaRawEncryptWithKey(plain: String, keyDer: ByteArray): String {
        val publicKey = KeyFactory.getInstance("RSA")
            .generatePublic(X509EncodedKeySpec(keyDer)) as RSAPublicKey
        val modulus = publicKey.modulus
        val modLen = (modulus.bitLength() + 7) / 8
        val msg = plain.toByteArray(Charsets.UTF_8)
        require(msg.size <= modLen) { "RSA 明文超过密钥长度" }
        val padded = ByteArray(modLen)
        System.arraycopy(msg, 0, padded, modLen - msg.size, msg.size)
        val cipher = BigInteger(1, padded).modPow(publicKey.publicExponent, modulus)
        val raw = cipher.toByteArray()
        val out = ByteArray(modLen)
        val start = if (raw.size > modLen) raw.size - modLen else 0
        System.arraycopy(raw, start, out, modLen - (raw.size - start), raw.size - start)
        val sb = StringBuilder(modLen * 2)
        for (b in out) sb.append(String.format(Locale.US, "%02X", b))
        return sb.toString()
    }
}
