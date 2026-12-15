package com.sporttracker.app.feature.workout.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sporttracker.app.feature.programs.domain.model.WorkoutPlan
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutStartInfo
import com.sporttracker.app.feature.workout.domain.usecase.DetermineNextPlanUseCase
import com.sporttracker.app.feature.workout.domain.usecase.FinishWorkoutSessionUseCase
import com.sporttracker.app.feature.workout.domain.usecase.StartWorkoutSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PreStartWorkoutUiState(
    val isLoading: Boolean = true,
    val isStarting: Boolean = false,
    val startInfo: WorkoutStartInfo? = null,
    val selectedPlanId: Long? = null,
    val errorMessage: String? = null,
) {
    val selectedPlan: WorkoutPlan?
        get() = startInfo?.availablePlans?.firstOrNull { it.id == selectedPlanId }
            ?: startInfo?.recommendedPlan

    val inProgressSession: WorkoutSession?
        get() = startInfo?.inProgressSession
}

@HiltViewModel
class PreStartWorkoutViewModel @Inject constructor(
    private val determineNextPlanUseCase: DetermineNextPlanUseCase,
    private val startWorkoutSessionUseCase: StartWorkoutSessionUseCase,
    private val finishWorkoutSessionUseCase: FinishWorkoutSessionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PreStartWorkoutUiState())
    val uiState: StateFlow<PreStartWorkoutUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val info = determineNextPlanUseCase()
                _uiState.update { current ->
                    val preservedSelection = current.selectedPlanId?.takeIf { id ->
                        info?.availablePlans?.any { it.id == id } == true
                    }
                    current.copy(
                        isLoading = false,
                        startInfo = info,
                        selectedPlanId = preservedSelection ?: info?.recommendedPlan?.id
                            ?: info?.availablePlans?.firstOrNull()?.id,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Не удалось загрузить данные программы.",
                    )
                }
            }
        }
    }

    fun selectPlan(planId: Long) {
        _uiState.update { it.copy(selectedPlanId = planId, errorMessage = null) }
    }

    fun startNewWorkout(onStarted: (Long) -> Unit) {
        val state = _uiState.value
        val programId = state.startInfo?.program?.id ?: return
        val planId = state.selectedPlan?.id ?: return
        if (state.isStarting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isStarting = true, errorMessage = null) }
            try {
                val session = startWorkoutSessionUseCase(
                    programId = programId,
                    planId = planId,
                    replaceInProgress = true,
                )
                _uiState.update { it.copy(isStarting = false) }
                onStarted(session.id)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isStarting = false,
                        errorMessage = e.message ?: "Не удалось запустить тренировку.",
                    )
                }
            }
        }
    }

    fun discardInProgressSession() {
        val sessionId = _uiState.value.inProgressSession?.id ?: return
        viewModelScope.launch {
            try {
                finishWorkoutSessionUseCase.cancel(sessionId)
                refresh()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "Не удалось отменить сессию.")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
