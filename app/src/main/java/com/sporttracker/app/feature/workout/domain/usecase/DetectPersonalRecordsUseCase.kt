package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.math.abs

class DetectPersonalRecordsUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) {
    suspend operator fun invoke(session: WorkoutSession): Set<Long> {
        val currentTimestamp = session.finishedAtMillis ?: session.startedAtMillis
        val previousSessions = workoutRepository.observeCompletedSessions()
            .first()
            .filter { past ->
                past.id != session.id &&
                    (past.finishedAtMillis ?: past.startedAtMillis) <= currentTimestamp
            }

        return detectPersonalRecords(session, previousSessions)
    }

    fun detectPersonalRecords(
        session: WorkoutSession,
        previousSessions: List<WorkoutSession>,
    ): Set<Long> {
        return session.exerciseLogs
            .filter { exercise -> isNewPersonalRecord(exercise, previousSessions) }
            .map { it.id }
            .toSet()
    }

    private fun isNewPersonalRecord(
        exercise: WorkoutExerciseLog,
        previousSessions: List<WorkoutSession>,
    ): Boolean {
        val todaySets = exercise.sets.filter { it.isCompleted }
        if (todaySets.isEmpty()) return false

        val previousSets = previousSessions.flatMap { pastSession ->
            pastSession.exerciseLogs
                .filter { pastLog -> matchesExercise(exercise, pastLog) }
                .flatMap { it.sets }
                .filter { it.isCompleted }
        }
        if (previousSets.isEmpty()) return false

        return when (exercise.exerciseType) {
            WorkoutExerciseType.WEIGHT_REPS -> {
                val todayMaxWeight = todaySets.mapNotNull { it.weightKg }.maxOrNull()
                val prevMaxWeight = previousSets.mapNotNull { it.weightKg }.maxOrNull()
                val weightPr = todayMaxWeight != null &&
                    prevMaxWeight != null &&
                    todayMaxWeight > prevMaxWeight + EPSILON

                val todayMax1Rm = todaySets.mapNotNull { set ->
                    epley1Rm(set.weightKg, set.reps)
                }.maxOrNull()
                val prevMax1Rm = previousSets.mapNotNull { set ->
                    epley1Rm(set.weightKg, set.reps)
                }.maxOrNull()
                val oneRmPr = todayMax1Rm != null &&
                    prevMax1Rm != null &&
                    todayMax1Rm > prevMax1Rm + EPSILON

                weightPr || oneRmPr
            }

            WorkoutExerciseType.DISTANCE -> {
                val todayMaxDist = todaySets.mapNotNull { it.distanceKm }.filter { it > 0f }.maxOrNull()
                val prevMaxDist = previousSets.mapNotNull { it.distanceKm }.filter { it > 0f }.maxOrNull()
                if (todayMaxDist == null || prevMaxDist == null) return false

                if (todayMaxDist > prevMaxDist + FLOAT_EPSILON) {
                    return true
                }

                if (abs(todayMaxDist - prevMaxDist) <= FLOAT_EPSILON) {
                    val todayBestTime = todaySets
                        .filter { (it.distanceKm ?: 0f) >= prevMaxDist - FLOAT_EPSILON }
                        .mapNotNull { it.durationSeconds }
                        .filter { it > 0 }
                        .minOrNull()
                    val prevBestTime = previousSets
                        .filter { (it.distanceKm ?: 0f) >= prevMaxDist - FLOAT_EPSILON }
                        .mapNotNull { it.durationSeconds }
                        .filter { it > 0 }
                        .minOrNull()
                    return todayBestTime != null && prevBestTime != null && todayBestTime < prevBestTime
                }
                false
            }

            WorkoutExerciseType.TIMER -> {
                val todayMaxDuration = todaySets.mapNotNull { it.durationSeconds }.filter { it > 0 }.maxOrNull()
                val prevMaxDuration = previousSets.mapNotNull { it.durationSeconds }.filter { it > 0 }.maxOrNull()
                todayMaxDuration != null && prevMaxDuration != null && todayMaxDuration > prevMaxDuration
            }
        }
    }

    private fun epley1Rm(weightKg: Double?, reps: Int?): Double? {
        if (weightKg == null || reps == null || weightKg <= 0.0 || reps <= 0) return null
        return weightKg * (1f + reps / 30f)
    }

    private fun matchesExercise(
        target: WorkoutExerciseLog,
        candidate: WorkoutExerciseLog,
    ): Boolean {
        if (target.exerciseId != null && candidate.exerciseId != null) {
            return target.exerciseId == candidate.exerciseId
        }
        return target.name.equals(candidate.name, ignoreCase = true)
    }

    private companion object {
        const val EPSILON = 0.001
        const val FLOAT_EPSILON = 0.001f
    }
}
