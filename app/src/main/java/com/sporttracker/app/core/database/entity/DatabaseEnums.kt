package com.sporttracker.app.core.database.entity

enum class ScheduleType {
    SINGLE,
    ALTERNATING_AB,
    WEEKLY_THREE,
}

enum class WeeklyPreset {
    MON_WED_FRI,
    TUE_THU_SAT,
}

enum class DurationUnit {
    WEEKS,
    DAYS,
    UNSPECIFIED,
}

enum class ExerciseType {
    WEIGHT_REPS,
    TIMER,
    DISTANCE,
}

enum class SessionStatus {
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
}
