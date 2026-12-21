package com.sporttracker.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity
import kotlinx.coroutines.flow.Flow

data class ExerciseLastWeightRow(
    val exerciseId: Long,
    val weightKg: Double,
)

data class ExerciseLastRepsRow(
    val exerciseId: Long,
    val reps: Int,
)

data class ExerciseLastDistanceRow(
    val exerciseId: Long,
    val distanceKm: Float,
    val durationSeconds: Int?,
)

@Dao
interface WorkoutSessionDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY startedAtMillis ASC")
    suspend fun getAllSessionsWithDetails(): List<WorkoutSessionWithDetails>

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllSessions()

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = :status ORDER BY startedAtMillis DESC")
    fun observeSessionsByStatus(status: SessionStatus = SessionStatus.COMPLETED): Flow<List<WorkoutSessionWithDetails>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionWithDetails(sessionId: Long): WorkoutSessionWithDetails?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSessionWithDetails(sessionId: Long): Flow<WorkoutSessionWithDetails?>

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getInProgressSession(): WorkoutSessionWithDetails?

    @Query(
        """
        SELECT * FROM workout_sessions
        WHERE programId = :programId
          AND status = 'COMPLETED'
        ORDER BY finishedAtMillis DESC, startedAtMillis DESC, id DESC
        LIMIT 1
        """,
    )
    suspend fun getLastCompletedSessionForProgram(programId: Long): WorkoutSessionEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM workout_sessions
            WHERE workoutDate = :workoutDate
              AND status = 'COMPLETED'
        )
        """,
    )
    suspend fun hasCompletedSessionOnDate(workoutDate: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExerciseLogs(logs: List<WorkoutExerciseLogEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSetLog(setLog: WorkoutSetLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSetLogs(setLogs: List<WorkoutSetLogEntity>): List<Long>

    @Update
    suspend fun updateSetLog(setLog: WorkoutSetLogEntity)

    @Query(
        """
        SELECT sl.weightKg
        FROM workout_set_logs AS sl
        INNER JOIN workout_exercise_logs AS el ON sl.exerciseLogId = el.id
        INNER JOIN workout_sessions AS ws ON el.sessionId = ws.id
        WHERE el.exerciseId = :exerciseId
          AND sl.isCompleted = 1
          AND sl.weightKg IS NOT NULL
          AND ws.status != 'CANCELLED'
        ORDER BY sl.completedAtMillis DESC, sl.id DESC
        LIMIT 1
        """,
    )
    suspend fun getLastWeightForExercise(exerciseId: Long): Double?

    @Query(
        """
        SELECT sl.reps
        FROM workout_set_logs AS sl
        INNER JOIN workout_exercise_logs AS el ON sl.exerciseLogId = el.id
        INNER JOIN workout_sessions AS ws ON el.sessionId = ws.id
        WHERE el.exerciseId = :exerciseId
          AND sl.isCompleted = 1
          AND sl.reps IS NOT NULL
          AND ws.status != 'CANCELLED'
        ORDER BY sl.completedAtMillis DESC, sl.id DESC
        LIMIT 1
        """,
    )
    suspend fun getLastRepsForExercise(exerciseId: Long): Int?

    @Query(
        """
        SELECT el.exerciseId AS exerciseId, sl.weightKg AS weightKg
        FROM workout_set_logs AS sl
        INNER JOIN workout_exercise_logs AS el ON sl.exerciseLogId = el.id
        INNER JOIN workout_sessions AS ws ON el.sessionId = ws.id
        WHERE el.exerciseId IN (:exerciseIds)
          AND sl.isCompleted = 1
          AND sl.weightKg IS NOT NULL
          AND ws.status != 'CANCELLED'
        ORDER BY sl.completedAtMillis DESC, sl.id DESC
        """,
    )
    suspend fun getCompletedWeightsForExercises(exerciseIds: List<Long>): List<ExerciseLastWeightRow>

    @Query(
        """
        SELECT el.exerciseId AS exerciseId, sl.reps AS reps
        FROM workout_set_logs AS sl
        INNER JOIN workout_exercise_logs AS el ON sl.exerciseLogId = el.id
        INNER JOIN workout_sessions AS ws ON el.sessionId = ws.id
        WHERE el.exerciseId IN (:exerciseIds)
          AND sl.isCompleted = 1
          AND sl.reps IS NOT NULL
          AND ws.status != 'CANCELLED'
        ORDER BY sl.completedAtMillis DESC, sl.id DESC
        """,
    )
    suspend fun getCompletedRepsForExercises(exerciseIds: List<Long>): List<ExerciseLastRepsRow>

    @Query(
        """
        SELECT el.exerciseId AS exerciseId, sl.distanceKm AS distanceKm, sl.durationSeconds AS durationSeconds
        FROM workout_set_logs AS sl
        INNER JOIN workout_exercise_logs AS el ON sl.exerciseLogId = el.id
        INNER JOIN workout_sessions AS ws ON el.sessionId = ws.id
        WHERE el.exerciseId IN (:exerciseIds)
          AND sl.isCompleted = 1
          AND sl.distanceKm IS NOT NULL
          AND ws.status != 'CANCELLED'
        ORDER BY sl.completedAtMillis DESC, sl.id DESC
        """,
    )
    suspend fun getCompletedDistancesForExercises(exerciseIds: List<Long>): List<ExerciseLastDistanceRow>

    @Query(
        """
        UPDATE workout_sessions
        SET status = :status,
            finishedAtMillis = :finishedAtMillis,
            totalDurationSeconds = :totalDurationSeconds
        WHERE id = :sessionId
        """,
    )
    suspend fun completeSession(
        sessionId: Long,
        finishedAtMillis: Long,
        totalDurationSeconds: Long,
        status: SessionStatus = SessionStatus.COMPLETED,
    )

    @Query("UPDATE workout_sessions SET note = :note WHERE id = :sessionId")
    suspend fun updateSessionNote(sessionId: Long, note: String?)
}
