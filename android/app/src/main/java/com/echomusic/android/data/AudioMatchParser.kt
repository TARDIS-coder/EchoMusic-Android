package com.echomusic.android.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 听歌识曲响应解析。
 *
 * `/fingerprint.service/v1/music_trackid_mulit` 的返回结构没有公开文档（ref/probe22.mjs 用合成 PCM
 * 探测确认：`{"status":1,"error_code":0,"data":{},"pcm_second":".."}`，未识别时 data 为空对象）。
 * 因此这里不假设固定路径，而是深度遍历响应，挑出「同时有 hash 与歌名」的对象当作候选歌曲。
 */
object AudioMatchParser {
    private const val MAX_DEPTH = 8
    private const val MAX_NODES = 600

    fun parse(json: JSONObject): List<Song> {
        val out = ArrayList<Song>()
        val budget = intArrayOf(MAX_NODES)
        collect(json, out, 0, budget)
        return out.distinctBy { it.id }
    }

    private fun collect(node: Any?, out: MutableList<Song>, depth: Int, budget: IntArray) {
        if (node == null || depth > MAX_DEPTH || budget[0] <= 0) return
        when (node) {
            is JSONObject -> {
                budget[0]--
                songOf(node)?.let {
                    out.add(it)
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key == "privilege") continue
                    collect(node.opt(key), out, depth + 1, budget)
                }
            }
            is JSONArray -> {
                budget[0]--
                for (i in 0 until node.length()) {
                    collect(node.opt(i), out, depth + 1, budget)
                }
            }
        }
    }

    private fun songOf(o: JSONObject): Song? {
        val hash = firstNonEmpty(o, "hash", "hash_128", "filehash", "FileHash")
        if (hash.length < 8) return null
        val name = firstNonEmpty(o, "songname", "audio_name", "song_name", "filename", "name", "ori_audio_name")
        if (name.isEmpty()) return null
        val albumAudioId = firstPositiveLong(o, "album_audio_id", "mixsongid", "MixSongID", "audio_id")
        val durationMs = normalizeDuration(firstLong(o, "timelength", "duration", "time_length", "timelen"))
        val singerNode = o.optJSONArray("singerinfo")?.optJSONObject(0)
        val singer = firstNonEmpty(o, "author_name", "singername", "singer_name", "singer", "artist")
            .ifEmpty { singerNode?.optString("name").orEmpty() }
        val album = firstNonEmpty(o, "album_name", "albumname", "album")
        val cover = firstNonEmpty(o, "sizable_cover", "cover", "album_sizable_cover", "img", "image")
        return Song(
            id = Song.buildId(hash, albumAudioId),
            hash = hash,
            hash320 = o.optString("hash_320"),
            hashFlac = o.optString("hash_flac"),
            hashHigh = o.optString("hash_high").ifEmpty { o.optString("hash_super") },
            albumAudioId = albumAudioId,
            albumId = firstPositiveLong(o, "album_id", "albumid"),
            name = name,
            singer = singer,
            singerId = singerNode?.optString("id").orEmpty(),
            album = album,
            durationMs = durationMs,
            cover = cover,
        )
    }

    private fun firstNonEmpty(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.optString(k)
            if (v.isNotEmpty() && v != "null") return v
        }
        return ""
    }

    private fun firstLong(o: JSONObject, vararg keys: String): Long {
        for (k in keys) {
            val v = o.optLong(k, 0L)
            if (v > 0L) return v
        }
        return 0L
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

    /** 时长字段有的接口给毫秒、有的给秒，按数值大小归一为毫秒。 */
    private fun normalizeDuration(raw: Long): Long = when {
        raw <= 0L -> 0L
        raw in 1L..3600L -> raw * 1000L
        else -> raw
    }
}
