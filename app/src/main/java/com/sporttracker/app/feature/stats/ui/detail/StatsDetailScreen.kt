package com.sporttracker.app.feature.stats.ui.detail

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.core.ui.components.formatDistanceResult
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.core.ui.components.formatWeightRepsResult
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.ErrorRed
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseDetail
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.domain.model.StatsSetItem
import com.sporttracker.app.feature.stats.domain.model.WorkoutHistoryDetail
import com.sporttracker.app.feature.stats.ui.formatStatsDateTime

@Composable
fun StatsDetailRoute(
    onNavigateBack: () -> Unit,
    viewModel: StatsDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                StatsDetailEvent.DeletedAndNavigateBack -> onNavigateBack()
            }
        }
    }

    StatsDetailScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onDeleteClick = viewModel::requestDeleteConfirmation,
        onDismissDeleteDialog = viewModel::dismissDeleteConfirmation,
        onConfirmDelete = viewModel::confirmDelete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsDetailScreen(
    uiState: StatsDetailUiState,
    onNavigateBack: () -> Unit,
    onDeleteClick: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            title = { Text("Удалить тренировку?") },
            text = {
                Text("Запись тренировки и все её подходы будут удалены из истории без возможности восстановления.")
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(
                        text = "Удалить",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog) {
                    Text("Отмена")
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.detail?.planName ?: "Детали тренировки",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
                actions = {
                    if (uiState.detail != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            enabled = !uiState.isDeleting,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Удалить запись",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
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

        val detail = uiState.detail
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Запись тренировки не найдена",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SessionOverviewCard(detail = detail)
            }

            val note = detail.note?.takeIf { it.isNotBlank() }
            if (note != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = AthleticGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Заметка о тренировке",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Упражнения (${detail.exercises.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            items(
                items = detail.exercises,
                key = { it.id },
            ) { exercise ->
                ExerciseDetailCard(exercise = exercise)
            }
        }
    }
}

@Composable
private fun SessionOverviewCard(detail: WorkoutHistoryDetail) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = formatStatsDateTime(
                    workoutDate = detail.workoutDate,
                    startedAtMillis = detail.startedAtMillis,
                    finishedAtMillis = detail.finishedAtMillis,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = detail.programName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = AthleticGreen,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OverviewMetric(
                    label = "Время",
                    value = formatClockTimer(detail.totalDurationSeconds.toInt()),
                    color = TimerCyan,
                )
                val allSetsCompleted = detail.totalSetsCount > 0 && detail.completedSetsCount >= detail.totalSetsCount
                OverviewMetric(
                    label = "Подходы",
                    value = "${detail.completedSetsCount}/${detail.totalSetsCount}",
                    color = if (allSetsCompleted) AthleticGreen else EnergyAmber,
                )
                if (detail.totalVolumeKg > 0.0) {
                    OverviewMetric(
                        label = "Объём",
                        value = "${formatWeightKg(detail.totalVolumeKg)} кг",
                        color = AthleticGreen,
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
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

@Composable
private fun ExerciseDetailCard(exercise: StatsExerciseDetail) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    val isExerciseSkipped = exercise.sets.isEmpty() || exercise.sets.none { it.isCompleted }
                    if (isExerciseSkipped) {
                        Surface(
                            color = EnergyAmber.copy(alpha = 0.14f),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = "Пропущено",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EnergyAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        exercise.deltaFromPrevious?.let { delta ->
                            val deltaColor = when (delta.isPositive) {
                                true -> AthleticGreen
                                false -> ErrorRed
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                color = deltaColor.copy(alpha = 0.14f),
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text(
                                    text = delta.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                formatExerciseSummary(exercise)?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (exercise.exerciseType == StatsExerciseType.TIMER) TimerCyan else AthleticGreen,
                    )
                }
            }

            exercise.sets.forEach { set ->
                SetDetailRow(
                    set = set,
                    exerciseType = exercise.exerciseType,
                )
            }
        }
    }
}

@Composable
private fun SetDetailRow(
    set: StatsSetItem,
    exerciseType: StatsExerciseType,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Подход ${set.setNumber}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val valueText = if (!set.isCompleted) {
            "Пропущен"
        } else {
            when (exerciseType) {
                StatsExerciseType.WEIGHT_REPS -> {
                    formatWeightRepsResult(set.weightKg, set.reps)
                }

                StatsExerciseType.TIMER -> {
                    val sec = set.durationSeconds
                    if (sec != null) formatClockTimer(sec) else "Выполнено"
                }

                StatsExerciseType.DISTANCE -> {
                    formatDistanceResult(set.distanceKm, set.durationSeconds)
                }
            }
        }

        val valueColor = if (!set.isCompleted) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else if (exerciseType == StatsExerciseType.TIMER) {
            TimerCyan
        } else {
            AthleticGreen
        }

        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

private fun formatExerciseSummary(exercise: StatsExerciseDetail): String? {
    val completedSets = exercise.sets.filter { it.isCompleted }
    if (completedSets.isEmpty()) return null

    return when (exercise.exerciseType) {
        StatsExerciseType.WEIGHT_REPS -> {
            val maxWeight = completedSets.mapNotNull { it.weightKg }.maxOrNull() ?: 0.0
            if (maxWeight > 0.0) {
                val volume = completedSets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 1) }
                "Макс: ${formatWeightKg(maxWeight)} кг • Объём: ${formatWeightKg(volume)} кг"
            } else {
                val totalReps = completedSets.sumOf { it.reps ?: 0 }
                if (totalReps > 0) "Повторений: $totalReps" else null
            }
        }

        StatsExerciseType.TIMER -> {
            val totalSeconds = completedSets.sumOf { it.durationSeconds ?: 0 }
            if (totalSeconds > 0) "Суммарно: ${formatClockTimer(totalSeconds)}" else null
        }

        StatsExerciseType.DISTANCE -> {
            val totalDistance = completedSets.mapNotNull { it.distanceKm }.sum()
            val totalSeconds = completedSets.sumOf { it.durationSeconds ?: 0 }
            if (totalDistance > 0f || totalSeconds > 0) {
                "Итого: ${formatDistanceResult(totalDistance.takeIf { it > 0f }, totalSeconds.takeIf { it > 0 })}"
            } else {
                null
            }
        }
    }
}
