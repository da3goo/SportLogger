package com.sporttracker.app.core.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.sporttracker.app.feature.feed.ui.FeedRoute
import com.sporttracker.app.feature.programs.ui.detail.ProgramDetailRoute
import com.sporttracker.app.feature.programs.ui.exercise.ProgramExerciseDetailRoute
import com.sporttracker.app.feature.programs.ui.list.ProgramsListRoute
import com.sporttracker.app.feature.settings.ui.SettingsRoute
import com.sporttracker.app.feature.stats.ui.detail.StatsDetailRoute
import com.sporttracker.app.feature.stats.ui.history.StatsHistoryRoute
import com.sporttracker.app.feature.workout.ui.active.ActiveWorkoutRoute
import com.sporttracker.app.feature.workout.ui.start.PreStartWorkoutRoute
import com.sporttracker.app.feature.workout.ui.summary.WorkoutSummaryRoute

private const val TAB_FADE_MS = 200
private const val DETAIL_SLIDE_MS = 260
private const val WORKOUT_MODAL_MS = 280

private fun tabEnter(): EnterTransition = fadeIn(
    animationSpec = tween(TAB_FADE_MS, easing = FastOutSlowInEasing),
)

private fun tabExit(): ExitTransition = fadeOut(
    animationSpec = tween(TAB_FADE_MS, easing = FastOutSlowInEasing),
)

private fun detailEnter(): EnterTransition = slideInHorizontally(
    initialOffsetX = { fullWidth -> fullWidth / 4 },
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
) + fadeIn(
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
)

private fun detailExit(): ExitTransition = slideOutHorizontally(
    targetOffsetX = { fullWidth -> -fullWidth / 5 },
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
) + fadeOut(
    animationSpec = tween(DETAIL_SLIDE_MS / 2, easing = FastOutSlowInEasing),
)

private fun detailPopEnter(): EnterTransition = slideInHorizontally(
    initialOffsetX = { fullWidth -> -fullWidth / 5 },
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
) + fadeIn(
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
)

private fun detailPopExit(): ExitTransition = slideOutHorizontally(
    targetOffsetX = { fullWidth -> fullWidth / 4 },
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
) + fadeOut(
    animationSpec = tween(DETAIL_SLIDE_MS, easing = FastOutSlowInEasing),
)

private fun workoutEnter(): EnterTransition = slideInVertically(
    initialOffsetY = { fullHeight -> fullHeight / 10 },
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
) + scaleIn(
    initialScale = 0.96f,
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
) + fadeIn(
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
)

private fun workoutExit(): ExitTransition = scaleOut(
    targetScale = 0.97f,
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
) + fadeOut(
    animationSpec = tween(WORKOUT_MODAL_MS / 2, easing = FastOutSlowInEasing),
)

private fun workoutPopEnter(): EnterTransition = scaleIn(
    initialScale = 0.97f,
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
) + fadeIn(
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
)

private fun workoutPopExit(): ExitTransition = slideOutVertically(
    targetOffsetY = { fullHeight -> fullHeight / 10 },
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
) + scaleOut(
    targetScale = 0.96f,
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
) + fadeOut(
    animationSpec = tween(WORKOUT_MODAL_MS, easing = FastOutSlowInEasing),
)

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
        enterTransition = { tabEnter() },
        exitTransition = { tabExit() },
        popEnterTransition = { tabEnter() },
        popExitTransition = { tabExit() },
        modifier = modifier.padding(contentPadding),
    ) {
        composable<SportTrackerRoute.Programs>(
            enterTransition = { tabEnter() },
            exitTransition = { tabExit() },
            popEnterTransition = { detailPopEnter() },
            popExitTransition = { tabExit() },
        ) {
            ProgramsListRoute(
                onOpenProgramDetail = { programId ->
                    navController.navigate(SportTrackerRoute.ProgramDetail(programId))
                },
            )
        }

        composable<SportTrackerRoute.ProgramDetail>(
            enterTransition = { detailEnter() },
            exitTransition = { detailExit() },
            popEnterTransition = { detailPopEnter() },
            popExitTransition = { detailPopExit() },
        ) {
            ProgramDetailRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenExerciseDetail = { programId, planExerciseId ->
                    navController.navigate(
                        SportTrackerRoute.ProgramExerciseDetail(
                            programId = programId,
                            planExerciseId = planExerciseId,
                        ),
                    )
                },
            )
        }

        composable<SportTrackerRoute.ProgramExerciseDetail>(
            enterTransition = { detailEnter() },
            exitTransition = { detailExit() },
            popEnterTransition = { detailPopEnter() },
            popExitTransition = { detailPopExit() },
        ) {
            ProgramExerciseDetailRoute(
                onNavigateBack = { navController.popBackStack() },
                onOpenWorkoutDetail = { sessionId ->
                    navController.navigate(SportTrackerRoute.StatsDetail(sessionId))
                },
            )
        }

        composable<SportTrackerRoute.Feed>(
            enterTransition = { tabEnter() },
            exitTransition = { tabExit() },
        ) {
            FeedRoute()
        }

        composable<SportTrackerRoute.WorkoutStart>(
            enterTransition = { workoutEnter() },
            exitTransition = { workoutExit() },
            popEnterTransition = { workoutPopEnter() },
            popExitTransition = { workoutPopExit() },
        ) {
            PreStartWorkoutRoute(
                onStartSession = { sessionId ->
                    navController.navigate(SportTrackerRoute.ActiveWorkout(sessionId))
                },
                onGoToPrograms = {
                    navController.navigateTopLevel(SportTrackerRoute.Programs)
                },
            )
        }

        composable<SportTrackerRoute.ActiveWorkout>(
            enterTransition = { workoutEnter() },
            exitTransition = { workoutExit() },
            popEnterTransition = { workoutPopEnter() },
            popExitTransition = { workoutPopExit() },
        ) {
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

        composable<SportTrackerRoute.WorkoutSummary>(
            enterTransition = { workoutEnter() },
            exitTransition = { workoutExit() },
            popEnterTransition = { workoutPopEnter() },
            popExitTransition = { workoutPopExit() },
        ) {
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

        composable<SportTrackerRoute.Stats>(
            enterTransition = { tabEnter() },
            exitTransition = { tabExit() },
            popEnterTransition = { detailPopEnter() },
            popExitTransition = { tabExit() },
        ) {
            StatsHistoryRoute(
                onOpenDetail = { sessionId ->
                    navController.navigate(SportTrackerRoute.StatsDetail(sessionId))
                },
            )
        }

        composable<SportTrackerRoute.StatsDetail>(
            enterTransition = { detailEnter() },
            exitTransition = { detailExit() },
            popEnterTransition = { detailPopEnter() },
            popExitTransition = { detailPopExit() },
        ) {
            StatsDetailRoute(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<SportTrackerRoute.Settings>(
            enterTransition = { tabEnter() },
            exitTransition = { tabExit() },
        ) {
            SettingsRoute()
        }
    }
}
