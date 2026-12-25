package com.cristiano.flashlang.ui.backup

import android.content.Intent
import com.cristiano.flashlang.data.backup.BackupDataStore
import com.cristiano.flashlang.data.backup.BackupService
import com.cristiano.flashlang.data.backup.drive.DriveAuthOutcome
import com.cristiano.flashlang.data.backup.drive.DriveHttpRequest
import com.cristiano.flashlang.data.backup.drive.DriveHttpResponse
import com.cristiano.flashlang.data.backup.drive.DriveHttpTransport
import com.cristiano.flashlang.data.backup.drive.GoogleDriveAuthClient
import com.cristiano.flashlang.data.backup.drive.GoogleDriveBackupRepository
import com.cristiano.flashlang.data.backup.drive.GoogleDriveMetadata
import com.cristiano.flashlang.data.backup.drive.GoogleDriveMetadataStore
import com.cristiano.flashlang.data.backup.drive.GoogleDriveRestClient
import com.cristiano.flashlang.data.model.Card
import com.cristiano.flashlang.data.model.Deck
import com.cristiano.flashlang.data.model.UserPrompt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class BackupUiStateTest {

    private class InMemoryBackupDataStore : BackupDataStore {
        val decks = mutableListOf(Deck(id = 1, name = "Inglês", language = "en"))
        val cards = mutableListOf(
            Card(
                id = 1,
                deckId = 1,
                term = "hello",
                type = "word",
                termTranslation = "olá",
                example = "Hello world.",
                exampleTranslation = "Olá mundo.",
                repetitions = 3,
                intervalDays = 10,
                easeFactor = 2.6,
            ),
        )
        val prompts = mutableListOf<UserPrompt>()

        override suspend fun <T> transaction(block: suspend BackupDataStore.() -> T): T = block()
        override suspend fun getDecks(): List<Deck> = decks.toList()
        override suspend fun getCards(deckId: Long): List<Card> = cards.filter { it.deckId == deckId }
        override suspend fun getPrompts(): List<UserPrompt> = prompts.toList()
        override suspend fun insertDeckWithCards(deck: Deck, cards: List<Card>) {
            val id = (decks.maxOfOrNull { it.id } ?: 0L) + 1L
            decks += deck.copy(id = id)
            this.cards += cards.map { it.copy(deckId = id) }
        }
        override suspend fun deleteDeck(deckId: Long) {
            decks.removeAll { it.id == deckId }
            cards.removeAll { it.deckId == deckId }
        }
        override suspend fun insertPrompt(prompt: UserPrompt) { prompts += prompt }
        override suspend fun deletePrompt(promptId: Long) { prompts.removeAll { it.id == promptId } }
    }

    private class InMemoryMetadataStore(
        var value: GoogleDriveMetadata = GoogleDriveMetadata(),
    ) : GoogleDriveMetadataStore {
        override fun read(): GoogleDriveMetadata = value
        override fun save(metadata: GoogleDriveMetadata) { value = metadata }
        override fun clear() { value = GoogleDriveMetadata() }
    }

    private class FakeAuthClient(
        private val tokens: ArrayDeque<DriveAuthOutcome>,
    ) : GoogleDriveAuthClient {
        val clearedTokens = mutableListOf<String>()
        var revokedAccount: String? = null
        var revokeCalls = 0

        override suspend fun authorize(accountEmail: String?): DriveAuthOutcome = tokens.removeFirst()
        override fun parseResolutionResult(data: Intent?): DriveAuthOutcome =
            DriveAuthOutcome.Error("unused")
        override suspend fun clearToken(accessToken: String) {
            clearedTokens += accessToken
        }
        override suspend fun revokeAccess(accountEmail: String?, lastAccessToken: String?) {
            revokeCalls++
            revokedAccount = accountEmail
            if (!lastAccessToken.isNullOrBlank()) clearedTokens += lastAccessToken
        }
    }

    private class ScriptedTransport(
        private val handler: (DriveHttpRequest) -> DriveHttpResponse,
    ) : DriveHttpTransport {
        val requests = mutableListOf<DriveHttpRequest>()
        override suspend fun execute(request: DriveHttpRequest): DriveHttpResponse {
            requests += request
            return handler(request)
        }
    }

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-25T18:00:00Z"), ZoneOffset.UTC)

    @Test
    fun defaultState_isDisconnectedWithoutFakeData() {
        val state = BackupUiState()
        assertEquals(GoogleDriveBackupState.Disconnected(), state.googleDriveState)
        assertEquals("Meu Drive / FlashLang", state.googleDriveState.folderPath)
    }

    @Test
    fun isLocalExportPrimaryCta_enforcesSingleOrangeCtaRule() {
        assertTrue(isLocalExportPrimaryCta(GoogleDriveBackupState.Disconnected()))
        assertTrue(isLocalExportPrimaryCta(GoogleDriveBackupState.Disconnected(isConnecting = true)))
        assertFalse(
            isLocalExportPrimaryCta(
                GoogleDriveBackupState.Connected(
                    accountEmail = "user@example.com",
                    lastBackupLabel = "hoje, 14:40",
                ),
            ),
        )
    }

    @Test
    fun connectAndDisconnect_updateStateAndRevokeAccess() = runBlocking {
        val store = InMemoryMetadataStore()
        val auth = FakeAuthClient(ArrayDeque(listOf(DriveAuthOutcome.Authorized("tok-1"))))
        val transport = ScriptedTransport { req ->
            when {
                req.url.contains("/about") -> DriveHttpResponse(200, """{"user":{"emailAddress":"user@example.com"}}""")
                else -> DriveHttpResponse(200, """{"files":[]}""")
            }
        }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)
        val service = BackupService(InMemoryBackupDataStore(), clock = fixedClock)
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val vm = BackupViewModel(service, repo, auth, fixedClock, ZoneOffset.UTC, scope)
            vm.connectGoogleDrive()

            val connected = vm.state.value.googleDriveState as GoogleDriveBackupState.Connected
            assertEquals("user@example.com", connected.accountEmail)
            assertNull(connected.lastBackupLabel)
            assertFalse(isLocalExportPrimaryCta(connected))

            vm.disconnectGoogleDrive()
            assertEquals(GoogleDriveBackupState.Disconnected(), vm.state.value.googleDriveState)
            assertEquals(1, auth.revokeCalls)
            assertEquals("user@example.com", auth.revokedAccount)
            assertEquals(GoogleDriveMetadata(), store.value)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun backupToGoogleDrive_retriesOnceAfter401AndRespectsIncludeProgress() = runBlocking {
        val store = InMemoryMetadataStore(
            GoogleDriveMetadata(connectedEmail = "user@example.com", folderId = "f-1", backupFileId = "b-1"),
        )
        val auth = FakeAuthClient(
            ArrayDeque(
                listOf(
                    DriveAuthOutcome.Authorized("expired-tok"),
                    DriveAuthOutcome.Authorized("fresh-tok"),
                ),
            ),
        )
        var patchAttempts = 0
        var uploadedJson = ""
        val transport = ScriptedTransport { req ->
            patchAttempts++
            if (req.headers["Authorization"] == "Bearer expired-tok") {
                DriveHttpResponse(401, "{}")
            } else {
                uploadedJson = req.body.orEmpty()
                DriveHttpResponse(200, """{"id":"b-1","name":"flashlang-backup.json","modifiedTime":"2026-12-25T17:55:00Z"}""")
            }
        }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)
        val service = BackupService(InMemoryBackupDataStore(), clock = fixedClock)
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val vm = BackupViewModel(service, repo, auth, fixedClock, ZoneOffset.UTC, scope)
            vm.backupToGoogleDrive(includeProgress = false)

            assertEquals(2, patchAttempts)
            assertEquals(listOf("expired-tok"), auth.clearedTokens)
            assertFalse(uploadedJson.contains("\"progress\""))
            val connected = vm.state.value.googleDriveState as GoogleDriveBackupState.Connected
            assertEquals("hoje, 17:55", connected.lastBackupLabel)
            assertEquals("Backup salvo no Google Drive.", vm.state.value.message)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun restoreFromGoogleDrive_showsMissingMessageOrConfirmsAndPreparesPreview() = runBlocking {
        val remoteBackupJson = BackupService(InMemoryBackupDataStore(), clock = fixedClock)
            .createExport(com.cristiano.flashlang.data.backup.BackupScope.ALL, includeProgress = true)
            .json

        val store = InMemoryMetadataStore(
            GoogleDriveMetadata(connectedEmail = "user@example.com", folderId = "f-1"),
        )
        val auth = FakeAuthClient(
            ArrayDeque(
                listOf(
                    DriveAuthOutcome.Authorized("tok"),
                    DriveAuthOutcome.Authorized("tok"),
                    DriveAuthOutcome.Authorized("tok"),
                ),
            ),
        )
        var remoteExists = false
        val transport = ScriptedTransport { req ->
            when {
                req.url.contains("alt=media") -> DriveHttpResponse(200, remoteBackupJson)
                req.url.contains("flashlang-backup.json") -> {
                    if (remoteExists) {
                        DriveHttpResponse(200, """{"files":[{"id":"b-9","name":"flashlang-backup.json","modifiedTime":"2026-12-25T16:30:00Z"}]}""")
                    } else {
                        DriveHttpResponse(200, """{"files":[]}""")
                    }
                }
                else -> DriveHttpResponse(200, """{"files":[{"id":"f-1","name":"FlashLang"}]}""")
            }
        }
        val repo = GoogleDriveBackupRepository(GoogleDriveRestClient(transport), store, fixedClock)
        val service = BackupService(InMemoryBackupDataStore(), clock = fixedClock)
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val vm = BackupViewModel(service, repo, auth, fixedClock, ZoneOffset.UTC, scope)

            // Sem arquivo remoto
            vm.requestRestoreFromGoogleDrive()
            assertEquals("Nenhum backup encontrado na pasta Meu Drive / FlashLang.", vm.state.value.errorMessage)
            assertNull(vm.state.value.driveRestoreConfirmation)

            // Com arquivo remoto -> confirma -> baixa -> prepara prévia
            remoteExists = true
            vm.dismissMessages()
            vm.requestRestoreFromGoogleDrive()
            val confirmation = vm.state.value.driveRestoreConfirmation
            assertNotNull(confirmation)
            assertEquals("b-9", confirmation?.fileId)
            assertEquals("hoje, 16:30", confirmation?.modifiedTimeLabel)

            vm.confirmRestoreFromGoogleDrive()
            assertNull(vm.state.value.driveRestoreConfirmation)
            assertNotNull(vm.state.value.restorePreview)
            assertEquals("Google Drive · hoje, 16:30", vm.state.value.restoreSourceLabel)
            assertEquals(1, vm.state.value.restorePreview?.cardCount)

            vm.dismissRestorePreview()
            assertNull(vm.state.value.restorePreview)
            assertNull(vm.state.value.restoreSourceLabel)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun prepareRestore_setsLocalSourceLabelAndClearsOnDismiss() = runBlocking {
        val service = BackupService(InMemoryBackupDataStore(), clock = fixedClock)
        val localJson = service
            .createExport(com.cristiano.flashlang.data.backup.BackupScope.ALL, includeProgress = true)
            .json
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val vm = BackupViewModel(service, clock = fixedClock, zoneId = ZoneOffset.UTC, coroutineScope = scope)
            vm.prepareRestore(localJson)

            assertNotNull(vm.state.value.restorePreview)
            assertEquals("Arquivo JSON local", vm.state.value.restoreSourceLabel)

            vm.dismissRestorePreview()
            assertNull(vm.state.value.restorePreview)
            assertNull(vm.state.value.restoreSourceLabel)
        } finally {
            scope.cancel()
        }
    }
}
