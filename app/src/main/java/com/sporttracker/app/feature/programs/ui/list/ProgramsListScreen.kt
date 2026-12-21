package com.sporttracker.app.feature.programs.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.formatDurationLabel
import com.sporttracker.app.core.ui.components.formatScheduleLabel
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.ProgramWeeklyPreset
import com.sporttracker.app.feature.programs.ui.components.ProgramDurationProgressBar

@Composable
fun ProgramsListRoute(
    onOpenProgramDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramsListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ProgramsListEffect.OpenProgramDetail -> {
                    onOpenProgramDetail(effect.programId)
                }

                is ProgramsListEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    ProgramsListScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSelectTab = viewModel::selectTab,
        onOpenCreateSheet = viewModel::openCreateSheet,
        onCloseCreateSheet = viewModel::closeCreateSheet,
        onCreateProgram = viewModel::createProgram,
        onOpenProgram = onOpenProgramDetail,
        onSetActive = viewModel::setActiveProgram,
        onArchiveProgram = viewModel::archiveProgram,
        onUnarchiveProgram = viewModel::unarchiveProgram,
        onDeleteProgram = viewModel::deleteProgram,
        modifier = modifier,
    )
}

@Composable
fun ProgramsListScreen(
    uiState: ProgramsListUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (ProgramsFilterTab) -> Unit,
    onOpenCreateSheet: () -> Unit,
    onCloseCreateSheet: () -> Unit,
    onCreateProgram: (
        String,
        ProgramScheduleType,
        ProgramWeeklyPreset?,
        Int,
        ProgramDurationUnit,
        Boolean,
    ) -> Unit,
    onOpenProgram: (Long) -> Unit,
    onSetActive: (Long) -> Unit,
    onArchiveProgram: (Long) -> Unit,
    onUnarchiveProgram: (Long) -> Unit,
    onDeleteProgram: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var programToDelete by remember { mutableStateOf<Program?>(null) }
    val tabs = ProgramsFilterTab.entries
    val pagerState = rememberPagerState(
        initialPage = uiState.selectedTab.ordinal,
        pageCount = { tabs.size },
    )
    val currentSelectedTab by rememberUpdatedState(uiState.selectedTab)

    LaunchedEffect(uiState.selectedTab) {
        val targetPage = uiState.selectedTab.ordinal
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val tab = tabs[page]
            if (tab != currentSelectedTab) {
                onSelectTab(tab)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Программы",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = pagerState.currentPage == ProgramsFilterTab.ACTIVE.ordinal,
                    onClick = { onSelectTab(ProgramsFilterTab.ACTIVE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("Мои (${uiState.programs.size})")
                }
                SegmentedButton(
                    selected = pagerState.currentPage == ProgramsFilterTab.ARCHIVED.ordinal,
                    onClick = { onSelectTab(ProgramsFilterTab.ARCHIVED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("Архив (${uiState.archivedPrograms.size})")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val tab = tabs[page]
                val displayed = if (tab == ProgramsFilterTab.ACTIVE) {
                    uiState.programs
                } else {
                    uiState.archivedPrograms
                }

                if (displayed.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ProgramsEmptyState(
                            isArchiveTab = tab == ProgramsFilterTab.ARCHIVED,
                            onCreateClick = onOpenCreateSheet,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = displayed, key = { it.id }) { program ->
                            ProgramCard(
                                program = program,
                                onClick = { onOpenProgram(program.id) },
                                onSetActive = { onSetActive(program.id) },
                                onArchive = { onArchiveProgram(program.id) },
                                onUnarchive = { onUnarchiveProgram(program.id) },
                                onRequestDelete = { programToDelete = program },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.selectedTab == ProgramsFilterTab.ACTIVE,
            enter = fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.85f),
            exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            ExtendedFloatingActionButton(
                onClick = onOpenCreateSheet,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Создать программу") },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp),
        )
    }

    if (uiState.isCreateSheetVisible) {
        CreateProgramSheet(
            hasActiveProgram = uiState.programs.any { it.isActive },
            onDismiss = onCloseCreateSheet,
            onCreate = onCreateProgram,
        )
    }

    programToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { programToDelete = null },
            title = { Text("Удалить программу?") },
            text = {
                Text("Программа «${target.name}» и её планы будут удалены. История уже выполненных тренировок сохранится.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProgram(target.id)
                        programToDelete = null
                    },
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { programToDelete = null }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun ProgramsEmptyState(
    isArchiveTab: Boolean,
    onCreateClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = if (isArchiveTab) Icons.Rounded.Archive else Icons.Rounded.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isArchiveTab) "Архив пока пуст" else "Создайте первую программу",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isArchiveTab) {
                    "Завершённые программы можно перенести в архив через меню карточки."
                } else {
                    "Настройте единый план, чередование A/B или расписание по дням недели — либо импортируйте JSON в разделе «Настройки»."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isArchiveTab) {
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onCreateClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Создать программу")
                }
            }
        }
    }
}

@Composable
private fun ProgramCard(
    program: Program,
    onClick: () -> Unit,
    onSetActive: () -> Unit,
    onArchive: () -> Unit,
    onUnarchive: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val totalExercises = program.plans.sumOf { it.exercises.size }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (program.isActive) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (program.isActive) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "АКТИВНАЯ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = program.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Действия",
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        if (!program.isArchived) {
                            DropdownMenuItem(
                                text = { Text("Завершить (в архив)") },
                                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onArchive()
                                },
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Восстановить из архива") },
                                leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onUnarchive()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = buildString {
                    append(formatScheduleLabel(program.scheduleType, program.weeklyPreset))
                    append(" • ")
                    append(formatDurationLabel(program.durationValue, program.durationUnit))
                    append(" • ")
                    append("Упражнений: $totalExercises")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (program.durationUnit != ProgramDurationUnit.UNSPECIFIED) {
                Spacer(modifier = Modifier.height(10.dp))
                ProgramDurationProgressBar(program = program)
            }

            if (!program.isActive && !program.isArchived) {
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onSetActive,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Сделать активной")
                }
            }
        }
    }
}
