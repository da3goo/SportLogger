package com.sporttracker.app.feature.workout.domain.repository

import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    suspend fun getActiveProgram(): Program?
    suspend fun getInProgressSession(): WorkoutSession?
    suspend fun getSession(sessionId: Long): WorkoutSession?
    suspend fun getLastCompletedPlanIdForProgram(programId: Long): Long?
    suspend fun hasCompletedSessionOnDate(workoutDate: String): Boolean
    suspend fun getLastWeightsForExercises(exerciseIds: List<Long>): Map<Long, Double>
    suspend fun startSession(programId: Long, planId: Long): WorkoutSession
    suspend fun saveSetResult(setLog: WorkoutSetLog)
    suspend fun completeSession(
        sessionId: Long,
        finishedAtMillis: Long = System.currentTimeMillis(),
    ): WorkoutSession

    suspend fun cancelSession(
        sessionId: Long,
        finishedAtMillis: Long = System.currentTimeMillis(),
    )

    suspend fun updateSessionNote(sessionId: Long, note: String?)

    fun observeCompletedSessions(): Flow<List<WorkoutSession>>
}
