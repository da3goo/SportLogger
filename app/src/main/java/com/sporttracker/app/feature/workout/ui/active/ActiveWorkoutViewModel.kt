package com.sporttracker.app.feature.workout.ui.active

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sporttracker.app.core.ui.navigation.SportTrackerRoute
import com.sporttracker.app.feature.settings.data.preferences.TimerPreferences
import com.sporttracker.app.feature.settings.data.preferences.TimerPreferencesRepository
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseLog
import com.sporttracker.app.feature.workout.domain.model.WorkoutExerciseType
import com.sporttracker.app.feature.workout.domain.model.WorkoutSession
import com.sporttracker.app.feature.workout.domain.model.WorkoutSetLog
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import com.sporttracker.app.feature.workout.domain.usecase.CompleteSetUseCase
import com.sporttracker.app.feature.workout.domain.usecase.ExerciseProgressionUseCase
import com.sporttracker.app.feature.workout.domain.usecase.FinishWorkoutSessionUseCase
import com.sporttracker.app.feature.workout.domain.usecase.ProgressionHint
import com.sporttracker.app.feature.workout.service.RestTimerController
import com.sporttracker.app.feature.workout.service.RestTimerState
import com.sporttracker.app.core.ui.components.formatDistanceKm
import com.sporttracker.app.core.ui.components.formatWeightKg
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ActiveWorkoutEvent {
    data class NavigateToSummary(val sessionId: Long) : ActiveWorkoutEvent
    data object NavigateBack : ActiveWorkoutEvent
    data object TargetDurationReachedCue : ActiveWorkoutEvent
}

data class ActiveWorkoutUiState(
    val isLoading: Boolean = true,
    val isFinishing: Boolean = false,
    val session: WorkoutSession? = null,
    val currentExerciseIndex: Int = 0,
    val currentSetIndex: Int = 0,
    val weightText: String = "0",
    val repsText: String = "10",
    val isAwaitingRepsInput: Boolean = false,
    val pendingRepsSetId: Long? = null,
    val pendingFinishAfterReps: Boolean = false,
    val distanceText: String = "0",
    val isAwaitingDistanceInput: Boolean = false,
    val pendingDistanceSetId: Long? = null,
    val pendingFinishAfterDistance: Boolean = false,
    val isStopwatchRunning: Boolean = false,
    val stopwatchElapsedSeconds: Int = 0,
    val targetDurationReached: Boolean = false,
    val isResting: Boolean = false,
    val restTimerState: RestTimerState = RestTimerState(),
    val showExitDialog: Boolean = false,
    val showSkipExerciseDialog: Boolean = false,
    val progressionHintsByExerciseId: Map<Long, ProgressionHint> = emptyMap(),
    val errorMessage: String? = null,
) {
    val currentExercise: WorkoutExerciseLog?
        get() = session?.exerciseLogs?.getOrNull(currentExerciseIndex)

    val currentProgressionHint: ProgressionHint?
        get() = currentExercise?.let { progressionHintsByExerciseId[it.id] }

    val currentSet: WorkoutSetLog?
        get() = currentExercise?.sets?.getOrNull(currentSetIndex)

    val totalExercises: Int
        get() = session?.exerciseLogs?.size ?: 0

    val canStepBack: Boolean
        get() = !isFinishing && currentExercise != null &&
            (isAwaitingRepsInput || isAwaitingDistanceInput || isResting || currentSetIndex > 0)
}

@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    private val completeSetUseCase: CompleteSetUseCase,
    private val finishWorkoutSessionUseCase: FinishWorkoutSessionUseCase,
    private val exerciseProgressionUseCase: ExerciseProgressionUseCase,
    private val restTimerController: RestTimerController,
    private val timerPreferencesRepository: TimerPreferencesRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SportTrackerRoute.ActiveWorkout>()
    private val sessionId: Long = route.sessionId

    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ActiveWorkoutEvent>()
    val events: SharedFlow<ActiveWorkoutEvent> = _events.asSharedFlow()

    private var stopwatchJob: Job? = null
    private var stopwatchStartElapsedMs: Long = 0L

    init {
        observeRestTimer()
        loadSession()
    }

    private fun observeRestTimer() {
        viewModelScope.launch {
            restTimerController.state.collect { timerState ->
                _uiState.update { it.copy(restTimerState = timerState) }
                if (timerState.isFinished && _uiState.value.isResting) {
                    if (_uiState.value.isAwaitingRepsInput) {
                        savePendingRepsIfAny()
                    }
                    if (_uiState.value.isAwaitingDistanceInput) {
                        savePendingDistanceIfAny()
                    }
                    restTimerController.acknowledgeFinished()
                    advanceAfterRest()
                }
            }
        }
    }

    private fun loadSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val session = workoutRepository.getSession(sessionId)
                if (session == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Сессия тренировки не найдена.",
                        )
                    }
                    return@launch
                }

                val (exIdx, setIdx) = findFirstIncompleteIndices(session)
                val exercise = session.exerciseLogs.getOrNull(exIdx)
                val set = exercise?.sets?.getOrNull(setIdx)
                val initialWeight = set?.weightKg ?: exercise?.suggestedWeightKg ?: 0.0
                val initialReps = set?.reps ?: exercise?.suggestedReps ?: DEFAULT_REPS
                val initialDistance = set?.distanceKm ?: exercise?.suggestedDistanceKm ?: 0f
                val progressionHints = runCatching {
                    exerciseProgressionUseCase(session)
                }.getOrDefault(emptyMap())

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        session = session,
                        currentExerciseIndex = exIdx,
                        currentSetIndex = setIdx,
                        weightText = formatWeightKg(initialWeight),
                        repsText = initialReps.toString(),
                        distanceText = formatDistanceKm(initialDistance),
                        progressionHintsByExerciseId = progressionHints,
                    )
                }

                // If all sets were already completed (e.g. reopened), finish immediately.
                if (exercise == null || set == null) {
                    completeWorkout()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Ошибка загрузки тренировки.",
                    )
                }
            }
        }
    }

    private fun findFirstIncompleteIndices(session: WorkoutSession): Pair<Int, Int> {
        session.exerciseLogs.forEachIndexed { exIndex, exercise ->
            val setIndex = exercise.sets.indexOfFirst { !it.isCompleted }
            if (setIndex >= 0) {
                return exIndex to setIndex
            }
        }
        return session.exerciseLogs.size to 0
    }

    fun decrementWeight() {
        val current = parseWeight(uiState.value.weightText) ?: 0.0
        val next = (current - WEIGHT_STEP_KG).coerceAtLeast(0.0)
        _uiState.update { it.copy(weightText = formatWeightKg(next)) }
    }

    fun incrementWeight() {
        val current = parseWeight(uiState.value.weightText) ?: 0.0
        val next = current + WEIGHT_STEP_KG
        _uiState.update { it.copy(weightText = formatWeightKg(next)) }
    }

    fun onWeightTextChanged(input: String) {
        val sanitized = input.replace(',', '.')
        if (sanitized.isEmpty() || sanitized.matches(WEIGHT_INPUT_REGEX)) {
            _uiState.update { it.copy(weightText = sanitized) }
        }
    }

    fun setZeroWeight() {
        _uiState.update { it.copy(weightText = "0") }
    }

    fun stepBackToPreviousSet() {
        val state = _uiState.value
        val exercise = state.currentExercise ?: return
        val session = state.session ?: return
        if (!state.canStepBack) return

        stopwatchJob?.cancel()
        restTimerController.skipTimer()

        val targetSetIndex = if (state.isAwaitingRepsInput || state.isAwaitingDistanceInput || state.isResting) {
            state.currentSetIndex
        } else {
            (state.currentSetIndex - 1).coerceAtLeast(0)
        }
        val targetSet = exercise.sets.getOrNull(targetSetIndex) ?: return

        viewModelScope.launch {
            val resetSet = targetSet.copy(isCompleted = false)
            workoutRepository.saveSetResult(resetSet)
            val updatedSession = replaceSetInSession(session, exercise.id, resetSet)

            val restoredWeight = resetSet.weightKg ?: exercise.suggestedWeightKg ?: 0.0
            val restoredReps = resetSet.reps ?: exercise.suggestedReps ?: DEFAULT_REPS
            val restoredDistance = resetSet.distanceKm ?: exercise.suggestedDistanceKm ?: 0f

            _uiState.update {
                it.copy(
                    session = updatedSession,
                    currentSetIndex = targetSetIndex,
                    weightText = formatWeightKg(restoredWeight),
                    repsText = restoredReps.toString(),
                    distanceText = formatDistanceKm(restoredDistance),
                    isAwaitingRepsInput = false,
                    pendingRepsSetId = null,
                    pendingFinishAfterReps = false,
                    isAwaitingDistanceInput = false,
                    pendingDistanceSetId = null,
                    pendingFinishAfterDistance = false,
                    isResting = false,
                    isStopwatchRunning = false,
                    stopwatchElapsedSeconds = 0,
                    targetDurationReached = false,
                )
            }
        }
    }

    fun decrementReps() {
        val current = parseReps(uiState.value.repsText) ?: DEFAULT_REPS
        val next = (current - 1).coerceAtLeast(1)
        _uiState.update { it.copy(repsText = next.toString()) }
    }

    fun incrementReps() {
        val current = parseReps(uiState.value.repsText) ?: 0
        val next = (current + 1).coerceAtMost(999)
        _uiState.update { it.copy(repsText = next.toString()) }
    }

    fun onRepsTextChanged(input: String) {
        if (input.isEmpty() || input.matches(REPS_INPUT_REGEX)) {
            _uiState.update { it.copy(repsText = input) }
        }
    }

    fun decrementDistance() {
        val current = parseDistance(uiState.value.distanceText) ?: 0f
        val next = (current - DISTANCE_STEP_KM).coerceAtLeast(0f)
        _uiState.update { it.copy(distanceText = formatDistanceKm(next)) }
    }

    fun incrementDistance() {
        val current = parseDistance(uiState.value.distanceText) ?: 0f
        val next = (current + DISTANCE_STEP_KM).coerceAtMost(999f)
        _uiState.update { it.copy(distanceText = formatDistanceKm(next)) }
    }

    fun onDistanceTextChanged(input: String) {
        val sanitized = input.replace(',', '.')
        if (sanitized.isEmpty() || sanitized.matches(DISTANCE_INPUT_REGEX)) {
            _uiState.update { it.copy(distanceText = sanitized) }
        }
    }

    fun confirmDistance() {
        val state = _uiState.value
        if (!state.isAwaitingDistanceInput || state.isFinishing) return

        viewModelScope.launch {
            val updatedSession = savePendingDistanceIfAny()
            val shouldFinish = _uiState.value.pendingFinishAfterDistance
            val isResting = _uiState.value.isResting
            _uiState.update {
                it.copy(
                    isAwaitingDistanceInput = false,
                    pendingDistanceSetId = null,
                    pendingFinishAfterDistance = false,
                )
            }

            if (shouldFinish) {
                completeWorkout()
            } else if (!isResting && updatedSession != null) {
                advanceToNextSetOrExercise(updatedSession)
            }
        }
    }

    private suspend fun savePendingDistanceIfAny(): WorkoutSession? {
        val state = _uiState.value
        val session = state.session ?: return null
        val setId = state.pendingDistanceSetId ?: return session
        val distanceKm = parseDistance(state.distanceText) ?: 0f

        var targetSet: WorkoutSetLog? = null
        session.exerciseLogs.forEach { ex ->
            ex.sets.firstOrNull { it.id == setId }?.let { targetSet = it }
        }
        val existingSet = targetSet ?: return session
        val updatedSet = existingSet.copy(distanceKm = distanceKm)
        workoutRepository.saveSetResult(updatedSet)
        val updatedSession = replaceSetInSession(session, existingSet.exerciseLogId, updatedSet)
        _uiState.update { it.copy(session = updatedSession) }
        return updatedSession
    }

    fun completeWeightSet() {
        val state = _uiState.value
        val exercise = state.currentExercise ?: return
        val set = state.currentSet ?: return
        if (state.isResting || state.isAwaitingRepsInput || state.isFinishing) return

        val weight = parseWeight(state.weightText) ?: 0.0
        val prefilledReps = parseReps(state.repsText) ?: exercise.suggestedReps ?: DEFAULT_REPS
        viewModelScope.launch {
            val updatedSet = completeSetUseCase(
                setLog = set,
                weightKg = weight,
                reps = prefilledReps,
            )
            handleWeightSetCompleted(exercise = exercise, updatedSet = updatedSet, prefilledReps = prefilledReps)
        }
    }

    private suspend fun handleWeightSetCompleted(
        exercise: WorkoutExerciseLog,
        updatedSet: WorkoutSetLog,
        prefilledReps: Int,
    ) {
        val currentSession = _uiState.value.session ?: return
        val updatedSession = replaceSetInSession(currentSession, exercise.id, updatedSet)
        val exIdx = _uiState.value.currentExerciseIndex
        val setIdx = _uiState.value.currentSetIndex
        val isLastSetOfWorkout = isLastSet(updatedSession, exIdx, setIdx)

        val restPlan = resolveRestPlan(updatedSession, exIdx, setIdx, exercise, updatedSet.setNumber)
        val shouldStartRest = restPlan != null
        _uiState.update {
            it.copy(
                session = updatedSession,
                isAwaitingRepsInput = true,
                pendingRepsSetId = updatedSet.id,
                pendingFinishAfterReps = isLastSetOfWorkout,
                repsText = prefilledReps.toString(),
                isResting = shouldStartRest,
            )
        }

        if (restPlan != null) {
            restTimerController.startTimer(
                durationSeconds = restPlan.durationSeconds,
                exerciseName = restPlan.exerciseName,
                setInfo = restPlan.setInfo,
                isInterExercise = restPlan.isInterExercise,
            )
        }
    }

    fun confirmReps() {
        val state = _uiState.value
        if (!state.isAwaitingRepsInput || state.isFinishing) return

        viewModelScope.launch {
            val updatedSession = savePendingRepsIfAny()
            val shouldFinish = _uiState.value.pendingFinishAfterReps
            val isResting = _uiState.value.isResting
            _uiState.update {
                it.copy(
                    isAwaitingRepsInput = false,
                    pendingRepsSetId = null,
                    pendingFinishAfterReps = false,
                )
            }

            if (shouldFinish) {
                completeWorkout()
            } else if (!isResting && updatedSession != null) {
                advanceToNextSetOrExercise(updatedSession)
            }
        }
    }

    private suspend fun savePendingRepsIfAny(): WorkoutSession? {
        val state = _uiState.value
        val session = state.session ?: return null
        val setId = state.pendingRepsSetId ?: return session
        val reps = parseReps(state.repsText) ?: DEFAULT_REPS

        var targetSet: WorkoutSetLog? = null
        session.exerciseLogs.forEach { ex ->
            ex.sets.firstOrNull { it.id == setId }?.let { targetSet = it }
        }
        val existingSet = targetSet ?: return session
        val updatedSet = existingSet.copy(reps = reps)
        workoutRepository.saveSetResult(updatedSet)
        val updatedSession = replaceSetInSession(session, existingSet.exerciseLogId, updatedSet)
        _uiState.update { it.copy(session = updatedSession) }
        return updatedSession
    }

    private fun replaceSetInSession(
        session: WorkoutSession,
        exerciseId: Long,
        updatedSet: WorkoutSetLog,
    ): WorkoutSession {
        val updatedExercises = session.exerciseLogs.map { ex ->
            if (ex.id != exerciseId) {
                ex
            } else {
                ex.copy(
                    sets = ex.sets.map { s -> if (s.id == updatedSet.id) updatedSet else s },
                )
            }
        }
        return session.copy(exerciseLogs = updatedExercises)
    }

    fun startStopwatch() {
        val state = _uiState.value
        if (state.isStopwatchRunning || state.isResting) return

        stopwatchStartElapsedMs = SystemClock.elapsedRealtime()
        val targetSeconds = state.currentExercise?.targetDurationSeconds

        _uiState.update {
            it.copy(
                isStopwatchRunning = true,
                stopwatchElapsedSeconds = 0,
                targetDurationReached = false,
            )
        }

        stopwatchJob?.cancel()
        stopwatchJob = viewModelScope.launch {
            var cueSent = false
            while (isActive && _uiState.value.isStopwatchRunning) {
                val elapsedSec = ((SystemClock.elapsedRealtime() - stopwatchStartElapsedMs) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                val reached = targetSeconds != null && elapsedSec >= targetSeconds
                _uiState.update {
                    it.copy(
                        stopwatchElapsedSeconds = elapsedSec,
                        targetDurationReached = reached,
                    )
                }
                if (reached && !cueSent) {
                    cueSent = true
                    _events.emit(ActiveWorkoutEvent.TargetDurationReachedCue)
                }
                delay(STOPWATCH_TICK_MS)
            }
        }
    }

    fun stopStopwatchAndCompleteSet() {
        val state = _uiState.value
        if (!state.isStopwatchRunning) return
        val exercise = state.currentExercise ?: return
        val set = state.currentSet ?: return

        stopwatchJob?.cancel()
        val elapsedSec = ((SystemClock.elapsedRealtime() - stopwatchStartElapsedMs) / 1000L)
            .toInt()
            .coerceAtLeast(1)

        _uiState.update {
            it.copy(
                isStopwatchRunning = false,
                stopwatchElapsedSeconds = elapsedSec,
            )
        }

        viewModelScope.launch {
            if (exercise.exerciseType == WorkoutExerciseType.DISTANCE) {
                val prefilledDistance = parseDistance(state.distanceText)
                    ?: exercise.suggestedDistanceKm
                    ?: 0f
                val updatedSet = completeSetUseCase(
                    setLog = set,
                    durationSeconds = elapsedSec,
                    distanceKm = prefilledDistance,
                )
                handleDistanceSetCompleted(
                    exercise = exercise,
                    updatedSet = updatedSet,
                    prefilledDistanceKm = prefilledDistance,
                )
            } else {
                val updatedSet = completeSetUseCase(
                    setLog = set,
                    durationSeconds = elapsedSec,
                )
                handleSetCompleted(exercise = exercise, updatedSet = updatedSet)
            }
        }
    }

    private suspend fun handleDistanceSetCompleted(
        exercise: WorkoutExerciseLog,
        updatedSet: WorkoutSetLog,
        prefilledDistanceKm: Float,
    ) {
        val currentSession = _uiState.value.session ?: return
        val updatedSession = replaceSetInSession(currentSession, exercise.id, updatedSet)
        val exIdx = _uiState.value.currentExerciseIndex
        val setIdx = _uiState.value.currentSetIndex
        val isLastSetOfWorkout = isLastSet(updatedSession, exIdx, setIdx)

        val restPlan = resolveRestPlan(updatedSession, exIdx, setIdx, exercise, updatedSet.setNumber)
        val shouldStartRest = restPlan != null
        _uiState.update {
            it.copy(
                session = updatedSession,
                isAwaitingDistanceInput = true,
                pendingDistanceSetId = updatedSet.id,
                pendingFinishAfterDistance = isLastSetOfWorkout,
                distanceText = formatDistanceKm(prefilledDistanceKm),
                isResting = shouldStartRest,
            )
        }

        if (restPlan != null) {
            restTimerController.startTimer(
                durationSeconds = restPlan.durationSeconds,
                exerciseName = restPlan.exerciseName,
                setInfo = restPlan.setInfo,
                isInterExercise = restPlan.isInterExercise,
            )
        }
    }

    private suspend fun handleSetCompleted(
        exercise: WorkoutExerciseLog,
        updatedSet: WorkoutSetLog,
    ) {
        val currentSession = _uiState.value.session ?: return
        val updatedExercises = currentSession.exerciseLogs.map { ex ->
            if (ex.id != exercise.id) {
                ex
            } else {
                ex.copy(
                    sets = ex.sets.map { s -> if (s.id == updatedSet.id) updatedSet else s },
                )
            }
        }
        val updatedSession = currentSession.copy(exerciseLogs = updatedExercises)
        _uiState.update { it.copy(session = updatedSession) }

        val exIdx = _uiState.value.currentExerciseIndex
        val setIdx = _uiState.value.currentSetIndex
        val isLastSetOfWorkout = isLastSet(updatedSession, exIdx, setIdx)
        if (isLastSetOfWorkout) {
            completeWorkout()
            return
        }

        val restPlan = resolveRestPlan(updatedSession, exIdx, setIdx, exercise, updatedSet.setNumber)
        if (restPlan != null) {
            _uiState.update { it.copy(isResting = true) }
            restTimerController.startTimer(
                durationSeconds = restPlan.durationSeconds,
                exerciseName = restPlan.exerciseName,
                setInfo = restPlan.setInfo,
                isInterExercise = restPlan.isInterExercise,
            )
        } else {
            advanceToNextSetOrExercise(updatedSession)
        }
    }

    private data class RestPlan(
        val durationSeconds: Int,
        val exerciseName: String,
        val setInfo: String,
        val isInterExercise: Boolean,
    )

    private suspend fun resolveRestPlan(
        session: WorkoutSession,
        exIdx: Int,
        setIdx: Int,
        currentExercise: WorkoutExerciseLog,
        completedSetNumber: Int,
    ): RestPlan? {
        if (isLastSet(session, exIdx, setIdx)) return null
        val isLastSetOfExercise = setIdx + 1 >= currentExercise.sets.size
        return if (isLastSetOfExercise) {
            val nextExercise = session.exerciseLogs.getOrNull(exIdx + 1) ?: return null
            val interExerciseRest = runCatching {
                timerPreferencesRepository.getCurrent().interExerciseRestSeconds
            }.getOrDefault(TimerPreferences.DEFAULT_INTER_EXERCISE_REST_SECONDS)
            if (interExerciseRest > 0) {
                RestPlan(
                    durationSeconds = interExerciseRest,
                    exerciseName = nextExercise.name,
                    setInfo = "",
                    isInterExercise = true,
                )
            } else {
                null
            }
        } else {
            if (currentExercise.restSeconds > 0) {
                RestPlan(
                    durationSeconds = currentExercise.restSeconds,
                    exerciseName = currentExercise.name,
                    setInfo = "Подход $completedSetNumber из ${currentExercise.targetSets}",
                    isInterExercise = false,
                )
            } else {
                null
            }
        }
    }

    fun addRestSeconds(extraSeconds: Int = RestTimerController.DEFAULT_ADD_SECONDS) {
        restTimerController.addSeconds(extraSeconds)
    }

    fun skipRest() {
        viewModelScope.launch {
            if (_uiState.value.isAwaitingRepsInput) {
                savePendingRepsIfAny()
            }
            if (_uiState.value.isAwaitingDistanceInput) {
                savePendingDistanceIfAny()
            }
            restTimerController.skipTimer()
            advanceAfterRest()
        }
    }

    private fun advanceAfterRest() {
        val session = _uiState.value.session ?: return
        _uiState.update {
            it.copy(
                isResting = false,
                isAwaitingRepsInput = false,
                pendingRepsSetId = null,
                pendingFinishAfterReps = false,
                isAwaitingDistanceInput = false,
                pendingDistanceSetId = null,
                pendingFinishAfterDistance = false,
            )
        }
        advanceToNextSetOrExercise(session)
    }

    private fun advanceToNextSetOrExercise(session: WorkoutSession) {
        val exIdx = _uiState.value.currentExerciseIndex
        val setIdx = _uiState.value.currentSetIndex
        val currentEx = session.exerciseLogs.getOrNull(exIdx)

        val (nextExIdx, nextSetIdx) = if (currentEx != null && setIdx + 1 < currentEx.sets.size) {
            exIdx to (setIdx + 1)
        } else {
            (exIdx + 1) to 0
        }

        val nextEx = session.exerciseLogs.getOrNull(nextExIdx)
        val nextSet = nextEx?.sets?.getOrNull(nextSetIdx)

        if (nextEx == null || nextSet == null) {
            viewModelScope.launch { completeWorkout() }
            return
        }

        // Prefill weight and reps from the just-completed set if staying on the same WEIGHT_REPS exercise,
        // otherwise from nextSet / suggested values.
        val nextWeight = if (nextExIdx == exIdx && nextEx.exerciseType == WorkoutExerciseType.WEIGHT_REPS) {
            parseWeight(_uiState.value.weightText) ?: nextSet.weightKg ?: nextEx.suggestedWeightKg ?: 0.0
        } else {
            nextSet.weightKg ?: nextEx.suggestedWeightKg ?: 0.0
        }
        val nextReps = if (nextExIdx == exIdx && nextEx.exerciseType == WorkoutExerciseType.WEIGHT_REPS) {
            parseReps(_uiState.value.repsText) ?: nextSet.reps ?: nextEx.suggestedReps ?: DEFAULT_REPS
        } else {
            nextSet.reps ?: nextEx.suggestedReps ?: DEFAULT_REPS
        }
        val nextDistance = if (nextExIdx == exIdx && nextEx.exerciseType == WorkoutExerciseType.DISTANCE) {
            parseDistance(_uiState.value.distanceText) ?: nextSet.distanceKm ?: nextEx.suggestedDistanceKm ?: 0f
        } else {
            nextSet.distanceKm ?: nextEx.suggestedDistanceKm ?: 0f
        }

        _uiState.update {
            it.copy(
                currentExerciseIndex = nextExIdx,
                currentSetIndex = nextSetIdx,
                weightText = formatWeightKg(nextWeight),
                repsText = nextReps.toString(),
                distanceText = formatDistanceKm(nextDistance),
                isStopwatchRunning = false,
                stopwatchElapsedSeconds = 0,
                targetDurationReached = false,
            )
        }
    }

    private fun isLastSet(session: WorkoutSession, exIdx: Int, setIdx: Int): Boolean {
        val lastExIdx = session.exerciseLogs.lastIndex
        if (lastExIdx < 0) return true
        val lastSetIdx = session.exerciseLogs[lastExIdx].sets.lastIndex
        return exIdx >= lastExIdx && setIdx >= lastSetIdx
    }

    fun requestExitConfirmation() {
        _uiState.update { it.copy(showExitDialog = true) }
    }

    fun dismissExitConfirmation() {
        _uiState.update { it.copy(showExitDialog = false) }
    }

    fun requestSkipExerciseConfirmation() {
        if (_uiState.value.isFinishing || _uiState.value.currentExercise == null) return
        _uiState.update { it.copy(showSkipExerciseDialog = true) }
    }

    fun dismissSkipExerciseConfirmation() {
        _uiState.update { it.copy(showSkipExerciseDialog = false) }
    }

    fun confirmSkipExercise() {
        val state = _uiState.value
        val session = state.session ?: return
        if (state.isFinishing) return

        stopwatchJob?.cancel()
        restTimerController.skipTimer()

        viewModelScope.launch {
            if (state.isAwaitingRepsInput) {
                savePendingRepsIfAny()
            }
            if (state.isAwaitingDistanceInput) {
                savePendingDistanceIfAny()
            }

            val updatedSession = _uiState.value.session ?: session
            val nextExIdx = state.currentExerciseIndex + 1
            val nextEx = updatedSession.exerciseLogs.getOrNull(nextExIdx)
            val nextSet = nextEx?.sets?.firstOrNull()

            _uiState.update {
                it.copy(
                    showSkipExerciseDialog = false,
                    isAwaitingRepsInput = false,
                    pendingRepsSetId = null,
                    pendingFinishAfterReps = false,
                    isAwaitingDistanceInput = false,
                    pendingDistanceSetId = null,
                    pendingFinishAfterDistance = false,
                    isResting = false,
                    isStopwatchRunning = false,
                    stopwatchElapsedSeconds = 0,
                    targetDurationReached = false,
                )
            }

            if (nextEx == null || nextSet == null) {
                completeWorkout()
            } else {
                val nextWeight = nextSet.weightKg ?: nextEx.suggestedWeightKg ?: 0.0
                val nextReps = nextSet.reps ?: nextEx.suggestedReps ?: DEFAULT_REPS
                val nextDistance = nextSet.distanceKm ?: nextEx.suggestedDistanceKm ?: 0f
                _uiState.update {
                    it.copy(
                        currentExerciseIndex = nextExIdx,
                        currentSetIndex = 0,
                        weightText = formatWeightKg(nextWeight),
                        repsText = nextReps.toString(),
                        distanceText = formatDistanceKm(nextDistance),
                    )
                }
            }
        }
    }

    fun finishEarlyAndSave() {
        _uiState.update { it.copy(showExitDialog = false) }
        viewModelScope.launch {
            if (_uiState.value.isAwaitingRepsInput) {
                savePendingRepsIfAny()
            }
            if (_uiState.value.isAwaitingDistanceInput) {
                savePendingDistanceIfAny()
            }
            completeWorkout()
        }
    }

    fun cancelWorkoutAndExit() {
        stopwatchJob?.cancel()
        restTimerController.skipTimer()
        _uiState.update { it.copy(showExitDialog = false, isFinishing = true) }
        viewModelScope.launch {
            try {
                finishWorkoutSessionUseCase.cancel(sessionId)
                _events.emit(ActiveWorkoutEvent.NavigateBack)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isFinishing = false,
                        errorMessage = e.message ?: "Не удалось отменить тренировку.",
                    )
                }
            }
        }
    }

    private suspend fun completeWorkout() {
        if (_uiState.value.isFinishing) return
        stopwatchJob?.cancel()
        restTimerController.skipTimer()
        _uiState.update { it.copy(isFinishing = true, isResting = false) }
        try {
            finishWorkoutSessionUseCase.complete(sessionId)
            _events.emit(ActiveWorkoutEvent.NavigateToSummary(sessionId))
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isFinishing = false,
                    errorMessage = e.message ?: "Не удалось завершить тренировку.",
                )
            }
        }
    }

    private fun parseWeight(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0.0 }

    private fun parseReps(raw: String): Int? =
        raw.trim().toIntOrNull()?.takeIf { it > 0 }

    private fun parseDistance(raw: String): Float? =
        raw.trim().replace(',', '.').toFloatOrNull()?.takeIf { it >= 0f }

    override fun onCleared() {
        stopwatchJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val WEIGHT_STEP_KG = 2.5
        private const val DISTANCE_STEP_KM = 0.5f
        private const val DEFAULT_REPS = 10
        private const val STOPWATCH_TICK_MS = 150L
        private val WEIGHT_INPUT_REGEX = Regex("^\\d{0,4}(\\.\\d{0,2})?$")
        private val REPS_INPUT_REGEX = Regex("^\\d{0,3}$")
        private val DISTANCE_INPUT_REGEX = Regex("^\\d{0,3}(\\.\\d{0,2})?$")
    }
}
