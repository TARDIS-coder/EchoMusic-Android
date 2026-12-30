package com.echomusic.android.core

import com.echomusic.android.data.ApiException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Calendar
import java.util.Locale

object Format {
    fun time(ms: Long): String {
        val totalSec = (if (ms > 0) ms else 0L) / 1000L
        return String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
    }

    fun count(n: Long): String = when {
        n <= 0L -> "0"
        n >= 100_000_000L -> String.format(Locale.CHINA, "%.1f亿", n / 100_000_000.0)
        n >= 10_000L -> String.format(Locale.CHINA, "%.1f万", n / 10_000.0)
        else -> n.toString()
    }

    fun greeting(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String = when (hour) {
        in 5..11 -> "早上好"
        in 12..17 -> "下午好"
        in 18..22 -> "晚上好"
        else -> "夜深了"
    }

    /** 把异常转换为适合展示给用户的中文提示。 */
    fun friendlyMessage(e: Throwable): String = when (e) {
        is ApiException -> e.message ?: "请求失败，请稍后重试"
        is UnknownHostException -> "网络不可用，请检查网络连接"
        is SocketTimeoutException -> "请求超时，请稍后重试"
        else -> e.message?.takeIf { it.isNotBlank() } ?: "出了点小问题，请稍后重试"
    }
}
