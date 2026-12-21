package com.sporttracker.app.feature.stats.ui.analytics

import com.sporttracker.app.feature.stats.domain.model.StatsExerciseHistoryPoint
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.ui.parseWorkoutLocalDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.max

enum class ExerciseChartMode(val label: String) {
    BY_WEEK("По неделям"),
    BY_WORKOUT("По тренировкам"),
}

enum class ProgressPeriodFilter(val label: String) {
    FOUR_WEEKS("4 нед"),
    THREE_MONTHS("3 мес"),
    SIX_MONTHS("6 мес"),
    ALL("Всё время"),
}

enum class ProgressChartMetric(val label: String) {
    MAX_WEIGHT("Макс. вес"),
    REPS("Повторения"),
    VOLUME("Объём"),
    ONE_RM("1ПМ"),
    DISTANCE("Дистанция (км)"),
    DURATION("Время"),
}

data class WeeklyProgressPoint(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val workoutsCount: Int,
    val maxWeightKg: Double,
    val totalReps: Int,
    val volumeKg: Double,
    val estimated1RmKg: Double,
    val totalDistanceKm: Float,
    val totalDurationSeconds: Int,
    val bestSetDurationSeconds: Int,
) {
    val id: String get() = "week:$weekStart"
}

private val weekDateFormatter = DateTimeFormatter.ofPattern("d.MM", Locale.forLanguageTag("ru-RU"))

internal fun formatWeekRangeLabel(weekStart: LocalDate, weekEnd: LocalDate): String =
    "${weekStart.format(weekDateFormatter)} – ${weekEnd.format(weekDateFormatter)}"

internal fun formatWeekShortLabel(weekStart: LocalDate): String =
    weekStart.format(weekDateFormatter)

internal fun defaultMetricForType(type: StatsExerciseType): ProgressChartMetric = when (type) {
    StatsExerciseType.WEIGHT_REPS -> ProgressChartMetric.MAX_WEIGHT
    StatsExerciseType.DISTANCE -> ProgressChartMetric.DISTANCE
    StatsExerciseType.TIMER -> ProgressChartMetric.DURATION
}

internal fun availableMetricsForType(type: StatsExerciseType): List<ProgressChartMetric> = when (type) {
    StatsExerciseType.WEIGHT_REPS -> listOf(
        ProgressChartMetric.MAX_WEIGHT,
        ProgressChartMetric.REPS,
        ProgressChartMetric.VOLUME,
        ProgressChartMetric.ONE_RM,
    )
    StatsExerciseType.DISTANCE -> listOf(
        ProgressChartMetric.DISTANCE,
        ProgressChartMetric.DURATION,
    )
    StatsExerciseType.TIMER -> listOf(ProgressChartMetric.DURATION)
}

internal fun filterPointsByPeriod(
    points: List<StatsExerciseHistoryPoint>,
    period: ProgressPeriodFilter,
    today: LocalDate = LocalDate.now(),
): List<StatsExerciseHistoryPoint> {
    val periodStart = when (period) {
        ProgressPeriodFilter.FOUR_WEEKS -> today.minusWeeks(4)
        ProgressPeriodFilter.THREE_MONTHS -> today.minusMonths(3)
        ProgressPeriodFilter.SIX_MONTHS -> today.minusMonths(6)
        ProgressPeriodFilter.ALL -> null
    } ?: return points

    return points.filter { pt ->
        !parseWorkoutLocalDate(pt.workoutDate, pt.startedAtMillis).isBefore(periodStart)
    }
}

internal fun estimatePoint1RmKg(point: StatsExerciseHistoryPoint): Double {
    var best = 0.0
    for (set in point.completedSets) {
        val weight = set.weightKg ?: continue
        if (weight <= 0.0) continue
        val reps = (set.reps ?: 1).coerceAtLeast(1)
        val epley = if (reps == 1) weight else weight * (1.0 + reps / 30.0)
        best = max(best, epley)
    }
    return best
}

internal fun aggregateWeeklyPoints(
    points: List<StatsExerciseHistoryPoint>,
): List<WeeklyProgressPoint> {
    if (points.isEmpty()) return emptyList()
    val grouped = linkedMapOf<LocalDate, MutableList<StatsExerciseHistoryPoint>>()
    for (point in points) {
        val date = parseWorkoutLocalDate(point.workoutDate, point.startedAtMillis)
        val weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        grouped.getOrPut(weekStart) { mutableListOf() }.add(point)
    }
    return grouped.entries
        .sortedBy { it.key }
        .map { (weekStart, weekPoints) ->
            WeeklyProgressPoint(
                weekStart = weekStart,
                weekEnd = weekStart.plusDays(6),
                workoutsCount = weekPoints.size,
                maxWeightKg = weekPoints.maxOf { it.maxWeightKg },
                totalReps = weekPoints.sumOf { it.totalReps },
                volumeKg = weekPoints.sumOf { it.volumeKg },
                estimated1RmKg = weekPoints.maxOf { estimatePoint1RmKg(it) },
                totalDistanceKm = weekPoints.fold(0f) { acc, pt -> acc + pt.totalDistanceKm },
                totalDurationSeconds = weekPoints.sumOf { it.totalDurationSeconds },
                bestSetDurationSeconds = weekPoints.maxOf { it.bestSetDurationSeconds },
            )
        }
}
