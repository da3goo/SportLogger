package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import javax.inject.Inject

class CompleteSetUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) {
    suspend operator fun invoke(
        setLog: WorkoutSetLog,
        weightKg: Double? = setLog.weightKg,
        reps: Int? = setLog.reps,
        durationSeconds: Int? = setLog.durationSeconds,
        distanceKm: Float? = setLog.distanceKm,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): WorkoutSetLog {
        val updated = setLog.copy(
            weightKg = weightKg,
            reps = reps,
            durationSeconds = durationSeconds,
            distanceKm = distanceKm,
            completedAtMillis = completedAtMillis,
            isCompleted = true,
        )
        workoutRepository.saveSetResult(updated)
        return updated
    }
}
