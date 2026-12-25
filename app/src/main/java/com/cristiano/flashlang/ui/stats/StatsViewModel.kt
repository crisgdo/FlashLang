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
    val monthlyBars: List<DailyBarData> = emptyList(),
    val totalPeriodReviews: Int = 0,
    val isLoading: Boolean = true,
)

/**
 * Computes integer percentages summing to 100 using the Largest Remainder Method,
 * restricted strictly to buckets with count > 0 so zero-count buckets always report 0%.
 * Ties break by descending bucket index (mastered -> learning -> new).
 */
internal fun computeDistributionPercentages(
    newCount: Int,
    learningCount: Int,
    masteredCount: Int,
): Triple<Int, Int, Int> {
    val counts = listOf(
        newCount.coerceAtLeast(0),
        learningCount.coerceAtLeast(0),
        masteredCount.coerceAtLeast(0),
    )
    val total = counts.sum()
    if (total == 0) return Triple(0, 0, 0)

    val result = MutableList(counts.size) { 0 }
    val remainders = mutableListOf<Pair<Int, Int>>() // index to numerator remainder
    var allocated = 0

    counts.forEachIndexed { index, count ->
        if (count > 0) {
            val numerator = count * 100
            val floorPct = numerator / total
            result[index] = floorPct
            allocated += floorPct
            remainders += index to (numerator % total)
        }
    }

    val remaining = (100 - allocated).coerceAtLeast(0)
    remainders
        .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenByDescending { it.first })
        .take(remaining)
        .forEach { (index, _) -> result[index] += 1 }

    return Triple(result[0], result[1], result[2])
}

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

        val (newPct, learningPct, masteredPct) = computeDistributionPercentages(
            newCount = newCount,
            learningCount = learningCount,
            masteredCount = masteredCount,
        )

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

        val rawMonthly = statsTracker.getMonthlyDailyReviews(now)
        val maxMonthly = rawMonthly.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
        val monthlyBars = rawMonthly.map { stat ->
            DailyBarData(
                label = stat.dayOfWeekLabel,
                count = stat.count,
                isToday = stat.isToday,
                heightRatio = if (stat.count == 0) 0f else (stat.count.toFloat() / maxMonthly.toFloat()).coerceIn(0.12f, 1f),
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
                monthlyBars = monthlyBars,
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
