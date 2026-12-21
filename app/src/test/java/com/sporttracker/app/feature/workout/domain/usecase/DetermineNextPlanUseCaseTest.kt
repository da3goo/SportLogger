package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset
import com.sporttracker.app.feature.programs.domain.model.WorkoutPlan
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class DetermineNextPlanUseCaseTest {

    private val useCase = DetermineNextPlanUseCase(NoOpWorkoutRepository)

    @Test
    fun `single schedule always selects the first plan`() {
        val program = createProgram(
            scheduleType = ProgramScheduleType.SINGLE,
            plans = listOf(plan(id = 10L, name = "Основной", orderIndex = 0)),
        )

        val result = useCase.selectNextPlan(
            program = program,
            lastCompletedPlanId = 10L,
            today = DayOfWeek.WEDNESDAY,
        )

        assertEquals(10L, result.recommendedPlan?.id)
        assertTrue(result.isTodayScheduledDay)
    }

    @Test
    fun `alternating AB without history uses nextPlanOrderIndex`() {
        val program = createProgram(
            scheduleType = ProgramScheduleType.ALTERNATING_AB,
            nextPlanOrderIndex = 1,
            plans = listOf(
                plan(id = 1L, name = "План A", orderIndex = 0),
                plan(id = 2L, name = "План B", orderIndex = 1),
            ),
        )

        val result = useCase.selectNextPlan(
            program = program,
            lastCompletedPlanId = null,
            today = DayOfWeek.MONDAY,
        )

        assertEquals(2L, result.recommendedPlan?.id)
        assertTrue(result.isTodayScheduledDay)
    }

    @Test
    fun `alternating AB alternates based on last completed plan`() {
        val program = createProgram(
            scheduleType = ProgramScheduleType.ALTERNATING_AB,
            nextPlanOrderIndex = 0,
            plans = listOf(
                plan(id = 1L, name = "План A", orderIndex = 0),
                plan(id = 2L, name = "План B", orderIndex = 1),
            ),
        )

        val afterA = useCase.selectNextPlan(
            program = program,
            lastCompletedPlanId = 1L,
            today = DayOfWeek.MONDAY,
        )
        assertEquals(2L, afterA.recommendedPlan?.id)

        val afterB = useCase.selectNextPlan(
            program = program,
            lastCompletedPlanId = 2L,
            today = DayOfWeek.WEDNESDAY,
        )
        assertEquals(1L, afterB.recommendedPlan?.id)
    }

    @Test
    fun `weekly mon wed fri selects exact day when today matches`() {
        val program = createProgram(
            scheduleType = ProgramScheduleType.WEEKLY_THREE,
            weeklyPreset = ProgramWeeklyPreset.MON_WED_FRI,
            plans = listOf(
                plan(id = 1L, name = "Понедельник", orderIndex = 0, dayOfWeek = DayOfWeek.MONDAY.value),
                plan(id = 2L, name = "Среда", orderIndex = 1, dayOfWeek = DayOfWeek.WEDNESDAY.value),
                plan(id = 3L, name = "Пятница", orderIndex = 2, dayOfWeek = DayOfWeek.FRIDAY.value),
            ),
        )

        val result = useCase.selectNextPlan(
            program = program,
            lastCompletedPlanId = null,
            today = DayOfWeek.WEDNESDAY,
        )

        assertEquals(2L, result.recommendedPlan?.id)
        assertTrue(result.isTodayScheduledDay)
    }

    @Test
    fun `weekly mon wed fri on rest day selects closest upcoming day`() {
        val program = createProgram(
            scheduleType = ProgramScheduleType.WEEKLY_THREE,
            weeklyPreset = ProgramWeeklyPreset.MON_WED_FRI,
            plans = listOf(
                plan(id = 1L, name = "Понедельник", orderIndex = 0, dayOfWeek = DayOfWeek.MONDAY.value),
                plan(id = 2L, name = "Среда", orderIndex = 1, dayOfWeek = DayOfWeek.WEDNESDAY.value),
                plan(id = 3L, name = "Пятница", orderIndex = 2, dayOfWeek = DayOfWeek.FRIDAY.value),
            ),
        )

        val onTuesday = useCase.selectNextPlan(program, null, DayOfWeek.TUESDAY)
        assertEquals(2L, onTuesday.recommendedPlan?.id)
        assertFalse(onTuesday.isTodayScheduledDay)

        val onSunday = useCase.selectNextPlan(program, null, DayOfWeek.SUNDAY)
        assertEquals(1L, onSunday.recommendedPlan?.id)
        assertFalse(onSunday.isTodayScheduledDay)
    }

    @Test
    fun `weekly tue thu sat selects exact and upcoming days`() {
        val program = createProgram(
            scheduleType = ProgramScheduleType.WEEKLY_THREE,
            weeklyPreset = ProgramWeeklyPreset.TUE_THU_SAT,
            plans = listOf(
                plan(id = 11L, name = "Вторник", orderIndex = 0, dayOfWeek = DayOfWeek.TUESDAY.value),
                plan(id = 12L, name = "Четверг", orderIndex = 1, dayOfWeek = DayOfWeek.THURSDAY.value),
                plan(id = 13L, name = "Суббота", orderIndex = 2, dayOfWeek = DayOfWeek.SATURDAY.value),
            ),
        )

        val onSaturday = useCase.selectNextPlan(program, null, DayOfWeek.SATURDAY)
        assertEquals(13L, onSaturday.recommendedPlan?.id)
        assertTrue(onSaturday.isTodayScheduledDay)

        val onFriday = useCase.selectNextPlan(program, null, DayOfWeek.FRIDAY)
        assertEquals(13L, onFriday.recommendedPlan?.id)
        assertFalse(onFriday.isTodayScheduledDay)
    }

    private fun createProgram(
        scheduleType: ProgramScheduleType,
        weeklyPreset: ProgramWeeklyPreset? = null,
        nextPlanOrderIndex: Int = 0,
        plans: List<WorkoutPlan>,
    ): Program = Program(
        id = 100L,
        name = "Test",
        scheduleType = scheduleType,
        weeklyPreset = weeklyPreset,
        durationValue = 4,
        durationUnit = ProgramDurationUnit.WEEKS,
        isActive = true,
        isArchived = false,
        nextPlanOrderIndex = nextPlanOrderIndex,
        createdAtMillis = 1_000L,
        startedAtMillis = 1_000L,
        archivedAtMillis = null,
        plans = plans,
    )

    private fun plan(
        id: Long,
        name: String,
        orderIndex: Int,
        dayOfWeek: Int? = null,
    ): WorkoutPlan = WorkoutPlan(
        id = id,
        programId = 100L,
        name = name,
        orderIndex = orderIndex,
        dayOfWeek = dayOfWeek,
        exercises = emptyList(),
    )

    private object NoOpWorkoutRepository : WorkoutRepository {
        override suspend fun getActiveProgram(): Program? = null
        override suspend fun getInProgressSession(): WorkoutSession? = null
        override suspend fun getSession(sessionId: Long): WorkoutSession? = null
        override suspend fun getLastCompletedPlanIdForProgram(programId: Long): Long? = null
        override suspend fun hasCompletedSessionOnDate(workoutDate: String): Boolean = false
        override suspend fun getLastWeightsForExercises(exerciseIds: List<Long>): Map<Long, Double> = emptyMap()
        override suspend fun startSession(programId: Long, planId: Long): WorkoutSession =
            error("Not used")
        override suspend fun saveSetResult(setLog: WorkoutSetLog) = Unit
        override suspend fun completeSession(sessionId: Long, finishedAtMillis: Long): WorkoutSession =
            error("Not used")
        override suspend fun cancelSession(sessionId: Long, finishedAtMillis: Long) = Unit
        override suspend fun updateSessionNote(sessionId: Long, note: String?) = Unit
        override fun observeCompletedSessions(): Flow<List<WorkoutSession>> = emptyFlow()
    }
}
