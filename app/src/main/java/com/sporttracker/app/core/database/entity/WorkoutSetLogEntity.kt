package com.sporttracker.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_set_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseLogId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["exerciseLogId"]),
    ],
)
data class WorkoutSetLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val exerciseLogId: Long,
    val setNumber: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Float? = null,
    val completedAtMillis: Long? = null,
    val isCompleted: Boolean = false,
)
