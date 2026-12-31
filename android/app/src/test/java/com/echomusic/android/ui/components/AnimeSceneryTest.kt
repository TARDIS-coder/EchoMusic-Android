package com.echomusic.android.ui.components

import com.echomusic.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 白猫日和的页面头图 / 画集映射（纯数据，不需要 Compose 运行时）。 */
class AnimeSceneryTest {

    @Test
    fun twelveArtworksAreDistinctAndHaveMatchingLabels() {
        assertEquals(12, ANIME_ARTWORKS.size)
        assertEquals(12, ANIME_ARTWORKS.toSet().size)
        assertEquals(ANIME_ARTWORKS.size, ANIME_ART_LABELS.size)
        assertTrue(ANIME_ART_LABELS.all { it.isNotBlank() })
    }

    @Test
    fun fixedPagesUseTheirDedicatedArtwork() {
        assertEquals(R.drawable.anime_silver_maid, animePageArt("关于"))
        assertEquals(R.drawable.anime_blue_neko, animePageArt("账号"))
        assertEquals(R.drawable.anime_grey_white_dress, animePageArt("设置"))
        assertEquals(R.drawable.anime_grey_bow, animePageArt("评论 · 128"))
        assertEquals(R.drawable.anime_purple_neko, animePageArt("专辑"))
        assertEquals(R.drawable.anime_silver_maid, animePageArt("检查更新"))
    }

    @Test
    fun dynamicTitlesAreStableAndAlwaysInTheGallery() {
        val titles = listOf("Aimer", "周杰伦", "某个很长的歌单名字", "五月天")
        titles.forEach { title ->
            val first = animePageArt(title)
            val second = animePageArt(title)
            assertEquals("同一标题必须稳定映射", first, second)
            assertTrue("动态标题也应落在 12 张画集中", first in ANIME_ARTWORKS)
        }
    }
}
