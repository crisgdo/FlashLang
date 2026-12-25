package com.cristiano.flashlang.data.backup.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DriveHttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val contentType: String? = null,
    val body: String? = null,
)

data class DriveHttpResponse(
    val code: Int,
    val body: String,
)

interface DriveHttpTransport {
    suspend fun execute(request: DriveHttpRequest): DriveHttpResponse
}

class OkHttpDriveHttpTransport(
    private val client: OkHttpClient = defaultOkHttpClient(),
) : DriveHttpTransport {
    override suspend fun execute(request: DriveHttpRequest): DriveHttpResponse =
        withContext(Dispatchers.IO) {
            val builder = Request.Builder().url(request.url)
            request.headers.forEach { (key, value) ->
                builder.header(key, value)
            }
            val requestBody = if (request.body != null) {
                val mediaType = (request.contentType ?: JSON_MEDIA_TYPE).toMediaType()
                request.body.toRequestBody(mediaType)
            } else {
                null
            }
            builder.method(request.method, requestBody)
            try {
                client.newCall(builder.build()).execute().use { response ->
                    DriveHttpResponse(
                        code = response.code,
                        body = response.body?.string().orEmpty(),
                    )
                }
            } catch (_: IOException) {
                throw GoogleDriveApiException.Network()
            }
        }

    companion object {
        private const val JSON_MEDIA_TYPE = "application/json; charset=UTF-8"

        private fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}

sealed class GoogleDriveApiException(message: String) : Exception(message) {
    class Unauthorized(
        message: String = "Sessão do Google expirada. Conecte novamente.",
    ) : GoogleDriveApiException(message)

    class NotFound(
        message: String = "Arquivo não encontrado no Google Drive.",
    ) : GoogleDriveApiException(message)

    class Network(
        message: String = "Sem conexão com a internet. Verifique sua rede e tente novamente.",
    ) : GoogleDriveApiException(message)

    class HttpError(
        val statusCode: Int,
        message: String,
    ) : GoogleDriveApiException(message)
}

data class DriveBackupFileInfo(
    val id: String,
    val name: String,
    val modifiedTimeIso: String?,
)

class GoogleDriveRestClient(
    private val transport: DriveHttpTransport,
    private val json: Json = Json {
        ignoreUnknownKeys = true
    },
    private val boundaryProvider: () -> String = { "flashlang-${UUID.randomUUID()}" },
) {
    suspend fun getConnectedUserEmail(accessToken: String): String {
        val url = "$DRIVE_API_BASE/about".toHttpUrl().newBuilder()
            .addQueryParameter("fields", "user(emailAddress)")
            .build()
            .toString()
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "GET",
                url = url,
                headers = authHeaders(accessToken),
            ),
        )
        val about = decodeJson<DriveAboutResponse>(response.body, "Não foi possível ler os dados da conta Google.")
        return about.user?.emailAddress?.trim()?.takeIf(String::isNotEmpty)
            ?: throw GoogleDriveApiException.HttpError(
                response.code,
                "Não foi possível obter o e-mail da conta Google.",
            )
    }

    suspend fun findFlashLangFolder(accessToken: String): String? {
        val query = "name = '$FOLDER_NAME' and mimeType = '$FOLDER_MIME_TYPE' and 'root' in parents and trashed = false"
        val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("pageSize", "1")
            .build()
            .toString()
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "GET",
                url = url,
                headers = authHeaders(accessToken),
            ),
        )
        val result = decodeJson<DriveFilesListResponse>(response.body, "Não foi possível consultar a pasta no Google Drive.")
        return result.files.firstOrNull()?.id?.takeIf(String::isNotBlank)
    }

    suspend fun createFlashLangFolder(accessToken: String): String {
        val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("fields", "id")
            .build()
            .toString()
        val payload = json.encodeToString(
            DriveCreateFolderBody(
                name = FOLDER_NAME,
                mimeType = FOLDER_MIME_TYPE,
                parents = listOf("root"),
            ),
        )
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "POST",
                url = url,
                headers = authHeaders(accessToken),
                contentType = JSON_CONTENT_TYPE,
                body = payload,
            ),
        )
        val created = decodeJson<DriveFileDto>(response.body, "Não foi possível criar a pasta FlashLang no Google Drive.")
        return created.id.takeIf(String::isNotBlank)
            ?: throw GoogleDriveApiException.HttpError(
                response.code,
                "Resposta inválida ao criar a pasta FlashLang.",
            )
    }

    suspend fun findBackupFile(accessToken: String, folderId: String): DriveBackupFileInfo? {
        val safeFolderId = folderId.replace("'", "\\'")
        val query = "name = '$BACKUP_FILE_NAME' and '$safeFolderId' in parents and trashed = false"
        val url = "$DRIVE_API_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,modifiedTime)")
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("pageSize", "1")
            .build()
            .toString()
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "GET",
                url = url,
                headers = authHeaders(accessToken),
            ),
        )
        val result = decodeJson<DriveFilesListResponse>(response.body, "Não foi possível consultar o backup no Google Drive.")
        val file = result.files.firstOrNull() ?: return null
        return DriveBackupFileInfo(
            id = file.id,
            name = file.name.ifBlank { BACKUP_FILE_NAME },
            modifiedTimeIso = file.modifiedTime,
        )
    }

    suspend fun uploadNewBackupFile(
        accessToken: String,
        folderId: String,
        jsonContent: String,
    ): DriveBackupFileInfo {
        val boundary = boundaryProvider()
        val metadata = json.encodeToString(
            DriveCreateFileMetadataBody(
                name = BACKUP_FILE_NAME,
                mimeType = "application/json",
                parents = listOf(folderId),
            ),
        )
        val multipartBody = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(jsonContent).append("\r\n")
            append("--").append(boundary).append("--")
        }
        val url = "$DRIVE_UPLOAD_BASE/files".toHttpUrl().newBuilder()
            .addQueryParameter("uploadType", "multipart")
            .addQueryParameter("fields", "id,name,modifiedTime")
            .build()
            .toString()
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "POST",
                url = url,
                headers = authHeaders(accessToken),
                contentType = "multipart/related; boundary=$boundary",
                body = multipartBody,
            ),
        )
        val created = decodeJson<DriveFileDto>(response.body, "Não foi possível enviar o backup ao Google Drive.")
        return DriveBackupFileInfo(
            id = created.id,
            name = created.name.ifBlank { BACKUP_FILE_NAME },
            modifiedTimeIso = created.modifiedTime,
        )
    }

    suspend fun updateBackupFile(
        accessToken: String,
        fileId: String,
        jsonContent: String,
    ): DriveBackupFileInfo {
        val url = "$DRIVE_UPLOAD_BASE/files/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("uploadType", "media")
            .addQueryParameter("fields", "id,name,modifiedTime")
            .build()
            .toString()
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "PATCH",
                url = url,
                headers = authHeaders(accessToken),
                contentType = JSON_CONTENT_TYPE,
                body = jsonContent,
            ),
        )
        val updated = decodeJson<DriveFileDto>(response.body, "Não foi possível atualizar o backup no Google Drive.")
        return DriveBackupFileInfo(
            id = updated.id,
            name = updated.name.ifBlank { BACKUP_FILE_NAME },
            modifiedTimeIso = updated.modifiedTime,
        )
    }

    suspend fun downloadBackupFile(accessToken: String, fileId: String): String {
        val url = "$DRIVE_API_BASE/files/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("alt", "media")
            .build()
            .toString()
        val response = executeAuthorized(
            DriveHttpRequest(
                method = "GET",
                url = url,
                headers = authHeaders(accessToken),
            ),
        )
        return response.body
    }

    private suspend fun executeAuthorized(request: DriveHttpRequest): DriveHttpResponse {
        val response = transport.execute(request)
        if (response.code in 200..299) return response
        when (response.code) {
            401 -> throw GoogleDriveApiException.Unauthorized()
            404 -> throw GoogleDriveApiException.NotFound()
            else -> throw GoogleDriveApiException.HttpError(
                statusCode = response.code,
                message = "Erro na comunicação com o Google Drive (HTTP ${response.code}).",
            )
        }
    }

    private inline fun <reified T> decodeJson(body: String, fallbackMessage: String): T = try {
        json.decodeFromString<T>(body)
    } catch (_: Exception) {
        throw GoogleDriveApiException.HttpError(500, fallbackMessage)
    }

    private fun authHeaders(accessToken: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer $accessToken",
    )

    @Serializable
    private data class DriveAboutResponse(
        val user: DriveUserDto? = null,
    )

    @Serializable
    private data class DriveUserDto(
        val emailAddress: String = "",
    )

    @Serializable
    private data class DriveFilesListResponse(
        val files: List<DriveFileDto> = emptyList(),
    )

    @Serializable
    private data class DriveFileDto(
        val id: String = "",
        val name: String = "",
        val modifiedTime: String? = null,
    )

    @Serializable
    private data class DriveCreateFolderBody(
        val name: String,
        val mimeType: String,
        val parents: List<String>,
    )

    @Serializable
    private data class DriveCreateFileMetadataBody(
        val name: String,
        val mimeType: String,
        val parents: List<String>,
    )

    companion object {
        const val DRIVE_API_BASE = "https://www.googleapis.com/drive/v3"
        const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3"
        const val FOLDER_NAME = "FlashLang"
        const val BACKUP_FILE_NAME = "flashlang-backup.json"
        const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
        private const val JSON_CONTENT_TYPE = "application/json; charset=UTF-8"
    }
}
