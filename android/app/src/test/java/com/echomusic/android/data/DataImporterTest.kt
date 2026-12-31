package com.echomusic.android.data

import com.echomusic.android.core.BackupExport
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 备份解析与旧版主题迁移（不触碰 SharedPreferences，纯 JSON 层）。 */
class DataImporterTest {

    private fun song(id: String) = JSONObject().apply {
        put("id", id)
        put("hash", "hash-$id")
        put("name", "歌曲 $id")
        put("singer", "歌手")
    }

    @Test
    fun bridgeBackupIsParsedWithAllSectionCounts() {
        val payload = JSONObject().apply {
            put("preferences", JSONObject().put("themeMode", "WINTER"))
            put("favorites", JSONArray().put(song("f1")).put(song("f2")))
            put("history", JSONArray().put(song("h1")))
            put("searchHistory", JSONArray().put("晴天").put("Aimer"))
            put("localPlaylists", JSONArray().put(JSONObject().put("id", "list-1")))
            put("localSongs", JSONArray().put(song("l1")).put(song("l2")).put(song("l3")))
            put("queue", JSONObject().put("songs", JSONArray().put(song("q1")).put(song("q2"))))
            put("resumePositions", JSONObject().put("q1", 1500L).put("q2", 2500L))
            put("fmDisliked", JSONArray().put("fm1"))
            put("listeningStats", JSONObject().put("2026-12-31", JSONArray()))
        }
        val text = BackupExport.document(
            appVersionName = "2.1.2-bridge",
            versionCode = 34,
            exportedAt = "2026-12-31T20:00:00+0800",
            payload = payload,
        )

        val parsed = DataImporter.parse(text)

        assertEquals("2.1.2-bridge", parsed.sourceAppVersion)
        assertEquals(34, parsed.sourceVersionCode)
        assertEquals("2026-12-31T20:00:00+0800", parsed.exportedAt)
        assertEquals(2, parsed.summary.favorites)
        assertEquals(1, parsed.summary.history)
        assertEquals(2, parsed.summary.searchHistory)
        assertEquals(1, parsed.summary.localPlaylists)
        assertEquals(3, parsed.summary.localSongs)
        assertEquals(2, parsed.summary.queueSongs)
        assertEquals(2, parsed.summary.resumePositions)
        assertEquals(1, parsed.summary.fmDisliked)
        assertEquals(true, parsed.summary.hasListeningStats)
        assertEquals(true, parsed.summary.hasPreferences)
    }

    @Test
    fun invalidFilesAreRejected() {
        assertImportError("[]")
        assertImportError(JSONObject().put("format", "other").toString())
        assertImportError(JSONObject().put("format", BackupExport.FORMAT).put("schemaVersion", 1).toString())
        assertImportError(
            BackupExport.document(
                appVersionName = "9.9.9",
                versionCode = 999,
                exportedAt = "future",
                payload = JSONObject(),
            ).replace("\"schemaVersion\": 1", "\"schemaVersion\": 99"),
        )
    }

    @Test
    fun oldWinterThemeMapsToAppThemeAndNewThemeWins() {
        val oldWinter = DataImporter.resolveImportedTheme(JSONObject().put("themeMode", "WINTER"))
        assertEquals(AppTheme.WINTER, oldWinter?.appTheme)
        assertEquals(ThemeMode.SYSTEM, oldWinter?.themeMode)

        val oldLight = DataImporter.resolveImportedTheme(JSONObject().put("themeMode", "LIGHT"))
        assertEquals(AppTheme.DEFAULT, oldLight?.appTheme)
        assertEquals(ThemeMode.LIGHT, oldLight?.themeMode)

        val newTheme = DataImporter.resolveImportedTheme(
            JSONObject().put("appTheme", "ANIME").put("themeMode", "DARK"),
        )
        assertEquals(AppTheme.ANIME, newTheme?.appTheme)
        assertEquals(ThemeMode.DARK, newTheme?.themeMode)

        assertNull(DataImporter.resolveImportedTheme(JSONObject()))
    }

    private fun assertImportError(text: String) {
        var failed = false
        try {
            DataImporter.parse(text)
        } catch (_: DataImporter.ImportException) {
            failed = true
        }
        assertEquals("应当拒绝非法备份：$text", true, failed)
    }
}
