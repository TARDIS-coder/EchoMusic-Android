package com.echomusic.android.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地听歌时长统计（「我的」页听歌时长柱状图的数据源）。
 *
 * 存储结构：`{"2026-12-30":[桶0..桶11]}`，每天 12 个桶，每桶 2 小时（0:00-2:00、2:00-4:00 … 22:00-24:00），
 * 单位秒。全部是纯 JSON 运算，便于单测。
 */
object ListeningStats {
    const val BUCKETS = 12
    private const val MAX_DAYS = 14

    fun bucketOf(hour: Int): Int = hour.coerceIn(0, 23) / 2

    /** 取某天的 12 个桶（秒），没有记录时返回全 0。 */
    fun buckets(json: String?, dateKey: String): IntArray {
        val out = IntArray(BUCKETS)
        val all = parse(json) ?: return out
        val arr = all.optJSONArray(dateKey) ?: return out
        for (i in 0 until minOf(BUCKETS, arr.length())) out[i] = arr.optInt(i).coerceAtLeast(0)
        return out
    }

    fun totalSeconds(buckets: IntArray): Int = buckets.sum()

    /** 给某天某桶加秒数，返回新的 JSON 字符串（顺带裁掉超过 [MAX_DAYS] 天的旧记录）。 */
    fun addSeconds(json: String?, dateKey: String, bucket: Int, seconds: Int): String {
        val all = parse(json) ?: JSONObject()
        if (seconds <= 0) return all.toString()
        val existing = all.optJSONArray(dateKey)
        val values = IntArray(BUCKETS) { i -> existing?.optInt(i)?.coerceAtLeast(0) ?: 0 }
        values[bucket.coerceIn(0, BUCKETS - 1)] += seconds
        val arr = JSONArray()
        for (v in values) arr.put(v)
        all.put(dateKey, arr)
        prune(all)
        return all.toString()
    }

    private fun prune(all: JSONObject) {
        val keys = ArrayList<String>()
        val it = all.keys()
        while (it.hasNext()) keys.add(it.next())
        if (keys.size <= MAX_DAYS) return
        keys.sort()
        for (k in keys.dropLast(MAX_DAYS)) all.remove(k)
    }

    private fun parse(json: String?): JSONObject? {
        if (json.isNullOrBlank()) return null
        return try {
            JSONObject(json)
        } catch (e: Exception) {
            null
        }
    }
}
