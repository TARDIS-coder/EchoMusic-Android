package com.echomusic.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 外部歌单导入：解析公开歌单链接 → 取出歌名/歌手 → 在酷狗搜索匹配 → 落地为本地歌单。
 *
 * 支持的来源（2026-12 实测可用）：
 * - 网易云音乐：`https://music.163.com/api/v6/playlist/detail?id=<id>&n=1000`
 * - QQ音乐：`https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg?disstid=<id>`
 * - 酷狗音乐：直接读取 collection id 的曲目（无需匹配）
 *
 * 酷我 / 汽水 / Spotify / Apple Music 暂未支持（需要签名或登录态）。
 */
class PlaylistImporter(private val api: KugouApi, private val client: KugouClient) {

    suspend fun import(
        input: String,
        platformOverride: ExtPlatform? = null,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): ImportedPlaylist = withContext(Dispatchers.IO) {
        val text = input.trim()
        if (text.isEmpty()) throw ApiException("请先粘贴歌单链接或 ID", -10)
        val platform = platformOverride ?: detectPlatform(text)
            ?: throw ApiException("无法识别的链接，请粘贴网易云 / QQ音乐 / 酷狗歌单分享链接", -10)
        val id = extractId(text, platform)
            ?: throw ApiException(
                when (platform) {
                    ExtPlatform.NETEASE -> "没有在链接中找到歌单 ID"
                    ExtPlatform.QQ -> "没有在链接中找到歌单 ID"
                    ExtPlatform.KUGOU -> "请粘贴包含 collection_ 的酷狗歌单 ID（暂不支持纯数字歌单号）"
                },
                -10,
            )
        when (platform) {
            ExtPlatform.KUGOU -> importKugou(id, onProgress)
            ExtPlatform.NETEASE -> importMatched(fetchNetease(id), onProgress)
            ExtPlatform.QQ -> importMatched(fetchQQ(id), onProgress)
        }
    }

    // ==================== 各平台解析 ====================

    private fun fetchNetease(id: String): ExternalPlaylist {
        val text = client.rawGet(
            "https://music.163.com/api/v6/playlist/detail?id=$id&n=1000",
            headers = mapOf("Referer" to "https://music.163.com/", "Accept" to "application/json"),
            userAgent = BROWSER_UA,
        )
        val playlist = try {
            JSONObject(text).optJSONObject("playlist")
        } catch (e: Exception) {
            null
        } ?: throw ApiException("网易云歌单不存在或无法访问")
        val tracks = ArrayList<ExternalTrack>()
        val arr = playlist.optJSONArray("tracks")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val name = t.optString("name")
                if (name.isEmpty()) continue
                val artist = joinNames(t.optJSONArray("ar"))
                tracks.add(ExternalTrack(name, artist))
            }
        }
        if (tracks.isEmpty()) throw ApiException("网易云歌单没有可读取的歌曲（可能为空或需要登录）")
        return ExternalPlaylist(
            platform = ExtPlatform.NETEASE,
            name = playlist.optString("name").ifEmpty { "网易云歌单" },
            cover = playlist.optString("coverImgUrl"),
            creator = playlist.optJSONObject("creator")?.optString("nickname").orEmpty(),
            tracks = tracks,
        )
    }

    private fun fetchQQ(id: String): ExternalPlaylist {
        val text = client.rawGet(
            "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg" +
                "?type=1&json=1&utf8=1&onlysong=0&disstid=$id&format=json&inCharset=utf8&outCharset=utf-8",
            headers = mapOf("Referer" to "https://y.qq.com/"),
            userAgent = BROWSER_UA,
        )
        val cd = try {
            JSONObject(text).optJSONArray("cdlist")?.optJSONObject(0)
        } catch (e: Exception) {
            null
        } ?: throw ApiException("QQ音乐歌单不存在或无法访问")
        val tracks = ArrayList<ExternalTrack>()
        val arr = cd.optJSONArray("songlist")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val name = t.optString("songname")
                if (name.isEmpty()) continue
                tracks.add(ExternalTrack(name, joinNames(t.optJSONArray("singer"))))
            }
        }
        if (tracks.isEmpty()) throw ApiException("QQ音乐歌单没有可读取的歌曲（可能为空或需要登录）")
        return ExternalPlaylist(
            platform = ExtPlatform.QQ,
            name = cd.optString("dissname").ifEmpty { "QQ音乐歌单" },
            cover = cd.optString("logo"),
            creator = cd.optString("nickname"),
            tracks = tracks,
        )
    }

    private suspend fun importKugou(collectionId: String, onProgress: (Int, Int) -> Unit): ImportedPlaylist {
        val songs = ArrayList<Song>()
        var name = ""
        var cover = ""
        var creator = ""
        var total = 0
        var page = 1
        while (page <= 6) {
            val tp = api.playlistTracks(collectionId, page, 60)
            tp.info?.let {
                if (it.name.isNotEmpty()) name = it.name
                if (it.cover.isNotEmpty()) cover = it.cover
                if (it.creator.isNotEmpty()) creator = it.creator
                if (it.songCount > 0) total = it.songCount
            }
            if (tp.songs.isEmpty()) break
            songs.addAll(tp.songs)
            onProgress(songs.size, total.coerceAtLeast(songs.size))
            if (songs.size >= tp.total && tp.total > 0) break
            page++
            delay(120)
        }
        if (songs.isEmpty()) throw ApiException("酷狗歌单为空或无法访问")
        val playlist = LocalPlaylist(
            id = "imp_${System.currentTimeMillis()}",
            name = name.ifEmpty { "酷狗歌单" },
            cover = cover,
            creator = creator,
            platform = ExtPlatform.KUGOU.label,
            createdAt = System.currentTimeMillis(),
            songs = songs,
        )
        return ImportedPlaylist(playlist, songs.size, songs.size)
    }

    private suspend fun importMatched(ext: ExternalPlaylist, onProgress: (Int, Int) -> Unit): ImportedPlaylist {
        val target = ext.tracks.size.coerceAtMost(MAX_TRACKS)
        val songs = ArrayList<Song>()
        val seen = HashSet<String>()
        for (i in 0 until target) {
            onProgress(i, target)
            val track = ext.tracks[i]
            val keyword = listOf(track.name, track.artist).filter { it.isNotBlank() }.joinToString(" ")
            val results = try {
                api.searchSongs(keyword, page = 1, pageSize = 5)
            } catch (e: Exception) {
                emptyList()
            }
            val best = pickBest(results, track)
            if (best != null && seen.add(best.id)) songs.add(best)
            delay(80)
        }
        onProgress(target, target)
        if (songs.isEmpty()) throw ApiException("没有匹配到酷狗曲库中的歌曲")
        val playlist = LocalPlaylist(
            id = "imp_${System.currentTimeMillis()}",
            name = ext.name.ifEmpty { "导入的歌单" },
            cover = ext.cover,
            creator = ext.creator,
            platform = ext.platform.label,
            createdAt = System.currentTimeMillis(),
            songs = songs,
        )
        return ImportedPlaylist(playlist, songs.size, ext.tracks.size)
    }

    private fun joinNames(arr: org.json.JSONArray?): String {
        if (arr == null) return ""
        val names = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val n = arr.optJSONObject(i)?.optString("name").orEmpty()
            if (n.isNotEmpty()) names.add(n)
        }
        return names.joinToString("/")
    }

    companion object {
        const val MAX_TRACKS = 200
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"

        private val NETEASE_ID = Regex("[?&#]id=(\\d+)")
        private val QQ_ID = Regex("(?:disstid|dissid)=(\\d+)")
        private val PATH_ID = Regex("(?:playlist|playlist_detail|taoge)/(\\d+)")
        private val KUGOU_COLLECTION = Regex("collection_[0-9_]+")

        fun detectPlatform(input: String): ExtPlatform? {
            val s = input.lowercase()
            return when {
                s.contains("music.163.com") -> ExtPlatform.NETEASE
                s.contains("kugou.com") || s.contains("collection_") -> ExtPlatform.KUGOU
                s.contains("qq.com") -> ExtPlatform.QQ
                else -> null
            }
        }

        fun extractId(input: String, platform: ExtPlatform): String? {
            val s = input.trim()
            return when (platform) {
                ExtPlatform.NETEASE, ExtPlatform.QQ -> NETEASE_ID.find(s)?.groupValues?.get(1)
                    ?: QQ_ID.find(s)?.groupValues?.get(1)
                    ?: PATH_ID.find(s)?.groupValues?.get(1)
                    ?: s.takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() } }
                ExtPlatform.KUGOU -> if (s.startsWith("collection_")) s else KUGOU_COLLECTION.find(s)?.value
            }
        }

        /** 名称归一化：小写、去掉括号备注与空白/标点，便于比对。 */
        fun normalizeName(raw: String): String = raw.lowercase()
            .replace(Regex("[(（\\[【].*?[)）\\]】]"), "")
            .replace(Regex("[\\s\\-_.,·'\"、，。！!?？/]+"), "")

        /** 在搜索结果里挑最匹配的一首：原名+歌手命中 > 归一化同名+歌手命中 > 原名同名 > 归一化同名 > 歌手命中 > 第一条。 */
        fun pickBest(candidates: List<Song>, track: ExternalTrack): Song? {
            if (candidates.isEmpty()) return null
            val rawName = track.name.trim().lowercase()
            val name = normalizeName(track.name)
            val artist = normalizeName(track.artist)
            fun artistHit(song: Song): Boolean {
                if (artist.isEmpty()) return false
                val a = normalizeName(song.singer)
                return a.isNotEmpty() && (a.contains(artist) || artist.contains(a))
            }
            fun rawHit(song: Song): Boolean = song.name.trim().lowercase() == rawName
            fun nameHit(song: Song): Boolean = normalizeName(song.name) == name
            candidates.firstOrNull { rawHit(it) && artistHit(it) }?.let { return it }
            candidates.firstOrNull { nameHit(it) && artistHit(it) }?.let { return it }
            candidates.firstOrNull { rawHit(it) }?.let { return it }
            candidates.firstOrNull { nameHit(it) }?.let { return it }
            if (artist.isNotEmpty()) candidates.firstOrNull { artistHit(it) }?.let { return it }
            return candidates.first()
        }
    }
}
