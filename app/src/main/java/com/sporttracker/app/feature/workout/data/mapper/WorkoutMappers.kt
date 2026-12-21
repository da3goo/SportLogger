package com.sporttracker.app.feature.workout.data.mapper

import com.sporttracker.app.core.database.dao.WorkoutExerciseLogWithSets
import com.sporttracker.app.core.database.dao.WorkoutSessionWithDetails
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutSessionStatus
import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog

fun WorkoutSessionWithDetails.toDomain(
    lastWeightsByExerciseId: Map<Long, Double> = emptyMap(),
    lastRepsByExerciseId: Map<Long, Int> = emptyMap(),
    lastDistanceByExerciseId: Map<Long, Float> = emptyMap(),
    lastDurationByExerciseId: Map<Long, Int> = emptyMap(),
): WorkoutSession = WorkoutSession(
    id = session.id,
    programId = session.programId,
    planId = session.planId,
    programName = session.programNameSnapshot,
    planName = session.planNameSnapshot,
    startedAtMillis = session.startedAtMillis,
    finishedAtMillis = session.finishedAtMillis,
    totalDurationSeconds = session.totalDurationSeconds,
    workoutDate = session.workoutDate,
    status = session.status.toDomain(),
    note = session.note,
    exerciseLogs = exerciseLogs
        .sortedBy { it.exerciseLog.orderIndex }
        .map { logWithSets ->
            val exId = logWithSets.exerciseLog.exerciseId
            logWithSets.toDomain(
                suggestedWeightKg = exId?.let { lastWeightsByExerciseId[it] },
                suggestedReps = exId?.let { lastRepsByExerciseId[it] },
                suggestedDistanceKm = exId?.let { lastDistanceByExerciseId[it] },
                suggestedDurationSeconds = exId?.let { lastDurationByExerciseId[it] },
            )
        },
)

fun WorkoutExerciseLogWithSets.toDomain(
    suggestedWeightKg: Double? = null,
    suggestedReps: Int? = null,
    suggestedDistanceKm: Float? = null,
    suggestedDurationSeconds: Int? = null,
): WorkoutExerciseLog = WorkoutExerciseLog(
    id = exerciseLog.id,
    sessionId = exerciseLog.sessionId,
    exerciseId = exerciseLog.exerciseId,
    name = exerciseLog.exerciseNameSnapshot,
    exerciseType = exerciseLog.exerciseTypeSnapshot.toDomain(),
    orderIndex = exerciseLog.orderIndex,
    targetSets = exerciseLog.targetSetsSnapshot,
    targetDurationSeconds = exerciseLog.targetDurationSecondsSnapshot,
    restSeconds = exerciseLog.restSecondsSnapshot,
    description = exerciseLog.description,
    suggestedWeightKg = suggestedWeightKg,
    suggestedReps = suggestedReps,
    suggestedDistanceKm = suggestedDistanceKm,
    suggestedDurationSeconds = suggestedDurationSeconds,
    sets = sets
        .sortedBy { it.setNumber }
        .map { it.toDomain() },
)

fun WorkoutSetLogEntity.toDomain(): WorkoutSetLog = WorkoutSetLog(
    id = id,
    exerciseLogId = exerciseLogId,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    durationSeconds = durationSeconds,
    distanceKm = distanceKm,
    completedAtMillis = completedAtMillis,
    isCompleted = isCompleted,
)

fun WorkoutSetLog.toEntity(): WorkoutSetLogEntity = WorkoutSetLogEntity(
    id = id,
    exerciseLogId = exerciseLogId,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    durationSeconds = durationSeconds,
    distanceKm = distanceKm,
    completedAtMillis = completedAtMillis,
    isCompleted = isCompleted,
)

fun SessionStatus.toDomain(): WorkoutSessionStatus = when (this) {
    SessionStatus.IN_PROGRESS -> WorkoutSessionStatus.IN_PROGRESS
    SessionStatus.COMPLETED -> WorkoutSessionStatus.COMPLETED
    SessionStatus.CANCELLED -> WorkoutSessionStatus.CANCELLED
}

fun ExerciseType.toDomain(): WorkoutExerciseType = when (this) {
    ExerciseType.WEIGHT_REPS -> WorkoutExerciseType.WEIGHT_REPS
    ExerciseType.TIMER -> WorkoutExerciseType.TIMER
    ExerciseType.DISTANCE -> WorkoutExerciseType.DISTANCE
}
