package com.echomusic.android.data

import android.content.Context
import android.net.Uri
import com.echomusic.android.core.BackupExport
import com.echomusic.android.core.FavoriteSort
import com.echomusic.android.core.PlaylistSongSort
import com.echomusic.android.core.PlaylistSort
import com.echomusic.android.player.AudioFx
import com.echomusic.android.player.PlaybackController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * 导入由 [DataExporter] 生成的 JSON 备份（兼容 2.1.2-bridge 的旧导出格式）。
 *
 * 覆盖范围：偏好设置、收藏、播放历史、搜索历史、本地 / 导入歌单、本地歌曲元数据、
 * 播放队列与续播位置、FM 不喜欢、听歌时长统计、音效参数。
 *
 * **不会**恢复酷狗登录 token、userid、设备标识等凭证；登录态保持当前设备状态。
 * 当前已登录同一账号时，才会把备份里的昵称 / 头像 / 背景 / 会员标识同步回来。
 */
object DataImporter {
    /** 单个备份文件的上限，避免误选超大文件导致解析占用过多内存。 */
    const val MAX_BACKUP_BYTES = 8 * 1024 * 1024

    class ImportException(message: String) : Exception(message)

    data class Summary(
        val favorites: Int,
        val history: Int,
        val searchHistory: Int,
        val localPlaylists: Int,
        val localSongs: Int,
        val queueSongs: Int,
        val resumePositions: Int,
        val fmDisliked: Int,
        val hasListeningStats: Boolean,
        val hasPreferences: Boolean,
    )

    data class ParsedBackup(
        val sourceAppVersion: String,
        val sourceVersionCode: Int,
        val exportedAt: String,
        val data: JSONObject,
        val summary: Summary,
    )

    /** 只做 JSON 解析与格式校验，不修改任何本地数据；便于预览确认。 */
    fun parse(text: String): ParsedBackup {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw ImportException("不是有效的 JSON 备份文件")
        }
        if (root.optString("format") != BackupExport.FORMAT) {
            throw ImportException("这不是 Frostune 的备份文件（format 不匹配）")
        }
        val schema = root.optInt("schemaVersion", -1)
        if (schema <= 0) throw ImportException("备份文件缺少 schemaVersion")
        if (schema > BackupExport.SCHEMA_VERSION) {
            throw ImportException("备份版本较新（schema $schema），当前应用只支持到 ${BackupExport.SCHEMA_VERSION}")
        }
        val data = root.optJSONObject("data") ?: throw ImportException("备份文件缺少 data 内容")
        return ParsedBackup(
            sourceAppVersion = root.optString("appVersion").ifBlank { "未知版本" },
            sourceVersionCode = root.optInt("versionCode", 0),
            exportedAt = root.optString("exportedAt").ifBlank { "未知时间" },
            data = data,
            summary = summarize(data),
        )
    }

    /** 在后台线程读取 Uri 并解析，不限制文件提供方的类型。 */
    suspend fun read(context: Context, uri: Uri): ParsedBackup = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        val input = resolver.openInputStream(uri) ?: throw ImportException("无法读取所选文件")
        val bytes = input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                out.write(buffer, 0, n)
                if (out.size() > MAX_BACKUP_BYTES) {
                    throw ImportException("备份文件过大（上限 ${MAX_BACKUP_BYTES / 1024 / 1024} MB）")
                }
            }
            out.toByteArray()
        }
        parse(String(bytes, Charsets.UTF_8))
    }

    /**
     * 应用一份已经通过 [parse] 的备份，覆盖当前本地数据。
     * 应在主线程调用（播放控制器与 Theme 相关的状态在调用后立即更新）。
     */
    fun apply(
        context: Context,
        backup: ParsedBackup,
        playback: PlaybackController? = null,
    ) {
        val data = backup.data
        applyPreferences(data.optJSONObject("preferences"))

        data.optJSONArray("favorites")?.let { Session.saveFavorites(songsFrom(it)) }
        data.optJSONArray("history")?.let { Session.saveHistory(songsFrom(it)) }
        data.optJSONArray("searchHistory")?.let { Session.replaceSearchHistory(stringsFrom(it)) }
        data.optJSONArray("localPlaylists")?.let {
            Session.saveLocalPlaylists(LocalPlaylist.listFromJson(it.toString()))
        }
        data.optJSONArray("localSongs")?.let {
            LocalLibrary.save(context, songsFrom(it))
        }
        data.optJSONObject("resumePositions")?.let { obj ->
            val positions = LinkedHashMap<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.isNotBlank()) positions[key] = obj.optLong(key, 0L).coerceAtLeast(0L)
            }
            Session.replaceResumePositions(positions)
        }
        data.optJSONArray("fmDisliked")?.let {
            Session.replaceFmDisliked(stringsFrom(it).toSet())
        }
        if (data.has("listeningStats")) {
            Session.replaceListeningStats(data.optJSONObject("listeningStats")?.toString())
        }
        if (data.has("queue")) {
            val queue = data.optJSONObject("queue")?.let { QueueState.fromJson(it.toString()) }
            if (queue != null) Session.saveQueueState(queue) else Session.clearQueueState()
        }
        restoreProfileIfSameAccount(data.optJSONObject("account"))

        AudioFx.reloadFromSession()
        // 队列是否重建取决于备份里有没有 queue 字段：
        // 旧备份 / 不完整备份没有该字段时，不打断当前正在播放的队列。
        playback?.applyImportedData(reloadQueue = data.has("queue"))
    }

    /** 从预览用的 JSON 中提取当前主题字段；旧桥接版的 themeMode=WINTER 会映射成 AppTheme.WINTER。 */
    internal fun resolveImportedTheme(prefs: JSONObject): ImportedTheme? {
        val hasAppTheme = prefs.has("appTheme")
        val hasThemeMode = prefs.has("themeMode")
        val appThemeName = prefs.optString("appTheme")
        val themeModeName = prefs.optString("themeMode")
        return when {
            hasAppTheme -> ImportedTheme(
                appTheme = AppTheme.fromName(appThemeName),
                themeMode = if (hasThemeMode) ThemeMode.fromName(themeModeName) else null,
            )
            hasThemeMode && themeModeName == "WINTER" -> ImportedTheme(
                appTheme = AppTheme.WINTER,
                themeMode = ThemeMode.SYSTEM,
            )
            hasThemeMode -> ImportedTheme(
                appTheme = AppTheme.DEFAULT,
                themeMode = ThemeMode.fromName(themeModeName),
            )
            else -> null
        }
    }

    private fun applyPreferences(prefs: JSONObject?) {
        if (prefs == null) return

        resolveImportedTheme(prefs)?.let { theme ->
            Session.appTheme = theme.appTheme
            theme.themeMode?.let { Session.themeMode = it }
        }
        if (prefs.has("quality")) Session.quality = Quality.fromName(prefs.optString("quality"))
        if (prefs.has("themeColor")) Session.themeColor = ThemeColor.fromName(prefs.optString("themeColor"))
        if (prefs.has("appStyle")) Session.appStyle = AppStyle.fromName(prefs.optString("appStyle"))
        if (prefs.has("navBarStyle")) Session.navBarStyle = NavBarStyle.fromName(prefs.optString("navBarStyle"))
        if (prefs.has("favSort")) Session.favSort = FavoriteSort.fromName(prefs.optString("favSort"))
        if (prefs.has("favDesc")) Session.favDesc = prefs.optBoolean("favDesc", Session.favDesc)
        if (prefs.has("plSort")) Session.plSort = PlaylistSort.fromName(prefs.optString("plSort"))
        if (prefs.has("plDesc")) Session.plDesc = prefs.optBoolean("plDesc", Session.plDesc)
        if (prefs.has("plSongSort")) Session.plSongSort = PlaylistSongSort.fromName(prefs.optString("plSongSort"))
        if (prefs.has("plSongDesc")) Session.plSongDesc = prefs.optBoolean("plSongDesc", Session.plSongDesc)
        if (prefs.has("playbackSpeed")) {
            val speed = prefs.optDouble("playbackSpeed", Session.playbackSpeed.toDouble()).toFloat()
            if (speed.isFinite()) Session.playbackSpeed = speed
        }
        if (prefs.has("fadeEnabled")) Session.fadeEnabled = prefs.optBoolean("fadeEnabled", Session.fadeEnabled)
        if (prefs.has("resumeEnabled")) Session.resumeEnabled = prefs.optBoolean("resumeEnabled", Session.resumeEnabled)
        if (prefs.has("appVolume")) {
            val volume = prefs.optDouble("appVolume", Session.appVolume.toDouble()).toFloat()
            if (volume.isFinite()) Session.appVolume = volume
        }
        if (prefs.has("lyricFilter")) Session.lyricFilter = prefs.optString("lyricFilter", Session.lyricFilter)
        if (prefs.has("listenStatsEnabled")) {
            Session.listenStatsEnabled = prefs.optBoolean("listenStatsEnabled", Session.listenStatsEnabled)
        }
        if (prefs.has("audioFxEnabled")) Session.audioFxEnabled = prefs.optBoolean("audioFxEnabled", false)
        if (prefs.has("audioFxPreset")) Session.audioFxPreset = prefs.optString("audioFxPreset", "FLAT")
        if (prefs.has("audioFxBass")) Session.audioFxBass = prefs.optDouble("audioFxBass", 0.0).toFloat()
        if (prefs.has("audioFxLoudness")) Session.audioFxLoudness = prefs.optDouble("audioFxLoudness", 0.0).toFloat()
        if (prefs.has("audioFxSpectrum")) Session.audioFxSpectrum = prefs.optBoolean("audioFxSpectrum", false)
        prefs.optJSONArray("audioFxBands")?.let { bands ->
            Session.saveAudioFxBands(
                (0 until bands.length()).map { i -> bands.optDouble(i, 0.0).toFloat() },
            )
        }
    }

    private fun restoreProfileIfSameAccount(account: JSONObject?) {
        val current = Session.info.value
        if (!current.loggedIn) return
        val imported = account ?: return
        if (!imported.optBoolean("loggedIn", false)) return
        if (imported.optString("userid") != current.userid) return
        Session.updateProfile(
            nickname = imported.optString("nickname", current.nickname).takeIf { it.isNotBlank() },
            avatar = imported.optString("avatar", current.avatar).takeIf { it.isNotBlank() },
            background = imported.optString("background", current.background).takeIf { it.isNotBlank() },
            vipType = if (imported.has("vipType")) imported.optInt("vipType", current.vipType) else current.vipType,
        )
    }

    private fun summarize(data: JSONObject): Summary {
        val queueSongs = data.optJSONObject("queue")?.optJSONArray("songs")?.length() ?: 0
        val resume = data.optJSONObject("resumePositions")?.let { obj ->
            val keys = obj.keys()
            var count = 0
            while (keys.hasNext()) {
                if (keys.next().isNotBlank()) count++
            }
            count
        } ?: 0
        return Summary(
            favorites = data.optJSONArray("favorites")?.length() ?: 0,
            history = data.optJSONArray("history")?.length() ?: 0,
            searchHistory = data.optJSONArray("searchHistory")?.length() ?: 0,
            localPlaylists = data.optJSONArray("localPlaylists")?.length() ?: 0,
            localSongs = data.optJSONArray("localSongs")?.length() ?: 0,
            queueSongs = queueSongs,
            resumePositions = resume,
            fmDisliked = data.optJSONArray("fmDisliked")?.length() ?: 0,
            hasListeningStats = data.optJSONObject("listeningStats") != null,
            hasPreferences = data.optJSONObject("preferences") != null,
        )
    }

    private fun songsFrom(arr: JSONArray): List<Song> =
        Song.listFromJson(arr.toString()).filter { it.id.isNotBlank() }

    private fun stringsFrom(arr: JSONArray): List<String> =
        (0 until arr.length()).mapNotNull { i ->
            arr.optString(i).trim().takeIf { it.isNotEmpty() }
        }
}

internal data class ImportedTheme(
    val appTheme: AppTheme,
    val themeMode: ThemeMode?,
)
