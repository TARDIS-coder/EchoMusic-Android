package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** 账号资料相关的小工具：图片地址整理 + 底栏风格枚举解析。 */
class ProfileModelTest {

    @Test
    fun normalizeImageUrlKeepsPlainUrl() {
        assertEquals(
            "http://nim-nosdn.kugou.com/abc.jpg",
            normalizeImageUrl("http://nim-nosdn.kugou.com/abc.jpg"),
        )
    }

    @Test
    fun normalizeImageUrlAddsSchemeForProtocolRelative() {
        assertEquals("https://imge.kugou.com/a.jpg", normalizeImageUrl("//imge.kugou.com/a.jpg"))
    }

    @Test
    fun normalizeImageUrlReplacesSizePlaceholder() {
        assertEquals(
            "http://imge.kugou.com/480/a.jpg",
            normalizeImageUrl("http://imge.kugou.com/{size}/a.jpg"),
        )
    }

    @Test
    fun normalizeImageUrlProtocolRelativeWithSizePlaceholder() {
        // 1.16.0 修复：`//host/{size}/x.jpg` 之前只补了 https，`{size}` 原样留着
        assertEquals(
            "https://imge.kugou.com/480/a.jpg",
            normalizeImageUrl("//imge.kugou.com/{size}/a.jpg"),
        )
        assertEquals(
            "https://imge.kugou.com/480/20260101/a.jpg",
            normalizeImageUrl("  //imge.kugou.com/{size}/20260101/a.jpg  "),
        )
    }

    @Test
    fun normalizeImageUrlTrimsAndHandlesBlank() {
        assertEquals("", normalizeImageUrl("   "))
        assertEquals("https://x/y.jpg", normalizeImageUrl("  https://x/y.jpg  "))
    }

    @Test
    fun navBarStyleDefaultsToLiquid() {
        assertEquals(NavBarStyle.LIQUID, NavBarStyle.fromName(null))
        assertEquals(NavBarStyle.LIQUID, NavBarStyle.fromName(""))
        assertEquals(NavBarStyle.LIQUID, NavBarStyle.fromName("UNKNOWN"))
    }

    @Test
    fun navBarStyleParsesClassicAndLiquid() {
        assertEquals(NavBarStyle.CLASSIC, NavBarStyle.fromName("CLASSIC"))
        assertEquals(NavBarStyle.LIQUID, NavBarStyle.fromName("LIQUID"))
        assertEquals(2, NavBarStyle.entries.map { it.label }.distinct().size)
    }
}
