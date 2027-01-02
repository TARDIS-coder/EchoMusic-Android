package com.echomusic.android.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 导入本地歌曲的结果：新增的曲目 + 跳过的重复数 + 读取失败的个数。 */
data class LocalImportResult(
    val added: List<Song>,
    val skipped: Int,
    val failed: Int,
) {
    /** 给 Snackbar 用的一句话结论。 */
    val message: String
        get() {
            if (added.isEmpty() && skipped == 0 && failed == 0) return "没有选择文件"
            val parts = mutableListOf<String>()
            if (added.isNotEmpty()) parts += "已导入 ${added.size} 首"
            if (skipped > 0) parts += "跳过 $skipped 首（已在列表中）"
            if (failed > 0) parts += "$failed 首读取失败"
            return parts.joinToString("，")
        }
}

/**
 * 本地歌曲库（2.1.1）：把用户通过系统文件选择器挑的音频文件（`content://` URI，SAF 授权）
 * 读一遍元数据后存进独立的 SharedPreferences，并保留读取权限；音频本身不复制、不搬运。
 *
 * 抓取的信息：标题 / 歌手 / 专辑 / 时长（[MediaMetadataRetriever]）+ 内嵌封面（解码成 JPEG 存到
 * `filesDir/local_covers/<id>.jpg`，卡面用 `file://` URI 交给 Coil 加载）。
 * 读不到标题时退回到文件名；连时长都读不到就当作不支持的文件跳过。
 */
object LocalLibrary {
    private const val PREFS = "echo_local"
    private const val KEY_SONGS = "songs"
    private const val COVER_DIR = "local_covers"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 已导入的本地歌曲（按导入顺序）。 */
    fun songs(context: Context): List<Song> =
        Song.listFromJson(prefs(context).getString(KEY_SONGS, null)).map { song ->
            // 兼容旧数据：之前已导入的记录里可能还存着「歌名.mp3」，读取时顺带清理显示名。
            val clean = stripAudioExtension(song.name)
            if (clean == song.name) song else song.copy(name = clean)
        }

    /** 覆盖保存列表。 */
    fun save(context: Context, songs: List<Song>) {
        prefs(context).edit().putString(KEY_SONGS, Song.listToJson(songs)).apply()
    }

    /**
     * 批量导入：逐个读元数据，已在库里（按 id 判断）的跳过；全部读完再一次性落盘。
     * 需要在 IO 线程执行（[withContext] 已经切好）。
     */
    suspend fun import(context: Context, uris: List<Uri>): LocalImportResult = withContext(Dispatchers.IO) {
        val ctx = context.applicationContext
        val existing = songs(ctx).toMutableList()
        val ids = existing.map { it.id }.toMutableSet()
        val added = mutableListOf<Song>()
        var skipped = 0
        var failed = 0
        for (uri in uris) {
            val id = "local:" + KugouSign.md5(uri.toString())
            if (id in ids) {
                skipped++
                continue
            }
            val song = runCatching { readSong(ctx, uri, id) }.getOrNull()
            if (song == null) {
                failed++
                continue
            }
            ids += id
            added += song
        }
        if (added.isNotEmpty()) save(ctx, existing + added)
        LocalImportResult(added = added, skipped = skipped, failed = failed)
    }

    /** 从列表里移除一首本地歌曲，同时删掉它的封面缓存文件。 */
    fun remove(context: Context, song: Song) {
        val ctx = context.applicationContext
        save(ctx, songs(ctx).filterNot { it.id == song.id })
        runCatching {
            val path = song.cover.removePrefix("file://")
            if (path.startsWith(ctx.filesDir.absolutePath + File.separator + COVER_DIR)) {
                File(path).delete()
            }
        }
    }

    private fun readSong(context: Context, uri: Uri, id: String): Song? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            // 部分文件的内嵌标题本身带后缀（实测出现「佛系少女.mp3」），显示前统一去掉。
            val title = stripAudioExtension(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.trim().orEmpty()
                    .ifEmpty { displayName(context, uri).substringBeforeLast('.').trim() },
            )
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim().orEmpty()
                .ifEmpty {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                        ?.trim().orEmpty()
                }
                .ifEmpty { "未知歌手" }
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim().orEmpty()
            if (title.isEmpty() && duration <= 0L) return null
            val cover = retriever.embeddedPicture?.let { saveCover(context, id, it) }.orEmpty()
            return Song(
                id = id,
                hash = "",
                name = title,
                singer = artist,
                album = album,
                durationMs = duration,
                cover = cover,
                localUri = uri.toString(),
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    /** 内嵌封面：解码后按 480px 上限压成 JPEG 存盘，返回 `file://` URI。 */
    private fun saveCover(context: Context, id: String, bytes: ByteArray): String {
        val dir = File(context.filesDir, COVER_DIR).apply { mkdirs() }
        val file = File(dir, id.substringAfter("local:") + ".jpg")
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return ""
        val scaled = if (maxOf(bitmap.width, bitmap.height) > 480) {
            val k = 480f / maxOf(bitmap.width, bitmap.height)
            android.graphics.Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * k).toInt().coerceAtLeast(1),
                (bitmap.height * k).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        file.outputStream().use { out ->
            scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
        }
        return Uri.fromFile(file).toString()
    }

    /** 文件的显示名（带后缀），拿不到就退回 URI 最后一段。 */
    private fun displayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
        }
        return uri.lastPathSegment.orEmpty()
    }

    /** 常见音频后缀：内嵌标题 / 文件名里带上时，列表展示前去掉，避免出现「歌名.mp3」。 */
    private val AUDIO_EXTENSIONS = listOf(
        ".mp3", ".flac", ".m4a", ".wav", ".ogg", ".aac", ".ape", ".wma", ".opus", ".dsf", ".dff", ".mka",
    )

    private fun stripAudioExtension(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return trimmed
        val lower = trimmed.lowercase()
        val hit = AUDIO_EXTENSIONS.firstOrNull { lower.endsWith(it) } ?: return trimmed
        return trimmed.dropLast(hit.length).trim().ifEmpty { trimmed }
    }
}
