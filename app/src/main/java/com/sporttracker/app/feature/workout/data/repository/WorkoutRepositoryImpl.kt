package com.sporttracker.app.feature.workout.data.repository

import androidx.room.withTransaction
import com.sporttracker.app.core.database.SportTrackerDatabase
import com.sporttracker.app.core.database.dao.ProgramDao
import com.sporttracker.app.core.database.dao.WorkoutSessionDao
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.ScheduleType
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity
import com.sporttracker.app.feature.programs.data.mapper.toDomain
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.workout.data.mapper.toDomain
import com.sporttracker.app.feature.workout.data.mapper.toEntity
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val database: SportTrackerDatabase,
    private val programDao: ProgramDao,
    private val workoutSessionDao: WorkoutSessionDao,
) : WorkoutRepository {

    override suspend fun getActiveProgram(): Program? =
        programDao.getActiveProgram()?.toDomain()

    override suspend fun getInProgressSession(): WorkoutSession? {
        val details = workoutSessionDao.getInProgressSession() ?: return null
        val exerciseIds = details.exerciseLogs.mapNotNull { it.exerciseLog.exerciseId }.distinct()
        val lastWeights = getLastWeightsForExercises(exerciseIds)
        val lastReps = getLastRepsForExercises(exerciseIds)
        val (lastDistances, lastDurations) = getLastDistancesForExercises(exerciseIds)
        return details.toDomain(
            lastWeightsByExerciseId = lastWeights,
            lastRepsByExerciseId = lastReps,
            lastDistanceByExerciseId = lastDistances,
            lastDurationByExerciseId = lastDurations,
        )
    }

    override suspend fun getSession(sessionId: Long): WorkoutSession? {
        val details = workoutSessionDao.getSessionWithDetails(sessionId) ?: return null
        val exerciseIds = details.exerciseLogs.mapNotNull { it.exerciseLog.exerciseId }.distinct()
        val lastWeights = getLastWeightsForExercises(exerciseIds)
        val lastReps = getLastRepsForExercises(exerciseIds)
        val (lastDistances, lastDurations) = getLastDistancesForExercises(exerciseIds)
        return details.toDomain(
            lastWeightsByExerciseId = lastWeights,
            lastRepsByExerciseId = lastReps,
            lastDistanceByExerciseId = lastDistances,
            lastDurationByExerciseId = lastDurations,
        )
    }

    override suspend fun getLastCompletedPlanIdForProgram(programId: Long): Long? =
        workoutSessionDao.getLastCompletedSessionForProgram(programId)?.planId

    override suspend fun hasCompletedSessionOnDate(workoutDate: String): Boolean =
        workoutSessionDao.hasCompletedSessionOnDate(workoutDate)

    override suspend fun getLastWeightsForExercises(exerciseIds: List<Long>): Map<Long, Double> {
        val distinctIds = exerciseIds.distinct()
        if (distinctIds.isEmpty()) return emptyMap()
        val result = LinkedHashMap<Long, Double>(distinctIds.size)
        for (row in workoutSessionDao.getCompletedWeightsForExercises(distinctIds)) {
            result.putIfAbsent(row.exerciseId, row.weightKg)
        }
        return result
    }

    private suspend fun getLastRepsForExercises(exerciseIds: List<Long>): Map<Long, Int> {
        val distinctIds = exerciseIds.distinct()
        if (distinctIds.isEmpty()) return emptyMap()
        val result = LinkedHashMap<Long, Int>(distinctIds.size)
        for (row in workoutSessionDao.getCompletedRepsForExercises(distinctIds)) {
            result.putIfAbsent(row.exerciseId, row.reps)
        }
        return result
    }

    private suspend fun getLastDistancesForExercises(
        exerciseIds: List<Long>,
    ): Pair<Map<Long, Float>, Map<Long, Int>> {
        val distinctIds = exerciseIds.distinct()
        if (distinctIds.isEmpty()) return emptyMap<Long, Float>() to emptyMap()
        val distances = HashMap<Long, Float>()
        val durations = HashMap<Long, Int>()
        for (row in workoutSessionDao.getCompletedDistancesForExercises(distinctIds)) {
            distances.putIfAbsent(row.exerciseId, row.distanceKm)
            row.durationSeconds?.let { durations.putIfAbsent(row.exerciseId, it) }
        }
        return distances to durations
    }

    override suspend fun startSession(programId: Long, planId: Long): WorkoutSession {
        val programWithPlans = requireNotNull(programDao.getProgramWithPlansById(programId)) {
            "Программа с id=$programId не найдена."
        }
        val planWithExercises = requireNotNull(
            programWithPlans.plans.firstOrNull { it.plan.id == planId },
        ) {
            "План с id=$planId не найден в программе «${programWithPlans.program.name}»."
        }
        val orderedExercises = planWithExercises.exercises.sortedBy { it.planExercise.orderIndex }
        require(orderedExercises.isNotEmpty()) {
            "В плане «${planWithExercises.plan.name}» нет упражнений."
        }

        val now = System.currentTimeMillis()
        val workoutDate = Instant.ofEpochMilli(now)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ISO_LOCAL_DATE)

        val lastWeights = getLastWeightsForExercises(
            orderedExercises.map { it.exercise.id },
        )

        val sessionId = database.withTransaction {
            val insertedSessionId = workoutSessionDao.insertSession(
                WorkoutSessionEntity(
                    programId = programWithPlans.program.id,
                    planId = planWithExercises.plan.id,
                    programNameSnapshot = programWithPlans.program.name,
                    planNameSnapshot = planWithExercises.plan.name,
                    startedAtMillis = now,
                    finishedAtMillis = null,
                    totalDurationSeconds = 0L,
                    workoutDate = workoutDate,
                    status = SessionStatus.IN_PROGRESS,
                ),
            )

            val exerciseLogEntities = orderedExercises.mapIndexed { index, item ->
                WorkoutExerciseLogEntity(
                    sessionId = insertedSessionId,
                    exerciseId = item.exercise.id,
                    exerciseNameSnapshot = item.exercise.name,
                    exerciseTypeSnapshot = item.planExercise.exerciseType,
                    orderIndex = index,
                    targetSetsSnapshot = item.planExercise.targetSets,
                    targetDurationSecondsSnapshot = item.planExercise.targetDurationSeconds,
                    restSecondsSnapshot = item.planExercise.restSeconds,
                    description = item.planExercise.description,
                )
            }
            val insertedExerciseLogIds = workoutSessionDao.insertExerciseLogs(exerciseLogEntities)

            val setLogEntities = buildList {
                orderedExercises.forEachIndexed { index, item ->
                    val exerciseLogId = insertedExerciseLogIds[index]
                    val prefillWeight = if (item.planExercise.exerciseType == ExerciseType.WEIGHT_REPS) {
                        lastWeights[item.exercise.id]
                    } else {
                        null
                    }
                    for (setNumber in 1..item.planExercise.targetSets) {
                        add(
                            WorkoutSetLogEntity(
                                exerciseLogId = exerciseLogId,
                                setNumber = setNumber,
                                weightKg = prefillWeight,
                                durationSeconds = null,
                                completedAtMillis = null,
                                isCompleted = false,
                            ),
                        )
                    }
                }
            }
            if (setLogEntities.isNotEmpty()) {
                workoutSessionDao.insertSetLogs(setLogEntities)
            }
            insertedSessionId
        }

        return requireNotNull(getSession(sessionId)) {
            "Не удалось загрузить созданную сессию тренировки id=$sessionId."
        }
    }

    override suspend fun saveSetResult(setLog: WorkoutSetLog) {
        workoutSessionDao.updateSetLog(setLog.toEntity())
    }

    override suspend fun completeSession(
        sessionId: Long,
        finishedAtMillis: Long,
    ): WorkoutSession {
        database.withTransaction {
            val details = requireNotNull(workoutSessionDao.getSessionWithDetails(sessionId)) {
                "Сессия тренировки с id=$sessionId не найдена."
            }
            val durationSeconds = ((finishedAtMillis - details.session.startedAtMillis) / 1000L)
                .coerceAtLeast(0L)

            workoutSessionDao.completeSession(
                sessionId = sessionId,
                finishedAtMillis = finishedAtMillis,
                totalDurationSeconds = durationSeconds,
                status = SessionStatus.COMPLETED,
            )

            val programId = details.session.programId
            val completedPlanId = details.session.planId
            if (programId != null && completedPlanId != null) {
                val programWithPlans = programDao.getProgramWithPlansById(programId)
                if (programWithPlans != null &&
                    programWithPlans.program.scheduleType == ScheduleType.ALTERNATING_AB &&
                    programWithPlans.plans.isNotEmpty()
                ) {
                    val sortedPlans = programWithPlans.plans.sortedBy { it.plan.orderIndex }
                    val completedIndex = sortedPlans.indexOfFirst { it.plan.id == completedPlanId }
                    if (completedIndex >= 0) {
                        val nextIndex = (completedIndex + 1) % sortedPlans.size
                        programDao.updateNextPlanOrderIndex(
                            programId = programId,
                            nextIndex = nextIndex,
                        )
                    }
                }
            }
        }

        return requireNotNull(getSession(sessionId)) {
            "Не удалось загрузить завершённую сессию тренировки id=$sessionId."
        }
    }

    override suspend fun cancelSession(
        sessionId: Long,
        finishedAtMillis: Long,
    ) {
        val details = workoutSessionDao.getSessionWithDetails(sessionId) ?: return
        val durationSeconds = ((finishedAtMillis - details.session.startedAtMillis) / 1000L)
            .coerceAtLeast(0L)
        workoutSessionDao.completeSession(
            sessionId = sessionId,
            finishedAtMillis = finishedAtMillis,
            totalDurationSeconds = durationSeconds,
            status = SessionStatus.CANCELLED,
        )
    }

    override suspend fun updateSessionNote(sessionId: Long, note: String?) {
        val normalized = note?.trim()?.takeIf { it.isNotEmpty() }
        workoutSessionDao.updateSessionNote(sessionId = sessionId, note = normalized)
    }

    override fun observeCompletedSessions(): Flow<List<WorkoutSession>> =
        workoutSessionDao.observeSessionsByStatus(SessionStatus.COMPLETED)
            .map { list -> list.map { it.toDomain() } }
}
