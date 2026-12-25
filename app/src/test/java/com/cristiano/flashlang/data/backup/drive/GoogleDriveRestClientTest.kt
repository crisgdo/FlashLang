package com.cristiano.flashlang.data.backup.drive

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleDriveRestClientTest {

    private class QueueDriveHttpTransport(
        private val responses: ArrayDeque<Result<DriveHttpResponse>>,
    ) : DriveHttpTransport {
        val recordedRequests = mutableListOf<DriveHttpRequest>()

        override suspend fun execute(request: DriveHttpRequest): DriveHttpResponse {
            recordedRequests += request
            val next = responses.removeFirst()
            return next.getOrThrow()
        }
    }

    @Test
    fun getConnectedUserEmail_requestsAboutUserEmailWithBearerToken() = runBlocking {
        val transport = QueueDriveHttpTransport(
            ArrayDeque(
                listOf(
                    Result.success(DriveHttpResponse(200, """{"user":{"emailAddress":"learner@example.com"}}""")),
                ),
            ),
        )
        val client = GoogleDriveRestClient(transport)

        val email = client.getConnectedUserEmail("tok-123")

        assertEquals("learner@example.com", email)
        val req = transport.recordedRequests.single()
        assertEquals("GET", req.method)
        assertTrue(req.url.contains("/drive/v3/about"))
        assertTrue(req.url.contains("fields=user"))
        assertEquals("Bearer tok-123", req.headers["Authorization"])
    }

    @Test
    fun findAndCreateFlashLangFolder_handleFoundAndMissingResults() = runBlocking {
        val transport = QueueDriveHttpTransport(
            ArrayDeque(
                listOf(
                    Result.success(DriveHttpResponse(200, """{"files":[]}""")),
                    Result.success(DriveHttpResponse(200, """{"id":"folder-99"}""")),
                    Result.success(DriveHttpResponse(200, """{"files":[{"id":"folder-99","name":"FlashLang"}]}""")),
                ),
            ),
        )
        val client = GoogleDriveRestClient(transport)

        assertNull(client.findFlashLangFolder("tok"))
        assertEquals("folder-99", client.createFlashLangFolder("tok"))
        assertEquals("folder-99", client.findFlashLangFolder("tok"))

        val searchReq = transport.recordedRequests[0]
        assertEquals("GET", searchReq.method)
        assertTrue(searchReq.url.contains("FlashLang"))
        assertTrue(searchReq.url.contains("root"))

        val createReq = transport.recordedRequests[1]
        assertEquals("POST", createReq.method)
        assertTrue(createReq.body.orEmpty().contains("\"name\":\"FlashLang\""))
        assertTrue(createReq.body.orEmpty().contains("\"parents\":[\"root\"]"))
    }

    @Test
    fun uploadNewAndUpdateBackupFile_useMultipartPostAndMediaPatch() = runBlocking {
        val transport = QueueDriveHttpTransport(
            ArrayDeque(
                listOf(
                    Result.success(
                        DriveHttpResponse(
                            200,
                            """{"id":"file-1","name":"flashlang-backup.json","modifiedTime":"2026-12-25T17:40:00Z"}""",
                        ),
                    ),
                    Result.success(
                        DriveHttpResponse(
                            200,
                            """{"id":"file-1","name":"flashlang-backup.json","modifiedTime":"2026-12-25T18:00:00Z"}""",
                        ),
                    ),
                    Result.success(DriveHttpResponse(200, """{"app":"FlashLang","backupVersion":1}""")),
                ),
            ),
        )
        val client = GoogleDriveRestClient(transport, boundaryProvider = { "test-boundary" })

        val created = client.uploadNewBackupFile("tok", "folder-1", """{"hello":"world"}""")
        assertEquals("file-1", created.id)
        assertEquals("2026-12-25T17:40:00Z", created.modifiedTimeIso)

        val updated = client.updateBackupFile("tok", "file-1", """{"hello":"updated"}""")
        assertEquals("2026-12-25T18:00:00Z", updated.modifiedTimeIso)

        val downloaded = client.downloadBackupFile("tok", "file-1")
        assertTrue(downloaded.contains("FlashLang"))

        val postReq = transport.recordedRequests[0]
        assertEquals("POST", postReq.method)
        assertTrue(postReq.url.contains("/upload/drive/v3/files"))
        assertTrue(postReq.url.contains("uploadType=multipart"))
        assertEquals("multipart/related; boundary=test-boundary", postReq.contentType)
        assertTrue(postReq.body.orEmpty().contains("--test-boundary"))
        assertTrue(postReq.body.orEmpty().contains("\"parents\":[\"folder-1\"]"))
        assertTrue(postReq.body.orEmpty().contains("""{"hello":"world"}"""))

        val patchReq = transport.recordedRequests[1]
        assertEquals("PATCH", patchReq.method)
        assertTrue(patchReq.url.contains("/upload/drive/v3/files/file-1"))
        assertTrue(patchReq.url.contains("uploadType=media"))
        assertEquals("""{"hello":"updated"}""", patchReq.body)

        val getReq = transport.recordedRequests[2]
        assertEquals("GET", getReq.method)
        assertTrue(getReq.url.contains("/drive/v3/files/file-1"))
        assertTrue(getReq.url.contains("alt=media"))
    }

    @Test
    fun errorMapping_translates401And404And500AndNetwork() = runBlocking {
        val transport = QueueDriveHttpTransport(
            ArrayDeque(
                listOf(
                    Result.success(DriveHttpResponse(401, "{}")),
                    Result.success(DriveHttpResponse(404, "{}")),
                    Result.success(DriveHttpResponse(503, "{}")),
                    Result.failure(GoogleDriveApiException.Network()),
                ),
            ),
        )
        val client = GoogleDriveRestClient(transport)

        val err401 = runCatching { client.getConnectedUserEmail("tok") }.exceptionOrNull()
        assertTrue(err401 is GoogleDriveApiException.Unauthorized)

        val err404 = runCatching { client.downloadBackupFile("tok", "missing") }.exceptionOrNull()
        assertTrue(err404 is GoogleDriveApiException.NotFound)

        val err503 = runCatching { client.downloadBackupFile("tok", "x") }.exceptionOrNull() as? GoogleDriveApiException.HttpError
        assertNotNull(err503)
        assertEquals(503, err503?.statusCode)

        val errNet = runCatching { client.downloadBackupFile("tok", "x") }.exceptionOrNull()
        assertTrue(errNet is GoogleDriveApiException.Network)
    }
}
