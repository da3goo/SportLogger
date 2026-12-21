package com.sporttracker.app.feature.stats.ui.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sporttracker.app.core.ui.components.formatClockTimer
import com.sporttracker.app.core.ui.components.formatDistanceKm
import com.sporttracker.app.core.ui.components.formatDistanceResult
import com.sporttracker.app.core.ui.components.formatWeightKg
import com.sporttracker.app.core.ui.components.formatWeightRepsResult
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.ErrorRed
import com.sporttracker.app.core.ui.theme.TimerCyan
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseHistoryPoint
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseProgress
import com.sporttracker.app.feature.stats.domain.model.StatsExerciseType
import com.sporttracker.app.feature.stats.ui.formatShortChartDate
import com.sporttracker.app.feature.stats.ui.formatStatsDateTime
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class ChartDataPoint(
    val id: String,
    val axisLabel: String,
    val tooltipTitle: String,
    val value: Double,
)

internal fun LazyListScope.exerciseAnalyticsItems(
    exercise: StatsExerciseProgress,
    chartMode: ExerciseChartMode,
    period: ProgressPeriodFilter,
    metric: ProgressChartMetric,
    selectedPointId: String?,
    onSelectChartMode: (ExerciseChartMode) -> Unit,
    onSelectPeriod: (ProgressPeriodFilter) -> Unit,
    onSelectMetric: (ProgressChartMetric) -> Unit,
    onSelectChartPoint: (String?) -> Unit,
    onOpenWorkoutDetail: (Long) -> Unit,
) {
    val filteredPoints = filterPointsByPeriod(exercise.points, period)
    val weeklyPoints = aggregateWeeklyPoints(filteredPoints)
    val availableMetrics = availableMetricsForType(exercise.exerciseType)
    val activeMetric = if (metric in availableMetrics) metric else availableMetrics.first()

    item(key = "analytics_pr_${exercise.key}") {
        PersonalRecordsCard(exercise = exercise)
    }

    item(key = "analytics_controls_${exercise.key}") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExerciseChartMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = chartMode == mode,
                        onClick = { onSelectChartMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ExerciseChartMode.entries.size,
                        ),
                    ) {
                        Text(
                            text = mode.label,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProgressPeriodFilter.entries.forEach { periodOption ->
                    FilterChip(
                        selected = period == periodOption,
                        onClick = { onSelectPeriod(periodOption) },
                        label = { Text(periodOption.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AthleticGreen.copy(alpha = 0.2f),
                            selectedLabelColor = AthleticGreen,
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableMetrics.forEach { metricOption ->
                    FilterChip(
                        selected = activeMetric == metricOption,
                        onClick = { onSelectMetric(metricOption) },
                        label = { Text(metricOption.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TimerCyan.copy(alpha = 0.2f),
                            selectedLabelColor = TimerCyan,
                        ),
                    )
                }
            }
        }
    }

    item(key = "analytics_chart_${exercise.key}") {
        val chartPoints = remember(chartMode, filteredPoints, weeklyPoints, activeMetric, exercise.exerciseType) {
            when (chartMode) {
                ExerciseChartMode.BY_WEEK -> weeklyPoints.map { wk ->
                    ChartDataPoint(
                        id = wk.id,
                        axisLabel = formatWeekShortLabel(wk.weekStart),
                        tooltipTitle = formatWeekRangeLabel(wk.weekStart, wk.weekEnd),
                        value = weeklyMetricValue(wk, activeMetric, exercise.exerciseType),
                    )
                }
                ExerciseChartMode.BY_WORKOUT -> filteredPoints.map { pt ->
                    ChartDataPoint(
                        id = "session:${pt.sessionId}",
                        axisLabel = formatShortChartDate(pt.workoutDate, pt.startedAtMillis),
                        tooltipTitle = formatShortChartDate(pt.workoutDate, pt.startedAtMillis),
                        value = workoutMetricValue(pt, activeMetric, exercise.exerciseType),
                    )
                }
            }
        }
        ProgressChartCard(
            points = chartPoints,
            metric = activeMetric,
            exerciseType = exercise.exerciseType,
            selectedPointId = selectedPointId,
            onSelectPoint = onSelectChartPoint,
        )
    }

    when (chartMode) {
        ExerciseChartMode.BY_WEEK -> {
            item(key = "analytics_list_header_weeks_${exercise.key}") {
                Text(
                    text = "Недели (${weeklyPoints.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(
                items = weeklyPoints.reversed(),
                key = { it.id },
            ) { week ->
                WeeklyProgressPointCard(
                    week = week,
                    exerciseType = exercise.exerciseType,
                    isHighlighted = selectedPointId == week.id,
                    onClick = { onSelectChartPoint(if (selectedPointId == week.id) null else week.id) },
                )
            }
        }

        ExerciseChartMode.BY_WORKOUT -> {
            item(key = "analytics_list_header_workouts_${exercise.key}") {
                Text(
                    text = "Тренировки (${filteredPoints.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(
                items = filteredPoints.reversed(),
                key = { "session:${it.sessionId}" },
            ) { point ->
                val pointId = "session:${point.sessionId}"
                ExerciseHistoryPointCard(
                    point = point,
                    exerciseType = exercise.exerciseType,
                    isHighlighted = selectedPointId == pointId,
                    onClick = { onOpenWorkoutDetail(point.sessionId) },
                )
            }
        }
    }
}

@Composable
private fun PersonalRecordsCard(exercise: StatsExerciseProgress) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = EnergyAmber,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Личные рекорды (PR)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            when (exercise.exerciseType) {
                StatsExerciseType.WEIGHT_REPS -> {
                    val lastPoint = exercise.points.lastOrNull()
                    val best1Rm = exercise.points.maxOfOrNull { estimatePoint1RmKg(it) } ?: 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PrMetricColumn(
                            label = "Макс. вес",
                            value = "${formatWeightKg(exercise.maxWeightPrKg)} кг",
                            accent = AthleticGreen,
                        )
                        PrMetricColumn(
                            label = if (best1Rm > 0.0) "Лучший 1ПМ" else "Макс. объём",
                            value = if (best1Rm > 0.0) {
                                "${formatWeightKg(best1Rm)} кг"
                            } else {
                                "${formatWeightKg(exercise.maxVolumePrKg)} кг"
                            },
                            accent = TimerCyan,
                        )
                        PrMetricColumn(
                            label = "Последний",
                            value = if (lastPoint != null) {
                                if (lastPoint.maxWeightKg > 0.0) {
                                    "${formatWeightKg(lastPoint.maxWeightKg)} кг"
                                } else {
                                    "${lastPoint.totalReps} повт."
                                }
                            } else {
                                "—"
                            },
                            accent = MaterialTheme.colorScheme.onSurface,
                            deltaLabel = exercise.latestDelta?.label,
                            deltaPositive = exercise.latestDelta?.isPositive,
                        )
                    }
                }

                StatsExerciseType.DISTANCE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PrMetricColumn(
                            label = "Макс. дистанция",
                            value = "${formatDistanceKm(exercise.maxDistancePrKm)} км",
                            accent = AthleticGreen,
                            deltaLabel = exercise.latestDelta?.label,
                            deltaPositive = exercise.latestDelta?.isPositive,
                        )
                        PrMetricColumn(
                            label = "Всего пройдено",
                            value = "${formatDistanceKm(exercise.totalDistanceAllTimeKm)} км",
                            accent = TimerCyan,
                        )
                        PrMetricColumn(
                            label = "Лучшее время",
                            value = if (exercise.bestDurationPrSeconds > 0) {
                                formatClockTimer(exercise.bestDurationPrSeconds)
                            } else {
                                "—"
                            },
                            accent = EnergyAmber,
                        )
                    }
                }

                StatsExerciseType.TIMER -> {
                    val lastPoint = exercise.points.lastOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PrMetricColumn(
                            label = "Лучшее время",
                            value = formatClockTimer(exercise.bestDurationPrSeconds),
                            accent = TimerCyan,
                        )
                        PrMetricColumn(
                            label = "Последний",
                            value = lastPoint?.let { formatClockTimer(it.bestSetDurationSeconds) } ?: "—",
                            accent = MaterialTheme.colorScheme.onSurface,
                            deltaLabel = exercise.latestDelta?.label,
                            deltaPositive = exercise.latestDelta?.isPositive,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrMetricColumn(
    label: String,
    value: String,
    accent: Color,
    deltaLabel: String? = null,
    deltaPositive: Boolean? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        if (deltaLabel != null) {
            Text(
                text = deltaLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = when (deltaPositive) {
                    true -> AthleticGreen
                    false -> ErrorRed
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ProgressChartCard(
    points: List<ChartDataPoint>,
    metric: ProgressChartMetric,
    exerciseType: StatsExerciseType,
    selectedPointId: String?,
    onSelectPoint: (String?) -> Unit,
) {
    val lineColor = if (exerciseType == StatsExerciseType.TIMER || metric == ProgressChartMetric.DURATION) {
        TimerCyan
    } else {
        AthleticGreen
    }
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(points, metric, exerciseType) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        )
    }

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = metric.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = lineColor,
            )

            if (points.isEmpty()) {
                Text(
                    text = "Нет данных за выбранный период.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
                return@Column
            }

            val values = remember(points) { points.map { it.value } }

            val selectedPoint = points.firstOrNull { it.id == selectedPointId }
            if (selectedPoint != null) {
                val formattedVal = formatChartValue(selectedPoint.value, metric)
                Text(
                    text = "${selectedPoint.tooltipTitle}: $formattedVal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = lineColor,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .pointerInput(points) {
                        detectTapGestures { tapOffset ->
                            val leftPad = 48.dp.toPx()
                            val rightPad = 14.dp.toPx()
                            val topPad = 12.dp.toPx()
                            val bottomPad = 26.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                            val rawMin = values.minOrNull() ?: 0.0
                            val rawMax = values.maxOrNull() ?: 0.0
                            val minVal = if (rawMin == rawMax) (rawMin - 1.0).coerceAtLeast(0.0) else rawMin
                            val maxVal = if (rawMin == rawMax) rawMax + 1.0 else rawMax
                            val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

                            var nearestId: String? = null
                            var bestDist = Float.MAX_VALUE
                            points.forEachIndexed { idx, pt ->
                                val x = if (points.size == 1) {
                                    leftPad + chartW / 2f
                                } else {
                                    leftPad + chartW * (idx.toFloat() / (points.size - 1).toFloat())
                                }
                                val norm = ((values[idx] - minVal) / range).toFloat().coerceIn(0f, 1f)
                                val y = topPad + chartH * (1f - norm)
                                val dist = hypot(tapOffset.x - x, tapOffset.y - y)
                                if (dist < bestDist && dist <= 36.dp.toPx()) {
                                    bestDist = dist
                                    nearestId = pt.id
                                }
                            }
                            if (nearestId != null) {
                                onSelectPoint(nearestId)
                            }
                        }
                    },
            ) {
                val leftPad = 48.dp.toPx()
                val rightPad = 14.dp.toPx()
                val topPad = 12.dp.toPx()
                val bottomPad = 26.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val rawMin = values.minOrNull() ?: 0.0
                val rawMax = values.maxOrNull() ?: 0.0
                val minVal = if (rawMin == rawMax) (rawMin - 1.0).coerceAtLeast(0.0) else rawMin
                val maxVal = if (rawMin == rawMax) rawMax + 1.0 else rawMax
                val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

                val labelStyle = TextStyle(color = labelColor, fontSize = 10.sp)
                val gridLines = 4
                for (i in 0..gridLines) {
                    val frac = i.toFloat() / gridLines.toFloat()
                    val y = topPad + chartH * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    val tickVal = minVal + range * frac
                    val tickText = formatAxisValue(tickVal, metric)
                    val measured = textMeasurer.measure(tickText, style = labelStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                            y = y - measured.size.height / 2f,
                        ),
                    )
                }

                val coords = points.mapIndexed { idx, _ ->
                    val x = if (points.size == 1) {
                        leftPad + chartW / 2f
                    } else {
                        leftPad + chartW * (idx.toFloat() / (points.size - 1).toFloat())
                    }
                    val norm = ((values[idx] - minVal) / range).toFloat().coerceIn(0f, 1f)
                    val y = topPad + chartH * (1f - norm)
                    Offset(x, y)
                }

                val reveal = revealProgress.value
                val revealRight = leftPad + chartW * reveal + 8.dp.toPx()

                if (coords.size >= 2) {
                    clipRect(
                        left = leftPad - 4.dp.toPx(),
                        top = 0f,
                        right = revealRight,
                        bottom = size.height,
                    ) {
                        val areaPath = Path().apply {
                            moveTo(coords.first().x, topPad + chartH)
                            coords.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(coords.last().x, topPad + chartH)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                                startY = topPad,
                                endY = topPad + chartH,
                            ),
                        )

                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }

                coords.forEachIndexed { idx, center ->
                    val threshold = if (coords.size <= 1) 0f else idx.toFloat() / (coords.size - 1).toFloat()
                    if (reveal >= threshold) {
                        val dotProgress = ((reveal - threshold) / 0.2f).coerceIn(0f, 1f)
                        val isSelected = points[idx].id == selectedPointId
                        val targetRadius = if (isSelected) 6.dp.toPx() else 4.dp.toPx()
                        drawCircle(
                            color = if (isSelected) EnergyAmber else lineColor,
                            radius = targetRadius * dotProgress,
                            center = center,
                        )
                    }
                }

                val xIndices = when {
                    points.size <= 4 -> points.indices.toList()
                    else -> listOf(0, points.size / 2, points.lastIndex).distinct()
                }
                xIndices.forEach { idx ->
                    val measured = textMeasurer.measure(points[idx].axisLabel, style = labelStyle)
                    val xPos = (coords[idx].x - measured.size.width / 2f)
                        .coerceIn(leftPad, (size.width - measured.size.width).coerceAtLeast(leftPad))
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(x = xPos, y = topPad + chartH + 6.dp.toPx()),
                    )
                }
            }
        }
    }
}

private fun workoutMetricValue(
    point: StatsExerciseHistoryPoint,
    metric: ProgressChartMetric,
    exerciseType: StatsExerciseType,
): Double = when (metric) {
    ProgressChartMetric.MAX_WEIGHT -> point.maxWeightKg
    ProgressChartMetric.REPS -> point.totalReps.toDouble()
    ProgressChartMetric.VOLUME -> point.volumeKg
    ProgressChartMetric.ONE_RM -> estimatePoint1RmKg(point)
    ProgressChartMetric.DISTANCE -> point.totalDistanceKm.toDouble()
    ProgressChartMetric.DURATION -> if (exerciseType == StatsExerciseType.DISTANCE) {
        point.totalDurationSeconds.toDouble()
    } else {
        point.bestSetDurationSeconds.toDouble()
    }
}

private fun weeklyMetricValue(
    week: WeeklyProgressPoint,
    metric: ProgressChartMetric,
    exerciseType: StatsExerciseType,
): Double = when (metric) {
    ProgressChartMetric.MAX_WEIGHT -> week.maxWeightKg
    ProgressChartMetric.REPS -> week.totalReps.toDouble()
    ProgressChartMetric.VOLUME -> week.volumeKg
    ProgressChartMetric.ONE_RM -> week.estimated1RmKg
    ProgressChartMetric.DISTANCE -> week.totalDistanceKm.toDouble()
    ProgressChartMetric.DURATION -> if (exerciseType == StatsExerciseType.DISTANCE) {
        week.totalDurationSeconds.toDouble()
    } else {
        week.bestSetDurationSeconds.toDouble()
    }
}

private fun formatAxisValue(value: Double, metric: ProgressChartMetric): String = when (metric) {
    ProgressChartMetric.MAX_WEIGHT,
    ProgressChartMetric.VOLUME,
    ProgressChartMetric.ONE_RM,
    -> formatWeightKg(value)
    ProgressChartMetric.REPS -> value.roundToInt().toString()
    ProgressChartMetric.DISTANCE -> formatDistanceKm(value.toFloat())
    ProgressChartMetric.DURATION -> "${value.roundToInt()}с"
}

private fun formatChartValue(value: Double, metric: ProgressChartMetric): String = when (metric) {
    ProgressChartMetric.MAX_WEIGHT,
    ProgressChartMetric.VOLUME,
    ProgressChartMetric.ONE_RM,
    -> "${formatWeightKg(value)} кг"
    ProgressChartMetric.REPS -> "${value.roundToInt()} повт."
    ProgressChartMetric.DISTANCE -> "${formatDistanceKm(value.toFloat())} км"
    ProgressChartMetric.DURATION -> formatClockTimer(value.roundToInt())
}

@Composable
private fun WeeklyProgressPointCard(
    week: WeeklyProgressPoint,
    exerciseType: StatsExerciseType,
    isHighlighted: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                AthleticGreen.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        border = if (isHighlighted) BorderStroke(1.dp, AthleticGreen) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    text = "Неделя ${formatWeekRangeLabel(week.weekStart, week.weekEnd)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${week.workoutsCount} трен.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val summary = when (exerciseType) {
                StatsExerciseType.WEIGHT_REPS -> buildString {
                    if (week.maxWeightKg > 0.0) {
                        append("Макс: ${formatWeightKg(week.maxWeightKg)} кг")
                        append("  •  ")
                    }
                    append("${week.totalReps} повт.")
                    if (week.volumeKg > 0.0) {
                        append("  •  Объём: ${formatWeightKg(week.volumeKg)} кг")
                    }
                }
                StatsExerciseType.DISTANCE -> buildString {
                    append("${formatDistanceKm(week.totalDistanceKm)} км")
                    if (week.totalDurationSeconds > 0) {
                        append("  •  ${formatClockTimer(week.totalDurationSeconds)}")
                    }
                }
                StatsExerciseType.TIMER -> buildString {
                    append("Лучшее: ${formatClockTimer(week.bestSetDurationSeconds)}")
                    if (week.totalDurationSeconds > 0) {
                        append("  •  Всего: ${formatClockTimer(week.totalDurationSeconds)}")
                    }
                }
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = if (exerciseType == StatsExerciseType.TIMER) TimerCyan else AthleticGreen,
            )
        }
    }
}

@Composable
private fun ExerciseHistoryPointCard(
    point: StatsExerciseHistoryPoint,
    exerciseType: StatsExerciseType,
    isHighlighted: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                AthleticGreen.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        border = if (isHighlighted) BorderStroke(1.dp, AthleticGreen) else null,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatStatsDateTime(point.workoutDate, point.startedAtMillis, null),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${point.programName} • ${point.planName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Открыть тренировку",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val setsText = point.completedSets.joinToString("  •  ") { set ->
                when (exerciseType) {
                    StatsExerciseType.WEIGHT_REPS -> formatWeightRepsResult(set.weightKg, set.reps)
                    StatsExerciseType.TIMER -> set.durationSeconds?.let(::formatClockTimer) ?: "Выполнено"
                    StatsExerciseType.DISTANCE -> formatDistanceResult(set.distanceKm, set.durationSeconds)
                }
            }
            Text(
                text = setsText,
                style = MaterialTheme.typography.bodySmall,
                color = if (exerciseType == StatsExerciseType.TIMER) TimerCyan else AthleticGreen,
            )
        }
    }
}
