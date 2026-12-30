package com.echomusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppStyleTest {

    @Test
    fun defaultIsClassicGlass() {
        assertEquals(AppStyle.GLASS, AppStyle.fromName(null))
    }

    @Test
    fun parsesBothStyles() {
        assertEquals(AppStyle.GLASS, AppStyle.fromName("GLASS"))
        assertEquals(AppStyle.LIQUID, AppStyle.fromName("LIQUID"))
    }

    @Test
    fun unknownFallsBackToClassic() {
        assertEquals(AppStyle.GLASS, AppStyle.fromName("FOO"))
        assertEquals(AppStyle.GLASS, AppStyle.fromName(""))
    }

    @Test
    fun labelsAreDistinct() {
        assertEquals(2, AppStyle.entries.map { it.label }.distinct().size)
    }
}
