package com.sporttracker.app.feature.workout.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class RestTimerState(
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val endElapsedRealtimeMs: Long = 0L,
    val exerciseName: String = "",
    val setInfo: String = "",
    val isInterExercise: Boolean = false,
)

@Singleton
class RestTimerStateHolder @Inject constructor() {

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    fun start(
        durationSeconds: Int,
        elapsedRealtimeMs: Long,
        exerciseName: String = "",
        setInfo: String = "",
        isInterExercise: Boolean = false,
    ) {
        if (durationSeconds <= 0) {
            skip()
            return
        }
        val endMs = elapsedRealtimeMs + durationSeconds * 1000L
        _state.value = RestTimerState(
            isRunning = true,
            isFinished = false,
            totalSeconds = durationSeconds,
            remainingSeconds = durationSeconds,
            endElapsedRealtimeMs = endMs,
            exerciseName = exerciseName,
            setInfo = setInfo,
            isInterExercise = isInterExercise,
        )
    }

    fun addSeconds(
        extraSeconds: Int,
        elapsedRealtimeMs: Long,
    ) {
        val current = _state.value
        if (!current.isRunning || extraSeconds <= 0) return

        val baseEnd = maxOf(current.endElapsedRealtimeMs, elapsedRealtimeMs)
        val newEndMs = baseEnd + extraSeconds * 1000L
        val remaining = computeRemainingSeconds(newEndMs, elapsedRealtimeMs)

        _state.value = current.copy(
            totalSeconds = current.totalSeconds + extraSeconds,
            remainingSeconds = remaining,
            endElapsedRealtimeMs = newEndMs,
        )
    }

    /**
     * Updates remaining time from [elapsedRealtimeMs].
     * Returns `true` if the timer transitioned from running to finished on this tick.
     */
    fun tick(elapsedRealtimeMs: Long): Boolean {
        val current = _state.value
        if (!current.isRunning) return false

        val remainingMs = (current.endElapsedRealtimeMs - elapsedRealtimeMs).coerceAtLeast(0L)
        if (remainingMs == 0L) {
            _state.value = current.copy(
                isRunning = false,
                isFinished = true,
                remainingSeconds = 0,
            )
            return true
        }

        val remainingSeconds = computeRemainingSeconds(current.endElapsedRealtimeMs, elapsedRealtimeMs)
        if (remainingSeconds != current.remainingSeconds) {
            _state.value = current.copy(remainingSeconds = remainingSeconds)
        }
        return false
    }

    fun skip() {
        _state.value = RestTimerState()
    }

    fun acknowledgeFinished() {
        val current = _state.value
        if (current.isFinished) {
            _state.value = RestTimerState()
        }
    }

    private fun computeRemainingSeconds(
        endElapsedRealtimeMs: Long,
        elapsedRealtimeMs: Long,
    ): Int {
        val remainingMs = (endElapsedRealtimeMs - elapsedRealtimeMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return ((remainingMs + 999L) / 1000L).toInt()
    }
}
