package com.echomusic.android.data

/**
 * 启动页静默预热：从首页聚合数据里收集需要预取的封面 URL。
 *
 * - 覆盖每日推荐、新歌、榜单（榜单封面 + 歌曲封面）和推荐歌单；
 * - 使用模型自带的 `coverUrl`，因此 `{size}` 占位符已经被替换成真实尺寸；
 * - 去重后限制数量，避免启动时同时发起过多图片请求。
 */
fun mainFeedCoverUrls(feed: MainFeed, limit: Int = 24): List<String> = buildList {
    addAll(feed.daily.map { it.coverUrl })
    addAll(feed.newSongs.map { it.coverUrl })
    feed.charts.forEach { block ->
        add(block.board.coverUrl)
        addAll(block.songs.map { it.coverUrl })
    }
    addAll(feed.ranks.map { it.coverUrl })
    addAll(feed.playlists.map { it.coverUrl })
}.filter { it.isNotBlank() }.distinct().take(limit.coerceAtLeast(0))
