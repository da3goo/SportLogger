package com.sporttracker.app.feature.programs.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.StepValueControl
import com.sporttracker.app.core.ui.components.formatDurationLabel
import com.sporttracker.app.core.ui.components.formatScheduleLabel
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.core.ui.components.formatSetsLabel
import com.sporttracker.app.feature.programs.domain.model.PlanExercise
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.model.WorkoutPlan
import com.sporttracker.app.feature.programs.ui.components.ProgramDurationProgressBar

@Composable
fun ProgramDetailRoute(
    onNavigateBack: () -> Unit,
    onOpenExerciseDetail: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ProgramDetailEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }

                ProgramDetailEffect.NavigateBack -> {
                    onNavigateBack()
                }
            }
        }
    }

    ProgramDetailScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onOpenExerciseDetail = onOpenExerciseDetail,
        onSelectPlan = viewModel::selectPlan,
        onOpenAddExercise = viewModel::openAddExercise,
        onOpenEditExercise = viewModel::openEditExercise,
        onCloseExerciseSheet = viewModel::closeExerciseSheet,
        onSaveExercise = viewModel::saveExercise,
        onDeleteExercise = viewModel::deleteExercise,
        onMoveExercise = viewModel::moveExercise,
        onSetActiveProgram = viewModel::setActiveProgram,
        onArchiveProgram = viewModel::archiveProgram,
        onUnarchiveProgram = viewModel::unarchiveProgram,
        onUpdateProgramDetails = viewModel::updateProgramDetails,
        onRenamePlan = viewModel::renamePlan,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramDetailScreen(
    uiState: ProgramDetailUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenExerciseDetail: (Long, Long) -> Unit,
    onSelectPlan: (Int) -> Unit,
    onOpenAddExercise: () -> Unit,
    onOpenEditExercise: (PlanExercise) -> Unit,
    onCloseExerciseSheet: () -> Unit,
    onSaveExercise: (Long, String, Int, ProgramExerciseType, Int?, Int, String?) -> Unit,
    onDeleteExercise: (Long, Long) -> Unit,
    onMoveExercise: (Long, Int, Int) -> Unit,
    onSetActiveProgram: () -> Unit,
    onArchiveProgram: () -> Unit,
    onUnarchiveProgram: () -> Unit,
    onUpdateProgramDetails: (String, Int, ProgramDurationUnit) -> Unit,
    onRenamePlan: (Long, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val program = uiState.program
    val selectedPlan = program?.plans?.getOrNull(uiState.selectedPlanIndex)

    var topMenuExpanded by remember { mutableStateOf(false) }
    var showEditProgramDialog by remember { mutableStateOf(false) }
    var planToRename by remember { mutableStateOf<WorkoutPlan?>(null) }
    var exerciseToDelete by remember { mutableStateOf<PlanExercise?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
                title = {
                    if (program != null) {
                        Column {
                            Text(
                                text = program.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                            )
                            Text(
                                text = "${formatScheduleLabel(program.scheduleType, program.weeklyPreset)} • ${
                                    formatDurationLabel(program.durationValue, program.durationUnit)
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                },
                actions = {
                    if (program != null) {
                        Box {
                            IconButton(onClick = { topMenuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Меню")
                            }
                            DropdownMenu(
                                expanded = topMenuExpanded,
                                onDismissRequest = { topMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Изменить название / срок") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        topMenuExpanded = false
                                        showEditProgramDialog = true
                                    },
                                )
                                if (selectedPlan != null) {
                                    DropdownMenuItem(
                                        text = { Text("Переименовать план") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = {
                                            topMenuExpanded = false
                                            planToRename = selectedPlan
                                        },
                                    )
                                }
                                if (!program.isArchived) {
                                    DropdownMenuItem(
                                        text = { Text("Завершить (в архив)") },
                                        leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                        onClick = {
                                            topMenuExpanded = false
                                            onArchiveProgram()
                                        },
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Восстановить из архива") },
                                        leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null) },
                                        onClick = {
                                            topMenuExpanded = false
                                            onUnarchiveProgram()
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (selectedPlan != null && !program.isArchived) {
                ExtendedFloatingActionButton(
                    onClick = onOpenAddExercise,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Упражнение") },
                )
            }
        },
    ) { innerPadding ->
        if (program == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                if (!uiState.isLoading) {
                    Text(
                        text = "Программа не найдена",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            if (!program.isActive && !program.isArchived) {
                FilledTonalButton(
                    onClick = onSetActiveProgram,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Сделать активной программой")
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (program.durationUnit != ProgramDurationUnit.UNSPECIFIED) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ProgramDurationProgressBar(
                        program = program,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (program.plans.size > 1) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    program.plans.forEachIndexed { index, plan ->
                        SegmentedButton(
                            selected = uiState.selectedPlanIndex == index,
                            onClick = { onSelectPlan(index) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = program.plans.size,
                            ),
                        ) {
                            Text(
                                text = "${plan.name} (${plan.exercises.size})",
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnimatedContent(
                targetState = selectedPlan,
                contentKey = { it?.id },
                transitionSpec = {
                    fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(150, easing = FastOutSlowInEasing))
                },
                modifier = Modifier.weight(1f),
                label = "planDetailContent",
            ) { plan ->
                if (plan != null) {
                    val exercises = plan.exercises
                    if (exercises.isEmpty()) {
                        EmptyPlanExercisesCard(
                            planName = plan.name,
                            canAdd = !program.isArchived,
                            onAddClick = onOpenAddExercise,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(
                                items = exercises,
                                key = { _, ex -> ex.id },
                            ) { index, exercise ->
                                PlanExerciseCard(
                                    index = index,
                                    totalCount = exercises.size,
                                    exercise = exercise,
                                    editable = !program.isArchived,
                                    onOpenDetail = { onOpenExerciseDetail(program.id, exercise.id) },
                                    onEdit = { onOpenEditExercise(exercise) },
                                    onMoveUp = { onMoveExercise(plan.id, index, index - 1) },
                                    onMoveDown = { onMoveExercise(plan.id, index, index + 1) },
                                    onRequestDelete = { exerciseToDelete = exercise },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isExerciseSheetVisible && selectedPlan != null) {
        ExerciseEditorSheet(
            initialExercise = uiState.editingExercise,
            knownExerciseNames = uiState.knownExerciseNames,
            onDismiss = onCloseExerciseSheet,
            onSave = { name, sets, type, duration, rest, description ->
                onSaveExercise(selectedPlan.id, name, sets, type, duration, rest, description)
            },
        )
    }

    if (showEditProgramDialog && program != null) {
        EditProgramDetailsDialog(
            program = program,
            onDismiss = { showEditProgramDialog = false },
            onConfirm = { newName, durationValue, durationUnit ->
                onUpdateProgramDetails(newName, durationValue, durationUnit)
                showEditProgramDialog = false
            },
        )
    }

    planToRename?.let { plan ->
        RenamePlanDialog(
            initialName = plan.name,
            onDismiss = { planToRename = null },
            onConfirm = { newName ->
                onRenamePlan(plan.id, newName)
                planToRename = null
            },
        )
    }

    exerciseToDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = { Text("Удалить упражнение?") },
            text = { Text("Упражнение «${exercise.name}» будет удалено из плана.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteExercise(exercise.id, exercise.planId)
                        exerciseToDelete = null
                    },
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun EmptyPlanExercisesCard(
    planName: String,
    canAdd: Boolean,
    onAddClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$planName пока пуст",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Добавьте упражнения, укажите количество подходов (1–5), тип (вес или таймер) и время отдыха.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (canAdd) {
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onAddClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Добавить первое упражнение")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanExerciseCard(
    index: Int,
    totalCount: Int,
    exercise: PlanExercise,
    editable: Boolean,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpenDetail,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MetaChip(text = formatSetsLabel(exercise.targetSets))
                MetaChip(
                    text = when (exercise.exerciseType) {
                        ProgramExerciseType.WEIGHT_REPS -> "Вес / повторы"
                        ProgramExerciseType.TIMER -> {
                            val target = exercise.targetDurationSeconds
                            if (target != null) "Таймер ${formatSecondsTimer(target)}" else "Секундомер"
                        }
                        ProgramExerciseType.DISTANCE -> "Дистанция"
                    },
                    isTimer = exercise.exerciseType == ProgramExerciseType.TIMER,
                )
                MetaChip(
                    text = if (exercise.restSeconds == 0) {
                        "Без отдыха"
                    } else {
                        "Отдых ${formatSecondsTimer(exercise.restSeconds)}"
                    },
                )
            }

            if (editable) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Переместить вверх",
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < totalCount - 1,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Переместить вниз",
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Редактировать",
                        )
                    }
                    IconButton(onClick = onRequestDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Удалить",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    text: String,
    isTimer: Boolean = false,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isTimer) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isTimer) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (isTimer) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun EditProgramDetailsDialog(
    program: Program,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, ProgramDurationUnit) -> Unit,
) {
    var name by remember { mutableStateOf(program.name) }
    var durationValue by remember { mutableIntStateOf(program.durationValue) }
    var durationUnit by remember { mutableStateOf(program.durationUnit) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Параметры программы") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val units = listOf(
                    ProgramDurationUnit.WEEKS,
                    ProgramDurationUnit.DAYS,
                    ProgramDurationUnit.UNSPECIFIED,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    units.forEach { unit ->
                        FilterChip(
                            selected = durationUnit == unit,
                            onClick = {
                                if (durationUnit != unit) {
                                    durationUnit = unit
                                    durationValue = when (unit) {
                                        ProgramDurationUnit.WEEKS -> if (durationValue > 0) durationValue else 8
                                        ProgramDurationUnit.DAYS -> if (durationValue > 0) durationValue else 30
                                        ProgramDurationUnit.UNSPECIFIED -> 0
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = when (unit) {
                                        ProgramDurationUnit.WEEKS -> "Недели"
                                        ProgramDurationUnit.DAYS -> "Дни"
                                        ProgramDurationUnit.UNSPECIFIED -> "Не указано"
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                }
                if (durationUnit != ProgramDurationUnit.UNSPECIFIED) {
                    val step = if (durationUnit == ProgramDurationUnit.WEEKS) 1 else 5
                    StepValueControl(
                        valueText = formatDurationLabel(durationValue.coerceAtLeast(1), durationUnit),
                        onDecrement = { durationValue = (durationValue - step).coerceAtLeast(1) },
                        onIncrement = { durationValue = (durationValue + step).coerceAtMost(365) },
                        decrementEnabled = durationValue > 1,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), durationValue, durationUnit) },
                enabled = name.trim().isNotEmpty(),
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

@Composable
private fun RenamePlanDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Название плана") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.trim().isNotEmpty(),
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}
