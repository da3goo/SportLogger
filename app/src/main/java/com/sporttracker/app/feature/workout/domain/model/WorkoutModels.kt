package com.sporttracker.app.feature.workout.domain.model

import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.WorkoutPlan

enum class WorkoutSessionStatus {
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
}

enum class WorkoutExerciseType {
    WEIGHT_REPS,
    TIMER,
    DISTANCE,
}

data class WorkoutSetLog(
    val id: Long,
    val exerciseLogId: Long,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int? = null,
    val durationSeconds: Int?,
    val distanceKm: Float? = null,
    val completedAtMillis: Long?,
    val isCompleted: Boolean,
)

data class WorkoutExerciseLog(
    val id: Long,
    val sessionId: Long,
    val exerciseId: Long?,
    val name: String,
    val exerciseType: WorkoutExerciseType,
    val orderIndex: Int,
    val targetSets: Int,
    val targetDurationSeconds: Int?,
    val restSeconds: Int,
    val description: String? = null,
    val suggestedWeightKg: Double? = null,
    val suggestedReps: Int? = null,
    val suggestedDistanceKm: Float? = null,
    val suggestedDurationSeconds: Int? = null,
    val sets: List<WorkoutSetLog>,
)

data class WorkoutSession(
    val id: Long,
    val programId: Long?,
    val planId: Long?,
    val programName: String,
    val planName: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long?,
    val totalDurationSeconds: Long,
    val workoutDate: String,
    val status: WorkoutSessionStatus,
    val note: String? = null,
    val exerciseLogs: List<WorkoutExerciseLog>,
)

data class NextPlanSelection(
    val recommendedPlan: WorkoutPlan?,
    val isTodayScheduledDay: Boolean,
)

data class WorkoutStartInfo(
    val program: Program,
    val recommendedPlan: WorkoutPlan?,
    val availablePlans: List<WorkoutPlan>,
    val isTodayScheduledDay: Boolean,
    val inProgressSession: WorkoutSession?,
    val lastWeightsByExerciseId: Map<Long, Double>,
    val hasCompletedWorkoutToday: Boolean = false,
)
