package com.sporttracker.app.feature.stats.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sporttracker.app.feature.stats.data.repository.buildExerciseProgressList
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseProgress
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryItem
import com.sporttracker.app.feature.stats.domain.repository.StatsRepository
import com.sporttracker.app.feature.stats.ui.analytics.ExerciseChartMode
import com.sporttracker.app.feature.stats.ui.analytics.ProgressChartMetric
import com.sporttracker.app.feature.stats.ui.analytics.ProgressPeriodFilter
import com.sporttracker.app.feature.stats.ui.analytics.availableMetricsForType
import com.sporttracker.app.feature.stats.ui.analytics.defaultMetricForType
import com.sporttracker.app.feature.stats.ui.parseWorkoutLocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class StatsSubTab(val label: String) {
    HISTORY("История"),
    PROGRESS("Прогресс"),
    CALENDAR("Календарь"),
}

enum class HistoryPeriodFilter(val label: String) {
    ALL("Все"),
    WEEK("Неделя"),
    MONTH("Месяц"),
}

data class HistorySummary(
    val workoutsCount: Int = 0,
    val totalDurationSeconds: Long = 0L,
    val totalVolumeKg: Double = 0.0,
)

data class StatsHistoryUiState(
    val isLoading: Boolean = true,
    val selectedTab: StatsSubTab = StatsSubTab.HISTORY,
    // History
    val allWorkoutsCount: Int = 0,
    val workouts: List<WorkoutHistoryItem> = emptyList(),
    val historyPeriod: HistoryPeriodFilter = HistoryPeriodFilter.ALL,
    val availablePrograms: List<String> = emptyList(),
    val selectedProgramFilter: String? = null,
    val historySummary: HistorySummary = HistorySummary(),
    // Progress
    val exercisesProgress: List<StatsExerciseProgress> = emptyList(),
    val selectedExerciseKey: String? = null,
    val progressMode: ExerciseChartMode = ExerciseChartMode.BY_WEEK,
    val progressPeriod: ProgressPeriodFilter = ProgressPeriodFilter.ALL,
    val progressMetric: ProgressChartMetric = ProgressChartMetric.MAX_WEIGHT,
    val selectedChartPointId: String? = null,
    // Calendar
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val workoutsByDate: Map<LocalDate, List<WorkoutHistoryItem>> = emptyMap(),
    val currentStreakDays: Int = 0,
    val monthWorkoutsCount: Int = 0,
) {
    val selectedExercise: StatsExerciseProgress?
        get() = exercisesProgress.firstOrNull { it.key == selectedExerciseKey }
            ?: exercisesProgress.firstOrNull()
}

private data class StatsFilterState(
    val selectedTab: StatsSubTab = StatsSubTab.HISTORY,
    val historyPeriod: HistoryPeriodFilter = HistoryPeriodFilter.ALL,
    val selectedProgramFilter: String? = null,
    val selectedExerciseKey: String? = null,
    val progressMode: ExerciseChartMode = ExerciseChartMode.BY_WEEK,
    val progressPeriod: ProgressPeriodFilter = ProgressPeriodFilter.ALL,
    val progressMetric: ProgressChartMetric? = null,
    val selectedChartPointId: String? = null,
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
)

@HiltViewModel
class StatsHistoryViewModel @Inject constructor(
    statsRepository: StatsRepository,
) : ViewModel() {

    private val filterState = MutableStateFlow(StatsFilterState())

    val uiState: StateFlow<StatsHistoryUiState> = combine(
        statsRepository.observeCompletedWorkouts(),
        statsRepository.observeCompletedWorkoutDetails(),
        filterState,
    ) { workouts, details, filters ->
        val today = LocalDate.now()

        val availablePrograms = workouts.map { it.programName }.distinct().sorted()
        val activeProgramFilter = filters.selectedProgramFilter?.takeIf { it in availablePrograms }

        val periodStart = when (filters.historyPeriod) {
            HistoryPeriodFilter.ALL -> null
            HistoryPeriodFilter.WEEK -> today.minusDays(6)
            HistoryPeriodFilter.MONTH -> today.minusMonths(1)
        }

        val filteredWorkouts = workouts.filter { item ->
            val dateOk = if (periodStart == null) {
                true
            } else {
                !parseWorkoutLocalDate(item.workoutDate, item.startedAtMillis, item.finishedAtMillis)
                    .isBefore(periodStart)
            }
            val programOk = activeProgramFilter == null || item.programName == activeProgramFilter
            dateOk && programOk
        }

        val summary = HistorySummary(
            workoutsCount = filteredWorkouts.size,
            totalDurationSeconds = filteredWorkouts.sumOf { it.totalDurationSeconds },
            totalVolumeKg = filteredWorkouts.sumOf { it.totalVolumeKg },
        )

        val progressList = buildExerciseProgressList(details)
        val selectedExercise = progressList.firstOrNull { it.key == filters.selectedExerciseKey }
            ?: progressList.firstOrNull()

        val resolvedMetric = resolveMetricForExercise(
            exerciseType = selectedExercise?.exerciseType,
            requested = filters.progressMetric,
        )

        val workoutsByDate = workouts.groupBy { item ->
            parseWorkoutLocalDate(item.workoutDate, item.startedAtMillis, item.finishedAtMillis)
        }
        val streak = computeStreakDays(workoutsByDate.keys, today)
        val monthCount = workoutsByDate.entries
            .filter { (date, _) -> YearMonth.from(date) == filters.displayedMonth }
            .sumOf { (_, list) -> list.size }

        StatsHistoryUiState(
            isLoading = false,
            selectedTab = filters.selectedTab,
            allWorkoutsCount = workouts.size,
            workouts = filteredWorkouts,
            historyPeriod = filters.historyPeriod,
            availablePrograms = availablePrograms,
            selectedProgramFilter = activeProgramFilter,
            historySummary = summary,
            exercisesProgress = progressList,
            selectedExerciseKey = selectedExercise?.key,
            progressMode = filters.progressMode,
            progressPeriod = filters.progressPeriod,
            progressMetric = resolvedMetric,
            selectedChartPointId = filters.selectedChartPointId,
            displayedMonth = filters.displayedMonth,
            selectedCalendarDate = filters.selectedCalendarDate,
            workoutsByDate = workoutsByDate,
            currentStreakDays = streak,
            monthWorkoutsCount = monthCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StatsHistoryUiState(),
    )

    fun selectTab(tab: StatsSubTab) {
        filterState.update { it.copy(selectedTab = tab) }
    }

    fun selectHistoryPeriod(period: HistoryPeriodFilter) {
        filterState.update { it.copy(historyPeriod = period) }
    }

    fun selectProgramFilter(programName: String?) {
        filterState.update { it.copy(selectedProgramFilter = programName) }
    }

    fun selectExercise(key: String) {
        filterState.update {
            it.copy(
                selectedExerciseKey = key,
                progressMetric = null,
                selectedChartPointId = null,
            )
        }
    }

    fun selectProgressMode(mode: ExerciseChartMode) {
        filterState.update {
            it.copy(progressMode = mode, selectedChartPointId = null)
        }
    }

    fun selectProgressPeriod(period: ProgressPeriodFilter) {
        filterState.update {
            it.copy(progressPeriod = period, selectedChartPointId = null)
        }
    }

    fun selectProgressMetric(metric: ProgressChartMetric) {
        filterState.update {
            it.copy(progressMetric = metric, selectedChartPointId = null)
        }
    }

    fun selectChartPoint(pointId: String?) {
        filterState.update {
            val next = if (it.selectedChartPointId == pointId) null else pointId
            it.copy(selectedChartPointId = next)
        }
    }

    fun previousMonth() {
        filterState.update { it.copy(displayedMonth = it.displayedMonth.minusMonths(1)) }
    }

    fun nextMonth() {
        filterState.update { it.copy(displayedMonth = it.displayedMonth.plusMonths(1)) }
    }

    fun selectCalendarDate(date: LocalDate) {
        filterState.update {
            it.copy(
                selectedCalendarDate = date,
                displayedMonth = YearMonth.from(date),
            )
        }
    }
}

private fun resolveMetricForExercise(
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

internal fun computeStreakDays(
    workoutDates: Set<LocalDate>,
    today: LocalDate,
): Int {
    if (workoutDates.isEmpty()) return 0
    var cursor = when {
        today in workoutDates -> today
        today.minusDays(1) in workoutDates -> today.minusDays(1)
        else -> return 0
    }
    var streak = 0
    while (cursor in workoutDates) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}
