package com.sporttracker.app.feature.workout.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RestTimerController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val stateHolder: RestTimerStateHolder,
) {
    val state: StateFlow<RestTimerState> = stateHolder.state

    fun startTimer(
        durationSeconds: Int,
        exerciseName: String = "",
        setInfo: String = "",
        isInterExercise: Boolean = false,
    ) {
        if (durationSeconds <= 0) {
            skipTimer()
            return
        }
        val intent = Intent(context, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_START
            putExtra(RestTimerService.EXTRA_DURATION_SECONDS, durationSeconds)
            putExtra(RestTimerService.EXTRA_EXERCISE_NAME, exerciseName)
            putExtra(RestTimerService.EXTRA_SET_INFO, setInfo)
            putExtra(RestTimerService.EXTRA_IS_INTER_EXERCISE, isInterExercise)
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (_: SecurityException) {
            stateHolder.start(
                durationSeconds = durationSeconds,
                elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                exerciseName = exerciseName,
                setInfo = setInfo,
                isInterExercise = isInterExercise,
            )
        } catch (_: IllegalStateException) {
            stateHolder.start(
                durationSeconds = durationSeconds,
                elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                exerciseName = exerciseName,
                setInfo = setInfo,
                isInterExercise = isInterExercise,
            )
        }
    }

    fun addSeconds(extraSeconds: Int = DEFAULT_ADD_SECONDS) {
        if (!stateHolder.state.value.isRunning) return
        val intent = Intent(context, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_ADD_TIME
            putExtra(RestTimerService.EXTRA_EXTRA_SECONDS, extraSeconds)
        }
        try {
            context.startService(intent)
        } catch (_: IllegalStateException) {
            stateHolder.addSeconds(extraSeconds, SystemClock.elapsedRealtime())
        }
    }

    fun skipTimer() {
        val intent = Intent(context, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_SKIP
        }
        try {
            context.startService(intent)
        } catch (_: IllegalStateException) {
            stateHolder.skip()
        }
    }

    fun acknowledgeFinished() {
        stateHolder.acknowledgeFinished()
    }

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

    companion object {
        const val DEFAULT_ADD_SECONDS = 15
    }
}
