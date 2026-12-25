package com.cristiano.flashlang.ui.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupUiStateTest {

    @Test
    fun defaultState_usesHonestComingSoonDriveStateWithoutFakeData() {
        val state = BackupUiState()
        assertEquals(GoogleDriveBackupState.ComingSoon, state.googleDriveState)
        assertEquals("Meu Drive / FlashLang", state.googleDriveState.folderPath)
    }

    @Test
    fun isLocalExportPrimaryCta_enforcesSingleOrangeCtaRule() {
        assertTrue(isLocalExportPrimaryCta(GoogleDriveBackupState.ComingSoon))
        assertTrue(isLocalExportPrimaryCta(GoogleDriveBackupState.Disconnected))
        assertFalse(
            isLocalExportPrimaryCta(
                GoogleDriveBackupState.Connected(
                    accountEmail = "user@example.com",
                    lastBackupLabel = "hoje, 14:40",
                ),
            ),
        )
    }
}
