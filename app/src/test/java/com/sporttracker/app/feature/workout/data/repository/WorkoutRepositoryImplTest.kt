package com.sporttracker.app.feature.workout.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sporttracker.app.core.database.SportTrackerDatabase
import com.sporttracker.app.feature.programs.data.repository.ProgramRepositoryImpl
import com.sporttracker.app.feature.programs.domain.model.CreateProgramRequest
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.SavePlanExerciseRequest
import com.sporttracker.app.feature.workout.domain.model.WorkoutSessionStatus
import com.sporttracker.app.feature.workout.domain.usecase.CompleteSetUseCase
import com.sporttracker.app.feature.workout.domain.usecase.DetermineNextPlanUseCase
import com.sporttracker.app.feature.workout.domain.usecase.FinishWorkoutSessionUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkoutRepositoryImplTest {

    private lateinit var database: SportTrackerDatabase
    private lateinit var programRepository: ProgramRepositoryImpl
    private lateinit var workoutRepository: WorkoutRepositoryImpl
    private lateinit var determineNextPlanUseCase: DetermineNextPlanUseCase
    private lateinit var completeSetUseCase: CompleteSetUseCase
    private lateinit var finishWorkoutSessionUseCase: FinishWorkoutSessionUseCase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SportTrackerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        programRepository = ProgramRepositoryImpl(
            database = database,
            programDao = database.programDao(),
            planExerciseDao = database.planExerciseDao(),
            exerciseDao = database.exerciseDao(),
        )
        workoutRepository = WorkoutRepositoryImpl(
            database = database,
            programDao = database.programDao(),
            workoutSessionDao = database.workoutSessionDao(),
        )
        determineNextPlanUseCase = DetermineNextPlanUseCase(workoutRepository)
        completeSetUseCase = CompleteSetUseCase(workoutRepository)
        finishWorkoutSessionUseCase = FinishWorkoutSessionUseCase(workoutRepository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `startSession prefills last weights and completeSession advances AB nextPlanOrderIndex`() = runTest {
        val programId = programRepository.createProgram(
            CreateProgramRequest(
                name = "AB Силовая",
                scheduleType = ProgramScheduleType.ALTERNATING_AB,
                weeklyPreset = null,
                durationValue = 6,
                durationUnit = ProgramDurationUnit.WEEKS,
                makeActive = true,
            ),
        )
        val createdProgram = programRepository.observeProgram(programId).first()!!
        val planA = createdProgram.plans[0]
        val planB = createdProgram.plans[1]

        programRepository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planA.id,
                name = "Жим лёжа",
                targetSets = 2,
                exerciseType = ProgramExerciseType.WEIGHT_REPS,
                targetDurationSeconds = null,
                restSeconds = 90,
            ),
        )
        programRepository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planA.id,
                name = "Планка",
                targetSets = 1,
                exerciseType = ProgramExerciseType.TIMER,
                targetDurationSeconds = 45,
                restSeconds = 60,
            ),
        )
        programRepository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planB.id,
                name = "Жим лёжа",
                targetSets = 2,
                exerciseType = ProgramExerciseType.WEIGHT_REPS,
                targetDurationSeconds = null,
                restSeconds = 90,
            ),
        )

        val initialStartInfo = determineNextPlanUseCase()
        assertNotNull(initialStartInfo)
        assertEquals(planA.id, initialStartInfo!!.recommendedPlan?.id)

        // Start session on Plan A
        val sessionA = workoutRepository.startSession(programId = programId, planId = planA.id)
        assertEquals(WorkoutSessionStatus.IN_PROGRESS, sessionA.status)
        assertEquals(2, sessionA.exerciseLogs.size)
        assertEquals(2, sessionA.exerciseLogs[0].sets.size)
        assertNull(sessionA.exerciseLogs[0].sets[0].weightKg)

        // Complete sets on Plan A
        completeSetUseCase(
            setLog = sessionA.exerciseLogs[0].sets[0],
            weightKg = 80.0,
            completedAtMillis = sessionA.startedAtMillis + 30_000L,
        )
        completeSetUseCase(
            setLog = sessionA.exerciseLogs[0].sets[1],
            weightKg = 82.5,
            completedAtMillis = sessionA.startedAtMillis + 120_000L,
        )
        completeSetUseCase(
            setLog = sessionA.exerciseLogs[1].sets[0],
            durationSeconds = 45,
            completedAtMillis = sessionA.startedAtMillis + 180_000L,
        )

        // Complete session A -> should advance nextPlanOrderIndex to 1 (Plan B)
        val completedA = finishWorkoutSessionUseCase.complete(
            sessionId = sessionA.id,
            finishedAtMillis = sessionA.startedAtMillis + 200_000L,
        )
        assertEquals(WorkoutSessionStatus.COMPLETED, completedA.status)
        assertEquals(200L, completedA.totalDurationSeconds)

        val programAfterA = programRepository.observeProgram(programId).first()!!
        assertEquals(1, programAfterA.nextPlanOrderIndex)

        // Next plan should now be Plan B, and last weight for "Жим лёжа" should be 82.5
        val nextStartInfo = determineNextPlanUseCase()!!
        assertEquals(planB.id, nextStartInfo.recommendedPlan?.id)
        val benchExerciseId = nextStartInfo.recommendedPlan!!.exercises.first().exerciseId
        assertEquals(82.5, nextStartInfo.lastWeightsByExerciseId[benchExerciseId])

        // Start session on Plan B -> sets should be prefilled with 82.5 kg
        val sessionB = workoutRepository.startSession(programId = programId, planId = planB.id)
        assertTrue(sessionB.exerciseLogs[0].sets.all { it.weightKg == 82.5 })

        // Complete session B -> should wrap nextPlanOrderIndex back to 0 (Plan A)
        finishWorkoutSessionUseCase.complete(
            sessionId = sessionB.id,
            finishedAtMillis = sessionB.startedAtMillis + 100_000L,
        )
        val programAfterB = programRepository.observeProgram(programId).first()!!
        assertEquals(0, programAfterB.nextPlanOrderIndex)
    }

    @Test
    fun `cancelled session does not advance AB index and is ignored for last weight`() = runTest {
        val programId = programRepository.createProgram(
            CreateProgramRequest(
                name = "AB Программа",
                scheduleType = ProgramScheduleType.ALTERNATING_AB,
                weeklyPreset = null,
                durationValue = 4,
                durationUnit = ProgramDurationUnit.WEEKS,
                makeActive = true,
            ),
        )
        val program = programRepository.observeProgram(programId).first()!!
        val planA = program.plans[0]
        programRepository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planA.id,
                name = "Приседания",
                targetSets = 1,
                exerciseType = ProgramExerciseType.WEIGHT_REPS,
                targetDurationSeconds = null,
                restSeconds = 120,
            ),
        )

        val session = workoutRepository.startSession(programId = programId, planId = planA.id)
        completeSetUseCase(
            setLog = session.exerciseLogs[0].sets[0],
            weightKg = 100.0,
        )
        finishWorkoutSessionUseCase.cancel(sessionId = session.id)

        val updatedProgram = programRepository.observeProgram(programId).first()!!
        assertEquals(0, updatedProgram.nextPlanOrderIndex)

        val exerciseId = updatedProgram.plans[0].exercises[0].exerciseId
        val weights = workoutRepository.getLastWeightsForExercises(listOf(exerciseId))
        assertNull(weights[exerciseId])
    }
}
