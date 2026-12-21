package com.sporttracker.app.feature.workout.ui.active

import android.media.RingtoneManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.StepValueControl
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.core.ui.components.formatDistanceKm
import com.sporttracker.app.core.ui.components.formatDistanceResult
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.OnAthleticGreen
import com.sporttracker.app.core.ui.theme.OnTimerCyan
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import com.sporttracker.app.feature.workout.domain.usecase.ProgressionHint
import com.sporttracker.app.feature.workout.domain.usecase.ProgressionHintTone
import com.sporttracker.app.feature.workout.service.RestTimerState

@Composable
fun ActiveWorkoutRoute(
    onNavigateToSummary: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: ActiveWorkoutViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ActiveWorkoutEvent.NavigateToSummary -> onNavigateToSummary(event.sessionId)
                ActiveWorkoutEvent.NavigateBack -> onNavigateBack()
                ActiveWorkoutEvent.TargetDurationReachedCue -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    try {
                        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        uri?.let { RingtoneManager.getRingtone(context.applicationContext, it)?.play() }
                    } catch (_: Exception) {
                        // Ignore audio failures on headless/muted devices.
                    }
                }
            }
        }
    }

    BackHandler(enabled = !uiState.isLoading) {
        viewModel.requestExitConfirmation()
    }

    ActiveWorkoutScreen(
        uiState = uiState,
        onBackClick = viewModel::requestExitConfirmation,
        onDecrementWeight = viewModel::decrementWeight,
        onIncrementWeight = viewModel::incrementWeight,
        onWeightTextChanged = viewModel::onWeightTextChanged,
        onSetZeroWeight = viewModel::setZeroWeight,
        onCompleteWeightSet = viewModel::completeWeightSet,
        onDecrementReps = viewModel::decrementReps,
        onIncrementReps = viewModel::incrementReps,
        onConfirmReps = viewModel::confirmReps,
        onDecrementDistance = viewModel::decrementDistance,
        onIncrementDistance = viewModel::incrementDistance,
        onDistanceTextChanged = viewModel::onDistanceTextChanged,
        onConfirmDistance = viewModel::confirmDistance,
        onStepBackToPreviousSet = viewModel::stepBackToPreviousSet,
        onSkipExerciseClick = viewModel::requestSkipExerciseConfirmation,
        onDismissSkipExerciseDialog = viewModel::dismissSkipExerciseConfirmation,
        onConfirmSkipExercise = viewModel::confirmSkipExercise,
        onStartStopwatch = viewModel::startStopwatch,
        onStopStopwatch = viewModel::stopStopwatchAndCompleteSet,
        onAddRest15s = { viewModel.addRestSeconds(15) },
        onSkipRest = viewModel::skipRest,
        onDismissExitDialog = viewModel::dismissExitConfirmation,
        onFinishEarlyAndSave = viewModel::finishEarlyAndSave,
        onCancelWorkout = viewModel::cancelWorkoutAndExit,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    uiState: ActiveWorkoutUiState,
    onBackClick: () -> Unit,
    onDecrementWeight: () -> Unit,
    onIncrementWeight: () -> Unit,
    onWeightTextChanged: (String) -> Unit,
    onSetZeroWeight: () -> Unit,
    onCompleteWeightSet: () -> Unit,
    onDecrementReps: () -> Unit,
    onIncrementReps: () -> Unit,
    onConfirmReps: () -> Unit,
    onDecrementDistance: () -> Unit,
    onIncrementDistance: () -> Unit,
    onDistanceTextChanged: (String) -> Unit,
    onConfirmDistance: () -> Unit,
    onStepBackToPreviousSet: () -> Unit,
    onSkipExerciseClick: () -> Unit,
    onDismissSkipExerciseDialog: () -> Unit,
    onConfirmSkipExercise: () -> Unit,
    onStartStopwatch: () -> Unit,
    onStopStopwatch: () -> Unit,
    onAddRest15s: () -> Unit,
    onSkipRest: () -> Unit,
    onDismissExitDialog: () -> Unit,
    onFinishEarlyAndSave: () -> Unit,
    onCancelWorkout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.showExitDialog) {
        AlertDialog(
            onDismissRequest = onDismissExitDialog,
            title = { Text("Завершить тренировку?") },
            text = {
                Text("Вы можете сохранить уже выполненные подходы в историю или полностью отменить эту сессию.")
            },
            confirmButton = {
                Button(
                    onClick = onFinishEarlyAndSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AthleticGreen,
                        contentColor = OnAthleticGreen,
                    ),
                ) {
                    Text("Сохранить и завершить")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onCancelWorkout) {
                        Text(
                            text = "Отменить",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(onClick = onDismissExitDialog) {
                        Text("Продолжить")
                    }
                }
            },
        )
    }

    if (uiState.showSkipExerciseDialog) {
        val currentName = uiState.currentExercise?.name.orEmpty()
        val isLastExercise = uiState.currentExerciseIndex + 1 >= uiState.totalExercises
        AlertDialog(
            onDismissRequest = onDismissSkipExerciseDialog,
            title = { Text("Пропустить упражнение?") },
            text = {
                Text(
                    if (isLastExercise) {
                        "Оставшиеся подходы «$currentName» будут отмечены как пропущенные, и тренировка завершится."
                    } else {
                        "Оставшиеся подходы «$currentName» будут отмечены как пропущенные. Вы сразу перейдёте к следующему упражнению без отдыха."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmSkipExercise,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EnergyAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Пропустить")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSkipExerciseDialog) {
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
                        text = uiState.session?.planName ?: "Тренировка",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onBackClick) {
                        Text(
                            text = "Завершить",
                            color = EnergyAmber,
                        )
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

        val exercise = uiState.currentExercise
        val set = uiState.currentSet

        if (uiState.errorMessage != null || exercise == null || set == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = uiState.errorMessage ?: "Завершаем тренировку...",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top progress & exercise header
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val targetProgress = if (uiState.totalExercises > 0) {
                    (uiState.currentExerciseIndex + 1).toFloat() / uiState.totalExercises.toFloat()
                } else {
                    0f
                }
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress.coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    label = "workoutProgress",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Упражнение ${uiState.currentExerciseIndex + 1} из ${uiState.totalExercises}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = AthleticGreen.copy(alpha = 0.16f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "Подход ${set.setNumber} из ${exercise.targetSets}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AthleticGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = AthleticGreen,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                val description = exercise.description?.trim().orEmpty()
                AnimatedVisibility(
                    visible = description.isNotEmpty(),
                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
                ) {
                    ExerciseDescriptionCard(
                        exerciseKey = exercise.id,
                        description = description,
                    )
                }
            }

            // Center interactive block: Reps/Distance input (with compact rest above) vs Rest vs Weight/Timer/Distance
            // Using a stable enum key prevents text input / focus resets when digits change.
            val haptic = LocalHapticFeedback.current
            val centerMode = when {
                uiState.isAwaitingRepsInput -> ActiveCenterMode.REPS_INPUT
                uiState.isAwaitingDistanceInput -> ActiveCenterMode.DISTANCE_INPUT
                uiState.isResting -> ActiveCenterMode.REST
                else -> when (exercise.exerciseType) {
                    WorkoutExerciseType.WEIGHT_REPS -> ActiveCenterMode.WEIGHT_ACTIVE
                    WorkoutExerciseType.TIMER -> ActiveCenterMode.TIMER_ACTIVE
                    WorkoutExerciseType.DISTANCE -> ActiveCenterMode.DISTANCE_ACTIVE
                }
            }
            AnimatedContent(
                targetState = centerMode,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                        slideInVertically(
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                            initialOffsetY = { it / 14 },
                        )) togetherWith (
                        fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                targetOffsetY = { -it / 16 },
                            )
                        )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing)),
                label = "activeCenterMode",
            ) { mode ->
                when (mode) {
                    ActiveCenterMode.REPS_INPUT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimatedVisibility(
                                visible = uiState.isResting,
                                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                                exit = fadeOut(tween(160)) + shrinkVertically(tween(200)),
                            ) {
                                CompactRestTimerBar(
                                    restState = uiState.restTimerState,
                                    onAdd15s = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddRest15s()
                                    },
                                    onSkipRest = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipRest()
                                    },
                                )
                            }
                            RepsInputBlock(
                                repsText = uiState.repsText,
                                suggestedReps = exercise.suggestedReps,
                                onDecrementReps = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDecrementReps()
                                },
                                onIncrementReps = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onIncrementReps()
                                },
                                onConfirmReps = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onConfirmReps()
                                },
                                isBusy = uiState.isFinishing,
                            )
                        }
                    }

                    ActiveCenterMode.DISTANCE_INPUT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimatedVisibility(
                                visible = uiState.isResting,
                                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                                exit = fadeOut(tween(160)) + shrinkVertically(tween(200)),
                            ) {
                                CompactRestTimerBar(
                                    restState = uiState.restTimerState,
                                    onAdd15s = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddRest15s()
                                    },
                                    onSkipRest = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipRest()
                                    },
                                )
                            }
                            DistanceInputBlock(
                                distanceText = uiState.distanceText,
                                suggestedDistanceKm = exercise.suggestedDistanceKm,
                                onDecrementDistance = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDecrementDistance()
                                },
                                onIncrementDistance = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onIncrementDistance()
                                },
                                onDistanceTextChanged = onDistanceTextChanged,
                                onConfirmDistance = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onConfirmDistance()
                                },
                                isBusy = uiState.isFinishing,
                            )
                        }
                    }

                    ActiveCenterMode.REST -> {
                        RestTimerBlock(
                            restState = uiState.restTimerState,
                            onAdd15s = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddRest15s()
                            },
                            onSkipRest = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipRest()
                            },
                        )
                    }

                    ActiveCenterMode.WEIGHT_ACTIVE -> {
                        WeightExerciseBlock(
                            weightText = uiState.weightText,
                            suggestedWeightKg = exercise.suggestedWeightKg,
                            suggestedReps = exercise.suggestedReps,
                            progressionHint = uiState.currentProgressionHint,
                            onDecrementWeight = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDecrementWeight()
                            },
                            onIncrementWeight = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIncrementWeight()
                            },
                            onWeightTextChanged = onWeightTextChanged,
                            onSetZeroWeight = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetZeroWeight()
                            },
                            onCompleteSet = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCompleteWeightSet()
                            },
                            isBusy = uiState.isFinishing,
                        )
                    }

                    ActiveCenterMode.TIMER_ACTIVE -> {
                        TimerExerciseBlock(
                            exercise = exercise,
                            progressionHint = uiState.currentProgressionHint,
                            isRunning = uiState.isStopwatchRunning,
                            elapsedSeconds = uiState.stopwatchElapsedSeconds,
                            targetReached = uiState.targetDurationReached,
                            onStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStartStopwatch()
                            },
                            onStop = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStopStopwatch()
                            },
                            isBusy = uiState.isFinishing,
                        )
                    }

                    ActiveCenterMode.DISTANCE_ACTIVE -> {
                        DistanceExerciseBlock(
                            exercise = exercise,
                            progressionHint = uiState.currentProgressionHint,
                            isRunning = uiState.isStopwatchRunning,
                            elapsedSeconds = uiState.stopwatchElapsedSeconds,
                            onStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStartStopwatch()
                            },
                            onStop = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStopStopwatch()
                            },
                            isBusy = uiState.isFinishing,
                        )
                    }
                }
            }

            // Bottom subtle hint & optional rollback / skip exercise
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uiState.canStepBack) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStepBackToPreviousSet()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "К прошлому подходу",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    TextButton(
                        onClick = onSkipExerciseClick,
                        enabled = !uiState.isFinishing,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = EnergyAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Пропустить упражнение",
                            style = MaterialTheme.typography.labelLarge,
                            color = EnergyAmber,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = if (uiState.isResting) {
                        "Таймер работает и при свернутом экране"
                    } else {
                        "Отдых после подхода: ${formatSecondsTimer(exercise.restSeconds)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private enum class ActiveCenterMode {
    REPS_INPUT,
    DISTANCE_INPUT,
    REST,
    WEIGHT_ACTIVE,
    TIMER_ACTIVE,
    DISTANCE_ACTIVE,
}

@Composable
private fun LivePulsingDot(
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liveDotPulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveDotAlpha",
    )
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveDotScale",
    )
    Box(
        modifier = modifier
            .size(10.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun ExerciseDescriptionCard(
    exerciseKey: Long,
    description: String,
) {
    var expanded by remember(exerciseKey) { mutableStateOf(false) }
    var hasOverflow by remember(exerciseKey, description) { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
            .clickable(enabled = hasOverflow || expanded) { expanded = !expanded },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = TimerCyan,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (!expanded && result.hasVisualOverflow) {
                            hasOverflow = true
                        }
                    },
                )
                if (hasOverflow || expanded) {
                    Text(
                        text = if (expanded) "Свернуть" else "Подробнее",
                        style = MaterialTheme.typography.labelMedium,
                        color = TimerCyan,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightExerciseBlock(
    weightText: String,
    suggestedWeightKg: Double?,
    suggestedReps: Int?,
    progressionHint: ProgressionHint?,
    onDecrementWeight: () -> Unit,
    onIncrementWeight: () -> Unit,
    onWeightTextChanged: (String) -> Unit,
    onSetZeroWeight: () -> Unit,
    onCompleteSet: () -> Unit,
    isBusy: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Рабочий вес (кг)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "${weightText.ifBlank { "0" }} кг",
                    style = MaterialTheme.typography.displayLarge,
                    color = AthleticGreen,
                    textAlign = TextAlign.Center,
                )

                StepValueControl(
                    valueText = "Шаг 2.5 кг",
                    onDecrement = onDecrementWeight,
                    onIncrement = onIncrementWeight,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = onWeightTextChanged,
                        label = { Text("Точный вес (кг)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = onSetZeroWeight,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text(
                            text = "0 кг",
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                val previousText = when {
                    suggestedWeightKg != null && suggestedReps != null ->
                        "Прошлая тренировка: ${formatWeightKg(suggestedWeightKg)} кг × $suggestedReps повт."
                    suggestedWeightKg != null ->
                        "Прошлая тренировка: ${formatWeightKg(suggestedWeightKg)} кг"
                    suggestedReps != null ->
                        "Прошлая тренировка: $suggestedReps повт."
                    else -> null
                }
                if (previousText != null) {
                    Text(
                        text = previousText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (progressionHint != null) {
                    ProgressionHintChip(hint = progressionHint)
                }
            }
        }

        Button(
            onClick = onCompleteSet,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AthleticGreen,
                contentColor = OnAthleticGreen,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Сделано",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun TimerExerciseBlock(
    exercise: WorkoutExerciseLog,
    progressionHint: ProgressionHint?,
    isRunning: Boolean,
    elapsedSeconds: Int,
    targetReached: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    isBusy: Boolean,
) {
    val accentColor = when {
        targetReached -> AthleticGreen
        isRunning -> TimerCyan
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isRunning) {
                        LivePulsingDot(
                            color = if (targetReached) AthleticGreen else TimerCyan,
                        )
                    }
                    Text(
                        text = when {
                            targetReached -> "Цель достигнута!"
                            isRunning -> "Выполнение..."
                            else -> "Подготовьтесь"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            targetReached -> AthleticGreen
                            isRunning -> TimerCyan
                            else -> EnergyAmber
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = formatClockTimer(elapsedSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    color = accentColor,
                )

                val target = exercise.targetDurationSeconds
                if (target != null) {
                    Text(
                        text = "Цель: ${formatSecondsTimer(target)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (progressionHint != null) {
                    ProgressionHintChip(hint = progressionHint)
                }
            }
        }

        if (!isRunning) {
            Button(
                onClick = onStart,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticGreen,
                    contentColor = OnAthleticGreen,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Старт",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            Button(
                onClick = onStop,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TimerCyan,
                    contentColor = OnTimerCyan,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Остановить",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CompactRestTimerBar(
    restState: RestTimerState,
    onAdd15s: () -> Unit,
    onSkipRest: () -> Unit,
) {
    val rawProgress = if (restState.totalSeconds > 0) {
        restState.remainingSeconds.toFloat() / restState.totalSeconds.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "compactRestProgress",
    )
    val accentColor by animateColorAsState(
        targetValue = when {
            restState.remainingSeconds <= 3 -> AthleticGreen
            restState.remainingSeconds <= 10 -> EnergyAmber
            else -> TimerCyan
        },
        animationSpec = tween(durationMillis = 280),
        label = "compactRestColor",
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    Text(
                        text = if (restState.isInterExercise) "Отдых между упр." else "Отдых",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatClockTimer(restState.remainingSeconds),
                        style = MaterialTheme.typography.titleLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onAdd15s,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = "+15 сек",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Button(
                        onClick = onSkipRest,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AthleticGreen,
                            contentColor = OnAthleticGreen,
                        ),
                    ) {
                        Text(
                            text = "Пропустить",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
            )
            if (restState.isInterExercise && restState.exerciseName.isNotBlank()) {
                Text(
                    text = "Далее: ${restState.exerciseName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RepsInputBlock(
    repsText: String,
    suggestedReps: Int?,
    onDecrementReps: () -> Unit,
    onIncrementReps: () -> Unit,
    onConfirmReps: () -> Unit,
    isBusy: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Сколько повторений выполнено?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "${repsText.ifBlank { "0" }} повт.",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = AthleticGreen,
                    textAlign = TextAlign.Center,
                )

                StepValueControl(
                    valueText = "Шаг 1 повт.",
                    onDecrement = onDecrementReps,
                    onIncrement = onIncrementReps,
                    decrementEnabled = (repsText.toIntOrNull() ?: 1) > 1,
                )

                if (suggestedReps != null) {
                    Text(
                        text = "Прошлый подход: $suggestedReps повт.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(
            onClick = onConfirmReps,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AthleticGreen,
                contentColor = OnAthleticGreen,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Готово",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DistanceExerciseBlock(
    exercise: WorkoutExerciseLog,
    progressionHint: ProgressionHint?,
    isRunning: Boolean,
    elapsedSeconds: Int,
    onStart: () -> Unit,
    onStop: () -> Unit,
    isBusy: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isRunning) {
                        LivePulsingDot(color = TimerCyan)
                    }
                    Text(
                        text = if (isRunning) "В пути" else "Подготовьтесь",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isRunning) TimerCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = formatClockTimer(elapsedSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isRunning) TimerCyan else MaterialTheme.colorScheme.onSurface,
                )

                val prevDistance = exercise.suggestedDistanceKm
                if (prevDistance != null) {
                    Text(
                        text = "Прошлая тренировка: ${formatDistanceResult(prevDistance, exercise.suggestedDurationSeconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (progressionHint != null) {
                    ProgressionHintChip(hint = progressionHint)
                }
            }
        }

        if (!isRunning) {
            Button(
                onClick = onStart,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticGreen,
                    contentColor = OnAthleticGreen,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Начать",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            Button(
                onClick = onStop,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TimerCyan,
                    contentColor = OnTimerCyan,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Остановить",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun DistanceInputBlock(
    distanceText: String,
    suggestedDistanceKm: Float?,
    onDecrementDistance: () -> Unit,
    onIncrementDistance: () -> Unit,
    onDistanceTextChanged: (String) -> Unit,
    onConfirmDistance: () -> Unit,
    isBusy: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Какая дистанция пройдена?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "${distanceText.ifBlank { "0" }} км",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = AthleticGreen,
                    textAlign = TextAlign.Center,
                )

                StepValueControl(
                    valueText = "Шаг 0.5 км",
                    onDecrement = onDecrementDistance,
                    onIncrement = onIncrementDistance,
                    decrementEnabled = (distanceText.toFloatOrNull() ?: 0f) > 0f,
                )

                OutlinedTextField(
                    value = distanceText,
                    onValueChange = onDistanceTextChanged,
                    label = { Text("Дистанция (км)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (suggestedDistanceKm != null) {
                    Text(
                        text = "Прошлый раз: ${formatDistanceKm(suggestedDistanceKm)} км",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(
            onClick = onConfirmDistance,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AthleticGreen,
                contentColor = OnAthleticGreen,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Готово",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun RestTimerBlock(
    restState: RestTimerState,
    onAdd15s: () -> Unit,
    onSkipRest: () -> Unit,
) {
    val rawProgress = if (restState.totalSeconds > 0) {
        restState.remainingSeconds.toFloat() / restState.totalSeconds.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "restRingProgress",
    )
    val accentColor by animateColorAsState(
        targetValue = when {
            restState.remainingSeconds <= 3 -> AthleticGreen
            restState.remainingSeconds <= 10 -> EnergyAmber
            else -> TimerCyan
        },
        animationSpec = tween(durationMillis = 280),
        label = "restRingColor",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (restState.isInterExercise) {
                        "Отдых между упражнениями"
                    } else {
                        "Отдых"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                if (restState.isInterExercise && restState.exerciseName.isNotBlank()) {
                    Text(
                        text = "Далее: ${restState.exerciseName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(196.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatClockTimer(restState.remainingSeconds),
                            style = MaterialTheme.typography.displayLarge,
                            color = accentColor,
                        )
                        if (restState.totalSeconds > 0) {
                            Text(
                                text = "из ${formatClockTimer(restState.totalSeconds)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onAdd15s,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            ) {
                Text(
                    text = "+15 сек",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onSkipRest,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticGreen,
                    contentColor = OnAthleticGreen,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Пропустить",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProgressionHintChip(
    hint: ProgressionHint,
    modifier: Modifier = Modifier,
) {
    val accent = when (hint.tone) {
        ProgressionHintTone.STEP_UP -> AthleticGreen
        ProgressionHintTone.TARGET -> TimerCyan
    }
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = hint.text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
