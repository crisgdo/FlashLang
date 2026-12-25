package com.cristiano.flashlang.ui.backup

import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cristiano.flashlang.data.backup.BackupCounts
import com.cristiano.flashlang.data.backup.BackupExport
import com.cristiano.flashlang.data.backup.BackupRestorePreview
import com.cristiano.flashlang.data.backup.BackupScope
import com.cristiano.flashlang.data.backup.BackupService
import com.cristiano.flashlang.data.backup.RestoreConflictChoice
import com.cristiano.flashlang.data.backup.drive.DriveAuthOutcome
import com.cristiano.flashlang.data.backup.drive.GoogleDriveApiException
import com.cristiano.flashlang.data.backup.drive.GoogleDriveAuthClient
import com.cristiano.flashlang.data.backup.drive.GoogleDriveBackupRepository
import com.cristiano.flashlang.data.backup.drive.GoogleDriveMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface GoogleDriveBackupState {
    val folderPath: String
        get() = DEFAULT_DRIVE_FOLDER_PATH

    data class Disconnected(
        val isConnecting: Boolean = false,
    ) : GoogleDriveBackupState

    data class Connected(
        val accountEmail: String,
        val lastBackupLabel: String?,
        val isSyncing: Boolean = false,
        val syncStatusLabel: String? = null,
        override val folderPath: String = DEFAULT_DRIVE_FOLDER_PATH,
    ) : GoogleDriveBackupState

    companion object {
        const val DEFAULT_DRIVE_FOLDER_PATH = "Meu Drive / FlashLang"
    }
}

data class DriveRestoreConfirmation(
    val fileId: String,
    val modifiedTimeLabel: String,
)

internal fun isLocalExportPrimaryCta(driveState: GoogleDriveBackupState): Boolean =
    driveState !is GoogleDriveBackupState.Connected

internal fun formatDriveTimestamp(
    epochMillis: Long?,
    nowMillis: Long,
    zoneId: ZoneId,
): String? {
    if (epochMillis == null || epochMillis <= 0L) return null
    val ptBr = Locale.forLanguageTag("pt-BR")
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", ptBr)
    val timeText = dateTime.format(timeFormatter)
    return when (dateTime.toLocalDate()) {
        today -> "hoje, $timeText"
        today.minusDays(1) -> "ontem, $timeText"
        else -> {
            val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", ptBr)
            "${dateTime.format(dateFormatter)} às $timeText"
        }
    }
}

internal fun formatDriveIsoTimestamp(
    isoString: String?,
    nowMillis: Long,
    zoneId: ZoneId,
): String {
    if (isoString.isNullOrBlank()) return "data não informada"
    val millis = runCatching { Instant.parse(isoString).toEpochMilli() }.getOrNull() ?: return "data não informada"
    return formatDriveTimestamp(millis, nowMillis, zoneId) ?: "data não informada"
}

private sealed interface PendingDriveAction {
    data object Connect : PendingDriveAction
    data class BackupNow(val includeProgress: Boolean) : PendingDriveAction
    data object RequestRestore : PendingDriveAction
}

data class BackupUiState(
    val counts: BackupCounts = BackupCounts(0, 0, 0),
    val googleDriveState: GoogleDriveBackupState = GoogleDriveBackupState.Disconnected(),
    val pendingDriveAuthIntent: PendingIntent? = null,
    val driveRestoreConfirmation: DriveRestoreConfirmation? = null,
    val isLoading: Boolean = true,
    val isRestoring: Boolean = false,
    val export: BackupExport? = null,
    val restorePreview: BackupRestorePreview? = null,
    val restoreSourceLabel: String? = null,
    val message: String? = null,
    val errorMessage: String? = null,
)

class BackupViewModel(
    private val backupService: BackupService,
    private val driveRepository: GoogleDriveBackupRepository? = null,
    private val driveAuthClient: GoogleDriveAuthClient? = null,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    coroutineScope: CoroutineScope? = null,
) : ViewModel() {
    private val scope: CoroutineScope = coroutineScope ?: viewModelScope
    private val _state = MutableStateFlow(BackupUiState(googleDriveState = initialDriveState()))
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    // Token mantido apenas em memória durante a sessão — nunca persistido em disco.
    private var lastAccessToken: String? = null
    private var pendingDriveAction: PendingDriveAction? = null

    init {
        scope.launch {
            runCatching { backupService.counts() }
                .onSuccess { counts -> _state.update { it.copy(counts = counts, isLoading = false) } }
                .onFailure { exception ->
                    _state.update { it.copy(isLoading = false, errorMessage = exception.message ?: "Não foi possível ler os dados.") }
                }
        }
    }

    private fun initialDriveState(): GoogleDriveBackupState {
        val cached = driveRepository?.loadCachedMetadata() ?: return GoogleDriveBackupState.Disconnected()
        return metadataToUiState(cached)
    }

    private fun metadataToUiState(metadata: GoogleDriveMetadata): GoogleDriveBackupState {
        val email = metadata.connectedEmail?.takeIf(String::isNotBlank)
            ?: return GoogleDriveBackupState.Disconnected()
        return GoogleDriveBackupState.Connected(
            accountEmail = email,
            lastBackupLabel = formatDriveTimestamp(metadata.lastBackupEpochMillis, clock.millis(), zoneId),
        )
    }

    fun export(scope: BackupScope, includeProgress: Boolean) {
        _state.update { it.copy(errorMessage = null, message = null) }
        this.scope.launch {
            runCatching { backupService.createExport(scope, includeProgress) }
                .onSuccess { file -> _state.update { it.copy(export = file) } }
                .onFailure { exception -> _state.update { it.copy(errorMessage = exception.message ?: "Não foi possível criar o backup.") } }
        }
    }

    fun prepareRestore(content: String, sourceLabel: String = "Arquivo JSON local") {
        _state.update { it.copy(isRestoring = true, errorMessage = null, message = null, restorePreview = null, restoreSourceLabel = null) }
        scope.launch {
            runCatching { backupService.prepareRestore(content) }
                .onSuccess { preview ->
                    _state.update {
                        it.copy(
                            isRestoring = false,
                            restorePreview = preview,
                            restoreSourceLabel = sourceLabel,
                        )
                    }
                }
                .onFailure { exception ->
                    _state.update { it.copy(isRestoring = false, errorMessage = exception.message ?: "Não foi possível ler o arquivo de backup.") }
                }
        }
    }

    fun restore(choice: RestoreConflictChoice) {
        val preview = _state.value.restorePreview ?: return
        _state.update { it.copy(isRestoring = true, errorMessage = null) }
        scope.launch {
            try {
                backupService.restore(preview, choice)
                val counts = backupService.counts()
                _state.update {
                    it.copy(
                        counts = counts,
                        isRestoring = false,
                        restorePreview = null,
                        restoreSourceLabel = null,
                        message = "Restauração concluída.",
                    )
                }
            } catch (exception: Exception) {
                _state.update { it.copy(isRestoring = false, errorMessage = exception.message ?: "Não foi possível restaurar o backup.") }
            }
        }
    }

    fun connectGoogleDrive() {
        val authClient = driveAuthClient ?: return
        if (driveRepository == null) return
        _state.update {
            it.copy(
                errorMessage = null,
                message = null,
                googleDriveState = GoogleDriveBackupState.Disconnected(isConnecting = true),
            )
        }
        scope.launch {
            when (val outcome = authClient.authorize(accountEmail = null)) {
                is DriveAuthOutcome.Authorized -> completeConnect(outcome.accessToken)
                is DriveAuthOutcome.ResolutionRequired -> {
                    pendingDriveAction = PendingDriveAction.Connect
                    _state.update {
                        it.copy(
                            pendingDriveAuthIntent = outcome.pendingIntent,
                            googleDriveState = GoogleDriveBackupState.Disconnected(isConnecting = false),
                        )
                    }
                }
                is DriveAuthOutcome.Error -> {
                    _state.update {
                        it.copy(
                            googleDriveState = GoogleDriveBackupState.Disconnected(isConnecting = false),
                            errorMessage = outcome.message,
                        )
                    }
                }
            }
        }
    }

    fun consumeDriveAuthIntent() {
        _state.update { it.copy(pendingDriveAuthIntent = null) }
    }

    fun onDriveAuthResolutionResult(succeeded: Boolean, data: Intent?) {
        val action = pendingDriveAction ?: PendingDriveAction.Connect
        pendingDriveAction = null
        val authClient = driveAuthClient ?: return

        if (!succeeded) {
            _state.update { current ->
                current.copy(
                    pendingDriveAuthIntent = null,
                    googleDriveState = when (val drive = current.googleDriveState) {
                        is GoogleDriveBackupState.Connected -> drive.copy(isSyncing = false, syncStatusLabel = null)
                        is GoogleDriveBackupState.Disconnected -> GoogleDriveBackupState.Disconnected(isConnecting = false)
                    },
                    errorMessage = "Autorização do Google cancelada.",
                )
            }
            return
        }

        when (val outcome = authClient.parseResolutionResult(data)) {
            is DriveAuthOutcome.Authorized -> {
                lastAccessToken = outcome.accessToken
                scope.launch {
                    when (action) {
                        PendingDriveAction.Connect -> completeConnect(outcome.accessToken)
                        is PendingDriveAction.BackupNow -> performDriveBackupWithToken(outcome.accessToken, action.includeProgress)
                        PendingDriveAction.RequestRestore -> performFetchRemoteInfoWithToken(outcome.accessToken)
                    }
                }
            }
            is DriveAuthOutcome.ResolutionRequired -> {
                _state.update {
                    it.copy(
                        pendingDriveAuthIntent = null,
                        errorMessage = "Não foi possível concluir a autorização do Google.",
                    )
                }
            }
            is DriveAuthOutcome.Error -> {
                _state.update { current ->
                    current.copy(
                        pendingDriveAuthIntent = null,
                        googleDriveState = when (val drive = current.googleDriveState) {
                            is GoogleDriveBackupState.Connected -> drive.copy(isSyncing = false, syncStatusLabel = null)
                            is GoogleDriveBackupState.Disconnected -> GoogleDriveBackupState.Disconnected(isConnecting = false)
                        },
                        errorMessage = outcome.message,
                    )
                }
            }
        }
    }

    fun backupToGoogleDrive(includeProgress: Boolean) {
        val connected = _state.value.googleDriveState as? GoogleDriveBackupState.Connected ?: return
        if (driveRepository == null || driveAuthClient == null) return
        _state.update {
            it.copy(
                errorMessage = null,
                message = null,
                googleDriveState = connected.copy(isSyncing = true, syncStatusLabel = "Enviando backup..."),
            )
        }
        scope.launch {
            executeWithFreshToken(
                accountEmail = connected.accountEmail,
                pendingAction = PendingDriveAction.BackupNow(includeProgress),
                onSuccess = { token -> performDriveBackupWithToken(token, includeProgress) },
            )
        }
    }

    fun requestRestoreFromGoogleDrive() {
        val connected = _state.value.googleDriveState as? GoogleDriveBackupState.Connected ?: return
        if (driveRepository == null || driveAuthClient == null) return
        _state.update {
            it.copy(
                errorMessage = null,
                message = null,
                driveRestoreConfirmation = null,
                googleDriveState = connected.copy(isSyncing = true, syncStatusLabel = "Buscando backup..."),
            )
        }
        scope.launch {
            executeWithFreshToken(
                accountEmail = connected.accountEmail,
                pendingAction = PendingDriveAction.RequestRestore,
                onSuccess = { token -> performFetchRemoteInfoWithToken(token) },
            )
        }
    }

    fun confirmRestoreFromGoogleDrive() {
        val confirmation = _state.value.driveRestoreConfirmation ?: return
        val connected = _state.value.googleDriveState as? GoogleDriveBackupState.Connected ?: return
        val repository = driveRepository ?: return
        _state.update {
            it.copy(
                driveRestoreConfirmation = null,
                errorMessage = null,
                message = null,
                googleDriveState = connected.copy(isSyncing = true, syncStatusLabel = "Baixando backup..."),
            )
        }
        scope.launch {
            executeWithFreshToken(
                accountEmail = connected.accountEmail,
                pendingAction = PendingDriveAction.RequestRestore,
                onSuccess = { token ->
                    val content = repository.downloadBackup(token, confirmation.fileId)
                    clearSyncingState()
                    _state.update { it.copy(isRestoring = true, restorePreview = null, restoreSourceLabel = null) }
                    runCatching { backupService.prepareRestore(content) }
                        .onSuccess { preview ->
                            _state.update {
                                it.copy(
                                    isRestoring = false,
                                    restorePreview = preview,
                                    restoreSourceLabel = "Google Drive · ${confirmation.modifiedTimeLabel}",
                                )
                            }
                        }
                        .onFailure { exception ->
                            _state.update {
                                it.copy(
                                    isRestoring = false,
                                    errorMessage = exception.message ?: "Não foi possível ler o backup do Drive.",
                                )
                            }
                        }
                },
            )
        }
    }

    fun dismissDriveRestoreConfirmation() {
        _state.update { it.copy(driveRestoreConfirmation = null) }
    }

    fun disconnectGoogleDrive() {
        val currentEmail = (_state.value.googleDriveState as? GoogleDriveBackupState.Connected)?.accountEmail
            ?: driveRepository?.loadCachedMetadata()?.connectedEmail
        val tokenToClear = lastAccessToken
        lastAccessToken = null
        pendingDriveAction = null
        driveRepository?.clearLocalConnection()
        _state.update {
            it.copy(
                googleDriveState = GoogleDriveBackupState.Disconnected(),
                pendingDriveAuthIntent = null,
                driveRestoreConfirmation = null,
                message = "Conta do Google Drive desconectada.",
                errorMessage = null,
            )
        }
        val authClient = driveAuthClient ?: return
        scope.launch {
            authClient.revokeAccess(currentEmail, tokenToClear)
        }
    }

    private suspend fun completeConnect(accessToken: String) {
        val repository = driveRepository ?: return
        lastAccessToken = accessToken
        try {
            val metadata = repository.connectWithToken(accessToken)
            _state.update {
                it.copy(
                    googleDriveState = metadataToUiState(metadata),
                    message = "Google Drive conectado.",
                    errorMessage = null,
                )
            }
        } catch (exception: GoogleDriveApiException.Unauthorized) {
            driveAuthClient?.clearToken(accessToken)
            lastAccessToken = null
            _state.update {
                it.copy(
                    googleDriveState = GoogleDriveBackupState.Disconnected(),
                    errorMessage = exception.message ?: "Sessão do Google expirada. Conecte novamente.",
                )
            }
        } catch (exception: Exception) {
            _state.update {
                it.copy(
                    googleDriveState = GoogleDriveBackupState.Disconnected(),
                    errorMessage = friendlyDriveError(exception),
                )
            }
        }
    }

    private suspend fun executeWithFreshToken(
        accountEmail: String,
        pendingAction: PendingDriveAction,
        onSuccess: suspend (String) -> Unit,
    ) {
        val authClient = driveAuthClient ?: return
        var currentToken = when (val outcome = authClient.authorize(accountEmail)) {
            is DriveAuthOutcome.Authorized -> outcome.accessToken
            is DriveAuthOutcome.ResolutionRequired -> {
                pendingDriveAction = pendingAction
                clearSyncingState()
                _state.update { it.copy(pendingDriveAuthIntent = outcome.pendingIntent) }
                return
            }
            is DriveAuthOutcome.Error -> {
                clearSyncingState()
                _state.update { it.copy(errorMessage = outcome.message) }
                return
            }
        }
        lastAccessToken = currentToken

        try {
            onSuccess(currentToken)
        } catch (_: GoogleDriveApiException.Unauthorized) {
            // Token expirado: limpa e tenta renovar exatamente uma vez.
            authClient.clearToken(currentToken)
            lastAccessToken = null
            val retryOutcome = authClient.authorize(accountEmail)
            when (retryOutcome) {
                is DriveAuthOutcome.Authorized -> {
                    currentToken = retryOutcome.accessToken
                    lastAccessToken = currentToken
                    try {
                        onSuccess(currentToken)
                    } catch (retryException: Exception) {
                        clearSyncingState()
                        _state.update { it.copy(errorMessage = friendlyDriveError(retryException)) }
                    }
                }
                is DriveAuthOutcome.ResolutionRequired -> {
                    pendingDriveAction = pendingAction
                    clearSyncingState()
                    _state.update { it.copy(pendingDriveAuthIntent = retryOutcome.pendingIntent) }
                }
                is DriveAuthOutcome.Error -> {
                    clearSyncingState()
                    _state.update { it.copy(errorMessage = "Sessão do Google expirada. Conecte novamente.") }
                }
            }
        } catch (exception: Exception) {
            clearSyncingState()
            _state.update { it.copy(errorMessage = friendlyDriveError(exception)) }
        }
    }

    private suspend fun performDriveBackupWithToken(accessToken: String, includeProgress: Boolean) {
        val repository = driveRepository ?: return
        val connected = _state.value.googleDriveState as? GoogleDriveBackupState.Connected
        if (connected != null) {
            _state.update {
                it.copy(googleDriveState = connected.copy(isSyncing = true, syncStatusLabel = "Enviando backup..."))
            }
        }
        val export = backupService.createExport(BackupScope.ALL, includeProgress)
        val updatedMetadata = repository.backupNow(accessToken, export.json)
        _state.update {
            it.copy(
                googleDriveState = metadataToUiState(updatedMetadata),
                message = "Backup salvo no Google Drive.",
                errorMessage = null,
            )
        }
    }

    private suspend fun performFetchRemoteInfoWithToken(accessToken: String) {
        val repository = driveRepository ?: return
        val remoteFile = repository.fetchRemoteBackupInfo(accessToken)
        clearSyncingState()
        if (remoteFile == null) {
            _state.update {
                it.copy(errorMessage = "Nenhum backup encontrado na pasta Meu Drive / FlashLang.")
            }
            return
        }
        val formattedTime = formatDriveIsoTimestamp(remoteFile.modifiedTimeIso, clock.millis(), zoneId)
        _state.update {
            it.copy(
                driveRestoreConfirmation = DriveRestoreConfirmation(
                    fileId = remoteFile.id,
                    modifiedTimeLabel = formattedTime,
                ),
            )
        }
    }

    private fun clearSyncingState() {
        _state.update { current ->
            val drive = current.googleDriveState
            if (drive is GoogleDriveBackupState.Connected) {
                current.copy(googleDriveState = drive.copy(isSyncing = false, syncStatusLabel = null))
            } else {
                current
            }
        }
    }

    private fun friendlyDriveError(exception: Exception): String = when (exception) {
        is GoogleDriveApiException.Network -> "Sem conexão com a internet. Verifique sua rede e tente novamente."
        is GoogleDriveApiException.Unauthorized -> "Sessão do Google expirada. Conecte novamente."
        is GoogleDriveApiException.NotFound -> "Backup não encontrado no Google Drive."
        is GoogleDriveApiException.HttpError -> exception.message ?: "Erro na comunicação com o Google Drive."
        else -> exception.message?.takeIf(String::isNotBlank) ?: "Não foi possível concluir a operação no Google Drive."
    }

    fun dismissExport() { _state.update { it.copy(export = null) } }
    fun dismissRestorePreview() { _state.update { it.copy(restorePreview = null, restoreSourceLabel = null) } }
    fun dismissMessages() { _state.update { it.copy(message = null, errorMessage = null) } }

    class Factory(
        private val service: BackupService,
        private val driveRepository: GoogleDriveBackupRepository? = null,
        private val driveAuthClient: GoogleDriveAuthClient? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(BackupViewModel::class.java))
            return BackupViewModel(
                backupService = service,
                driveRepository = driveRepository,
                driveAuthClient = driveAuthClient,
            ) as T
        }
    }
}
