package com.sporttracker.app.feature.settings.domain.repository

data class BackupRestoreSummary(
    val programsCount: Int,
    val archivedProgramsCount: Int,
    val exercisesCount: Int,
    val sessionsCount: Int,
)

interface BackupRepository {
    suspend fun exportFullBackupToJson(): String
    suspend fun importFullBackupFromJson(jsonText: String): BackupRestoreSummary
}
