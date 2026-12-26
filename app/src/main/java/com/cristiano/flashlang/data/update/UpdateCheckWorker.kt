package com.cristiano.flashlang.data.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cristiano.flashlang.BuildConfig

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val preferences = UpdatePreferences(SharedPreferencesUpdatePreferencesStore(applicationContext))
        if (!preferences.autoCheckEnabled) return Result.success()

        val client = GitHubUpdateClient(preferences)
        val result = client.checkForUpdate(BuildConfig.VERSION_NAME)
        if (result is UpdateCheckResult.UpdateAvailable) {
            val version = result.release.version
            if (preferences.shouldNotifyForVersion(version, BuildConfig.VERSION_NAME)) {
                preferences.lastNotifiedVersion = version
                UpdateNotificationHelper.showUpdateNotification(applicationContext, result.release)
            }
        }
        return Result.success()
    }
}
