package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import javax.inject.Inject

class StartWorkoutSessionUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) {
    suspend operator fun invoke(
        programId: Long,
        planId: Long,
        replaceInProgress: Boolean = true,
    ): WorkoutSession {
        if (replaceInProgress) {
            val existing = workoutRepository.getInProgressSession()
            if (existing != null) {
                workoutRepository.cancelSession(existing.id)
            }
        }
        return workoutRepository.startSession(programId = programId, planId = planId)
    }
}
