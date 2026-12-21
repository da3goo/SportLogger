package com.sporttracker.app.feature.settings.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.timerSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "timer_settings",
)

data class TimerPreferences(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val floatingTimerEnabled: Boolean = false,
    val interExerciseRestSeconds: Int = DEFAULT_INTER_EXERCISE_REST_SECONDS,
) {
    companion object {
        const val DEFAULT_INTER_EXERCISE_REST_SECONDS = 120
    }
}

@Singleton
class TimerPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val preferences: Flow<TimerPreferences> = context.timerSettingsDataStore.data.map { prefs ->
        TimerPreferences(
            soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[KEY_VIBRATION_ENABLED] ?: true,
            floatingTimerEnabled = prefs[KEY_FLOATING_TIMER_ENABLED] ?: false,
            interExerciseRestSeconds = (prefs[KEY_INTER_EXERCISE_REST_SECONDS]
                ?: TimerPreferences.DEFAULT_INTER_EXERCISE_REST_SECONDS)
                .coerceIn(0, 600),
        )
    }

    suspend fun getCurrent(): TimerPreferences = preferences.first()

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.timerSettingsDataStore.edit { prefs ->
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.timerSettingsDataStore.edit { prefs ->
            prefs[KEY_VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun setFloatingTimerEnabled(enabled: Boolean) {
        context.timerSettingsDataStore.edit { prefs ->
            prefs[KEY_FLOATING_TIMER_ENABLED] = enabled
        }
    }

    suspend fun setInterExerciseRestSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 600)
        context.timerSettingsDataStore.edit { prefs ->
            prefs[KEY_INTER_EXERCISE_REST_SECONDS] = clamped
        }
    }

    companion object {
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("rest_timer_sound_enabled")
        private val KEY_VIBRATION_ENABLED = booleanPreferencesKey("rest_timer_vibration_enabled")
        private val KEY_FLOATING_TIMER_ENABLED = booleanPreferencesKey("rest_timer_floating_enabled")
        private val KEY_INTER_EXERCISE_REST_SECONDS = intPreferencesKey("inter_exercise_rest_seconds")
    }
}
