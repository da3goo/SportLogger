package com.sporttracker.app.feature.programs.domain.model

enum class ProgramScheduleType {
    SINGLE,
    ALTERNATING_AB,
    WEEKLY_THREE,
}

enum class ProgramWeeklyPreset {
    MON_WED_FRI,
    TUE_THU_SAT,
}

enum class ProgramDurationUnit {
    WEEKS,
    DAYS,
    UNSPECIFIED,
}

enum class ProgramExerciseType {
    WEIGHT_REPS,
    TIMER,
    DISTANCE,
}

data class Program(
    val id: Long,
    val name: String,
    val scheduleType: ProgramScheduleType,
    val weeklyPreset: ProgramWeeklyPreset?,
    val durationValue: Int,
    val durationUnit: ProgramDurationUnit,
    val isActive: Boolean,
    val isArchived: Boolean,
    val nextPlanOrderIndex: Int,
    val createdAtMillis: Long,
    val startedAtMillis: Long?,
    val archivedAtMillis: Long?,
    val plans: List<WorkoutPlan>,
)

data class WorkoutPlan(
    val id: Long,
    val programId: Long,
    val name: String,
    val orderIndex: Int,
    val dayOfWeek: Int?,
    val exercises: List<PlanExercise>,
)

data class PlanExercise(
    val id: Long,
    val planId: Long,
    val exerciseId: Long,
    val name: String,
    val orderIndex: Int,
    val targetSets: Int,
    val exerciseType: ProgramExerciseType,
    val targetDurationSeconds: Int?,
    val restSeconds: Int,
    val description: String? = null,
)

data class CreateProgramRequest(
    val name: String,
    val scheduleType: ProgramScheduleType,
    val weeklyPreset: ProgramWeeklyPreset?,
    val durationValue: Int,
    val durationUnit: ProgramDurationUnit,
    val makeActive: Boolean,
)

data class SavePlanExerciseRequest(
    val planId: Long,
    val planExerciseId: Long? = null,
    val name: String,
    val targetSets: Int,
    val exerciseType: ProgramExerciseType,
    val targetDurationSeconds: Int?,
    val restSeconds: Int,
    val description: String? = null,
)
