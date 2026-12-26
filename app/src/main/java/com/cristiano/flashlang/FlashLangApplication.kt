package com.cristiano.flashlang

import android.app.Application
import androidx.room.Room
import com.cristiano.flashlang.data.local.AppDatabase
import com.cristiano.flashlang.data.preferences.AppSettingsPreferences
import com.cristiano.flashlang.data.repository.DeckRepository
import com.cristiano.flashlang.data.repository.UserPromptRepository
import com.cristiano.flashlang.data.update.ApkUpdateManager
import com.cristiano.flashlang.data.update.GitHubUpdateClient
import com.cristiano.flashlang.data.update.SharedPreferencesUpdatePreferencesStore
import com.cristiano.flashlang.data.update.UpdatePreferences
import com.cristiano.flashlang.data.update.UpdateWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FlashLangApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "flashlang.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6)
            .build()
    }

    val deckRepository: DeckRepository by lazy { DeckRepository(database.deckDao()) }
    val userPromptRepository: UserPromptRepository by lazy { UserPromptRepository(database.userPromptDao()) }
    val appSettingsPreferences: AppSettingsPreferences by lazy { AppSettingsPreferences(this) }

    val updatePreferences: UpdatePreferences by lazy {
        UpdatePreferences(SharedPreferencesUpdatePreferencesStore(this))
    }
    val gitHubUpdateClient: GitHubUpdateClient by lazy { GitHubUpdateClient(updatePreferences) }
    val apkUpdateManager: ApkUpdateManager by lazy { ApkUpdateManager(this, updatePreferences) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            apkUpdateManager.cleanupOldApks(BuildConfig.VERSION_NAME)
        }
        UpdateWorkScheduler.sync(this, updatePreferences.autoCheckEnabled)
    }
}
