package com.cristiano.flashlang.ui.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cristiano.flashlang.data.model.Card
import com.cristiano.flashlang.data.repository.DeckRepository
import com.cristiano.flashlang.data.scheduler.CardScheduleState
import com.cristiano.flashlang.data.scheduler.ReviewRating
import com.cristiano.flashlang.data.scheduler.Scheduler
import com.cristiano.flashlang.data.stats.StudyStatsTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

internal fun reorderRemainingCards(
    cards: List<Card>,
    currentIndex: Int,
    canonicalOrderIds: List<Long>,
    shuffle: Boolean,
    random: Random = Random.Default,
): List<Card> {
    if (cards.size <= 1) return cards
    val safeIndex = currentIndex.coerceIn(0, cards.lastIndex)
    val prefix = cards.take(safeIndex + 1)
    val remaining = cards.drop(safeIndex + 1)
    if (remaining.size <= 1) return cards

    val reorderedRemaining = if (shuffle) {
        val candidate = remaining.shuffled(random)
        if (candidate.map { it.id } == remaining.map { it.id }) {
            remaining.drop(1) + remaining.first()
        } else {
            candidate
        }
    } else {
        val rankById = canonicalOrderIds.withIndex().associate { (index, id) -> id to index }
        remaining.sortedBy { card -> rankById[card.id] ?: Int.MAX_VALUE }
    }
    return prefix + reorderedRemaining
}

data class StudyUiState(
    val deckId: Long = 0,
    val deckName: String = "",
    val cards: List<Card> = emptyList(),
    val allCards: List<Card> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val language: String = "en",
    val isAllCardsMode: Boolean = false,
    val isShuffleEnabled: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val sessionTotal: Int = 0,
    val errorMessage: String? = null,
)

class StudyViewModel(
    private val repository: DeckRepository,
    private val deckId: Long,
    private val statsTracker: StudyStatsTracker? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(StudyUiState(deckId = deckId))
    val state: StateFlow<StudyUiState> = _state.asStateFlow()

    private var canonicalPendingOrderIds: List<Long> = emptyList()
    private var canonicalAllOrderIds: List<Long> = emptyList()

    init {
        viewModelScope.launch {
            val allCards = repository.getCards(deckId)
            val pendingCards = repository.getDueCards(deckId)
            canonicalAllOrderIds = allCards.map { it.id }
            canonicalPendingOrderIds = pendingCards.map { it.id }
            val deck = repository.getDecks().firstOrNull { it.id == deckId }
            val deckName = deck?.name.orEmpty()
            val language = deck?.language ?: "en"
            _state.update {
                it.copy(
                    deckName = deckName,
                    cards = pendingCards,
                    allCards = allCards,
                    language = language,
                    isLoading = false,
                    sessionTotal = pendingCards.size,
                )
            }
        }
    }

    fun flipCard() {
        if (_state.value.cards.isNotEmpty() && !_state.value.isSaving) {
            _state.update { it.copy(isFlipped = !it.isFlipped) }
        }
    }

    fun rateCurrentCard(rating: ReviewRating) {
        val currentState = _state.value
        val card = currentState.cards.firstOrNull() ?: return
        if (!currentState.isFlipped || currentState.isSaving || currentState.isAllCardsMode) return

        _state.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val schedule = Scheduler.review(
                    current = CardScheduleState(card.easeFactor, card.intervalDays, card.repetitions, card.dueAt),
                    rating = rating,
                    now = System.currentTimeMillis(),
                )
                val updatedCard = card.copy(
                    easeFactor = schedule.easeFactor,
                    intervalDays = schedule.intervalDays,
                    repetitions = schedule.repetitions,
                    dueAt = schedule.dueAt,
                )
                repository.updateCard(updatedCard)
                statsTracker?.recordReview(rating)
                _state.update { state ->
                    val remaining = state.cards.drop(1).toMutableList()
                    if (rating == ReviewRating.AGAIN) remaining += updatedCard
                    state.copy(cards = remaining, currentIndex = 0, isFlipped = false, isSaving = false)
                }
            } catch (_: Exception) {
                _state.update { it.copy(isSaving = false, errorMessage = "Não foi possível salvar a avaliação. Tente novamente.") }
            }
        }
    }

    fun studyAllCards() {
        val current = _state.value
        val cards = if (current.isShuffleEnabled) current.allCards.shuffled() else current.allCards
        if (cards.isNotEmpty()) {
            _state.update {
                it.copy(cards = cards, currentIndex = 0, isFlipped = false, isAllCardsMode = true, errorMessage = null)
            }
        }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        _state.update { current ->
            if (current.isShuffleEnabled == enabled) return@update current
            val canonicalIds = if (current.isAllCardsMode) canonicalAllOrderIds else canonicalPendingOrderIds
            val reordered = reorderRemainingCards(
                cards = current.cards,
                currentIndex = current.currentIndex,
                canonicalOrderIds = canonicalIds,
                shuffle = enabled,
            )
            current.copy(
                cards = reordered,
                isShuffleEnabled = enabled,
            )
        }
    }

    fun showPrevious() {
        val current = _state.value
        if (current.isAllCardsMode && current.currentIndex > 0) {
            _state.update { it.copy(currentIndex = it.currentIndex - 1, isFlipped = false) }
        }
    }

    fun showNext() {
        val current = _state.value
        if (current.isAllCardsMode && current.currentIndex < current.cards.lastIndex) {
            _state.update { it.copy(currentIndex = it.currentIndex + 1, isFlipped = false) }
        }
    }

    fun refreshCard(cardId: Long) {
        viewModelScope.launch {
            val refreshedCard = repository.getCard(cardId)
            _state.update { current ->
                val cardStillPresent = refreshedCard != null
                val updatedCards = if (cardStillPresent) {
                    current.cards.map { if (it.id == cardId) refreshedCard!! else it }
                } else {
                    current.cards.filterNot { it.id == cardId }
                }
                val updatedAllCards = if (cardStillPresent) {
                    current.allCards.map { if (it.id == cardId) refreshedCard!! else it }
                } else {
                    current.allCards.filterNot { it.id == cardId }
                }
                current.copy(
                    cards = updatedCards,
                    allCards = updatedAllCards,
                    currentIndex = current.currentIndex.coerceAtMost((updatedCards.size - 1).coerceAtLeast(0)),
                    sessionTotal = if (!cardStillPresent && !current.isAllCardsMode) (current.sessionTotal - 1).coerceAtLeast(updatedCards.size) else current.sessionTotal,
                    isFlipped = false,
                )
            }
        }
    }

    class Factory(
        private val repository: DeckRepository,
        private val deckId: Long,
        private val statsTracker: StudyStatsTracker? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(StudyViewModel::class.java))
            return StudyViewModel(repository, deckId, statsTracker) as T
        }
    }
}
