package com.echomusic.android.data

import android.content.Context
import android.net.Uri
import com.echomusic.android.BuildConfig
import com.echomusic.android.core.BackupExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 导出本地应用数据为 JSON 备份，供用户自行保存备用。
 *
 * 包含：账号显示信息、全部本地偏好、收藏、播放 / 搜索历史、本地歌单、本地歌曲元数据、
 * 播放队列与续播位置、FM 不喜欢、听歌时长统计、音效参数。
 * **不包含**酷狗登录 token、设备标识（guid / mid / dev / dfid）等凭证，避免备份文件泄露登录态。
 */
object DataExporter {
    private val timeStamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)

    fun suggestedFileName(now: Long = System.currentTimeMillis()): String =
        BackupExport.suggestedFileName(BuildConfig.VERSION_NAME, timeStamp.format(Date(now)))

    fun build(context: Context, now: Long = System.currentTimeMillis()): String {
        val payload = JSONObject()

        val info = Session.info.value
        payload.put("account", JSONObject().apply {
            put("loggedIn", info.loggedIn)
            put("userid", if (info.loggedIn) info.userid else "")
            put("nickname", info.nickname)
            put("avatar", info.avatar)
            put("background", info.background)
            put("vipType", info.vipType)
        })

        payload.put("preferences", JSONObject().apply {
            put("quality", Session.quality.name)
        put("themeMode", Session.themeMode.name)
        put("appTheme", Session.appTheme.name)
        put("themeColor", Session.themeColor.name)
            put("appStyle", Session.appStyle.name)
            put("navBarStyle", Session.navBarStyle.name)
            put("favSort", Session.favSort.name)
            put("favDesc", Session.favDesc)
            put("plSort", Session.plSort.name)
            put("plDesc", Session.plDesc)
            put("plSongSort", Session.plSongSort.name)
            put("plSongDesc", Session.plSongDesc)
            put("playbackSpeed", Session.playbackSpeed.toDouble())
            put("fadeEnabled", Session.fadeEnabled)
            put("resumeEnabled", Session.resumeEnabled)
            put("appVolume", Session.appVolume.toDouble())
            put("lyricFilter", Session.lyricFilter)
            put("listenStatsEnabled", Session.listenStatsEnabled)
            put("audioFxEnabled", Session.audioFxEnabled)
            put("audioFxPreset", Session.audioFxPreset)
            put("audioFxBass", Session.audioFxBass.toDouble())
            put("audioFxLoudness", Session.audioFxLoudness.toDouble())
            put("audioFxSpectrum", Session.audioFxSpectrum)
            put("audioFxBands", JSONArray().apply { Session.audioFxBands().forEach { put(it.toDouble()) } })
        })

        payload.put("favorites", songsJson(Session.favorites()))
        payload.put("history", songsJson(Session.history()))
        payload.put("searchHistory", JSONArray().apply { Session.searchHistory().forEach { put(it) } })
        payload.put("localPlaylists", JSONArray().apply {
            Session.localPlaylists().forEach { playlist ->
                runCatching { playlist.toJson() }.getOrNull()?.let { put(it) }
            }
        })
        payload.put("localSongs", songsJson(LocalLibrary.songs(context)))
        payload.put("queue", Session.queueState()?.toJson()?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        } ?: JSONObject.NULL)
        payload.put("resumePositions", JSONObject().apply {
            Session.resumePositions().forEach { (id, ms) -> put(id, ms) }
        })
        payload.put("fmDisliked", JSONArray().apply { Session.fmDisliked().forEach { put(it) } })
        payload.put("listeningStats", Session.listeningStatsRaw().takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        } ?: JSONObject.NULL)

        return BackupExport.document(
            appVersionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            exportedAt = isoFormat.format(Date(now)),
            payload = payload,
        )
    }

    /**
     * 先在后台线程生成 JSON，再写入用户通过系统文件选择器选定的 Uri。
     * 返回写入的 UTF-8 字节数。
     */
    suspend fun export(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val bytes = build(context).toByteArray(Charsets.UTF_8)
        val resolver = context.applicationContext.contentResolver
        val out = resolver.openOutputStream(uri, "wt") ?: resolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法打开导出文件")
        out.use { it.write(bytes) }
        bytes.size
    }

    private fun songsJson(list: List<Song>): JSONArray = JSONArray().apply {
        list.forEach { song -> runCatching { song.toJson() }.getOrNull()?.let { put(it) } }
    }
}
