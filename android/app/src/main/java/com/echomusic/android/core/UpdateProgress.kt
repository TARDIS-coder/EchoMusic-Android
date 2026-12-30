package com.echomusic.android.core

/**
 * 应用内更新下载（2.0.3）用到的纯函数：安装包文件名、进度百分比与进度文案。
 * 不依赖 Android / 文件系统，JVM 单测可直接跑。
 */
object UpdateProgress {

    /**
     * 安装包文件名：`Frostune-<版本号>-release.apk`。版本号里只保留字母 / 数字 / `.` `_` `-`，
     * 其它字符替换成 `_`（防止路径穿越或奇怪的文件名）；为空时退回 `update`。
     */
    fun fileName(versionName: String): String {
        val safe = versionName.trim()
            .map { if (it.isLetterOrDigit() || it == '.' || it == '_' || it == '-') it else '_' }
            .joinToString("")
            .trim('.')
            .ifEmpty { "update" }
        return "Frostune-$safe-release.apk"
    }

    /** 已下载 / 总大小 → 0..100 的百分比；总大小未知（<= 0）时返回 null。 */
    fun percent(downloaded: Long, total: Long): Int? {
        if (total <= 0L) return null
        return ((downloaded.coerceAtLeast(0L) * 100L) / total).coerceIn(0L, 100L).toInt()
    }

    /** 进度文案：知道总大小时给 `42%`，不知道时给已下载的 MB 数。 */
    fun label(downloaded: Long, total: Long): String {
        val p = percent(downloaded, total)
        return if (p != null) "$p%" else "${mb(downloaded)} MB"
    }

    /** 字节数 → 保留一位小数的 MB 文本（如 `12.3 MB`）。 */
    fun mb(bytes: Long): String {
        val value = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f", value)
    }
}
