package ru.mathscroller.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class StudyStatsTest {

    private val day = 1000L

    @Test
    fun `first correct answer starts streak`() {
        val stats = applyCheck(StudyStats(), "t1", correct = true, todayEpochDay = day)

        assertEquals(1, stats.checks)
        assertEquals(1, stats.correct)
        assertEquals(setOf("t1"), stats.solvedTaskIds)
        assertEquals(1, stats.streakDays)
        assertEquals(1, stats.bestStreakDays)
        assertEquals(day, stats.lastActiveDay)
    }

    @Test
    fun `same day answers do not grow streak`() {
        val stats = applyCheck(
            applyCheck(StudyStats(), "t1", correct = true, todayEpochDay = day),
            "t2",
            correct = true,
            todayEpochDay = day,
        )

        assertEquals(2, stats.checks)
        assertEquals(setOf("t1", "t2"), stats.solvedTaskIds)
        assertEquals(1, stats.streakDays)
    }

    @Test
    fun `consecutive days extend streak`() {
        val stats = applyCheck(
            applyCheck(StudyStats(), "t1", correct = true, todayEpochDay = day),
            "t2",
            correct = true,
            todayEpochDay = day + 1,
        )

        assertEquals(2, stats.streakDays)
        assertEquals(2, stats.bestStreakDays)
        assertEquals(day + 1, stats.lastActiveDay)
    }

    @Test
    fun `missed day restarts streak`() {
        val stats = applyCheck(
            applyCheck(StudyStats(), "t1", correct = true, todayEpochDay = day),
            "t2",
            correct = true,
            todayEpochDay = day + 5,
        )

        assertEquals(1, stats.streakDays)
        assertEquals(1, stats.bestStreakDays)
    }

    @Test
    fun `wrong answer does not touch streak or solved`() {
        val base = applyCheck(StudyStats(), "t1", correct = true, todayEpochDay = day)
        val stats = applyCheck(base, "t2", correct = false, todayEpochDay = day)

        assertEquals(2, stats.checks)
        assertEquals(1, stats.correct)
        assertEquals(setOf("t1"), stats.solvedTaskIds)
        assertEquals(1, stats.streakDays)
        assertEquals(day, stats.lastActiveDay)
    }

    @Test
    fun `accuracy is computed from checks`() {
        val stats = StudyStats(checks = 8, correct = 6)
        assertEquals(75, stats.accuracyPercent)
        assertEquals(0, StudyStats().accuracyPercent)
    }

    @Test
    fun `correct answers accumulate in daily activity`() {
        val stats = applyCheck(
            applyCheck(StudyStats(), "t1", correct = true, todayEpochDay = day),
            "t2",
            correct = true,
            todayEpochDay = day,
        )

        assertEquals(mapOf(day to 2), stats.activity)
    }

    @Test
    fun `wrong answers do not enter activity`() {
        val stats = applyCheck(StudyStats(), "t1", correct = false, todayEpochDay = day)

        assertEquals(emptyMap<Long, Int>(), stats.activity)
    }
}
