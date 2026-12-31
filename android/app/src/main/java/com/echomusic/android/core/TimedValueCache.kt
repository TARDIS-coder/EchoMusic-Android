package com.echomusic.android.core

/**
 * 只保存最近一次成功结果的短时缓存（例如首页聚合数据）。
 * 时间由调用方传入单调毫秒，便于测试；时间为负增长（时钟回拨）时也按失效处理。
 */
class TimedValueCache<T>(private val ttlMs: Long) {
    private var value: T? = null
    private var storedAtMs: Long = 0L
    private var present = false

    init {
        require(ttlMs > 0L) { "ttlMs must be positive" }
    }

    @Synchronized
    fun get(nowMs: Long): T? {
        if (!present) return null
        val age = nowMs - storedAtMs
        if (age < 0L || age >= ttlMs) {
            present = false
            value = null
            return null
        }
        return value
    }

    @Synchronized
    fun put(nowMs: Long, newValue: T) {
        value = newValue
        storedAtMs = nowMs
        present = true
    }

    @Synchronized
    fun clear() {
        present = false
        value = null
        storedAtMs = 0L
    }
}
