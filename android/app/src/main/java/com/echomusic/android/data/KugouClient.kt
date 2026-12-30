package com.echomusic.android.data

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ApiException(message: String, val code: Int = -1) : Exception(message)

/**
 * 酷狗网关请求客户端：注入设备参数、计算签名、附带协议头。
 * 对应 KuGouMusicApi 的 util/request.js（lite 模式）。
 */
class KugouClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * 小文件下载专用通道（更新清单 `update.json`）：连接 3 秒、读 4 秒、整次调用 5 秒，
     * 且通过 `rawGetAsync` 支持真正取消（一个源慢/被墙不会拖住其它源）。
     */
    private val smallHttp = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(true)
        .build()

    private val jsonMedia = "application/json;charset=utf-8".toMediaType()
    private val plainUserAgent = "Android15-1070-11083-46-0-DiscoveryDRADProtocol-wifi"

    private fun baseParams(): LinkedHashMap<String, Any?> {
        val map = linkedMapOf<String, Any?>(
            "dfid" to Session.dfid,
            "mid" to Session.mid,
            "uuid" to "-",
            "appid" to KugouSign.APP_ID,
            "clientver" to KugouSign.CLIENT_VER,
            "clienttime" to System.currentTimeMillis() / 1000L,
        )
        if (Session.token.isNotEmpty()) map["token"] = Session.token
        if (Session.userid != "0" && Session.userid.isNotEmpty()) map["userid"] = Session.userid
        return map
    }

    private fun paramString(value: Any?): String = when (value) {
        null -> ""
        is JSONObject, is JSONArray -> value.toString()
        else -> KugouSign.stringify(value)
    }

    private fun applyHeaders(
        builder: Request.Builder,
        params: Map<String, Any?>,
        router: String?,
        extra: Map<String, String>,
    ) {
        builder.header("User-Agent", plainUserAgent)
        builder.header("dfid", Session.dfid)
        builder.header("clienttime", paramString(params["clienttime"]))
        builder.header("mid", Session.mid)
        builder.header("kg-rc", "1")
        builder.header("kg-thash", "5d816a0")
        builder.header("kg-rec", "1")
        builder.header("kg-rf", "B9EDA08A64250DEFFBCADDEE00F8F25F")
        if (!router.isNullOrEmpty()) builder.header("x-router", router)
        for ((k, v) in extra) builder.header(k, v)
    }

    private fun buildUrl(baseUrl: String, path: String, params: Map<String, Any?>): String {
        val builder = (baseUrl + path).toHttpUrlOrNull()?.newBuilder() ?: throw ApiException("请求地址无效")
        for ((k, v) in params) builder.addQueryParameter(k, paramString(v))
        return builder.build().toString()
    }

    fun get(
        baseUrl: String,
        path: String,
        params: Map<String, Any?> = emptyMap(),
        router: String? = null,
        web: Boolean = false,
        headers: Map<String, String> = emptyMap(),
    ): JSONObject {
        val all = baseParams()
        for ((k, v) in params) if (v != null) all[k] = v
        all["signature"] = KugouSign.signature(all, web = web)
        val request = Request.Builder().url(buildUrl(baseUrl, path, all))
        applyHeaders(request, all, router, headers)
        return execute(request.get().build())
    }

    fun post(
        baseUrl: String,
        path: String,
        body: JSONObject? = null,
        params: Map<String, Any?> = emptyMap(),
        router: String? = null,
        web: Boolean = false,
        headers: Map<String, String> = emptyMap(),
    ): JSONObject {
        val all = baseParams()
        for ((k, v) in params) if (v != null) all[k] = v
        val bodyStr = body?.toString() ?: ""
        all["signature"] = KugouSign.signature(all, bodyStr, web)
        val request = Request.Builder().url(buildUrl(baseUrl, path, all))
        applyHeaders(request, all, router, headers)
        val requestBody = if (body != null) bodyStr.toRequestBody(jsonMedia) else ByteArray(0).toRequestBody(null)
        return execute(request.post(requestBody).build())
    }

    /** 不带签名、不带默认参数的 POST（评论发送、云盘 AES 接口用），返回 JSON。 */
    fun postRaw(
        baseUrl: String,
        path: String,
        params: Map<String, Any?>,
        body: String,
        router: String? = null,
        contentType: String = "application/json; charset=UTF-8",
    ): JSONObject {
        val request = Request.Builder().url(buildUrl(baseUrl, path, params))
        applyHeaders(request, params, router, emptyMap())
        val rb = body.toRequestBody(contentType.toMediaType())
        return execute(request.post(rb).build())
    }

    /** 二进制 POST，返回原始字节（云盘接口的请求体与响应体都是 AES 密文）。 */
    fun postBytes(
        baseUrl: String,
        path: String,
        params: Map<String, Any?>,
        body: ByteArray,
        router: String? = null,
        contentType: String = "application/octet-stream",
    ): ByteArray {
        val request = Request.Builder().url(buildUrl(baseUrl, path, params))
        applyHeaders(request, params, router, emptyMap())
        val rb = body.toRequestBody(contentType.toMediaType())
        try {
            http.newCall(request.post(rb).build()).execute().use { resp ->
                val bytes = resp.body?.bytes() ?: ByteArray(0)
                if (!resp.isSuccessful) {
                    throw ApiException(
                        if (resp.code >= 500) "云盘服务暂时不可用 (${resp.code})" else "请求失败 (${resp.code})",
                        resp.code,
                    )
                }
                return bytes
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: UnknownHostException) {
            throw ApiException("网络不可用，请检查网络连接", -2)
        } catch (e: SocketTimeoutException) {
            throw ApiException("请求超时，请稍后重试", -2)
        } catch (e: IOException) {
            throw ApiException("网络异常，请稍后重试", -2)
        }
    }

    /**
     * 带签名的二进制 POST，返回 JSON（听歌识曲上传 PCM 用）：
     * 签名把 body 的原始字节计入 MD5，见 [KugouSign.signature]。
     */
    fun postSignedBytes(
        baseUrl: String,
        path: String,
        params: Map<String, Any?> = emptyMap(),
        body: ByteArray,
        headers: Map<String, String> = emptyMap(),
    ): JSONObject {
        val all = baseParams()
        for ((k, v) in params) if (v != null) all[k] = v
        all["signature"] = KugouSign.signature(all, body)
        val request = Request.Builder().url(buildUrl(baseUrl, path, all))
        applyHeaders(request, all, null, headers)
        val rb = body.toRequestBody("application/octet-stream".toMediaType())
        return execute(request.post(rb).build())
    }

    /** 不带签名的普通 GET（歌词检索/下载、外部歌单解析等公开接口）。 */
    fun rawGet(
        url: String,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = "Mozilla/5.0 (Linux; Android 13) EchoMusic/1.0",
    ): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .get()
            .apply { for ((k, v) in headers) header(k, v) }
            .build()
        try {
            http.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw ApiException("请求失败 (${resp.code})", resp.code)
                return text
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: UnknownHostException) {
            throw ApiException("网络不可用，请检查网络连接", -2)
        } catch (e: SocketTimeoutException) {
            throw ApiException("请求超时，请稍后重试", -2)
        } catch (e: IOException) {
            throw ApiException("网络异常，请稍后重试", -2)
        }
    }

    /**
     * 可取消的异步文本 GET：走 [smallHttp]（短超时），协程取消时立即 `call.cancel()`，
     * 不会像阻塞版 `rawGet` 那样把线程占满整个 callTimeout。用于并发拉取更新清单。
     */
    suspend fun rawGetAsync(
        url: String,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = "Mozilla/5.0 (Linux; Android 13) EchoMusic/1.0",
    ): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json, text/plain, */*")
            .header("Cache-Control", "no-cache")
            .get()
            .apply { for ((k, v) in headers) header(k, v) }
            .build()
        val call = smallHttp.newCall(request)
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!cont.isActive) return
                    cont.resumeWithException(
                        when (e) {
                            is UnknownHostException -> ApiException("网络不可用，请检查网络连接", -2)
                            is SocketTimeoutException -> ApiException("请求超时，请稍后重试", -2)
                            else -> ApiException("网络异常，请稍后重试", -2)
                        },
                    )
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching {
                        response.use { resp ->
                            val text = resp.body?.string().orEmpty()
                            if (!resp.isSuccessful) throw ApiException("请求失败 (${resp.code})", resp.code)
                            text
                        }
                    }
                    if (!cont.isActive) return
                    result.fold(
                        onSuccess = { cont.resume(it) },
                        onFailure = { e ->
                            cont.resumeWithException(e as? ApiException ?: ApiException("网络异常，请稍后重试", -2))
                        },
                    )
                }
            })
        }
    }

    private fun execute(request: Request): JSONObject {
        val text = try {
            http.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ApiException(
                        if (resp.code >= 500) "酷狗服务暂时不可用 (${resp.code})" else "请求失败 (${resp.code})",
                        resp.code,
                    )
                }
                body
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: UnknownHostException) {
            throw ApiException("网络不可用，请检查网络连接", -2)
        } catch (e: SocketTimeoutException) {
            throw ApiException("请求超时，请稍后重试", -2)
        } catch (e: IOException) {
            throw ApiException("网络异常，请稍后重试", -2)
        }
        return try {
            JSONObject(text)
        } catch (e: Exception) {
            throw ApiException("服务返回数据异常", -2)
        }
    }
}
