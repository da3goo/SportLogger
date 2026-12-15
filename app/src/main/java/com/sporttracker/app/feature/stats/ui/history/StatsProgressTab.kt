package com.sporttracker.app.feature.stats.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
import com.sporttracker.app.feature.stats.ui.parseWorkoutLocalDate
import java.time.LocalDate
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatsProgressTab(
    uiState: StatsHistoryUiState,
    onSelectExercise: (String) -> Unit,
    onSelectPeriod: (ProgressPeriodFilter) -> Unit,
    onSelectMetric: (ProgressChartMetric) -> Unit,
    onSelectChartPoint: (Long?) -> Unit,
    onOpenDetail: (Long) -> Unit,
) {
    val selectedExercise = uiState.selectedExercise
    var showExercisePicker by remember { mutableStateOf(false) }

    if (selectedExercise == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = AthleticGreen,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = "Пока нет данных для графиков",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Выполните хотя бы одну тренировку, чтобы отслеживать рекорды и графики прогресса по упражнениям.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    val today = LocalDate.now()
    val periodStart = when (uiState.progressPeriod) {
        ProgressPeriodFilter.WEEK -> today.minusDays(6)
        ProgressPeriodFilter.MONTH -> today.minusMonths(1)
        ProgressPeriodFilter.THREE_MONTHS -> today.minusMonths(3)
        ProgressPeriodFilter.ALL -> null
    }

    val filteredPoints = remember(selectedExercise, periodStart) {
        if (periodStart == null) {
            selectedExercise.points
        } else {
            selectedExercise.points.filter { pt ->
                !parseWorkoutLocalDate(pt.workoutDate, pt.startedAtMillis).isBefore(periodStart)
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerSheet(
            exercises = uiState.exercisesProgress,
            selectedKey = selectedExercise.key,
            onDismiss = { showExercisePicker = false },
            onSelect = { key ->
                showExercisePicker = false
                onSelectExercise(key)
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                onClick = { showExercisePicker = true },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Упражнение",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = selectedExercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Выбрать упражнение",
                        tint = AthleticGreen,
                    )
                }
            }
        }

        item {
            PersonalRecordsCard(exercise = selectedExercise)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProgressPeriodFilter.entries.forEach { period ->
                        FilterChip(
                            selected = uiState.progressPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AthleticGreen.copy(alpha = 0.2f),
                                selectedLabelColor = AthleticGreen,
                            ),
                        )
                    }
                }

                val availableMetrics = when (selectedExercise.exerciseType) {
                    StatsExerciseType.WEIGHT_REPS -> listOf(
                        ProgressChartMetric.MAX_WEIGHT,
                        ProgressChartMetric.VOLUME,
                    )
                    StatsExerciseType.DISTANCE -> listOf(
                        ProgressChartMetric.DISTANCE,
                        ProgressChartMetric.DURATION,
                    )
                    StatsExerciseType.TIMER -> listOf(ProgressChartMetric.DURATION)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableMetrics.forEach { metric ->
                        FilterChip(
                            selected = uiState.progressMetric == metric,
                            onClick = { onSelectMetric(metric) },
                            label = { Text(metric.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TimerCyan.copy(alpha = 0.2f),
                                selectedLabelColor = TimerCyan,
                            ),
                        )
                    }
                }
            }
        }

        item {
            ProgressChartCard(
                points = filteredPoints,
                metric = uiState.progressMetric,
                exerciseType = selectedExercise.exerciseType,
                selectedSessionId = uiState.selectedChartPointSessionId,
                onSelectPoint = onSelectChartPoint,
            )
        }

        item {
            Text(
                text = "Записи (${filteredPoints.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(
            items = filteredPoints.reversed(),
            key = { it.sessionId },
        ) { point ->
            val isHighlighted = uiState.selectedChartPointSessionId == point.sessionId
            ExerciseHistoryPointCard(
                point = point,
                exerciseType = selectedExercise.exerciseType,
                isHighlighted = isHighlighted,
                onClick = { onOpenDetail(point.sessionId) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerSheet(
    exercises: List<StatsExerciseProgress>,
    selectedKey: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(exercises, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) exercises else exercises.filter { it.name.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Выберите упражнение",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск упражнения...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.key }) { item ->
                    val isSelected = item.key == selectedKey
                    Surface(
                        onClick = { onSelect(item.key) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            AthleticGreen.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = if (isSelected) BorderStroke(1.dp, AthleticGreen) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) AthleticGreen else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${item.points.size} тр.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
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
                            label = "Макс. объём",
                            value = "${formatWeightKg(exercise.maxVolumePrKg)} кг",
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
    points: List<StatsExerciseHistoryPoint>,
    metric: ProgressChartMetric,
    exerciseType: StatsExerciseType,
    selectedSessionId: Long?,
    onSelectPoint: (Long?) -> Unit,
) {
    val lineColor = if (exerciseType == StatsExerciseType.TIMER || metric == ProgressChartMetric.DURATION) {
        TimerCyan
    } else {
        AthleticGreen
    }
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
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

            val values = remember(points, metric, exerciseType) {
                points.map { pt -> metricValue(pt, metric, exerciseType) }
            }

            val selectedPoint = points.firstOrNull { it.sessionId == selectedSessionId }
            if (selectedPoint != null) {
                val formattedVal = formatChartValue(metricValue(selectedPoint, metric, exerciseType), metric)
                Text(
                    text = "${formatShortChartDate(selectedPoint.workoutDate, selectedPoint.startedAtMillis)}: $formattedVal",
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

                            val minVal = values.minOrNull() ?: 0.0
                            val maxVal = values.maxOrNull() ?: 0.0
                            val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

                            var nearestSessionId: Long? = null
                            var bestDist = Float.MAX_VALUE
                            points.forEachIndexed { idx, pt ->
                                val x = if (points.size == 1) {
                                    leftPad + chartW / 2f
                                } else {
                                    leftPad + chartW * (idx.toFloat() / (points.size - 1).toFloat())
                                }
                                val norm = if (maxVal == minVal) 0.5f else ((values[idx] - minVal) / range).toFloat()
                                val y = topPad + chartH * (1f - norm)
                                val dist = hypot(tapOffset.x - x, tapOffset.y - y)
                                if (dist < bestDist && dist <= 36.dp.toPx()) {
                                    bestDist = dist
                                    nearestSessionId = pt.sessionId
                                }
                            }
                            if (nearestSessionId != null) {
                                onSelectPoint(nearestSessionId)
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

                if (coords.size >= 2) {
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

                coords.forEachIndexed { idx, center ->
                    val isSelected = points[idx].sessionId == selectedSessionId
                    drawCircle(
                        color = if (isSelected) EnergyAmber else lineColor,
                        radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                        center = center,
                    )
                }

                val xIndices = when {
                    points.size <= 4 -> points.indices.toList()
                    else -> listOf(0, points.size / 2, points.lastIndex).distinct()
                }
                xIndices.forEach { idx ->
                    val dateText = formatShortChartDate(points[idx].workoutDate, points[idx].startedAtMillis)
                    val measured = textMeasurer.measure(dateText, style = labelStyle)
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

private fun metricValue(
    point: StatsExerciseHistoryPoint,
    metric: ProgressChartMetric,
    exerciseType: StatsExerciseType,
): Double = when (metric) {
    ProgressChartMetric.MAX_WEIGHT -> point.maxWeightKg
    ProgressChartMetric.VOLUME -> point.volumeKg
    ProgressChartMetric.DISTANCE -> point.totalDistanceKm.toDouble()
    ProgressChartMetric.DURATION -> if (exerciseType == StatsExerciseType.DISTANCE) {
        point.totalDurationSeconds.toDouble()
    } else {
        point.bestSetDurationSeconds.toDouble()
    }
}

private fun formatAxisValue(value: Double, metric: ProgressChartMetric): String = when (metric) {
    ProgressChartMetric.MAX_WEIGHT, ProgressChartMetric.VOLUME -> formatWeightKg(value)
    ProgressChartMetric.DISTANCE -> formatDistanceKm(value.toFloat())
    ProgressChartMetric.DURATION -> "${value.roundToInt()}с"
}

private fun formatChartValue(value: Double, metric: ProgressChartMetric): String = when (metric) {
    ProgressChartMetric.MAX_WEIGHT, ProgressChartMetric.VOLUME -> "${formatWeightKg(value)} кг"
    ProgressChartMetric.DISTANCE -> "${formatDistanceKm(value.toFloat())} км"
    ProgressChartMetric.DURATION -> formatClockTimer(value.roundToInt())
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
