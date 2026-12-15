package com.sporttracker.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "programs",
    indices = [
        Index(value = ["isActive"]),
        Index(value = ["isArchived"]),
    ],
)
data class ProgramEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val scheduleType: ScheduleType,
    val weeklyPreset: WeeklyPreset? = null,
    val durationValue: Int,
    val durationUnit: DurationUnit,
    val isActive: Boolean = false,
    val isArchived: Boolean = false,
    val nextPlanOrderIndex: Int = 0,
    val createdAtMillis: Long,
    val startedAtMillis: Long? = null,
    val archivedAtMillis: Long? = null,
)
