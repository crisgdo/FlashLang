package com.cristiano.flashlang.data.backup.drive

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class GoogleDriveBackupRepositoryTest {

    private class InMemoryMetadataStore(
        private var current: GoogleDriveMetadata = GoogleDriveMetadata(),
    ) : GoogleDriveMetadataStore {
        override fun read(): GoogleDriveMetadata = current
        override fun save(metadata: GoogleDriveMetadata) {
            current = metadata
        }
        override fun clear() {
            current = GoogleDriveMetadata()
        }
    }

    private class ScriptedTransport(
        private val handler: (DriveHttpRequest) -> DriveHttpResponse,
    ) : DriveHttpTransport {
        val requests = mutableListOf<DriveHttpRequest>()

        override suspend fun execute(request: DriveHttpRequest): DriveHttpResponse {
            requests += request
            return handler(request)
        }
    }

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-25T18:00:00Z"), ZoneOffset.UTC)

    @Test
    fun backupNow_createsFolderAndUploadsMultipartWhenFirstBackup() = runBlocking {
        val store = InMemoryMetadataStore(GoogleDriveMetadata(connectedEmail = "u@example.com"))
        val transport = ScriptedTransport { req ->
            when {
                req.method == "POST" && req.url.contains("uploadType=multipart") ->
                    DriveHttpResponse(200, """{"id":"backup-1","name":"flashlang-backup.json","modifiedTime":"2026-12-25T17:45:00Z"}""")
                req.method == "GET" && req.url.contains("folder") -> DriveHttpResponse(200, """{"files":[]}""")
                req.method == "POST" && req.url.contains("/drive/v3/files") -> DriveHttpResponse(200, """{"id":"f-1"}""")
                req.method == "GET" && req.url.contains("flashlang-backup.json") -> DriveHttpResponse(200, """{"files":[]}""")
                else -> error("Unexpected request: ${req.method} ${req.url}")
            }
        }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)

        val updated = repo.backupNow("tok", """{"app":"FlashLang"}""")

        assertEquals("f-1", updated.folderId)
        assertEquals("backup-1", updated.backupFileId)
        assertEquals(Instant.parse("2026-12-25T17:45:00Z").toEpochMilli(), updated.lastBackupEpochMillis)
        assertTrue(transport.requests.any { it.method == "POST" && it.url.contains("uploadType=multipart") })
    }

    @Test
    fun backupNow_updatesExistingFileWithPatchMedia() = runBlocking {
        val store = InMemoryMetadataStore(
            GoogleDriveMetadata(
                connectedEmail = "u@example.com",
                folderId = "f-1",
                backupFileId = "backup-1",
            ),
        )
        val transport = ScriptedTransport { req ->
            assertEquals("PATCH", req.method)
            assertTrue(req.url.contains("/upload/drive/v3/files/backup-1"))
            assertTrue(req.url.contains("uploadType=media"))
            DriveHttpResponse(200, """{"id":"backup-1","name":"flashlang-backup.json","modifiedTime":"2026-12-25T18:00:00Z"}""")
        }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)

        val updated = repo.backupNow("tok", """{"app":"FlashLang","v":2}""")

        assertEquals("backup-1", updated.backupFileId)
        assertEquals(1, transport.requests.size)
    }

    @Test
    fun backupNow_recoversWhenCachedFileReturns404() = runBlocking {
        val store = InMemoryMetadataStore(
            GoogleDriveMetadata(
                connectedEmail = "u@example.com",
                folderId = "f-1",
                backupFileId = "stale-file",
            ),
        )
        val transport = ScriptedTransport { req ->
            when {
                req.method == "PATCH" && req.url.contains("stale-file") -> DriveHttpResponse(404, "{}")
                req.method == "GET" && req.url.contains("flashlang-backup.json") -> DriveHttpResponse(200, """{"files":[]}""")
                req.method == "POST" && req.url.contains("uploadType=multipart") ->
                    DriveHttpResponse(200, """{"id":"new-file","name":"flashlang-backup.json","modifiedTime":"2026-12-25T18:05:00Z"}""")
                else -> error("Unexpected request: ${req.method} ${req.url}")
            }
        }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)

        val updated = repo.backupNow("tok", """{"app":"FlashLang"}""")

        assertEquals("new-file", updated.backupFileId)
        assertEquals("f-1", updated.folderId)
    }

    @Test
    fun fetchRemoteBackupInfo_returnsNullWhenFolderOrFileMissing() = runBlocking {
        val store = InMemoryMetadataStore(GoogleDriveMetadata(connectedEmail = "u@example.com"))
        val transport = ScriptedTransport { DriveHttpResponse(200, """{"files":[]}""") }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)

        val info = repo.fetchRemoteBackupInfo("tok")
        assertNull(info)
        assertNull(store.read().folderId)
        assertNull(store.read().backupFileId)
    }

    @Test
    fun clearLocalConnection_wipesCachedMetadata() {
        val store = InMemoryMetadataStore(
            GoogleDriveMetadata(connectedEmail = "u@example.com", folderId = "f", backupFileId = "b", lastBackupEpochMillis = 123L),
        )
        val repo = GoogleDriveBackupRepository(
            GoogleDriveRestClient(ScriptedTransport { DriveHttpResponse(200, "{}") }),
            store,
            fixedClock,
        )

        repo.clearLocalConnection()

        assertEquals(GoogleDriveMetadata(), store.read())
    }
}
