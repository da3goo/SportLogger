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
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectPersonalRecordsUseCaseTest {

    private val useCase = DetectPersonalRecordsUseCase(FakeWorkoutRepository)

    @Test
    fun `first workout ever does not mark PR because there is no previous history`() {
        val current = session(
            id = 1L,
            exercises = listOf(
                exerciseLog(
                    id = 11L,
                    exerciseId = 100L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 80.0, reps = 8)),
                ),
            ),
        )

        val prs = useCase.detectPersonalRecords(current, emptyList())
        assertTrue(prs.isEmpty())
    }

    @Test
    fun `detects weight PR, Epley 1RM PR, distance PR, and timer PR`() {
        val previous = session(
            id = 1L,
            exercises = listOf(
                // Bench: max 80, 1RM = 80 * (1 + 8/30) = 101.33
                exerciseLog(
                    id = 1L,
                    exerciseId = 100L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 80.0, reps = 8)),
                ),
                // Squat: max 100, 1RM = 100 * (1 + 5/30) = 116.67
                exerciseLog(
                    id = 2L,
                    exerciseId = 101L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 100.0, reps = 5)),
                ),
                // Row: max 70, 1RM = 70 * (1 + 10/30) = 93.33
                exerciseLog(
                    id = 3L,
                    exerciseId = 102L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 70.0, reps = 10)),
                ),
                // Run: 2.0 km
                exerciseLog(
                    id = 4L,
                    exerciseId = 200L,
                    type = WorkoutExerciseType.DISTANCE,
                    sets = listOf(setLog(1, distanceKm = 2.0f, durationSeconds = 700)),
                ),
                // Plank: 60s
                exerciseLog(
                    id = 5L,
                    exerciseId = 300L,
                    type = WorkoutExerciseType.TIMER,
                    sets = listOf(setLog(1, durationSeconds = 60)),
                ),
            ),
        )

        val current = session(
            id = 2L,
            exercises = listOf(
                // Bench: 82.5 kg -> weight PR
                exerciseLog(
                    id = 11L,
                    exerciseId = 100L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 82.5, reps = 6)),
                ),
                // Squat: same 100 kg, 8 reps -> 1RM PR (126.67 > 116.67)
                exerciseLog(
                    id = 12L,
                    exerciseId = 101L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 100.0, reps = 8)),
                ),
                // Row: lower weight & reps -> NOT PR
                exerciseLog(
                    id = 13L,
                    exerciseId = 102L,
                    type = WorkoutExerciseType.WEIGHT_REPS,
                    sets = listOf(setLog(1, weightKg = 70.0, reps = 8)),
                ),
                // Run: 2.5 km -> distance PR
                exerciseLog(
                    id = 14L,
                    exerciseId = 200L,
                    type = WorkoutExerciseType.DISTANCE,
                    sets = listOf(setLog(1, distanceKm = 2.5f, durationSeconds = 850)),
                ),
                // Plank: 65s -> timer PR
                exerciseLog(
                    id = 15L,
                    exerciseId = 300L,
                    type = WorkoutExerciseType.TIMER,
                    sets = listOf(setLog(1, durationSeconds = 65)),
                ),
            ),
        )

        val prs = useCase.detectPersonalRecords(current, listOf(previous))
        assertEquals(setOf(11L, 12L, 14L, 15L), prs)
    }

    private fun session(
        id: Long,
        exercises: List<WorkoutExerciseLog>,
    ) = WorkoutSession(
        id = id,
        programId = 1L,
        planId = 1L,
        programName = "P",
        planName = "A",
        startedAtMillis = id * 1000L,
        finishedAtMillis = id * 1000L + 500L,
        totalDurationSeconds = 1800L,
        workoutDate = "2026-12-17",
        status = WorkoutSessionStatus.COMPLETED,
        exerciseLogs = exercises,
    )

    private fun exerciseLog(
        id: Long,
        exerciseId: Long,
        type: WorkoutExerciseType,
        sets: List<WorkoutSetLog>,
    ) = WorkoutExerciseLog(
        id = id,
        sessionId = 1L,
        exerciseId = exerciseId,
        name = "Exercise $exerciseId",
        exerciseType = type,
        orderIndex = 0,
        targetSets = sets.size,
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
