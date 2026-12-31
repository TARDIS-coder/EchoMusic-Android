package com.echomusic.android.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BackupExportTest {
    @Test
    fun documentCarriesFormatMetadataAndPayload() {
        val payload = JSONObject().apply {
            put("favorites", JSONArray().put(JSONObject().put("id", "song-1").put("name", "晴天")))
            put("preferences", JSONObject().put("themeColor", "FROST"))
        }
        val root = JSONObject(
            BackupExport.document(
                appVersionName = "2.1.2-bridge",
                versionCode = 34,
                exportedAt = "2026-12-31T14:00:00+0800",
                payload = payload,
            ),
        )
        assertEquals(BackupExport.FORMAT, root.getString("format"))
        assertEquals(BackupExport.SCHEMA_VERSION, root.getInt("schemaVersion"))
        assertEquals("2.1.2-bridge", root.getString("appVersion"))
        assertEquals(34, root.getInt("versionCode"))
        assertEquals("2026-12-31T14:00:00+0800", root.getString("exportedAt"))
        assertFalse(root.getBoolean("containsCredentials"))
        val data = root.getJSONObject("data")
        assertEquals("晴天", data.getJSONArray("favorites").getJSONObject(0).getString("name"))
        assertEquals("FROST", data.getJSONObject("preferences").getString("themeColor"))
    }

    @Test
    fun suggestedFileNameKeepsSafeVersionAndTimestamp() {
        assertEquals(
            "Frostune-backup-2.1.2-bridge-20261231-140000.json",
            BackupExport.suggestedFileName("2.1.2-bridge", "20261231-140000"),
        )
    }

    @Test
    fun suggestedFileNameReplacesUnsafeCharacters() {
        assertEquals(
            "Frostune-backup-2.1.2_bridge-x_20261231_140000.json",
            BackupExport.suggestedFileName("2.1.2/bridge", "x/20261231 140000"),
        )
        assertEquals(
            "Frostune-backup-unknown-backup.json",
            BackupExport.suggestedFileName("///", ""),
        )
    }
}
