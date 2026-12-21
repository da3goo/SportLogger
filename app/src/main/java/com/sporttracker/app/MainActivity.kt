package com.sporttracker.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sporttracker.app.core.ui.navigation.SportTrackerBottomBar
import com.sporttracker.app.core.ui.navigation.SportTrackerNavHost
import com.sporttracker.app.core.ui.navigation.SportTrackerRoute
import com.sporttracker.app.core.ui.navigation.mvpTopLevelTabs
import com.sporttracker.app.core.ui.navigation.navigateTopLevel
import com.sporttracker.app.core.ui.theme.SportTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkScrim = Color.Transparent.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim),
        )

        setContent {
            SportTrackerTheme {
                val mainViewModel: MainViewModel = hiltViewModel()
                val activeProgramName by mainViewModel.activeProgramName.collectAsStateWithLifecycle()
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val destination = backStackEntry?.destination

                var notificationPromptChecked by rememberSaveable { mutableStateOf(false) }
                var showNotificationSettingsDialog by rememberSaveable { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val canAskAgain = shouldShowRequestPermissionRationale(
                            Manifest.permission.POST_NOTIFICATIONS,
                        )
                        if (!canAskAgain) {
                            showNotificationSettingsDialog = true
                        }
                    } else if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
                        showNotificationSettingsDialog = true
                    }
                }

                LaunchedEffect(Unit) {
                    if (notificationPromptChecked) return@LaunchedEffect
                    notificationPromptChecked = true

                    val notificationsEnabled = NotificationManagerCompat.from(this@MainActivity)
                        .areNotificationsEnabled()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission && notificationsEnabled) return@LaunchedEffect

                        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        val alreadyAsked = prefs.getBoolean(KEY_ASKED_NOTIFICATIONS, false)
                        val canShowRationale = shouldShowRequestPermissionRationale(
                            Manifest.permission.POST_NOTIFICATIONS,
                        )

                        if (!hasPermission && (!alreadyAsked || canShowRationale)) {
                            prefs.edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply()
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            showNotificationSettingsDialog = true
                        }
                    } else if (!notificationsEnabled) {
                        showNotificationSettingsDialog = true
                    }
                }

                if (showNotificationSettingsDialog) {
                    AlertDialog(
                        onDismissRequest = { showNotificationSettingsDialog = false },
                        title = { Text("Включите уведомления") },
                        text = {
                            Text(
                                "Включите уведомления, чтобы таймер отдыха и важные напоминания работали корректно.",
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showNotificationSettingsDialog = false
                                    openAppNotificationSettings()
                                },
                            ) {
                                Text("Открыть настройки")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showNotificationSettingsDialog = false }) {
                                Text("Позже")
                            }
                        },
                    )
                }

                val currentRoute: SportTrackerRoute? = when {
                    destination?.hasRoute<SportTrackerRoute.Programs>() == true -> SportTrackerRoute.Programs
                    destination?.hasRoute<SportTrackerRoute.Feed>() == true -> SportTrackerRoute.Feed
                    destination?.hasRoute<SportTrackerRoute.WorkoutStart>() == true -> SportTrackerRoute.WorkoutStart
                    destination?.hasRoute<SportTrackerRoute.Stats>() == true -> SportTrackerRoute.Stats
                    destination?.hasRoute<SportTrackerRoute.Settings>() == true -> SportTrackerRoute.Settings
                    else -> null
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (currentRoute != null) {
                            SportTrackerBottomBar(
                                currentRoute = currentRoute,
                                tabs = mvpTopLevelTabs,
                                onSelectTab = navController::navigateTopLevel,
                                onStartWorkoutClick = {
                                    navController.navigateTopLevel(SportTrackerRoute.WorkoutStart)
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    SportTrackerNavHost(
                        navController = navController,
                        activeProgramName = activeProgramName,
                        contentPadding = innerPadding,
                    )
                }
            }
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Ignore if settings activity is unavailable on this device.
        }
    }

    companion object {
        private const val PREFS_NAME = "notification_prompt_prefs"
        private const val KEY_ASKED_NOTIFICATIONS = "asked_post_notifications"
    }
}
