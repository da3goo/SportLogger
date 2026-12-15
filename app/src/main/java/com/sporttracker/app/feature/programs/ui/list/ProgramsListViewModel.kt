package com.sporttracker.app.feature.programs.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sporttracker.app.feature.programs.domain.model.CreateProgramRequest
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset
import com.sporttracker.app.feature.programs.domain.repository.ProgramRepository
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

enum class ProgramsFilterTab {
    ACTIVE,
    ARCHIVED,
}

data class ProgramsListUiState(
    val programs: List<Program> = emptyList(),
    val archivedPrograms: List<Program> = emptyList(),
    val selectedTab: ProgramsFilterTab = ProgramsFilterTab.ACTIVE,
    val isCreateSheetVisible: Boolean = false,
)

sealed interface ProgramsListEffect {
    data class OpenProgramDetail(val programId: Long) : ProgramsListEffect
    data class ShowMessage(val message: String) : ProgramsListEffect
}

@HiltViewModel
class ProgramsListViewModel @Inject constructor(
    private val programRepository: ProgramRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(ProgramsFilterTab.ACTIVE)
    private val isCreateSheetVisible = MutableStateFlow(false)

    private val _effects = MutableSharedFlow<ProgramsListEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<ProgramsListEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<ProgramsListUiState> = combine(
        programRepository.observeNonArchivedPrograms(),
        programRepository.observeArchivedPrograms(),
        selectedTab,
        isCreateSheetVisible,
    ) { active, archived, tab, showSheet ->
        ProgramsListUiState(
            programs = active,
            archivedPrograms = archived,
            selectedTab = tab,
            isCreateSheetVisible = showSheet,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgramsListUiState(),
    )

    fun selectTab(tab: ProgramsFilterTab) {
        selectedTab.value = tab
    }

    fun openCreateSheet() {
        isCreateSheetVisible.value = true
    }

    fun closeCreateSheet() {
        isCreateSheetVisible.value = false
    }

    fun createProgram(
        name: String,
        scheduleType: ProgramScheduleType,
        weeklyPreset: ProgramWeeklyPreset?,
        durationValue: Int,
        durationUnit: ProgramDurationUnit,
        makeActive: Boolean,
    ) {
        viewModelScope.launch {
            runCatching {
                programRepository.createProgram(
                    CreateProgramRequest(
                        name = name,
                        scheduleType = scheduleType,
                        weeklyPreset = weeklyPreset,
                        durationValue = durationValue,
                        durationUnit = durationUnit,
                        makeActive = makeActive,
                    ),
                )
            }.onSuccess { newId ->
                isCreateSheetVisible.value = false
                selectedTab.value = ProgramsFilterTab.ACTIVE
                _effects.tryEmit(ProgramsListEffect.OpenProgramDetail(newId))
            }.onFailure { err ->
                _effects.tryEmit(
                    ProgramsListEffect.ShowMessage(err.message ?: "Не удалось создать программу."),
                )
            }
        }
    }

    fun setActiveProgram(programId: Long) {
        viewModelScope.launch {
            programRepository.setActiveProgram(programId)
            _effects.tryEmit(ProgramsListEffect.ShowMessage("Активная программа обновлена"))
        }
    }

    fun archiveProgram(programId: Long) {
        viewModelScope.launch {
            programRepository.archiveProgram(programId)
            _effects.tryEmit(ProgramsListEffect.ShowMessage("Программа перенесена в архив"))
        }
    }

    fun unarchiveProgram(programId: Long) {
        viewModelScope.launch {
            programRepository.unarchiveProgram(programId)
            selectedTab.value = ProgramsFilterTab.ACTIVE
            _effects.tryEmit(ProgramsListEffect.ShowMessage("Программа восстановлена из архива"))
        }
    }

    fun deleteProgram(programId: Long) {
        viewModelScope.launch {
            programRepository.deleteProgram(programId)
            _effects.tryEmit(ProgramsListEffect.ShowMessage("Программа удалена"))
        }
    }
}
