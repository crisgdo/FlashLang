package com.cristiano.flashlang

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cristiano.flashlang.data.update.EXTRA_OPEN_UPDATE_DIALOG
import com.cristiano.flashlang.ui.navigation.FlashLangNavHost
import com.cristiano.flashlang.ui.theme.FlashLangTheme

class MainActivity : ComponentActivity() {
    private var openUpdateDialogFromNotification by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openUpdateDialogFromNotification = intent?.getBooleanExtra(EXTRA_OPEN_UPDATE_DIALOG, false) == true
        enableEdgeToEdge()
        setContent {
            FlashLangTheme {
                val flashLangApplication = application as FlashLangApplication
                FlashLangNavHost(
                    repository = flashLangApplication.deckRepository,
                    userPromptRepository = flashLangApplication.userPromptRepository,
                    database = flashLangApplication.database,
                    appSettingsPreferences = flashLangApplication.appSettingsPreferences,
                    updatePreferences = flashLangApplication.updatePreferences,
                    gitHubUpdateClient = flashLangApplication.gitHubUpdateClient,
                    apkUpdateManager = flashLangApplication.apkUpdateManager,
                    openUpdateDialogFromNotification = openUpdateDialogFromNotification,
                    onConsumeOpenUpdateDialog = { openUpdateDialogFromNotification = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_UPDATE_DIALOG, false)) {
            openUpdateDialogFromNotification = true
        }
    }
}
