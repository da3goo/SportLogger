package com.sporttracker.app.feature.settings.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sporttracker.app.core.ui.components.StepValueControl
import com.sporttracker.app.core.ui.components.formatSecondsTimer
import com.sporttracker.app.core.ui.theme.AthleticGreen
import com.sporttracker.app.core.ui.theme.EnergyAmber
import com.sporttracker.app.core.ui.theme.OnAthleticGreen

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = viewModel::onExportFullBackupUriSelected,
    )
    val importFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = viewModel::onImportFullBackupUriSelected,
    )

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.LaunchFullBackupExportSaf -> {
                    exportFullBackupLauncher.launch(effect.suggestedFileName)
                }

                is SettingsEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    SettingsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onExportFullBackupClick = viewModel::requestFullBackupExport,
        onImportFullBackupClick = {
            importFullBackupLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        },
        onConfirmBackupRestore = viewModel::confirmFullBackupRestore,
        onDismissBackupRestore = viewModel::dismissFullBackupRestore,
        onToggleTimerSound = viewModel::setTimerSoundEnabled,
        onToggleTimerVibration = viewModel::setTimerVibrationEnabled,
        onToggleFloatingTimer = viewModel::setFloatingTimerEnabled,
        onInterExerciseRestSecondsChanged = viewModel::setInterExerciseRestSeconds,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onExportFullBackupClick: () -> Unit,
    onImportFullBackupClick: () -> Unit,
    onConfirmBackupRestore: () -> Unit,
    onDismissBackupRestore: () -> Unit,
    onToggleTimerSound: (Boolean) -> Unit,
    onToggleTimerVibration: (Boolean) -> Unit,
    onToggleFloatingTimer: (Boolean) -> Unit,
    onInterExerciseRestSecondsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val granted = Settings.canDrawOverlays(context)
        canDrawOverlays = granted
        if (granted) {
            onToggleFloatingTimer(true)
        }
    }

    LifecycleResumeEffect(Unit) {
        canDrawOverlays = Settings.canDrawOverlays(context)
        onPauseOrDispose { }
    }
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "Настройки",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (uiState.isBusy) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AthleticGreen,
                    )
                }
            }

            item {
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
                        Text(
                            text = "Таймер отдыха",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Звук по окончании отдыха",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Звуковой сигнал при завершении таймера",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.timerSoundEnabled,
                                onCheckedChange = onToggleTimerSound,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Вибрация по окончании отдыха",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Виброотклик при завершении таймера",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.timerVibrationEnabled,
                                onCheckedChange = onToggleTimerVibration,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Плавающий таймер поверх окон",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (canDrawOverlays) {
                                        "Показывать мини-таймер поверх других приложений (разрешение выдано)"
                                    } else {
                                        "Требуется разрешение на показ поверх других окон"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (canDrawOverlays) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        EnergyAmber
                                    },
                                )
                            }
                            Switch(
                                checked = uiState.floatingTimerEnabled && canDrawOverlays,
                                onCheckedChange = { wantEnabled ->
                                    if (wantEnabled && !Settings.canDrawOverlays(context)) {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}"),
                                        )
                                        overlayPermissionLauncher.launch(intent)
                                    } else {
                                        onToggleFloatingTimer(wantEnabled)
                                    }
                                },
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Отдых между упражнениями",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Запускается после последнего подхода, если впереди есть следующее упражнение",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            StepValueControl(
                                valueText = if (uiState.interExerciseRestSeconds == 0) {
                                    "Без отдыха"
                                } else {
                                    formatSecondsTimer(uiState.interExerciseRestSeconds)
                                },
                                onDecrement = {
                                    onInterExerciseRestSecondsChanged(
                                        (uiState.interExerciseRestSeconds - 15).coerceAtLeast(0),
                                    )
                                },
                                onIncrement = {
                                    onInterExerciseRestSecondsChanged(
                                        (uiState.interExerciseRestSeconds + 15).coerceAtMost(600),
                                    )
                                },
                                decrementEnabled = uiState.interExerciseRestSeconds > 0,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                listOf(0, 60, 90, 120, 180).forEach { preset ->
                                    FilterChip(
                                        selected = uiState.interExerciseRestSeconds == preset,
                                        onClick = { onInterExerciseRestSecondsChanged(preset) },
                                        label = {
                                            Text(
                                                if (preset == 0) "Выкл" else formatSecondsTimer(preset),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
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
                        Text(
                            text = "Полный бэкап данных",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Сохраняет все текущие и архивные программы, справочник упражнений и весь прогресс тренировок (веса, повторения, время) в один файл.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onExportFullBackupClick,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AthleticGreen,
                                contentColor = OnAthleticGreen,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Backup,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Экспорт всех данных (.json)",
                                textAlign = TextAlign.Center,
                            )
                        }
                        OutlinedButton(
                            onClick = onImportFullBackupClick,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Восстановить из бэкапа (.json)",
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }

    if (uiState.pendingBackupRestoreUri != null) {
        AlertDialog(
            onDismissRequest = onDismissBackupRestore,
            title = { Text("Восстановить бэкап?") },
            text = {
                Text(
                    "Все текущие программы, упражнения и история тренировок будут заменены данными из выбранного файла бэкапа.",
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmBackupRestore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EnergyAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Восстановить")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBackupRestore) {
                    Text("Отмена")
                }
            },
        )
    }
}
