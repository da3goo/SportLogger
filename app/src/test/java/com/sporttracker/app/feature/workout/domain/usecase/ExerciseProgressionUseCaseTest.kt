package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutSessionStatus
import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseProgressionUseCaseTest {

    private val useCase = ExerciseProgressionUseCase(FakeWorkoutRepository)

    @Test
    fun `returns null when there is no completed history`() {
        val current = exerciseLog(id = 1L, exerciseId = 100L, type = WorkoutExerciseType.WEIGHT_REPS)
        val result = useCase.calculateHint(current, emptyList())
        assertNull(result)
    }

    @Test
    fun `weight reps suggests weight increase when all planned sets beat or match previous`() {
        val current = exerciseLog(id = 1L, exerciseId = 100L, type = WorkoutExerciseType.WEIGHT_REPS, targetSets = 3)
        val lastSession = session(
            id = 20L,
            finishedAt = 2_000L,
            exercise = exerciseLog(
                id = 2L,
                exerciseId = 100L,
                type = WorkoutExerciseType.WEIGHT_REPS,
                targetSets = 3,
                sets = listOf(
                    setLog(1, weightKg = 80.0, reps = 8),
                    setLog(2, weightKg = 80.0, reps = 8),
                    setLog(3, weightKg = 80.0, reps = 8),
                ),
            ),
        )
        val prevSession = session(
            id = 10L,
            finishedAt = 1_000L,
            exercise = exerciseLog(
                id = 3L,
                exerciseId = 100L,
                type = WorkoutExerciseType.WEIGHT_REPS,
                targetSets = 3,
                sets = listOf(
                    setLog(1, weightKg = 80.0, reps = 7),
                    setLog(2, weightKg = 80.0, reps = 8),
                    setLog(3, weightKg = 80.0, reps = 7),
                ),
            ),
        )

        val result = useCase.calculateHint(current, listOf(lastSession, prevSession))
        assertEquals(ProgressionHintTone.STEP_UP, result?.tone)
        assertEquals("Совет: попробуй +2.5 кг (82.5 кг)", result?.text)
    }

    @Test
    fun `weight reps suggests weight increase when 2 workouts in a row have 10+ reps`() {
        val current = exerciseLog(id = 1L, exerciseId = 100L, type = WorkoutExerciseType.WEIGHT_REPS, targetSets = 2)
        val lastSession = session(
            id = 20L,
            finishedAt = 2_000L,
            exercise = exerciseLog(
                id = 2L,
                exerciseId = 100L,
                type = WorkoutExerciseType.WEIGHT_REPS,
                targetSets = 2,
                sets = listOf(
                    setLog(1, weightKg = 60.0, reps = 10),
                    setLog(2, weightKg = 60.0, reps = 10),
                ),
            ),
        )
        val prevSession = session(
            id = 10L,
            finishedAt = 1_000L,
            exercise = exerciseLog(
                id = 3L,
                exerciseId = 100L,
                type = WorkoutExerciseType.WEIGHT_REPS,
                targetSets = 2,
                sets = listOf(
                    setLog(1, weightKg = 60.0, reps = 12),
                    setLog(2, weightKg = 60.0, reps = 11),
                ),
            ),
        )

        val result = useCase.calculateHint(current, listOf(lastSession, prevSession))
        assertEquals(ProgressionHintTone.STEP_UP, result?.tone)
        assertEquals("Совет: попробуй +2.5 кг (62.5 кг)", result?.text)
    }

    @Test
    fun `weight reps suggests +1 rep target when only one prior workout exists`() {
        val current = exerciseLog(id = 1L, exerciseId = 100L, type = WorkoutExerciseType.WEIGHT_REPS, targetSets = 3)
        val lastSession = session(
            id = 20L,
            finishedAt = 2_000L,
            exercise = exerciseLog(
                id = 2L,
                exerciseId = 100L,
                type = WorkoutExerciseType.WEIGHT_REPS,
                targetSets = 3,
                sets = listOf(
                    setLog(1, weightKg = 80.0, reps = 9),
                    setLog(2, weightKg = 80.0, reps = 8),
                ),
            ),
        )

        val result = useCase.calculateHint(current, listOf(lastSession))
        assertEquals(ProgressionHintTone.TARGET, result?.tone)
        assertEquals("Цель: +1 повт. (сделать 10)", result?.text)
    }

    @Test
    fun `distance suggests small increase when distance was stable or growing for 2 workouts`() {
        val current = exerciseLog(id = 1L, exerciseId = 200L, type = WorkoutExerciseType.DISTANCE, targetSets = 1)
        val lastSession = session(
            id = 20L,
            finishedAt = 2_000L,
            exercise = exerciseLog(
                id = 2L,
                exerciseId = 200L,
                type = WorkoutExerciseType.DISTANCE,
                sets = listOf(setLog(1, distanceKm = 2.5f, durationSeconds = 900)),
            ),
        )
        val prevSession = session(
            id = 10L,
            finishedAt = 1_000L,
            exercise = exerciseLog(
                id = 3L,
                exerciseId = 200L,
                type = WorkoutExerciseType.DISTANCE,
                sets = listOf(setLog(1, distanceKm = 2.0f, durationSeconds = 780)),
            ),
        )

        val result = useCase.calculateHint(current, listOf(lastSession, prevSession))
        assertEquals(ProgressionHintTone.STEP_UP, result?.tone)
        assertEquals("Совет: попробуй +0.2 км (2.7 км)", result?.text)
    }

    @Test
    fun `timer suggests +5 seconds over previous best`() {
        val current = exerciseLog(id = 1L, exerciseId = 300L, type = WorkoutExerciseType.TIMER, targetSets = 1)
        val lastSession = session(
            id = 20L,
            finishedAt = 2_000L,
            exercise = exerciseLog(
                id = 2L,
                exerciseId = 300L,
                type = WorkoutExerciseType.TIMER,
                sets = listOf(
                    setLog(1, durationSeconds = 40),
                    setLog(2, durationSeconds = 45),
                ),
            ),
        )

        val result = useCase.calculateHint(current, listOf(lastSession))
        assertEquals(ProgressionHintTone.TARGET, result?.tone)
        assertEquals("Совет: удержи +5 сек (50 сек)", result?.text)
    }

    private fun session(
        id: Long,
        finishedAt: Long,
        exercise: WorkoutExerciseLog,
    ) = WorkoutSession(
        id = id,
        programId = 1L,
        planId = 1L,
        programName = "P",
        planName = "A",
        startedAtMillis = finishedAt - 1000L,
        finishedAtMillis = finishedAt,
        totalDurationSeconds = 1800L,
        workoutDate = "2026-12-17",
        status = WorkoutSessionStatus.COMPLETED,
        exerciseLogs = listOf(exercise),
    )

    private fun exerciseLog(
        id: Long,
        exerciseId: Long,
        type: WorkoutExerciseType,
        targetSets: Int = 1,
        sets: List<WorkoutSetLog> = emptyList(),
    ) = WorkoutExerciseLog(
        id = id,
        sessionId = 1L,
        exerciseId = exerciseId,
        name = "Exercise $exerciseId",
        exerciseType = type,
        orderIndex = 0,
        targetSets = targetSets,
        targetDurationSeconds = null,
        restSeconds = 90,
        sets = sets,
    )

    private fun setLog(
        setNumber: Int,
        weightKg: Double? = null,
        reps: Int? = null,
        durationSeconds: Int? = null,
        distanceKm: Float? = null,
    ) = WorkoutSetLog(
        id = setNumber.toLong(),
        exerciseLogId = 1L,
        setNumber = setNumber,
        weightKg = weightKg,
        reps = reps,
        durationSeconds = durationSeconds,
        distanceKm = distanceKm,
        completedAtMillis = 1_000L,
        isCompleted = true,
    )

    private object FakeWorkoutRepository : WorkoutRepository {
        override suspend fun getActiveProgram(): Program? = null
        override suspend fun getInProgressSession(): WorkoutSession? = null
        override suspend fun getSession(sessionId: Long): WorkoutSession? = null
        override suspend fun getLastCompletedPlanIdForProgram(programId: Long): Long? = null
        override suspend fun hasCompletedSessionOnDate(workoutDate: String): Boolean = false
        override suspend fun getLastWeightsForExercises(exerciseIds: List<Long>): Map<Long, Double> = emptyMap()
        override suspend fun startSession(programId: Long, planId: Long): WorkoutSession = error("Unused")
        override suspend fun saveSetResult(setLog: WorkoutSetLog) = Unit
        override suspend fun completeSession(sessionId: Long, finishedAtMillis: Long): WorkoutSession = error("Unused")
        override suspend fun cancelSession(sessionId: Long, finishedAtMillis: Long) = Unit
        override suspend fun updateSessionNote(sessionId: Long, note: String?) = Unit
        override fun observeCompletedSessions(): Flow<List<WorkoutSession>> = emptyFlow()
    }
}
