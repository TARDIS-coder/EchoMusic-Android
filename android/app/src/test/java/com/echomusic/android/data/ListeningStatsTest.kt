package com.echomusic.android.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningStatsTest {

    @Test
    fun bucketOfMapsHourToTwoHourBucket() {
        assertEquals(0, ListeningStats.bucketOf(0))
        assertEquals(0, ListeningStats.bucketOf(1))
        assertEquals(1, ListeningStats.bucketOf(2))
        assertEquals(6, ListeningStats.bucketOf(12))
        assertEquals(11, ListeningStats.bucketOf(23))
        // 越界一律夹到边界
        assertEquals(0, ListeningStats.bucketOf(-5))
        assertEquals(11, ListeningStats.bucketOf(99))
    }

    @Test
    fun bucketsOfMissingOrBrokenDataIsAllZero() {
        assertEquals(12, ListeningStats.BUCKETS)
        assertTrue(ListeningStats.buckets(null, "2026-12-30").all { it == 0 })
        assertTrue(ListeningStats.buckets("not json", "2026-12-30").all { it == 0 })
        assertTrue(ListeningStats.buckets("{}", "2026-12-30").all { it == 0 })
        assertTrue(ListeningStats.buckets("""{"2026-12-29":[1,2]}""", "2026-12-30").all { it == 0 })
    }

    @Test
    fun addSecondsAccumulatesInBucketAndKeepsOtherDays() {
        var json = ListeningStats.addSeconds(null, "2026-12-29", 3, 120)
        json = ListeningStats.addSeconds(json, "2026-12-30", 0, 60)
        json = ListeningStats.addSeconds(json, "2026-12-30", 0, 30)
        json = ListeningStats.addSeconds(json, "2026-12-30", 11, 45)

        val today = ListeningStats.buckets(json, "2026-12-30")
        assertEquals(90, today[0])
        assertEquals(45, today[11])
        assertEquals(0, today[1])
        assertEquals(135, ListeningStats.totalSeconds(today))

        val yesterday = ListeningStats.buckets(json, "2026-12-29")
        assertEquals(120, yesterday[3])
    }

    @Test
    fun shortArraysArePaddedAndNonPositiveSecondsIgnored() {
        var json = ListeningStats.addSeconds("""{"2026-12-30":[10,20]}""", "2026-12-30", 2, 30)
        json = ListeningStats.addSeconds(json, "2026-12-30", 5, 0)
        json = ListeningStats.addSeconds(json, "2026-12-30", 5, -10)
        val buckets = ListeningStats.buckets(json, "2026-12-30")
        assertEquals(10, buckets[0])
        assertEquals(20, buckets[1])
        assertEquals(30, buckets[2])
        assertEquals(0, buckets[5])
        assertEquals(60, ListeningStats.totalSeconds(buckets))
    }

    @Test
    fun bucketIndexIsClamped() {
        val json = ListeningStats.addSeconds(null, "2026-12-30", 99, 15)
        val buckets = ListeningStats.buckets(json, "2026-12-30")
        assertEquals(15, buckets[11])
    }

    @Test
    fun oldDaysArePrunedToFourteen() {
        var json: String? = null
        for (day in 1..16) {
            val key = "2026-01-%02d".format(day)
            json = ListeningStats.addSeconds(json, key, 0, 60)
        }
        val all = JSONObject(json!!)
        val keys = all.keys().asSequence().toList().sorted()
        assertEquals(14, keys.size)
        assertEquals("2026-01-03", keys.first())
        assertEquals("2026-01-16", keys.last())
        assertFalse(all.has("2026-01-01"))
        assertTrue(all.has("2026-01-16"))
    }
}
