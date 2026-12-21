package com.sporttracker.app.feature.programs.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.core.ui.components.formatSetsLabel
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.stats.ui.analytics.ExerciseChartMode
import com.sporttracker.app.feature.stats.ui.analytics.ProgressChartMetric
import com.sporttracker.app.feature.stats.ui.analytics.ProgressPeriodFilter
import com.sporttracker.app.feature.stats.ui.analytics.exerciseAnalyticsItems

@Composable
fun ProgramExerciseDetailRoute(
    onNavigateBack: () -> Unit,
    onOpenWorkoutDetail: (Long) -> Unit,
    viewModel: ProgramExerciseDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProgramExerciseDetailScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSelectTab = viewModel::selectTab,
        onSelectChartMode = viewModel::selectChartMode,
        onSelectPeriod = viewModel::selectPeriod,
        onSelectMetric = viewModel::selectMetric,
        onSelectChartPoint = viewModel::selectChartPoint,
        onOpenWorkoutDetail = onOpenWorkoutDetail,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramExerciseDetailScreen(
    uiState: ProgramExerciseDetailUiState,
    onNavigateBack: () -> Unit,
    onSelectTab: (ProgramExerciseDetailTab) -> Unit = {},
    onSelectChartMode: (ExerciseChartMode) -> Unit = {},
    onSelectPeriod: (ProgressPeriodFilter) -> Unit = {},
    onSelectMetric: (ProgressChartMetric) -> Unit = {},
    onSelectChartPoint: (String?) -> Unit = {},
    onOpenWorkoutDetail: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val exercise = uiState.exercise

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = exercise?.name ?: "Упражнение",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (uiState.programName.isNotBlank() && uiState.planName.isNotBlank()) {
                            Text(
                                text = "${uiState.programName} • ${uiState.planName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AthleticGreen)
            }
            return@Scaffold
        }

        if (exercise == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Упражнение не найдено",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val tabs = ProgramExerciseDetailTab.entries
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                tabs.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = pagerState.currentPage == index,
                        onClick = { onSelectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = tabs.size,
                        ),
                    ) {
                        Text(text = tab.label, maxLines = 1)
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
                    ProgramExerciseDetailTab.INFO -> ExerciseInfoTab(exercise = exercise)
                    ProgramExerciseDetailTab.STATS -> ExerciseStatsTab(
                        uiState = uiState,
                        onSelectChartMode = onSelectChartMode,
                        onSelectPeriod = onSelectPeriod,
                        onSelectMetric = onSelectMetric,
                        onSelectChartPoint = onSelectChartPoint,
                        onOpenWorkoutDetail = onOpenWorkoutDetail,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseInfoTab(exercise: PlanExercise) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "info_params") {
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Параметры в программе",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    InfoRow(
                        icon = Icons.Rounded.FitnessCenter,
                        label = "Тип упражнения",
                        value = when (exercise.exerciseType) {
                            ProgramExerciseType.WEIGHT_REPS -> "Вес / повторы"
                            ProgramExerciseType.TIMER -> {
                                val target = exercise.targetDurationSeconds
                                if (target != null) "Таймер (${formatSecondsTimer(target)})" else "Секундомер"
                            }
                            ProgramExerciseType.DISTANCE -> "Дистанция"
                        },
                        accent = if (exercise.exerciseType == ProgramExerciseType.TIMER) TimerCyan else AthleticGreen,
                    )

                    InfoRow(
                        icon = Icons.Rounded.Repeat,
                        label = "Целевые подходы",
                        value = formatSetsLabel(exercise.targetSets),
                    )

                    InfoRow(
                        icon = Icons.Rounded.Timer,
                        label = "Отдых между подходами",
                        value = if (exercise.restSeconds == 0) {
                            "Без отдыха"
                        } else {
                            formatSecondsTimer(exercise.restSeconds)
                        },
                    )
                }
            }
        }

        item(key = "info_description") {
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Описание / заметка",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = exercise.description?.takeIf { it.isNotBlank() }
                            ?: "Описание не добавлено. Нажмите значок карандаша в программе, чтобы добавить заметку к технике.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (exercise.description.isNullOrBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent,
        )
    }
}

@Composable
private fun ExerciseStatsTab(
    uiState: ProgramExerciseDetailUiState,
    onSelectChartMode: (ExerciseChartMode) -> Unit,
    onSelectPeriod: (ProgressPeriodFilter) -> Unit,
    onSelectMetric: (ProgressChartMetric) -> Unit,
    onSelectChartPoint: (String?) -> Unit,
    onOpenWorkoutDetail: (Long) -> Unit,
) {
    val progress = uiState.exerciseProgress
    if (progress == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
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
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = AthleticGreen,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = "Пока нет статистики",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Завершите хотя бы одну тренировку с этим упражнением, чтобы увидеть графики, личные рекорды и недельную динамику.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        exerciseAnalyticsItems(
            exercise = progress,
            chartMode = uiState.chartMode,
            period = uiState.period,
            metric = uiState.metric,
            selectedPointId = uiState.selectedChartPointId,
            onSelectChartMode = onSelectChartMode,
            onSelectPeriod = onSelectPeriod,
            onSelectMetric = onSelectMetric,
            onSelectChartPoint = onSelectChartPoint,
            onOpenWorkoutDetail = onOpenWorkoutDetail,
        )
    }
}
