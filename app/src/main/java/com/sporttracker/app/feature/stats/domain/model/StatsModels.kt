package com.sporttracker.app.feature.stats.domain.model

enum class StatsExerciseType {
    WEIGHT_REPS,
    TIMER,
    DISTANCE,
}

data class StatsExerciseDelta(
    val label: String,
    val isPositive: Boolean?,
)

data class StatsSetItem(
    val id: Long,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int? = null,
    val durationSeconds: Int?,
    val distanceKm: Float? = null,
    val isCompleted: Boolean,
)

data class StatsExerciseDetail(
    val id: Long,
    val exerciseId: Long? = null,
    val name: String,
    val exerciseType: StatsExerciseType,
    val orderIndex: Int,
    val targetSets: Int,
    val targetDurationSeconds: Int?,
    val sets: List<StatsSetItem>,
    val deltaFromPrevious: StatsExerciseDelta? = null,
)

data class WorkoutHistoryItem(
    val sessionId: Long,
    val programName: String,
    val planName: String,
    val workoutDate: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long?,
    val totalDurationSeconds: Long,
    val completedExercisesCount: Int,
    val totalExercisesCount: Int,
    val completedSetsCount: Int,
    val totalSetsCount: Int,
    val totalVolumeKg: Double,
    val note: String? = null,
)

data class WorkoutHistoryDetail(
    val sessionId: Long,
    val programName: String,
    val planName: String,
    val workoutDate: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long?,
    val totalDurationSeconds: Long,
    val completedExercisesCount: Int,
    val totalExercisesCount: Int,
    val completedSetsCount: Int,
    val totalSetsCount: Int,
    val totalVolumeKg: Double,
    val note: String? = null,
    val exercises: List<StatsExerciseDetail>,
)

data class StatsExerciseHistoryPoint(
    val sessionId: Long,
    val workoutDate: String,
    val startedAtMillis: Long,
    val programName: String,
    val planName: String,
    val maxWeightKg: Double,
    val volumeKg: Double,
    val totalReps: Int,
    val totalDistanceKm: Float,
    val totalDurationSeconds: Int,
    val bestSetDurationSeconds: Int,
    val completedSets: List<StatsSetItem>,
)

data class StatsExerciseProgress(
    val key: String,
    val name: String,
    val exerciseType: StatsExerciseType,
    val points: List<StatsExerciseHistoryPoint>,
    val maxWeightPrKg: Double,
    val maxVolumePrKg: Double,
    val maxDistancePrKm: Float,
    val totalDistanceAllTimeKm: Float,
    val bestDurationPrSeconds: Int,
    val latestDelta: StatsExerciseDelta?,
)
