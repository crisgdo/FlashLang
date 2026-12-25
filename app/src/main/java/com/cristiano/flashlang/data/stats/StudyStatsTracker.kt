package com.cristiano.flashlang.data.stats

import android.content.Context
import android.content.SharedPreferences
import com.cristiano.flashlang.data.scheduler.ReviewRating
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyReviewStat(
    val dayOfWeekLabel: String,
    val dateIso: String,
    val count: Int,
    val isToday: Boolean,
)

interface StudyStatsStore {
    fun getInt(key: String, defValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getString(key: String, defValue: String?): String?
    fun putString(key: String, value: String)
}

class SharedPreferencesStudyStatsStore(private val sharedPreferences: SharedPreferences) : StudyStatsStore {
    override fun getInt(key: String, defValue: Int): Int = sharedPreferences.getInt(key, defValue)
    override fun putInt(key: String, value: Int) {
        sharedPreferences.edit().putInt(key, value).apply()
    }
    override fun getString(key: String, defValue: String?): String? = sharedPreferences.getString(key, defValue)
    override fun putString(key: String, value: String) {
        sharedPreferences.edit().putString(key, value).apply()
    }
}

class StudyStatsTracker(private val store: StudyStatsStore) {
    constructor(context: Context) : this(
        SharedPreferencesStudyStatsStore(
            context.getSharedPreferences("flashlang_study_stats", Context.MODE_PRIVATE),
        ),
    )

    fun recordReview(rating: ReviewRating, timestamp: Long = System.currentTimeMillis()) {
        val todayIso = formatDateIso(timestamp)
        val currentDayReviews = store.getInt(reviewCountKey(todayIso), 0)
        store.putInt(reviewCountKey(todayIso), currentDayReviews + 1)

        val isSuccess = rating == ReviewRating.GOOD || rating == ReviewRating.EASY
        val totalRatings = store.getInt(KEY_RATINGS_TOTAL, 0) + 1
        val correctRatings = store.getInt(KEY_RATINGS_CORRECT, 0) + (if (isSuccess) 1 else 0)
        store.putInt(KEY_RATINGS_TOTAL, totalRatings)
        store.putInt(KEY_RATINGS_CORRECT, correctRatings)

        val lastStudyDate = store.getString(KEY_LAST_STUDY_DATE, null)
        val currentStreak = store.getInt(KEY_CURRENT_STREAK, 0)
        val updatedStreak = when {
            lastStudyDate == null -> 1
            lastStudyDate == todayIso -> currentStreak.coerceAtLeast(1)
            isConsecutiveDay(lastStudyDate, todayIso) -> currentStreak + 1
            else -> 1
        }
        store.putString(KEY_LAST_STUDY_DATE, todayIso)
        store.putInt(KEY_CURRENT_STREAK, updatedStreak)
    }

    fun getReviewedToday(timestamp: Long = System.currentTimeMillis()): Int {
        val todayIso = formatDateIso(timestamp)
        return store.getInt(reviewCountKey(todayIso), 0)
    }

    fun getStreakDays(timestamp: Long = System.currentTimeMillis()): Int {
        val todayIso = formatDateIso(timestamp)
        val lastStudyDate = store.getString(KEY_LAST_STUDY_DATE, null) ?: return 0
        val currentStreak = store.getInt(KEY_CURRENT_STREAK, 0)
        return when {
            lastStudyDate == todayIso -> currentStreak
            isConsecutiveDay(lastStudyDate, todayIso) -> currentStreak
            else -> 0
        }
    }

    fun getRetentionRate(): Int? {
        val total = store.getInt(KEY_RATINGS_TOTAL, 0)
        if (total == 0) return null
        val correct = store.getInt(KEY_RATINGS_CORRECT, 0)
        return ((correct.toDouble() / total.toDouble()) * 100).toInt().coerceIn(0, 100)
    }

    fun getWeeklyReviews(timestamp: Long = System.currentTimeMillis()): List<DailyReviewStat> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val todayIso = formatDateIso(timestamp)
        val dayLabels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

        return (0..6).map { dayOffset ->
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, dayOffset)
            }
            val dateIso = formatDateIso(dayCal.timeInMillis)
            val count = store.getInt(reviewCountKey(dateIso), 0)
            DailyReviewStat(
                dayOfWeekLabel = dayLabels[dayOffset],
                dateIso = dateIso,
                count = count,
                isToday = dateIso == todayIso,
            )
        }
    }

    fun getMonthlyDailyReviews(timestamp: Long = System.currentTimeMillis()): List<DailyReviewStat> {
        val todayIso = formatDateIso(timestamp)
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..maxDays).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val dateIso = formatDateIso(cal.timeInMillis)
            DailyReviewStat(
                dayOfWeekLabel = day.toString(),
                dateIso = dateIso,
                count = store.getInt(reviewCountKey(dateIso), 0),
                isToday = dateIso == todayIso,
            )
        }
    }

    fun getMonthlyReviewsTotal(timestamp: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        var sum = 0
        for (day in 1..maxDays) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            val dateIso = formatDateIso(cal.timeInMillis)
            sum += store.getInt(reviewCountKey(dateIso), 0)
        }
        return sum
    }

    companion object {
        private const val KEY_LAST_STUDY_DATE = "last_study_date"
        private const val KEY_CURRENT_STREAK = "current_streak"
        private const val KEY_RATINGS_TOTAL = "ratings_total"
        private const val KEY_RATINGS_CORRECT = "ratings_correct"

        fun reviewCountKey(dateIso: String) = "reviews_$dateIso"

        fun formatDateIso(timestamp: Long): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Date(timestamp))
        }

        fun isConsecutiveDay(previousIso: String, currentIso: String): Boolean {
            return try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val prevDate = sdf.parse(previousIso) ?: return false
                val currDate = sdf.parse(currentIso) ?: return false
                val cal = Calendar.getInstance().apply {
                    time = prevDate
                    add(Calendar.DAY_OF_MONTH, 1)
                }
                sdf.format(cal.time) == currentIso
            } catch (_: Exception) {
                false
            }
        }
    }
}
