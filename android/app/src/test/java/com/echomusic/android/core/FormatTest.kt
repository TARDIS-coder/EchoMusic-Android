package com.echomusic.android.core

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun formatsDuration() {
        assertEquals("00:00", Format.time(0))
        assertEquals("00:00", Format.time(-5))
        assertEquals("00:59", Format.time(59_999))
        assertEquals("01:05", Format.time(65_000))
        assertEquals("60:00", Format.time(3_600_000))
    }

    @Test
    fun formatsPlayCount() {
        assertEquals("0", Format.count(0))
        assertEquals("9999", Format.count(9999))
        assertEquals("1.2万", Format.count(12_345))
        assertEquals("1.2亿", Format.count(123_456_789))
    }

    @Test
    fun greetingByHour() {
        assertEquals("早上好", Format.greeting(8))
        assertEquals("下午好", Format.greeting(14))
        assertEquals("晚上好", Format.greeting(20))
        assertEquals("夜深了", Format.greeting(2))
    }
}
