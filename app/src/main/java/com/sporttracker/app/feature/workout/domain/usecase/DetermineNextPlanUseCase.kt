package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.WorkoutPlan
import com.sporttracker.app.feature.workout.domain.model.NextPlanSelection
import com.sporttracker.app.feature.workout.domain.model.WorkoutStartInfo
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class DetermineNextPlanUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) {
    suspend operator fun invoke(
        today: DayOfWeek = LocalDate.now().dayOfWeek,
        todayDate: LocalDate = LocalDate.now(),
    ): WorkoutStartInfo? {
        val activeProgram = workoutRepository.getActiveProgram() ?: return null
        val sortedPlans = activeProgram.plans.sortedBy { it.orderIndex }
        val lastCompletedPlanId = workoutRepository.getLastCompletedPlanIdForProgram(activeProgram.id)
        val selection = selectNextPlan(
            program = activeProgram,
            lastCompletedPlanId = lastCompletedPlanId,
            today = today,
        )
        val inProgressSession = workoutRepository.getInProgressSession()
        val hasCompletedWorkoutToday = workoutRepository.hasCompletedSessionOnDate(
            todayDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
        )
        val exerciseIds = selection.recommendedPlan
            ?.exercises
            ?.map { it.exerciseId }
            ?.distinct()
            .orEmpty()
        val lastWeights = workoutRepository.getLastWeightsForExercises(exerciseIds)

        return WorkoutStartInfo(
            program = activeProgram,
            recommendedPlan = selection.recommendedPlan,
            availablePlans = sortedPlans,
            isTodayScheduledDay = selection.isTodayScheduledDay,
            inProgressSession = inProgressSession,
            lastWeightsByExerciseId = lastWeights,
            hasCompletedWorkoutToday = hasCompletedWorkoutToday,
        )
    }

    fun selectNextPlan(
        program: Program,
        lastCompletedPlanId: Long?,
        today: DayOfWeek,
    ): NextPlanSelection {
        val sortedPlans = program.plans.sortedBy { it.orderIndex }
        if (sortedPlans.isEmpty()) {
            return NextPlanSelection(recommendedPlan = null, isTodayScheduledDay = false)
        }

        return when (program.scheduleType) {
            ProgramScheduleType.SINGLE -> NextPlanSelection(
                recommendedPlan = sortedPlans.first(),
                isTodayScheduledDay = true,
            )

            ProgramScheduleType.ALTERNATING_AB -> {
                val lastIndex = lastCompletedPlanId?.let { id ->
                    sortedPlans.indexOfFirst { it.id == id }
                } ?: -1
                val nextPlan = if (lastIndex >= 0) {
                    sortedPlans[(lastIndex + 1) % sortedPlans.size]
                } else {
                    sortedPlans.firstOrNull { it.orderIndex == program.nextPlanOrderIndex }
                        ?: sortedPlans.getOrElse(program.nextPlanOrderIndex.mod(sortedPlans.size)) {
                            sortedPlans.first()
                        }
                }
                NextPlanSelection(
                    recommendedPlan = nextPlan,
                    isTodayScheduledDay = true,
                )
            }

            ProgramScheduleType.WEEKLY_THREE -> {
                val todayValue = today.value
                val exactMatch = sortedPlans.firstOrNull { it.dayOfWeek == todayValue }
                if (exactMatch != null) {
                    NextPlanSelection(
                        recommendedPlan = exactMatch,
                        isTodayScheduledDay = true,
                    )
                } else {
                    val closestUpcoming = sortedPlans
                        .filter { it.dayOfWeek != null }
                        .minByOrNull { plan ->
                            val planDay = plan.dayOfWeek!!
                            val diff = (planDay - todayValue + 7) % 7
                            if (diff == 0) 7 else diff
                        }
                        ?: sortedPlans.first()
                    NextPlanSelection(
                        recommendedPlan = closestUpcoming,
                        isTodayScheduledDay = false,
                    )
                }
            }
        }
    }
}
