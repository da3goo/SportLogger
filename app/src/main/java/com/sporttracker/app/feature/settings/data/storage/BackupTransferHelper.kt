package com.sporttracker.app.feature.settings.data.storage

import android.net.Uri
import com.sporttracker.app.feature.programs.data.storage.ProgramFileStorage
import com.sporttracker.app.feature.settings.domain.repository.BackupRepository
import com.sporttracker.app.feature.settings.domain.repository.BackupRestoreSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupTransferHelper @Inject constructor(
    private val backupRepository: BackupRepository,
    private val fileStorage: ProgramFileStorage,
) {
    suspend fun exportFullBackupToUri(uri: Uri): Result<Unit> = runCatching {
        val jsonText = backupRepository.exportFullBackupToJson()
        fileStorage.writeText(uri, jsonText)
    }

    suspend fun importFullBackupFromUri(uri: Uri): Result<BackupRestoreSummary> = runCatching {
        val jsonText = fileStorage.readText(uri)
        backupRepository.importFullBackupFromJson(jsonText)
    }

    fun suggestedBackupFileName(date: LocalDate = LocalDate.now()): String {
        val formattedDate = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "sport_tracker_backup_$formattedDate.json"
    }
}
