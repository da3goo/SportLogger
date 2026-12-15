package com.sporttracker.app.feature.workout.ui.start

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.formatScheduleLabel
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.core.ui.components.formatSetsLabel
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.OnAthleticGreen
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession

@Composable
fun PreStartWorkoutRoute(
    onStartSession: (Long) -> Unit,
    onGoToPrograms: () -> Unit,
    viewModel: PreStartWorkoutViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    PreStartWorkoutScreen(
        uiState = uiState,
        onSelectPlan = viewModel::selectPlan,
        onStartWorkout = { viewModel.startNewWorkout(onStartSession) },
        onResumeSession = { sessionId -> onStartSession(sessionId) },
        onDiscardInProgress = viewModel::discardInProgressSession,
        onGoToPrograms = onGoToPrograms,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreStartWorkoutScreen(
    uiState: PreStartWorkoutUiState,
    onSelectPlan: (Long) -> Unit,
    onStartWorkout: () -> Unit,
    onResumeSession: (Long) -> Unit,
    onDiscardInProgress: () -> Unit,
    onGoToPrograms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var askedNotificationPermission by remember { mutableStateOf(false) }
    var showRepeatWorkoutDialog by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        // Proceed regardless of whether user granted or denied notification permission.
        onStartWorkout()
    }

    val launchWorkoutWithPermissionCheck = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStartWorkout()
        }
    }

    if (uiState.isLoading && uiState.startInfo == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AthleticGreen)
        }
        return
    }

    val startInfo = uiState.startInfo
    val selectedPlan = uiState.selectedPlan
    val inProgress = uiState.inProgressSession

    if (showRepeatWorkoutDialog) {
        AlertDialog(
            onDismissRequest = { showRepeatWorkoutDialog = false },
            title = { Text("Повторная тренировка") },
            text = { Text("Вы действительно хотите ещё раз запустить тренировку?") },
            confirmButton = {
                Button(
                    onClick = {
                        showRepeatWorkoutDialog = false
                        launchWorkoutWithPermissionCheck()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AthleticGreen,
                        contentColor = OnAthleticGreen,
                    ),
                ) {
                    Text("Запустить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepeatWorkoutDialog = false }) {
                    Text("Отмена")
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Тренировка",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        if (uiState.errorMessage != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Text(
                        text = uiState.errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        if (inProgress != null) {
            item {
                InProgressSessionCard(
                    session = inProgress,
                    onResume = { onResumeSession(inProgress.id) },
                    onDiscard = onDiscardInProgress,
                )
            }
        }

        if (startInfo == null) {
            item {
                NoActiveProgramCard(onGoToPrograms = onGoToPrograms)
            }
            return@LazyColumn
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Активная программа",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = startInfo.program.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = formatScheduleLabel(
                            scheduleType = startInfo.program.scheduleType,
                            weeklyPreset = startInfo.program.weeklyPreset,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AthleticGreen,
                    )

                    if (!startInfo.isTodayScheduledDay) {
                        Surface(
                            color = EnergyAmber.copy(alpha = 0.14f),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = "Сегодня по расписанию день отдыха — предложен ближайший план",
                                style = MaterialTheme.typography.labelMedium,
                                color = EnergyAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    if (startInfo.availablePlans.size > 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Выберите план",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            startInfo.availablePlans.forEach { plan ->
                                val isSelected = plan.id == selectedPlan?.id
                                val isRecommended = plan.id == startInfo.recommendedPlan?.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectPlan(plan.id) },
                                    label = {
                                        val suffix = if (isRecommended) " • рекомендуемый" else ""
                                        Text("${plan.name}$suffix")
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AthleticGreen.copy(alpha = 0.2f),
                                        selectedLabelColor = AthleticGreen,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedPlan == null || selectedPlan.exercises.isEmpty()) {
            item {
                EmptyPlanCard(
                    planName = selectedPlan?.name,
                    onGoToPrograms = onGoToPrograms,
                )
            }
        } else {
            item {
                Text(
                    text = "Упражнения • ${selectedPlan.name} (${selectedPlan.exercises.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            itemsIndexed(
                items = selectedPlan.exercises,
                key = { _, item -> item.id },
            ) { index, exercise ->
                PreStartExerciseRow(
                    index = index + 1,
                    exercise = exercise,
                    lastWeightKg = startInfo.lastWeightsByExerciseId[exercise.exerciseId],
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        if (startInfo.hasCompletedWorkoutToday) {
                            showRepeatWorkoutDialog = true
                        } else {
                            launchWorkoutWithPermissionCheck()
                        }
                    },
                    enabled = !uiState.isStarting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AthleticGreen,
                        contentColor = OnAthleticGreen,
                    ),
                ) {
                    if (uiState.isStarting) {
                        CircularProgressIndicator(
                            color = OnAthleticGreen,
                            strokeWidth = 2.dp,
                            modifier = Modifier.height(22.dp).width(22.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Начать тренировку",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InProgressSessionCard(
    session: WorkoutSession,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Есть незавершённая тренировка",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EnergyAmber,
            )
            Text(
                text = "${session.programName} • ${session.planName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticGreen,
                    contentColor = OnAthleticGreen,
                ),
            ) {
                Text("Продолжить тренировку", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onDiscard,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Завершить и начать заново")
            }
        }
    }
}

@Composable
private fun NoActiveProgramCard(
    onGoToPrograms: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FitnessCenter,
                contentDescription = null,
                tint = AthleticGreen,
            )
            Text(
                text = "Активная программа не выбрана",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Создайте программу или выберите активную на вкладке «Программы», чтобы начать тренировку.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onGoToPrograms,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticGreen,
                    contentColor = OnAthleticGreen,
                ),
            ) {
                Text("Перейти к программам", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EmptyPlanCard(
    planName: String?,
    onGoToPrograms: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (planName != null) {
                    "В плане «$planName» пока нет упражнений"
                } else {
                    "План тренировок пуст"
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Добавьте упражнения в конструкторе программы, затем вернитесь к старту.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(onClick = onGoToPrograms) {
                Text("Открыть «Программы»")
            }
        }
    }
}

@Composable
private fun PreStartExerciseRow(
    index: Int,
    exercise: PlanExercise,
    lastWeightKg: Double?,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "$index",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AthleticGreen,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val meta = buildString {
                        append(formatSetsLabel(exercise.targetSets))
                        when (exercise.exerciseType) {
                            ProgramExerciseType.TIMER -> {
                                val target = exercise.targetDurationSeconds
                                append(" • ")
                                append(
                                    if (target != null) {
                                        "Таймер ${formatSecondsTimer(target)}"
                                    } else {
                                        "Секундомер"
                                    },
                                )
                            }
                            ProgramExerciseType.DISTANCE -> {
                                append(" • Дистанция")
                            }
                            ProgramExerciseType.WEIGHT_REPS -> {
                                if (lastWeightKg != null) {
                                    append(" • Прошлый вес: ${formatWeightKg(lastWeightKg)} кг")
                                }
                            }
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = TimerCyan,
                    modifier = Modifier.height(16.dp).width(16.dp),
                )
                Text(
                    text = formatSecondsTimer(exercise.restSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    color = TimerCyan,
                )
            }
        }
    }
}
