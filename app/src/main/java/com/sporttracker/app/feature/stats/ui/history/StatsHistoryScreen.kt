package com.sporttracker.app.feature.stats.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryItem
import com.sporttracker.app.feature.stats.ui.analytics.ExerciseChartMode
import com.sporttracker.app.feature.stats.ui.analytics.ProgressChartMetric
import com.sporttracker.app.feature.stats.ui.analytics.ProgressPeriodFilter
import com.sporttracker.app.feature.stats.ui.formatStatsDateTime
import java.time.LocalDate

@Composable
fun StatsHistoryRoute(
    onOpenDetail: (Long) -> Unit,
    viewModel: StatsHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StatsHistoryScreen(
        uiState = uiState,
        onOpenDetail = onOpenDetail,
        onSelectTab = viewModel::selectTab,
        onSelectHistoryPeriod = viewModel::selectHistoryPeriod,
        onSelectProgramFilter = viewModel::selectProgramFilter,
        onSelectExercise = viewModel::selectExercise,
        onSelectProgressMode = viewModel::selectProgressMode,
        onSelectProgressPeriod = viewModel::selectProgressPeriod,
        onSelectProgressMetric = viewModel::selectProgressMetric,
        onSelectChartPoint = viewModel::selectChartPoint,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelectCalendarDate = viewModel::selectCalendarDate,
    )
}

@Composable
fun StatsHistoryScreen(
    uiState: StatsHistoryUiState,
    onOpenDetail: (Long) -> Unit,
    onSelectTab: (StatsSubTab) -> Unit = {},
    onSelectHistoryPeriod: (HistoryPeriodFilter) -> Unit = {},
    onSelectProgramFilter: (String?) -> Unit = {},
    onSelectExercise: (String) -> Unit = {},
    onSelectProgressMode: (ExerciseChartMode) -> Unit = {},
    onSelectProgressPeriod: (ProgressPeriodFilter) -> Unit = {},
    onSelectProgressMetric: (ProgressChartMetric) -> Unit = {},
    onSelectChartPoint: (String?) -> Unit = {},
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onSelectCalendarDate: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AthleticGreen)
        }
        return
    }

    val tabs = StatsSubTab.entries
    val pagerState = rememberPagerState(
        initialPage = uiState.selectedTab.ordinal,
        pageCount = { tabs.size },
    )
    val currentSelectedTab by rememberUpdatedState(uiState.selectedTab)

    LaunchedEffect(uiState.selectedTab) {
        val targetPage = uiState.selectedTab.ordinal
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val tab = tabs[page]
            if (tab != currentSelectedTab) {
                onSelectTab(tab)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "Статистика",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (uiState.allWorkoutsCount > 0) {
                    Text(
                        text = "Всего: ${uiState.allWorkoutsCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = AthleticGreen,
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = pagerState.currentPage == index,
                        onClick = { onSelectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = tabs.size,
                        ),
                    ) {
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            when (tabs[page]) {
                StatsSubTab.HISTORY -> HistoryTabContent(
                    uiState = uiState,
                    onOpenDetail = onOpenDetail,
                    onSelectPeriod = onSelectHistoryPeriod,
                    onSelectProgram = onSelectProgramFilter,
                )

                StatsSubTab.PROGRESS -> StatsProgressTab(
                    uiState = uiState,
                    onSelectExercise = onSelectExercise,
                    onSelectMode = onSelectProgressMode,
                    onSelectPeriod = onSelectProgressPeriod,
                    onSelectMetric = onSelectProgressMetric,
                    onSelectChartPoint = onSelectChartPoint,
                    onOpenDetail = onOpenDetail,
                )

                StatsSubTab.CALENDAR -> StatsCalendarTab(
                    uiState = uiState,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onSelectDate = onSelectCalendarDate,
                    onOpenDetail = onOpenDetail,
                )
            }
        }
    }
}

@Composable
private fun HistoryTabContent(
    uiState: StatsHistoryUiState,
    onOpenDetail: (Long) -> Unit,
    onSelectPeriod: (HistoryPeriodFilter) -> Unit,
    onSelectProgram: (String?) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiState.allWorkoutsCount == 0) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                EmptyStatsCard()
            }
            return@LazyColumn
        }

        item {
            HistoryFilterBar(
                selectedPeriod = uiState.historyPeriod,
                availablePrograms = uiState.availablePrograms,
                selectedProgram = uiState.selectedProgramFilter,
                onSelectPeriod = onSelectPeriod,
                onSelectProgram = onSelectProgram,
            )
        }

        item {
            HistorySummaryCard(summary = uiState.historySummary)
        }

        if (uiState.workouts.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Нет тренировок по выбранным фильтрам.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                    )
                }
            }
        } else {
            items(
                items = uiState.workouts,
                key = { it.sessionId },
            ) { workout ->
                WorkoutHistoryCard(
                    item = workout,
                    onClick = { onOpenDetail(workout.sessionId) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun HistoryFilterBar(
    selectedPeriod: HistoryPeriodFilter,
    availablePrograms: List<String>,
    selectedProgram: String?,
    onSelectPeriod: (HistoryPeriodFilter) -> Unit,
    onSelectProgram: (String?) -> Unit,
) {
    var programMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HistoryPeriodFilter.entries.forEach { period ->
            FilterChip(
                selected = selectedPeriod == period,
                onClick = { onSelectPeriod(period) },
                label = { Text(period.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AthleticGreen.copy(alpha = 0.2f),
                    selectedLabelColor = AthleticGreen,
                ),
            )
        }

        if (availablePrograms.isNotEmpty()) {
            Box {
                FilterChip(
                    selected = selectedProgram != null,
                    onClick = { programMenuExpanded = true },
                    label = {
                        Text(
                            text = selectedProgram ?: "Все программы",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TimerCyan.copy(alpha = 0.2f),
                        selectedLabelColor = TimerCyan,
                    ),
                )

                DropdownMenu(
                    expanded = programMenuExpanded,
                    onDismissRequest = { programMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Все программы") },
                        onClick = {
                            programMenuExpanded = false
                            onSelectProgram(null)
                        },
                    )
                    availablePrograms.forEach { programName ->
                        DropdownMenuItem(
                            text = { Text(programName) },
                            onClick = {
                                programMenuExpanded = false
                                onSelectProgram(programName)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryCard(summary: HistorySummary) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SummaryMetric(
                label = "Тренировок",
                value = summary.workoutsCount.toString(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            SummaryMetric(
                label = "Общее время",
                value = formatTotalHoursMinutes(summary.totalDurationSeconds),
                color = TimerCyan,
            )
            SummaryMetric(
                label = "Объём",
                value = "${formatWeightKg(summary.totalVolumeKg)} кг",
                color = AthleticGreen,
            )
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

private fun formatTotalHoursMinutes(totalSeconds: Long): String {
    val totalMin = (totalSeconds / 60).coerceAtLeast(0L)
    val hours = totalMin / 60
    val minutes = totalMin % 60
    return when {
        hours > 0 -> "${hours}ч ${minutes}м"
        totalMin > 0 -> "${minutes} мин"
        else -> formatClockTimer(totalSeconds.toInt())
    }
}

@Composable
private fun EmptyStatsCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BarChart,
                contentDescription = null,
                tint = TimerCyan,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "История тренировок пуста",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Завершите первую тренировку через кнопку «Старт», чтобы увидеть её здесь с весами и временем.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkoutHistoryCard(
    item: WorkoutHistoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = formatStatsDateTime(
                            workoutDate = item.workoutDate,
                            startedAtMillis = item.startedAtMillis,
                            finishedAtMillis = item.finishedAtMillis,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.planName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = item.programName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AthleticGreen,
                    )
                    if (!item.note.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Есть заметка",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Открыть детали",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    color = TimerCyan.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = TimerCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = formatClockTimer(item.totalDurationSeconds.toInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = TimerCyan,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                val allSetsCompleted = item.totalSetsCount > 0 && item.completedSetsCount >= item.totalSetsCount
                val setsAccentColor = if (allSetsCompleted) AthleticGreen else EnergyAmber
                Surface(
                    color = setsAccentColor.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "${item.completedSetsCount}/${item.totalSetsCount} подх.",
                        style = MaterialTheme.typography.labelMedium,
                        color = setsAccentColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                if (item.totalVolumeKg > 0.0) {
                    Surface(
                        color = AthleticGreen.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "Объём: ${formatWeightKg(item.totalVolumeKg)} кг",
                            style = MaterialTheme.typography.labelMedium,
                            color = AthleticGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
