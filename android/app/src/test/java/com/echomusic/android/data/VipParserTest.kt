package com.echomusic.android.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 会员状态容错解析（[VipParser]）的 JVM 单测：覆盖概念版各种响应形态与坏数据。 */
class VipParserTest {

    private fun parse(raw: String) = VipParser.parse(JSONObject(raw))

    // ---------- 概念版业务会员 ----------

    @Test
    fun busiVipObjectSvipIsVip() {
        val s = parse(
            """{"status":1,"error_code":0,"data":{"busi_vip":{"busi_type":"concept","product_type":"svip",
               "is_vip":1,"is_paid_vip":1,"y_type":1,"vip_limit_quota":{"total":500},
               "paid_vip_expire_time":1830297600}}}""",
        )
        assertTrue(s.isVip)
        assertTrue(s.isPaid)
        assertTrue(s.resolved)
        assertEquals("概念版 SVIP", s.label)
        assertEquals(1830297600000L, s.expireAtMs)
    }

    @Test
    fun busiVipArrayPicksBestProduct() {
        // tvip（赠品）在前，svip（主会员，付费）在后：取 svip
        val s = parse(
            """{"data":{"busi_vip":[
                {"busi_type":"concept","product_type":"tvip","is_vip":1,"is_paid_vip":0},
                {"busi_type":"concept","product_type":"svip","is_vip":1,"is_paid_vip":1,"paid_vip_expire_time":1830297600}
            ]}}""",
        )
        assertTrue(s.isVip)
        assertTrue(s.isPaid)
        assertEquals("概念版 SVIP", s.label)
        assertEquals(1830297600000L, s.expireAtMs)
    }

    @Test
    fun v1ArrayShapeBusiVipListAndMainVipList() {
        val s = parse(
            """{"status":1,"error_code":0,"data":{
                "main_vip_list":[{"is_vip":1,"vip_type":1,"user_type":21}],
                "busi_vip_list":[{"busi_type":"concept","product_type":"svip","is_vip":1,"is_paid_vip":1,
                  "svip_level":0,"svip_score":0,"paid_vip_expire_time":"2028-01-01 00:00:00"}]
            }}""",
        )
        assertTrue(s.isVip)
        assertTrue(s.isPaid)
        assertEquals("概念版 SVIP", s.label)
        // "2028-01-01 00:00:00" 按北京时间（UTC+8）解析
        assertEquals(1830268800000L, s.expireAtMs)
    }

    @Test
    fun trialTvipIsVipButNotPaid() {
        val s = parse(
            """{"data":{"busi_vip":{"busi_type":"concept","product_type":"tvip","is_vip":1,"is_paid_vip":0}}}""",
        )
        assertTrue(s.isVip)
        assertFalse(s.isPaid)
        assertEquals("概念版 TVIP", s.label)
    }

    // ---------- 主站会员 / 嵌套字段 ----------

    @Test
    fun mainVipUserTypeCountsAsVip() {
        for (ut in listOf(13, 21, 149, 64, 5)) {
            val s = parse("""{"data":{"main_vip":{"is_vip":0,"vip_type":0,"user_type":$ut}}}""")
            assertTrue("user_type=$ut 应视为会员", s.isVip)
            assertTrue(s.resolved)
            assertEquals("酷狗 VIP", s.label)
        }
        // 直接挂在 data 上的会员字段（没有 main_vip 包裹）也认
        assertTrue(parse("""{"data":{"vip_type":1,"user_type":13}}""").isVip)
        assertTrue(parse("""{"data":{"vip_type_new":2}}""").isVip)
    }

    @Test
    fun nonMemberUserTypesAreNotVip() {
        for (ut in listOf(0, 1, 2, 10)) {
            val s = parse("""{"data":{"main_vip":{"is_vip":0,"vip_type":0,"user_type":$ut}}}""")
            assertFalse("user_type=$ut 不应视为会员", s.isVip)
            assertTrue(s.resolved)
        }
    }

    @Test
    fun vipinfoAndVipInfoBlocks() {
        val a = parse("""{"data":{"vipinfo":{"is_vip":1,"vip_type":1,"user_type":21}}}""")
        assertTrue(a.isVip)
        val b = parse("""{"data":{"vip_info":{"is_vip":1,"vip_type":13}}}""")
        assertTrue(b.isVip)
        // 嵌套在更深的层级（如 get_my_info 的 data.vip_info/busi_vip）
        val c = parse(
            """{"status":1,"data":{"userid":1,"nickname":"x","vip_info":{"is_vip":0,"vip_type":0},
               "busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":1,"is_paid_vip":1}}}""",
        )
        assertTrue(c.isVip)
        assertEquals("概念版 SVIP", c.label)
    }

    // ---------- 字符串 / 布尔形态 ----------

    @Test
    fun stringAndBooleanFlagsAreAccepted() {
        val s = parse(
            """{"data":{"busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":"1",
               "is_paid_vip":"true","paid_vip_expire_time":"1830297600"}}}""",
        )
        assertTrue(s.isVip)
        assertTrue(s.isPaid)
        assertEquals(1830297600000L, s.expireAtMs)

        val b = parse("""{"data":{"busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":true,"is_paid_vip":false}}}""")
        assertTrue(b.isVip)
        assertFalse(b.isPaid)

        val m = parse("""{"data":{"main_vip":{"is_vip":"false","vip_type":"0","user_type":"0"}}}""")
        assertFalse(m.isVip)
        assertTrue(m.resolved)

        val m2 = parse("""{"data":{"main_vip":{"is_vip":"true"}}}""")
        assertTrue(m2.isVip)
    }

    // ---------- 非会员 / 过滤 ----------

    @Test
    fun nonVipIsResolvedButFalse() {
        val s = parse(
            """{"status":1,"error_code":0,"data":{
                "busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":0,"is_paid_vip":0},
                "main_vip":{"is_vip":0,"vip_type":0,"user_type":0}}}""",
        )
        assertFalse(s.isVip)
        assertFalse(s.isPaid)
        assertTrue(s.resolved)
    }

    @Test
    fun nonConceptOrUnknownProductIsIgnored() {
        // busi_type 不是 concept：不参与判定
        assertFalse(parse("""{"data":{"busi_vip":{"busi_type":"kge","product_type":"svip","is_vip":1,"is_paid_vip":1}}}""").isVip)
        // product_type 不是 svip/tvip/wvip：不参与判定
        assertFalse(parse("""{"data":{"busi_vip":{"busi_type":"concept","product_type":"other","is_vip":1}}}""").isVip)
    }

    // ---------- data 直接是 map / 数组 ----------

    @Test
    fun dataAsUserKeyedMap() {
        val s = parse(
            """{"status":1,"data":{"123456789":{
                "busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":1,"is_paid_vip":0}}}}""",
        )
        assertTrue(s.isVip)
        assertFalse(s.isPaid)
        assertEquals("概念版 SVIP", s.label)
    }

    @Test
    fun v2BatchShapeBusiVipMapKeyedByUserid() {
        // probe25 匿名实测的 /v2/batch_union_vipinfo 真实响应形态（非会员）：busi_vip 是 { userid: [产品...] } 的 map
        val anon = parse(
            """{"data":{"time":1798610551,"main_vip":{},"busi_vip":{"1":[
                {"is_vip":0,"purchased_ios_type":0,"purchased_type":0,"is_paid_vip":0,
                 "vip_clearday":"","latest_product_id":"","product_type":"tvip",
                 "vip_begin_time":"2026-03-17 22:45:54","y_type":0,"vip_end_time":"2026-04-17 22:45:54",
                 "userid":1,"vip_limit_quota":{},"paid_vip_expire_time":"","busi_type":"concept"}
            ]}},"status":1,"error_code":0}""",
        )
        assertFalse(anon.isVip)
        assertFalse(anon.isPaid)
        assertTrue(anon.resolved)

        // 同一形态的付费 svip 会员
        val vip = parse(
            """{"data":{"time":1798610551,"main_vip":{},"busi_vip":{"1":[
                {"is_vip":1,"is_paid_vip":1,"product_type":"svip","y_type":1,
                 "paid_vip_expire_time":"2028-01-01 00:00:00","busi_type":"concept"}
            ]}},"status":1,"error_code":0}""",
        )
        assertTrue(vip.isVip)
        assertTrue(vip.isPaid)
        assertEquals("概念版 SVIP", vip.label)
        assertEquals(1830268800000L, vip.expireAtMs)
    }

    @Test
    fun dataAsArrayOfUsers() {
        val s = parse(
            """{"data":[{"userid":123,"main_vip_list":[{"is_vip":1,"vip_type":1,"user_type":21}],
                "busi_vip_list":[{"busi_type":"concept","product_type":"svip","is_vip":1,"is_paid_vip":1}]}]}""",
        )
        assertTrue(s.isVip)
        assertEquals("概念版 SVIP", s.label)
        // data 本身是数组、且元素直接带会员字段
        assertTrue(parse("""{"data":[{"is_vip":1,"vip_type":1}]}""").isVip)
    }

    // ---------- 坏数据 / 空值 ----------

    @Test
    fun nullEmptyAndMalformedDataAreSafe() {
        assertFalse(VipParser.parse(null as JSONObject?).isVip)
        assertFalse(VipParser.parse(null as JSONObject?).resolved)
        assertFalse(VipParser.parse("").isVip)
        assertFalse(VipParser.parse("   ").isVip)
        assertFalse(VipParser.parse("{not-json").isVip)
        assertFalse(VipParser.parse("[]").isVip)
        for (raw in listOf("{}", """{"status":1,"error_code":0}""", """{"status":1,"data":{}}""", """{"data":null}""")) {
            val s = parse(raw)
            assertFalse(raw, s.isVip)
            assertFalse(raw, s.resolved)
        }
        // 会员字段在但对不上任何一条判定条件 → 未开通，但算「有可用字段」
        val unknown = parse("""{"data":{"busi_vip":{"busi_type":"concept","product_type":"svip","foo":1}}}""")
        assertFalse(unknown.isVip)
        assertTrue(unknown.resolved)
    }

    @Test
    fun badExpireTimeFallsBackToZero() {
        val s = parse(
            """{"data":{"busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":1,"is_paid_vip":1,
               "paid_vip_expire_time":"not-a-date"}}}""",
        )
        assertTrue(s.isVip)
        assertEquals(0L, s.expireAtMs)
        // 负数 / 0 也归零
        val z = parse("""{"data":{"busi_vip":{"busi_type":"concept","product_type":"svip","is_vip":1,"paid_vip_expire_time":0}}}""")
        assertEquals(0L, z.expireAtMs)
    }
}
