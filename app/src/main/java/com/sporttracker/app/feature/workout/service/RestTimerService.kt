package com.sporttracker.app.feature.workout.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.sporttracker.app.MainActivity
import com.sporttracker.app.R
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.feature.settings.data.preferences.TimerPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RestTimerService : Service() {

    @Inject
    lateinit var stateHolder: RestTimerStateHolder

    @Inject
    lateinit var timerPreferencesRepository: TimerPreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private lateinit var notificationManager: NotificationManager
    private lateinit var overlayController: FloatingTimerOverlayController
    private var isAppInForeground: Boolean = true
    private var floatingTimerEnabled: Boolean = false

    private val processLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            isAppInForeground = true
            syncOverlay()
        }

        override fun onStop(owner: LifecycleOwner) {
            isAppInForeground = false
            syncOverlay()
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        overlayController = FloatingTimerOverlayController(this)
        isAppInForeground = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ProcessLifecycleOwner.get().lifecycle.addObserver(processLifecycleObserver)
        serviceScope.launch {
            timerPreferencesRepository.preferences.collect { prefs ->
                floatingTimerEnabled = prefs.floatingTimerEnabled
                syncOverlay()
            }
        }
        ensureNotificationChannels()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val durationSeconds = intent.getIntExtra(EXTRA_DURATION_SECONDS, 0)
                val exerciseName = intent.getStringExtra(EXTRA_EXERCISE_NAME).orEmpty()
                val setInfo = intent.getStringExtra(EXTRA_SET_INFO).orEmpty()
                val isInterExercise = intent.getBooleanExtra(EXTRA_IS_INTER_EXERCISE, false)

                if (durationSeconds <= 0) {
                    handleSkip()
                    return START_NOT_STICKY
                }

                stateHolder.start(
                    durationSeconds = durationSeconds,
                    elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                    exerciseName = exerciseName,
                    setInfo = setInfo,
                    isInterExercise = isInterExercise,
                )
                startForegroundWithNotification()
                syncOverlay()
                startTicker()
            }

            ACTION_ADD_TIME -> {
                val extraSeconds = intent.getIntExtra(
                    EXTRA_EXTRA_SECONDS,
                    RestTimerController.DEFAULT_ADD_SECONDS,
                )
                stateHolder.addSeconds(extraSeconds, SystemClock.elapsedRealtime())
                if (stateHolder.state.value.isRunning) {
                    updateOngoingNotification()
                    syncOverlay()
                }
            }

            ACTION_SKIP -> {
                handleSkip()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithNotification() {
        val notification = buildOngoingNotification(stateHolder.state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(ONGOING_NOTIFICATION_ID, notification)
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            var lastNotifiedSeconds = stateHolder.state.value.remainingSeconds
            while (isActive && stateHolder.state.value.isRunning) {
                delay(TICK_INTERVAL_MS)
                val justFinished = stateHolder.tick(SystemClock.elapsedRealtime())
                val current = stateHolder.state.value
                if (justFinished) {
                    onTimerFinished(current)
                    break
                }
                if (current.remainingSeconds != lastNotifiedSeconds) {
                    lastNotifiedSeconds = current.remainingSeconds
                    updateOngoingNotification()
                    syncOverlay()
                }
            }
        }
    }

    private fun handleSkip() {
        tickerJob?.cancel()
        stateHolder.skip()
        overlayController.hide()
        stopForegroundAndSelf()
    }

    private fun onTimerFinished(finishedState: RestTimerState) {
        tickerJob?.cancel()
        overlayController.hide()
        serviceScope.launch {
            val prefs = runCatching { timerPreferencesRepository.getCurrent() }.getOrNull()
            playCompletionCue(
                playSound = prefs?.soundEnabled ?: true,
                vibrate = prefs?.vibrationEnabled ?: true,
            )
            showFinishedNotification(finishedState)
            stopForegroundAndSelf()
        }
    }

    private fun syncOverlay() {
        if (::overlayController.isInitialized) {
            overlayController.sync(
                state = stateHolder.state.value,
                isAppInForeground = isAppInForeground,
                floatingEnabled = floatingTimerEnabled,
            )
        }
    }

    private fun stopForegroundAndSelf() {
        overlayController.hide()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateOngoingNotification() {
        if (!hasNotificationPermission()) return
        val notification = buildOngoingNotification(stateHolder.state.value)
        notificationManager.notify(ONGOING_NOTIFICATION_ID, notification)
    }

    private fun showFinishedNotification(state: RestTimerState) {
        if (!hasNotificationPermission()) return
        val contentText = buildString {
            append(
                if (state.isInterExercise) {
                    getString(R.string.rest_timer_finished_next_exercise_text)
                } else {
                    getString(R.string.rest_timer_finished_text)
                },
            )
            if (state.exerciseName.isNotBlank()) {
                append(" • ")
                append(state.exerciseName)
            }
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_TIMER_ALERT)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(getString(R.string.rest_timer_finished_title))
            .setContentText(contentText)
            .setContentIntent(createContentIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        notificationManager.notify(FINISHED_NOTIFICATION_ID, notification)
    }

    private fun buildOngoingNotification(state: RestTimerState): Notification {
        val timeText = formatClockTimer(state.remainingSeconds)
        val title = if (state.isInterExercise) {
            getString(R.string.rest_timer_inter_exercise_ongoing_title, timeText)
        } else {
            getString(R.string.rest_timer_ongoing_title, timeText)
        }
        val subtitle = if (state.isInterExercise && state.exerciseName.isNotBlank()) {
            getString(R.string.rest_timer_next_exercise_subtitle, state.exerciseName)
        } else {
            listOf(state.exerciseName, state.setInfo)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { getString(R.string.rest_timer_ongoing_fallback_text) }
        }

        val addTimeIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_ADD_TIME,
            Intent(this, RestTimerService::class.java).apply {
                action = ACTION_ADD_TIME
                putExtra(EXTRA_EXTRA_SECONDS, RestTimerController.DEFAULT_ADD_SECONDS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val skipIntent = PendingIntent.getService(
            this,
            REQUEST_CODE_SKIP,
            Intent(this, RestTimerService::class.java).apply {
                action = ACTION_SKIP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_TIMER_PROGRESS)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(createContentIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(0, getString(R.string.rest_timer_action_add_15s), addTimeIntent)
            .addAction(0, getString(R.string.rest_timer_action_skip), skipIntent)
            .build()
    }

    private fun createContentIntent(): PendingIntent {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_CONTENT,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureNotificationChannels() {
        val progressChannel = NotificationChannel(
            CHANNEL_TIMER_PROGRESS,
            getString(R.string.rest_timer_channel_progress_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.rest_timer_channel_progress_desc)
            setSound(null, null)
            enableVibration(false)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_TIMER_ALERT,
            getString(R.string.rest_timer_channel_alert_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.rest_timer_channel_alert_desc)
            enableVibration(true)
        }

        notificationManager.createNotificationChannel(progressChannel)
        notificationManager.createNotificationChannel(alertChannel)
    }

    private fun playCompletionCue(
        playSound: Boolean,
        vibrate: Boolean,
    ) {
        if (playSound) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                uri?.let { RingtoneManager.getRingtone(applicationContext, it)?.play() }
            } catch (_: Exception) {
                // Ignore audio playback errors on restricted/headless environments.
            }
        }

        if (vibrate) {
            try {
                val pattern = longArrayOf(0L, 280L, 140L, 280L)
                val effect = VibrationEffect.createWaveform(pattern, -1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vibratorManager =
                        getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vibratorManager?.defaultVibrator?.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    vibrator?.vibrate(effect)
                }
            } catch (_: Exception) {
                // Ignore vibration errors on devices/emulators without vibrator.
            }
        }
    }

    private fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

    override fun onDestroy() {
        tickerJob?.cancel()
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processLifecycleObserver)
        if (::overlayController.isInitialized) {
            overlayController.hide()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.sporttracker.app.action.REST_TIMER_START"
        const val ACTION_ADD_TIME = "com.sporttracker.app.action.REST_TIMER_ADD_TIME"
        const val ACTION_SKIP = "com.sporttracker.app.action.REST_TIMER_SKIP"

        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_EXTRA_SECONDS = "extra_extra_seconds"
        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"
        const val EXTRA_SET_INFO = "extra_set_info"
        const val EXTRA_IS_INTER_EXERCISE = "extra_is_inter_exercise"

        private const val CHANNEL_TIMER_PROGRESS = "rest_timer_progress"
        private const val CHANNEL_TIMER_ALERT = "rest_timer_alert"

        private const val ONGOING_NOTIFICATION_ID = 3001
        private const val FINISHED_NOTIFICATION_ID = 3002

        private const val REQUEST_CODE_CONTENT = 3100
        private const val REQUEST_CODE_ADD_TIME = 3101
        private const val REQUEST_CODE_SKIP = 3102

        private const val TICK_INTERVAL_MS = 250L
    }
}
