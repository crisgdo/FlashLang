package com.cristiano.flashlang.ui.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cristiano.flashlang.data.backup.BackupService
import com.cristiano.flashlang.data.backup.RoomBackupDataStore
import com.cristiano.flashlang.data.backup.drive.GoogleDriveBackupRepository
import com.cristiano.flashlang.data.backup.drive.GoogleDriveRestClient
import com.cristiano.flashlang.data.backup.drive.OkHttpDriveHttpTransport
import com.cristiano.flashlang.data.backup.drive.PlayServicesGoogleDriveAuthClient
import com.cristiano.flashlang.data.backup.drive.SharedPreferencesGoogleDriveMetadataStore
import com.cristiano.flashlang.data.exporter.DeckExporter
import com.cristiano.flashlang.data.exporter.createJsonShareChooser
import com.cristiano.flashlang.data.exporter.writeShareableExport
import com.cristiano.flashlang.data.local.AppDatabase
import com.cristiano.flashlang.data.model.UserPrompt
import com.cristiano.flashlang.data.preferences.AppSettingsPreferences
import com.cristiano.flashlang.data.prompts.PromptTemplates
import com.cristiano.flashlang.data.prompts.toPromptTemplate
import com.cristiano.flashlang.data.repository.DeckRepository
import com.cristiano.flashlang.data.repository.UserPromptRepository
import com.cristiano.flashlang.data.stats.StudyStatsTracker
import com.cristiano.flashlang.data.update.ApkUpdateManager
import com.cristiano.flashlang.data.update.GitHubUpdateClient
import com.cristiano.flashlang.data.update.SharedPreferencesUpdatePreferencesStore
import com.cristiano.flashlang.data.update.UpdatePreferences
import com.cristiano.flashlang.data.update.UpdateWorkScheduler
import com.cristiano.flashlang.ui.backup.BackupScreen
import com.cristiano.flashlang.ui.backup.BackupViewModel
import com.cristiano.flashlang.ui.components.FloatingBottomDock
import com.cristiano.flashlang.ui.components.FloatingBottomDockHorizontalMargin
import com.cristiano.flashlang.ui.components.FloatingBottomDockSnackbarBottomPadding
import com.cristiano.flashlang.ui.components.FloatingBottomDockVerticalMargin
import com.cristiano.flashlang.ui.components.LocalOnyxSnackbarHostState
import com.cristiano.flashlang.ui.components.OnyxSnackbarHost
import com.cristiano.flashlang.ui.home.HomeScreen
import com.cristiano.flashlang.ui.home.HomeViewModel
import com.cristiano.flashlang.ui.importdeck.ImportScreen
import com.cristiano.flashlang.ui.importdeck.ImportViewModel
import com.cristiano.flashlang.ui.manage.CardEditorScreen
import com.cristiano.flashlang.ui.manage.CardEditorViewModel
import com.cristiano.flashlang.ui.manage.ManageCardsScreen
import com.cristiano.flashlang.ui.manage.ManageCardsViewModel
import com.cristiano.flashlang.ui.prompts.PromptDetailScreen
import com.cristiano.flashlang.ui.prompts.PromptsScreen
import com.cristiano.flashlang.ui.prompts.UserPromptEditorScreen
import com.cristiano.flashlang.ui.prompts.UserPromptsViewModel
import com.cristiano.flashlang.ui.stats.StatsScreen
import com.cristiano.flashlang.ui.stats.StatsViewModel
import com.cristiano.flashlang.ui.study.StudyScreen
import com.cristiano.flashlang.ui.study.StudyViewModel
import com.cristiano.flashlang.ui.update.AppUpdateViewModel
import com.cristiano.flashlang.ui.update.UpdateAvailableDialog
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object Routes {
    const val HOME = "home"
    const val STATS = "stats"
    const val BACKUP = "backup"
    const val IMPORT = "import"
    const val PROMPTS = "prompts"
    const val PROMPT_DETAIL = "prompt/{promptId}"
    const val USER_PROMPT_DETAIL = "myPrompt/detail/{promptId}"
    const val NEW_USER_PROMPT = "myPrompt/new"
    const val EDIT_USER_PROMPT = "myPrompt/edit/{promptId}"
    const val STUDY = "study/{deckId}"
    const val MANAGE = "manage/{deckId}"
    const val EDIT_CARD = "editCard/{deckId}/{cardId}"
}

@Composable
fun FlashLangNavHost(
    repository: DeckRepository,
    userPromptRepository: UserPromptRepository,
    database: AppDatabase,
    appSettingsPreferences: AppSettingsPreferences? = null,
    updatePreferences: UpdatePreferences? = null,
    gitHubUpdateClient: GitHubUpdateClient? = null,
    apkUpdateManager: ApkUpdateManager? = null,
    openUpdateDialogFromNotification: Boolean = false,
    onConsumeOpenUpdateDialog: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isDockVisible = currentRoute in setOf(Routes.HOME, Routes.PROMPTS, Routes.BACKUP)

    val context = LocalContext.current
    val settingsPrefs = remember(appSettingsPreferences, context) {
        appSettingsPreferences ?: AppSettingsPreferences(context)
    }
    val resolvedUpdatePrefs = remember(updatePreferences, context) {
        updatePreferences ?: UpdatePreferences(SharedPreferencesUpdatePreferencesStore(context))
    }
    val resolvedUpdateClient = remember(gitHubUpdateClient, resolvedUpdatePrefs) {
        gitHubUpdateClient ?: GitHubUpdateClient(resolvedUpdatePrefs)
    }
    val resolvedApkManager = remember(apkUpdateManager, context, resolvedUpdatePrefs) {
        apkUpdateManager ?: ApkUpdateManager(context, resolvedUpdatePrefs)
    }
    val appUpdateViewModel: AppUpdateViewModel = viewModel(
        factory = AppUpdateViewModel.Factory(
            preferences = resolvedUpdatePrefs,
            updateClient = resolvedUpdateClient,
            apkUpdateManager = resolvedApkManager,
            onSyncWorker = { enabled -> UpdateWorkScheduler.sync(context, enabled) },
            onInstallApk = { apkFile ->
                runCatching {
                    context.startActivity(resolvedApkManager.createInstallApkIntent(apkFile))
                }.onFailure {
                    Toast.makeText(context, "Não foi possível abrir o instalador do Android.", Toast.LENGTH_LONG).show()
                }
            },
            onOpenUnknownSourcesSettings = {
                runCatching {
                    context.startActivity(resolvedApkManager.createUnknownSourcesSettingsIntent())
                }.onFailure {
                    Toast.makeText(context, "Não foi possível abrir as configurações de instalação.", Toast.LENGTH_LONG).show()
                }
            },
            onOpenBrowserUrl = { url ->
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }.onFailure {
                    Toast.makeText(context, "Não foi possível abrir o link no navegador.", Toast.LENGTH_LONG).show()
                }
            },
        ),
    )
    val updateState by appUpdateViewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, appUpdateViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appUpdateViewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openUpdateDialogFromNotification) {
        appUpdateViewModel.onAppForeground(openedFromNotification = openUpdateDialogFromNotification)
        if (openUpdateDialogFromNotification) {
            onConsumeOpenUpdateDialog()
        }
    }

    val isGlassmorphismEnabled by settingsPrefs.isGlassmorphismEnabled.collectAsStateWithLifecycle()
    val hazeState = remember { HazeState() }
    val appSnackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    CompositionLocalProvider(LocalOnyxSnackbarHostState provides appSnackbarHostState) {
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Routes.HOME) {
                val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repository))
                HomeScreen(
                    homeViewModel,
                    onImportClick = { navController.navigate(Routes.IMPORT) },
                    onPromptsClick = { navController.navigate(Routes.PROMPTS) },
                    onBackupClick = { navController.navigate(Routes.BACKUP) },
                    onDeckClick = { deckId -> navController.navigate("study/$deckId") },
                    onManageClick = { deckId -> navController.navigate("manage/$deckId") },
                    onExportClick = { deckId ->
                        coroutineScope.launch {
                            try {
                                val deck = repository.getDecks().first { it.id == deckId }
                                val json = DeckExporter.toJson(deck, repository.getCards(deckId))
                                val safeName = deck.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "baralho" }
                                val fileName = "$safeName-${deck.id}.json"
                                val uri = withContext(Dispatchers.IO) {
                                    writeShareableExport(context, fileName, json)
                                }
                                context.startActivity(createJsonShareChooser(uri, fileName, "Compartilhar baralho"))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Não foi possível exportar o baralho.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onStatsClick = { navController.navigate(Routes.STATS) },
                    hazeState = hazeState,
                    isGlassmorphismEnabled = isGlassmorphismEnabled,
                    onToggleGlassmorphism = { enabled ->
                        coroutineScope.launch {
                            settingsPrefs.setGlassmorphismEnabled(enabled)
                        }
                    },
                    updateState = updateState,
                    onToggleAutoUpdateCheck = appUpdateViewModel::setAutoCheckEnabled,
                    onCheckForUpdates = { appUpdateViewModel.checkManually() },
                    onClearUpdateFeedback = appUpdateViewModel::clearManualFeedback,
                )
            }
            composable(Routes.STATS) {
                val context = LocalContext.current
                val statsTracker = remember(context) { StudyStatsTracker(context) }
                val statsViewModel: StatsViewModel = viewModel(
                    factory = StatsViewModel.Factory(repository, statsTracker),
                )
                StatsScreen(
                    viewModel = statsViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.BACKUP) {
                val backupService = remember(database) { BackupService(RoomBackupDataStore(database)) }
                val driveAuthClient = remember(context) { PlayServicesGoogleDriveAuthClient(context) }
                val driveRepository = remember(context) {
                    val metadataStore = SharedPreferencesGoogleDriveMetadataStore(context)
                    val restClient = GoogleDriveRestClient(OkHttpDriveHttpTransport())
                    GoogleDriveBackupRepository(restClient, metadataStore)
                }
                val backupViewModel: BackupViewModel = viewModel(
                    factory = BackupViewModel.Factory(
                        service = backupService,
                        driveRepository = driveRepository,
                        driveAuthClient = driveAuthClient,
                    ),
                )
                BackupScreen(
                    viewModel = backupViewModel,
                    onBack = null,
                    hazeState = hazeState,
                    isGlassmorphismEnabled = isGlassmorphismEnabled,
                )
            }
            composable(Routes.IMPORT) {
                val importViewModel: ImportViewModel = viewModel(factory = ImportViewModel.Factory(repository))
                ImportScreen(
                    viewModel = importViewModel,
                    onImportSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                    onMorePrompts = { navController.navigate(Routes.PROMPTS) },
                )
            }
            composable(Routes.PROMPTS) {
                val promptsViewModel: UserPromptsViewModel = viewModel(
                    factory = UserPromptsViewModel.Factory(userPromptRepository),
                )
                PromptsScreen(
                    viewModel = promptsViewModel,
                    onBack = null,
                    onSelectPrompt = { promptId -> navController.navigate("prompt/$promptId") },
                    onOpenUserPrompt = { promptId -> navController.navigate("myPrompt/detail/$promptId") },
                    onCreateUserPrompt = { navController.navigate(Routes.NEW_USER_PROMPT) },
                    onEditUserPrompt = { promptId -> navController.navigate("myPrompt/edit/$promptId") },
                    hazeState = hazeState,
                    isGlassmorphismEnabled = isGlassmorphismEnabled,
                )
            }
        composable(
            route = Routes.PROMPT_DETAIL,
            arguments = listOf(navArgument("promptId") { type = NavType.StringType }),
        ) { entry ->
            val promptId = requireNotNull(entry.arguments).getString("promptId")
            val template = PromptTemplates.all.firstOrNull { it.id == promptId }
            if (template != null) {
                PromptDetailScreen(
                    template = template,
                    onBack = { navController.popBackStack() },
                    onImport = { navController.navigate(Routes.IMPORT) },
                )
            }
        }
        composable(
            route = Routes.USER_PROMPT_DETAIL,
            arguments = listOf(navArgument("promptId") { type = NavType.LongType }),
        ) { entry ->
            val promptId = requireNotNull(entry.arguments).getLong("promptId")
            val prompts by userPromptRepository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
            val prompt = prompts.firstOrNull { it.id == promptId }
            if (prompt != null) {
                PromptDetailScreen(
                    template = prompt.toPromptTemplate(),
                    onBack = { navController.popBackStack() },
                    onImport = { navController.navigate(Routes.IMPORT) },
                )
            }
        }
        composable(Routes.NEW_USER_PROMPT) {
            UserPromptEditorScreen(
                prompt = null,
                onBack = { navController.popBackStack() },
                onSave = { title, description, body, generatesDeck ->
                    val id = userPromptRepository.create(title, description, body, generatesDeck)
                    navController.navigate("myPrompt/detail/$id") {
                        popUpTo(Routes.NEW_USER_PROMPT) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Routes.EDIT_USER_PROMPT,
            arguments = listOf(navArgument("promptId") { type = NavType.LongType }),
        ) { entry ->
            val promptId = requireNotNull(entry.arguments).getLong("promptId")
            var prompt by remember(promptId) { mutableStateOf<UserPrompt?>(null) }
            var loaded by remember(promptId) { mutableStateOf(false) }
            LaunchedEffect(promptId) {
                prompt = userPromptRepository.getById(promptId)
                loaded = true
            }
            if (loaded && prompt != null) {
                UserPromptEditorScreen(
                    prompt = prompt,
                    onBack = { navController.popBackStack() },
                    onSave = { title, description, body, generatesDeck ->
                        userPromptRepository.update(promptId, title, description, body, generatesDeck)
                        navController.popBackStack()
                    },
                )
            }
        }
        composable(
            route = Routes.STUDY,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType }),
        ) { entry ->
            val context = LocalContext.current
            val statsTracker = remember(context) { StudyStatsTracker(context) }
            val deckId = requireNotNull(entry.arguments).getLong("deckId")
            val studyViewModel: StudyViewModel = viewModel(
                factory = StudyViewModel.Factory(repository, deckId, statsTracker),
            )
            val updatedCardId by entry.savedStateHandle.getStateFlow<Long?>("updatedCardId", null).collectAsStateWithLifecycle()
            LaunchedEffect(updatedCardId) {
                updatedCardId?.let {
                    studyViewModel.refreshCard(it)
                    entry.savedStateHandle["updatedCardId"] = null
                }
            }
            StudyScreen(
                studyViewModel,
                onBack = { navController.popBackStack() },
                onEditCard = { cardId -> navController.navigate("editCard/$deckId/$cardId") },
                onManageDeck = { navController.navigate("manage/$deckId") },
            )
        }
        composable(
            route = Routes.MANAGE,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType }),
        ) { entry ->
            val deckId = requireNotNull(entry.arguments).getLong("deckId")
            val manageViewModel: ManageCardsViewModel = viewModel(factory = ManageCardsViewModel.Factory(repository, deckId))
            ManageCardsScreen(
                viewModel = manageViewModel,
                onBack = { navController.popBackStack() },
                onStudy = { navController.navigate("study/$deckId") },
                onAddCard = { navController.navigate("editCard/$deckId/-1") },
                onEditCard = { cardId -> navController.navigate("editCard/$deckId/$cardId") },
            )
        }
        composable(
            route = Routes.EDIT_CARD,
            arguments = listOf(
                navArgument("deckId") { type = NavType.LongType },
                navArgument("cardId") { type = NavType.LongType },
            ),
        ) { entry ->
            val deckId = requireNotNull(entry.arguments).getLong("deckId")
            val cardId = requireNotNull(entry.arguments).getLong("cardId").takeIf { it >= 0 }
            val editorViewModel: CardEditorViewModel = viewModel(factory = CardEditorViewModel.Factory(repository, deckId, cardId))
            CardEditorScreen(
                viewModel = editorViewModel,
                isEditing = cardId != null,
                onBack = { navController.popBackStack() },
                onSaved = {
                    if (cardId != null) navController.previousBackStackEntry?.savedStateHandle?.set("updatedCardId", cardId)
                    navController.popBackStack()
                },
            )
        }
        }

        AnimatedVisibility(
            visible = isDockVisible,
            enter = fadeIn(animationSpec = tween(200)) + slideInVertically(animationSpec = tween(250)) { it },
            exit = fadeOut(animationSpec = tween(150)) + slideOutVertically(animationSpec = tween(200)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = FloatingBottomDockHorizontalMargin, vertical = FloatingBottomDockVerticalMargin),
        ) {
            FloatingBottomDock(
                currentRoute = currentRoute ?: Routes.HOME,
                onNavigateToTab = { route ->
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                hazeState = hazeState,
                glassmorphismEnabled = isGlassmorphismEnabled,
            )
        }

        OnyxSnackbarHost(
            hostState = appSnackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f)
                .navigationBarsPadding()
                .then(
                    if (isDockVisible) {
                        Modifier.padding(bottom = FloatingBottomDockSnackbarBottomPadding)
                    } else {
                        Modifier
                            .imePadding()
                            .padding(bottom = 8.dp)
                    },
                ),
        )

        updateState.dialogState?.let { dialogState ->
            UpdateAvailableDialog(
                state = dialogState,
                onStartDownload = appUpdateViewModel::startDownloadOrInstall,
                onCancelDownload = appUpdateViewModel::cancelDownload,
                onOpenPermissions = appUpdateViewModel::openUnknownSourcesSettings,
                onInstallNow = appUpdateViewModel::installDownloadedApk,
                onOpenInGitHub = appUpdateViewModel::openReleaseInBrowser,
                onIgnoreVersion = appUpdateViewModel::ignoreCurrentUpdate,
                onDismiss = appUpdateViewModel::dismissDialog,
            )
        }
    }
    }
}
