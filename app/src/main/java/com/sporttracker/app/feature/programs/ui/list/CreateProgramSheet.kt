package com.sporttracker.app.feature.programs.ui.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sporttracker.app.core.ui.components.StepValueControl
import com.sporttracker.app.core.ui.components.formatDurationLabel
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProgramSheet(
    hasActiveProgram: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        scheduleType: ProgramScheduleType,
        weeklyPreset: ProgramWeeklyPreset?,
        durationValue: Int,
        durationUnit: ProgramDurationUnit,
        makeActive: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var name by rememberSaveable { mutableStateOf("") }
    var scheduleType by rememberSaveable { mutableStateOf(ProgramScheduleType.SINGLE) }
    var weeklyPreset by rememberSaveable { mutableStateOf(ProgramWeeklyPreset.MON_WED_FRI) }
    var durationUnit by rememberSaveable { mutableStateOf(ProgramDurationUnit.WEEKS) }
    var durationValue by rememberSaveable { mutableIntStateOf(8) }
    var makeActive by rememberSaveable { mutableStateOf(!hasActiveProgram) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Новая программа",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название программы") },
                placeholder = { Text("Например: База 3 раза в неделю") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Структура расписания",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleOptionCard(
                    title = "Единый план",
                    subtitle = "1 универсальный план на все тренировочные дни",
                    selected = scheduleType == ProgramScheduleType.SINGLE,
                    onClick = { scheduleType = ProgramScheduleType.SINGLE },
                )
                ScheduleOptionCard(
                    title = "Чередование (A / B)",
                    subtitle = "2 плана поочередно: План A → План B → План A",
                    selected = scheduleType == ProgramScheduleType.ALTERNATING_AB,
                    onClick = { scheduleType = ProgramScheduleType.ALTERNATING_AB },
                )
                ScheduleOptionCard(
                    title = "По дням недели",
                    subtitle = "3 плана, привязанные к дням (Пн/Ср/Пт или Вт/Чт/Сб)",
                    selected = scheduleType == ProgramScheduleType.WEEKLY_THREE,
                    onClick = { scheduleType = ProgramScheduleType.WEEKLY_THREE },
                )
            }

            if (scheduleType == ProgramScheduleType.WEEKLY_THREE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = weeklyPreset == ProgramWeeklyPreset.MON_WED_FRI,
                        onClick = { weeklyPreset = ProgramWeeklyPreset.MON_WED_FRI },
                        label = { Text("Пн / Ср / Пт") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = weeklyPreset == ProgramWeeklyPreset.TUE_THU_SAT,
                        onClick = { weeklyPreset = ProgramWeeklyPreset.TUE_THU_SAT },
                        label = { Text("Вт / Чт / Сб") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                text = "Длительность программы",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            val units = remember {
                listOf(
                    ProgramDurationUnit.WEEKS,
                    ProgramDurationUnit.DAYS,
                    ProgramDurationUnit.UNSPECIFIED,
                )
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                units.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = durationUnit == unit,
                        onClick = {
                            if (durationUnit != unit) {
                                durationUnit = unit
                                durationValue = when (unit) {
                                    ProgramDurationUnit.WEEKS -> 8
                                    ProgramDurationUnit.DAYS -> 30
                                    ProgramDurationUnit.UNSPECIFIED -> 0
                                }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = units.size),
                    ) {
                        Text(
                            text = when (unit) {
                                ProgramDurationUnit.WEEKS -> "Недели"
                                ProgramDurationUnit.DAYS -> "Дни"
                                ProgramDurationUnit.UNSPECIFIED -> "Не указано"
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (durationUnit != ProgramDurationUnit.UNSPECIFIED) {
                val step = if (durationUnit == ProgramDurationUnit.WEEKS) 1 else 5
                StepValueControl(
                    valueText = formatDurationLabel(durationValue, durationUnit),
                    onDecrement = { durationValue = (durationValue - step).coerceAtLeast(1) },
                    onIncrement = { durationValue = (durationValue + step).coerceAtMost(365) },
                    decrementEnabled = durationValue > 1,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Сделать активной сразу",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Будет запускаться по центральной кнопке",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = makeActive,
                    onCheckedChange = { makeActive = it },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onCreate(
                        name.trim(),
                        scheduleType,
                        if (scheduleType == ProgramScheduleType.WEEKLY_THREE) weeklyPreset else null,
                        durationValue,
                        durationUnit,
                        makeActive,
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = "Создать программу",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun ScheduleOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
