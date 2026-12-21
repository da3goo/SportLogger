package com.sporttracker.app.feature.stats.data.mapper

import com.sporttracker.app.core.database.dao.WorkoutExerciseLogWithSets
import com.sporttracker.app.core.database.dao.WorkoutSessionWithDetails
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseDetail
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.domain.model.StatsSetItem
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryDetail
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryItem

fun WorkoutSessionWithDetails.toHistoryItem(): WorkoutHistoryItem {
    val totalExercises = exerciseLogs.size
    val completedExercises = exerciseLogs.count { ex -> ex.sets.any { it.isCompleted } }
    val totalSets = exerciseLogs.sumOf { it.sets.size }
    val completedSets = exerciseLogs.sumOf { ex -> ex.sets.count { it.isCompleted } }
    val totalVolume = computeTotalVolumeKg(exerciseLogs)

    return WorkoutHistoryItem(
        sessionId = session.id,
        programName = session.programNameSnapshot,
        planName = session.planNameSnapshot,
        workoutDate = session.workoutDate,
        startedAtMillis = session.startedAtMillis,
        finishedAtMillis = session.finishedAtMillis,
        totalDurationSeconds = session.totalDurationSeconds,
        completedExercisesCount = completedExercises,
        totalExercisesCount = totalExercises,
        completedSetsCount = completedSets,
        totalSetsCount = totalSets,
        totalVolumeKg = totalVolume,
        note = session.note,
    )
}

fun WorkoutSessionWithDetails.toHistoryDetail(): WorkoutHistoryDetail {
    val sortedExercises = exerciseLogs
        .sortedBy { it.exerciseLog.orderIndex }
        .map { it.toDomain() }
    val totalExercises = sortedExercises.size
    val completedExercises = sortedExercises.count { ex -> ex.sets.any { it.isCompleted } }
    val totalSets = sortedExercises.sumOf { it.sets.size }
    val completedSets = sortedExercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
    val totalVolume = computeTotalVolumeKg(exerciseLogs)

    return WorkoutHistoryDetail(
        sessionId = session.id,
        programName = session.programNameSnapshot,
        planName = session.planNameSnapshot,
        workoutDate = session.workoutDate,
        startedAtMillis = session.startedAtMillis,
        finishedAtMillis = session.finishedAtMillis,
        totalDurationSeconds = session.totalDurationSeconds,
        completedExercisesCount = completedExercises,
        totalExercisesCount = totalExercises,
        completedSetsCount = completedSets,
        totalSetsCount = totalSets,
        totalVolumeKg = totalVolume,
        note = session.note,
        exercises = sortedExercises,
    )
}

fun WorkoutExerciseLogWithSets.toDomain(): StatsExerciseDetail = StatsExerciseDetail(
    id = exerciseLog.id,
    exerciseId = exerciseLog.exerciseId,
    name = exerciseLog.exerciseNameSnapshot,
    exerciseType = exerciseLog.exerciseTypeSnapshot.toStatsType(),
    orderIndex = exerciseLog.orderIndex,
    targetSets = exerciseLog.targetSetsSnapshot,
    targetDurationSeconds = exerciseLog.targetDurationSecondsSnapshot,
    sets = sets
        .sortedBy { it.setNumber }
        .map { it.toDomain() },
)

fun WorkoutSetLogEntity.toDomain(): StatsSetItem = StatsSetItem(
    id = id,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    durationSeconds = durationSeconds,
    distanceKm = distanceKm,
    isCompleted = isCompleted,
)

private fun ExerciseType.toStatsType(): StatsExerciseType = when (this) {
    ExerciseType.WEIGHT_REPS -> StatsExerciseType.WEIGHT_REPS
    ExerciseType.TIMER -> StatsExerciseType.TIMER
    ExerciseType.DISTANCE -> StatsExerciseType.DISTANCE
}

private fun computeTotalVolumeKg(exerciseLogs: List<WorkoutExerciseLogWithSets>): Double =
    exerciseLogs
        .filter { it.exerciseLog.exerciseTypeSnapshot == ExerciseType.WEIGHT_REPS }
        .flatMap { it.sets }
        .filter { it.isCompleted && it.weightKg != null }
        .sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 1) }
