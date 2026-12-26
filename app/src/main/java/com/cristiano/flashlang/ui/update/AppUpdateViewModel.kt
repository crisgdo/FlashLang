package com.cristiano.flashlang.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cristiano.flashlang.BuildConfig
import com.cristiano.flashlang.data.update.ApkDownloadState
import com.cristiano.flashlang.data.update.ApkUpdateManager
import com.cristiano.flashlang.data.update.GitHubUpdateClient
import com.cristiano.flashlang.data.update.SemVerComparator
import com.cristiano.flashlang.data.update.UpdateCheckResult
import com.cristiano.flashlang.data.update.UpdatePreferences
import com.cristiano.flashlang.data.update.UpdateReleaseInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Clock

sealed interface UpdateDialogState {
    val release: UpdateReleaseInfo

    data class Available(override val release: UpdateReleaseInfo) : UpdateDialogState

    data class Downloading(
        override val release: UpdateReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?,
    ) : UpdateDialogState

    data class PermissionRequired(
        override val release: UpdateReleaseInfo,
        val apkFile: File,
    ) : UpdateDialogState

    data class ReadyToInstall(
        override val release: UpdateReleaseInfo,
        val apkFile: File,
    ) : UpdateDialogState

    data class Error(
        override val release: UpdateReleaseInfo,
        val message: String,
    ) : UpdateDialogState
}

data class AppUpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val autoCheckEnabled: Boolean = true,
    val isCheckingManually: Boolean = false,
    val manualCheckFeedback: String? = null,
    val isManualCheckError: Boolean = false,
    val dialogState: UpdateDialogState? = null,
)

class AppUpdateViewModel(
    private val preferences: UpdatePreferences,
    private val updateClient: GitHubUpdateClient,
    private val apkUpdateManager: ApkUpdateManager,
    private val onSyncWorker: (Boolean) -> Unit,
    private val onInstallApk: (File) -> Unit,
    private val onOpenUnknownSourcesSettings: () -> Unit,
    private val onOpenBrowserUrl: (String) -> Unit,
    private val currentVersion: String = BuildConfig.VERSION_NAME,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _state = MutableStateFlow(
        AppUpdateUiState(
            currentVersion = currentVersion,
            autoCheckEnabled = preferences.autoCheckEnabled,
        ),
    )
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private var downloadJob: Job? = null
    private var foregroundCheckStarted = false

    fun onAppForeground(openedFromNotification: Boolean) {
        if (openedFromNotification) {
            val cached = preferences.readCachedRelease()
            if (cached != null && SemVerComparator.isNewer(cached.version, currentVersion)) {
                openReleaseDialog(cached)
            } else {
                checkManually(openSilentlyOnUpToDate = true)
            }
            return
        }

        if (foregroundCheckStarted) return
        foregroundCheckStarted = true

        if (!preferences.shouldRunForegroundAutoCheck(clock.millis())) return

        viewModelScope.launch {
            val result = updateClient.checkForUpdate(currentVersion)
            if (result is UpdateCheckResult.UpdateAvailable && !result.isIgnored) {
                openReleaseDialog(result.release)
            }
        }
    }

    fun checkManually(openSilentlyOnUpToDate: Boolean = false) {
        if (_state.value.isCheckingManually) return
        _state.update {
            it.copy(
                isCheckingManually = true,
                manualCheckFeedback = null,
                isManualCheckError = false,
            )
        }
        viewModelScope.launch {
            when (val result = updateClient.checkForUpdate(currentVersion)) {
                // Ajuste fino 2: checagem manual desconsidera ignoredVersion
                is UpdateCheckResult.UpdateAvailable -> {
                    _state.update {
                        it.copy(
                            isCheckingManually = false,
                            manualCheckFeedback = null,
                            isManualCheckError = false,
                        )
                    }
                    openReleaseDialog(result.release)
                }

                is UpdateCheckResult.UpToDate -> {
                    _state.update {
                        it.copy(
                            isCheckingManually = false,
                            manualCheckFeedback = if (openSilentlyOnUpToDate) {
                                null
                            } else {
                                "Você já está na versão mais recente (v$currentVersion)."
                            },
                            isManualCheckError = false,
                        )
                    }
                }

                is UpdateCheckResult.Error -> {
                    _state.update {
                        it.copy(
                            isCheckingManually = false,
                            manualCheckFeedback = if (openSilentlyOnUpToDate) null else result.message,
                            isManualCheckError = !openSilentlyOnUpToDate,
                        )
                    }
                }
            }
        }
    }

    fun clearManualFeedback() {
        _state.update { it.copy(manualCheckFeedback = null, isManualCheckError = false) }
    }

    fun setAutoCheckEnabled(enabled: Boolean) {
        preferences.autoCheckEnabled = enabled
        _state.update { it.copy(autoCheckEnabled = enabled) }
        onSyncWorker(enabled)
    }

    fun startDownloadOrInstall() {
        val currentDialog = _state.value.dialogState ?: return
        val release = currentDialog.release
        val downloadUrl = release.apkDownloadUrl

        if (downloadUrl.isNullOrBlank()) {
            onOpenBrowserUrl(release.htmlUrl)
            return
        }

        val existingApk = apkUpdateManager.getValidDownloadedApk(release)
        if (existingApk != null) {
            proceedToInstallOrRequestPermission(release, existingApk)
            return
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            apkUpdateManager.downloadApk(downloadUrl, release.apkSizeBytes).collect { downloadState ->
                when (downloadState) {
                    is ApkDownloadState.Downloading -> {
                        _state.update {
                            it.copy(
                                dialogState = UpdateDialogState.Downloading(
                                    release = release,
                                    downloadedBytes = downloadState.downloadedBytes,
                                    totalBytes = downloadState.totalBytes,
                                    progress = downloadState.progress,
                                ),
                            )
                        }
                    }

                    is ApkDownloadState.Completed -> {
                        proceedToInstallOrRequestPermission(release, downloadState.file)
                    }

                    is ApkDownloadState.Failed -> {
                        _state.update {
                            it.copy(
                                dialogState = UpdateDialogState.Error(
                                    release = release,
                                    message = downloadState.message,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelDownload() {
        val release = _state.value.dialogState?.release ?: return
        downloadJob?.cancel()
        downloadJob = null
        _state.update { it.copy(dialogState = UpdateDialogState.Available(release)) }
    }

    fun openUnknownSourcesSettings() {
        onOpenUnknownSourcesSettings()
    }

    fun installDownloadedApk() {
        val currentDialog = _state.value.dialogState ?: return
        val file = when (currentDialog) {
            is UpdateDialogState.ReadyToInstall -> currentDialog.apkFile
            is UpdateDialogState.PermissionRequired -> currentDialog.apkFile
            else -> apkUpdateManager.getValidDownloadedApk(currentDialog.release)
        } ?: run {
            startDownloadOrInstall()
            return
        }
        proceedToInstallOrRequestPermission(currentDialog.release, file)
    }

    fun openReleaseInBrowser() {
        val release = _state.value.dialogState?.release ?: return
        onOpenBrowserUrl(release.htmlUrl)
    }

    fun onAppResumed() {
        val currentDialog = _state.value.dialogState
        if (currentDialog is UpdateDialogState.PermissionRequired && apkUpdateManager.canInstallPackages()) {
            _state.update {
                it.copy(dialogState = UpdateDialogState.ReadyToInstall(currentDialog.release, currentDialog.apkFile))
            }
        }
    }

    fun dismissDialog() {
        if (_state.value.dialogState is UpdateDialogState.Downloading) {
            cancelDownload()
        }
        _state.update { it.copy(dialogState = null) }
    }

    fun ignoreCurrentUpdate() {
        val release = _state.value.dialogState?.release ?: return
        preferences.ignoredVersion = release.version
        _state.update { it.copy(dialogState = null) }
    }

    private fun openReleaseDialog(release: UpdateReleaseInfo) {
        val existingApk = apkUpdateManager.getValidDownloadedApk(release)
        val nextDialogState = if (existingApk != null) {
            if (apkUpdateManager.canInstallPackages()) {
                UpdateDialogState.ReadyToInstall(release, existingApk)
            } else {
                UpdateDialogState.PermissionRequired(release, existingApk)
            }
        } else {
            UpdateDialogState.Available(release)
        }
        _state.update { it.copy(dialogState = nextDialogState) }
    }

    private fun proceedToInstallOrRequestPermission(release: UpdateReleaseInfo, file: File) {
        if (apkUpdateManager.canInstallPackages()) {
            _state.update { it.copy(dialogState = UpdateDialogState.ReadyToInstall(release, file)) }
            onInstallApk(file)
        } else {
            _state.update { it.copy(dialogState = UpdateDialogState.PermissionRequired(release, file)) }
        }
    }

    class Factory(
        private val preferences: UpdatePreferences,
        private val updateClient: GitHubUpdateClient,
        private val apkUpdateManager: ApkUpdateManager,
        private val onSyncWorker: (Boolean) -> Unit,
        private val onInstallApk: (File) -> Unit,
        private val onOpenUnknownSourcesSettings: () -> Unit,
        private val onOpenBrowserUrl: (String) -> Unit,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AppUpdateViewModel::class.java))
            return AppUpdateViewModel(
                preferences = preferences,
                updateClient = updateClient,
                apkUpdateManager = apkUpdateManager,
                onSyncWorker = onSyncWorker,
                onInstallApk = onInstallApk,
                onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                onOpenBrowserUrl = onOpenBrowserUrl,
            ) as T
        }
    }
}
