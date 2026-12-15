package com.sporttracker.app.core.ui.components

import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset
import java.util.Locale
import kotlin.math.round

fun formatClockTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "%02d:%02d".format(minutes, seconds)
}

fun formatSecondsTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return if (minutes > 0) {
        if (seconds == 0) "$minutes мин" else "$minutes мин $seconds сек"
    } else {
        "$seconds сек"
    }
}

fun formatDurationLabel(value: Int, unit: ProgramDurationUnit): String {
    if (unit == ProgramDurationUnit.UNSPECIFIED) {
        return "Бессрочно"
    }
    val mod100 = value % 100
    val mod10 = value % 10
    val unitLabel = when (unit) {
        ProgramDurationUnit.WEEKS -> when {
            mod100 in 11..14 -> "недель"
            mod10 == 1 -> "неделя"
            mod10 in 2..4 -> "недели"
            else -> "недель"
        }

        ProgramDurationUnit.DAYS -> when {
            mod100 in 11..14 -> "дней"
            mod10 == 1 -> "день"
            mod10 in 2..4 -> "дня"
            else -> "дней"
        }

        ProgramDurationUnit.UNSPECIFIED -> ""
    }
    return "$value $unitLabel"
}

fun formatSetsLabel(sets: Int): String = when (sets) {
    1 -> "1 подход"
    in 2..4 -> "$sets подхода"
    else -> "$sets подходов"
}

fun formatScheduleLabel(
    scheduleType: ProgramScheduleType,
    weeklyPreset: ProgramWeeklyPreset?,
): String = when (scheduleType) {
    ProgramScheduleType.SINGLE -> "Единый план"
    ProgramScheduleType.ALTERNATING_AB -> "Чередование A/B"
    ProgramScheduleType.WEEKLY_THREE -> when (weeklyPreset) {
        ProgramWeeklyPreset.MON_WED_FRI -> "Пн / Ср / Пт"
        ProgramWeeklyPreset.TUE_THU_SAT -> "Вт / Чт / Сб"
        null -> "По дням недели"
    }
}

fun formatWeightKg(weight: Double): String {
    val rounded = round(weight * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded).trimEnd('0').trimEnd('.')
    }
}

fun formatWeightRepsResult(
    weightKg: Double?,
    reps: Int?,
): String = when {
    weightKg != null && reps != null -> "${formatWeightKg(weightKg)} кг × $reps повт."
    weightKg != null -> "${formatWeightKg(weightKg)} кг"
    reps != null -> "$reps повт."
    else -> "Выполнено"
}

fun formatDistanceKm(distanceKm: Float): String {
    val rounded = round(distanceKm.toDouble() * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}

fun formatDistanceResult(
    distanceKm: Float?,
    durationSeconds: Int?,
): String = when {
    distanceKm != null && durationSeconds != null ->
        "${formatDistanceKm(distanceKm)} км • ${formatClockTimer(durationSeconds)}"
    distanceKm != null -> "${formatDistanceKm(distanceKm)} км"
    durationSeconds != null -> formatClockTimer(durationSeconds)
    else -> "Выполнено"
}
