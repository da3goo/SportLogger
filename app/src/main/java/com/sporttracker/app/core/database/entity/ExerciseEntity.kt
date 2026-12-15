package com.sporttracker.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Canonical exercise definition shared across programs and workout logs
 * to enable cross-program last-weight lookup and Stage 2 progress charts.
 */
@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["normalizedName"], unique = true),
    ],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val normalizedName: String,
    val createdAtMillis: Long,
)
