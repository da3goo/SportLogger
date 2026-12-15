package com.sporttracker.app.feature.stats.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sporttracker.app.core.ui.navigation.SportTrackerRoute
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryDetail
import com.sporttracker.app.feature.stats.domain.repository.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface StatsDetailEvent {
    data object DeletedAndNavigateBack : StatsDetailEvent
}

data class StatsDetailUiState(
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val detail: WorkoutHistoryDetail? = null,
)

@HiltViewModel
class StatsDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val statsRepository: StatsRepository,
) : ViewModel() {

    private val sessionId: Long = savedStateHandle.toRoute<SportTrackerRoute.StatsDetail>().sessionId

    private val _uiState = MutableStateFlow(StatsDetailUiState())
    val uiState: StateFlow<StatsDetailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<StatsDetailEvent>()
    val events: SharedFlow<StatsDetailEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            statsRepository.observeWorkoutDetail(sessionId).collect { detail ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        detail = detail,
                    )
                }
            }
        }
    }

    fun requestDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(showDeleteDialog = false, isDeleting = true) }
        viewModelScope.launch {
            statsRepository.deleteWorkoutSession(sessionId)
            _events.emit(StatsDetailEvent.DeletedAndNavigateBack)
        }
    }
}
