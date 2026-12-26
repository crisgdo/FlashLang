package com.cristiano.flashlang.ui.study

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import com.cristiano.flashlang.data.model.Card as FlashCard
import com.cristiano.flashlang.data.importer.ClozeText
import com.cristiano.flashlang.data.scheduler.ReviewRating
import com.cristiano.flashlang.ui.components.LocalOnyxSnackbarHostState
import com.cristiano.flashlang.ui.components.OnyxBottomSheet
import com.cristiano.flashlang.ui.components.OnyxDialogActionRow
import com.cristiano.flashlang.ui.components.OnyxDialogDivider
import com.cristiano.flashlang.ui.components.OnyxHairlineCard
import com.cristiano.flashlang.ui.components.OnyxHairlinePillButton
import com.cristiano.flashlang.ui.components.OnyxHorizontalDivider
import com.cristiano.flashlang.ui.components.OnyxRadioIndicator
import com.cristiano.flashlang.ui.components.OnyxSectionEyebrow
import com.cristiano.flashlang.ui.components.OnyxSnackbarHost
import com.cristiano.flashlang.ui.theme.extendedColors
import com.cristiano.flashlang.ui.theme.onyxColors
import com.cristiano.flashlang.ui.theme.spacing
import com.cristiano.flashlang.BuildConfig
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyScreen(
    viewModel: StudyViewModel,
    onBack: () -> Unit,
    onEditCard: (Long) -> Unit,
    onManageDeck: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentCard = state.cards.getOrNull(if (state.isAllCardsMode) state.currentIndex else 0)
    var showCardMenu by rememberSaveable { mutableStateOf(false) }
    var showVoiceDialog by rememberSaveable { mutableStateOf(false) }
    var showStudyModeDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val deckPreferences = remember(context) {
        val sharedPreferences = context.getSharedPreferences("flashlang_study_preferences", Context.MODE_PRIVATE)
        DeckStudyPreferences(
            object : StudyPreferenceStore {
                override fun getString(key: String): String? = sharedPreferences.getString(key, null)
                override fun putString(key: String, value: String) { sharedPreferences.edit().putString(key, value).apply() }
            },
        )
    }
    var studyMode by remember(state.deckId) { mutableStateOf(deckPreferences.getMode(state.deckId)) }
    val isInvertedMode = studyMode == StudyMode.INVERTED
    var wordRevealed by rememberSaveable(state.deckId, currentCard?.id) { mutableStateOf(false) }
    val providedSnackbar = LocalOnyxSnackbarHostState.current
    val snackbarHostState = providedSnackbar ?: remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var speechEngineState by remember { mutableStateOf(SpeechEngineState()) }
    val speechController = remember(context) {
        SpeechEngineController(
            context.applicationContext,
            onStateChanged = { speechEngineState = it },
            onNetworkVoiceFailure = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("A voz online falhou por falta de conexão. Uma voz offline foi selecionada.")
                }
            },
        )
    }
    DisposableEffect(speechController, state.language) {
        speechController.initialize(state.language)
        onDispose {
            speechController.shutdown()
        }
    }

    DisposableEffect(state.deckId, currentCard?.id, state.currentIndex, speechController) {
        onDispose { speechController.stop() }
    }

    val autoPlayTriggerKey = currentCard?.let { card ->
        "${state.deckId}|${card.id}|${state.currentIndex}|${state.isFlipped}|$studyMode"
    }
    var lastAutoPlayedKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(
        autoPlayTriggerKey,
        speechEngineState.autoPlayAudio,
        speechEngineState.isReady,
        showVoiceDialog,
    ) {
        if (showVoiceDialog) return@LaunchedEffect
        if (!speechEngineState.isReady || !speechEngineState.autoPlayAudio) return@LaunchedEffect
        val key = autoPlayTriggerKey ?: return@LaunchedEffect
        if (lastAutoPlayedKey == key) return@LaunchedEffect
        val card = currentCard ?: return@LaunchedEffect
        val textToSpeak = resolveAutoPlayText(
            autoPlayAudio = speechEngineState.autoPlayAudio,
            studyMode = studyMode,
            cardFormat = card.format,
            isFlipped = state.isFlipped,
            term = card.term,
            example = card.example,
        ) ?: return@LaunchedEffect
        lastAutoPlayedKey = key
        speechController.speak(textToSpeak)
    }

    fun speak(text: String, rate: Float? = null) {
        if (!speechEngineState.isReady) {
            if (speechEngineState.initializationFailed) {
                coroutineScope.launch { snackbarHostState.showSnackbar(VOICE_UNAVAILABLE_MESSAGE) }
            }
            return
        }
        speechController.speak(text, rate)
    }

    LaunchedEffect(speechEngineState.engine, state.language) {
        val textToSpeech = speechEngineState.engine
        if (speechEngineState.isReady && textToSpeech != null &&
            textToSpeech.isLanguageAvailable(studyLocale(state.language)) < TextToSpeech.LANG_AVAILABLE
        ) {
            snackbarHostState.showSnackbar(VOICE_UNAVAILABLE_MESSAGE)
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { if (providedSnackbar == null) OnyxSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.deckName.ifBlank { "Estudar" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                actions = {
                    if (state.deckId > 0) {
                        IconButton(onClick = { showCardMenu = true }) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = "Mais opções",
                                tint = if (showCardMenu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.cards.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (state.allCards.isEmpty()) {
                    Text("Este baralho ainda não tem cards", textAlign = TextAlign.Center)
                    Button(onClick = onManageDeck, modifier = Modifier.padding(top = 16.dp)) {
                        Text("Gerenciar baralho")
                    }
                } else {
                    Text("Você terminou por hoje!", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Button(onClick = viewModel::studyAllCards, modifier = Modifier.padding(top = 20.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Estudar tudo mesmo assim")
                    }
                }
            }
        } else {
            val card = if (state.isAllCardsMode) state.cards[state.currentIndex] else state.cards.first()
            val currentNumber = if (state.isAllCardsMode) {
                state.currentIndex + 1
            } else {
                (state.sessionTotal - state.cards.size + 1).coerceAtMost(state.sessionTotal)
            }
            val totalNumber = if (state.isAllCardsMode) state.cards.size else state.sessionTotal
            val progressFraction = if (totalNumber > 0) (currentNumber.toFloat() / totalNumber.toFloat()).coerceIn(0f, 1f) else 0f
            val progressPercent = (progressFraction * 100).toInt()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$currentNumber de $totalNumber cartões",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "$progressPercent%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                    )
                }

                StudyCard(
                    card = card,
                    isFlipped = state.isFlipped,
                    pronunciationMode = studyMode == StudyMode.PRONUNCIATION &&
                        isStudyModeAvailable(StudyMode.PRONUNCIATION, card.format),
                    isInvertedMode = isInvertedMode,
                    wordRevealed = wordRevealed,
                    onClick = { if (!state.isSaving) viewModel.flipCard() },
                    onSpeak = { text -> speak(text) },
                    onSpeakSlow = { text -> speak(text, pronunciationSlowRate(speechEngineState.speechRate)) },
                    onRevealWord = { wordRevealed = true },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .heightIn(min = 440.dp)
                        .padding(top = 12.dp),
                )

                if (state.isAllCardsMode) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 2,
                    ) {
                        Button(onClick = viewModel::showPrevious, enabled = state.currentIndex > 0) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Anterior", maxLines = 1, softWrap = false)
                        }
                        Button(onClick = viewModel::showNext, enabled = state.currentIndex < state.cards.lastIndex) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Próximo", maxLines = 1, softWrap = false)
                        }
                    }
                } else if (state.isFlipped) {
                    StudyRatingBar(
                        card = card,
                        enabled = !state.isSaving,
                        onRate = viewModel::rateCurrentCard,
                    )
                } else {
                    Button(
                        onClick = { if (!state.isSaving) viewModel.flipCard() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Mostrar resposta",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            ),
                        )
                    }
                }
            }
        }
    }

    if (showStudyModeDialog) {
        StudyModeBottomSheet(
            currentMode = studyMode,
            currentCardFormat = currentCard?.format,
            onSelectMode = { mode ->
                if (!isStudyModeAvailable(mode, currentCard?.format)) return@StudyModeBottomSheet
                if (mode != studyMode) {
                    speechController.stop()
                    wordRevealed = false
                }
                studyMode = mode
                deckPreferences.setMode(state.deckId, mode)
                showStudyModeDialog = false
            },
            onDismiss = { showStudyModeDialog = false },
        )
    }

    if (showVoiceDialog) {
        VoiceBottomSheet(
            speechState = speechEngineState,
            onSelectVoice = speechController::selectVoice,
            onTestVoice = speechController::testVoice,
            onSpeechRateChange = speechController::setSpeechRate,
            onAutoPlayChange = { enabled ->
                if (enabled) {
                    lastAutoPlayedKey = autoPlayTriggerKey
                } else {
                    speechController.stop()
                }
                speechController.setAutoPlayAudio(enabled)
            },
            onOpenAndroidSettings = {
                context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
            },
            onDismiss = { showVoiceDialog = false },
        )
    }

    if (showCardMenu) {
        val voiceSummary = formatVoiceOptionSummary(
            voices = speechEngineState.voices,
            selectedVoiceName = speechEngineState.selectedVoiceName,
            nameSelector = { it.name },
            localeTagSelector = { it.locale.toLanguageTag() },
        )
        StudyOptionsBottomSheet(
            currentCard = currentCard,
            studyMode = studyMode,
            isShuffleEnabled = state.isShuffleEnabled,
            selectedVoiceLabel = voiceSummary,
            onEditCard = { cardId ->
                showCardMenu = false
                onEditCard(cardId)
            },
            onVoiceClick = {
                showCardMenu = false
                showVoiceDialog = true
            },
            onStudyModeClick = {
                showCardMenu = false
                showStudyModeDialog = true
            },
            onShuffleChange = viewModel::setShuffleEnabled,
            onDismiss = { showCardMenu = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyOptionsBottomSheet(
    currentCard: FlashCard?,
    studyMode: StudyMode,
    isShuffleEnabled: Boolean,
    selectedVoiceLabel: String,
    onEditCard: (Long) -> Unit,
    onVoiceClick: () -> Unit,
    onStudyModeClick: () -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val effectiveMode = if (isStudyModeAvailable(studyMode, currentCard?.format)) {
        studyMode
    } else {
        StudyMode.STANDARD
    }
    val modeSummary = when (effectiveMode) {
        StudyMode.STANDARD -> "Frente → Verso"
        StudyMode.INVERTED -> "Verso → Frente"
        StudyMode.PRONUNCIATION -> "Pronúncia"
    }

    OnyxBottomSheet(
        title = "Opções de estudo",
        onDismissRequest = onDismiss,
    ) {
        if (currentCard != null) {
            OnyxDialogActionRow(
                title = "Editar card",
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailing = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = { onEditCard(currentCard.id) },
            )
        }

        OnyxDialogActionRow(
            title = "Modo de estudo",
            leading = {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = modeSummary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            onClick = onStudyModeClick,
        )

        if (currentCard != null) {
            OnyxDialogActionRow(
                title = "Voz e pronúncia",
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = selectedVoiceLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                onClick = onVoiceClick,
            )
        }

        OnyxDialogDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onShuffleChange(!isShuffleEnabled) }
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Shuffle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "Embaralhar cards",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(
                checked = isShuffleEnabled,
                onCheckedChange = onShuffleChange,
            )
        }

        OnyxDialogDivider()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            OnyxHairlinePillButton(
                text = "Fechar",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private data class StudyModeOption(
    val mode: StudyMode,
    val title: String,
    val description: String,
)

private val studyModeOptions = listOf(
    StudyModeOption(
        mode = StudyMode.STANDARD,
        title = "Frente → Verso (Padrão)",
        description = "Pergunta na frente, resposta no verso",
    ),
    StudyModeOption(
        mode = StudyMode.INVERTED,
        title = "Verso → Frente (Invertido)",
        description = "Resposta na frente para tradução reversa",
    ),
    StudyModeOption(
        mode = StudyMode.PRONUNCIATION,
        title = "Pronúncia",
        description = "Ouça o áudio e pratique a pronúncia",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyModeBottomSheet(
    currentMode: StudyMode,
    currentCardFormat: String?,
    onSelectMode: (StudyMode) -> Unit,
    onDismiss: () -> Unit,
) {
    OnyxBottomSheet(
        title = "Modo de estudo",
        subtitle = "Escolha como os cards serão exibidos nesta sessão.",
        onDismissRequest = onDismiss,
    ) {
        studyModeOptions.forEach { option ->
            val isOptionEnabled = isStudyModeAvailable(option.mode, currentCardFormat)
            val isSelected = isStudyModeOptionSelected(currentMode, option.mode, currentCardFormat)
            val description = if (!isOptionEnabled) {
                "Indisponível para cartões de lacuna"
            } else {
                option.description
            }
            OnyxDialogActionRow(
                title = option.title,
                subtitle = description,
                enabled = isOptionEnabled,
                titleFontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                trailing = { OnyxRadioIndicator(selected = isSelected) },
                onClick = { onSelectMode(option.mode) },
            )
        }

        OnyxDialogDivider()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            OnyxHairlinePillButton(
                text = "Fechar",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceBottomSheet(
    speechState: SpeechEngineState,
    onSelectVoice: (Voice) -> Unit,
    onTestVoice: (Voice) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onAutoPlayChange: (Boolean) -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val onyx = MaterialTheme.onyxColors
    var isVoiceListExpanded by rememberSaveable { mutableStateOf(false) }
    var sliderRate by remember { mutableFloatStateOf(snapSpeechRate(speechState.speechRate)) }
    LaunchedEffect(speechState.speechRate) {
        sliderRate = snapSpeechRate(speechState.speechRate)
    }

    OnyxBottomSheet(
        title = "Voz e pronúncia",
        subtitle = "Selecione a voz de leitura.",
        onDismissRequest = onDismiss,
    ) {
        OnyxDialogDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (speechState.voices.isEmpty()) {
                    OnyxHairlineCard(
                        shape = RoundedCornerShape(14.dp),
                        containerColor = onyx.canvas,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Nenhuma voz disponível para este idioma.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            OnyxHairlinePillButton(
                                text = "Configurações de voz do Android",
                                onClick = onOpenAndroidSettings,
                            )
                        }
                    }
                } else {
                    val pickerDisplay = buildVoicePickerDisplay(
                        canonicalVoices = speechState.voices,
                        selectedVoiceName = speechState.selectedVoiceName,
                        nameSelector = { it.name },
                        isOnlineSelector = { it.isNetworkConnectionRequired },
                    )
                    val showCollapsed = !isVoiceListExpanded && pickerDisplay.hiddenVoicesCount > 0

                    if (showCollapsed) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OnyxSectionEyebrow(title = "VOZES")
                            OnyxHairlineCard(
                                shape = RoundedCornerShape(14.dp),
                                containerColor = onyx.canvas,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                pickerDisplay.collapsedVoices.forEachIndexed { position, entry ->
                                    val voice = entry.voice
                                    VoiceOptionRow(
                                        voice = voice,
                                        canonicalIndex = entry.canonicalIndex,
                                        subtitle = formatCollapsedVoiceSubtitle(
                                            voiceName = voice.name,
                                            quality = voice.quality,
                                            isOnline = voice.isNetworkConnectionRequired,
                                        ),
                                        isSelected = voice.name == speechState.selectedVoiceName,
                                        onSelect = { onSelectVoice(voice) },
                                        onTest = { onTestVoice(voice) },
                                    )
                                    if (position < pickerDisplay.collapsedVoices.lastIndex) {
                                        OnyxHorizontalDivider(color = onyx.subtleRule)
                                    }
                                }
                            }
                        }
                    } else {
                        val voiceSections = buildList {
                            if (pickerDisplay.expandedOfflineVoices.isNotEmpty()) {
                                add("VOZES OFFLINE" to pickerDisplay.expandedOfflineVoices)
                            }
                            if (pickerDisplay.expandedOnlineVoices.isNotEmpty()) {
                                add("VOZES ONLINE" to pickerDisplay.expandedOnlineVoices)
                            }
                        }

                        voiceSections.forEach { (sectionTitle, sectionVoices) ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OnyxSectionEyebrow(
                                    title = sectionTitle,
                                    trailingText = sectionVoices.size.toString(),
                                )
                                OnyxHairlineCard(
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = onyx.canvas,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    sectionVoices.forEachIndexed { positionInSection, entry ->
                                        val voice = entry.voice
                                        VoiceOptionRow(
                                            voice = voice,
                                            canonicalIndex = entry.canonicalIndex,
                                            subtitle = formatVoiceTechnicalSubtitle(
                                                voiceName = voice.name,
                                                quality = voice.quality,
                                            ),
                                            isSelected = voice.name == speechState.selectedVoiceName,
                                            onSelect = { onSelectVoice(voice) },
                                            onTest = { onTestVoice(voice) },
                                        )
                                        if (positionInSection < sectionVoices.lastIndex) {
                                            OnyxHorizontalDivider(color = onyx.subtleRule)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    formatVoiceExpandLabel(
                        hiddenVoicesCount = pickerDisplay.hiddenVoicesCount,
                        isExpanded = isVoiceListExpanded,
                    )?.let { expandLabel ->
                        OnyxHairlinePillButton(
                            text = expandLabel,
                            onClick = { isVoiceListExpanded = !isVoiceListExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            OnyxDialogDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Velocidade da fala",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = formatSpeechRate(sliderRate),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = sliderRate,
                    onValueChange = { sliderRate = snapSpeechRate(it) },
                    onValueChangeFinished = { onSpeechRateChange(sliderRate) },
                    valueRange = SPEECH_RATE_MIN..SPEECH_RATE_MAX,
                    steps = SPEECH_RATE_SLIDER_STEPS,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = onyx.hairlineBorder,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                SpeechRateAnchorLabels(
                    currentRate = sliderRate,
                    onSelectAnchor = { anchor ->
                        val snapped = snapSpeechRate(anchor)
                        sliderRate = snapped
                        onSpeechRateChange(snapped)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OnyxDialogDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAutoPlayChange(!speechState.autoPlayAudio) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Reproduzir áudio automaticamente",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = speechState.autoPlayAudio,
                    onCheckedChange = onAutoPlayChange,
                )
            }
        }

        OnyxDialogDivider()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            OnyxHairlinePillButton(
                text = "Fechar",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun VoiceOptionRow(
    voice: Voice,
    canonicalIndex: Int,
    subtitle: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onTest: () -> Unit,
) {
    val voiceTitle = formatVoiceDisplayTitle(voice.locale.toLanguageTag(), canonicalIndex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .heightIn(min = 58.dp)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OnyxRadioIndicator(selected = isSelected)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = voiceTitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onTest,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = "Testar voz",
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SpeechRateAnchorLabels(
    currentRate: Float,
    onSelectAnchor: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackInsetPx = with(LocalDensity.current) { 10.dp.roundToPx() }
    val labelShape = RoundedCornerShape(8.dp)

    Layout(
        modifier = modifier,
        content = {
            SPEECH_RATE_ANCHORS.forEach { anchor ->
                val isSelected = isSpeechRateAnchor(currentRate, anchor)
                Box(
                    modifier = Modifier
                        .clip(labelShape)
                        .clickable { onSelectAnchor(anchor) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = formatSpeechRate(anchor),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val itemConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(itemConstraints) }
        val layoutWidth = constraints.maxWidth
        val layoutHeight = placeables.maxOfOrNull { it.height } ?: 0
        val usableTrackWidth = (layoutWidth - 2 * trackInsetPx).coerceAtLeast(0)
        val lastIndex = placeables.lastIndex.coerceAtLeast(1)

        layout(layoutWidth, layoutHeight) {
            placeables.forEachIndexed { index, placeable ->
                val x = when (index) {
                    0 -> 0
                    placeables.lastIndex -> (layoutWidth - placeable.width).coerceAtLeast(0)
                    else -> {
                        val fraction = index.toFloat() / lastIndex.toFloat()
                        val centerX = trackInsetPx + (usableTrackWidth * fraction).roundToInt()
                        (centerX - placeable.width / 2).coerceIn(
                            0,
                            (layoutWidth - placeable.width).coerceAtLeast(0),
                        )
                    }
                }
                val y = (layoutHeight - placeable.height) / 2
                placeable.placeRelative(x, y)
            }
        }
    }
}

@Composable
private fun SoundWaveformVisualizer(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val barHeights = listOf(8.dp, 16.dp, 12.dp, 22.dp, 14.dp, 8.dp)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        barHeights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color),
            )
        }
    }
}

private fun highlightTargetTerm(
    sentence: String,
    targetTerm: String,
    highlightColor: Color,
): AnnotatedString {
    val cleanSentence = sentence.trim()
    val cleanTerm = targetTerm.trim()
    if (cleanTerm.isBlank()) return AnnotatedString(cleanSentence)

    val startIndex = cleanSentence.indexOf(cleanTerm, ignoreCase = true)
    if (startIndex < 0) return AnnotatedString(cleanSentence)

    val endIndex = startIndex + cleanTerm.length
    return buildAnnotatedString {
        append(cleanSentence.substring(0, startIndex))
        withStyle(
            SpanStyle(
                color = highlightColor,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
            )
        ) {
            append(cleanSentence.substring(startIndex, endIndex))
        }
        append(cleanSentence.substring(endIndex))
    }
}

@Composable
private fun StudyCardInstructionBadge(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StudyCardNoteBadge(
    note: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (note.startsWith("Dica:", ignoreCase = true)) note else "Dica: $note",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudyCardPronunciationRow(
    term: String,
    ipa: String,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                role = Role.Button,
                onClickLabel = "Ouvir pronúncia de $term",
                onClick = { onSpeak(term) },
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "Ouvir pronúncia de $term"
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Headphones,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Pronúncia",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        ) {
            Text(
                text = ipa,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun StudyCard(
    card: FlashCard,
    isFlipped: Boolean,
    pronunciationMode: Boolean,
    isInvertedMode: Boolean,
    wordRevealed: Boolean,
    onClick: () -> Unit,
    onSpeak: (String) -> Unit,
    onSpeakSlow: (String) -> Unit,
    onRevealWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(if (isFlipped) 180f else 0f, label = "cardFlip")
    val cardShape = RoundedCornerShape(24.dp)
    val showInvertedBasic = shouldRenderInvertedCard(isInvertedMode, card.format)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        // Camada 2 (fundo distante):
        Surface(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 24.dp)
                .offset(y = (-12).dp),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        ) {}

        // Camada 1 (fundo intermediário):
        Surface(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 12.dp)
                .offset(y = (-6).dp),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        ) {}

        // Cartão Principal:
        Card(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationY = rotation },
            shape = cardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                if (card.format == "cloze") {
                    val fullExample = ClozeText.fillFirstGap(card.example, card.term)
                    if (rotation < 90f) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    "Lacuna",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ClozeSentenceText(
                                sentence = card.example,
                                term = card.term,
                                isRevealed = false,
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Text(
                                    card.exampleTranslation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                        StudyCardInstructionBadge(
                            icon = Icons.Outlined.TouchApp,
                            text = "Toque no cartão para revelar a resposta",
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { rotationY = 180f },
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.extendedColors.successContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.extendedColors.onSuccessContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            "Resposta revelada",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.extendedColors.onSuccessContainer,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    onClick = { onSpeak(fullExample) },
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.VolumeUp,
                                        contentDescription = "Ouvir frase completa",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(8.dp).size(20.dp),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ClozeSentenceText(
                                    sentence = card.example,
                                    term = card.term,
                                    isRevealed = true,
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.extendedColors.successContainer.copy(alpha = 0.6f),
                                ) {
                                    Text(
                                        card.termTranslation,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.extendedColors.onSuccessContainer,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.FormatQuote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        "Tradução",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    card.exampleTranslation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            card.note?.takeIf(String::isNotBlank)?.let { note ->
                                StudyCardNoteBadge(
                                    note = note,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }

                            card.ipa?.takeIf(String::isNotBlank)?.let { ipa ->
                                StudyCardPronunciationRow(
                                    term = card.term,
                                    ipa = ipa,
                                    onSpeak = onSpeak,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                } else if (rotation < 90f && pronunciationMode) {
                    // Topo: Badge de Pronúncia
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "Pronúncia",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Centro: Termo revelado, Botão 96x96dp e Pílulas
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        if (wordRevealed) {
                            Text(
                                text = card.term,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }

                        // Botão redondo grande de áudio (96x96dp)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            onClick = { onSpeak(card.term) },
                            modifier = Modifier.size(96.dp),
                            shadowElevation = 4.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = "Ouvir termo",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                        }

                        // Pílulas: Ouvir de novo e Ouvir devagar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Ouvir de novo (.pill)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = { onSpeak(card.term) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Replay,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Ouvir de novo",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            // Ouvir devagar (.pill)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = { onSpeakSlow(card.term) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SlowMotionVideo,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Ouvir devagar",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        // Pílula Mostrar palavra (.pill com contorno sutil)
                        if (!wordRevealed) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                onClick = onRevealWord,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Mostrar palavra",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Base: Dica (.hint com microfone)
                    StudyCardInstructionBadge(
                        icon = Icons.Outlined.Mic,
                        text = "Repita em voz alta e toque no card para conferir",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else if (rotation < 90f) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = if (card.type == "word") "Palavra" else "Expressão",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        if (showInvertedBasic) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            ) {
                                Text(
                                    text = "Invertido",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                onClick = { onSpeak(card.term) },
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = "Ouvir termo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp).size(20.dp),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (showInvertedBasic) {
                            Text(
                                text = card.termTranslation,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 40.sp,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            Text(
                                text = card.term,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 40.sp,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )

                            card.ipa?.takeIf(String::isNotBlank)?.let { ipa ->
                                Text(
                                    text = ipa,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    ),
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                onClick = { onSpeak(card.term) },
                                modifier = Modifier.padding(top = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SoundWaveformVisualizer(color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "Ouvir pronúncia",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    StudyCardInstructionBadge(
                        icon = Icons.Outlined.TouchApp,
                        text = "Toque no cartão para revelar a resposta",
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationY = 180f },
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.extendedColors.successContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.extendedColors.onSuccessContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        "Resposta revelada",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.extendedColors.onSuccessContainer,
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                onClick = { onSpeak(card.term) },
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = "Ouvir",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp).size(20.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSpeak(card.term) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                card.term,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            if (showInvertedBasic) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    Text(
                                        card.termTranslation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.extendedColors.successContainer.copy(alpha = 0.6f),
                                ) {
                                    Text(
                                        card.termTranslation,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.extendedColors.onSuccessContainer,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )

                        if (card.example.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.FormatQuote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "EXEMPLO CONTEXTUAL",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    letterSpacing = 1.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            onClick = { onSpeak(card.example) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                                contentDescription = "Ouvir frase de exemplo",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(6.dp).size(16.dp),
                                            )
                                        }
                                    }

                                    Text(
                                        text = highlightTargetTerm(
                                            sentence = card.example,
                                            targetTerm = card.term,
                                            highlightColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 22.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )

                                    if (card.exampleTranslation.isNotBlank()) {
                                        Text(
                                            text = card.exampleTranslation,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                lineHeight = 20.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        card.note?.takeIf(String::isNotBlank)?.let { note ->
                            StudyCardNoteBadge(
                                note = note,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        card.ipa?.takeIf(String::isNotBlank)?.let { ipa ->
                            StudyCardPronunciationRow(
                                term = card.term,
                                ipa = ipa,
                                onSpeak = onSpeak,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClozeSentenceText(
    sentence: String,
    term: String,
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge.copy(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Normal,
    ),
    textAlign: TextAlign = TextAlign.Center,
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val gapIndex = sentence.indexOf("___")
    val hasGap = gapIndex >= 0 || sentence.contains(term, ignoreCase = true)

    val (prefix, suffix) = when {
        gapIndex >= 0 -> sentence.substring(0, gapIndex) to sentence.substring(gapIndex + 3)
        sentence.contains(term, ignoreCase = true) -> {
            val idx = sentence.indexOf(term, ignoreCase = true)
            sentence.substring(0, idx) to sentence.substring(idx + term.length)
        }
        else -> sentence to ""
    }

    if (!hasGap) {
        Text(text = sentence, style = style, textAlign = textAlign, modifier = modifier)
        return
    }

    val termStyle = remember(style) {
        style.copy(
            fontWeight = FontWeight.Bold,
        )
    }
    val termMeasurement = remember(term, termStyle) {
        textMeasurer.measure(
            text = term,
            style = termStyle,
        )
    }
    val termWidthDp = with(density) { termMeasurement.size.width.toDp() }
    val gapWidthDp = minOf(320.dp, maxOf(56.dp, termWidthDp + 24.dp))
    val gapWidthSp = with(density) { gapWidthDp.toSp() }
    val gapHeightSp = with(density) { 24.dp.toSp() }

    val inlineContentId = "cloze_gap"
    val annotatedText = remember(prefix, suffix, isRevealed, term) {
        buildAnnotatedString {
            append(prefix)
            appendInlineContent(
                id = inlineContentId,
                alternateText = if (isRevealed) term else "lacuna",
            )
            append(suffix)
        }
    }

    val hiddenBgColor = if (isDark) Color(0xFF164E63) else Color(0xFFBAE6FD)
    val revealedBgColor = if (isDark) Color(0x2638BDF8) else Color(0x1F0284C7)
    val cyanLineColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val revealedTextColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

    val inlineContent = remember(gapWidthSp, gapHeightSp, isRevealed, isDark, term, termStyle) {
        mapOf(
            inlineContentId to InlineTextContent(
                Placeholder(
                    width = gapWidthSp,
                    height = gapHeightSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isRevealed) revealedBgColor else hiddenBgColor)
                        .drawWithContent {
                            drawContent()
                            val strokeWidth = 2.dp.toPx()
                            drawLine(
                                color = cyanLineColor,
                                start = Offset(0f, size.height - strokeWidth / 2f),
                                end = Offset(size.width, size.height - strokeWidth / 2f),
                                strokeWidth = strokeWidth,
                            )
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isRevealed) {
                        Text(
                            text = term,
                            style = termStyle.copy(
                                color = revealedTextColor,
                            ),
                            textAlign = TextAlign.Center,
                            softWrap = false,
                            maxLines = 1,
                        )
                    }
                }
            }
        )
    }

    Text(
        text = annotatedText,
        inlineContent = inlineContent,
        style = style,
        textAlign = textAlign,
        modifier = modifier,
    )
}

private const val VOICE_UNAVAILABLE_MESSAGE =
    "Voz não disponível. Instale o idioma nas configurações de texto para fala do Android."

private const val TTS_LOG_TAG = "FlashLangTTS"

private data class SpeechEngineState(
    val engine: TextToSpeech? = null,
    val isReady: Boolean = false,
    val initializationFailed: Boolean = false,
    val voices: List<Voice> = emptyList(),
    val selectedVoiceName: String? = null,
    val speechRate: Float = DEFAULT_SPEECH_RATE,
    val autoPlayAudio: Boolean = false,
)

private fun studyLocale(language: String): Locale = when (language) {
    "es" -> Locale.forLanguageTag("es-ES")
    else -> Locale.US
}

internal data class VoiceSortKey(
    val name: String,
    val localeTag: String,
    val isNetworkConnectionRequired: Boolean,
    val quality: Int,
)

internal fun <T> sortVoicesDeterministically(
    voices: Collection<T>,
    keySelector: (T) -> VoiceSortKey,
): List<T> = voices.sortedWith(
    compareBy<T> { keySelector(it).isNetworkConnectionRequired }
        .thenByDescending { keySelector(it).quality }
        .thenBy { keySelector(it).localeTag.lowercase(Locale.ROOT) }
        .thenBy { keySelector(it).name.lowercase(Locale.ROOT) }
        .thenBy { keySelector(it).name },
)

internal fun sortTtsVoices(voices: Collection<Voice>): List<Voice> =
    sortVoicesDeterministically(voices) { voice ->
        VoiceSortKey(
            name = voice.name,
            localeTag = voice.locale.toLanguageTag(),
            isNetworkConnectionRequired = voice.isNetworkConnectionRequired,
            quality = voice.quality,
        )
    }

internal fun formatVoiceOptionTitle(index: Int): String = "Voz ${index + 1}"

internal fun formatVoiceRegionName(localeTag: String): String {
    val normalized = localeTag.replace('_', '-').lowercase(Locale.ROOT)
    return when (normalized) {
        "en-us" -> "Inglês (EUA)"
        "en-gb" -> "Inglês (Reino Unido)"
        "en-au" -> "Inglês (Austrália)"
        "es-es" -> "Espanhol (Espanha)"
        "es-mx" -> "Espanhol (México)"
        "es-us" -> "Espanhol (EUA)"
        else -> {
            val ptBr = Locale.forLanguageTag("pt-BR")
            val locale = Locale.forLanguageTag(localeTag.replace('_', '-'))
            val languageName = locale.getDisplayLanguage(ptBr)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptBr) else it.toString() }
                .ifBlank { localeTag }
            val countryName = locale.getDisplayCountry(ptBr)
            if (countryName.isNotBlank()) "$languageName ($countryName)" else languageName
        }
    }
}

internal fun formatVoiceQualityLabel(quality: Int): String? = when {
    quality >= Voice.QUALITY_VERY_HIGH -> "Qualidade muito alta"
    quality >= Voice.QUALITY_HIGH -> "Qualidade alta"
    quality >= Voice.QUALITY_NORMAL -> "Qualidade padrão"
    quality > 0 -> "Qualidade básica"
    else -> null
}

internal fun formatVoiceDisplayTitle(localeTag: String, index: Int): String =
    "${formatVoiceRegionName(localeTag)} · ${formatVoiceOptionTitle(index)}"

internal fun formatVoiceTechnicalSubtitle(voiceName: String, quality: Int): String {
    val qualityLabel = formatVoiceQualityLabel(quality)
    return if (qualityLabel != null) "$voiceName · $qualityLabel" else voiceName
}

internal fun <T> formatVoiceOptionSummary(
    voices: List<T>,
    selectedVoiceName: String?,
    nameSelector: (T) -> String,
    localeTagSelector: (T) -> String,
): String {
    val voiceIndex = voices.indexOfFirst { nameSelector(it) == selectedVoiceName }
    if (voiceIndex < 0) return "Padrão"
    val localeTag = localeTagSelector(voices[voiceIndex]).replace('_', '-')
    return "$localeTag · ${formatVoiceOptionTitle(voiceIndex)}"
}

internal fun <T> formatSelectedVoiceLabel(
    voices: List<T>,
    selectedVoiceName: String?,
    nameSelector: (T) -> String,
    isOnlineSelector: (T) -> Boolean,
): String {
    val voiceIndex = voices.indexOfFirst { nameSelector(it) == selectedVoiceName }
    if (voiceIndex < 0) return "Padrão"
    val isOnline = isOnlineSelector(voices[voiceIndex])
    return "Voz ${voiceIndex + 1}${if (isOnline) " (online)" else ""}"
}

private class SpeechEngineController(
    private val context: Context,
    private val onStateChanged: (SpeechEngineState) -> Unit,
    private val onNetworkVoiceFailure: () -> Unit,
) {
    private var engine: TextToSpeech? = null
    private var generation = 0
    private var language = "en"
    private var availableVoices: List<Voice> = emptyList()
    private var selectedVoice: Voice? = null
    private var speechRate = DEFAULT_SPEECH_RATE
    private var autoPlayAudio = false
    private val preferences = context.getSharedPreferences("flashlang_tts_preferences", Context.MODE_PRIVATE)

    fun initialize(language: String) {
        this.language = language
        speechRate = snapSpeechRate(preferences.getFloat(rateKey(), DEFAULT_SPEECH_RATE))
        autoPlayAudio = preferences.getBoolean(autoPlayKey(), false)
        publishReadyState()
        initializeEngine()
    }

    fun selectVoice(voice: Voice) {
        if (availableVoices.none { it.name == voice.name }) return
        selectedVoice = voice
        preferences.edit().putString(voiceKey(), voice.name).apply()
        engine?.setVoice(voice)
        publishReadyState()
    }

    fun setSpeechRate(rate: Float) {
        val snapped = snapSpeechRate(rate)
        speechRate = snapped
        preferences.edit().putFloat(rateKey(), snapped).apply()
        engine?.setSpeechRate(snapped)
        publishReadyState()
    }

    fun setAutoPlayAudio(enabled: Boolean) {
        autoPlayAudio = enabled
        preferences.edit().putBoolean(autoPlayKey(), enabled).apply()
        publishReadyState()
    }

    fun speak(text: String, rate: Float? = null) {
        val textToSpeech = engine ?: return
        val locale = studyLocale(language)
        if (textToSpeech.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) return
        selectedVoice?.let(textToSpeech::setVoice) ?: textToSpeech.setLanguage(locale)
        textToSpeech.setSpeechRate(rate ?: speechRate)
        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "flashlang-study")
    }

    fun testVoice(voice: Voice) {
        val textToSpeech = engine ?: return
        val previousVoice = selectedVoice
        textToSpeech.stop()
        textToSpeech.setVoice(voice)
        textToSpeech.setSpeechRate(speechRate)
        val sample = if (language == "es") "Hola, esta es una muestra de voz." else "Hello, this is a sample voice."
        textToSpeech.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "flashlang-voice-test")
        previousVoice?.let(textToSpeech::setVoice) ?: textToSpeech.setLanguage(studyLocale(language))
    }

    fun shutdown() {
        generation++
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    fun stop() {
        engine?.stop()
    }

    private fun initializeEngine() {
        val requestGeneration = ++generation
        lateinit var candidate: TextToSpeech
        val listener = TextToSpeech.OnInitListener { status ->
            if (requestGeneration != generation) {
                candidate.shutdown()
            } else if (status == TextToSpeech.SUCCESS) {
                engine = candidate
                val locale = studyLocale(language)
                availableVoices = sortTtsVoices(
                    candidate.voices.orEmpty()
                        .filter { it.locale.language == locale.language && it.locale.country == locale.country },
                )
                val savedVoiceName = preferences.getString(voiceKey(), null)
                selectedVoice = availableVoices.firstOrNull { it.name == savedVoiceName }
                    ?: availableVoices.firstOrNull()
                selectedVoice?.let(candidate::setVoice) ?: candidate.setLanguage(locale)
                candidate.setSpeechRate(speechRate)
                if (savedVoiceName != null && selectedVoice?.name != savedVoiceName) {
                    preferences.edit().remove(voiceKey()).apply()
                }
                if (BuildConfig.DEBUG) Log.i(TTS_LOG_TAG, "tts.defaultEngine=${candidate.defaultEngine}")
                candidate.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String) = Unit
                    override fun onDone(utteranceId: String) = Unit
                    override fun onError(utteranceId: String) {
                        fallbackFromFailedOnlineVoice(utteranceId)
                    }
                    override fun onError(utteranceId: String, errorCode: Int) {
                        if (errorCode == TextToSpeech.ERROR_NETWORK) {
                            fallbackFromFailedOnlineVoice(utteranceId)
                        }
                    }
                })
                publishReadyState()
            } else {
                candidate.shutdown()
                if (engine === candidate) engine = null
                onStateChanged(
                    SpeechEngineState(
                        initializationFailed = true,
                        speechRate = speechRate,
                        autoPlayAudio = autoPlayAudio,
                    ),
                )
            }
        }

        try {
            candidate = TextToSpeech(context, listener)
            engine = candidate
        } catch (_: Exception) {
            onStateChanged(
                SpeechEngineState(
                    initializationFailed = true,
                    speechRate = speechRate,
                    autoPlayAudio = autoPlayAudio,
                ),
            )
        }
    }

    private fun fallbackFromFailedOnlineVoice(utteranceId: String) {
        if (utteranceId != "flashlang-study" && utteranceId != "flashlang-voice-test") return
        val failedVoice = selectedVoice ?: return
        if (!failedVoice.isNetworkConnectionRequired) return
        val offlineVoice = availableVoices
            .filterNot { it.isNetworkConnectionRequired }
            .sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )
            .firstOrNull()
            ?: return
        selectedVoice = offlineVoice
        preferences.edit().putString(voiceKey(), offlineVoice.name).apply()
        engine?.setVoice(offlineVoice)
        engine?.setSpeechRate(speechRate)
        publishReadyState()
        onNetworkVoiceFailure()
    }

    private fun publishReadyState() {
        onStateChanged(
            SpeechEngineState(
                engine = engine,
                isReady = engine != null,
                voices = sortTtsVoices(availableVoices),
                selectedVoiceName = selectedVoice?.name,
                speechRate = speechRate,
                autoPlayAudio = autoPlayAudio,
            ),
        )
    }

    private fun voiceKey() = "voice_$language"
    private fun rateKey() = "rate_$language"
    private fun autoPlayKey() = "auto_play_audio"
}
