package com.cristiano.flashlang.ui.backup

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristiano.flashlang.data.backup.BackupCounts
import com.cristiano.flashlang.data.backup.BackupExport
import com.cristiano.flashlang.data.backup.BackupRestorePreview
import com.cristiano.flashlang.data.backup.BackupScope
import com.cristiano.flashlang.data.backup.RestoreConflictChoice
import com.cristiano.flashlang.data.exporter.createJsonShareChooser
import com.cristiano.flashlang.data.exporter.writeShareableExport
import com.cristiano.flashlang.ui.components.LocalOnyxSnackbarHostState
import com.cristiano.flashlang.ui.components.OnyxConfirmDialog
import com.cristiano.flashlang.ui.components.OnyxDialog
import com.cristiano.flashlang.ui.components.OnyxDialogActionRow
import com.cristiano.flashlang.ui.components.OnyxDialogBodySection
import com.cristiano.flashlang.ui.components.OnyxDialogCancelFooterRow
import com.cristiano.flashlang.ui.components.OnyxDialogDivider
import com.cristiano.flashlang.ui.components.OnyxHairlineCard
import com.cristiano.flashlang.ui.components.OnyxHairlinePillButton
import com.cristiano.flashlang.ui.components.OnyxHorizontalDivider
import com.cristiano.flashlang.ui.components.OnyxPrimaryPillButton
import com.cristiano.flashlang.ui.components.OnyxSectionEyebrow
import com.cristiano.flashlang.ui.components.OnyxSnackbarHost
import com.cristiano.flashlang.ui.components.OnyxVerticalDivider
import com.cristiano.flashlang.ui.theme.ArchivoFontFamily
import com.cristiano.flashlang.ui.theme.onyxColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onBack: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    isGlassmorphismEnabled: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val providedSnackbar = LocalOnyxSnackbarHostState.current
    val snackbarHostState = providedSnackbar ?: remember { SnackbarHostState() }
    var includeProgress by rememberSaveable { mutableStateOf(true) }
    var showExportActions by rememberSaveable { mutableStateOf(false) }
    var confirmReplace by rememberSaveable { mutableStateOf(false) }
    var fileJson by remember { mutableStateOf<String?>(null) }
    val onyx = MaterialTheme.onyxColors
    val isLocalPrimary = isLocalExportPrimaryCta(state.googleDriveState)

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.onDriveAuthResolutionResult(
            succeeded = result.resultCode == Activity.RESULT_OK,
            data = result.data,
        )
    }

    LaunchedEffect(state.pendingDriveAuthIntent) {
        val pendingIntent = state.pendingDriveAuthIntent ?: return@LaunchedEffect
        viewModel.consumeDriveAuthIntent()
        runCatching {
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            driveAuthLauncher.launch(request)
        }.onFailure {
            viewModel.onDriveAuthResolutionResult(succeeded = false, data = null)
        }
    }

    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = fileJson
        if (uri != null && content != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                            ?: error("Não foi possível abrir o arquivo para escrita.")
                    }
                }.onSuccess { snackbarHostState.showSnackbar("Backup salvo com sucesso.") }
                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Não foi possível salvar o backup.") }
                fileJson = null
                viewModel.dismissExport()
                showExportActions = false
            }
        }
    }
    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val content = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Não foi possível ler o arquivo selecionado.")
                    }
                }
                content.onSuccess(viewModel::prepareRestore)
                    .onFailure { snackbarHostState.showSnackbar(it.message ?: "Não foi possível ler o arquivo.") }
            }
        }
    }

    LaunchedEffect(state.export) {
        if (state.export != null) showExportActions = true
    }
    LaunchedEffect(state.message, state.errorMessage) {
        state.message?.let { snackbarHostState.showSnackbar(it); viewModel.dismissMessages() }
        state.errorMessage?.let { snackbarHostState.showSnackbar(it); viewModel.dismissMessages() }
    }

    Scaffold(
        containerColor = onyx.canvas,
        snackbarHost = { if (providedSnackbar == null) OnyxSnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = if (onBack != null) 8.dp else 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = 10.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = "Backup",
                    style = if (onBack == null) {
                        MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                        )
                    } else {
                        MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        )
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { padding ->
        val listModifier = if (isGlassmorphismEnabled && hazeState != null) {
            Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        } else {
            Modifier.fillMaxSize()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                modifier = listModifier,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Dados armazenados (faixa compacta de linha única)
                item(key = "stored-data") {
                    StoredDataStrip(counts = state.counts)
                }

                // 2. Google Drive (OAuth drive.file + REST API v3)
                item(key = "google-drive") {
                    GoogleDriveBackupCard(
                        driveState = state.googleDriveState,
                        onConnect = viewModel::connectGoogleDrive,
                        onDisconnect = viewModel::disconnectGoogleDrive,
                        onBackupNow = { viewModel.backupToGoogleDrive(includeProgress) },
                        onRestoreFromDrive = viewModel::requestRestoreFromGoogleDrive,
                    )
                }

                // 3. Backup local (JSON)
                item(key = "local-backup") {
                    LocalBackupCard(
                        includeProgress = includeProgress,
                        onToggleIncludeProgress = { includeProgress = it },
                        isPrimaryCta = isLocalPrimary,
                        enabled = !state.isLoading && !state.isRestoring,
                        restoreEnabled = !state.isRestoring,
                        onExportAll = { viewModel.export(BackupScope.ALL, includeProgress) },
                        onExportDecks = { viewModel.export(BackupScope.DECKS, includeProgress) },
                        onExportPrompts = { viewModel.export(BackupScope.PROMPTS, includeProgress = false) },
                        onRestoreFromFile = {
                            openDocument.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                        },
                    )
                }

                if (state.isLoading || state.isRestoring) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (!isGlassmorphismEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    onyx.canvas.copy(alpha = 0.78f),
                                    onyx.canvas,
                                ),
                            ),
                        ),
                )
            }
        }
    }

    // Diálogo de confirmação antes de baixar e restaurar do Google Drive
    state.driveRestoreConfirmation?.let { confirmation ->
        DriveRestoreConfirmDialog(
            folderPath = state.googleDriveState.folderPath,
            modifiedTimeLabel = confirmation.modifiedTimeLabel,
            onConfirm = viewModel::confirmRestoreFromGoogleDrive,
            onDismiss = viewModel::dismissDriveRestoreConfirmation,
        )
    }

    // Modal Customizado "Exportação Pronta"
    state.export?.let { export ->
        if (showExportActions) {
            ExportReadyDialog(
                export = export,
                onSave = {
                    fileJson = export.json
                    createDocument.launch(export.suggestedFileName)
                },
                onShare = {
                    scope.launch {
                        try {
                            val uri = withContext(Dispatchers.IO) {
                                writeShareableExport(context, export.suggestedFileName, export.json)
                            }
                            context.startActivity(createJsonShareChooser(uri, export.suggestedFileName, "Compartilhar backup"))
                            viewModel.dismissExport()
                            showExportActions = false
                        } catch (exception: Exception) {
                            snackbarHostState.showSnackbar(exception.message ?: "Não foi possível compartilhar o backup.")
                        }
                    }
                },
                onDismiss = {
                    showExportActions = false
                    viewModel.dismissExport()
                },
            )
        }
    }

    // Diálogo de Prévia de Restauração
    state.restorePreview?.let { preview ->
        RestoreBackupDialog(
            preview = preview,
            sourceLabel = state.restoreSourceLabel,
            onKeepBoth = { viewModel.restore(RestoreConflictChoice.KEEP_BOTH) },
            onSkip = { viewModel.restore(RestoreConflictChoice.SKIP) },
            onRequestReplace = { confirmReplace = true },
            onRestoreNoConflicts = { viewModel.restore(RestoreConflictChoice.KEEP_BOTH) },
            onDismiss = viewModel::dismissRestorePreview,
        )
    }

    // Diálogo de Confirmação de Substituição
    if (confirmReplace) {
        OnyxConfirmDialog(
            title = "Confirmar substituição",
            message = "Os baralhos e prompts existentes com o mesmo nome serão apagados e substituídos. Os cards dos baralhos substituídos também serão apagados.",
            confirmText = "Substituir existentes",
            isDestructive = true,
            onConfirm = {
                confirmReplace = false
                viewModel.restore(RestoreConflictChoice.REPLACE)
            },
            onDismiss = { confirmReplace = false },
        )
    }
}

@Composable
private fun StoredDataStrip(counts: BackupCounts) {
    val onyx = MaterialTheme.onyxColors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OnyxSectionEyebrow(title = "DADOS ARMAZENADOS")
        OnyxHairlineCard(
            shape = RoundedCornerShape(14.dp),
            containerColor = onyx.canvas,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StoredDataMetricCell(
                    value = counts.deckCount,
                    label = "baralhos",
                    modifier = Modifier.weight(1f),
                )
                OnyxVerticalDivider(color = onyx.hairlineBorder)
                StoredDataMetricCell(
                    value = counts.cardCount,
                    label = "cards",
                    modifier = Modifier.weight(1f),
                )
                OnyxVerticalDivider(color = onyx.hairlineBorder)
                StoredDataMetricCell(
                    value = counts.promptCount,
                    label = "prompts",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoredDataMetricCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = ArchivoFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GoogleDriveBackupCard(
    driveState: GoogleDriveBackupState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreFromDrive: () -> Unit,
) {
    val onyx = MaterialTheme.onyxColors
    val primaryAccent = MaterialTheme.colorScheme.primary
    val isConnected = driveState is GoogleDriveBackupState.Connected

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OnyxSectionEyebrow(title = "GOOGLE DRIVE")
        OnyxHairlineCard(
            shape = RoundedCornerShape(14.dp),
            containerColor = onyx.canvas,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (isConnected) {
                            drawRect(
                                color = primaryAccent,
                                topLeft = Offset.Zero,
                                size = Size(width = 2.5.dp.toPx(), height = size.height),
                            )
                        }
                    }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Cabeçalho da conta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isConnected) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(primaryAccent),
                            )
                        }
                        Icon(
                            imageVector = if (isConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudQueue,
                            contentDescription = null,
                            tint = if (isConnected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = when (driveState) {
                                is GoogleDriveBackupState.Disconnected -> "Conta não conectada"
                                is GoogleDriveBackupState.Connected -> driveState.accountEmail
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (driveState is GoogleDriveBackupState.Connected) {
                        TextButton(
                            onClick = onDisconnect,
                            enabled = !driveState.isSyncing,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "Desconectar",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                OnyxHorizontalDivider(color = onyx.subtleRule)

                // Caminho visível e status em duas linhas limpas (sem '·' órfão)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = driveState.folderPath,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (driveState is GoogleDriveBackupState.Connected) {
                        Text(
                            text = if (driveState.isSyncing && !driveState.syncStatusLabel.isNullOrBlank()) {
                                driveState.syncStatusLabel
                            } else {
                                val label = driveState.lastBackupLabel ?: "Nenhum backup ainda"
                                "Último backup: $label"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Ações do Google Drive (sem IntrinsicSize.Min + FlowRow weight)
                when (driveState) {
                    is GoogleDriveBackupState.Disconnected -> {
                        OnyxHairlinePillButton(
                            text = if (driveState.isConnecting) "Conectando..." else "Conectar Google Drive",
                            onClick = onConnect,
                            enabled = !driveState.isConnecting,
                            icon = Icons.Outlined.CloudUpload,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is GoogleDriveBackupState.Connected -> {
                        val isUploading = driveState.isSyncing &&
                            driveState.syncStatusLabel?.contains("Enviando", ignoreCase = true) == true
                        if (driveState.isSyncing && !isUploading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = primaryAccent,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = driveState.syncStatusLabel ?: "Sincronizando...",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        val fontScale = LocalDensity.current.fontScale
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val useSideBySide = maxWidth >= 340.dp && fontScale <= 1.05f
                            if (useSideBySide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OnyxPrimaryPillButton(
                                        text = "Fazer backup agora",
                                        onClick = onBackupNow,
                                        enabled = !driveState.isSyncing,
                                        loading = isUploading,
                                        icon = Icons.Outlined.CloudUpload,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OnyxHairlinePillButton(
                                        text = "Restaurar do Drive",
                                        onClick = onRestoreFromDrive,
                                        enabled = !driveState.isSyncing,
                                        icon = Icons.Outlined.CloudDownload,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OnyxPrimaryPillButton(
                                        text = "Fazer backup agora",
                                        onClick = onBackupNow,
                                        enabled = !driveState.isSyncing,
                                        loading = isUploading,
                                        icon = Icons.Outlined.CloudUpload,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OnyxHairlinePillButton(
                                        text = "Restaurar do Drive",
                                        onClick = onRestoreFromDrive,
                                        enabled = !driveState.isSyncing,
                                        icon = Icons.Outlined.CloudDownload,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalBackupCard(
    includeProgress: Boolean,
    onToggleIncludeProgress: (Boolean) -> Unit,
    isPrimaryCta: Boolean,
    enabled: Boolean,
    restoreEnabled: Boolean,
    onExportAll: () -> Unit,
    onExportDecks: () -> Unit,
    onExportPrompts: () -> Unit,
    onRestoreFromFile: () -> Unit,
) {
    val onyx = MaterialTheme.onyxColors

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OnyxSectionEyebrow(title = "BACKUP LOCAL")
        OnyxHairlineCard(
            shape = RoundedCornerShape(14.dp),
            containerColor = onyx.canvas,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Linha do Switch SRS (sem quadrado cinza no ícone)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleIncludeProgress(!includeProgress) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HistoryEdu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Incluir progresso de estudo",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Salva os intervalos de revisão do algoritmo SRS",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = includeProgress,
                        onCheckedChange = onToggleIncludeProgress,
                    )
                }

                OnyxHorizontalDivider(color = onyx.subtleRule)

                // Ações locais (regra de CTA único #FF7A00)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isPrimaryCta) {
                        OnyxPrimaryPillButton(
                            text = "Exportar tudo (JSON)",
                            onClick = onExportAll,
                            enabled = enabled,
                            icon = Icons.Outlined.FileUpload,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OnyxHairlinePillButton(
                            text = "Exportar tudo (JSON)",
                            onClick = onExportAll,
                            enabled = enabled,
                            icon = Icons.Outlined.FileUpload,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        maxItemsInEachRow = 2,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OnyxHairlinePillButton(
                            text = "Só baralhos",
                            onClick = onExportDecks,
                            enabled = enabled,
                            icon = Icons.Outlined.Style,
                            modifier = Modifier.weight(1f),
                        )
                        OnyxHairlinePillButton(
                            text = "Só prompts",
                            onClick = onExportPrompts,
                            enabled = enabled,
                            icon = Icons.Outlined.AutoAwesome,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OnyxHairlinePillButton(
                        text = "Restaurar de arquivo JSON",
                        onClick = onRestoreFromFile,
                        enabled = restoreEnabled,
                        icon = Icons.Outlined.FileDownload,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun RestoreBackupDialog(
    preview: BackupRestorePreview,
    sourceLabel: String?,
    onKeepBoth: () -> Unit,
    onSkip: () -> Unit,
    onRequestReplace: () -> Unit,
    onRestoreNoConflicts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val deckLabel = if (preview.decks.size == 1) "baralho" else "baralhos"
    val cardLabel = if (preview.cardCount == 1) "card" else "cards"
    val promptLabel = if (preview.prompts.size == 1) "prompt" else "prompts"

    OnyxDialog(
        title = "Restaurar backup?",
        subtitle = sourceLabel,
        onDismissRequest = onDismiss,
    ) {
        // Faixa tabular edge-to-edge sem caixas internas (D2)
        OnyxDialogDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RestoreSummaryMetricCell(
                value = preview.decks.size,
                label = deckLabel,
                modifier = Modifier.weight(1f),
            )
            RestoreSummaryMetricCell(
                value = preview.cardCount,
                label = cardLabel,
                modifier = Modifier.weight(1f),
            )
            RestoreSummaryMetricCell(
                value = preview.prompts.size,
                label = promptLabel,
                modifier = Modifier.weight(1f),
            )
        }

        if (preview.conflictCount > 0) {
            val conflictText = if (preview.conflictCount == 1) {
                "1 conflito com item existente"
            } else {
                "${preview.conflictCount} conflitos com itens existentes"
            }
            OnyxDialogDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Text(
                    text = conflictText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            OnyxDialogActionRow(
                title = "Manter os dois",
                subtitle = "Renomeia os itens do backup com sufixo",
                titleColor = MaterialTheme.colorScheme.primary,
                onClick = onKeepBoth,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            OnyxDialogActionRow(
                title = "Pular conflitos",
                subtitle = "Mantém seus itens atuais e importa só os novos",
                titleColor = MaterialTheme.colorScheme.onSurface,
                onClick = onSkip,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            OnyxDialogActionRow(
                title = "Substituir existentes",
                subtitle = "Sobrescreve os itens atuais pelos do backup",
                titleColor = MaterialTheme.colorScheme.error,
                onClick = onRequestReplace,
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
        } else {
            OnyxDialogDivider()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                OnyxPrimaryPillButton(
                    text = "Restaurar agora",
                    onClick = onRestoreNoConflicts,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        OnyxDialogCancelFooterRow(onClick = onDismiss)
    }
}

@Composable
private fun RestoreSummaryMetricCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = ArchivoFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 23.sp,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DriveRestoreConfirmDialog(
    folderPath: String,
    modifiedTimeLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val message = buildAnnotatedString {
        append("Será baixado o arquivo ")
        withStyle(SpanStyle(color = primaryColor)) {
            append("flashlang-backup.json")
        }
        append(" da pasta $folderPath. Última modificação: $modifiedTimeLabel.")
    }
    OnyxConfirmDialog(
        title = "Restaurar do Google Drive?",
        subtitle = "$folderPath · $modifiedTimeLabel",
        message = message,
        confirmText = "Baixar e visualizar",
        confirmIcon = Icons.Outlined.CloudDownload,
        isDestructive = false,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun ExportReadyDialog(
    export: BackupExport,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    OnyxDialog(
        title = "Exportação pronta",
        onDismissRequest = onDismiss,
    ) {
        OnyxDialogBodySection(
            text = buildAnnotatedString {
                append("Escolha como salvar o arquivo ")
                withStyle(SpanStyle(color = primaryColor)) {
                    append(export.suggestedFileName)
                }
                append(".")
            },
        )
        OnyxDialogDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OnyxPrimaryPillButton(
                text = "Salvar em arquivo",
                onClick = onSave,
                icon = Icons.Outlined.FileDownload,
                modifier = Modifier.fillMaxWidth(),
            )
            OnyxHairlinePillButton(
                text = "Compartilhar",
                onClick = onShare,
                icon = Icons.Outlined.Share,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OnyxDialogCancelFooterRow(onClick = onDismiss)
    }
}
