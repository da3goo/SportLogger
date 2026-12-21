package com.sporttracker.app.feature.workout.ui.summary

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.core.ui.components.formatDistanceResult
import com.sporttracker.app.core.ui.components.formatWeightRepsResult
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.OnAthleticGreen
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import kotlinx.coroutines.delay

@Composable
fun WorkoutSummaryRoute(
    onDone: () -> Unit,
    viewModel: WorkoutSummaryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.saveAndExit(onDone)
    }

    WorkoutSummaryScreen(
        uiState = uiState,
        onNoteChanged = viewModel::onNoteChanged,
        onDone = { viewModel.saveAndExit(onDone) },
    )
}

@Composable
fun WorkoutSummaryScreen(
    uiState: WorkoutSummaryUiState,
    onNoteChanged: (String) -> Unit,
    onDone: () -> Unit,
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

    val session = uiState.session
    var showHero by remember { mutableStateOf(false) }
    var showStatsCard by remember { mutableStateOf(false) }
    var showExercises by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHero = true
        delay(100)
        showStatsCard = true
        delay(110)
        showExercises = true
    }

    val trophyScale by animateFloatAsState(
        targetValue = if (showHero) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "trophyScale",
    )
    val trophyAlpha by animateFloatAsState(
        targetValue = if (showHero) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "trophyAlpha",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = EnergyAmber,
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                scaleX = trophyScale
                                scaleY = trophyScale
                                alpha = trophyAlpha
                            },
                    )

                    Text(
                        text = "Тренировка завершена!",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )

                    if (session != null) {
                        Text(
                            text = "${session.programName} • ${session.planName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = AthleticGreen,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = showStatsCard,
                    enter = fadeIn(tween(240)) + slideInVertically(
                        animationSpec = tween(260),
                        initialOffsetY = { it / 6 },
                    ),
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
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            SummaryStatRow(
                                label = "Длительность",
                                value = formatClockTimer((session?.totalDurationSeconds ?: 0L).toInt()),
                                valueColor = TimerCyan,
                            )
                            SummaryStatRow(
                                label = "Упражнения",
                                value = "${uiState.completedExercisesCount} из ${uiState.totalExercisesCount}",
                                valueColor = AthleticGreen,
                            )
                            SummaryStatRow(
                                label = "Подходы",
                                value = "${uiState.completedSetsCount} из ${uiState.totalSetsCount}",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = showStatsCard,
                    enter = fadeIn(tween(240)) + slideInVertically(
                        animationSpec = tween(260),
                        initialOffsetY = { it / 6 },
                    ),
                ) {
                    WorkoutNoteBlock(
                        noteText = uiState.noteText,
                        onNoteChanged = onNoteChanged,
                    )
                }
            }

            val exercises = session?.exerciseLogs.orEmpty()
            if (exercises.isNotEmpty()) {
                item {
                    AnimatedVisibility(
                        visible = showExercises,
                        enter = fadeIn(tween(220)),
                    ) {
                        Text(
                            text = "Результаты",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        )
                    }
                }
                itemsIndexed(exercises, key = { _, ex -> ex.id }) { index, exercise ->
                    AnimatedVisibility(
                        visible = showExercises,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 220,
                                delayMillis = (index * 45).coerceAtMost(270),
                            ),
                        ) + slideInVertically(
                            animationSpec = tween(
                                durationMillis = 240,
                                delayMillis = (index * 45).coerceAtMost(270),
                            ),
                            initialOffsetY = { it / 5 },
                        ),
                    ) {
                        SummaryExerciseCard(
                            exercise = exercise,
                            isPersonalRecord = exercise.id in uiState.personalRecordExerciseIds,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onDone,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AthleticGreen,
                contentColor = OnAthleticGreen,
            ),
        ) {
            Text(
                text = "Готово",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SummaryExerciseCard(
    exercise: WorkoutExerciseLog,
    isPersonalRecord: Boolean,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(
            width = if (isPersonalRecord) 1.5.dp else 1.dp,
            color = if (isPersonalRecord) EnergyAmber.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (isPersonalRecord) {
                    Spacer(modifier = Modifier.width(8.dp))
                    PersonalRecordBadge()
                }
            }
            exercise.sets.forEach { set ->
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
                        when (exercise.exerciseType) {
                            WorkoutExerciseType.WEIGHT_REPS -> {
                                formatWeightRepsResult(set.weightKg, set.reps)
                            }

                            WorkoutExerciseType.TIMER -> {
                                val sec = set.durationSeconds
                                if (sec != null) formatClockTimer(sec) else "Выполнено"
                            }

                            WorkoutExerciseType.DISTANCE -> {
                                formatDistanceResult(set.distanceKm, set.durationSeconds)
                            }
                        }
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!set.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else if (exercise.exerciseType == WorkoutExerciseType.TIMER) {
                            TimerCyan
                        } else {
                            AthleticGreen
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalRecordBadge() {
    Surface(
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, EnergyAmber.copy(alpha = 0.6f)),
        color = androidx.compose.ui.graphics.Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            EnergyAmber.copy(alpha = 0.28f),
                            AthleticGreen.copy(alpha = 0.24f),
                        ),
                    ),
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = "🏆 Новый рекорд!",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = EnergyAmber,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SummaryStatRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun WorkoutNoteBlock(
    noteText: String,
    onNoteChanged: (String) -> Unit,
) {
    var expanded by remember(noteText.isNotBlank()) { mutableStateOf(noteText.isNotBlank()) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        if (!expanded) {
            OutlinedButton(
                onClick = { expanded = true },
                border = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = AthleticGreen,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Добавить заметку о тренировке",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = AthleticGreen,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Заметка о тренировке",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = onNoteChanged,
                    placeholder = { Text("Как прошла тренировка, самочувствие, акценты...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
