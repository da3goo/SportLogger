package com.sporttracker.app.feature.workout.domain.usecase

import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import javax.inject.Inject

class FinishWorkoutSessionUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
) {
    suspend fun complete(
        sessionId: Long,
        finishedAtMillis: Long = System.currentTimeMillis(),
    ): WorkoutSession = workoutRepository.completeSession(
        sessionId = sessionId,
        finishedAtMillis = finishedAtMillis,
    )

    suspend fun cancel(
        sessionId: Long,
        finishedAtMillis: Long = System.currentTimeMillis(),
    ) {
        workoutRepository.cancelSession(
            sessionId = sessionId,
            finishedAtMillis = finishedAtMillis,
        )
    }
}
