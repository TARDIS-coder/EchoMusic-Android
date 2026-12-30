package com.echomusic.android.data

import java.math.BigInteger
import java.security.MessageDigest
import java.util.Locale

/**
 * 酷狗概念版（lite）请求签名算法。
 *
 * 与 MakcRe/KuGouMusicApi 的 lite 模式一致：
 *  - appid = 3116, clientver = 11440
 *  - android 签名：MD5(salt + 按 key 排序的 k=v 拼接串 + body + salt)
 *  - web 签名：salt 不同，其余相同
 */
object KugouSign {
    const val APP_ID = 3116L
    const val CLIENT_VER = 11440
    const val SRC_APP_ID = 2919L

    private const val SALT_LITE = "LnT6xpN3khm36zse0QzvmgTZ3waWdRSA"
    private const val SALT_WEB = "NVPh5oo715z5DIWAeQlhMDsWXXQV4hwt"
    private const val SIGN_KEY_SALT = "185672dd44712f60bb1736df5a377e82"

    fun md5(text: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
        return hex(digest)
    }

    private fun hex(digest: ByteArray): String {
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) sb.append(String.format(Locale.US, "%02x", b))
        return sb.toString()
    }

    fun signature(params: Map<String, *>, data: String = "", web: Boolean = false): String {
        val salt = if (web) SALT_WEB else SALT_LITE
        val joined = params.keys.sorted().joinToString("") { key -> "$key=${stringify(params[key])}" }
        return md5(salt + joined + data + salt)
    }

    /**
     * 二进制请求体的签名（听歌识曲上传 PCM）：不把 body 当文本，而是把原始字节接在参数串后面再取 MD5，
     * 对应上游 `signatureAndroidParams(params, Buffer)` 的分段 update。
     */
    fun signature(params: Map<String, *>, data: ByteArray, web: Boolean = false): String {
        val salt = if (web) SALT_WEB else SALT_LITE
        val joined = params.keys.sorted().joinToString("") { key -> "$key=${stringify(params[key])}" }
        val md = MessageDigest.getInstance("MD5")
        md.update(salt.toByteArray(Charsets.UTF_8))
        md.update(joined.toByteArray(Charsets.UTF_8))
        md.update(data)
        md.update(salt.toByteArray(Charsets.UTF_8))
        return hex(md.digest())
    }

    /** 模拟 JavaScript 模板字符串对参数的字符串化行为。 */
    fun stringify(value: Any?): String = when (value) {
        null -> "null"
        is String -> value
        is Double -> if (value == Math.rint(value) && !value.isInfinite()) value.toLong().toString() else value.toString()
        is Float -> if (value.toDouble() == Math.rint(value.toDouble()) && !value.isInfinite()) value.toLong().toString() else value.toString()
        else -> value.toString()
    }

    /** /v5/url 接口的 key 参数：MD5(hash + salt + appid + mid + userid)。 */
    fun signKey(hash: String, mid: String, userId: String, appId: Long = APP_ID): String =
        md5(hash + SIGN_KEY_SALT + appId.toString() + mid + userId)

    /** 部分接口（如 special_recommend）的 key 参数：MD5(appid + salt + clientver + data)。 */
    fun signParamsKey(data: String, appId: Long = APP_ID, clientVer: Int = CLIENT_VER): String =
        md5(appId.toString() + SALT_LITE + clientVer.toString() + data)

    /** 设备 MID：把 MD5(guid) 的十六进制串当作大整数转成十进制。 */
    fun calcMid(guid: String): String = BigInteger(md5(guid), 16).toString()
}
