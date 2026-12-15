package com.sporttracker.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
}
