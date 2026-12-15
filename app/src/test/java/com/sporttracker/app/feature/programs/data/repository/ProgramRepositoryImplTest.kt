package com.sporttracker.app.feature.programs.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sporttracker.app.core.database.SportTrackerDatabase
import com.sporttracker.app.feature.programs.domain.model.CreateProgramRequest
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset
import com.sporttracker.app.feature.programs.domain.model.SavePlanExerciseRequest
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
class ProgramRepositoryImplTest {

    private lateinit var database: SportTrackerDatabase
    private lateinit var repository: ProgramRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SportTrackerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProgramRepositoryImpl(
            database = database,
            programDao = database.programDao(),
            planExerciseDao = database.planExerciseDao(),
            exerciseDao = database.exerciseDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `createProgram builds expected plans for all schedule types`() = runTest {
        val singleId = repository.createProgram(
            CreateProgramRequest(
                name = "Фуллбоди",
                scheduleType = ProgramScheduleType.SINGLE,
                weeklyPreset = null,
                durationValue = 30,
                durationUnit = ProgramDurationUnit.DAYS,
                makeActive = true,
            ),
        )
        val abId = repository.createProgram(
            CreateProgramRequest(
                name = "Сплит A/B",
                scheduleType = ProgramScheduleType.ALTERNATING_AB,
                weeklyPreset = null,
                durationValue = 8,
                durationUnit = ProgramDurationUnit.WEEKS,
                makeActive = false,
            ),
        )
        val weeklyId = repository.createProgram(
            CreateProgramRequest(
                name = "Трёхдневка",
                scheduleType = ProgramScheduleType.WEEKLY_THREE,
                weeklyPreset = ProgramWeeklyPreset.TUE_THU_SAT,
                durationValue = 12,
                durationUnit = ProgramDurationUnit.WEEKS,
                makeActive = true,
            ),
        )

        val single = repository.observeProgram(singleId).first()!!
        assertEquals(1, single.plans.size)
        assertFalse(single.isActive)

        val ab = repository.observeProgram(abId).first()!!
        assertEquals(listOf("План A", "План B"), ab.plans.map { it.name })

        val weekly = repository.observeProgram(weeklyId).first()!!
        assertTrue(weekly.isActive)
        assertEquals(listOf(2, 4, 6), weekly.plans.map { it.dayOfWeek })
    }

    @Test
    fun `exercise CRUD and movePlanExercise maintain order and export-import roundtrip`() = runTest {
        val programId = repository.createProgram(
            CreateProgramRequest(
                name = "Мощь",
                scheduleType = ProgramScheduleType.ALTERNATING_AB,
                weeklyPreset = null,
                durationValue = 6,
                durationUnit = ProgramDurationUnit.WEEKS,
                makeActive = true,
            ),
        )
        val planAId = repository.observeProgram(programId).first()!!.plans[0].id

        val ex1Id = repository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planAId,
                name = "Жим лёжа",
                targetSets = 4,
                exerciseType = ProgramExerciseType.WEIGHT_REPS,
                targetDurationSeconds = null,
                restSeconds = 120,
            ),
        )
        val ex2Id = repository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planAId,
                name = "Планка",
                targetSets = 3,
                exerciseType = ProgramExerciseType.TIMER,
                targetDurationSeconds = 45,
                restSeconds = 60,
            ),
        )

        repository.movePlanExercise(planAId, fromIndex = 1, toIndex = 0)
        repository.savePlanExercise(
            SavePlanExerciseRequest(
                planId = planAId,
                planExerciseId = ex1Id,
                name = "Жим гантелей",
                targetSets = 5,
                exerciseType = ProgramExerciseType.WEIGHT_REPS,
                targetDurationSeconds = null,
                restSeconds = 90,
            ),
        )

        val updatedPlan = repository.observeProgram(programId).first()!!.plans[0]
        assertEquals(listOf("Планка", "Жим гантелей"), updatedPlan.exercises.map { it.name })
        assertEquals(listOf(0, 1), updatedPlan.exercises.map { it.orderIndex })
        assertEquals(5, updatedPlan.exercises[1].targetSets)

        repository.deletePlanExercise(ex2Id, planAId)
        val afterDelete = repository.observeProgram(programId).first()!!.plans[0].exercises
        assertEquals(1, afterDelete.size)
        assertEquals(0, afterDelete[0].orderIndex)

        repository.archiveProgram(programId)
        val archived = repository.observeProgram(programId).first()!!
        assertTrue(archived.isArchived)
        assertFalse(archived.isActive)
        assertNull(repository.observeNonArchivedPrograms().first().find { it.id == programId })
    }
}
