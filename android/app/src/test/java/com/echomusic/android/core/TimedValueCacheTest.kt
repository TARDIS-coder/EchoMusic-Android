package com.echomusic.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimedValueCacheTest {
    @Test
    fun returnsValueBeforeTtlExpires() {
        val cache = TimedValueCache<String>(ttlMs = 1_000L)
        assertNull(cache.get(100L))
        cache.put(100L, "首页数据")
        assertEquals("首页数据", cache.get(100L))
        assertEquals("首页数据", cache.get(1_099L))
    }

    @Test
    fun expiresAtTtlBoundaryAndAllowsReplacement() {
        val cache = TimedValueCache<String>(ttlMs = 1_000L)
        cache.put(100L, "旧数据")
        assertNull(cache.get(1_100L))
        cache.put(2_000L, "新数据")
        assertEquals("新数据", cache.get(2_500L))
    }

    @Test
    fun clearDropsCachedValue() {
        val cache = TimedValueCache<String>(ttlMs = 1_000L)
        cache.put(0L, "x")
        cache.clear()
        assertNull(cache.get(1L))
    }

    @Test
    fun clockMovingBackwardsInvalidatesEntry() {
        val cache = TimedValueCache<String>(ttlMs = 1_000L)
        cache.put(5_000L, "x")
        assertNull(cache.get(4_999L))
    }
}
