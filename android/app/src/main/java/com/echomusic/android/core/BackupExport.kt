package com.echomusic.android.core

import org.json.JSONObject

/**
 * 本地数据导出（备用备份）的纯 JSON 封装。
 * 只负责格式版本、元信息、文件名净化；具体数据由 DataExporter 读取。
 */
object BackupExport {
    const val FORMAT = "frostune-backup"
    const val SCHEMA_VERSION = 1

    fun document(
        appVersionName: String,
        versionCode: Int,
        exportedAt: String,
        payload: JSONObject,
    ): String = JSONObject().apply {
        put("format", FORMAT)
        put("schemaVersion", SCHEMA_VERSION)
        put("appVersion", appVersionName)
        put("versionCode", versionCode)
        put("exportedAt", exportedAt)
        put("containsCredentials", false)
        put("data", payload)
    }.toString(2)

    /** 默认文件名：Frostune-backup-<版本>-<时间>.json，非法字符替换成下划线。 */
    fun suggestedFileName(appVersionName: String, timestamp: String): String {
        val version = sanitize(appVersionName, "unknown")
        val time = sanitize(timestamp, "backup")
        return "Frostune-backup-$version-$time.json"
    }

    private fun sanitize(raw: String, fallback: String): String =
        raw.trim()
            .map { if (it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') it else '_' }
            .joinToString("")
            .trim('.', '_', '-')
            .ifEmpty { fallback }
}
