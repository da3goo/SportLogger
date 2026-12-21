package com.sporttracker.app.feature.settings.data.serialization

import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.ExerciseType
import com.sporttracker.app.core.database.entity.ScheduleType
import com.sporttracker.app.core.database.entity.SessionStatus
import com.sporttracker.app.core.database.entity.WeeklyPreset
import kotlinx.serialization.Serializable

@Serializable
data class FullBackupEnvelope(
    val schemaVersion: Int,
    val fileType: String = FILE_TYPE_FULL_BACKUP,
    val exportedAtMillis: Long,
    val exercises: List<ExerciseBackupDto>,
    val programs: List<ProgramBackupDto>,
    val sessions: List<WorkoutSessionBackupDto>,
) {
    companion object {
        const val FILE_TYPE_FULL_BACKUP = "FULL_BACKUP"
    }
}

@Serializable
data class ExerciseBackupDto(
    val id: Long,
    val name: String,
    val normalizedName: String,
    val createdAtMillis: Long,
)

@Serializable
data class ProgramBackupDto(
    val id: Long,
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
    val plans: List<WorkoutPlanBackupDto>,
)

@Serializable
data class WorkoutPlanBackupDto(
    val id: Long,
    val name: String,
    val orderIndex: Int,
    val dayOfWeek: Int? = null,
    val exercises: List<PlanExerciseBackupDto>,
)

@Serializable
data class PlanExerciseBackupDto(
    val exerciseId: Long,
    val orderIndex: Int,
    val targetSets: Int,
    val exerciseType: ExerciseType,
    val targetDurationSeconds: Int? = null,
    val restSeconds: Int,
    val description: String? = null,
)

@Serializable
data class WorkoutSessionBackupDto(
    val programId: Long? = null,
    val planId: Long? = null,
    val programNameSnapshot: String,
    val planNameSnapshot: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long? = null,
    val totalDurationSeconds: Long = 0L,
    val workoutDate: String,
    val status: SessionStatus,
    val note: String? = null,
    val exerciseLogs: List<WorkoutExerciseLogBackupDto>,
)

@Serializable
data class WorkoutExerciseLogBackupDto(
    val exerciseId: Long? = null,
    val exerciseNameSnapshot: String,
    val exerciseTypeSnapshot: ExerciseType,
    val orderIndex: Int,
    val targetSetsSnapshot: Int,
    val targetDurationSecondsSnapshot: Int? = null,
    val restSecondsSnapshot: Int,
    val description: String? = null,
    val sets: List<WorkoutSetLogBackupDto>,
)

@Serializable
data class WorkoutSetLogBackupDto(
    val setNumber: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Float? = null,
    val completedAtMillis: Long? = null,
    val isCompleted: Boolean = false,
)

sealed class BackupJsonException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause) {

    class UnsupportedSchemaVersion(
        val foundVersion: Int,
        val maxSupported: Int,
    ) : BackupJsonException(
        "Версия схемы файла ($foundVersion) не поддерживается (поддерживается до v$maxSupported).",
    )

    class InvalidJsonFormat(cause: Throwable?) : BackupJsonException(
        "Некорректный формат JSON-файла бэкапа.",
        cause,
    )

    class InvalidBackupData(reason: String) : BackupJsonException(reason)
}
