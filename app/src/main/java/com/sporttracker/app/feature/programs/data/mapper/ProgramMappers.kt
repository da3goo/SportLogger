package com.sporttracker.app.feature.programs.data.mapper

import com.sporttracker.app.core.database.dao.PlanExerciseWithDefinition
import com.sporttracker.app.core.database.dao.ProgramWithPlans
import com.sporttracker.app.core.database.dao.WorkoutPlanWithExercises
import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.ScheduleType
import com.sporttracker.app.core.database.entity.WeeklyPreset
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset
import com.sporttracker.app.feature.programs.domain.model.WorkoutPlan
import java.time.DayOfWeek

fun ProgramWithPlans.toDomain(): Program = Program(
    id = program.id,
    name = program.name,
    scheduleType = program.scheduleType.toDomain(),
    weeklyPreset = program.weeklyPreset?.toDomain(),
    durationValue = program.durationValue,
    durationUnit = program.durationUnit.toDomain(),
    isActive = program.isActive,
    isArchived = program.isArchived,
    nextPlanOrderIndex = program.nextPlanOrderIndex,
    createdAtMillis = program.createdAtMillis,
    startedAtMillis = program.startedAtMillis,
    archivedAtMillis = program.archivedAtMillis,
    plans = plans
        .sortedBy { it.plan.orderIndex }
        .map { it.toDomain() },
)

fun WorkoutPlanWithExercises.toDomain(): WorkoutPlan = WorkoutPlan(
    id = plan.id,
    programId = plan.programId,
    name = plan.name,
    orderIndex = plan.orderIndex,
    dayOfWeek = plan.dayOfWeek,
    exercises = exercises
        .sortedBy { it.planExercise.orderIndex }
        .map { it.toDomain() },
)

fun PlanExerciseWithDefinition.toDomain(): PlanExercise = PlanExercise(
    id = planExercise.id,
    planId = planExercise.planId,
    exerciseId = planExercise.exerciseId,
    name = exercise.name,
    orderIndex = planExercise.orderIndex,
    targetSets = planExercise.targetSets,
    exerciseType = planExercise.exerciseType.toDomain(),
    targetDurationSeconds = planExercise.targetDurationSeconds,
    restSeconds = planExercise.restSeconds,
    description = planExercise.description,
)

fun ScheduleType.toDomain(): ProgramScheduleType = when (this) {
    ScheduleType.SINGLE -> ProgramScheduleType.SINGLE
    ScheduleType.ALTERNATING_AB -> ProgramScheduleType.ALTERNATING_AB
    ScheduleType.WEEKLY_THREE -> ProgramScheduleType.WEEKLY_THREE
}

fun ProgramScheduleType.toEntity(): ScheduleType = when (this) {
    ProgramScheduleType.SINGLE -> ScheduleType.SINGLE
    ProgramScheduleType.ALTERNATING_AB -> ScheduleType.ALTERNATING_AB
    ProgramScheduleType.WEEKLY_THREE -> ScheduleType.WEEKLY_THREE
}

fun WeeklyPreset.toDomain(): ProgramWeeklyPreset = when (this) {
    WeeklyPreset.MON_WED_FRI -> ProgramWeeklyPreset.MON_WED_FRI
    WeeklyPreset.TUE_THU_SAT -> ProgramWeeklyPreset.TUE_THU_SAT
}

fun ProgramWeeklyPreset.toEntity(): WeeklyPreset = when (this) {
    ProgramWeeklyPreset.MON_WED_FRI -> WeeklyPreset.MON_WED_FRI
    ProgramWeeklyPreset.TUE_THU_SAT -> WeeklyPreset.TUE_THU_SAT
}

fun DurationUnit.toDomain(): ProgramDurationUnit = when (this) {
    DurationUnit.WEEKS -> ProgramDurationUnit.WEEKS
    DurationUnit.DAYS -> ProgramDurationUnit.DAYS
    DurationUnit.UNSPECIFIED -> ProgramDurationUnit.UNSPECIFIED
}

fun ProgramDurationUnit.toEntity(): DurationUnit = when (this) {
    ProgramDurationUnit.WEEKS -> DurationUnit.WEEKS
    ProgramDurationUnit.DAYS -> DurationUnit.DAYS
    ProgramDurationUnit.UNSPECIFIED -> DurationUnit.UNSPECIFIED
}

fun ExerciseType.toDomain(): ProgramExerciseType = when (this) {
    ExerciseType.WEIGHT_REPS -> ProgramExerciseType.WEIGHT_REPS
    ExerciseType.TIMER -> ProgramExerciseType.TIMER
    ExerciseType.DISTANCE -> ProgramExerciseType.DISTANCE
}

fun ProgramExerciseType.toEntity(): ExerciseType = when (this) {
    ProgramExerciseType.WEIGHT_REPS -> ExerciseType.WEIGHT_REPS
    ProgramExerciseType.TIMER -> ExerciseType.TIMER
    ProgramExerciseType.DISTANCE -> ExerciseType.DISTANCE
}

fun buildDefaultPlansForSchedule(
    scheduleType: ProgramScheduleType,
    weeklyPreset: ProgramWeeklyPreset?,
): List<WorkoutPlanEntity> = when (scheduleType) {
    ProgramScheduleType.SINGLE -> listOf(
        WorkoutPlanEntity(
            programId = 0L,
            name = "Основной план",
            orderIndex = 0,
            dayOfWeek = null,
        ),
    )

    ProgramScheduleType.ALTERNATING_AB -> listOf(
        WorkoutPlanEntity(
            programId = 0L,
            name = "План A",
            orderIndex = 0,
            dayOfWeek = null,
        ),
        WorkoutPlanEntity(
            programId = 0L,
            name = "План B",
            orderIndex = 1,
            dayOfWeek = null,
        ),
    )

    ProgramScheduleType.WEEKLY_THREE -> {
        val days = weeklyDaysForPreset(requireNotNull(weeklyPreset) {
            "Weekly preset is required for WEEKLY_THREE schedule"
        })
        days.mapIndexed { index, (dayName, isoDay) ->
            WorkoutPlanEntity(
                programId = 0L,
                name = dayName,
                orderIndex = index,
                dayOfWeek = isoDay,
            )
        }
    }
}

fun weeklyDaysForPreset(preset: ProgramWeeklyPreset): List<Pair<String, Int>> = when (preset) {
    ProgramWeeklyPreset.MON_WED_FRI -> listOf(
        "Понедельник" to DayOfWeek.MONDAY.value,
        "Среда" to DayOfWeek.WEDNESDAY.value,
        "Пятница" to DayOfWeek.FRIDAY.value,
    )

    ProgramWeeklyPreset.TUE_THU_SAT -> listOf(
        "Вторник" to DayOfWeek.TUESDAY.value,
        "Четверг" to DayOfWeek.THURSDAY.value,
        "Суббота" to DayOfWeek.SATURDAY.value,
    )
}
