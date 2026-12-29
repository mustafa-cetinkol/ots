package com.example.proje

import com.example.proje.platform.AppPaths
import com.example.proje.service.UpdateService
import com.example.proje.service.UpdateSource
import com.example.proje.service.formatFileSize
import com.example.proje.service.isNewerVersion
import com.example.proje.service.parseRelease
import com.example.proje.service.parseVersion
import com.example.proje.service.pickApkAsset
import com.example.proje.service.safeAssetFileName
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateLogicTest {
    @Test
    fun versionTagsAreComparedNumerically() {
        assertEquals(listOf(1, 0, 10), parseVersion("v1.0.10"))
        assertEquals(listOf(1, 0, 2), parseVersion("1.0.2"))
        assertEquals(listOf(1, 0, 2), parseVersion("v1.0.2-338e179"))
        assertTrue(parseVersion("sürüm").isEmpty())

        assertTrue(isNewerVersion("v1.0.10", "1.0.2"))
        assertTrue(isNewerVersion("v1.1", "1.0.2"))
        assertFalse(isNewerVersion("v1.0.2", "1.0.2"))
        assertFalse(isNewerVersion("v1.0.1", "1.0.2"))
        assertFalse(isNewerVersion("v1.0.2-338e179", "1.0.2"))
        assertFalse(isNewerVersion("", "1.0.2"))
        assertFalse(isNewerVersion("v1.0.3", "bozuk"))
    }

    @Test
    fun parsesReleaseAndPicksApkAsset() {
        val json = Json.parseToJsonElement(
            """
            {
              "tag_name": "v1.2.0",
              "name": "Sürüm 1.2.0",
              "body": "Yenilikler",
              "published_at": "2026-12-19T10:00:00Z",
              "html_url": "https://github.com/mustafa-cetinkol/ots/releases/tag/v1.2.0",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt", "size": 10},
                {"name": "OTS-release.apk", "browser_download_url": "https://example.com/OTS-release.apk", "size": 2048},
                {"name": "OTS-debug.apk", "browser_download_url": "https://example.com/OTS-debug.apk", "size": 4096}
              ]
            }
            """.trimIndent(),
        ) as JsonObject
        val release = parseRelease(json)
        assertNotNull(release)
        assertEquals("v1.2.0", release.tag)
        assertEquals("Sürüm 1.2.0", release.name)
        assertEquals("Yenilikler", release.notes)
        assertEquals(3, release.assets.size)
        assertEquals(2048L, release.assets[1].size)
        assertEquals("OTS-release.apk", pickApkAsset(release.assets)?.name)
        assertNull(pickApkAsset(release.assets.filter { !it.name.endsWith(".apk") }))
        assertNull(parseRelease(Json.parseToJsonElement("{\"name\":\"x\"}") as JsonObject))
    }

    @Test
    fun assetFileNameIsSanitizedAndSizesAreFormatted() {
        assertEquals("OTS-1.0.3.apk", safeAssetFileName("OTS-1.0.3.apk"))
        assertEquals("evil.apk", safeAssetFileName("../../evil.apk"))
        assertEquals("guncelleme.apk", safeAssetFileName("   "))
        assertEquals("guncelleme.apk", safeAssetFileName(".."))
        assertEquals("2.5 MB", formatFileSize(2_621_440))
        assertEquals("2 KB", formatFileSize(2048))
        assertEquals("", formatFileSize(0))
    }

    @Test
    fun updateSourceIsStoredInUpdateJson() {
        val dir = Files.createTempDirectory("ots-update-test").toFile()
        AppPaths.setRoot(dir.absolutePath)
        val service = UpdateService.instance
        service.load()
        assertEquals(UpdateSource.UPSTREAM, service.selectedSource)
        assertEquals("mustafa-cetinkol/ots", UpdateSource.UPSTREAM.repo)
        assertEquals("ege-kilavuz/ots", UpdateSource.FORK.repo)
        assertEquals(UpdateSource.FORK, UpdateSource.fromKey("FORK"))
        assertEquals(UpdateSource.UPSTREAM, UpdateSource.fromKey("bilinmeyen"))

        service.setSource(UpdateSource.FORK)
        assertEquals(UpdateSource.FORK, service.selectedSource)
        val file = File(dir, "update.json")
        assertTrue(file.exists())
        assertTrue(file.readText(Charsets.UTF_8).contains("FORK"))

        service.load()
        assertEquals(UpdateSource.FORK, service.selectedSource)
        service.setSource(UpdateSource.UPSTREAM)
        assertEquals(UpdateSource.UPSTREAM, service.selectedSource)
    }
}
