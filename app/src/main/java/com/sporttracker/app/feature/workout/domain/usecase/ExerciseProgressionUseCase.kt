package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.core.ui.components.formatDistanceKm
import com.sporttracker.app.core.ui.components.formatDistanceResult
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.math.roundToInt

enum class ProgressionHintTone {
    STEP_UP,
    TARGET,
}

data class ProgressionHint(
    val text: String,
    val tone: ProgressionHintTone,
)

class ExerciseProgressionUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) {
    suspend operator fun invoke(session: WorkoutSession): Map<Long, ProgressionHint> {
        val completedSessions = workoutRepository.observeCompletedSessions()
            .first()
            .filter { it.id != session.id }
            .sortedByDescending { it.finishedAtMillis ?: it.startedAtMillis }

        return session.exerciseLogs.mapNotNull { exercise ->
            calculateHint(exercise, completedSessions)?.let { hint ->
                exercise.id to hint
            }
        }.toMap()
    }

    fun calculateHint(
        exercise: WorkoutExerciseLog,
        completedSessionsSortedDesc: List<WorkoutSession>,
    ): ProgressionHint? {
        val historyLogs = completedSessionsSortedDesc.mapNotNull { pastSession ->
            pastSession.exerciseLogs.firstOrNull { pastLog ->
                matchesExercise(exercise, pastLog) && pastLog.sets.any { it.isCompleted }
            }
        }.take(2)

        if (historyLogs.isEmpty()) return null

        val lastLog = historyLogs[0]
        val prevLog = historyLogs.getOrNull(1)

        return when (exercise.exerciseType) {
            WorkoutExerciseType.WEIGHT_REPS -> calculateWeightRepsHint(lastLog, prevLog)
            WorkoutExerciseType.DISTANCE -> calculateDistanceHint(lastLog, prevLog)
            WorkoutExerciseType.TIMER -> calculateTimerHint(lastLog)
        }
    }

    private fun calculateWeightRepsHint(
        lastLog: WorkoutExerciseLog,
        prevLog: WorkoutExerciseLog?,
    ): ProgressionHint? {
        val lastSets = lastLog.sets.filter { it.isCompleted }.sortedBy { it.setNumber }
        if (lastSets.isEmpty()) return null

        val lastWeight = lastSets.mapNotNull { it.weightKg }.maxOrNull() ?: 0.0
        val plannedCount = lastLog.targetSets.coerceAtLeast(1)
        val lastCompletedAllPlanned = lastSets.size >= plannedCount

        val prevSets = prevLog?.sets?.filter { it.isCompleted }?.sortedBy { it.setNumber }.orEmpty()
        val prevPlannedCount = prevLog?.targetSets?.coerceAtLeast(1) ?: 0
        val prevWeight = prevSets.mapNotNull { it.weightKg }.maxOrNull() ?: 0.0

        val twoWorkoutsHighReps = prevLog != null &&
            lastCompletedAllPlanned &&
            prevSets.size >= prevPlannedCount &&
            lastSets.all { (it.reps ?: 0) >= HIGH_REPS_THRESHOLD } &&
            prevSets.all { (it.reps ?: 0) >= HIGH_REPS_THRESHOLD }

        val matchedOrBeatPreviousInAllPlannedSets = prevLog != null &&
            lastCompletedAllPlanned &&
            prevSets.size >= plannedCount &&
            lastWeight >= prevWeight &&
            (0 until plannedCount).all { idx ->
                val lastReps = lastSets[idx].reps ?: 0
                val prevReps = prevSets[idx].reps ?: 0
                lastReps > 0 && lastReps >= prevReps
            }

        if (twoWorkoutsHighReps || matchedOrBeatPreviousInAllPlannedSets) {
            val nextWeight = lastWeight + WEIGHT_INCREMENT_KG
            return ProgressionHint(
                text = "Совет: попробуй +${formatWeightKg(WEIGHT_INCREMENT_KG)} кг (${formatWeightKg(nextWeight)} кг)",
                tone = ProgressionHintTone.STEP_UP,
            )
        }

        val bestLastReps = lastSets.mapNotNull { it.reps }.maxOrNull()
        if (bestLastReps != null && bestLastReps > 0) {
            val targetReps = bestLastReps + 1
            return ProgressionHint(
                text = "Цель: +1 повт. (сделать $targetReps)",
                tone = ProgressionHintTone.TARGET,
            )
        }

        return null
    }

    private fun calculateDistanceHint(
        lastLog: WorkoutExerciseLog,
        prevLog: WorkoutExerciseLog?,
    ): ProgressionHint? {
        val lastSets = lastLog.sets.filter { it.isCompleted }
        val bestLastSet = lastSets
            .filter { (it.distanceKm ?: 0f) > 0f }
            .maxByOrNull { it.distanceKm ?: 0f }
            ?: return null
        val lastDist = bestLastSet.distanceKm ?: return null

        val prevDist = prevLog?.sets
            ?.filter { it.isCompleted }
            ?.mapNotNull { it.distanceKm }
            ?.filter { it > 0f }
            ?.maxOrNull()

        if (prevDist != null && lastDist >= prevDist) {
            val fivePercentRounded = ((lastDist * 0.05f) * 10f).roundToInt() / 10f
            val increment = maxOf(MIN_DISTANCE_INCREMENT_KM, fivePercentRounded)
            val targetDist = lastDist + increment
            return ProgressionHint(
                text = "Совет: попробуй +${formatDistanceKm(increment)} км (${formatDistanceKm(targetDist)} км)",
                tone = ProgressionHintTone.STEP_UP,
            )
        }

        return ProgressionHint(
            text = "Ориентир: ${formatDistanceResult(lastDist, bestLastSet.durationSeconds)}",
            tone = ProgressionHintTone.TARGET,
        )
    }

    private fun calculateTimerHint(lastLog: WorkoutExerciseLog): ProgressionHint? {
        val bestLastSeconds = lastLog.sets
            .filter { it.isCompleted }
            .mapNotNull { it.durationSeconds }
            .filter { it > 0 }
            .maxOrNull()
            ?: return null

        val targetSeconds = bestLastSeconds + TIMER_INCREMENT_SECONDS
        return ProgressionHint(
            text = "Совет: удержи +$TIMER_INCREMENT_SECONDS сек (${formatSecondsTimer(targetSeconds)})",
            tone = ProgressionHintTone.TARGET,
        )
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
        const val WEIGHT_INCREMENT_KG = 2.5
        const val HIGH_REPS_THRESHOLD = 10
        const val MIN_DISTANCE_INCREMENT_KM = 0.2f
        const val TIMER_INCREMENT_SECONDS = 5
    }
}
