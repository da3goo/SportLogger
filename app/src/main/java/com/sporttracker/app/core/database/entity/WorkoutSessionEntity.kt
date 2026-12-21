package com.sporttracker.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["programId"]),
        Index(value = ["planId"]),
        Index(value = ["workoutDate"]),
        Index(value = ["status"]),
    ],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val programId: Long?,
    val planId: Long?,
    val programNameSnapshot: String,
    val planNameSnapshot: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long? = null,
    val totalDurationSeconds: Long = 0L,
    val workoutDate: String,
    val status: SessionStatus = SessionStatus.IN_PROGRESS,
    val note: String? = null,
)
