package com.sporttracker.app.feature.programs.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sporttracker.app.core.ui.components.StepValueControl
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditorSheet(
    initialExercise: PlanExercise?,
    knownExerciseNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        targetSets: Int,
        exerciseType: ProgramExerciseType,
        targetDurationSeconds: Int?,
        restSeconds: Int,
        description: String?,
    ) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var name by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.name.orEmpty())
    }
    var description by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.description.orEmpty())
    }
    var targetSets by rememberSaveable(initialExercise?.id) {
        mutableIntStateOf(initialExercise?.targetSets ?: 3)
    }
    var exerciseType by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.exerciseType ?: ProgramExerciseType.WEIGHT_REPS)
    }
    var hasTargetDuration by rememberSaveable(initialExercise?.id) {
        mutableStateOf(initialExercise?.targetDurationSeconds != null)
    }
    var targetDurationSeconds by rememberSaveable(initialExercise?.id) {
        mutableIntStateOf(initialExercise?.targetDurationSeconds ?: 30)
    }
    var restSeconds by rememberSaveable(initialExercise?.id) {
        mutableIntStateOf(initialExercise?.restSeconds ?: 90)
    }

    val matchingSuggestions = remember(name, knownExerciseNames) {
        val query = name.trim().lowercase()
        knownExerciseNames
            .filter { candidate ->
                candidate.lowercase() != query &&
                    (query.isEmpty() || candidate.lowercase().contains(query))
            }
            .take(5)
    }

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
                text = if (initialExercise == null) "Новое упражнение" else "Редактировать упражнение",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название упражнения *") },
                placeholder = { Text("Например: Жим лёжа или Планка") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Описание / заметка") },
                placeholder = { Text("Техника выполнения, настройка тренажёра, акценты") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            if (matchingSuggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    matchingSuggestions.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { name = suggestion },
                            label = { Text(suggestion) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Количество подходов",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    (1..5).forEachIndexed { index, count ->
                        SegmentedButton(
                            selected = targetSets == count,
                            onClick = { targetSets = count },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 5),
                        ) {
                            Text(count.toString())
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Тип упражнения",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val types = remember {
                    listOf(
                        ProgramExerciseType.WEIGHT_REPS to "Вес / повторы",
                        ProgramExerciseType.TIMER to "Таймер",
                        ProgramExerciseType.DISTANCE to "Дистанция",
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    types.forEach { (type, label) ->
                        FilterChip(
                            selected = exerciseType == type,
                            onClick = { exerciseType = type },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (exerciseType == ProgramExerciseType.TIMER) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Режим таймера",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilterChip(
                            selected = !hasTargetDuration,
                            onClick = { hasTargetDuration = false },
                            label = { Text("Секундомер") },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = hasTargetDuration,
                            onClick = { hasTargetDuration = true },
                            label = { Text("Целевое время") },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (hasTargetDuration) {
                        StepValueControl(
                            valueText = formatSecondsTimer(targetDurationSeconds),
                            onDecrement = {
                                targetDurationSeconds = (targetDurationSeconds - 5).coerceAtLeast(5)
                            },
                            onIncrement = {
                                targetDurationSeconds = (targetDurationSeconds + 5).coerceAtMost(600)
                            },
                            decrementEnabled = targetDurationSeconds > 5,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 45, 60, 90).forEach { preset ->
                                FilterChip(
                                    selected = targetDurationSeconds == preset,
                                    onClick = { targetDurationSeconds = preset },
                                    label = { Text(formatSecondsTimer(preset)) },
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Отдых между подходами",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StepValueControl(
                    valueText = if (restSeconds == 0) "Без отдыха" else formatSecondsTimer(restSeconds),
                    onDecrement = { restSeconds = (restSeconds - 15).coerceAtLeast(0) },
                    onIncrement = { restSeconds = (restSeconds + 15).coerceAtMost(600) },
                    decrementEnabled = restSeconds > 0,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120, 180).forEach { preset ->
                        FilterChip(
                            selected = restSeconds == preset,
                            onClick = { restSeconds = preset },
                            label = { Text(formatSecondsTimer(preset)) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        targetSets,
                        exerciseType,
                        if (exerciseType == ProgramExerciseType.TIMER && hasTargetDuration) {
                            targetDurationSeconds
                        } else {
                            null
                        },
                        restSeconds,
                        description.trim().takeIf { it.isNotEmpty() },
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = if (initialExercise == null) "Добавить упражнение" else "Сохранить изменения",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
