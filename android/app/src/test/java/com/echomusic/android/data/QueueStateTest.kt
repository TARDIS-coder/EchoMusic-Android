package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueStateTest {

    private fun song(id: String, name: String, singerId: String = "") = Song(
        id = id,
        hash = "hash$id",
        name = name,
        singer = "歌手$id",
        singerId = singerId,
        album = "专辑",
        albumAudioId = 100L,
    )

    @Test
    fun roundTripsThroughJson() {
        val state = QueueState(
            songs = listOf(song("1", "晴天", singerId = "3520"), song("2", "七里香")),
            index = 1,
            positionMs = 61_000L,
            sourceKey = "album:966846",
            repeatMode = 0,
            shuffle = true,
        )
        val restored = QueueState.fromJson(state.toJson())!!
        assertEquals(2, restored.songs.size)
        assertEquals("2", restored.songs[1].id)
        assertEquals("3520", restored.songs[0].singerId)
        assertEquals(1, restored.index)
        assertEquals(61_000L, restored.positionMs)
        assertEquals("album:966846", restored.sourceKey)
        assertEquals(0, restored.repeatMode)
        assertTrue(restored.shuffle)
    }

    @Test
    fun defaultsMatchFreshSession() {
        val state = QueueState(songs = listOf(song("1", "a")), index = 0, positionMs = 0)
        assertEquals(2, state.repeatMode) // 默认列表循环，与 PlayerUiState 一致
        assertFalse(state.shuffle)
        assertEquals("", state.sourceKey)
    }

    @Test
    fun clampsIndexAndRejectsBrokenJson() {
        val raw = QueueState(songs = listOf(song("1", "a"), song("2", "b")), index = 99, positionMs = 500).toJson()
        val restored = QueueState.fromJson(raw)!!
        assertEquals(1, restored.index)

        assertNull(QueueState.fromJson(null))
        assertNull(QueueState.fromJson(""))
        assertNull(QueueState.fromJson("not json"))
        assertNull(QueueState.fromJson("{\"songs\":[]}"))
        assertNull(QueueState.fromJson("{\"index\":0}"))
    }

    @Test
    fun toleratesMissingOptionalFields() {
        val raw = "{\"songs\":[{\"id\":\"x\",\"hash\":\"h\",\"name\":\"n\",\"singer\":\"s\"}],\"index\":0,\"positionMs\":-5}"
        val restored = QueueState.fromJson(raw)!!
        assertEquals(0L, restored.positionMs)
        assertEquals(2, restored.repeatMode)
        assertFalse(restored.shuffle)
        assertEquals("", restored.sourceKey)
    }
}
