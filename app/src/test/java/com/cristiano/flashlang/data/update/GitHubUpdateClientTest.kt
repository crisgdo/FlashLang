package com.cristiano.flashlang.data.update

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class GitHubUpdateClientTest {

    private class InMemoryUpdateStore : UpdatePreferencesStore {
        val booleans = mutableMapOf<String, Boolean>()
        val longs = mutableMapOf<String, Long>()
        val strings = mutableMapOf<String, String>()

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
        override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
        override fun getLong(key: String, defaultValue: Long): Long = longs[key] ?: defaultValue
        override fun putLong(key: String, value: Long) { longs[key] = value }
        override fun getString(key: String): String? = strings[key]
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun remove(key: String) {
            booleans.remove(key)
            longs.remove(key)
            strings.remove(key)
        }
    }

    private class FakeTransport(
        private val handler: (String, Map<String, String>) -> UpdateHttpResponse,
    ) : UpdateHttpTransport {
        var lastUrl: String? = null
        var lastHeaders: Map<String, String> = emptyMap()

        override suspend fun get(url: String, headers: Map<String, String>): UpdateHttpResponse {
            lastUrl = url
            lastHeaders = headers
            return handler(url, headers)
        }
    }

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-26T15:00:00Z"), ZoneOffset.UTC)

    @Test
    fun checkForUpdate_parsesGitHubJsonAndPrefersFlashLangApk() = runBlocking {
        val prefs = UpdatePreferences(InMemoryUpdateStore())
        val body = """
            {
              "tag_name": "v1.2.0",
              "name": "FlashLang 1.2.0",
              "body": "- Melhorias no estudo\n- Correções menores",
              "html_url": "https://github.com/crisgdo/FlashLang/releases/tag/v1.2.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "other-tool.apk",
                  "size": 12345,
                  "browser_download_url": "https://example.com/other.apk"
                },
                {
                  "name": "FlashLang-v1.2.0.apk",
                  "size": 2400000,
                  "browser_download_url": "https://example.com/FlashLang-v1.2.0.apk"
                },
                {
                  "name": "checksums.txt",
                  "size": 128,
                  "browser_download_url": "https://example.com/checksums.txt"
                }
              ]
            }
        """.trimIndent()
        val transport = FakeTransport { _, _ ->
            UpdateHttpResponse(code = 200, body = body, eTag = "\"etag-120\"")
        }

        val client = GitHubUpdateClient(prefs, transport, fixedClock)
        val result = client.checkForUpdate("1.0")

        assertEquals(GitHubUpdateClient.LATEST_RELEASE_URL, transport.lastUrl)
        assertEquals("application/vnd.github+json", transport.lastHeaders["Accept"])
        assertEquals("FlashLang-Android", transport.lastHeaders["User-Agent"])
        assertNull(transport.lastHeaders["If-None-Match"])

        val available = result as UpdateCheckResult.UpdateAvailable
        assertEquals("1.2.0", available.release.version)
        assertEquals("https://example.com/FlashLang-v1.2.0.apk", available.release.apkDownloadUrl)
        assertEquals(2400000L, available.release.apkSizeBytes)
        assertEquals("FlashLang-v1.2.0.apk", available.release.apkFileName)
        assertFalse(available.isIgnored)
        assertEquals("\"etag-120\"", prefs.cachedETag)
        assertEquals(fixedClock.millis(), prefs.lastCheckAtMillis)
    }

    @Test
    fun checkForUpdate_usesCachedReleaseOn304NotModified() = runBlocking {
        val prefs = UpdatePreferences(InMemoryUpdateStore())
        val cached = UpdateReleaseInfo(
            version = "1.3.0",
            title = "FlashLang 1.3.0",
            releaseNotes = "Notas em cache",
            htmlUrl = "https://github.com/crisgdo/FlashLang/releases/tag/v1.3.0",
            apkDownloadUrl = "https://example.com/FlashLang-1.3.0.apk",
            apkSizeBytes = 2500000L,
            apkFileName = "FlashLang-1.3.0.apk",
        )
        prefs.saveCachedRelease(cached, eTag = "\"etag-130\"", checkedAtMillis = 100L)
        val transport = FakeTransport { _, _ ->
            UpdateHttpResponse(code = 304, body = "", eTag = null)
        }

        val client = GitHubUpdateClient(prefs, transport, fixedClock)
        val result = client.checkForUpdate("1.2.0")

        assertEquals("\"etag-130\"", transport.lastHeaders["If-None-Match"])
        val available = result as UpdateCheckResult.UpdateAvailable
        assertEquals("1.3.0", available.release.version)
        assertEquals("Notas em cache", available.release.releaseNotes)
        assertEquals(fixedClock.millis(), prefs.lastCheckAtMillis)
    }

    @Test
    fun checkForUpdate_handlesMissingApkFallbackAndDraftPrerelease() = runBlocking {
        val prefs = UpdatePreferences(InMemoryUpdateStore())
        val noApkBody = """
            {
              "tag_name": "v1.1.0",
              "name": "FlashLang 1.1.0",
              "body": "Somente código",
              "html_url": "https://github.com/crisgdo/FlashLang/releases/tag/v1.1.0",
              "draft": false,
              "prerelease": false,
              "assets": []
            }
        """.trimIndent()
        val clientNoApk = GitHubUpdateClient(
            prefs,
            FakeTransport { _, _ -> UpdateHttpResponse(200, noApkBody, null) },
            fixedClock,
        )
        val available = clientNoApk.checkForUpdate("1.0") as UpdateCheckResult.UpdateAvailable
        assertNull(available.release.apkDownloadUrl)
        assertEquals("https://github.com/crisgdo/FlashLang/releases/tag/v1.1.0", available.release.htmlUrl)

        val preReleaseBody = """
            {
              "tag_name": "v2.0.0-beta.1",
              "draft": false,
              "prerelease": true,
              "assets": []
            }
        """.trimIndent()
        val clientPre = GitHubUpdateClient(
            prefs,
            FakeTransport { _, _ -> UpdateHttpResponse(200, preReleaseBody, null) },
            fixedClock,
        )
        assertTrue(clientPre.checkForUpdate("1.0") is UpdateCheckResult.UpToDate)
    }

    @Test
    fun checkForUpdate_handles404HttpErrorsAndNetworkFailure() = runBlocking {
        val prefs = UpdatePreferences(InMemoryUpdateStore())

        val client404 = GitHubUpdateClient(
            prefs,
            FakeTransport { _, _ -> UpdateHttpResponse(404, "{}", null) },
            fixedClock,
        )
        assertTrue(client404.checkForUpdate("1.0") is UpdateCheckResult.UpToDate)

        val client403 = GitHubUpdateClient(
            prefs,
            FakeTransport { _, _ -> UpdateHttpResponse(403, "rate limited", null) },
            fixedClock,
        )
        val err403 = client403.checkForUpdate("1.0") as UpdateCheckResult.Error
        assertFalse(err403.isNetworkError)
        assertTrue(err403.message.contains("Limite"))

        val clientOffline = GitHubUpdateClient(
            prefs,
            FakeTransport { _, _ -> throw IOException("No internet") },
            fixedClock,
        )
        val errOffline = clientOffline.checkForUpdate("1.0") as UpdateCheckResult.Error
        assertTrue(errOffline.isNetworkError)
    }
}
