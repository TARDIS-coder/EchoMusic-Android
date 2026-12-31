package com.echomusic.android.core

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCardTest {
    private val majorJson = """
        {
          "schema": 1,
          "kind": "major",
          "template": "milestone-ember",
          "badge": "重大版本",
          "eyebrow": "Frostune 2.2",
          "version": "2.2.0",
          "headline": "听见全新的光",
          "subline": "一次关于体验与视觉的全面进化",
          "highlights": ["全新播放页", "液态玻璃", "全新更新卡片"],
          "accent": ["#FFC777", "#FF8B70"],
          "background": {
            "colors": ["#210A0C", "#6A1E1E", "#B45A28"],
            "image": "https://example.com/card.webp",
            "dim": 0.42
          },
          "ornament": "orbit",
          "animation": "zoom",
          "cardUrl": "https://example.com/cards/2.2.0.json"
        }
    """.trimIndent()

    @Test
    fun parsesFullMajorCard() {
        val card = UpdateCard.parse(majorJson)
        assertNotNull(card)
        card!!
        assertTrue(card.isMajor)
        assertEquals(UpdateCardKind.MAJOR, card.kind)
        assertEquals("milestone-ember", card.template)
        assertEquals("重大版本", card.badge)
        assertEquals("Frostune 2.2", card.eyebrow)
        assertEquals("2.2.0", card.version)
        assertEquals("听见全新的光", card.headline)
        assertEquals("一次关于体验与视觉的全面进化", card.subline)
        assertEquals(listOf("全新播放页", "液态玻璃", "全新更新卡片"), card.highlights)
        assertEquals(listOf(Color(0xFFFFC777), Color(0xFFFF8B70)), card.accent)
        assertEquals(listOf(Color(0xFF210A0C), Color(0xFF6A1E1E), Color(0xFFB45A28)), card.backgroundColors)
        assertEquals("https://example.com/card.webp", card.backgroundImage)
        assertEquals(0.42f, card.backgroundDim, 0.0001f)
        assertEquals("orbit", card.ornament)
        assertEquals("zoom", card.animation)
        assertEquals("https://example.com/cards/2.2.0.json", card.cardUrl)
    }

    @Test
    fun standardOrMissingKindKeepsClassicCard() {
        assertFalse(UpdateCard.parse("""{"schema":1,"kind":"standard"}""")!!.isMajor)
        assertFalse(UpdateCard.parse("""{"schema":1}""")!!.isMajor)
        // 没有卡片配置的旧清单由 AppUpdate.parse 返回 null，不改变旧逻辑
        assertNull(AppUpdate.parse("""{"versionCode":34,"versionName":"2.1.2-bridge"}""")!!.updateCard)
    }

    @Test
    fun unknownKindOrFutureSchemaIsRejected() {
        assertNull(UpdateCard.parse("""{"kind":"mystery"}"""))
        assertNull(UpdateCard.parse("""{"schema":2,"kind":"major"}"""))
        assertNull(UpdateCard.parse("""{"schema":0,"kind":"major"}"""))
        assertNull(UpdateCard.parse("not json"))
        assertNull(UpdateCard.parse(""))
    }

    @Test
    fun unknownStyleNamesConvergeToBuiltInDefaults() {
        val card = UpdateCard.parse(
            """{"schema":1,"kind":"major","template":"unknown","ornament":"nope","animation":"spin"}""",
        )!!
        assertEquals(UpdateCard.DEFAULT_TEMPLATE, card.template)
        assertEquals(UpdateCard.DEFAULT_ORNAMENT, card.ornament)
        assertEquals(UpdateCard.DEFAULT_ANIMATION, card.animation)
        assertEquals("重大版本", card.badge)
        assertEquals("FROSTUNE MAJOR UPDATE", card.eyebrow)
    }

    @Test
    fun remoteCardMergesOnInlineFallbackAndClearsItsOwnCardUrl() {
        val inline = UpdateCard.parse(majorJson)!!
        val remote = UpdateCard.parse(
            """{"headline":"远程新标题","cardUrl":"https://evil.example/next.json","accent":["bad","#7C8CFF"]}""",
            fallback = inline,
            allowCardUrl = false,
        )!!
        assertEquals("远程新标题", remote.headline)
        assertEquals(inline.subline, remote.subline)
        assertEquals(inline.template, remote.template)
        assertEquals(inline.badge, remote.badge)
        assertEquals(listOf(Color(0xFF7C8CFF)), remote.accent)
        assertEquals("", remote.cardUrl)
        assertTrue(remote.isMajor)
    }

    @Test
    fun textIsSanitizedAndCapped() {
        // 以 JSON 转义形式写入控制字符，让解析器得到真实控制字符后再验证清洗
        val longHeadline = "标题".repeat(100) + "\\u0000\\u0007"
        val raw = """{"kind":"major","headline":"$longHeadline","highlights":["1","2","3","4","5","6","7"]}"""
        val card = UpdateCard.parse(raw)!!
        assertEquals(64, card.headline.length)
        assertFalse(card.headline.any { it.isISOControl() })
        assertEquals(6, card.highlights.size)
    }

    @Test
    fun cardUrlOnlyAcceptsBoundedHttps() {
        assertTrue(UpdateCard.parse("""{"kind":"major","cardUrl":"http://example.com/a.json"}""")!!.cardUrl.isEmpty())
        assertTrue(
            UpdateCard.parse(
                """{"kind":"major","cardUrl":"https://example.com/${"a".repeat(600)}"}""",
            )!!.cardUrl.isEmpty(),
        )
        assertEquals(
            "https://example.com/card.json",
            UpdateCard.parse("""{"kind":"major","cardUrl":"https://example.com/card.json"}""")!!.cardUrl,
        )
    }

    @Test
    fun parsesHexColorsInRgbAndArgbForms() {
        assertEquals(Color(0xFF7C8CFF), parseHexColor("#7C8CFF"))
        assertEquals(Color(0xFF7C8CFF), parseHexColor("7c8cff"))
        assertEquals(Color(0x80FF0000), parseHexColor("#80FF0000"))
        assertNull(parseHexColor("#12"))
        assertNull(parseHexColor("#GGGGGG"))
        assertNull(parseHexColor(""))
    }
}
