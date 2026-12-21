package com.sporttracker.app.feature.programs.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sporttracker.app.core.ui.navigation.SportTrackerRoute
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.model.SavePlanExerciseRequest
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

data class ProgramDetailUiState(
    val isLoading: Boolean = true,
    val program: Program? = null,
    val selectedPlanIndex: Int = 0,
    val knownExerciseNames: List<String> = emptyList(),
    val isExerciseSheetVisible: Boolean = false,
    val editingExercise: PlanExercise? = null,
)

sealed interface ProgramDetailEffect {
    data class ShowMessage(val message: String) : ProgramDetailEffect
    data object NavigateBack : ProgramDetailEffect
}

@HiltViewModel
class ProgramDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val programRepository: ProgramRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SportTrackerRoute.ProgramDetail>()
    private val programId: Long = route.programId

    private val selectedPlanIndex = MutableStateFlow(0)
    private val isExerciseSheetVisible = MutableStateFlow(false)
    private val editingExercise = MutableStateFlow<PlanExercise?>(null)

    private val _effects = MutableSharedFlow<ProgramDetailEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<ProgramDetailEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<ProgramDetailUiState> = combine(
        programRepository.observeProgram(programId),
        programRepository.observeKnownExerciseNames(),
        selectedPlanIndex,
        isExerciseSheetVisible,
        editingExercise,
    ) { program, knownNames, planIdx, sheetVisible, editing ->
        val safeIndex = if (program != null && program.plans.isNotEmpty()) {
            planIdx.coerceIn(0, program.plans.lastIndex)
        } else {
            0
        }
        ProgramDetailUiState(
            isLoading = false,
            program = program,
            selectedPlanIndex = safeIndex,
            knownExerciseNames = knownNames,
            isExerciseSheetVisible = sheetVisible,
            editingExercise = editing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgramDetailUiState(),
    )

    fun selectPlan(index: Int) {
        selectedPlanIndex.value = index
    }

    fun openAddExercise() {
        editingExercise.value = null
        isExerciseSheetVisible.value = true
    }

    fun openEditExercise(exercise: PlanExercise) {
        editingExercise.value = exercise
        isExerciseSheetVisible.value = true
    }

    fun closeExerciseSheet() {
        isExerciseSheetVisible.value = false
        editingExercise.value = null
    }

    fun saveExercise(
        planId: Long,
        name: String,
        targetSets: Int,
        exerciseType: ProgramExerciseType,
        targetDurationSeconds: Int?,
        restSeconds: Int,
        description: String?,
    ) {
        val currentEditId = editingExercise.value?.id
        viewModelScope.launch {
            runCatching {
                programRepository.savePlanExercise(
                    SavePlanExerciseRequest(
                        planId = planId,
                        planExerciseId = currentEditId,
                        name = name,
                        targetSets = targetSets,
                        exerciseType = exerciseType,
                        targetDurationSeconds = targetDurationSeconds,
                        restSeconds = restSeconds,
                        description = description,
                    ),
                )
            }.onSuccess {
                closeExerciseSheet()
            }.onFailure { err ->
                _effects.tryEmit(
                    ProgramDetailEffect.ShowMessage(err.message ?: "Не удалось сохранить упражнение"),
                )
            }
        }
    }

    fun deleteExercise(planExerciseId: Long, planId: Long) {
        viewModelScope.launch {
            programRepository.deletePlanExercise(planExerciseId, planId)
        }
    }

    fun moveExercise(planId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            programRepository.movePlanExercise(planId, fromIndex, toIndex)
        }
    }

    fun setActiveProgram() {
        viewModelScope.launch {
            programRepository.setActiveProgram(programId)
            _effects.tryEmit(ProgramDetailEffect.ShowMessage("Программа выбрана как активная"))
        }
    }

    fun archiveProgram() {
        viewModelScope.launch {
            programRepository.archiveProgram(programId)
            _effects.tryEmit(ProgramDetailEffect.ShowMessage("Программа перенесена в архив"))
            _effects.tryEmit(ProgramDetailEffect.NavigateBack)
        }
    }

    fun unarchiveProgram() {
        viewModelScope.launch {
            programRepository.unarchiveProgram(programId)
            _effects.tryEmit(ProgramDetailEffect.ShowMessage("Программа восстановлена из архива"))
        }
    }

    fun updateProgramDetails(name: String, durationValue: Int, durationUnit: ProgramDurationUnit) {
        viewModelScope.launch {
            runCatching {
                programRepository.updateProgramDetails(programId, name, durationValue, durationUnit)
            }.onSuccess {
                _effects.tryEmit(ProgramDetailEffect.ShowMessage("Параметры программы обновлены"))
            }.onFailure { err ->
                _effects.tryEmit(
                    ProgramDetailEffect.ShowMessage(err.message ?: "Не удалось обновить программу"),
                )
            }
        }
    }

    fun renamePlan(planId: Long, newName: String) {
        viewModelScope.launch {
            runCatching {
                programRepository.updatePlanName(planId, newName)
            }.onFailure { err ->
                _effects.tryEmit(
                    ProgramDetailEffect.ShowMessage(err.message ?: "Не удалось переименовать план"),
                )
            }
        }
    }
}
