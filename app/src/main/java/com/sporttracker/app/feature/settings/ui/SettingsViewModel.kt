package com.sporttracker.app.feature.settings.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sporttracker.app.feature.settings.data.preferences.TimerPreferences
import com.sporttracker.app.feature.settings.data.preferences.TimerPreferencesRepository
import com.sporttracker.app.feature.settings.data.storage.BackupTransferHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isBusy: Boolean = false,
    val pendingBackupRestoreUri: Uri? = null,
    val timerSoundEnabled: Boolean = true,
    val timerVibrationEnabled: Boolean = true,
    val floatingTimerEnabled: Boolean = false,
    val interExerciseRestSeconds: Int = TimerPreferences.DEFAULT_INTER_EXERCISE_REST_SECONDS,
)

sealed interface SettingsEffect {
    data class LaunchFullBackupExportSaf(val suggestedFileName: String) : SettingsEffect
    data class ShowMessage(val message: String) : SettingsEffect
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val backupTransferHelper: BackupTransferHelper,
    private val timerPreferencesRepository: TimerPreferencesRepository,
) : ViewModel() {

    private val isBusy = MutableStateFlow(false)
    private val pendingBackupRestoreUri = MutableStateFlow<Uri?>(null)

    private val _effects = MutableSharedFlow<SettingsEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<SettingsEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        isBusy,
        pendingBackupRestoreUri,
        timerPreferencesRepository.preferences,
    ) { busy, restoreUri, timerPrefs ->
        SettingsUiState(
            isBusy = busy,
            pendingBackupRestoreUri = restoreUri,
            timerSoundEnabled = timerPrefs.soundEnabled,
            timerVibrationEnabled = timerPrefs.vibrationEnabled,
            floatingTimerEnabled = timerPrefs.floatingTimerEnabled,
            interExerciseRestSeconds = timerPrefs.interExerciseRestSeconds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setTimerSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            timerPreferencesRepository.setSoundEnabled(enabled)
        }
    }

    fun setTimerVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            timerPreferencesRepository.setVibrationEnabled(enabled)
        }
    }

    fun setFloatingTimerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            timerPreferencesRepository.setFloatingTimerEnabled(enabled)
        }
    }

    fun setInterExerciseRestSeconds(seconds: Int) {
        viewModelScope.launch {
            timerPreferencesRepository.setInterExerciseRestSeconds(seconds)
        }
    }

    fun requestFullBackupExport() {
        _effects.tryEmit(
            SettingsEffect.LaunchFullBackupExportSaf(
                suggestedFileName = backupTransferHelper.suggestedBackupFileName(),
            ),
        )
    }

    fun onExportFullBackupUriSelected(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            isBusy.value = true
            backupTransferHelper.exportFullBackupToUri(uri)
                .onSuccess {
                    _effects.emit(SettingsEffect.ShowMessage("Полный бэкап сохранён."))
                }
                .onFailure { error ->
                    _effects.emit(
                        SettingsEffect.ShowMessage(error.message ?: "Ошибка создания бэкапа."),
                    )
                }
            isBusy.value = false
        }
    }

    fun onImportFullBackupUriSelected(uri: Uri?) {
        if (uri == null) return
        pendingBackupRestoreUri.value = uri
    }

    fun dismissFullBackupRestore() {
        pendingBackupRestoreUri.value = null
    }

    fun confirmFullBackupRestore() {
        val uri = pendingBackupRestoreUri.value ?: return
        pendingBackupRestoreUri.value = null

        viewModelScope.launch {
            isBusy.value = true
            backupTransferHelper.importFullBackupFromUri(uri)
                .onSuccess { summary ->
                    val totalPrograms = summary.programsCount + summary.archivedProgramsCount
                    _effects.emit(
                        SettingsEffect.ShowMessage(
                            "Восстановлено: программ $totalPrograms (в архиве ${summary.archivedProgramsCount}), тренировок ${summary.sessionsCount}.",
                        ),
                    )
                }
                .onFailure { error ->
                    _effects.emit(
                        SettingsEffect.ShowMessage(error.message ?: "Ошибка восстановления бэкапа."),
                    )
                }
            isBusy.value = false
        }
    }
}
