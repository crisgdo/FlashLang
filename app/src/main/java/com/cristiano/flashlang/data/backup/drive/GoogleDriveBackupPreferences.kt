package com.cristiano.flashlang.data.backup.drive

import android.content.Context
import android.content.SharedPreferences

data class GoogleDriveMetadata(
    val connectedEmail: String? = null,
    val folderId: String? = null,
    val backupFileId: String? = null,
    val lastBackupEpochMillis: Long? = null,
)

interface GoogleDriveMetadataStore {
    fun read(): GoogleDriveMetadata
    fun save(metadata: GoogleDriveMetadata)
    fun clear()
}

class SharedPreferencesGoogleDriveMetadataStore(context: Context) : GoogleDriveMetadataStore {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun read(): GoogleDriveMetadata {
        val lastBackup = if (prefs.contains(KEY_LAST_BACKUP_MILLIS)) {
            prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L).takeIf { it > 0L }
        } else {
            null
        }
        return GoogleDriveMetadata(
            connectedEmail = prefs.getString(KEY_CONNECTED_EMAIL, null)?.trim()?.takeIf(String::isNotEmpty),
            folderId = prefs.getString(KEY_FOLDER_ID, null)?.trim()?.takeIf(String::isNotEmpty),
            backupFileId = prefs.getString(KEY_BACKUP_FILE_ID, null)?.trim()?.takeIf(String::isNotEmpty),
            lastBackupEpochMillis = lastBackup,
        )
    }

    override fun save(metadata: GoogleDriveMetadata) {
        prefs.edit().apply {
            putOrRemoveString(KEY_CONNECTED_EMAIL, metadata.connectedEmail)
            putOrRemoveString(KEY_FOLDER_ID, metadata.folderId)
            putOrRemoveString(KEY_BACKUP_FILE_ID, metadata.backupFileId)
            val timestamp = metadata.lastBackupEpochMillis
            if (timestamp != null && timestamp > 0L) {
                putLong(KEY_LAST_BACKUP_MILLIS, timestamp)
            } else {
                remove(KEY_LAST_BACKUP_MILLIS)
            }
        }.apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private fun SharedPreferences.Editor.putOrRemoveString(key: String, value: String?) {
        val normalized = value?.trim()?.takeIf(String::isNotEmpty)
        if (normalized != null) {
            putString(key, normalized)
        } else {
            remove(key)
        }
    }

    companion object {
        const val PREFS_NAME = "flashlang_google_drive_backup"
        private const val KEY_CONNECTED_EMAIL = "connected_email"
        private const val KEY_FOLDER_ID = "folder_id"
        private const val KEY_BACKUP_FILE_ID = "backup_file_id"
        private const val KEY_LAST_BACKUP_MILLIS = "last_backup_epoch_millis"
    }
}
