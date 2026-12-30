package com.echomusic.android.data

import com.echomusic.android.core.B64
import com.echomusic.android.lyrics.KrcDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * 酷狗概念版（lite）接口封装，接口路径与参数对齐 MakcRe/KuGouMusicApi。
 */
class KugouApi(private val client: KugouClient) {
    private val gateway = "https://gateway.kugou.com"

    private companion object {
        val KRC_LINE = Regex("\\[\\d+,\\d+]")
        const val SONG_COMMENT_CODE = "fc4be23b4e972707f36b8a828a93ba8a"
        const val COMMENT_HOST = "https://m.comment.service.kugou.com"
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun JSONObject.failure(): Nothing {
        val msg = optString("error_msg").ifEmpty { optString("errmsg") }.ifEmpty { optString("message") }
        val code = optInt("error_code", optInt("errcode", optInt("status", -1)))
        throw ApiException(msg.ifEmpty { "请求失败 ($code)" }, code)
    }

    // ==================== 搜索 ====================

    suspend fun searchSongs(keyword: String, page: Int = 1, pageSize: Int = 30): List<Song> = io {
        val json = client.get(
            gateway,
            "/v2/search/song",
            mapOf(
                "keyword" to keyword,
                "page" to page,
                "pagesize" to pageSize,
                "platform" to "AndroidFilter",
                "iscorrection" to 1,
                "privilegefilter" to 0,
                "area_code" to 1,
                "dopicfull" to 1,
                "clientver" to 201,
            ),
            router = "complexsearch.kugou.com",
        )
        val lists = json.optJSONObject("data")?.optJSONArray("lists") ?: return@io emptyList()
        (0 until lists.length()).mapNotNull { parseSearchSong(lists.optJSONObject(it)) }
    }

    suspend fun searchSuggest(keyword: String): List<String> = io {
        val json = client.get(
            gateway,
            "/v2/getSearchTip",
            mapOf(
                "keyword" to keyword,
                "AlbumTipCount" to 10,
                "CorrectTipCount" to 10,
                "MVTipCount" to 10,
                "MusicTipCount" to 10,
                "radiotip" to 1,
            ),
            router = "searchtip.kugou.com",
        )
        val data = json.optJSONArray("data") ?: return@io emptyList()
        val out = LinkedHashSet<String>()
        for (i in 0 until data.length()) {
            val records = data.optJSONObject(i)?.optJSONArray("RecordDatas") ?: continue
            for (j in 0 until records.length()) {
                val hint = records.optJSONObject(j)?.optString("HintInfo").orEmpty()
                if (hint.isNotEmpty()) out.add(hint)
            }
        }
        out.toList().take(10)
    }

    suspend fun hotKeywords(): List<String> = io {
        val json = client.get(
            gateway,
            "/api/v3/search/hot_tab",
            mapOf("navid" to 1, "plat" to 2),
            router = "msearch.kugou.com",
        )
        val first = json.optJSONObject("data")?.optJSONArray("list")?.optJSONObject(0) ?: return@io emptyList()
        val keywords = first.optJSONArray("keywords") ?: return@io emptyList()
        val out = LinkedHashSet<String>()
        for (i in 0 until keywords.length()) {
            val kw = keywords.optJSONObject(i)?.optString("keyword").orEmpty()
            if (kw.isNotEmpty()) out.add(kw)
        }
        out.toList().take(20)
    }

    // ==================== 首页 / 推荐 ====================

    suspend fun topPlaylists(pageSize: Int = 15): List<Playlist> = io {
        val clienttime = (System.currentTimeMillis() / 1000).toString()
        val body = JSONObject().apply {
            put("appid", KugouSign.APP_ID)
            put("mid", Session.mid)
            put("clientver", KugouSign.CLIENT_VER)
            put("platform", "android")
            put("clienttime", clienttime)
            put("userid", Session.userid.toLongOrNull() ?: 0L)
            put("module_id", 1)
            put("page", 1)
            put("pagesize", pageSize)
            put("key", KugouSign.signParamsKey(clienttime))
            put("special_recommend", JSONObject().apply {
                put("withtag", 1)
                put("withsong", 1)
                put("sort", 1)
                put("ugc", 1)
                put("is_selected", 0)
                put("withrecommend", 1)
                put("area_code", 1)
                put("categoryid", 0)
            })
            put("req_multi", 1)
            put("retrun_min", 5)
            put("return_special_falg", 1)
        }
        val json = client.post(gateway, "/v2/special_recommend", body = body, router = "specialrec.service.kugou.com")
        val list = json.optJSONObject("data")?.optJSONArray("special_list") ?: return@io emptyList()
        (0 until list.length()).mapNotNull { i ->
            val o = list.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("global_collection_id")
            val name = o.optString("specialname")
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            Playlist(
                id = id,
                name = name,
                cover = o.optString("imgurl").ifEmpty { o.optString("flexible_cover") }.ifEmpty { o.optString("pic") },
                creator = o.optString("nickname"),
                intro = o.optString("intro"),
                playCount = o.optLong("play_count"),
                songCount = o.optInt("songcount"),
            )
        }
    }

    suspend fun rankBoards(): List<RankBoard> = io {
        val json = client.get(gateway, "/ocean/v6/rank/list", mapOf("plat" to 2, "withsong" to 1, "parentid" to 0))
        val info = json.optJSONObject("data")?.optJSONArray("info") ?: return@io emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("rankid")
            val name = o.optString("rankname")
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            RankBoard(
                rankId = id,
                name = name,
                cover = o.optString("album_img_9").ifEmpty { o.optString("img_9") },
                banner = o.optString("img_9"),
                update = o.optString("update_frequency"),
                intro = o.optString("intro"),
                playCount = o.optLong("play_times"),
            )
        }
    }

    suspend fun newSongs(pageSize: Int = 12): List<Song> = io {
        val body = JSONObject().apply {
            put("show_video", 1)
            put("filter_original_remarks", 1)
            put("user_id", 0)
            put("page", 1)
            put("pagesize", pageSize)
            put("rank_id", 0)
            put("area_code", "1")
        }
        val json = client.post(gateway, "/musicadservice/container/v1/newsong_publish", body = body)
        val arr = json.optJSONArray("data") ?: return@io emptyList()
        (0 until arr.length()).mapNotNull { parseRichSong(arr.optJSONObject(it)) }
    }

    suspend fun dailyRecommend(): List<Song> = io {
        val json = client.post(
            gateway,
            "/everyday_song_recommend",
            params = mapOf("platform" to "ios"),
            router = "everydayrec.service.kugou.com",
        )
        val arr = json.optJSONObject("data")?.optJSONArray("song_list") ?: return@io emptyList()
        (0 until arr.length()).mapNotNull { parseRichSong(arr.optJSONObject(it)) }
    }

    // ==================== 榜单 / 歌单曲目 ====================

    suspend fun rankSongs(rankId: String, page: Int = 1, pageSize: Int = 50): TrackPage = io {
        val body = JSONObject().apply {
            put("show_portrait_mv", 1)
            put("show_type_total", 1)
            put("filter_original_remarks", 1)
            put("area_code", 1)
            put("pagesize", pageSize)
            put("rank_cid", 0)
            put("type", 1)
            put("page", page)
            put("rank_id", rankId.toLongOrNull() ?: 0L)
        }
        val json = client.post(gateway, "/openapi/kmr/v2/rank/audio", body = body, headers = mapOf("kg-tid" to "369"))
        val data = json.optJSONObject("data")
        val list = data?.optJSONArray("songlist")
        if (list == null) {
            if (json.optInt("status", 0) == 0 || json.optInt("error_code", 0) != 0) json.failure()
            return@io TrackPage(emptyList(), 0)
        }
        val songs = (0 until list.length()).mapNotNull { parseRankSong(list.optJSONObject(it)) }
        TrackPage(songs, data.optInt("total", songs.size))
    }

    suspend fun playlistTracks(collectionId: String, page: Int = 1, pageSize: Int = 60): TrackPage = io {
        val json = client.get(
            gateway,
            "/pubsongs/v2/get_other_list_file_nofilt",
            mapOf(
                "area_code" to 1,
                "begin_idx" to (page - 1) * pageSize,
                "plat" to 1,
                "type" to 1,
                "mode" to 1,
                "personal_switch" to 1,
                "extend_fields" to "abtags,hot_cmt,popularization",
                "pagesize" to pageSize,
                "global_collection_id" to collectionId,
            ),
        )
        val data = json.optJSONObject("data")
        if (data == null) {
            if (json.optInt("error_code", 0) != 0) json.failure()
            return@io TrackPage(emptyList(), 0)
        }
        val arr = data.optJSONArray("songs")
        val songs = if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { parseTrackSong(arr.optJSONObject(it)) }
        val info = data.optJSONObject("list_info")?.let { li ->
            PlaylistInfo(
                name = li.optString("name"),
                cover = li.optString("pic"),
                creator = li.optString("list_create_username"),
                intro = li.optString("intro"),
                playCount = li.optLong("play_count"),
                songCount = li.optInt("count"),
            )
        }
        TrackPage(songs, data.optInt("count", songs.size), info)
    }

    suspend fun userPlaylistTracks(listId: Long, type: Int, page: Int = 1, pageSize: Int = 60): TrackPage = io {
        val body = JSONObject().apply {
            put("listid", listId)
            put("userid", Session.userid)
            put("type", type)
            put("page", page)
            put("pagesize", pageSize)
            put("area_code", 1)
            put("allplatform", 1)
            put("show_cover", 1)
            put("token", Session.token)
        }
        val json = client.post(gateway, "/v4/get_list_all_file_v3", body = body, router = "cloudlist.service.kugou.com")
        val data = json.optJSONObject("data")
        if (data == null) {
            if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
            return@io TrackPage(emptyList(), 0)
        }
        val arr = data.optJSONArray("songs") ?: data.optJSONArray("songlist") ?: data.optJSONArray("info")
        val songs = if (arr == null) {
            emptyList()
        } else {
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                parseRichSong(o) ?: parseTrackSong(o)
            }
        }
        TrackPage(songs, data.optInt("count", data.optInt("total", songs.size)))
    }

    suspend fun userPlaylists(page: Int = 1, pageSize: Int = 50): List<Playlist> = io {
        val uid = Session.userid.toLongOrNull() ?: 0L
        val body = JSONObject().apply {
            put("userid", uid)
            put("token", Session.token)
            put("total_ver", 979)
            put("type", 2)
            put("page", page)
            put("pagesize", pageSize)
        }
        val json = client.post(
            gateway,
            "/v7/get_all_list",
            body = body,
            params = mapOf("plat" to 1, "userid" to uid, "token" to Session.token),
            router = "cloudlist.service.kugou.com",
        )
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        val lists = UserPlaylistParser.parse(json)
        if (lists.isEmpty() && UserPlaylistParser.hasAnyData(json)) {
            // 有数据但没解析出歌单：不要静默成「还没有酷狗歌单」，把片段抛出来便于定位字段
            val snippet = json.opt("data")?.toString().orEmpty().take(180)
            throw ApiException("歌单数据无法识别：$snippet")
        }
        lists
    }

    // ==================== 播放地址 ====================

    /**
     * 解析可播放地址：按「目标音质 → 高品 → 标准」依次尝试，直到拿到 URL。
     * 会员/付费歌曲在未登录或无权益时会全部失败。
     */
    suspend fun resolveUrl(song: Song, quality: Quality): String = io {
        if (song.isCloud) {
            cloudUrl(song)?.let { return@io it }
        }
        val order = listOf(quality, Quality.HIGH, Quality.STANDARD).distinct()
        for (q in order) {
            val hash = song.hashFor(q) ?: continue
            val url = requestUrl(song, hash, q)
            if (!url.isNullOrEmpty()) return@io url
        }
        throw ApiException("无法播放这首歌：需要酷狗会员或付费购买，登录酷狗账号后可解锁更多", -3)
    }

    private fun requestUrl(song: Song, hash: String, quality: Quality): String? {
        val lower = hash.lowercase()
        val key = KugouSign.signKey(lower, Session.mid, Session.userid, KugouSign.APP_ID)
        val json = client.get(
            gateway,
            "/v5/url",
            mapOf(
                "album_id" to song.albumId,
                "area_code" to 1,
                "hash" to lower,
                "ssa_flag" to "is_fromtrack",
                "version" to 11430,
                "page_id" to 967177915L,
                "quality" to quality.param,
                "album_audio_id" to song.albumAudioId,
                "behavior" to "play",
                "pid" to 411,
                "cmd" to 26,
                "pidversion" to 3001,
                "IsFreePart" to 0,
                "ppage_id" to "356753938,823673182,967485191",
                "cdnBackup" to 1,
                "module" to "",
                "clientver" to 11430,
                "key" to key,
            ),
            router = "trackercdn.kugou.com",
        )
        if (json.optInt("status", 0) != 1) return null
        val urls = json.optJSONArray("url")
        if (urls != null) {
            for (i in 0 until urls.length()) {
                val u = urls.optString(i)
                if (u.startsWith("http")) return u
            }
        }
        val backups = json.optJSONArray("backupUrl")
        if (backups != null) {
            for (i in 0 until backups.length()) {
                val u = backups.optString(i)
                if (u.startsWith("http")) return u
            }
        }
        return null
    }

    // ==================== 歌词 ====================

    /**
     * 歌曲歌词：krcs 检索候选 → 逐个尝试 KRC 逐字（XOR+zlib 解码）→ 退回 LRC。
     * 返回的 [LyricBundle.candidates] 保留全部候选，供界面手动切换。
     */
    suspend fun lyricBundle(song: Song): LyricBundle? = io {
        val cands = candidatesFor(song)
        var picked: LyricBundle? = null
        for (c in cands.take(5)) {
            val r = resolveLyric(c) ?: continue
            picked = LyricBundle(r.first, r.second, cands, c.id)
            break
        }
        picked
    }

    /** 按指定候选加载歌词（界面切换版本 / 手动歌词搜索后调用）。 */
    suspend fun lyricForCandidate(candidate: LyricCandidate, candidates: List<LyricCandidate> = listOf(candidate)): LyricBundle? = io {
        val r = resolveLyric(candidate) ?: return@io null
        LyricBundle(r.first, r.second, candidates, candidate.id)
    }

    /** 手动歌词搜索：按关键词重新检索候选并取第一个可用歌词。 */
    suspend fun searchLyrics(song: Song, keyword: String): LyricBundle? = io {
        val cands = searchCandidates(keyword, song.durationMs / 1000, "")
        for (c in cands.take(5)) {
            val r = resolveLyric(c) ?: continue
            return@io LyricBundle(r.first, r.second, cands, c.id)
        }
        null
    }

    private fun candidatesFor(song: Song): List<LyricCandidate> {
        val hash = song.hashFor(Quality.STANDARD)
            ?: song.hashFor(Quality.HIGH)
            ?: song.hashFor(Quality.LOSSLESS)
            ?: ""
        val keyword = listOf(song.singer, song.name).filter { it.isNotBlank() }.joinToString(" ")
        return searchCandidates(keyword, song.durationMs / 1000, hash)
    }

    private fun searchCandidates(keyword: String, durationSec: Long, hash: String): List<LyricCandidate> {
        val url = buildString {
            append("https://krcs.kugou.com/search?ver=1&man=yes&client=mobi")
            append("&keyword=").append(URLEncoder.encode(keyword, "UTF-8"))
            if (durationSec > 0) append("&duration=").append(durationSec)
            if (hash.isNotEmpty()) append("&hash=").append(hash)
        }
        val json = try {
            JSONObject(client.rawGet(url))
        } catch (e: Exception) {
            return emptyList()
        }
        val arr = json.optJSONArray("candidates") ?: return emptyList()
        val out = ArrayList<LyricCandidate>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val id = c.optString("id")
            val accessKey = c.optString("accesskey")
            if (id.isEmpty() || accessKey.isEmpty()) continue
            out.add(
                LyricCandidate(
                    id = id,
                    accessKey = accessKey,
                    song = c.optString("song"),
                    singer = c.optString("singer"),
                    durationMs = c.optLong("duration"),
                    krcType = c.optInt("krctype"),
                    source = c.optString("product_from"),
                ),
            )
        }
        return out
    }

    /** 返回 (歌词原文, 是否逐字)。KRC 优先，失败退回 LRC；都失败返回 null。 */
    private fun resolveLyric(candidate: LyricCandidate): Pair<String, Boolean>? {
        val krc = downloadLyric(candidate.id, candidate.accessKey, "krc")?.let { KrcDecoder.decodeBase64(it) }
        if (krc != null && KRC_LINE.containsMatchIn(krc)) return krc to true
        val lrc = downloadLyric(candidate.id, candidate.accessKey, "lrc")?.let { B64.decodeUtf8(it) }
            ?.trim { it == '\uFEFF' || it == '\r' || it == '\n' || it == ' ' }
        if (lrc != null && lrc.contains("[")) return lrc to false
        return null
    }

    private fun downloadLyric(id: String, accessKey: String, fmt: String): String? {
        return try {
            val json = JSONObject(
                client.rawGet("https://lyrics.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$accessKey&fmt=$fmt&charset=utf8"),
            )
            if (json.optInt("status", 0) != 200) return null
            json.optString("content").takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            null
        }
    }

    // ==================== 歌曲评论 ====================

    /** 评论主列表（按热度/时间排序，与酷狗概念版一致）。无需登录。 */
    suspend fun commentPage(song: Song, page: Int, pageSize: Int = 20): CommentPage = io {
        val json = client.get(
            gateway,
            "/commentmain/v1/cmtlist",
            mapOf(
                "code" to "fc4be23b4e972707f36b8a828a93ba8a",
                "mixsongid" to song.albumAudioId,
                "tag" to 5,
                "p" to page,
                "pagesize" to pageSize,
                "ver" to 10,
                "reply_version" to 3,
                "hidden_cmt" to 1,
                "ret_images" to 1,
                "ret_relativity_label" to 1,
                "ret_cmt_card_media_info" to 1,
                "show_star_cmts" to 1,
                "show_diversion" to 1,
                "empty_local_cache" to 1,
                "page_source" to 1,
                "area_code" to 1,
                "config_version" to 1,
                "is_show_hot_word" to 1,
                "show_classify" to 1,
                "show_subject" to 1,
                "gitversion" to "d7fd3be",
                "fakem" to "47f1cb11c3d74985969f48b7100013916b04",
                "extdata" to song.hash,
            ),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        val arr = json.optJSONArray("list") ?: JSONArray()
        val total = json.optInt("count", json.optInt("combine_count", arr.length()))
        val comments = (0 until arr.length()).mapNotNull { parseComment(arr.optJSONObject(it)) }
        val first = arr.optJSONObject(0)
        CommentPage(
            comments = comments,
            total = total,
            page = page,
            hasMore = comments.isNotEmpty() && page * pageSize < total,
            resourceId = json.optString("childrenid").ifEmpty { first?.optString("special_child_id").orEmpty() },
            resourceName = first?.optString("special_child_name").orEmpty()
                .ifEmpty { first?.optString("song_show_text").orEmpty() },
        )
    }

    /**
     * 楼层回复（楼中楼）：`childrenid` = 评论的 `special_child_id`，`tid` = 评论 id。
     * 只传 `special_id`/`tid` 会返回 `comments_num=0`，已用真实接口确认（ref/probe21.mjs）。
     */
    suspend fun commentReplies(
        song: Song,
        comment: Comment,
        page: Int,
        pageSize: Int = 20,
    ): CommentPage = io {
        val childrenId = comment.specialChildId.ifEmpty { comment.id }
        val json = client.post(
            gateway,
            "/mcomment/v1/hot_replylist",
            params = mapOf(
                "childrenid" to childrenId,
                "need_show_image" to 1,
                "p" to page,
                "pagesize" to pageSize,
                "show_classify" to 1,
                "show_hotword_list" to 1,
                "code" to SONG_COMMENT_CODE,
                "tid" to comment.id,
                "mixsongid" to song.albumAudioId,
            ),
        )
        if (json.optInt("status", 0) != 1 || json.optInt("err_code", 0) != 0) {
            if (json.optInt("status", 0) != 1) json.failure()
        }
        val arr = json.optJSONArray("list") ?: JSONArray()
        val total = json.optInt("comments_num", arr.length())
        val replies = (0 until arr.length()).mapNotNull { parseComment(arr.optJSONObject(it)) }
        CommentPage(
            comments = replies,
            total = total,
            page = page,
            hasMore = replies.isNotEmpty() && page * pageSize < total,
        )
    }

    /**
     * 发表歌曲评论（`commentsv3/add`，需登录）。`resourceId` 来自 [CommentPage.resourceId]。
     * body 为 `{"data":{"content":..,"album_audio_id":..,"images":[]}}`，整个 data 参与 key 计算。
     */
    suspend fun sendComment(song: Song, resourceId: String, resourceName: String, content: String): Boolean = io {
        if (Session.token.isEmpty() || Session.userid == "0") throw ApiException("请先登录酷狗账号")
        val data = JSONObject().apply {
            put(
                "data",
                JSONObject().apply {
                    put("content", content)
                    put("album_audio_id", song.albumAudioId)
                    put("images", JSONArray())
                },
            )
        }.toString()
        val clienttime = System.currentTimeMillis() / 1000L
        val params = linkedMapOf<String, Any?>(
            "r" to "commentsv3/add",
            "code" to SONG_COMMENT_CODE,
            "childrenid" to resourceId,
            "childrenname" to resourceName.ifEmpty { "${song.singer} - ${song.name}" },
            "kugouid" to Session.userid,
            "ver" to 6,
            "clienttoken" to Session.token,
            "appid" to KugouSign.APP_ID,
            "clientver" to KugouSign.CLIENT_VER,
            "mid" to Session.mid,
            "clienttime" to clienttime,
            "key" to KugouSign.signParamsKey("$clienttime${Session.mid}$data"),
            "uuid" to "-",
            "dfid" to Session.dfid,
        )
        val json = client.postRaw(COMMENT_HOST, "/index.php", params, data, router = "m.comment.service.kugou.com")
        if (json.optInt("status", 1) == 0 || json.optInt("err_code", 0) != 0) json.failure()
        true
    }

    /** 回复某条评论（`commentsv2/reply`，需登录）。`tid` 为被回复评论 id，`is_t` 为一楼=1。 */
    suspend fun sendReply(
        song: Song,
        resourceId: String,
        resourceName: String,
        comment: Comment,
        content: String,
    ): Boolean = io {
        if (Session.token.isEmpty() || Session.userid == "0") throw ApiException("请先登录酷狗账号")
        val clienttime = System.currentTimeMillis() / 1000L
        val params = linkedMapOf<String, Any?>(
            "r" to "commentsv2/reply",
            "code" to SONG_COMMENT_CODE,
            "childrenid" to resourceId,
            "childrenname" to resourceName.ifEmpty { "${song.singer} - ${song.name}" },
            "kugouid" to Session.userid,
            "ver" to 6,
            "clienttoken" to Session.token,
            "appid" to KugouSign.APP_ID,
            "clientver" to KugouSign.CLIENT_VER,
            "mid" to Session.mid,
            "clienttime" to clienttime,
            "key" to KugouSign.signParamsKey("$clienttime${Session.mid}"),
            "uuid" to "-",
            "dfid" to Session.dfid,
            "content" to content,
            "tid" to comment.id,
            "is_t" to 1,
            "pid" to 0,
        )
        val json = client.postRaw(COMMENT_HOST, "/index.php", params, "", router = "m.comment.service.kugou.com")
        if (json.optInt("status", 1) == 0 || json.optInt("err_code", 0) != 0) json.failure()
        true
    }

    private fun parseComment(o: JSONObject?): Comment? {
        if (o == null) return null
        val content = o.optString("content")
        val images = o.optJSONArray("images")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.optString("url")?.takeIf { it.isNotEmpty() }
            }
        } ?: emptyList()
        if (content.isBlank() && images.isEmpty()) return null
        val location = o.optString("location").ifEmpty {
            try {
                JSONObject(o.optString("extdata")).optString("city")
            } catch (e: Exception) {
                ""
            }
        }
        return Comment(
            id = o.optString("id"),
            userName = o.optString("user_name").ifEmpty { "酷狗用户" },
            userPic = o.optString("user_pic"),
            content = content,
            time = o.optString("addtime"),
            likeCount = o.optJSONObject("like")?.optInt("count", 0) ?: 0,
            replyCount = o.optInt("reply_num", o.optInt("comments_num", 0)),
            location = location,
            images = images,
            specialChildId = o.optString("special_child_id"),
            replyTo = o.optString("puser_name").ifEmpty { o.optString("puser") },
        )
    }

    // ==================== 歌曲档案 ====================

    /** 歌曲档案：基础信息 + 专辑发行信息 + 各音质文件大小/码率。 */
    suspend fun songDetail(song: Song): SongDetail = io {
        val body = JSONObject().apply {
            put("data", JSONArray().put(JSONObject().apply { put("entity_id", song.albumAudioId) }))
            put("fields", "base,audio_info")
        }
        val json = client.post(
            gateway,
            "/kmr/v2/audio",
            body = body,
            router = "openapi.kugou.com",
            headers = mapOf("KG-TID" to "238"),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        val d = json.optJSONArray("data")?.optJSONObject(0) ?: return@io SongDetail(
            name = song.name, singer = song.singer, album = song.album, cover = song.cover,
            durationMs = song.durationMs, albumAudioId = song.albumAudioId, albumId = song.albumId,
        )
        val base = d.optJSONObject("base") ?: JSONObject()
        val album = d.optJSONObject("album_info") ?: JSONObject()
        val audio = d.optJSONObject("audio_info") ?: JSONObject()
        val hashes = listOf(
            "hash" to song.hashFor(Quality.STANDARD),
            "hash_320" to song.hashFor(Quality.HIGH),
            "hash_flac" to song.hashFor(Quality.LOSSLESS),
            "hash_high" to song.hashFor(Quality.HIRES),
        )
        fun available(key: String, songHash: String?): Boolean =
            !songHash.isNullOrEmpty() || audio.optString(key).isNotEmpty()
        val qualities = listOf(
            QualityInfo("标准 128k · MP3", audio.optLong("filesize"), 128, available("hash", hashes[0].second)),
            QualityInfo("高品 320k · MP3", audio.optLong("filesize_320"), 320, available("hash_320", hashes[1].second)),
            QualityInfo("无损 FLAC", audio.optLong("filesize_flac"), audio.optInt("bitrate_flac"), available("hash_flac", hashes[2].second)),
            QualityInfo("Hi-Res", audio.optLong("filesize_high"), audio.optInt("bitrate_high"), available("hash_high", hashes[3].second)),
        )
        SongDetail(
            name = base.optString("songname").ifEmpty { song.name },
            singer = base.optString("author_name").ifEmpty { song.singer },
            album = base.optString("album_name").ifEmpty { song.album },
            albumId = base.optLong("album_id").let { if (it > 0) it else song.albumId },
            cover = album.optString("cover"),
            publishDate = base.optString("publish_date"),
            albumPublishDate = album.optString("publish_date"),
            language = base.optString("language"),
            durationMs = audio.optLong("timelength").let { if (it > 0) it else song.durationMs },
            audioId = base.optLong("audio_id"),
            albumAudioId = base.optLong("album_audio_id").let { if (it > 0) it else song.albumAudioId },
            qualities = qualities,
        )
    }

    // ==================== 扫码登录 ====================

    suspend fun qrKey(): QrKey = io {
        val json = client.get(
            "https://login-user.kugou.com",
            "/v2/qrcode",
            mapOf(
                "appid" to 1001,
                "type" to 1,
                "plat" to 4,
                "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=${KugouSign.APP_ID}&",
                "srcappid" to KugouSign.SRC_APP_ID,
            ),
            web = true,
        )
        val d = json.optJSONObject("data") ?: json.failure()
        val key = d.optString("qrcode")
        if (key.isEmpty()) json.failure()
        QrKey(key, d.optString("qrcode_img"))
    }

    suspend fun qrCheck(key: String): QrStatus = io {
        val json = client.get(
            "https://login-user.kugou.com",
            "/v2/get_userinfo_qrcode",
            mapOf(
                "plat" to 4,
                "appid" to KugouSign.APP_ID,
                "srcappid" to KugouSign.SRC_APP_ID,
                "qrcode" to key,
                "dev" to Session.dev,
            ),
            web = true,
        )
        val d = json.optJSONObject("data") ?: return@io QrStatus(-1)
        QrStatus(
            status = d.optInt("status", -1),
            token = d.optString("token"),
            userid = d.optString("userid"),
            nickname = d.firstString("nickname", "username", "user_name"),
            avatar = normalizeImageUrl(d.firstString("user_pic", "avatar", "pic", "headimg", "head_img")),
            vipType = d.optInt("vip_type", 0),
        )
    }

    /**
     * 我的账号资料（`/v3/get_my_info`，走 usercenter 路由）：
     * `p = 教材式 RSA({token, clienttime})`（lite 公钥、无填充、大写 hex），body `{visit_time, usertype, p, userid}`。
     * 扫码登录的返回经常缺头像 / 昵称，这里补齐；头像与背景图字段按多个别名容错（`pic` / `user_pic` / `avatar`、
     * `bg_pic` / `background_pic` / ...）。
     */
    suspend fun userDetail(): UserProfile = io {
        requireLogin()
        val clienttime = System.currentTimeMillis() / 1000
        val p = KugouCrypto.rsaRawEncrypt(
            "{\"token\":\"${Session.token}\",\"clienttime\":$clienttime}",
        )
        val body = JSONObject().apply {
            put("visit_time", clienttime)
            put("usertype", 1)
            put("p", p)
            put("userid", Session.userid.toLongOrNull() ?: 0L)
        }
        val json = client.post(
            gateway,
            "/v3/get_my_info",
            body = body,
            params = mapOf("plat" to 1),
            router = "usercenter.kugou.com",
        )
        val d = json.optJSONObject("data") ?: json
        // 会员字段容错：get_my_info 的 vip_type 对概念版用户经常是 0，
        // 这里再用 VipParser 翻一遍嵌套的 vip_info / vipinfo / busi_vip / main_vip / is_vip / user_type / vip_type_new
        val vip = VipParser.parse(json)
        UserProfile(
            nickname = d.firstString("nickname", "username", "user_name"),
            avatar = normalizeImageUrl(
                d.firstString("pic", "user_pic", "avatar", "headimg", "head_img", "img"),
            ),
            background = normalizeImageUrl(
                d.firstString(
                    "bg_pic", "background_pic", "bgPic", "background", "bg_img",
                    "user_bg", "bg_url", "space_bg", "cover", "back_pic",
                ),
            ),
            vipType = when {
                vip.isVip -> maxOf(d.optInt("vip_type", 0), 1)
                vip.resolved -> 0
                else -> d.optInt("vip_type", 0).takeIf { it > 0 }
            },
        )
    }

    /**
     * 概念版会员状态查询。**任何失败都返回未开通的 [VipStatus]，不抛异常**（VIP 拉不到不能影响账号资料）。
     *
     * 1. `GET https://kugouvip.kugou.com/v1/get_union_vip?busi_type=concept`
     *    （对齐 KuGouMusicApi `module/user_vip_detail.js`，token / userid 由 [KugouClient] 的公共参数带上）；
     * 2. 若抛错、或响应里根本没有可识别的会员字段（`isVip=false` 且 `resolved=false`），
     *    再试 `POST https://kugouvip.kugou.com/v2/batch_union_vipinfo`
     *    （对齐 `module/user_batch_union_vipinfo.js`：`get_type=2`、`busi_type=concept`、`useridlist=[本人]`，
     *    并带 `clientappid` / `kugouid` / `clienttoken`）。
     *
     * 未登录时直接返回未开通，不发请求。
     */
    suspend fun vipStatus(): VipStatus = io {
        if (Session.token.isEmpty() || Session.userid == "0") return@io VipStatus(false)
        val unionHost = "https://kugouvip.kugou.com"

        val first = runCatching {
            val json = client.get(unionHost, "/v1/get_union_vip", mapOf("busi_type" to "concept"))
            VipParser.parse(json)
        }.getOrNull()
        if (first != null && (first.isVip || first.resolved)) return@io first

        runCatching {
            val userid = Session.userid.toLongOrNull() ?: 0L
            val body = JSONObject().apply {
                put("get_type", "2")
                put("busi_type", "concept")
                put("useridlist", JSONArray().apply { put(userid) })
                put("clientappid", KugouSign.APP_ID.toString())
                if (userid > 0) put("kugouid", userid.toString())
                if (Session.token.isNotEmpty()) put("clienttoken", Session.token)
            }
            val json = client.post(
                unionHost,
                "/v2/batch_union_vipinfo",
                body = body,
                headers = mapOf("Content-Type" to "application/json; charset=utf-8"),
            )
            VipParser.parse(json)
        }.getOrNull() ?: VipStatus(false)
    }

    private fun JSONObject.firstString(vararg keys: String): String {
        for (k in keys) {
            val v = optString(k)
            if (v.isNotEmpty() && v != "null") return v
        }
        return ""
    }

    // ==================== 多维探索：歌手 / 专辑 / 歌单 ====================

    private val searchHost = "https://complexsearch.kugou.com"

    suspend fun searchArtists(keyword: String, page: Int = 1, pageSize: Int = 20): List<ArtistInfo> = io {
        val json = client.get(
            searchHost,
            "/v1/search/author",
            mapOf("keyword" to keyword, "page" to page, "pagesize" to pageSize, "platform" to "AndroidFilter"),
        )
        val lists = json.optJSONObject("data")?.optJSONArray("lists") ?: return@io emptyList()
        (0 until lists.length()).mapNotNull { i ->
            val o = lists.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("AuthorId")
            val name = o.optString("AuthorName")
            if (id <= 0 || name.isEmpty()) return@mapNotNull null
            ArtistInfo(
                authorId = id,
                name = name,
                avatar = o.optString("Avatar"),
                songCount = o.optInt("AudioCount"),
                albumCount = o.optInt("AlbumCount"),
                mvCount = o.optInt("VideoCount"),
                fansCount = o.optLong("FansNum"),
            )
        }
    }

    suspend fun searchAlbums(keyword: String, page: Int = 1, pageSize: Int = 20): List<AlbumInfo> = io {
        val json = client.get(
            searchHost,
            "/v1/search/album",
            mapOf("keyword" to keyword, "page" to page, "pagesize" to pageSize, "platform" to "AndroidFilter"),
        )
        val lists = json.optJSONObject("data")?.optJSONArray("lists") ?: return@io emptyList()
        (0 until lists.length()).mapNotNull { i ->
            val o = lists.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("albumid")
            val name = o.optString("albumname")
            if (id <= 0 || name.isEmpty()) return@mapNotNull null
            AlbumInfo(
                albumId = id,
                name = name,
                singer = o.optString("singer"),
                singerId = o.optString("singerid").takeIf { it.isNotEmpty() && it != "0" }.orEmpty(),
                cover = o.optString("img"),
                intro = o.optString("intro"),
                publishDate = o.optString("publish_time"),
                language = o.optString("language"),
                songCount = o.optInt("songcount"),
            )
        }
    }

    suspend fun searchPlaylists(keyword: String, page: Int = 1, pageSize: Int = 20): List<Playlist> = io {
        val json = client.get(
            searchHost,
            "/v1/search/special",
            mapOf("keyword" to keyword, "page" to page, "pagesize" to pageSize, "platform" to "AndroidFilter"),
        )
        val lists = json.optJSONObject("data")?.optJSONArray("lists") ?: return@io emptyList()
        (0 until lists.length()).mapNotNull { i ->
            val o = lists.optJSONObject(i) ?: return@mapNotNull null
            val gid = o.optString("gid")
            val name = o.optString("specialname")
            if (gid.isEmpty() || name.isEmpty()) return@mapNotNull null
            Playlist(
                id = gid,
                name = name,
                cover = o.optString("img"),
                creator = o.optString("nickname"),
                intro = o.optString("intro"),
                playCount = o.optLong("total_play_count").let { if (it > 0) it else o.optLong("play_count") },
                songCount = o.optInt("song_count"),
            )
        }
    }

    // ==================== 歌手 / 专辑 ====================

    suspend fun artistDetail(authorId: Long): ArtistInfo? = io {
        val body = JSONObject().apply { put("author_id", authorId) }
        val json = client.post(
            gateway,
            "/kmr/v3/author",
            body = body,
            router = "openapi.kugou.com",
            headers = mapOf("KG-TID" to "36"),
        )
        if (json.optInt("status", 0) != 1) return@io null
        val d = json.optJSONObject("data") ?: return@io null
        val intro = d.optJSONArray("long_intro")?.optJSONObject(0)?.optString("content").orEmpty()
        ArtistInfo(
            authorId = authorId,
            name = d.optString("author_name"),
            avatar = d.optString("sizable_avatar"),
            intro = intro,
            songCount = d.optInt("audio_count", d.optInt("song_count", 0)),
            albumCount = d.optInt("album_count"),
            mvCount = d.optInt("mv_count"),
            fansCount = d.optLong("fansnums"),
        )
    }

    suspend fun artistSongs(authorId: Long, page: Int = 1, pageSize: Int = 30): TrackPage = io {
        val ct = System.currentTimeMillis() / 1000L
        val body = JSONObject().apply {
            put("appid", KugouSign.APP_ID)
            put("clientver", KugouSign.CLIENT_VER)
            put("mid", Session.mid)
            put("clienttime", ct)
            put("key", KugouSign.signParamsKey(ct.toString()))
            put("author_id", authorId)
            put("pagesize", pageSize)
            put("page", page)
            put("sort", 1)
            put("area_code", "all")
        }
        val json = client.post(
            "https://openapi.kugou.com",
            "/kmr/v1/audio_group/author",
            body = body,
            router = "openapi.kugou.com",
            headers = mapOf("KG-TID" to "220"),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        val arr = json.optJSONArray("data") ?: return@io TrackPage(emptyList(), 0)
        val songs = (0 until arr.length()).mapNotNull { i -> parseArtistSong(arr.optJSONObject(i), authorId.toString()) }
        TrackPage(songs, json.optInt("total", songs.size))
    }

    suspend fun artistAlbums(authorId: Long, page: Int = 1, pageSize: Int = 24): List<AlbumInfo> = io {
        val ct = System.currentTimeMillis() / 1000L
        val body = JSONObject().apply {
            put("appid", KugouSign.APP_ID)
            put("clientver", KugouSign.CLIENT_VER)
            put("mid", Session.mid)
            put("clienttime", ct)
            put("key", KugouSign.signParamsKey(ct.toString()))
            put("author_id", authorId)
            put("pagesize", pageSize)
            put("page", page)
            put("sort", 1)
            put("category", 1)
            put("area_code", "all")
        }
        val json = client.post(
            gateway,
            "/kmr/v1/author/albums",
            body = body,
            router = "openapi.kugou.com",
            headers = mapOf("KG-TID" to "36"),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        val arr = json.optJSONArray("data") ?: return@io emptyList()
        (0 until arr.length()).mapNotNull { i -> parseAlbumInfo(arr.optJSONObject(i)) }
    }

    suspend fun albumDetail(albumId: Long): AlbumInfo? = io {
        val body = JSONObject().apply {
            put("data", JSONArray().put(JSONObject().apply { put("album_id", albumId) }))
            put("is_buy", 0)
            put(
                "fields",
                "album_id,album_name,publish_date,sizable_cover,intro,language,is_publish,heat,type,quality,authors,exclusive,author_name,trans_param",
            )
        }
        val json = client.post(
            gateway,
            "/kmr/v2/albums",
            body = body,
            router = "openapi.kugou.com",
            headers = mapOf("KG-TID" to "255"),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        val d = json.optJSONArray("data")?.optJSONObject(0) ?: return@io null
        val author = d.optJSONArray("authors")?.optJSONObject(0)
        AlbumInfo(
            albumId = d.optLong("album_id").let { if (it > 0) it else albumId },
            name = d.optString("album_name"),
            singer = d.optString("author_name").ifEmpty { author?.optString("author_name").orEmpty() },
            singerId = author?.optString("author_id").orEmpty(),
            cover = d.optString("sizable_cover").ifEmpty { d.optString("cover") },
            intro = d.optString("intro"),
            publishDate = d.optString("publish_date"),
            language = d.optString("language"),
            songCount = 0,
        )
    }

    suspend fun albumSongs(albumId: Long, page: Int = 1, pageSize: Int = 30): TrackPage = io {
        val body = JSONObject().apply {
            put("album_id", albumId)
            put("is_buy", "")
            put("page", page)
            put("pagesize", pageSize)
        }
        val json = client.post(
            gateway,
            "/v1/album_audio/lite",
            body = body,
            router = "openapi.kugou.com",
            headers = mapOf("KG-TID" to "255"),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        val data = json.optJSONObject("data")
        val arr = data?.optJSONArray("songs") ?: return@io TrackPage(emptyList(), 0)
        val songs = (0 until arr.length()).mapNotNull { i -> parseAlbumSong(arr.optJSONObject(i)) }
        TrackPage(songs, data.optInt("total", json.optInt("total", songs.size)))
    }

    // ==================== 私人 FM ====================

    /** 私人 FM 一批歌曲（5 首左右）。带上最近一首的 hash 可让推荐更连贯。 */
    suspend fun personalFm(lastHash: String? = null): List<Song> = io {
        val ms = System.currentTimeMillis()
        val body = JSONObject().apply {
            put("appid", KugouSign.APP_ID)
            put("clienttime", ms)
            put("mid", Session.mid)
            put("action", "play")
            put("recommend_source_locked", 0)
            put("song_pool_id", 0)
            put("callerid", 0)
            put("m_type", 1)
            put("platform", "ios")
            put("area_code", 1)
            put("remain_songcnt", 0)
            put("clientver", KugouSign.CLIENT_VER)
            put("is_overplay", 0)
            put("mode", "normal")
            put("fakem", "ca981cfc583a4c37f28d2d49000013c16a0a")
            put("key", KugouSign.signParamsKey(ms.toString()))
            if (!lastHash.isNullOrBlank()) put("hash", lastHash)
            if (Session.token.isNotEmpty()) {
                put("userid", Session.userid)
                put("kguid", Session.userid)
                put("token", Session.token)
            }
        }
        val json = client.post(gateway, "/v2/personal_recommend", body = body, router = "persnfm.service.kugou.com")
        if (json.optInt("status", 0) != 1) json.failure()
        val arr = json.optJSONObject("data")?.optJSONArray("song_list") ?: return@io emptyList()
        (0 until arr.length()).mapNotNull { i -> parseFmSong(arr.optJSONObject(i)) }
    }

    // ==================== 响应解析 ====================

    private fun parseSearchSong(o: JSONObject?): Song? {
        if (o == null) return null
        val hash = o.optString("FileHash")
        val name = o.optString("SongName")
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = o.optLong("MixSongID").let { if (it > 0) it else o.optLong("Audioid") }
        val trans = o.optJSONObject("trans_param")
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = o.optString("HQFileHash"),
            hashFlac = o.optString("SQFileHash"),
            hashHigh = o.optString("ResFileHash"),
            albumAudioId = albumAudioId,
            albumId = o.optLong("AlbumID"),
            name = name,
            singer = o.optString("SingerName"),
            singerId = o.optJSONArray("SingerId")?.optLong(0)?.takeIf { it > 0 }?.toString()
                ?: o.optJSONArray("Singers")?.optJSONObject(0)?.optString("id").orEmpty(),
            album = o.optString("AlbumName"),
            durationMs = o.optLong("Duration") * 1000L,
            cover = o.optString("Image").ifEmpty { o.optString("AlbumImage") }.ifEmpty { trans?.optString("union_cover").orEmpty() },
            privilege = o.optInt("Privilege"),
            payType = o.optInt("PayType"),
        )
    }

    private fun parseRankSong(o: JSONObject?): Song? {
        if (o == null) return null
        val audio = o.optJSONObject("audio_info") ?: JSONObject()
        val album = o.optJSONObject("album_info") ?: JSONObject()
        val hash = audio.optString("hash_128").ifEmpty { o.optString("hash") }
        val name = o.optString("songname").ifEmpty { o.optString("filename") }
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = o.optLong("album_audio_id").let { if (it > 0) it else o.optLong("audio_id") }
        val trans = o.optJSONObject("trans_param")
        val duration = audio.optLong("duration_128").let { if (it > 0) it else audio.optLong("duration") }
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = audio.optString("hash_320"),
            hashFlac = audio.optString("hash_flac"),
            hashHigh = audio.optString("hash_super"),
            albumAudioId = albumAudioId,
            albumId = o.optLong("album_id"),
            name = name,
            singer = o.optString("author_name"),
            album = album.optString("album_name"),
            durationMs = duration,
            cover = trans?.optString("union_cover").orEmpty().ifEmpty { album.optString("sizable_cover") },
        )
    }

    private fun parseTrackSong(o: JSONObject?): Song? {
        if (o == null) return null
        val hash = o.optString("hash")
        val raw = o.optString("name")
        val name = o.optString("remark").ifEmpty {
            if (raw.contains(" - ")) raw.substringAfter(" - ") else raw
        }
        if (hash.isEmpty() || name.isEmpty()) return null
        var hash320 = ""
        var hashFlac = ""
        var hashHigh = ""
        val goods = o.optJSONArray("relate_goods")
        if (goods != null) {
            for (i in 0 until goods.length()) {
                val g = goods.optJSONObject(i) ?: continue
                val h = g.optString("hash")
                if (h.isEmpty()) continue
                when (g.optInt("level")) {
                    4 -> hash320 = h
                    5 -> hashFlac = h
                    6 -> hashHigh = h
                }
            }
        }
        val albumAudioId = o.optLong("mixsongid").let { if (it > 0) it else o.optLong("add_mixsongid") }
        val trans = o.optJSONObject("trans_param")
        val album = o.optJSONObject("albuminfo")
        val singerNode = o.optJSONArray("singerinfo")?.optJSONObject(0)
        val singer = singerNode?.optString("name").orEmpty()
            .ifEmpty { if (raw.contains(" - ")) raw.substringBefore(" - ") else "" }
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = hash320,
            hashFlac = hashFlac,
            hashHigh = hashHigh,
            albumAudioId = albumAudioId,
            albumId = album?.optLong("id") ?: o.optLong("album_id"),
            name = name,
            singer = singer,
            singerId = singerNode?.optString("id").orEmpty(),
            album = album?.optString("name").orEmpty(),
            durationMs = o.optLong("timelen").let { if (it > 0) it else o.optLong("duration") * 1000L },
            cover = o.optString("cover").ifEmpty { trans?.optString("union_cover").orEmpty() },
            privilege = o.optInt("privilege"),
            fileId = o.optLong("fileid"),
        )
    }

    private fun parseRichSong(o: JSONObject?): Song? {
        if (o == null) return null
        val hash = o.optString("hash").ifEmpty { o.optString("hash_128") }
        val name = o.optString("songname").ifEmpty { o.optString("filename") }
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = o.optLong("album_audio_id").let { if (it > 0) it else o.optLong("audio_id") }
        val trans = o.optJSONObject("trans_param")
        val duration = o.optLong("timelength").let { if (it > 0) it else o.optLong("time_length") }
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = o.optString("hash_320"),
            hashFlac = o.optString("hash_flac"),
            hashHigh = o.optString("hash_super"),
            albumAudioId = albumAudioId,
            albumId = o.optLong("album_id"),
            name = name,
            singer = o.optString("author_name"),
            album = o.optString("album_name"),
            durationMs = duration,
            cover = o.optString("album_sizable_cover").ifEmpty { o.optString("sizable_cover") }
                .ifEmpty { trans?.optString("union_cover").orEmpty() },
            privilege = o.optInt("privilege"),
            payType = o.optInt("pay_type"),
            fileId = o.optLong("fileid"),
        )
    }

    /** 歌手歌曲（/kmr/v1/audio_group/author）：hash_128 / hash_320 / hash_flac / hash_high。 */
    private fun parseArtistSong(o: JSONObject?, authorId: String): Song? {
        if (o == null) return null
        val hash = o.optString("hash_128").ifEmpty { o.optString("hash") }
        val name = o.optString("audio_name").ifEmpty { o.optString("songname") }
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = o.optLong("album_audio_id").let { if (it > 0) it else o.optLong("audio_id") }
        val trans = o.optJSONObject("trans_param")
        val duration = o.optLong("timelength").let { if (it > 0) it else o.optLong("timelength_128") }
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = o.optString("hash_320"),
            hashFlac = o.optString("hash_flac"),
            hashHigh = o.optString("hash_high").ifEmpty { o.optString("hash_super") },
            albumAudioId = albumAudioId,
            albumId = o.optLong("album_id"),
            name = name,
            singer = o.optString("author_name").ifEmpty { o.optString("singer_name") },
            singerId = authorId,
            album = o.optString("album_name"),
            durationMs = duration,
            cover = trans?.optString("union_cover").orEmpty(),
            privilege = o.optInt("privilege_128", o.optInt("privilege")),
            payType = o.optInt("pay_type"),
        )
    }

    /** 歌手专辑（/kmr/v1/author/albums 与搜索结果共用字段）。 */
    private fun parseAlbumInfo(o: JSONObject?): AlbumInfo? {
        if (o == null) return null
        val id = o.optLong("album_id")
        val name = o.optString("album_name")
        if (id <= 0 || name.isEmpty()) return null
        val authors = o.optJSONArray("authors")
        return AlbumInfo(
            albumId = id,
            name = name,
            singer = o.optString("author_name").ifEmpty { authors?.optJSONObject(0)?.optString("author_name").orEmpty() },
            singerId = authors?.optJSONObject(0)?.optString("author_id").orEmpty(),
            cover = o.optString("sizable_cover").ifEmpty { o.optString("cover") },
            intro = o.optString("intro"),
            publishDate = o.optString("publish_date"),
            language = o.optString("language"),
            songCount = o.optInt("song_count", 0),
        )
    }

    /** 专辑曲目（/v1/album_audio/lite）：audio_info + base + album_info 嵌套结构。 */
    private fun parseAlbumSong(o: JSONObject?): Song? {
        if (o == null) return null
        val audio = o.optJSONObject("audio_info") ?: JSONObject()
        val base = o.optJSONObject("base") ?: JSONObject()
        val album = o.optJSONObject("album_info") ?: JSONObject()
        val trans = o.optJSONObject("trans_param")
        val hash = audio.optString("hash").ifEmpty { audio.optString("hash_128") }
        val name = base.optString("audio_name").ifEmpty { o.optString("songname") }
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = base.optLong("album_audio_id").let { if (it > 0) it else o.optLong("album_audio_id") }
        val duration = audio.optLong("duration").let { if (it > 0) it else audio.optLong("duration_128") }
        val authors = o.optJSONArray("authors")?.optJSONObject(0)
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = audio.optString("hash_320"),
            hashFlac = audio.optString("hash_flac"),
            hashHigh = audio.optString("hash_high").ifEmpty { audio.optString("hash_super") },
            albumAudioId = albumAudioId,
            albumId = base.optLong("album_id").let { if (it > 0) it else album.optLong("album_id") },
            name = name,
            singer = base.optString("author_name").ifEmpty { authors?.optString("author_name").orEmpty() },
            singerId = authors?.optString("author_id").orEmpty(),
            album = album.optString("album_name"),
            durationMs = duration,
            cover = album.optString("cover").ifEmpty { trans?.optString("union_cover").orEmpty() },
            privilege = audio.optInt("privilege", o.optInt("privilege")),
            payType = o.optInt("pay_type"),
        )
    }

    /** 私人 FM（/v2/personal_recommend → data.song_list）。 */
    private fun parseFmSong(o: JSONObject?): Song? {
        if (o == null) return null
        val hash = o.optString("hash").ifEmpty { o.optString("hash_128") }
        val name = o.optString("songname").ifEmpty { o.optString("ori_audio_name") }
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = o.optLong("mixsongid").let { if (it > 0) it else o.optLong("album_audio_id") }
        val trans = o.optJSONObject("trans_param")
        val duration = o.optLong("timelength_320").let { if (it > 0) it else o.optLong("time_length") * 1000L }
        val singerNode = o.optJSONArray("singerinfo")?.optJSONObject(0)
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = o.optString("hash_320"),
            hashFlac = o.optString("hash_flac"),
            hashHigh = o.optString("hash_high"),
            albumAudioId = albumAudioId,
            albumId = o.optLong("album_id"),
            name = name,
            singer = o.optString("author_name").ifEmpty { singerNode?.optString("name").orEmpty() },
            singerId = singerNode?.optString("id").orEmpty(),
            album = o.optString("album_name"),
            durationMs = duration,
            cover = o.optString("sizable_cover").ifEmpty { trans?.optString("union_cover").orEmpty() },
            privilege = o.optInt("privilege"),
            payType = o.optInt("pay_type"),
        )
    }

    // ==================== 音乐云盘（需登录） ====================

    private val cloudHost = "https://mcloudservice.kugou.com"

    private fun requireLogin() {
        if (Session.token.isEmpty() || Session.userid == "0") throw ApiException("请先登录酷狗账号", -401)
    }

    private fun cloudQuery(aesKey: String, clienttime: Long): LinkedHashMap<String, Any?> = linkedMapOf(
        "clienttime" to clienttime,
        "mid" to Session.mid,
        "key" to KugouSign.signParamsKey(clienttime.toString()),
        "clientver" to KugouSign.CLIENT_VER,
        "appid" to KugouSign.APP_ID,
        "p" to KugouCrypto.rsaEncrypt2(aesKey, Session.userid, Session.token),
    )

    /** 云盘响应：优先按 AES 密文解密，失败则按明文 JSON 解析（错误信息通常是明文）。 */
    private fun decryptCloud(raw: ByteArray, aesKey: String): JSONObject {
        val plainText = runCatching { KugouCrypto.aesDecrypt(raw, aesKey) }.getOrNull()
        if (plainText != null) {
            runCatching { return JSONObject(plainText) }
        }
        val text = runCatching { String(raw, Charsets.UTF_8) }.getOrDefault("")
        return runCatching { JSONObject(text) }.getOrNull()
            ?: throw ApiException("云盘返回数据无法解析", -2)
    }

    /** 云盘歌曲列表（`/v1/get_list`，AES-CBC + RSA 包装）。字段名按多个可能别名容错解析。 */
    suspend fun cloudList(page: Int, pageSize: Int = 30): List<Song> = io {
        requireLogin()
        val aesKey = KugouCrypto.randomAesKey()
        val plain = JSONObject().apply {
            put("page", page)
            put("pagesize", pageSize)
            put("getkmr", 1)
        }.toString()
        val raw = client.postBytes(
            cloudHost,
            "/v1/get_list",
            cloudQuery(aesKey, System.currentTimeMillis() / 1000L),
            KugouCrypto.aesEncrypt(plain, aesKey),
        )
        val json = decryptCloud(raw, aesKey)
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        val data = json.optJSONObject("data") ?: json
        val arr = data.optJSONArray("info") ?: data.optJSONArray("list")
            ?: data.optJSONArray("songs") ?: data.optJSONArray("data")
            ?: return@io emptyList()
        (0 until arr.length()).mapNotNull { parseCloudSong(arr.optJSONObject(it)) }
    }

    private fun parseCloudSong(o: JSONObject?): Song? {
        if (o == null) return null
        val hash = o.optString("hash").ifEmpty { o.optString("hash_128") }
        val name = o.optString("audio_name").ifEmpty { o.optString("songname") }
            .ifEmpty { o.optString("name") }.ifEmpty { o.optString("filename") }
        if (hash.isEmpty() || name.isEmpty()) return null
        val albumAudioId = o.optLong("album_audio_id").let { if (it > 0) it else o.optLong("mixsongid") }
        val fileId = o.optLong("fileid").let { if (it > 0) it else o.optLong("kv_id") }
        val timelen = o.optLong("timelen").let { if (it > 0) it else o.optLong("duration") * 1000L }
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = o.optString("hash_320"),
            hashFlac = o.optString("hash_flac"),
            hashHigh = o.optString("hash_high"),
            albumAudioId = albumAudioId,
            albumId = o.optLong("album_id"),
            name = name,
            singer = o.optString("author_name").ifEmpty { o.optString("singer_name") },
            album = o.optString("album_name"),
            durationMs = timelen,
            cover = o.optString("sizable_cover").ifEmpty { o.optString("cover") },
            fileId = fileId,
            isCloud = true,
        )
    }

    /** 云盘歌曲播放地址（`/bsstrackercdngz/v2/query_musicclound_url`）。失败返回 null 以回退曲库地址。 */
    private fun cloudUrl(song: Song): String? {
        val hash = song.hash.lowercase()
        val json = runCatching {
            client.get(
                gateway,
                "/bsstrackercdngz/v2/query_musicclound_url",
                mapOf(
                    "hash" to hash,
                    "ssa_flag" to "is_fromtrack",
                    "version" to "20102",
                    "ssl" to 0,
                    "album_audio_id" to song.albumAudioId,
                    "pid" to KugouCrypto.CLOUD_PID,
                    "audio_id" to 0,
                    "kv_id" to 2,
                    "key" to KugouCrypto.cloudKey(hash),
                    "bucket" to "musicclound",
                    "name" to song.name,
                    "with_res_tag" to 0,
                ),
            )
        }.getOrNull() ?: return null
        firstUrl(json)?.let { return it }
        return null
    }

    private fun firstUrl(json: JSONObject): String? {
        for (key in listOf("url", "backupUrl", "backup_url")) {
            val arr = json.optJSONArray(key)
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i)
                    if (u.startsWith("http")) return u
                }
            }
        }
        val data = json.optJSONObject("data")
        if (data != null) return firstUrl(data)
        val single = json.optString("url")
        return if (single.startsWith("http")) single else null
    }

    /** 删除云盘文件（`/v1/del_files`，AES + RSA）。 */
    suspend fun cloudDelete(song: Song): Boolean = io {
        requireLogin()
        if (song.fileId <= 0) throw ApiException("缺少云盘文件 ID")
        val aesKey = KugouCrypto.randomAesKey()
        val plain = JSONObject().apply {
            put(
                "data",
                JSONArray().put(
                    JSONObject().apply {
                        put("kv_id", song.fileId)
                        put("album_audio_id", song.albumAudioId)
                    },
                ),
            )
        }.toString()
        val raw = client.postBytes(
            cloudHost,
            "/v1/del_files",
            cloudQuery(aesKey, System.currentTimeMillis() / 1000L),
            KugouCrypto.aesEncrypt(plain, aesKey),
        )
        val json = decryptCloud(raw, aesKey)
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        true
    }

    // ==================== 歌单管理（需登录） ====================

    /** 新建歌单（`/cloudlist.service/v5/add_list`，type=0）。 */
    suspend fun createPlaylist(name: String): Boolean = io {
        requireLogin()
        val uid = Session.userid
        val token = Session.token
        val clienttime = System.currentTimeMillis() / 1000L
        val body = JSONObject().apply {
            put("userid", uid)
            put("token", token)
            put("total_ver", 0)
            put("name", name)
            put("type", 0)
            put("source", 1)
            put("is_pri", 0)
            put("list_create_userid", uid)
            put("list_create_listid", 0)
            put("list_create_gid", "")
            put("from_shupinmv", 0)
        }
        val json = client.post(
            gateway,
            "/cloudlist.service/v5/add_list",
            body = body,
            params = mapOf("last_time" to clienttime, "last_area" to "gztx", "userid" to uid, "token" to token),
        )
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        true
    }

    /** 收藏歌曲到歌单（`/cloudlist.service/v6/add_song`）。 */
    suspend fun addSongToPlaylist(listId: Long, song: Song): Boolean = io {
        requireLogin()
        val uid = Session.userid
        val token = Session.token
        val clienttime = System.currentTimeMillis() / 1000L
        val displayName = if (song.singer.isBlank()) song.name else "${song.singer} - ${song.name}"
        val body = JSONObject().apply {
            put("userid", uid)
            put("token", token)
            put("listid", listId)
            put("list_ver", 0)
            put("type", 0)
            put("slow_upload", 1)
            put("scene", "false;null")
            put(
                "data",
                JSONArray().put(
                    JSONObject().apply {
                        put("number", 1)
                        put("name", displayName)
                        put("hash", song.hash)
                        put("size", 0)
                        put("sort", 0)
                        put("timelen", 0)
                        put("bitrate", 0)
                        put("album_id", song.albumId)
                        put("mixsongid", song.albumAudioId)
                    },
                ),
            )
        }
        val json = client.post(
            gateway,
            "/cloudlist.service/v6/add_song",
            body = body,
            params = mapOf("last_time" to clienttime, "last_area" to "gztx", "userid" to uid, "token" to token),
        )
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        true
    }

    /** 从歌单移除歌曲（`/v4/delete_songs`，需要歌单曲目的 fileid）。 */
    suspend fun removeSongFromPlaylist(listId: Long, fileId: Long): Boolean = io {
        requireLogin()
        if (fileId <= 0) throw ApiException("缺少歌单条目 ID，无法移除")
        val body = JSONObject().apply {
            put("listid", listId)
            put("userid", Session.userid)
            put("data", JSONArray().put(JSONObject().apply { put("fileid", fileId) }))
            put("type", 0)
            put("token", Session.token)
            put("list_ver", 0)
        }
        val json = client.post(
            gateway,
            "/v4/delete_songs",
            body = body,
            router = "cloudlist.service.kugou.com",
        )
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        true
    }

    /** 删除歌单 / 取消收藏歌单（`/v2/delete_list`，AES + RSA）。`type` 1=收藏歌单，0=自建歌单。 */
    suspend fun deletePlaylist(listId: Long, type: Int = 1): Boolean = io {
        requireLogin()
        val aesKey = KugouCrypto.randomAesKey()
        val plain = JSONObject().apply {
            put("listid", listId)
            put("total_ver", 0)
            put("type", type)
        }.toString()
        val clienttime = System.currentTimeMillis() / 1000L
        val params = linkedMapOf<String, Any?>(
            "clienttime" to clienttime,
            "key" to KugouSign.signParamsKey(clienttime.toString()),
            "last_area" to "gztx",
            "clientver" to KugouSign.CLIENT_VER,
            "appid" to KugouSign.APP_ID,
            "last_time" to clienttime,
            "p" to KugouCrypto.rsaEncrypt2(aesKey, Session.userid, Session.token),
        )
        val raw = client.postBytes(
            gateway,
            "/v2/delete_list",
            params,
            plain.toByteArray(Charsets.UTF_8),
            router = "cloudlist.service.kugou.com",
            contentType = "application/json; charset=UTF-8",
        )
        val json = decryptCloud(raw, aesKey)
        if (json.optInt("status", 1) == 0 || json.optInt("error_code", 0) != 0) json.failure()
        true
    }

    // ==================== 听歌识曲 ====================

    /**
     * 听歌识曲：上传 16bit 单声道 PCM（8kHz），返回候选歌曲列表。
     * 端点/参数对齐 KuGouMusicApi module/audio_match.js；二进制 body 的原始字节参与签名。
     */
    suspend fun recognize(pcm: ByteArray): List<Song> = io {
        val json = client.postSignedBytes(
            gateway,
            "/fingerprint.service/v1/music_trackid_mulit",
            params = mapOf(
                "fpid" to System.currentTimeMillis(),
                "area_code" to 1,
                "include_unpublish" to 1,
                "useid" to (Session.userid.toLongOrNull() ?: 0L),
                "multi_result" to 1,
            ),
            body = pcm,
            headers = mapOf("User-Agent" to "KuGou/11490 (Android)"),
        )
        if (json.optInt("status", 0) != 1) json.failure()
        AudioMatchParser.parse(json)
    }

    // ==================== 通用 ====================

    /** 拉取任意公开文本（用于应用更新检查的 JSON）：可取消、短超时的异步 GET。 */
    suspend fun fetchText(url: String): String = client.rawGetAsync(url)
}
