package com.echomusic.android.data

import org.json.JSONArray
import org.json.JSONObject

/** 音质选项。param 为酷狗 URL 接口的 quality 取值。 */
enum class Quality(val param: String, val label: String) {
    STANDARD("128", "标准"),
    HIGH("320", "高品"),
    LOSSLESS("flac", "无损"),
    HIRES("high", "Hi-Res");

    companion object {
        fun fromName(name: String?): Quality = entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

data class Song(
    val id: String,
    val hash: String,
    val hash320: String = "",
    val hashFlac: String = "",
    val hashHigh: String = "",
    val albumAudioId: Long = 0L,
    val albumId: Long = 0L,
    val name: String,
    val singer: String,
    val singerId: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    val cover: String = "",
    val privilege: Int = 0,
    val payType: Int = 0,
    /** 用户歌单里的条目 ID（从歌单移除歌曲时需要），仅歌单曲目有值。 */
    val fileId: Long = 0L,
    /** 是否来自音乐云盘（播放地址走云盘接口）。 */
    val isCloud: Boolean = false,
    /** 本地歌曲的文件 URI（content://…，SAF 授权）；非空表示本地导入的音频。 */
    val localUri: String = "",
) {
    /** 是否为本机导入的本地歌曲（直接播 localUri，不走酷狗接口）。 */
    val isLocal: Boolean get() = localUri.isNotEmpty()

    /** 酷狗图片地址中的 {size} 占位符替换为实际尺寸。 */
    val coverUrl: String get() = if (cover.isEmpty()) "" else cover.replace("{size}", "480")

    /** 搜索接口里 Privilege == 10 表示需要会员或付费。 */
    val isVip: Boolean get() = privilege == 10

    fun hashFor(quality: Quality): String? = when (quality) {
        Quality.STANDARD -> hash.ifEmpty { null }
        Quality.HIGH -> hash320.ifEmpty { null }
        Quality.LOSSLESS -> hashFlac.ifEmpty { null }
        Quality.HIRES -> hashHigh.ifEmpty { null }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("hash", hash)
        put("hash320", hash320)
        put("hashFlac", hashFlac)
        put("hashHigh", hashHigh)
        put("albumAudioId", albumAudioId)
        put("albumId", albumId)
        put("name", name)
        put("singer", singer)
        put("singerId", singerId)
        put("album", album)
        put("durationMs", durationMs)
        put("cover", cover)
        put("privilege", privilege)
        put("payType", payType)
        put("fileId", fileId)
        put("isCloud", isCloud)
        put("localUri", localUri)
    }

    companion object {
        fun buildId(hash: String, albumAudioId: Long): String = "${hash}_$albumAudioId"

        fun fromJson(o: JSONObject): Song? {
            val id = o.optString("id")
            val name = o.optString("name")
            if (id.isEmpty() || name.isEmpty()) return null
            return Song(
                id = id,
                hash = o.optString("hash"),
                hash320 = o.optString("hash320"),
                hashFlac = o.optString("hashFlac"),
                hashHigh = o.optString("hashHigh"),
                albumAudioId = o.optLong("albumAudioId"),
                albumId = o.optLong("albumId"),
                name = name,
                singer = o.optString("singer"),
                singerId = o.optString("singerId"),
                album = o.optString("album"),
                durationMs = o.optLong("durationMs"),
                cover = o.optString("cover"),
                privilege = o.optInt("privilege"),
                payType = o.optInt("payType"),
                fileId = o.optLong("fileId"),
                isCloud = o.optBoolean("isCloud", false),
                localUri = o.optString("localUri"),
            )
        }

        fun listToJson(list: List<Song>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJson(raw: String?): List<Song> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { fromJson(it) } }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}

data class Playlist(
    val id: String,
    val name: String,
    val cover: String = "",
    val creator: String = "",
    val intro: String = "",
    val playCount: Long = 0L,
    val songCount: Int = 0,
    val listId: Long = 0L,
    val type: Int = 0,
) {
    val coverUrl: String get() = if (cover.isEmpty()) "" else cover.replace("{size}", "480")
}

data class RankBoard(
    val rankId: String,
    val name: String,
    val cover: String,
    val banner: String = "",
    val update: String = "",
    val intro: String = "",
    val playCount: Long = 0L,
) {
    val coverUrl: String get() = cover.replace("{size}", "400")
    val bannerUrl: String get() = banner.replace("{size}", "400")
}

data class PlaylistInfo(
    val name: String = "",
    val cover: String = "",
    val creator: String = "",
    val intro: String = "",
    val playCount: Long = 0L,
    val songCount: Int = 0,
)

data class TrackPage(
    val songs: List<Song>,
    val total: Int,
    val info: PlaylistInfo? = null,
)

data class HomeData(
    val playlists: List<Playlist>,
    val ranks: List<RankBoard>,
    val newSongs: List<Song>,
)

/** 双榜单区块：一个榜单 + 它的前几首歌（主界面「排行榜 / 热度榜」两列用）。 */
data class ChartBlock(val board: RankBoard, val songs: List<Song> = emptyList())

/** 主界面（磨砂玻璃首页）需要的全部数据。 */
data class MainFeed(
    val daily: List<Song> = emptyList(),
    val newSongs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val ranks: List<RankBoard> = emptyList(),
    val charts: List<ChartBlock> = emptyList(),
)

data class QrKey(val key: String, val img: String)

data class QrStatus(
    val status: Int,
    val token: String = "",
    val userid: String = "",
    val nickname: String = "",
    val avatar: String = "",
    val vipType: Int = 0,
)

/**
 * 酷狗账号资料（`/v3/get_my_info`），空串表示接口没给这一项。
 * [vipType]：`null` = 这次没拿到结论（保留旧值，不能把已开通的会员清掉）；`0` = 明确不是会员；`> 0` = 已开通。
 */
data class UserProfile(
    val nickname: String = "",
    val avatar: String = "",
    val background: String = "",
    val vipType: Int? = null,
)

/** 把接口给的图片地址整理成可直接加载的形式：补协议、替换 `{size}` 占位（两步都要做，顺序是先替换再补协议）。 */
fun normalizeImageUrl(raw: String): String {
    val u = raw.trim()
    if (u.isEmpty()) return ""
    val sized = u.replace("{size}", "480")
    return if (sized.startsWith("//")) "https:$sized" else sized
}

/** 歌单/榜单详情页的数据来源。 */
sealed interface PlaylistSource {
    val title: String
    val cover: String

    data class Collection(
        val id: String,
        override val title: String,
        override val cover: String = "",
        val creator: String = "",
        val intro: String = "",
        val playCount: Long = 0L,
    ) : PlaylistSource

    data class Rank(
        val rankId: String,
        override val title: String,
        override val cover: String = "",
        val update: String = "",
    ) : PlaylistSource

    data class Daily(
        override val title: String = "每日推荐",
        override val cover: String = "",
    ) : PlaylistSource

    data class UserList(
        val listId: Long,
        val type: Int,
        override val title: String,
        override val cover: String = "",
    ) : PlaylistSource

    /** 本地保存的歌单（外部歌单导入后落地）。 */
    data class Local(
        val localId: String,
        override val title: String,
        override val cover: String = "",
        val creator: String = "",
    ) : PlaylistSource
}

/** 歌单来源的稳定标识，用于「歌单维度续播」记录。 */
fun PlaylistSource.storageKey(): String = when (this) {
    is PlaylistSource.Rank -> "rank:$rankId"
    is PlaylistSource.Collection -> "col:$id"
    is PlaylistSource.Daily -> "daily"
    is PlaylistSource.UserList -> "user:$listId:$type"
    is PlaylistSource.Local -> "local:$localId"
}

// ==================== 歌词 ====================

/** raw 为酷狗返回的歌词原文（KRC 逐字文本或 LRC 文本），由调用方选择解析器。 */
data class LyricBundle(
    val raw: String,
    val wordByWord: Boolean,
    val candidates: List<LyricCandidate> = emptyList(),
    val selectedId: String = "",
)

/** 歌词候选（krcs 检索返回），用于手动切换歌词版本。 */
data class LyricCandidate(
    val id: String,
    val accessKey: String,
    val song: String = "",
    val singer: String = "",
    val durationMs: Long = 0L,
    val krcType: Int = 0,
    val source: String = "",
)

// ==================== 多维探索 ====================

enum class SearchType(val label: String) {
    SONG("歌曲"),
    ARTIST("歌手"),
    ALBUM("专辑"),
    PLAYLIST("歌单"),
}

data class ArtistInfo(
    val authorId: Long,
    val name: String,
    val avatar: String = "",
    val intro: String = "",
    val songCount: Int = 0,
    val albumCount: Int = 0,
    val mvCount: Int = 0,
    val fansCount: Long = 0L,
) {
    val avatarUrl: String get() = if (avatar.isEmpty()) "" else avatar.replace("{size}", "480")
}

data class AlbumInfo(
    val albumId: Long,
    val name: String,
    val singer: String = "",
    val singerId: String = "",
    val cover: String = "",
    val intro: String = "",
    val publishDate: String = "",
    val language: String = "",
    val songCount: Int = 0,
) {
    val coverUrl: String get() = if (cover.isEmpty()) "" else cover.replace("{size}", "480")
}

// ==================== 播放队列持久化 ====================

/** 上次播放现场：队列、当前索引、进度、播放模式与来源歌单（用于冷启动恢复与歌单续播）。 */
data class QueueState(
    val songs: List<Song>,
    val index: Int,
    val positionMs: Long,
    val sourceKey: String = "",
    val repeatMode: Int = 2,
    val shuffle: Boolean = false,
) {
    fun toJson(): String = JSONObject().apply {
        put("songs", JSONArray().also { arr -> songs.forEach { arr.put(it.toJson()) } })
        put("index", index)
        put("positionMs", positionMs)
        put("sourceKey", sourceKey)
        put("repeatMode", repeatMode)
        put("shuffle", shuffle)
    }.toString()

    companion object {
        fun fromJson(raw: String?): QueueState? {
            if (raw.isNullOrBlank()) return null
            return try {
                val o = JSONObject(raw)
                val arr = o.optJSONArray("songs") ?: return null
                val songs = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { Song.fromJson(it) } }
                if (songs.isEmpty()) return null
                QueueState(
                    songs = songs,
                    index = o.optInt("index", 0).coerceIn(0, songs.lastIndex),
                    positionMs = o.optLong("positionMs").coerceAtLeast(0L),
                    sourceKey = o.optString("sourceKey"),
                    repeatMode = o.optInt("repeatMode", 2),
                    shuffle = o.optBoolean("shuffle", false),
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

// ==================== 歌曲评论 ====================

data class Comment(
    val id: String,
    val userName: String,
    val userPic: String,
    val content: String,
    val time: String,
    val likeCount: Int,
    val replyCount: Int,
    val location: String = "",
    val images: List<String> = emptyList(),
    /** 楼中楼查询用的 `special_child_id`（childrenid）。 */
    val specialChildId: String = "",
    /** 回复对象的昵称（楼中楼里展示「回复 xxx」）。 */
    val replyTo: String = "",
)

data class CommentPage(
    val comments: List<Comment>,
    val total: Int,
    val page: Int,
    val hasMore: Boolean,
    /** 该歌曲评论池的资源 id（`childrenid`，发表评论时用）。 */
    val resourceId: String = "",
    /** 评论池名称（`歌手 - 歌名`）。 */
    val resourceName: String = "",
)

// ==================== 歌曲档案 ====================

data class QualityInfo(
    val label: String,
    val sizeBytes: Long = 0L,
    val bitrateKbps: Int = 0,
    val available: Boolean = false,
)

data class SongDetail(
    val name: String = "",
    val singer: String = "",
    val album: String = "",
    val albumId: Long = 0L,
    val cover: String = "",
    val publishDate: String = "",
    val albumPublishDate: String = "",
    val language: String = "",
    val durationMs: Long = 0L,
    val audioId: Long = 0L,
    val albumAudioId: Long = 0L,
    val qualities: List<QualityInfo> = emptyList(),
)

// ==================== 本地歌单 / 外部歌单导入 ====================

enum class ExtPlatform(val label: String) {
    NETEASE("网易云音乐"),
    QQ("QQ音乐"),
    KUGOU("酷狗音乐"),
}

data class ExternalTrack(val name: String, val artist: String)

data class ExternalPlaylist(
    val platform: ExtPlatform,
    val name: String,
    val cover: String = "",
    val creator: String = "",
    val tracks: List<ExternalTrack>,
)

data class ImportedPlaylist(
    val playlist: LocalPlaylist,
    val matched: Int,
    val total: Int,
)

data class LocalPlaylist(
    val id: String,
    val name: String,
    val cover: String = "",
    val creator: String = "",
    val platform: String = "",
    val createdAt: Long = 0L,
    val songs: List<Song> = emptyList(),
) {
    val coverUrl: String get() = if (cover.isEmpty()) "" else cover.replace("{size}", "480")

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("cover", cover)
        put("creator", creator)
        put("platform", platform)
        put("createdAt", createdAt)
        put("songs", JSONArray().also { arr -> songs.forEach { arr.put(it.toJson()) } })
    }

    companion object {
        fun fromJson(o: JSONObject): LocalPlaylist? {
            val id = o.optString("id")
            val name = o.optString("name")
            if (id.isEmpty() || name.isEmpty()) return null
            val arr = o.optJSONArray("songs")
            val songs = if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { Song.fromJson(it) }
            }
            return LocalPlaylist(
                id = id,
                name = name,
                cover = o.optString("cover"),
                creator = o.optString("creator"),
                platform = o.optString("platform"),
                createdAt = o.optLong("createdAt"),
                songs = songs,
            )
        }

        fun listToJson(list: List<LocalPlaylist>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJson(raw: String?): List<LocalPlaylist> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { fromJson(it) } }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}
