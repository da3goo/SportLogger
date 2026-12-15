package com.sporttracker.app.feature.workout.ui.summary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sporttracker.app.core.ui.navigation.SportTrackerRoute
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutSummaryUiState(
    val isLoading: Boolean = true,
    val session: WorkoutSession? = null,
    val completedExercisesCount: Int = 0,
    val totalExercisesCount: Int = 0,
    val completedSetsCount: Int = 0,
    val totalSetsCount: Int = 0,
)

@HiltViewModel
class WorkoutSummaryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
) : ViewModel() {

    private val sessionId: Long = savedStateHandle.toRoute<SportTrackerRoute.WorkoutSummary>().sessionId

    private val _uiState = MutableStateFlow(WorkoutSummaryUiState())
    val uiState: StateFlow<WorkoutSummaryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = workoutRepository.getSession(sessionId)
            val totalExercises = session?.exerciseLogs?.size ?: 0
            val completedExercises = session?.exerciseLogs?.count { ex ->
                ex.sets.any { it.isCompleted }
            } ?: 0
            val totalSets = session?.exerciseLogs?.sumOf { it.sets.size } ?: 0
            val completedSets = session?.exerciseLogs?.sumOf { ex ->
                ex.sets.count { it.isCompleted }
            } ?: 0

            _uiState.update {
                it.copy(
                    isLoading = false,
                    session = session,
                    completedExercisesCount = completedExercises,
                    totalExercisesCount = totalExercises,
                    completedSetsCount = completedSets,
                    totalSetsCount = totalSets,
                )
            }
        }
    }
}
