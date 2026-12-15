package com.sporttracker.app.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sporttracker.app.core.database.dao.ExerciseDao
import com.sporttracker.app.core.database.dao.PlanExerciseDao
import com.sporttracker.app.core.database.dao.ProgramDao
import com.sporttracker.app.core.database.dao.WorkoutSessionDao
import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.PlanExerciseEntity
import com.sporttracker.app.core.database.entity.ProgramEntity
import com.sporttracker.app.core.database.entity.ScheduleType
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SportTrackerDatabaseTest {

    private lateinit var database: SportTrackerDatabase
    private lateinit var exerciseDao: ExerciseDao
    private lateinit var programDao: ProgramDao
    private lateinit var planExerciseDao: PlanExerciseDao
    private lateinit var sessionDao: WorkoutSessionDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SportTrackerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        exerciseDao = database.exerciseDao()
        programDao = database.programDao()
        planExerciseDao = database.planExerciseDao()
        sessionDao = database.workoutSessionDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `getOrCreate deduplicates exercises by normalized name`() = runTest {
        val first = exerciseDao.getOrCreate("Жим лёжа", createdAtMillis = 1_000L)
        val second = exerciseDao.getOrCreate("  жим лёжа  ", createdAtMillis = 2_000L)

        assertEquals(first.id, second.id)
        assertEquals("Жим лёжа", second.name)
    }

    @Test
    fun `setActiveProgram keeps only one active program and ignores archived`() = runTest {
        val p1 = programDao.insertProgramWithPlans(
            program = ProgramEntity(
                name = "Фуллбоди",
                scheduleType = ScheduleType.SINGLE,
                durationValue = 8,
                durationUnit = DurationUnit.WEEKS,
                isActive = true,
                createdAtMillis = 100L,
            ),
            plans = listOf(WorkoutPlanEntity(programId = 0L, name = "Основной", orderIndex = 0)),
        )
        val p2 = programDao.insertProgramWithPlans(
            program = ProgramEntity(
                name = "Сплит A/B",
                scheduleType = ScheduleType.ALTERNATING_AB,
                durationValue = 6,
                durationUnit = DurationUnit.WEEKS,
                isActive = false,
                createdAtMillis = 200L,
            ),
            plans = listOf(
                WorkoutPlanEntity(programId = 0L, name = "План A", orderIndex = 0),
                WorkoutPlanEntity(programId = 0L, name = "План B", orderIndex = 1),
            ),
        )

        programDao.setActiveProgram(programId = p2, startedAtMillis = 300L)
        val active = programDao.getActiveProgram()
        assertNotNull(active)
        assertEquals(p2, active?.program?.id)
        assertEquals(2, active?.plans?.size)
        assertFalse(programDao.getProgramById(p1)!!.isActive)

        programDao.archiveProgram(programId = p2, archivedAtMillis = 400L)
        assertNull(programDao.getActiveProgram())

        programDao.setActiveProgram(programId = p2, startedAtMillis = 500L)
        assertNull(programDao.getActiveProgram())
    }

    @Test
    fun `updateOrder reorders plan exercises transactionally`() = runTest {
        val programId = programDao.insertProgramWithPlans(
            program = ProgramEntity(
                name = "Силовая",
                scheduleType = ScheduleType.SINGLE,
                durationValue = 30,
                durationUnit = DurationUnit.DAYS,
                isActive = true,
                createdAtMillis = 100L,
            ),
            plans = listOf(WorkoutPlanEntity(programId = 0L, name = "План", orderIndex = 0)),
        )
        val planId = programDao.getProgramWithPlansById(programId)!!.plans.first().plan.id
        val bench = exerciseDao.getOrCreate("Жим", 100L)
        val squat = exerciseDao.getOrCreate("Присед", 100L)

        val e1 = planExerciseDao.insert(
            PlanExerciseEntity(
                planId = planId,
                exerciseId = bench.id,
                orderIndex = 0,
                targetSets = 4,
                exerciseType = ExerciseType.WEIGHT_REPS,
                restSeconds = 90,
            ),
        )
        val e2 = planExerciseDao.insert(
            PlanExerciseEntity(
                planId = planId,
                exerciseId = squat.id,
                orderIndex = 1,
                targetSets = 4,
                exerciseType = ExerciseType.WEIGHT_REPS,
                restSeconds = 120,
            ),
        )

        planExerciseDao.updateOrder(listOf(e2, e1))
        val reordered = planExerciseDao.observeByPlanId(planId).first()
        assertEquals(listOf("Присед", "Жим"), reordered.map { it.exercise.name })
    }

    @Test
    fun `deleting program preserves workout history snapshots and last weight lookup`() = runTest {
        val programId = programDao.insertProgramWithPlans(
            program = ProgramEntity(
                name = "База",
                scheduleType = ScheduleType.SINGLE,
                durationValue = 4,
                durationUnit = DurationUnit.WEEKS,
                isActive = true,
                createdAtMillis = 100L,
            ),
            plans = listOf(WorkoutPlanEntity(programId = 0L, name = "День 1", orderIndex = 0)),
        )
        val planId = programDao.getProgramWithPlansById(programId)!!.plans.first().plan.id
        val deadlift = exerciseDao.getOrCreate("Становая тяга", 100L)

        val sessionId = sessionDao.insertSession(
            WorkoutSessionEntity(
                programId = programId,
                planId = planId,
                programNameSnapshot = "База",
                planNameSnapshot = "День 1",
                startedAtMillis = 1_000L,
                workoutDate = "2026-12-05",
                status = SessionStatus.IN_PROGRESS,
            ),
        )
        val exerciseLogIds = sessionDao.insertExerciseLogs(
            listOf(
                WorkoutExerciseLogEntity(
                    sessionId = sessionId,
                    exerciseId = deadlift.id,
                    exerciseNameSnapshot = "Становая тяга",
                    exerciseTypeSnapshot = ExerciseType.WEIGHT_REPS,
                    orderIndex = 0,
                    targetSetsSnapshot = 3,
                    restSecondsSnapshot = 120,
                ),
            ),
        )
        sessionDao.insertSetLog(
            WorkoutSetLogEntity(
                exerciseLogId = exerciseLogIds.first(),
                setNumber = 1,
                weightKg = 102.5,
                completedAtMillis = 1_500L,
                isCompleted = true,
            ),
        )
        sessionDao.completeSession(
            sessionId = sessionId,
            finishedAtMillis = 2_000L,
            totalDurationSeconds = 1_000L,
        )

        programDao.deleteProgramById(programId)

        val history = sessionDao.observeSessionsByStatus(SessionStatus.COMPLETED).first()
        assertEquals(1, history.size)
        assertNull(history.first().session.programId)
        assertEquals("База", history.first().session.programNameSnapshot)
        assertTrue(history.first().exerciseLogs.first().sets.first().isCompleted)
        assertEquals(102.5, sessionDao.getLastWeightForExercise(deadlift.id)!!, 0.001)
    }
}
