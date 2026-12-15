package com.sporttracker.app.core.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.sporttracker.app.feature.feed.ui.FeedRoute
import com.sporttracker.app.feature.programs.ui.detail.ProgramDetailRoute
import com.sporttracker.app.feature.programs.ui.list.ProgramsListRoute
import com.sporttracker.app.feature.settings.ui.SettingsRoute
import com.sporttracker.app.feature.stats.ui.detail.StatsDetailRoute
import com.sporttracker.app.feature.stats.ui.history.StatsHistoryRoute
import com.sporttracker.app.feature.workout.ui.active.ActiveWorkoutRoute
import com.sporttracker.app.feature.workout.ui.start.PreStartWorkoutRoute
import com.sporttracker.app.feature.workout.ui.summary.WorkoutSummaryRoute

@Composable
fun SportTrackerNavHost(
    navController: NavHostController,
    @Suppress("UNUSED_PARAMETER") activeProgramName: String?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = SportTrackerRoute.Programs,
        modifier = modifier.padding(contentPadding),
    ) {
        composable<SportTrackerRoute.Programs> {
            ProgramsListRoute(
                onOpenProgramDetail = { programId ->
                    navController.navigate(SportTrackerRoute.ProgramDetail(programId))
                },
            )
        }

        composable<SportTrackerRoute.ProgramDetail> {
            ProgramDetailRoute(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<SportTrackerRoute.Feed> {
            FeedRoute()
        }

        composable<SportTrackerRoute.WorkoutStart> {
            PreStartWorkoutRoute(
                onStartSession = { sessionId ->
                    navController.navigate(SportTrackerRoute.ActiveWorkout(sessionId))
                },
                onGoToPrograms = {
                    navController.navigateTopLevel(SportTrackerRoute.Programs)
                },
            )
        }

        composable<SportTrackerRoute.ActiveWorkout> {
            ActiveWorkoutRoute(
                onNavigateToSummary = { sessionId ->
                    navController.navigate(SportTrackerRoute.WorkoutSummary(sessionId)) {
                        popUpTo(SportTrackerRoute.WorkoutStart) {
                            inclusive = false
                        }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
            )
        }

        composable<SportTrackerRoute.WorkoutSummary> {
            WorkoutSummaryRoute(
                onDone = {
                    navController.navigate(SportTrackerRoute.Programs) {
                        popUpTo(SportTrackerRoute.WorkoutStart) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<SportTrackerRoute.Stats> {
            StatsHistoryRoute(
                onOpenDetail = { sessionId ->
                    navController.navigate(SportTrackerRoute.StatsDetail(sessionId))
                },
            )
        }

        composable<SportTrackerRoute.StatsDetail> {
            StatsDetailRoute(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<SportTrackerRoute.Settings> {
            SettingsRoute()
        }
    }
}
