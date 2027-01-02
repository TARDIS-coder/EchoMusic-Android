package com.echomusic.android.data

import com.echomusic.android.BuildConfig
import com.echomusic.android.core.AppUpdate
import com.echomusic.android.core.TimedValueCache
import com.echomusic.android.core.UpdateCard
import com.echomusic.android.core.UpdateCheckResult
import com.echomusic.android.core.UpdateInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** 业务数据入口：聚合接口调用，供 UI 与播放服务使用。 */
class MusicRepository(private val api: KugouApi) {
    /** 外部歌单导入（复用 api 与独立 OkHttp 通道）。 */
    val importer: PlaylistImporter by lazy { PlaylistImporter(api, KugouClient()) }

    private val mainFeedCache = TimedValueCache<MainFeed>(MAIN_FEED_TTL_MS)
    private val mainFeedMutex = Mutex()
    private val profileSyncMutex = Mutex()
    private var profileSyncedFor: String = ""
    private var profileSyncedAtMs: Long = 0L

    suspend fun home(): HomeData = coroutineScope {
        val playlists = async { api.topPlaylists() }
        val ranks = async { api.rankBoards() }
        val newSongs = async { api.newSongs(12) }
        HomeData(playlists.await(), ranks.await(), newSongs.await())
    }

    suspend fun searchSongs(keyword: String, page: Int = 1): List<Song> = api.searchSongs(keyword, page)

    /**
     * 主界面数据：每日推荐（舞台唱片）+ 新歌速递（故事卡）+ 推荐歌单 + 两个榜单（各取前 3 首）。
     * 任一附加区块失败时降级为空，不影响首屏其余内容。
     */
    fun cachedMainFeed(): MainFeed? = mainFeedCache.get(monotonicMs())

    suspend fun mainFeed(forceRefresh: Boolean = false): MainFeed {
        if (!forceRefresh) mainFeedCache.get(monotonicMs())?.let { return it }
        return mainFeedMutex.withLock {
            if (!forceRefresh) mainFeedCache.get(monotonicMs())?.let { return@withLock it }
            val feed = fetchMainFeed()
            mainFeedCache.put(monotonicMs(), feed)
            feed
        }
    }

    /**
     * 启动页预热与主界面补拉共用的账号资料静默同步。
     *
     * 同一用户 5 分钟内只真正请求一次；并发调用会被 [profileSyncMutex] 串行化，
     * 后到的调用会直接复用先到的结果，因此启动页和 [ui.AppRoot] 不会各拉一次。
     * 返回是否真正发起了同步并成功更新。
     */
    suspend fun syncProfileOnce(): Boolean {
        val info = Session.info.value
        if (!info.loggedIn) return false
        return profileSyncMutex.withLock {
            val now = monotonicMs()
            if (profileSyncedFor == info.userid && now - profileSyncedAtMs < PROFILE_SYNC_TTL_MS) {
                return@withLock false
            }
            val profile = try {
                userDetail()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            } ?: return@withLock false
            Session.updateProfile(profile.nickname, profile.avatar, profile.background, profile.vipType)
            profileSyncedFor = info.userid
            profileSyncedAtMs = monotonicMs()
            true
        }
    }

    private suspend fun fetchMainFeed(): MainFeed = coroutineScope {
        // 可选区块失败时降级为空，但协程取消必须继续向上传播，不能把半成品或取消误当成成功缓存。
        val dailyDeferred = async { optional(emptyList()) { api.dailyRecommend() } }
        val h = home()
        val daily = dailyDeferred.await()
        val boards = h.ranks.take(2)
        val chartDeferred = boards.map { board ->
            async {
                ChartBlock(
                    board = board,
                    songs = optional(emptyList()) { api.rankSongs(board.rankId, 1, 3).songs },
                )
            }
        }
        MainFeed(
            daily = daily,
            newSongs = h.newSongs,
            playlists = h.playlists,
            ranks = h.ranks,
            charts = chartDeferred.map { it.await() },
        )
    }

    private suspend fun <T> optional(fallback: T, block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        fallback
    }

    private fun monotonicMs(): Long = System.nanoTime() / 1_000_000L

    suspend fun hotKeywords(): List<String> = api.hotKeywords()

    suspend fun rankBoards(): List<RankBoard> = api.rankBoards()

    suspend fun suggest(keyword: String): List<String> = api.searchSuggest(keyword)

    suspend fun page(source: PlaylistSource, page: Int): TrackPage = when (source) {
        is PlaylistSource.Rank -> api.rankSongs(source.rankId, page)
        is PlaylistSource.Collection -> api.playlistTracks(source.id, page)
        is PlaylistSource.Daily -> {
            val list = api.dailyRecommend()
            TrackPage(list, list.size)
        }
        is PlaylistSource.UserList -> api.userPlaylistTracks(source.listId, source.type, page)
        is PlaylistSource.Local -> {
            val local = Session.localPlaylists().firstOrNull { it.id == source.localId }
            val songs = local?.songs ?: emptyList()
            TrackPage(songs, songs.size)
        }
    }

    suspend fun lyric(song: Song): LyricBundle? = api.lyricBundle(song)

    suspend fun lyricByCandidate(candidate: LyricCandidate, candidates: List<LyricCandidate>): LyricBundle? =
        api.lyricForCandidate(candidate, candidates)

    suspend fun searchLyrics(song: Song, keyword: String): LyricBundle? = api.searchLyrics(song, keyword)

    // ---------- 多维探索（B2） ----------

    suspend fun searchArtists(keyword: String, page: Int = 1): List<ArtistInfo> = api.searchArtists(keyword, page)

    suspend fun searchAlbums(keyword: String, page: Int = 1): List<AlbumInfo> = api.searchAlbums(keyword, page)

    suspend fun searchPlaylists(keyword: String, page: Int = 1): List<Playlist> = api.searchPlaylists(keyword, page)

    suspend fun artistInfo(authorId: Long): ArtistInfo? = api.artistDetail(authorId)

    suspend fun artistSongs(authorId: Long, page: Int = 1): TrackPage = api.artistSongs(authorId, page)

    suspend fun artistAlbums(authorId: Long, page: Int = 1): List<AlbumInfo> = api.artistAlbums(authorId, page)

    suspend fun albumInfo(albumId: Long): AlbumInfo? = api.albumDetail(albumId)

    suspend fun albumSongs(albumId: Long, page: Int = 1): TrackPage = api.albumSongs(albumId, page)

    // ---------- 私人 FM（B3） ----------

    suspend fun fm(lastHash: String? = null): List<Song> = api.personalFm(lastHash)

    suspend fun comments(song: Song, page: Int): CommentPage = api.commentPage(song, page)

    // ---------- 评论互动（B5） ----------

    suspend fun commentReplies(song: Song, comment: Comment, page: Int): CommentPage =
        api.commentReplies(song, comment, page)

    suspend fun sendComment(song: Song, resourceId: String, resourceName: String, content: String): Boolean =
        api.sendComment(song, resourceId, resourceName, content)

    suspend fun sendReply(
        song: Song,
        resourceId: String,
        resourceName: String,
        comment: Comment,
        content: String,
    ): Boolean = api.sendReply(song, resourceId, resourceName, comment, content)

    // ---------- 音乐云盘（B6，需登录） ----------

    suspend fun cloudSongs(page: Int): List<Song> = api.cloudList(page)

    suspend fun cloudDelete(song: Song): Boolean = api.cloudDelete(song)

    // ---------- 歌单管理（B6，需登录） ----------

    suspend fun createPlaylist(name: String): Boolean = api.createPlaylist(name)

    suspend fun addToPlaylist(listId: Long, song: Song): Boolean = api.addSongToPlaylist(listId, song)

    suspend fun removeFromPlaylist(listId: Long, fileId: Long): Boolean = api.removeSongFromPlaylist(listId, fileId)

    suspend fun deletePlaylist(listId: Long, type: Int): Boolean = api.deletePlaylist(listId, type)

    // ---------- 听歌识曲 ----------

    suspend fun recognize(pcm: ByteArray): List<Song> = api.recognize(pcm)

    // ---------- 应用更新 ----------

    /**
     * 检查更新：并发拉取每个源（单源请求 3/4/5 秒超时、可取消），一旦有受支持的源给出
     * 比当前版本新的清单就立刻采用；只收到旧清单时等待 [settleMs] 宽限，避免 CDN 缓存漏版本。
     * 桥接版优先读新通道 `update-next.json`，全部不可达时回退旧通道 `update.json`。
     */
    suspend fun checkUpdate(
        urls: List<String> = AppUpdate.NEXT_UPDATE_URLS,
        currentCode: Int = BuildConfig.VERSION_CODE,
        settleMs: Long = 1_500L,
    ): UpdateCheckResult {
        val primary = checkSources(urls, currentCode, settleMs)
        // 新通道整体不可达时回退旧通道：旧通道最高只到桥接版，不会把 2.2.0 误发给旧客户端。
        if (primary is UpdateCheckResult.Failed && urls == AppUpdate.NEXT_UPDATE_URLS) {
            return checkSources(AppUpdate.UPDATE_URLS, currentCode, settleMs)
        }
        return primary
    }

    private suspend fun checkSources(
        urls: List<String>,
        currentCode: Int,
        settleMs: Long,
    ): UpdateCheckResult = coroutineScope {
        val inbox = Channel<Fetched>(Channel.UNLIMITED)
        // 同一轮检查共用一个防缓存分桶，保证多个镜像请求落在同一份「新鲜」清单上。
        val bucket = AppUpdate.cacheBucket()
        val jobs = urls.map { url ->
            launch {
                val raw = try {
                    api.fetchText(AppUpdate.bust(url, bucket))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                inbox.trySend(Fetched(raw))
            }
        }
        var best: UpdateInfo? = null
        var received = 0
        var graceEnd = 0L
        try {
            while (received < urls.size) {
                val item: Fetched = if (graceEnd > 0L) {
                    val left = graceEnd - System.currentTimeMillis()
                    if (left <= 0L) break
                    withTimeoutOrNull(left) { inbox.receive() } ?: break
                } else {
                    inbox.receive()
                }
                received++
                val info = AppUpdate.parse(item.raw ?: continue) ?: continue
                // 协议要求高于当前客户端的版本不参与比较；旧通道里受支持的版本仍然可选。
                if (!AppUpdate.isProtocolSupported(info)) continue
                if (best == null || info.versionCode > best!!.versionCode) best = info
                val cur = best
                if (cur != null && AppUpdate.isNewer(cur.versionCode, currentCode)) {
                    return@coroutineScope UpdateCheckResult.Available(resolveUpdateCard(cur))
                }
                if (graceEnd == 0L) graceEnd = System.currentTimeMillis() + settleMs
            }
            val b = best
            when {
                b == null -> UpdateCheckResult.Failed()
                AppUpdate.isNewer(b.versionCode, currentCode) -> UpdateCheckResult.Available(resolveUpdateCard(b))
                else -> UpdateCheckResult.UpToDate(current = currentCode, latest = b.versionCode)
            }
        } finally {
            jobs.forEach { it.cancel() }
            inbox.close()
        }
    }

    /**
     * 解析独立更新卡片：优先使用清单内联配置；带 cardUrl 时再取一次远程卡片描述。
     * 远程请求最多 3 秒且只接受协议 v1 的 JSON，失败时完整保留内联配置，不阻塞更新检查。
     */
    private suspend fun resolveUpdateCard(info: UpdateInfo): UpdateInfo {
        val inline = info.updateCard ?: return info
        if (!inline.isMajor || inline.cardUrl.isBlank()) return info
        val raw = try {
            withTimeoutOrNull(3_000L) { api.fetchText(inline.cardUrl) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        val remote = raw?.let { UpdateCard.parse(it, fallback = inline, allowCardUrl = false) }
        return info.copy(updateCard = remote ?: inline)
    }

    /** 单个更新源的拉取结果（`raw == null` 表示该源失败/超时）。 */
    private data class Fetched(val raw: String?)

    private companion object {
        /** 首页聚合数据的内存缓存有效期：5 分钟。 */
        const val MAIN_FEED_TTL_MS = 5 * 60 * 1000L

        /** 启动预热后，同一账号资料的复用有效期：5 分钟。 */
        const val PROFILE_SYNC_TTL_MS = 5 * 60 * 1000L
    }

    suspend fun songDetail(song: Song): SongDetail = api.songDetail(song)

    suspend fun importPlaylist(input: String, platform: ExtPlatform?, onProgress: (Int, Int) -> Unit): ImportedPlaylist =
        importer.import(input, platform, onProgress)

    suspend fun qrKey(): QrKey = api.qrKey()

    suspend fun qrCheck(key: String): QrStatus = api.qrCheck(key)

    /**
     * 账号资料补全（昵称 / 头像 / 背景图 / 会员状态）：扫码登录返回不全时再拉一次。
     *
     * 会员状态在 `/v3/get_my_info` 之外再查一次概念版会员接口（[KugouApi.vipStatus]）：
     * - vipStatus 判出会员 → `vipType = 1`（不论 get_my_info 怎么说）；
     * - vipStatus 明确给出「非会员」（`resolved = true`）→ `vipType = 0`，让过期的会员状态能被清掉；
     * - vipStatus 拿不到结论（抛错 / 未登录 / 响应里没有会员字段）→ 保留 get_my_info 解析到的值；
     *   若 get_my_info 也没给（`null`），调用方 `Session.updateProfile` 会保留旧的已开通状态，不会误清。
     */
    suspend fun userDetail(): UserProfile {
        val profile = api.userDetail()
        val vip = runCatching { api.vipStatus() }.getOrNull()
        val vipType = when {
            vip == null -> profile.vipType
            vip.isVip -> 1
            vip.resolved -> 0
            else -> profile.vipType
        }
        return profile.copy(vipType = vipType)
    }

    suspend fun userPlaylists(): List<Playlist> = api.userPlaylists()

    suspend fun resolveUrl(song: Song, quality: Quality): String = api.resolveUrl(song, quality)
}
