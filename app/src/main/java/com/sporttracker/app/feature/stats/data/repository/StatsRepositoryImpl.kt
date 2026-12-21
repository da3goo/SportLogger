package com.sporttracker.app.feature.stats.data.repository

import com.sporttracker.app.core.database.dao.WorkoutSessionDao
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.core.ui.components.formatDistanceKm
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.feature.stats.data.mapper.toHistoryDetail
import com.sporttracker.app.feature.stats.data.mapper.toHistoryItem
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseDelta
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseDetail
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseHistoryPoint
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseProgress
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryDetail
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryItem
import com.sporttracker.app.feature.stats.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class StatsRepositoryImpl @Inject constructor(
    private val workoutSessionDao: WorkoutSessionDao,
) : StatsRepository {

    override fun observeCompletedWorkouts(): Flow<List<WorkoutHistoryItem>> =
        workoutSessionDao.observeSessionsByStatus(SessionStatus.COMPLETED)
            .map { list -> list.map { it.toHistoryItem() } }

    override fun observeCompletedWorkoutDetails(): Flow<List<WorkoutHistoryDetail>> =
        workoutSessionDao.observeSessionsByStatus(SessionStatus.COMPLETED)
            .map { list -> list.map { it.toHistoryDetail() } }

    override fun observeWorkoutDetail(sessionId: Long): Flow<WorkoutHistoryDetail?> =
        combine(
            workoutSessionDao.observeSessionWithDetails(sessionId),
            workoutSessionDao.observeSessionsByStatus(SessionStatus.COMPLETED),
        ) { targetEntity, allCompleted ->
            val detail = targetEntity?.toHistoryDetail() ?: return@combine null
            val previousSessions = allCompleted
                .filter { it.session.id != detail.sessionId && it.session.startedAtMillis < detail.startedAtMillis }
                .sortedByDescending { it.session.startedAtMillis }
                .map { it.toHistoryDetail() }

            val enrichedExercises = detail.exercises.map { exercise ->
                val currentCompleted = exercise.sets.filter { it.isCompleted }
                if (currentCompleted.isEmpty()) return@map exercise
                val prevExercise = findPreviousMatchingExercise(exercise, previousSessions)
                    ?: return@map exercise
                val delta = computeExerciseDelta(current = exercise, previous = prevExercise)
                exercise.copy(deltaFromPrevious = delta)
            }
            detail.copy(exercises = enrichedExercises)
        }

    override suspend fun getWorkoutDetail(sessionId: Long): WorkoutHistoryDetail? =
        workoutSessionDao.getSessionWithDetails(sessionId)?.toHistoryDetail()

    override suspend fun deleteWorkoutSession(sessionId: Long) {
        workoutSessionDao.deleteSessionById(sessionId)
    }

    private fun findPreviousMatchingExercise(
        target: StatsExerciseDetail,
        previousSessions: List<WorkoutHistoryDetail>,
    ): StatsExerciseDetail? {
        val targetKey = exerciseGroupKey(target)
        for (session in previousSessions) {
            val match = session.exercises.firstOrNull { ex ->
                exerciseGroupKey(ex) == targetKey && ex.sets.any { it.isCompleted }
            }
            if (match != null) return match
        }
        return null
    }
}

internal fun exerciseGroupKey(exercise: StatsExerciseDetail): String {
    val idPart = exercise.exerciseId?.let { "id:$it" }
        ?: "name:${exercise.name.trim().lowercase().replace('ё', 'е')}"
    return "${exercise.exerciseType.name}|$idPart"
}

internal fun computeExerciseDelta(
    current: StatsExerciseDetail,
    previous: StatsExerciseDetail,
): StatsExerciseDelta? {
    val curSets = current.sets.filter { it.isCompleted }
    val prevSets = previous.sets.filter { it.isCompleted }
    if (curSets.isEmpty() || prevSets.isEmpty()) return null

    return when (current.exerciseType) {
        StatsExerciseType.WEIGHT_REPS -> {
            val curMax = curSets.mapNotNull { it.weightKg }.maxOrNull() ?: 0.0
            val prevMax = prevSets.mapNotNull { it.weightKg }.maxOrNull() ?: 0.0
            if (curMax > 0.0 || prevMax > 0.0) {
                val diff = curMax - prevMax
                when {
                    diff > 0.05 -> StatsExerciseDelta("↑ +${formatWeightKg(diff)} кг", true)
                    diff < -0.05 -> StatsExerciseDelta("↓ -${formatWeightKg(abs(diff))} кг", false)
                    else -> {
                        val curVol = curSets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 1) }
                        val prevVol = prevSets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 1) }
                        val volDiff = curVol - prevVol
                        when {
                            volDiff > 0.5 -> StatsExerciseDelta("↑ +${formatWeightKg(volDiff)} кг объём", true)
                            volDiff < -0.5 -> StatsExerciseDelta("↓ -${formatWeightKg(abs(volDiff))} кг объём", false)
                            else -> StatsExerciseDelta("= как в прошлый раз", null)
                        }
                    }
                }
            } else {
                val curReps = curSets.sumOf { it.reps ?: 0 }
                val prevReps = prevSets.sumOf { it.reps ?: 0 }
                val diff = curReps - prevReps
                when {
                    diff > 0 -> StatsExerciseDelta("↑ +$diff повт.", true)
                    diff < 0 -> StatsExerciseDelta("↓ $diff повт.", false)
                    else -> StatsExerciseDelta("= как в прошлый раз", null)
                }
            }
        }

        StatsExerciseType.DISTANCE -> {
            val curDist = curSets.mapNotNull { it.distanceKm }.sum()
            val prevDist = prevSets.mapNotNull { it.distanceKm }.sum()
            val diff = curDist - prevDist
            when {
                diff > 0.01f -> StatsExerciseDelta("↑ +${formatDistanceKm(diff)} км", true)
                diff < -0.01f -> StatsExerciseDelta("↓ -${formatDistanceKm(abs(diff))} км", false)
                else -> StatsExerciseDelta("= как в прошлый раз", null)
            }
        }

        StatsExerciseType.TIMER -> {
            val curBest = curSets.mapNotNull { it.durationSeconds }.maxOrNull() ?: 0
            val prevBest = prevSets.mapNotNull { it.durationSeconds }.maxOrNull() ?: 0
            val diff = curBest - prevBest
            when {
                diff > 0 -> StatsExerciseDelta("↑ +${formatClockTimer(diff)}", true)
                diff < 0 -> StatsExerciseDelta("↓ -${formatClockTimer(abs(diff))}", false)
                else -> StatsExerciseDelta("= как в прошлый раз", null)
            }
        }
    }
}

internal fun buildExerciseProgressList(
    sessions: List<WorkoutHistoryDetail>,
): List<StatsExerciseProgress> {
    data class Acc(
        val key: String,
        val name: String,
        val type: StatsExerciseType,
        val points: MutableList<StatsExerciseHistoryPoint> = mutableListOf(),
    )

    val groups = LinkedHashMap<String, Acc>()
    val chronological = sessions.sortedBy { it.startedAtMillis }

    for (session in chronological) {
        for (exercise in session.exercises) {
            val completed = exercise.sets.filter { it.isCompleted }
            if (completed.isEmpty()) continue
            val key = exerciseGroupKey(exercise)
            val acc = groups.getOrPut(key) {
                Acc(key = key, name = exercise.name, type = exercise.exerciseType)
            }
            val maxWeight = completed.mapNotNull { it.weightKg }.maxOrNull() ?: 0.0
            val volume = completed.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 1) }
            val totalReps = completed.sumOf { it.reps ?: 0 }
            val totalDist = completed.mapNotNull { it.distanceKm }.sum()
            val totalDur = completed.sumOf { it.durationSeconds ?: 0 }
            val bestDur = completed.mapNotNull { it.durationSeconds }.maxOrNull() ?: 0
            acc.points.add(
                StatsExerciseHistoryPoint(
                    sessionId = session.sessionId,
                    workoutDate = session.workoutDate,
                    startedAtMillis = session.startedAtMillis,
                    programName = session.programName,
                    planName = session.planName,
                    maxWeightKg = maxWeight,
                    volumeKg = volume,
                    totalReps = totalReps,
                    totalDistanceKm = totalDist,
                    totalDurationSeconds = totalDur,
                    bestSetDurationSeconds = bestDur,
                    completedSets = completed,
                ),
            )
        }
    }

    return groups.values
        .map { acc ->
            val pts = acc.points
            val latestDelta = if (pts.size >= 2) {
                val cur = pts[pts.size - 1]
                val prev = pts[pts.size - 2]
                computePointDelta(acc.type, cur, prev)
            } else {
                null
            }
            StatsExerciseProgress(
                key = acc.key,
                name = acc.name,
                exerciseType = acc.type,
                points = pts,
                maxWeightPrKg = pts.maxOfOrNull { it.maxWeightKg } ?: 0.0,
                maxVolumePrKg = pts.maxOfOrNull { it.volumeKg } ?: 0.0,
                maxDistancePrKm = pts.maxOfOrNull { it.totalDistanceKm } ?: 0f,
                totalDistanceAllTimeKm = pts.map { it.totalDistanceKm }.sum(),
                bestDurationPrSeconds = when (acc.type) {
                    StatsExerciseType.DISTANCE -> pts.filter { it.totalDurationSeconds > 0 }
                        .minOfOrNull { it.totalDurationSeconds } ?: 0
                    StatsExerciseType.TIMER -> pts.maxOfOrNull { it.bestSetDurationSeconds } ?: 0
                    StatsExerciseType.WEIGHT_REPS -> 0
                },
                latestDelta = latestDelta,
            )
        }
        .sortedByDescending { it.points.lastOrNull()?.startedAtMillis ?: 0L }
}

private fun computePointDelta(
    type: StatsExerciseType,
    cur: StatsExerciseHistoryPoint,
    prev: StatsExerciseHistoryPoint,
): StatsExerciseDelta? = when (type) {
    StatsExerciseType.WEIGHT_REPS -> {
        if (cur.maxWeightKg > 0.0 || prev.maxWeightKg > 0.0) {
            val diff = cur.maxWeightKg - prev.maxWeightKg
            when {
                diff > 0.05 -> StatsExerciseDelta("↑ +${formatWeightKg(diff)} кг", true)
                diff < -0.05 -> StatsExerciseDelta("↓ -${formatWeightKg(abs(diff))} кг", false)
                else -> StatsExerciseDelta("= как в прошлый раз", null)
            }
        } else {
            val diff = cur.totalReps - prev.totalReps
            when {
                diff > 0 -> StatsExerciseDelta("↑ +$diff повт.", true)
                diff < 0 -> StatsExerciseDelta("↓ $diff повт.", false)
                else -> StatsExerciseDelta("= как в прошлый раз", null)
            }
        }
    }

    StatsExerciseType.DISTANCE -> {
        val diff = cur.totalDistanceKm - prev.totalDistanceKm
        when {
            diff > 0.01f -> StatsExerciseDelta("↑ +${formatDistanceKm(diff)} км", true)
            diff < -0.01f -> StatsExerciseDelta("↓ -${formatDistanceKm(abs(diff))} км", false)
            else -> StatsExerciseDelta("= как в прошлый раз", null)
        }
    }

    StatsExerciseType.TIMER -> {
        val diff = cur.bestSetDurationSeconds - prev.bestSetDurationSeconds
        when {
            diff > 0 -> StatsExerciseDelta("↑ +${formatClockTimer(diff)}", true)
            diff < 0 -> StatsExerciseDelta("↓ -${formatClockTimer(abs(diff))}", false)
            else -> StatsExerciseDelta("= как в прошлый раз", null)
        }
    }
}
