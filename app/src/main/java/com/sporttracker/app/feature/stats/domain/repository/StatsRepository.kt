package com.sporttracker.app.feature.stats.domain.repository

import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryDetail
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryItem
import kotlinx.coroutines.flow.Flow

interface StatsRepository {
    fun observeCompletedWorkouts(): Flow<List<WorkoutHistoryItem>>
    fun observeCompletedWorkoutDetails(): Flow<List<WorkoutHistoryDetail>>
    fun observeWorkoutDetail(sessionId: Long): Flow<WorkoutHistoryDetail?>
    suspend fun getWorkoutDetail(sessionId: Long): WorkoutHistoryDetail?
    suspend fun deleteWorkoutSession(sessionId: Long)
}
