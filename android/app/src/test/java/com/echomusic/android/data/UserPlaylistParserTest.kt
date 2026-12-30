package com.echomusic.android.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPlaylistParserTest {

    @Test
    fun parsesInfoArrayShape() {
        val json = JSONObject(
            """
            {"status":1,"error_code":0,"data":{"total":2,"info":[
              {"listid":1001,"listname":"我喜欢的音乐","list_count":88,"pic":"http://x/{size}/a.jpg",
               "list_create_username":"小明","type":0,"play_count":1234},
              {"listid":1002,"listname":"通勤","type":0,"songcount":12}
            ]}}
            """.trimIndent(),
        )
        val lists = UserPlaylistParser.parse(json)
        assertEquals(2, lists.size)
        val first = lists.first { it.listId == 1001L }
        assertEquals("我喜欢的音乐", first.name)
        assertEquals(88, first.songCount)
        assertEquals("小明", first.creator)
        assertEquals(0, first.type)
        assertEquals(1234L, first.playCount)
        assertEquals("http://x/480/a.jpg", first.coverUrl)
        assertEquals("user_1001", first.id)
    }

    @Test
    fun parsesWhenDataIsArrayDirectly() {
        val json = JSONObject(
            """{"status":1,"data":[{"listid":7,"listname":"自建歌单","song_count":3}]}""",
        )
        val lists = UserPlaylistParser.parse(json)
        assertEquals(1, lists.size)
        assertEquals(7L, lists[0].listId)
        assertEquals("自建歌单", lists[0].name)
        assertEquals(3, lists[0].songCount)
    }

    @Test
    fun parsesWhenInfoIsMapKeyedByListId() {
        val json = JSONObject(
            """{"status":1,"data":{"info":{"555":{"listid":555,"listname":"映射里的歌单","type":1,"songcount":9}}}}""",
        )
        val lists = UserPlaylistParser.parse(json)
        assertEquals(1, lists.size)
        assertEquals(555L, lists[0].listId)
        assertEquals("映射里的歌单", lists[0].name)
        assertEquals(1, lists[0].type)
    }

    @Test
    fun supportsCollectedPlaylistAliases() {
        val json = JSONObject(
            """
            {"data":{"info":[
              {"specialid":9001,"specialname":"收藏歌单A","type":1,"imgurl":"http://y/{size}/b.jpg",
               "nickname":"小红","song_count":12,"playcount":77}
            ]}}
            """.trimIndent(),
        )
        val lists = UserPlaylistParser.parse(json)
        assertEquals(1, lists.size)
        val p = lists[0]
        assertEquals(9001L, p.listId)
        assertEquals("收藏歌单A", p.name)
        assertEquals(1, p.type)
        assertEquals("小红", p.creator)
        assertEquals(12, p.songCount)
        assertEquals(77L, p.playCount)
    }

    @Test
    fun keepsGlobalCollectionIdWhenListIdMissing() {
        val json = JSONObject(
            """{"data":{"info":[{"global_collection_id":"collection_3_123_4","listname":"收藏","songcount":5}]}}""",
        )
        val lists = UserPlaylistParser.parse(json)
        assertEquals(1, lists.size)
        assertEquals("collection_3_123_4", lists[0].id)
        assertEquals(0L, lists[0].listId)
    }

    @Test
    fun ignoresObjectsWithoutIdOrName() {
        val json = JSONObject(
            """
            {"data":{"info":[{"listname":"没有 ID 的对象"},{"listid":123}],"tags":["摇滚","流行"],
             "user":{"id":1,"name":"某个用户"}}}
            """.trimIndent(),
        )
        assertTrue(UserPlaylistParser.parse(json).isEmpty())
    }

    @Test
    fun deduplicatesSamePlaylist() {
        val json = JSONObject(
            """
            {"data":{"info":[
              {"listid":42,"listname":"重复","type":0},
              {"listid":42,"listname":"重复","type":0}
            ]}}
            """.trimIndent(),
        )
        assertEquals(1, UserPlaylistParser.parse(json).size)
    }

    @Test
    fun hasAnyDataDistinguishesEmptyFromUnknownShape() {
        assertFalse(UserPlaylistParser.hasAnyData(JSONObject("""{"status":1,"data":{}}""")))
        assertTrue(UserPlaylistParser.hasAnyData(JSONObject("""{"status":1,"data":{"info":[]}}""")))
        assertTrue(UserPlaylistParser.hasAnyData(JSONObject("""{"status":1,"data":[{"a":1}]}""")))
        assertFalse(UserPlaylistParser.hasAnyData(JSONObject("""{"status":1}""")))
    }
}
