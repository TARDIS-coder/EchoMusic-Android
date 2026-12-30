package com.echomusic.android.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioMatchParserTest {

    @Test
    fun parsesNestedResultArray() {
        val json = JSONObject(
            """
            {"status":1,"error_code":0,"data":{"result":[
              {"songname":"晴天","author_name":"周杰伦","hash":"A1B2C3D4E5F60718293A4B5C6D7E8F90",
               "album_audio_id":123456,"album_id":7788,"duration":269,"album_name":"叶惠美"}
            ]},"pcm_second":"12"}
            """.trimIndent(),
        )
        val songs = AudioMatchParser.parse(json)
        assertEquals(1, songs.size)
        val s = songs[0]
        assertEquals("晴天", s.name)
        assertEquals("周杰伦", s.singer)
        assertEquals("A1B2C3D4E5F60718293A4B5C6D7E8F90", s.hash)
        assertEquals(123456L, s.albumAudioId)
        assertEquals(7788L, s.albumId)
        assertEquals(269_000L, s.durationMs)
        assertEquals("叶惠美", s.album)
    }

    @Test
    fun toleratesAlternativeFieldNamesAndMillisecondDuration() {
        val json = JSONObject(
            """
            {"data":{"lists":[{"audio_name":"夜曲","singername":"周杰伦","hash_128":"FFEEDDCCBBAA99887766554433221100",
             "mixsongid":"998877","timelength":227000,"sizable_cover":"http://a/b.jpg"}]}}
            """.trimIndent(),
        )
        val songs = AudioMatchParser.parse(json)
        assertEquals(1, songs.size)
        val s = songs[0]
        assertEquals("夜曲", s.name)
        assertEquals("周杰伦", s.singer)
        assertEquals(998877L, s.albumAudioId)
        assertEquals(227_000L, s.durationMs)
        assertEquals("http://a/b.jpg", s.cover)
        assertTrue(s.id.isNotBlank())
    }

    @Test
    fun readsSingerFromSingerInfoArray() {
        val json = JSONObject(
            """
            {"data":{"info":{"songname":"稻香","hash":"0123456789ABCDEF0123456789ABCDEF",
             "singerinfo":[{"id":"3520","name":"周杰伦"}],"timelength":223000}}}
            """.trimIndent(),
        )
        val songs = AudioMatchParser.parse(json)
        assertEquals(1, songs.size)
        assertEquals("周杰伦", songs[0].singer)
        assertEquals("3520", songs[0].singerId)
        assertEquals(223_000L, songs[0].durationMs)
    }

    @Test
    fun emptyDataMeansNoMatch() {
        val json = JSONObject("""{"error_code":0,"data":{},"process":{},"pcm_second":"28","status":1}""")
        assertTrue(AudioMatchParser.parse(json).isEmpty())
    }

    @Test
    fun skipsObjectsWithoutNameOrHash() {
        val json = JSONObject(
            """
            {"data":{"hash":"ABCDEF0123456789ABCDEF0123456789","result":[
              {"hash":"11111111222222223333333344444444"},
              {"songname":"无名","author_name":"某人"}
            ]}}
            """.trimIndent(),
        )
        assertTrue(AudioMatchParser.parse(json).isEmpty())
    }

    @Test
    fun deduplicatesSameSong() {
        val json = JSONObject(
            """
            {"data":{"result":[
              {"songname":"晴天","author_name":"周杰伦","hash":"A1B2C3D4E5F60718293A4B5C6D7E8F90","album_audio_id":1},
              {"songname":"晴天","author_name":"周杰伦","hash":"A1B2C3D4E5F60718293A4B5C6D7E8F90","album_audio_id":1}
            ]}}
            """.trimIndent(),
        )
        assertEquals(1, AudioMatchParser.parse(json).size)
    }
}
