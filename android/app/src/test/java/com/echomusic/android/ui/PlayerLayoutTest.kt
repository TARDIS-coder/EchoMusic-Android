package com.echomusic.android.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLayoutTest {
    @Test
    fun coverIsCappedAtMaximumOnLargeScreens() {
        assertEquals(300f, PlayerLayout.coverSideDp(420f, 520f), 0.001f)
    }

    @Test
    fun coverShrinksWithAvailableWidth() {
        assertEquals(272f, PlayerLayout.coverSideDp(300f, 500f), 0.001f)
    }

    @Test
    fun coverShrinksWithAvailableHeight() {
        assertEquals(190f, PlayerLayout.coverSideDp(420f, 200f), 0.001f)
    }

    @Test
    fun coverNeverDropsBelowMinimum() {
        assertEquals(120f, PlayerLayout.coverSideDp(100f, 80f), 0.001f)
        assertEquals(120f, PlayerLayout.coverSideDp(300f, 90f), 0.001f)
    }

    @Test
    fun wideLandscapeUsesTwoPaneLayout() {
        org.junit.Assert.assertTrue(PlayerLayout.isWideLandscape(800f, 360f))
        org.junit.Assert.assertTrue(PlayerLayout.isWideLandscape(1280f, 800f))
    }

    @Test
    fun narrowPortraitOrSquareStaysSingleColumn() {
        org.junit.Assert.assertFalse(PlayerLayout.isWideLandscape(360f, 800f))
        org.junit.Assert.assertFalse(PlayerLayout.isWideLandscape(700f, 360f))
        org.junit.Assert.assertFalse(PlayerLayout.isWideLandscape(800f, 800f))
    }
}
