package com.sporttracker.app.feature.stats.ui

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val russianLocale = Locale.forLanguageTag("ru-RU")
private val dateDisplayFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", russianLocale)
private val shortDateFormatter = DateTimeFormatter.ofPattern("d.MM", russianLocale)
private val timeDisplayFormatter = DateTimeFormatter.ofPattern("HH:mm", russianLocale)
private val monthYearFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", russianLocale)

internal fun parseWorkoutLocalDate(
    workoutDate: String,
    startedAtMillis: Long,
    finishedAtMillis: Long? = null,
): LocalDate = runCatching { LocalDate.parse(workoutDate) }.getOrNull()
    ?: Instant.ofEpochMilli(finishedAtMillis ?: startedAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()

internal fun formatStatsDateTime(
    workoutDate: String,
    startedAtMillis: Long,
    finishedAtMillis: Long?,
): String {
    val localDate = parseWorkoutLocalDate(workoutDate, startedAtMillis, finishedAtMillis)
    val startTime = Instant.ofEpochMilli(startedAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(timeDisplayFormatter)
    return "${localDate.format(dateDisplayFormatter)} • $startTime"
}

internal fun formatShortChartDate(
    workoutDate: String,
    startedAtMillis: Long,
): String = parseWorkoutLocalDate(workoutDate, startedAtMillis).format(shortDateFormatter)

internal fun formatMonthYearLabel(month: YearMonth): String {
    val raw = month.atDay(1).format(monthYearFormatter)
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(russianLocale) else it.toString() }
}
