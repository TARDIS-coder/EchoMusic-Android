package com.echomusic.android.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EqPresetTest {
    @Test
    fun flatPresetHasNoGainOnAnyBand() {
        listOf(60, 230, 910, 3600, 14000).forEach { freq ->
            assertEquals(0f, EqPreset.gainDb(EqPreset.FLAT, freq), 0.0001f)
        }
    }

    @Test
    fun presetCurvesDifferByBand() {
        // 摇滚是 V 形：低频和高频抬升，中频略降
        assertTrue(EqPreset.gainDb(EqPreset.ROCK, 60) > 0f)
        assertTrue(EqPreset.gainDb(EqPreset.ROCK, 910) < 0f)
        assertTrue(EqPreset.gainDb(EqPreset.ROCK, 14000) > 0f)
        // 人声强化中频、削弱超低频
        assertTrue(EqPreset.gainDb(EqPreset.VOCAL, 910) > EqPreset.gainDb(EqPreset.ROCK, 910))
        assertTrue(EqPreset.gainDb(EqPreset.VOCAL, 60) < 0f)
        // 流行整体偏明亮
        assertTrue(EqPreset.gainDb(EqPreset.POP, 14000) > 0f)
        // 自定义由用户自己决定
        assertEquals(0f, EqPreset.gainDb(EqPreset.CUSTOM, 910), 0.0001f)
    }

    @Test
    fun clampRespectsDeviceRange() {
        assertEquals(15f, EqPreset.clampDb(30f, -15f, 15f), 0.0001f)
        assertEquals(-15f, EqPreset.clampDb(-40f, -15f, 15f), 0.0001f)
        assertEquals(3f, EqPreset.clampDb(3f, -15f, 15f), 0.0001f)
        // 设备把范围写反时也能兜住
        assertEquals(5f, EqPreset.clampDb(5f, 10f, -10f), 0.0001f)
    }

    @Test
    fun presetNameRoundTripFallsBackToFlat() {
        assertEquals(EqPreset.ROCK, EqPreset.fromName("ROCK"))
        assertEquals(EqPreset.FLAT, EqPreset.fromName("NOT_A_PRESET"))
        assertEquals(EqPreset.FLAT, EqPreset.fromName(null))
    }

    @Test
    fun fftToBarsScalesMagnitudeIntoUnitRange() {
        // 512 字节 = 256 bin，全部为 0 → 全 0 柱
        val silent = ByteArray(512)
        val bars = fftToBars(silent, 28)
        assertEquals(28, bars.size)
        assertTrue(bars.all { it == 0f })

        // 低频 bin 给满幅（real=127），其他为 0 → 前几根柱有值，越往后越低
        val loud = ByteArray(512)
        for (b in 1..8) {
            loud[b * 2] = 127
        }
        val out = fftToBars(loud, 28)
        assertEquals(28, out.size)
        assertTrue(out.all { it in 0f..1f })
        assertTrue(out.take(4).any { it > 0.5f })
    }

    @Test
    fun fftToBarsHandlesDegenerateInput() {
        assertTrue(fftToBars(ByteArray(0), 10).isEmpty())
        assertEquals(4, fftToBars(ByteArray(2), 4).size)
        assertTrue(fftToBars(ByteArray(512), 0).isEmpty())
    }

    @Test
    fun kugouCloudSongCanBeParsedFromPlainHash() {
        // 云盘歌曲 JSON 往返：保留 fileId / isCloud，才能在歌单移除与播放时走对分支
        val song = com.echomusic.android.data.Song(
            id = "abc_1",
            hash = "abc",
            name = "歌",
            singer = "人",
            fileId = 99L,
            isCloud = true,
        )
        val back = com.echomusic.android.data.Song.fromJson(song.toJson())
        assertNotNull(back)
        assertEquals(99L, back!!.fileId)
        assertTrue(back.isCloud)
    }
}
