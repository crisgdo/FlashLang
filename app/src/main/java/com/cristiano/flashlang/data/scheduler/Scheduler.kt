package com.cristiano.flashlang.data.scheduler

import kotlin.math.roundToInt

enum class ReviewRating { AGAIN, HARD, GOOD, EASY }

data class CardScheduleState(
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueAt: Long = 0,
)

object Scheduler {
    const val MIN_EASE_FACTOR = 1.3
    const val GRADUATION_INTERVAL_DAYS = 4
    const val TWO_MINUTES_MILLIS = 2L * 60 * 1000
    const val TEN_MINUTES_MILLIS = 10L * 60 * 1000
    const val FIFTEEN_MINUTES_MILLIS = 15L * 60 * 1000
    const val DAY_MILLIS = 24L * 60 * 60 * 1000

    fun isGraduated(intervalDays: Int): Boolean = intervalDays >= GRADUATION_INTERVAL_DAYS

    fun review(current: CardScheduleState, rating: ReviewRating, now: Long): CardScheduleState {
        if (rating == ReviewRating.AGAIN) {
            return CardScheduleState(
                easeFactor = (current.easeFactor - 0.2).coerceAtLeast(MIN_EASE_FACTOR),
                intervalDays = 0,
                repetitions = 0,
                dueAt = now + TWO_MINUTES_MILLIS,
            )
        }

        if (!isGraduated(current.intervalDays)) {
            return when (rating) {
                ReviewRating.AGAIN -> CardScheduleState(
                    easeFactor = (current.easeFactor - 0.2).coerceAtLeast(MIN_EASE_FACTOR),
                    intervalDays = 0,
                    repetitions = 0,
                    dueAt = now + TWO_MINUTES_MILLIS,
                )
                ReviewRating.HARD -> CardScheduleState(
                    easeFactor = (current.easeFactor - 0.15).coerceAtLeast(MIN_EASE_FACTOR),
                    intervalDays = 0,
                    repetitions = 0,
                    dueAt = now + TEN_MINUTES_MILLIS,
                )
                ReviewRating.GOOD -> CardScheduleState(
                    easeFactor = current.easeFactor,
                    intervalDays = 0,
                    repetitions = current.repetitions + 1,
                    dueAt = now + FIFTEEN_MINUTES_MILLIS,
                )
                ReviewRating.EASY -> CardScheduleState(
                    easeFactor = current.easeFactor + 0.15,
                    intervalDays = GRADUATION_INTERVAL_DAYS,
                    repetitions = current.repetitions + 1,
                    dueAt = now + GRADUATION_INTERVAL_DAYS * DAY_MILLIS,
                )
            }
        }

        return when (rating) {
            ReviewRating.AGAIN -> CardScheduleState(
                easeFactor = (current.easeFactor - 0.2).coerceAtLeast(MIN_EASE_FACTOR),
                intervalDays = 0,
                repetitions = 0,
                dueAt = now + TWO_MINUTES_MILLIS,
            )
            ReviewRating.HARD -> {
                val interval = (current.intervalDays * 1.2).roundToInt().coerceAtLeast(1)
                CardScheduleState(
                    easeFactor = (current.easeFactor - 0.15).coerceAtLeast(MIN_EASE_FACTOR),
                    intervalDays = interval,
                    repetitions = current.repetitions + 1,
                    dueAt = now + interval * DAY_MILLIS,
                )
            }
            ReviewRating.GOOD -> {
                val interval = (current.intervalDays * current.easeFactor).roundToInt().coerceAtLeast(1)
                CardScheduleState(
                    easeFactor = current.easeFactor,
                    intervalDays = interval,
                    repetitions = current.repetitions + 1,
                    dueAt = now + interval * DAY_MILLIS,
                )
            }
            ReviewRating.EASY -> {
                val interval = (current.intervalDays * current.easeFactor * 1.3).roundToInt().coerceAtLeast(GRADUATION_INTERVAL_DAYS)
                CardScheduleState(
                    easeFactor = current.easeFactor + 0.15,
                    intervalDays = interval,
                    repetitions = current.repetitions + 1,
                    dueAt = now + interval * DAY_MILLIS,
                )
            }
        }
    }
}
