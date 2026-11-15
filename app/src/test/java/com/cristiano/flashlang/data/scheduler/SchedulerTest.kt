package com.cristiano.flashlang.data.scheduler

import org.junit.Assert.assertEquals
import org.junit.Test

class SchedulerTest {
    private val now = 1_700_000_000_000L

    @Test
    fun initialLearningSteps_scheduleIntradayIntervalsAndDirectGraduation() {
        val newCard = CardScheduleState()

        val again = Scheduler.review(newCard, ReviewRating.AGAIN, now)
        assertEquals(0, again.intervalDays)
        assertEquals(0, again.repetitions)
        assertEquals(now + TWO_MINUTES, again.dueAt)
        assertEquals(2.3, again.easeFactor, 0.001)

        val hard = Scheduler.review(newCard, ReviewRating.HARD, now)
        assertEquals(0, hard.intervalDays)
        assertEquals(0, hard.repetitions)
        assertEquals(now + TEN_MINUTES, hard.dueAt)
        assertEquals(2.35, hard.easeFactor, 0.001)

        val good = Scheduler.review(newCard, ReviewRating.GOOD, now)
        assertEquals(0, good.intervalDays)
        assertEquals(1, good.repetitions)
        assertEquals(now + FIFTEEN_MINUTES, good.dueAt)
        assertEquals(2.5, good.easeFactor, 0.001)

        val easy = Scheduler.review(newCard, ReviewRating.EASY, now)
        assertEquals(4, easy.intervalDays)
        assertEquals(1, easy.repetitions)
        assertEquals(now + 4 * DAY, easy.dueAt)
        assertEquals(2.65, easy.easeFactor, 0.001)
    }

    @Test
    fun learningCardWithRepetitions_schedulesIntradayStepsAndDirectGraduation() {
        val learningCard = CardScheduleState(intervalDays = 3, repetitions = 2, easeFactor = 2.5)

        val again = Scheduler.review(learningCard, ReviewRating.AGAIN, now)
        assertEquals(0, again.intervalDays)
        assertEquals(0, again.repetitions)
        assertEquals(now + TWO_MINUTES, again.dueAt)
        assertEquals(2.3, again.easeFactor, 0.001)

        val hard = Scheduler.review(learningCard, ReviewRating.HARD, now)
        assertEquals(0, hard.intervalDays)
        assertEquals(0, hard.repetitions)
        assertEquals(now + TEN_MINUTES, hard.dueAt)
        assertEquals(2.35, hard.easeFactor, 0.001)

        val good = Scheduler.review(learningCard, ReviewRating.GOOD, now)
        assertEquals(0, good.intervalDays)
        assertEquals(3, good.repetitions)
        assertEquals(now + FIFTEEN_MINUTES, good.dueAt)
        assertEquals(2.5, good.easeFactor, 0.001)

        val easy = Scheduler.review(learningCard, ReviewRating.EASY, now)
        assertEquals(4, easy.intervalDays)
        assertEquals(3, easy.repetitions)
        assertEquals(now + 4 * DAY, easy.dueAt)
        assertEquals(2.65, easy.easeFactor, 0.001)
    }

    @Test
    fun cardWithOneDayInterval_remainsInLearningPhase() {
        val card = CardScheduleState(intervalDays = 1, repetitions = 1, easeFactor = 2.5)

        val hard = Scheduler.review(card, ReviewRating.HARD, now)
        assertEquals(0, hard.intervalDays)
        assertEquals(0, hard.repetitions)
        assertEquals(now + TEN_MINUTES, hard.dueAt)

        val good = Scheduler.review(card, ReviewRating.GOOD, now)
        assertEquals(0, good.intervalDays)
        assertEquals(2, good.repetitions)
        assertEquals(now + FIFTEEN_MINUTES, good.dueAt)

        val easy = Scheduler.review(card, ReviewRating.EASY, now)
        assertEquals(4, easy.intervalDays)
        assertEquals(2, easy.repetitions)
        assertEquals(now + 4 * DAY, easy.dueAt)
    }

    @Test
    fun reviewsProgressThroughLearningAndGraduation() {
        val newCard = CardScheduleState()
        val first = Scheduler.review(newCard, ReviewRating.GOOD, now)
        assertEquals(0, first.intervalDays)
        assertEquals(1, first.repetitions)
        assertEquals(now + FIFTEEN_MINUTES, first.dueAt)

        val graduated = Scheduler.review(first, ReviewRating.EASY, now)
        assertEquals(4, graduated.intervalDays)
        assertEquals(2, graduated.repetitions)
        assertEquals(now + 4 * DAY, graduated.dueAt)

        val second = Scheduler.review(graduated, ReviewRating.GOOD, now)
        assertEquals(11, second.intervalDays)
        assertEquals(3, second.repetitions)
        assertEquals(now + 11 * DAY, second.dueAt)
    }

    @Test
    fun againResetsProgressAndSchedulesTwoMinutes() {
        val result = Scheduler.review(CardScheduleState(2.5, 8, 3, 0), ReviewRating.AGAIN, now)

        assertEquals(0, result.intervalDays)
        assertEquals(0, result.repetitions)
        assertEquals(2.3, result.easeFactor, 0.001)
        assertEquals(now + TWO_MINUTES, result.dueAt)
    }

    @Test
    fun easeFactorNeverFallsBelowMinimum() {
        val hard = Scheduler.review(CardScheduleState(1.35, 10, 4, 0), ReviewRating.HARD, now)
        val again = Scheduler.review(CardScheduleState(1.35, 10, 4, 0), ReviewRating.AGAIN, now)

        assertEquals(1.3, hard.easeFactor, 0.001)
        assertEquals(1.3, again.easeFactor, 0.001)
    }

    @Test
    fun graduatedCard_scalesIntervalsProperly() {
        val graduatedAtThreshold = CardScheduleState(easeFactor = 2.5, intervalDays = 4, repetitions = 1)

        val hard = Scheduler.review(graduatedAtThreshold, ReviewRating.HARD, now)
        assertEquals(5, hard.intervalDays)
        assertEquals(2, hard.repetitions)
        assertEquals(2.35, hard.easeFactor, 0.001)
        assertEquals(now + 5 * DAY, hard.dueAt)

        val good = Scheduler.review(graduatedAtThreshold, ReviewRating.GOOD, now)
        assertEquals(10, good.intervalDays)
        assertEquals(2, good.repetitions)
        assertEquals(2.5, good.easeFactor, 0.001)
        assertEquals(now + 10 * DAY, good.dueAt)

        val easy = Scheduler.review(graduatedAtThreshold, ReviewRating.EASY, now)
        assertEquals(13, easy.intervalDays)
        assertEquals(2, easy.repetitions)
        assertEquals(2.65, easy.easeFactor, 0.001)
        assertEquals(now + 13 * DAY, easy.dueAt)

        val mature = CardScheduleState(easeFactor = 2.5, intervalDays = 15, repetitions = 3)
        val matureHard = Scheduler.review(mature, ReviewRating.HARD, now)
        assertEquals(18, matureHard.intervalDays)
        assertEquals(now + 18 * DAY, matureHard.dueAt)

        val matureGood = Scheduler.review(mature, ReviewRating.GOOD, now)
        assertEquals(38, matureGood.intervalDays)
        assertEquals(now + 38 * DAY, matureGood.dueAt)

        val matureEasy = Scheduler.review(mature, ReviewRating.EASY, now)
        assertEquals(49, matureEasy.intervalDays)
        assertEquals(now + 49 * DAY, matureEasy.dueAt)
    }

    private companion object {
        const val DAY = 86_400_000L
        const val TWO_MINUTES = 120_000L
        const val TEN_MINUTES = 600_000L
        const val FIFTEEN_MINUTES = 900_000L
    }
}
