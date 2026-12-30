package com.echomusic.android.core

/**
 * 「检查更新」页的隐藏彩蛋（1.19.0）：
 * 在「已是最新」的版本卡片（海报卡）上**连续点击 10 次**，卡片原地旋转 3 圈，
 * 然后「推送」一个版本号为 [FAKE_VERSION_NAME]（9.9.9）的新版本 —— 实际上它就是当前版本
 * （下载地址指向当前版本的 release APK，更新说明写成一份普通更新日志，不暴露这是彩蛋）。
 */
object EasterEgg {
    /** 连续点击多少次触发。 */
    const val TAPS_REQUIRED = 10

    /** 卡片旋转圈数。 */
    const val SPINS = 3

    /** 假版本号。 */
    const val FAKE_VERSION_NAME = "9.9.9"

    /** 假 versionCode（比真的大，看起来才像「新版本」）。 */
    const val FAKE_VERSION_CODE = 999

    /** 两次点击间隔超过这个毫秒数就重新计数（「连续」点击）。 */
    const val TAP_TIMEOUT_MS = 1500L

    /** 卡片旋转总角度（度）。 */
    const val ROTATION_DEGREES = SPINS * 360f

    /**
     * 连击计数：距离上次点击超过 [TAP_TIMEOUT_MS] 重新从 1 开始；
     * 达到 [TAPS_REQUIRED] 时返回 `(0, true)`（计数清零并触发），否则返回 `(新计数, false)`。
     */
    fun nextTap(count: Int, lastTapAt: Long, now: Long): Pair<Int, Boolean> {
        val base = if (lastTapAt > 0L && now - lastTapAt > TAP_TIMEOUT_MS) 0 else count.coerceAtLeast(0)
        val next = base + 1
        return if (next >= TAPS_REQUIRED) 0 to true else next to false
    }

    /**
     * 彩蛋「推送」的版本清单：版本号 9.9.9 / versionCode 999，下载地址指向当前版本
     * （[currentName] / [currentCode]）；更新说明写成一份普通的更新日志，不暴露彩蛋本身。
     */
    fun pushInfo(currentName: String, currentCode: Int): UpdateInfo = UpdateInfo(
        versionCode = FAKE_VERSION_CODE,
        versionName = FAKE_VERSION_NAME,
        notes = listOf(
            "- 优化整体流畅度，切换页面与滚动歌词更加顺滑",
            "- 打磨播放页与歌词页的视觉细节，观感更统一",
            "- 修复若干已知问题，提升稳定性",
        ).joinToString("\n"),
        apkUrl = "https://github.com/TARDIS-coder/Frostune/releases/download/v$currentName/Frostune-$currentName-release.apk",
        sizeBytes = 0L,
        publishedAt = "",
    )
}
