package com.cristiano.flashlang.data.backup.drive

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class ResolutionRequired(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

interface GoogleDriveAuthClient {
    suspend fun authorize(accountEmail: String? = null): DriveAuthOutcome
    fun parseResolutionResult(data: Intent?): DriveAuthOutcome
    suspend fun clearToken(accessToken: String)
    suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?)
}

class PlayServicesGoogleDriveAuthClient(
    context: Context,
) : GoogleDriveAuthClient {
    private val authorizationClient: AuthorizationClient =
        Identity.getAuthorizationClient(context.applicationContext)

    override suspend fun authorize(accountEmail: String?): DriveAuthOutcome {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            val normalizedEmail = accountEmail?.trim()?.takeIf(String::isNotEmpty)
            if (normalizedEmail != null) {
                builder.setAccount(Account(normalizedEmail, GOOGLE_ACCOUNT_TYPE))
            }
            val result = authorizationClient.authorize(builder.build()).awaitTask()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthOutcome.ResolutionRequired(pendingIntent)
                } else {
                    DriveAuthOutcome.Error("Não foi possível abrir a autorização do Google.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Error("Não foi possível obter autorização do Google Drive.")
                }
            }
        } catch (exception: Exception) {
            DriveAuthOutcome.Error(
                exception.localizedMessage?.takeIf(String::isNotBlank)
                    ?: "Não foi possível autorizar o acesso ao Google Drive.",
            )
        }
    }

    override fun parseResolutionResult(data: Intent?): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Error("Autorização do Google cancelada.")
        }
        return try {
            val result = authorizationClient.getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Error("Não foi possível obter autorização do Google Drive.")
            }
        } catch (exception: Exception) {
            DriveAuthOutcome.Error(
                exception.localizedMessage?.takeIf(String::isNotBlank)
                    ?: "Falha ao concluir a autorização do Google Drive.",
            )
        }
    }

    override suspend fun clearToken(accessToken: String) {
        if (accessToken.isBlank()) return
        runCatching {
            val request = ClearTokenRequest.builder()
                .setToken(accessToken)
                .build()
            authorizationClient.clearToken(request).awaitTask()
        }
    }

    override suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?) {
        if (!lastAccessToken.isNullOrBlank()) {
            clearToken(lastAccessToken)
        }
        val normalizedEmail = accountEmail?.trim()?.takeIf(String::isNotEmpty) ?: return
        runCatching {
            val request = RevokeAccessRequest.builder()
                .setAccount(Account(normalizedEmail, GOOGLE_ACCOUNT_TYPE))
                .setScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()
            authorizationClient.revokeAccess(request).awaitTask()
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { value ->
            if (continuation.isActive) continuation.resume(value)
        }
        addOnFailureListener { exception ->
            if (continuation.isActive) continuation.resumeWithException(exception)
        }
        addOnCanceledListener {
            if (continuation.isActive) continuation.cancel()
        }
    }

    private companion object {
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}
