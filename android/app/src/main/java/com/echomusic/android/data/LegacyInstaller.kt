package com.echomusic.android.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.echomusic.android.core.AppTimeline
import com.echomusic.android.core.Format
import com.echomusic.android.core.TimelineEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/** 体验过去版本（下载 → 本地改包名重签 → 系统安装器）的状态。 */
sealed interface LegacyInstallState {
    data object Idle : LegacyInstallState

    data class Downloading(
        val versionCode: Int,
        val versionName: String,
        val downloaded: Long,
        val total: Long,
    ) : LegacyInstallState

    data class Preparing(val versionCode: Int, val versionName: String) : LegacyInstallState

    data class Ready(
        val versionCode: Int,
        val versionName: String,
        val path: String,
        val packageName: String,
    ) : LegacyInstallState

    data class Failed(
        val versionCode: Int,
        val versionName: String,
        val message: String,
    ) : LegacyInstallState
}

/**
 * 「体验过去版本」安装器：从 GitHub Release 下载历史版本 APK，本地改成独立包名
 * （[AppTimeline.legacyPackageName]，如 `com.echomusic.android.v29`）并重签，再交给系统安装器，
 * 这样旧版可以和当前版本同时装在手机上（新旧共存）。
 *
 * - 单例 + [StateFlow]，同一个版本已经打好包就直接安装（不再重复下载）；
 * - 原始包与成品都放在 `filesDir/updates/legacy/`（FileProvider 的 `updates/` 路径已覆盖子目录）；
 * - 需要「安装未知应用」权限；没有权限时先跳到系统设置页并提示回来再点一次。
 */
object LegacyInstaller {

    private const val KEY_STORE_ASSET = "legacy-signing.p12"
    private const val KEY_ALIAS = "legacy"
    private val KEY_PASSWORD = "frostune-legacy".toCharArray()
    private const val ORIGINAL_PACKAGE = "com.echomusic.android"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<LegacyInstallState>(LegacyInstallState.Idle)
    val state: StateFlow<LegacyInstallState> = _state.asStateFlow()

    private val main = Handler(Looper.getMainLooper())
    private var job: Job? = null
    private var call: Call? = null
    @Volatile
    private var partFile: File? = null

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    val isBusy: Boolean get() = job?.isActive == true

    fun dir(context: Context): File = File(ApkDownloader.dir(context), "legacy").apply { mkdirs() }

    /** 打好包（改过包名、重签过）的旧版安装包路径。 */
    fun patchedFile(context: Context, entry: TimelineEntry): File =
        File(dir(context), "Frostune-${entry.versionName}-legacy.apk")

    private fun rawFile(context: Context, entry: TimelineEntry): File =
        File(dir(context), "raw-${entry.versionCode}.apk")

    /** 开始下载 / 重打包 / 安装 [entry] 对应的历史版本。 */
    fun start(context: Context, entry: TimelineEntry) {
        if (isBusy) return
        val url = entry.apkUrl
        if (url == null) {
            _state.value = LegacyInstallState.Failed(
                entry.versionCode, entry.versionName, "这个版本没有在 GitHub 上发布过安装包",
            )
            return
        }
        val ctx = context.applicationContext
        val newJob = scope.launch(start = CoroutineStart.LAZY) {
            val myJob = currentCoroutineContext()[Job]
            try {
                if (!ApkInstaller.canInstall(ctx)) {
                    _state.value = LegacyInstallState.Failed(
                        entry.versionCode,
                        entry.versionName,
                        "请先允许 Frostune 安装未知应用，再回来点一次「体验此版本」",
                    )
                    main.post { ApkInstaller.openInstallPermission(ctx) }
                    return@launch
                }
                val patched = patchedFile(ctx, entry)
                val newPackage = AppTimeline.legacyPackageName(entry.versionCode)
                if (!patched.exists() || patched.length() <= 0L) {
                    val raw = rawFile(ctx, entry)
                    val part = File(raw.parentFile, raw.name + ".part")
                    runCatching { part.delete() }
                    partFile = part
                    download(ctx, entry, url, part)
                    if (partFile === part) partFile = null
                    if (raw.exists()) runCatching { raw.delete() }
                    if (!part.renameTo(raw)) {
                        part.copyTo(raw, overwrite = true)
                        runCatching { part.delete() }
                    }
                    if (job === myJob) {
                        _state.value = LegacyInstallState.Preparing(entry.versionCode, entry.versionName)
                    }
                    val keyStoreBytes = ctx.assets.open(KEY_STORE_ASSET).use { it.readBytes() }
                    ApkRepackager.repackage(
                        src = raw,
                        dst = patched,
                        newPackage = newPackage,
                        oldPackage = ORIGINAL_PACKAGE,
                        oldLabel = AppTimeline.originalLabel(entry.versionCode),
                        newLabel = AppTimeline.legacyLabel(entry),
                        keyStoreBytes = keyStoreBytes,
                        alias = KEY_ALIAS,
                        password = KEY_PASSWORD,
                    )
                    runCatching { raw.delete() }
                }
                if (job !== myJob) throw CancellationException("已取消")
                job = null
                _state.value = LegacyInstallState.Ready(
                    versionCode = entry.versionCode,
                    versionName = entry.versionName,
                    path = patched.absolutePath,
                    packageName = newPackage,
                )
                main.post { ApkInstaller.install(ctx, patched) }
            } catch (e: CancellationException) {
                if (job === myJob) {
                    job = null
                    _state.value = LegacyInstallState.Idle
                }
                throw e
            } catch (e: Exception) {
                if (job === myJob) {
                    job = null
                    _state.value = LegacyInstallState.Failed(
                        entry.versionCode, entry.versionName, errorText(e),
                    )
                }
            }
        }
        job = newJob
        newJob.start()
    }

    /** 取消正在进行的下载 / 重打包。 */
    fun cancel() {
        val j = job
        job = null
        runCatching { call?.cancel() }
        call = null
        j?.cancel()
        partFile?.let { p -> runCatching { p.delete() } }
        partFile = null
        _state.value = LegacyInstallState.Idle
    }

    /** 失败提示清零（下次点击重新开始）。 */
    fun clearFailure() {
        if (_state.value is LegacyInstallState.Failed) _state.value = LegacyInstallState.Idle
    }

    /** 已经打好包的旧版安装包，重新调起系统安装器（点击 Ready 状态那一行时用）。 */
    fun installReady(context: Context, file: File): Boolean =
        ApkInstaller.install(context.applicationContext, file)

    private suspend fun download(
        context: Context,
        entry: TimelineEntry,
        url: String,
        part: File,
    ) {
        val ctx = context
        var myCall: Call? = null
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Frostune-Legacy")
                .build()
            val c = http.newCall(request)
            myCall = c
            call = c
            c.execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("下载失败（HTTP ${resp.code}）")
                val body = resp.body ?: throw IOException("下载失败：空响应")
                val total = body.contentLength()
                var downloaded = 0L
                val buf = ByteArray(64 * 1024)
                FileOutputStream(part).use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            if (job === currentCoroutineContext()[Job]) _state.value = LegacyInstallState.Downloading(
                                versionCode = entry.versionCode,
                                versionName = entry.versionName,
                                downloaded = downloaded,
                                total = if (total > 0) total else 0L,
                            )
                        }
                    }
                }
                if (part.length() <= 0L) throw IOException("下载失败：文件为空")
            }
        } catch (e: CancellationException) {
            if (job === currentCoroutineContext()[Job]) runCatching { part.delete() }
            throw e
        } catch (e: Exception) {
            if (job === currentCoroutineContext()[Job]) runCatching { part.delete() }
            throw e
        } finally {
            if (call === myCall) call = null
        }
    }

    private fun errorText(e: Exception): String = when (e) {
        is ApkRepackager.RepackageException -> e.message ?: "安装包改造失败"
        is IOException -> e.message?.takeIf { it.isNotBlank() } ?: "下载失败，请检查网络后重试"
        else -> Format.friendlyMessage(e)
    }
}
