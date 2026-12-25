package com.cristiano.flashlang.data.backup.drive

import java.time.Clock
import java.time.Instant

class GoogleDriveBackupRepository(
    private val restClient: GoogleDriveRestClient,
    private val metadataStore: GoogleDriveMetadataStore,
    private val clock: Clock = Clock.systemUTC(),
) {
    fun loadCachedMetadata(): GoogleDriveMetadata = metadataStore.read()

    suspend fun connectWithToken(accessToken: String): GoogleDriveMetadata {
        val email = restClient.getConnectedUserEmail(accessToken)
        val existing = metadataStore.read()
        var folderId: String? = null
        var fileId: String? = null
        var lastBackupMillis: Long? = if (existing.connectedEmail.equals(email, ignoreCase = true)) {
            existing.lastBackupEpochMillis
        } else {
            null
        }

        val remoteFolderId = runCatching { restClient.findFlashLangFolder(accessToken) }.getOrNull()
        if (remoteFolderId != null) {
            folderId = remoteFolderId
            val remoteFile = runCatching { restClient.findBackupFile(accessToken, remoteFolderId) }.getOrNull()
            if (remoteFile != null) {
                fileId = remoteFile.id
                lastBackupMillis = parseModifiedTime(remoteFile.modifiedTimeIso) ?: lastBackupMillis
            }
        }

        val metadata = GoogleDriveMetadata(
            connectedEmail = email,
            folderId = folderId,
            backupFileId = fileId,
            lastBackupEpochMillis = lastBackupMillis,
        )
        metadataStore.save(metadata)
        return metadata
    }

    suspend fun backupNow(accessToken: String, jsonContent: String): GoogleDriveMetadata {
        val current = metadataStore.read()
        var folderId = current.folderId
        val cachedFileId = current.backupFileId

        val uploadedInfo = if (!cachedFileId.isNullOrBlank()) {
            try {
                restClient.updateBackupFile(accessToken, cachedFileId, jsonContent)
            } catch (_: GoogleDriveApiException.NotFound) {
                val (resolvedFolderId, info) = resolveFolderAndUpload(accessToken, folderId, jsonContent)
                folderId = resolvedFolderId
                info
            }
        } else {
            val (resolvedFolderId, info) = resolveFolderAndUpload(accessToken, folderId, jsonContent)
            folderId = resolvedFolderId
            info
        }

        val updated = current.copy(
            folderId = folderId,
            backupFileId = uploadedInfo.id,
            lastBackupEpochMillis = parseModifiedTime(uploadedInfo.modifiedTimeIso) ?: clock.millis(),
        )
        metadataStore.save(updated)
        return updated
    }

    suspend fun fetchRemoteBackupInfo(accessToken: String): DriveBackupFileInfo? {
        val current = metadataStore.read()
        var folderId = current.folderId
        var remoteFile: DriveBackupFileInfo? = null

        if (!folderId.isNullOrBlank()) {
            remoteFile = try {
                restClient.findBackupFile(accessToken, folderId)
            } catch (_: GoogleDriveApiException.NotFound) {
                folderId = null
                null
            }
        }

        if (remoteFile == null) {
            val discoveredFolderId = restClient.findFlashLangFolder(accessToken)
            if (discoveredFolderId == null) {
                metadataStore.save(current.copy(folderId = null, backupFileId = null))
                return null
            }
            folderId = discoveredFolderId
            remoteFile = restClient.findBackupFile(accessToken, discoveredFolderId)
        }

        if (remoteFile == null) {
            metadataStore.save(current.copy(folderId = folderId, backupFileId = null))
            return null
        }

        metadataStore.save(
            current.copy(
                folderId = folderId,
                backupFileId = remoteFile.id,
                lastBackupEpochMillis = parseModifiedTime(remoteFile.modifiedTimeIso) ?: current.lastBackupEpochMillis,
            ),
        )
        return remoteFile
    }

    suspend fun downloadBackup(accessToken: String, fileId: String): String {
        return try {
            restClient.downloadBackupFile(accessToken, fileId)
        } catch (exception: GoogleDriveApiException.NotFound) {
            val current = metadataStore.read()
            metadataStore.save(current.copy(backupFileId = null))
            throw exception
        }
    }

    fun clearLocalConnection() {
        metadataStore.clear()
    }

    private suspend fun resolveFolderAndUpload(
        accessToken: String,
        cachedFolderId: String?,
        jsonContent: String,
    ): Pair<String, DriveBackupFileInfo> {
        var folderId = cachedFolderId?.takeIf(String::isNotBlank)
            ?: restClient.findFlashLangFolder(accessToken)
            ?: restClient.createFlashLangFolder(accessToken)

        val existingFile = try {
            restClient.findBackupFile(accessToken, folderId)
        } catch (_: GoogleDriveApiException.NotFound) {
            folderId = restClient.findFlashLangFolder(accessToken)
                ?: restClient.createFlashLangFolder(accessToken)
            restClient.findBackupFile(accessToken, folderId)
        }

        val info = if (existingFile != null) {
            restClient.updateBackupFile(accessToken, existingFile.id, jsonContent)
        } else {
            try {
                restClient.uploadNewBackupFile(accessToken, folderId, jsonContent)
            } catch (_: GoogleDriveApiException.NotFound) {
                folderId = restClient.findFlashLangFolder(accessToken)
                    ?: restClient.createFlashLangFolder(accessToken)
                restClient.uploadNewBackupFile(accessToken, folderId, jsonContent)
            }
        }
        return folderId to info
    }

    private fun parseModifiedTime(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()
    }
}
