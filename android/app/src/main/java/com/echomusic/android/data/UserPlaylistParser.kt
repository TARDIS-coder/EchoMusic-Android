package com.echomusic.android.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户歌单（`/v7/get_all_list`）响应解析。
 *
 * 该接口的 `data` 结构没有公开文档，1.8.2 之前的实现只认 `data.info` / `data.list` / `data.data`
 * 三个数组键，且要求 `listname` 或 `specialname` 非空；一旦线上结构与假设不同，就会**静默返回空列表**，
 * 表现正是「已登录，但显示还没有酷狗歌单」。这里改成深度遍历：凡「有歌单 ID + 名称」的对象都当候选，
 * 并兼容多种字段别名（含 `data` 本身为数组、`data.info` 为 {listid: {...}} 映射的情况）。
 */
object UserPlaylistParser {
    private const val MAX_DEPTH = 6
    private const val MAX_NODES = 800

    fun parse(json: JSONObject): List<Playlist> {
        val data = json.opt("data") ?: return emptyList()
        val out = LinkedHashMap<String, Playlist>()
        collect(data, out, 0, intArrayOf(MAX_NODES))
        return out.values.toList()
    }

    /** 响应里是否带了非空 data（用于区分「真的没有歌单」与「结构不认识」）。 */
    fun hasAnyData(json: JSONObject): Boolean = when (val data = json.opt("data")) {
        null, JSONObject.NULL -> false
        is JSONObject -> data.length() > 0
        is JSONArray -> data.length() > 0
        is String -> data.isNotBlank()
        else -> true
    }

    private fun collect(node: Any?, out: MutableMap<String, Playlist>, depth: Int, budget: IntArray) {
        if (node == null || depth > MAX_DEPTH || budget[0] <= 0) return
        when (node) {
            is JSONArray -> {
                budget[0]--
                for (i in 0 until node.length()) collect(node.opt(i), out, depth + 1, budget)
            }
            is JSONObject -> {
                budget[0]--
                val playlist = playlistOf(node)
                if (playlist != null) {
                    val key = if (playlist.listId > 0) "n_${playlist.listId}_${playlist.type}" else "g_${playlist.id}"
                    if (!out.containsKey(key)) out[key] = playlist
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "songs" || k == "songlist" || k == "privilege") continue
                    collect(node.opt(k), out, depth + 1, budget)
                }
            }
        }
    }

    private fun playlistOf(o: JSONObject): Playlist? {
        val name = firstNonEmpty(o, "listname", "list_name", "specialname", "special_name", "name", "title", "list_title")
        if (name.isEmpty()) return null
        val listId = firstPositiveLong(o, "listid", "list_id", "specialid", "special_id", "listId")
        val gcid = firstNonEmpty(o, "global_collection_id", "global_collection_id_str", "collection_id")
        if (listId <= 0 && gcid.isEmpty()) return null
        val type = o.optInt("type", o.optInt("list_type", 0))
        val cover = firstNonEmpty(o, "pic", "imgurl", "img_url", "list_pic", "cover", "cover_url", "img")
        val creator = firstNonEmpty(o, "list_create_username", "nickname", "creator", "user_name", "username")
        val songCount = firstPositiveLong(o, "songcount", "song_count", "list_count", "count", "total")
        return Playlist(
            id = gcid.ifEmpty { "user_$listId" },
            name = name,
            cover = cover,
            creator = creator,
            intro = firstNonEmpty(o, "intro", "list_intro"),
            playCount = firstPositiveLong(o, "play_count", "playcount", "total_play"),
            songCount = songCount.toInt(),
            listId = listId,
            type = type,
        )
    }

    private fun firstNonEmpty(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.optString(k)
            if (v.isNotEmpty() && v != "null") return v
        }
        return ""
    }

    private fun firstPositiveLong(o: JSONObject, vararg keys: String): Long {
        for (k in keys) {
            val raw = o.opt(k)
            val v = when (raw) {
                is Number -> raw.toLong()
                is String -> raw.toLongOrNull() ?: 0L
                else -> 0L
            }
            if (v > 0L) return v
        }
        return 0L
    }
}
