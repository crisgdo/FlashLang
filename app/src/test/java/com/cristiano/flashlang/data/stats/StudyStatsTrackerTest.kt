package com.cristiano.flashlang.data.stats

import com.cristiano.flashlang.data.scheduler.ReviewRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StudyStatsTrackerTest {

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

    @Test
    fun recordReview_incrementsDailyCountAndCalculatesRetention() {
        val store = InMemoryStudyStatsStore()
        val tracker = StudyStatsTracker(store)
        val now = 1731672000000L // arbitrary fixed date

        tracker.recordReview(ReviewRating.GOOD, timestamp = now)
        tracker.recordReview(ReviewRating.EASY, timestamp = now)
        tracker.recordReview(ReviewRating.AGAIN, timestamp = now)
        tracker.recordReview(ReviewRating.HARD, timestamp = now)

        assertEquals(4, tracker.getReviewedToday(timestamp = now))
        // 2 success (GOOD, EASY) out of 4 = 50%
        assertEquals(50, tracker.getRetentionRate())
    }

    @Test
    fun streak_incrementsOnConsecutiveDaysAndKeepsOnSameDay() {
        val store = InMemoryStudyStatsStore()
        val tracker = StudyStatsTracker(store)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 10, 0, 0)
        }
        val day1 = cal.timeInMillis

        tracker.recordReview(ReviewRating.GOOD, timestamp = day1)
        assertEquals(1, tracker.getStreakDays(timestamp = day1))

        // Same day second review
        tracker.recordReview(ReviewRating.EASY, timestamp = day1 + 1000)
        assertEquals(1, tracker.getStreakDays(timestamp = day1))

        // Day 2
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val day2 = cal.timeInMillis
        tracker.recordReview(ReviewRating.GOOD, timestamp = day2)
        assertEquals(2, tracker.getStreakDays(timestamp = day2))

        // Day 3
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val day3 = cal.timeInMillis
        tracker.recordReview(ReviewRating.GOOD, timestamp = day3)
        assertEquals(3, tracker.getStreakDays(timestamp = day3))

        // Gap of 2 days -> Day 6
        cal.add(Calendar.DAY_OF_MONTH, 3)
        val day6 = cal.timeInMillis
        // Before studying on day 6, streak is broken
        assertEquals(0, tracker.getStreakDays(timestamp = day6))

        // Studying on day 6 restarts streak at 1
        tracker.recordReview(ReviewRating.GOOD, timestamp = day6)
        assertEquals(1, tracker.getStreakDays(timestamp = day6))
    }

    @Test
    fun weeklyReviews_returnsSevenDaysWithTodayMarked() {
        val store = InMemoryStudyStatsStore()
        val tracker = StudyStatsTracker(store)
        val now = System.currentTimeMillis()

        tracker.recordReview(ReviewRating.GOOD, timestamp = now)
        val weekly = tracker.getWeeklyReviews(timestamp = now)

        assertEquals(7, weekly.size)
        assertEquals(listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"), weekly.map { it.dayOfWeekLabel })
        val todayItem = weekly.first { it.isToday }
        assertEquals(1, todayItem.count)
        assertTrue(todayItem.isToday)
    }

    @Test
    fun monthlyDailyReviews_returnsEveryDayOfMonthWithTodayMarked() {
        val store = InMemoryStudyStatsStore()
        val tracker = StudyStatsTracker(store)
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 14, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day14 = cal.timeInMillis
        tracker.recordReview(ReviewRating.GOOD, timestamp = day14)
        tracker.recordReview(ReviewRating.EASY, timestamp = day14)

        val monthly = tracker.getMonthlyDailyReviews(timestamp = day14)
        assertEquals(30, monthly.size)
        assertEquals("1", monthly.first().dayOfWeekLabel)
        assertEquals("30", monthly.last().dayOfWeekLabel)
        val today = monthly.first { it.isToday }
        assertEquals("14", today.dayOfWeekLabel)
        assertEquals(2, today.count)
    }

    @Test
    fun isConsecutiveDay_verifiesDatesProperly() {
        assertTrue(StudyStatsTracker.isConsecutiveDay("2026-11-14", "2026-11-15"))
        assertTrue(StudyStatsTracker.isConsecutiveDay("2026-10-31", "2026-11-01"))
        assertFalse(StudyStatsTracker.isConsecutiveDay("2026-11-13", "2026-11-15"))
        assertFalse(StudyStatsTracker.isConsecutiveDay("2026-11-15", "2026-11-14"))
    }
}
