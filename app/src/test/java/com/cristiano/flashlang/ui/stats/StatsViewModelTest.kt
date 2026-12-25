package com.cristiano.flashlang.ui.stats

import com.cristiano.flashlang.data.local.DeckDao
import com.cristiano.flashlang.data.model.Card
import com.cristiano.flashlang.data.model.Deck
import com.cristiano.flashlang.data.model.DeckCategoryCount
import com.cristiano.flashlang.data.model.DeckListItem
import com.cristiano.flashlang.data.repository.DeckRepository
import com.cristiano.flashlang.data.scheduler.ReviewRating
import com.cristiano.flashlang.data.stats.StudyStatsStore
import com.cristiano.flashlang.data.stats.StudyStatsTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StatsViewModelTest {

    private class InMemoryStudyStatsStore : StudyStatsStore {
        private val ints = mutableMapOf<String, Int>()
        private val strings = mutableMapOf<String, String>()

        override fun getInt(key: String, defValue: Int): Int = ints[key] ?: defValue
        override fun putInt(key: String, value: Int) {
            ints[key] = value
        }

        override fun getString(key: String, defValue: String?): String? = strings[key] ?: defValue
        override fun putString(key: String, value: String) {
            strings[key] = value
        }
    }

    private class FakeDeckDao : DeckDao {
        val cards = mutableListOf<Card>()

        override suspend fun insertDeck(deck: Deck): Long = 1L
        override suspend fun insertCards(cards: List<Card>) { this.cards += cards }
        override suspend fun insertCard(card: Card): Long = 1L
        override fun observeDecks(): Flow<List<Deck>> = MutableStateFlow(emptyList())
        override fun observeDecksWithCardCount(now: Long): Flow<List<DeckListItem>> = MutableStateFlow(emptyList())
        override suspend fun getDecks(): List<Deck> = emptyList()
        override fun observeCategoryCounts(): Flow<List<DeckCategoryCount>> = MutableStateFlow(emptyList())
        override suspend fun findCategory(category: String): String? = null
        override fun observeCards(deckId: Long): Flow<List<Card>> = MutableStateFlow(cards.filter { it.deckId == deckId })
        override fun observeAllCards(): Flow<List<Card>> = MutableStateFlow(cards.toList())
        override suspend fun getCards(deckId: Long): List<Card> = cards.filter { it.deckId == deckId }
        override suspend fun getAllCards(): List<Card> = cards.toList()
        override suspend fun getCard(cardId: Long): Card? = cards.firstOrNull { it.id == cardId }
        override suspend fun getDueCards(deckId: Long, now: Long): List<Card> = cards.filter { it.dueAt <= now }
        override suspend fun updateCard(card: Card) {}
        override suspend fun deleteCard(cardId: Long) {}
        override suspend fun deleteCardsForDeck(deckId: Long) {}
        override suspend fun updateDeckContent(deckId: Long, name: String, language: String, category: String?) {}
        override suspend fun renameDeck(deckId: Long, name: String) {}
        override suspend fun updateDeckCategory(deckId: Long, category: String?) {}
        override suspend fun renameCategory(oldCategory: String, newCategory: String) {}
        override suspend fun removeCategory(category: String) {}
        override suspend fun deleteDeck(deckId: Long) {}
    }

    @Test
    fun computeStats_calculatesNewLearningAndMasteredDistribution() = runBlocking {
        val fakeDao = FakeDeckDao()
        val repository = DeckRepository(fakeDao)
        val statsStore = InMemoryStudyStatsStore()
        val statsTracker = StudyStatsTracker(statsStore)

        // Card 1: Novo (repetitions = 0)
        fakeDao.cards += Card(id = 1, deckId = 1, term = "one", type = "word", termTranslation = "um", example = "", exampleTranslation = "", repetitions = 0, intervalDays = 0)
        // Card 2: Em aprendizado (repetitions > 0 && intervalDays < 21)
        fakeDao.cards += Card(id = 2, deckId = 1, term = "two", type = "word", termTranslation = "dois", example = "", exampleTranslation = "", repetitions = 2, intervalDays = 6)
        // Card 3: Dominado (intervalDays >= 21)
        fakeDao.cards += Card(id = 3, deckId = 1, term = "three", type = "word", termTranslation = "três", example = "", exampleTranslation = "", repetitions = 5, intervalDays = 30)

        val testScope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val viewModel = StatsViewModel(repository, statsTracker, coroutineScope = testScope)
            val state = viewModel.uiState.first { !it.isLoading }

            assertEquals(3, state.totalCards)
            assertEquals(1, state.newCount)
            assertEquals(1, state.learningCount)
            assertEquals(1, state.masteredCount)
            assertEquals(33, state.newPercentage)
            assertEquals(33, state.learningPercentage)
            assertEquals(34, state.masteredPercentage)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun computeStats_reflectsTrackedDailyReviewsAndStreak() = runBlocking {
        val fakeDao = FakeDeckDao()
        val repository = DeckRepository(fakeDao)
        val statsStore = InMemoryStudyStatsStore()
        val statsTracker = StudyStatsTracker(statsStore)

        val now = System.currentTimeMillis()
        statsTracker.recordReview(ReviewRating.GOOD, timestamp = now)
        statsTracker.recordReview(ReviewRating.EASY, timestamp = now)

        val testScope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val viewModel = StatsViewModel(repository, statsTracker, coroutineScope = testScope)
            val state = viewModel.uiState.first { !it.isLoading }

            assertEquals(2, state.reviewedToday)
            assertEquals(1, state.streakDays)
            assertEquals(100, state.retentionRate)
            assertEquals(7, state.weeklyBars.size)
            assertFalse(state.isLoading)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun computeStats_zeroMasteredCountAlwaysReportsZeroPercent() = runBlocking {
        val fakeDao = FakeDeckDao()
        val repository = DeckRepository(fakeDao)
        val statsStore = InMemoryStudyStatsStore()
        val statsTracker = StudyStatsTracker(statsStore)

        repeat(35) { idx ->
            fakeDao.cards += Card(
                id = idx.toLong() + 1L,
                deckId = 1,
                term = "new-$idx",
                type = "word",
                termTranslation = "novo-$idx",
                example = "",
                exampleTranslation = "",
                repetitions = 0,
                intervalDays = 0,
            )
        }
        repeat(2) { idx ->
            fakeDao.cards += Card(
                id = 100L + idx,
                deckId = 1,
                term = "learn-$idx",
                type = "word",
                termTranslation = "aprend-$idx",
                example = "",
                exampleTranslation = "",
                repetitions = 1,
                intervalDays = 3,
            )
        }

        val testScope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val viewModel = StatsViewModel(repository, statsTracker, coroutineScope = testScope)
            val state = viewModel.uiState.first { !it.isLoading }

            assertEquals(37, state.totalCards)
            assertEquals(35, state.newCount)
            assertEquals(2, state.learningCount)
            assertEquals(0, state.masteredCount)
            assertEquals(95, state.newPercentage)
            assertEquals(5, state.learningPercentage)
            assertEquals(0, state.masteredPercentage)
            assertEquals(100, state.newPercentage + state.learningPercentage + state.masteredPercentage)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun computeDistributionPercentages_handlesEdgeCasesStrictly() {
        assertEquals(Triple(0, 0, 0), computeDistributionPercentages(0, 0, 0))
        assertEquals(Triple(0, 0, 100), computeDistributionPercentages(0, 0, 4))
        assertEquals(Triple(0, 33, 67), computeDistributionPercentages(0, 1, 2))
        assertEquals(Triple(95, 5, 0), computeDistributionPercentages(35, 2, 0))
        assertEquals(Triple(33, 33, 34), computeDistributionPercentages(1, 1, 1))
    }

    @Test
    fun selectPeriod_updatesSelectedPeriodAndPopulatesMonthlyBars() = runBlocking {
        val fakeDao = FakeDeckDao()
        val repository = DeckRepository(fakeDao)
        val statsStore = InMemoryStudyStatsStore()
        val statsTracker = StudyStatsTracker(statsStore)

        val now = System.currentTimeMillis()
        statsTracker.recordReview(ReviewRating.GOOD, timestamp = now)

        val testScope = CoroutineScope(Job() + Dispatchers.Unconfined)
        try {
            val viewModel = StatsViewModel(repository, statsTracker, coroutineScope = testScope)
            viewModel.selectPeriod(StatsPeriod.THIS_MONTH)

            val state = viewModel.uiState.value
            assertEquals(StatsPeriod.THIS_MONTH, state.selectedPeriod)
            assertEquals(true, state.monthlyBars.size in 28..31)
            assertEquals(1, state.monthlyBars.first { it.isToday }.count)
        } finally {
            testScope.cancel()
        }
    }
}
