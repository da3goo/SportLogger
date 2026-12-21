package com.sporttracker.app.feature.stats.ui.analytics

import com.sporttracker.app.core.database.dao.normalizeExerciseName
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseHistoryPoint
import com.sporttracker.app.feature.stats.domain.model.StatsSetItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ExerciseAnalyticsModelsTest {

    @Test
    fun `normalizeExerciseName trims lowercases and normalizes yo to ye`() {
        assertEquals("жим лежа", normalizeExerciseName("  Жим лёжа  "))
        assertEquals("жим лежа", normalizeExerciseName("жим лежа"))
        assertEquals("подъем на бицепс", normalizeExerciseName("Подъём на Бицепс"))
    }

    @Test
    fun `aggregateWeeklyPoints groups workouts by ISO Monday`() {
        val monday = LocalDate.of(2026, 12, 14) // Monday
        val wednesday = LocalDate.of(2026, 12, 16)
        val nextMonday = LocalDate.of(2026, 12, 21)

        val points = listOf(
            samplePoint(sessionId = 1L, date = monday.toString(), maxWeight = 80.0, reps = 18, volume = 1440.0),
            samplePoint(sessionId = 2L, date = wednesday.toString(), maxWeight = 85.0, reps = 15, volume = 1275.0),
            samplePoint(sessionId = 3L, date = nextMonday.toString(), maxWeight = 90.0, reps = 12, volume = 1080.0),
        )

        val weekly = aggregateWeeklyPoints(points)
        assertEquals(2, weekly.size)

        assertEquals(monday, weekly[0].weekStart)
        assertEquals(2, weekly[0].workoutsCount)
        assertEquals(85.0, weekly[0].maxWeightKg, 0.01)
        assertEquals(33, weekly[0].totalReps)
        assertEquals(2715.0, weekly[0].volumeKg, 0.01)

        assertEquals(nextMonday, weekly[1].weekStart)
        assertEquals(1, weekly[1].workoutsCount)
        assertEquals(90.0, weekly[1].maxWeightKg, 0.01)
    }

    @Test
    fun `filterPointsByPeriod filters four weeks and three months`() {
        val today = LocalDate.of(2026, 12, 16)
        val points = listOf(
            samplePoint(sessionId = 1L, date = "2026-08-01"),
            samplePoint(sessionId = 2L, date = "2026-10-15"),
            samplePoint(sessionId = 3L, date = "2026-12-01"),
        )

        assertEquals(1, filterPointsByPeriod(points, ProgressPeriodFilter.FOUR_WEEKS, today).size)
        assertEquals(2, filterPointsByPeriod(points, ProgressPeriodFilter.THREE_MONTHS, today).size)
        assertEquals(3, filterPointsByPeriod(points, ProgressPeriodFilter.SIX_MONTHS, today).size)
        assertEquals(3, filterPointsByPeriod(points, ProgressPeriodFilter.ALL, today).size)
    }

    @Test
    fun `estimatePoint1RmKg uses Epley formula for multi-rep sets`() {
        val point = samplePoint(
            sessionId = 1L,
            date = "2026-12-16",
            sets = listOf(
                StatsSetItem(id = 1L, setNumber = 1, weightKg = 100.0, reps = 1, durationSeconds = null, distanceKm = null, isCompleted = true),
                StatsSetItem(id = 2L, setNumber = 2, weightKg = 90.0, reps = 10, durationSeconds = null, distanceKm = null, isCompleted = true),
            ),
        )
        // 90 * (1 + 10 / 30) = 120.0
        assertEquals(120.0, estimatePoint1RmKg(point), 0.01)
    }

    private fun samplePoint(
        sessionId: Long,
        date: String,
        maxWeight: Double = 80.0,
        reps: Int = 10,
        volume: Double = 800.0,
        sets: List<StatsSetItem> = emptyList(),
    ): StatsExerciseHistoryPoint = StatsExerciseHistoryPoint(
        sessionId = sessionId,
        workoutDate = date,
        startedAtMillis = 1_700_000_000_000L + sessionId,
        programName = "Силовая",
        planName = "План А",
        maxWeightKg = maxWeight,
        volumeKg = volume,
        totalReps = reps,
        totalDistanceKm = 0f,
        totalDurationSeconds = 0,
        bestSetDurationSeconds = 0,
        completedSets = sets,
    )
}
