package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    private val song = Song(
        id = "HASH_100",
        hash = "HASH",
        hash320 = "HASH320",
        hashFlac = "HASHFLAC",
        albumAudioId = 100,
        name = "晴天",
        singer = "周杰伦",
        album = "叶惠美",
        durationMs = 269_000,
        cover = "http://imge.kugou.com/stdmusic/{size}/cover.jpg",
        privilege = 10,
    )

    @Test
    fun coverUrlReplacesSizePlaceholder() {
        assertEquals("http://imge.kugou.com/stdmusic/480/cover.jpg", song.coverUrl)
        assertEquals("", song.copy(cover = "").coverUrl)
    }

    @Test
    fun vipFlagFollowsPrivilege() {
        assertTrue(song.isVip)
        assertFalse(song.copy(privilege = 8).isVip)
    }

    @Test
    fun hashSelectionByQuality() {
        assertEquals("HASH", song.hashFor(Quality.STANDARD))
        assertEquals("HASH320", song.hashFor(Quality.HIGH))
        assertEquals("HASHFLAC", song.hashFor(Quality.LOSSLESS))
        assertNull(song.hashFor(Quality.HIRES))
        assertNull(song.copy(hash320 = "").hashFor(Quality.HIGH))
    }

    @Test
    fun songJsonRoundTrip() {
        val raw = Song.listToJson(listOf(song))
        val restored = Song.listFromJson(raw)
        assertEquals(listOf(song), restored)
        assertTrue(Song.listFromJson("not json").isEmpty())
        assertTrue(Song.listFromJson(null).isEmpty())
    }

    @Test
    fun qualityParsingFallsBackToStandard() {
        assertEquals(Quality.LOSSLESS, Quality.fromName("LOSSLESS"))
        assertEquals(Quality.STANDARD, Quality.fromName(null))
        assertEquals(Quality.STANDARD, Quality.fromName("UNKNOWN"))
    }
}
