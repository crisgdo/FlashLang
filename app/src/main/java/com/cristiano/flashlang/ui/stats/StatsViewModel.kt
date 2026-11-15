package com.cristiano.flashlang.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cristiano.flashlang.data.model.Card
import com.cristiano.flashlang.data.repository.DeckRepository
import com.cristiano.flashlang.data.stats.StudyStatsTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StatsPeriod(val label: String) {
    THIS_WEEK("Esta semana"),
    THIS_MONTH("Este mês"),
}

data class DailyBarData(
    val label: String,
    val count: Int,
    val isToday: Boolean,
    val heightRatio: Float,
)

data class StatsUiState(
    val selectedPeriod: StatsPeriod = StatsPeriod.THIS_WEEK,
    val reviewedToday: Int = 0,
    val streakDays: Int = 0,
    val retentionRate: Int = 100,
    val masteredCount: Int = 0,
    val totalCards: Int = 0,
    val newCount: Int = 0,
    val learningCount: Int = 0,
    val newPercentage: Int = 0,
    val learningPercentage: Int = 0,
    val masteredPercentage: Int = 0,
    val weeklyBars: List<DailyBarData> = emptyList(),
    val totalPeriodReviews: Int = 0,
    val isLoading: Boolean = true,
)

class StatsViewModel(
    private val repository: DeckRepository,
    private val statsTracker: StudyStatsTracker,
    coroutineScope: CoroutineScope? = null,
) : ViewModel() {
    private val scope: CoroutineScope = coroutineScope ?: viewModelScope

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    private var cachedCards: List<Card> = emptyList()

    init {
        scope.launch {
            repository.observeAllCards().collect { cards ->
                cachedCards = cards
                computeStats(cards)
            }
        }
    }

    fun selectPeriod(period: StatsPeriod) {
        _uiState.update { it.copy(selectedPeriod = period) }
        computeStats(cachedCards)
    }

    fun refreshStats() {
        computeStats(cachedCards)
    }

    private fun computeStats(cards: List<Card>) {
        val now = System.currentTimeMillis()
        val totalCards = cards.size
        val newCount = cards.count { it.repetitions == 0 }
        val learningCount = cards.count { it.repetitions > 0 && it.intervalDays < 21 }
        val masteredCount = cards.count { it.intervalDays >= 21 }

        val newPct = if (totalCards > 0) ((newCount * 100f) / totalCards).toInt() else 0
        val learningPct = if (totalCards > 0) ((learningCount * 100f) / totalCards).toInt() else 0
        val masteredPct = if (totalCards > 0) (100 - newPct - learningPct).coerceAtLeast(0) else 0

        val trackedToday = statsTracker.getReviewedToday(now)
        val fallbackToday = if (trackedToday == 0) cards.count { it.repetitions > 0 && it.dueAt > now } else trackedToday
        val reviewedToday = if (trackedToday > 0) trackedToday else fallbackToday

        val trackedStreak = statsTracker.getStreakDays(now)
        val streakDays = if (trackedStreak > 0) trackedStreak else if (reviewedToday > 0) 1 else 0

        val trackedRetention = statsTracker.getRetentionRate()
        val retentionRate = trackedRetention ?: run {
            val studied = cards.filter { it.repetitions > 0 }
            if (studied.isNotEmpty()) {
                ((studied.count { it.easeFactor >= 2.3 } * 100f) / studied.size).toInt().coerceIn(0, 100)
            } else {
                100
            }
        }

        val rawWeekly = statsTracker.getWeeklyReviews(now)
        val maxWeekly = rawWeekly.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
        val weeklyBars = rawWeekly.map { stat ->
            DailyBarData(
                label = stat.dayOfWeekLabel,
                count = stat.count,
                isToday = stat.isToday,
                heightRatio = if (stat.count == 0) 0f else (stat.count.toFloat() / maxWeekly.toFloat()).coerceIn(0.12f, 1f),
            )
        }

        val totalPeriodReviews = when (_uiState.value.selectedPeriod) {
            StatsPeriod.THIS_WEEK -> rawWeekly.sumOf { it.count }
            StatsPeriod.THIS_MONTH -> statsTracker.getMonthlyReviewsTotal(now).coerceAtLeast(rawWeekly.sumOf { it.count })
        }

        _uiState.update {
            it.copy(
                reviewedToday = reviewedToday,
                streakDays = streakDays,
                retentionRate = retentionRate,
                masteredCount = masteredCount,
                totalCards = totalCards,
                newCount = newCount,
                learningCount = learningCount,
                newPercentage = newPct,
                learningPercentage = learningPct,
                masteredPercentage = masteredPct,
                weeklyBars = weeklyBars,
                totalPeriodReviews = totalPeriodReviews,
                isLoading = false,
            )
        }
    }

    class Factory(
        private val repository: DeckRepository,
        private val statsTracker: StudyStatsTracker,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(StatsViewModel::class.java))
            return StatsViewModel(repository, statsTracker) as T
        }
    }
}
