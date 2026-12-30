package com.echomusic.android.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.echomusic.android.core.Format
import com.echomusic.android.core.UpdateProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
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

/** 应用内更新下载（2.0.3）的状态。 */
sealed interface ApkDownloadState {
    /** 还没开始下载。 */
    data object Idle : ApkDownloadState

    /** 下载中；[total] 为 0 表示服务端没给总大小。 */
    data class Running(val downloaded: Long, val total: Long) : ApkDownloadState

    /** 下载完成（已校验大小）；[path] 是 filesDir/updates 下的安装包路径。 */
    data class Done(val path: String, val fileName: String, val size: Long) : ApkDownloadState

    /** 下载失败（或用户取消）。 */
    data class Failed(val message: String) : ApkDownloadState
}

/**
 * 应用内更新下载器（2.0.3）：把「检查更新」页的「下载并安装」从「跳浏览器」改成应用内直接下载 APK。
 *
 * - 单例 + [StateFlow]，离开页面再回来还能看到进度；
 * - 下载到 `filesDir/updates/Frostune-<版本>-release.apk`（先写 `.download` 临时文件，完整后再改名，
 *   避免半截包被当成完整包）；
 * - 用独立 OkHttp 通道（连接 15s / 读 30s，无整次超时），64KB 缓冲流式写盘并回调进度；
 * - 协程取消时 `call.cancel()`，临时文件删除；
 * - 已存在大小吻合的安装包时直接返回 [ApkDownloadState.Done]（可跳过重复下载）。
 */
object ApkDownloader {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state: StateFlow<ApkDownloadState> = _state.asStateFlow()

    private var job: Job? = null
    @Volatile
    private var call: Call? = null
    @Volatile
    private var partialFile: File? = null

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    /** 当前是否正在下载。 */
    val isRunning: Boolean get() = job?.isActive == true

    /** 下载目录：`filesDir/updates`（与 FileProvider 的 `files-path updates/` 对应）。 */
    fun dir(context: Context): File = File(context.applicationContext.filesDir, "updates").apply { mkdirs() }

    /** 某个版本在本地应该对应的安装包文件。 */
    fun fileFor(context: Context, versionName: String): File =
        File(dir(context), UpdateProgress.fileName(versionName))

    /**
     * 开始下载 [url] 对应的安装包（版本号 [versionName]，用于命名文件 / 进度）；
     * [expectedBytes] > 0 时校验最终字节数。
     */
    fun start(context: Context, url: String, versionName: String, expectedBytes: Long) {
        if (isRunning) return
        val ctx = context.applicationContext
        val file = fileFor(ctx, versionName)
        if (file.exists() && file.length() > 0L && (expectedBytes <= 0L || file.length() == expectedBytes)) {
            _state.value = ApkDownloadState.Done(file.absolutePath, file.name, file.length())
            return
        }
        runCatching { file.delete() }
        val partial = File(file.parentFile, "${file.name}.download")
        runCatching { partial.delete() }
        partialFile = partial
        _state.value = ApkDownloadState.Running(0L, expectedBytes.coerceAtLeast(0L))

        val newJob = scope.launch(start = CoroutineStart.LAZY) {
            val myJob = currentCoroutineContext()[Job]
            var myCall: Call? = null
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Frostune/${com.echomusic.android.BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                    .get()
                    .build()
                val c = http.newCall(request)
                myCall = c
                call = c
                c.execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("下载失败（HTTP ${resp.code}）")
                    val body = resp.body ?: throw IOException("下载失败：响应为空")
                    val total = body.contentLength().takeIf { it > 0L } ?: expectedBytes
                    FileOutputStream(partial).use { out ->
                        body.byteStream().use { input ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            while (true) {
                                // 取消后立刻退出循环（call.cancel() 让阻塞的 read 抛异常，这里再兜一层）
                                currentCoroutineContext().ensureActive()
                                val n = input.read(buf)
                                if (n < 0) break
                                currentCoroutineContext().ensureActive()
                                out.write(buf, 0, n)
                                done += n
                                // 只有仍是当前这次下载才更新进度，避免取消后又被写回「下载中」
                                if (job === myJob) {
                                    _state.value = ApkDownloadState.Running(done, total.coerceAtLeast(0L))
                                } else {
                                    throw CancellationException("下载已取消")
                                }
                            }
                            out.flush()
                        }
                    }
                }
                currentCoroutineContext().ensureActive()
                if (expectedBytes > 0L && partial.length() != expectedBytes) {
                    throw IOException("安装包不完整（${partial.length()} / $expectedBytes 字节）")
                }
                if (partial.length() <= 0L) throw IOException("下载失败：文件为空")
                runCatching { file.delete() }
                if (!partial.renameTo(file)) {
                    partial.copyTo(file, overwrite = true)
                    runCatching { partial.delete() }
                }
                if (job === myJob) {
                    if (partialFile === partial) partialFile = null
                    job = null
                    _state.value = ApkDownloadState.Done(file.absolutePath, file.name, file.length())
                }
            } catch (e: CancellationException) {
                // 用户取消：状态已在 cancel() 里归位，临时文件也由 cancel() 清掉（别覆盖成失败）
                if (job === myJob) {
                    runCatching { partial.delete() }
                    if (partialFile === partial) partialFile = null
                    job = null
                    _state.value = ApkDownloadState.Idle
                }
                throw e
            } catch (e: Exception) {
                if (job === myJob) {
                    runCatching { partial.delete() }
                    if (partialFile === partial) partialFile = null
                    job = null
                    _state.value = ApkDownloadState.Failed(downloadError(e))
                }
            } finally {
                if (call === myCall) call = null
            }
        }
        job = newJob
        newJob.start()
    }

    /** 取消下载：立刻取消网络请求、删除临时文件，状态回到 Idle。 */
    fun cancel() {
        val j = job
        job = null
        runCatching { call?.cancel() }
        call = null
        j?.cancel()
        partialFile?.let { p -> runCatching { p.delete() } }
        partialFile = null
        _state.value = ApkDownloadState.Idle
    }

    /** 下载失败后把状态清回 Idle（按钮变回「重新下载」）。 */
    fun clearFailure() {
        if (_state.value is ApkDownloadState.Failed) _state.value = ApkDownloadState.Idle
    }

    private fun downloadError(e: Exception): String = when (e) {
        is IOException -> e.message?.takeIf { it.isNotBlank() } ?: "下载失败，请检查网络后重试"
        else -> Format.friendlyMessage(e)
    }
}

/** 应用内安装（2.0.3）：把下载好的 APK 通过 FileProvider 交给系统安装器。 */
object ApkInstaller {

    /** Android 8+ 需要「允许安装未知应用」权限；更早的版本直接可以装。 */
    fun canInstall(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** 打开本应用的「安装未知应用」系统设置页。 */
    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** 调起系统安装器；[file] 必须位于 FileProvider 暴露的 `filesDir/updates` 下。 */
    fun install(context: Context, file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }
}
