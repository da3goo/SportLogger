package com.sporttracker.app.feature.programs.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sporttracker.app.core.database.dao.normalizeExerciseName
import com.sporttracker.app.core.ui.navigation.SportTrackerRoute
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.repository.ProgramRepository
import com.sporttracker.app.feature.stats.data.repository.buildExerciseProgressList
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseProgress
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.domain.repository.StatsRepository
import com.sporttracker.app.feature.stats.ui.analytics.ExerciseChartMode
import com.sporttracker.app.feature.stats.ui.analytics.ProgressChartMetric
import com.sporttracker.app.feature.stats.ui.analytics.ProgressPeriodFilter
import com.sporttracker.app.feature.stats.ui.analytics.availableMetricsForType
import com.sporttracker.app.feature.stats.ui.analytics.defaultMetricForType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class ProgramExerciseDetailTab(val label: String) {
    INFO("Информация"),
    STATS("Статистика"),
}

data class ProgramExerciseDetailUiState(
    val isLoading: Boolean = true,
    val programName: String = "",
    val planName: String = "",
    val exercise: PlanExercise? = null,
    val exerciseProgress: StatsExerciseProgress? = null,
    val selectedTab: ProgramExerciseDetailTab = ProgramExerciseDetailTab.INFO,
    val chartMode: ExerciseChartMode = ExerciseChartMode.BY_WEEK,
    val period: ProgressPeriodFilter = ProgressPeriodFilter.ALL,
    val metric: ProgressChartMetric = ProgressChartMetric.MAX_WEIGHT,
    val selectedChartPointId: String? = null,
)

private data class ExerciseDetailFilterState(
    val selectedTab: ProgramExerciseDetailTab = ProgramExerciseDetailTab.INFO,
    val chartMode: ExerciseChartMode = ExerciseChartMode.BY_WEEK,
    val period: ProgressPeriodFilter = ProgressPeriodFilter.ALL,
    val metric: ProgressChartMetric? = null,
    val selectedChartPointId: String? = null,
)

@HiltViewModel
class ProgramExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    programRepository: ProgramRepository,
    statsRepository: StatsRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SportTrackerRoute.ProgramExerciseDetail>()
    private val programId: Long = route.programId
    private val planExerciseId: Long = route.planExerciseId

    private val filterState = MutableStateFlow(ExerciseDetailFilterState())

    val uiState: StateFlow<ProgramExerciseDetailUiState> = combine(
        programRepository.observeProgram(programId),
        statsRepository.observeCompletedWorkoutDetails(),
        filterState,
    ) { program, details, filters ->
        val planPair = program?.plans?.firstNotNullOfOrNull { plan ->
            plan.exercises.firstOrNull { it.id == planExerciseId }?.let { plan to it }
        }
        val plan = planPair?.first
        val exercise = planPair?.second

        val progress = if (exercise != null) {
            val allProgress = buildExerciseProgressList(details)
            findProgressForPlanExercise(allProgress, exercise)
        } else {
            null
        }

        val statsType = exercise?.exerciseType?.toStatsType()
        val resolvedMetric = resolveMetric(statsType, filters.metric)

        ProgramExerciseDetailUiState(
            isLoading = false,
            programName = program?.name.orEmpty(),
            planName = plan?.name.orEmpty(),
            exercise = exercise,
            exerciseProgress = progress,
            selectedTab = filters.selectedTab,
            chartMode = filters.chartMode,
            period = filters.period,
            metric = resolvedMetric,
            selectedChartPointId = filters.selectedChartPointId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProgramExerciseDetailUiState(),
    )

    fun selectTab(tab: ProgramExerciseDetailTab) {
        filterState.update { it.copy(selectedTab = tab) }
    }

    fun selectChartMode(mode: ExerciseChartMode) {
        filterState.update { it.copy(chartMode = mode, selectedChartPointId = null) }
    }

    fun selectPeriod(period: ProgressPeriodFilter) {
        filterState.update { it.copy(period = period, selectedChartPointId = null) }
    }

    fun selectMetric(metric: ProgressChartMetric) {
        filterState.update { it.copy(metric = metric, selectedChartPointId = null) }
    }

    fun selectChartPoint(pointId: String?) {
        filterState.update {
            val next = if (it.selectedChartPointId == pointId) null else pointId
            it.copy(selectedChartPointId = next)
        }
    }
}

private fun ProgramExerciseType.toStatsType(): StatsExerciseType = when (this) {
    ProgramExerciseType.WEIGHT_REPS -> StatsExerciseType.WEIGHT_REPS
    ProgramExerciseType.TIMER -> StatsExerciseType.TIMER
    ProgramExerciseType.DISTANCE -> StatsExerciseType.DISTANCE
}

private fun findProgressForPlanExercise(
    allProgress: List<StatsExerciseProgress>,
    exercise: PlanExercise,
): StatsExerciseProgress? {
    val statsType = exercise.exerciseType.toStatsType()
    val idKey = "${statsType.name}|id:${exercise.exerciseId}"
    allProgress.firstOrNull { it.key == idKey }?.let { return it }

    val normalizedName = normalizeExerciseName(exercise.name)
    return allProgress.firstOrNull {
        it.exerciseType == statsType && normalizeExerciseName(it.name) == normalizedName
    }
}

private fun resolveMetric(
    exerciseType: StatsExerciseType?,
    requested: ProgressChartMetric?,
): ProgressChartMetric {
    if (exerciseType == null) return requested ?: ProgressChartMetric.MAX_WEIGHT
    val available = availableMetricsForType(exerciseType)
    return if (requested != null && requested in available) {
        requested
    } else {
        defaultMetricForType(exerciseType)
    }
}
