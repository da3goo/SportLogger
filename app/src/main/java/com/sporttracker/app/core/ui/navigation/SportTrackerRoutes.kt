package com.sporttracker.app.core.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import com.sporttracker.app.R
import kotlinx.serialization.Serializable

sealed interface SportTrackerRoute {
    @Serializable
    data object Programs : SportTrackerRoute

    @Serializable
    data class ProgramDetail(val programId: Long) : SportTrackerRoute

    @Serializable
    data class ProgramExerciseDetail(val programId: Long, val planExerciseId: Long) : SportTrackerRoute

    @Serializable
    data object Feed : SportTrackerRoute

    @Serializable
    data object WorkoutStart : SportTrackerRoute

    @Serializable
    data class ActiveWorkout(val sessionId: Long) : SportTrackerRoute

    @Serializable
    data class WorkoutSummary(val sessionId: Long) : SportTrackerRoute

    @Serializable
    data object Stats : SportTrackerRoute

    @Serializable
    data class StatsDetail(val sessionId: Long) : SportTrackerRoute

    @Serializable
    data object Settings : SportTrackerRoute
}

enum class BottomTabSide {
    LEFT,
    RIGHT,
}

data class TopLevelTab(
    val route: SportTrackerRoute,
    @param:StringRes val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val side: BottomTabSide,
)

val mvpTopLevelTabs = listOf(
    TopLevelTab(
        route = SportTrackerRoute.Programs,
        labelResId = R.string.nav_programs,
        selectedIcon = Icons.Rounded.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        side = BottomTabSide.LEFT,
    ),
    TopLevelTab(
        route = SportTrackerRoute.Feed,
        labelResId = R.string.nav_feed,
        selectedIcon = Icons.Rounded.DynamicFeed,
        unselectedIcon = Icons.Outlined.DynamicFeed,
        side = BottomTabSide.LEFT,
    ),
    TopLevelTab(
        route = SportTrackerRoute.Stats,
        labelResId = R.string.nav_stats,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        side = BottomTabSide.RIGHT,
    ),
    TopLevelTab(
        route = SportTrackerRoute.Settings,
        labelResId = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        side = BottomTabSide.RIGHT,
    ),
)

fun NavHostController.navigateTopLevel(route: SportTrackerRoute) {
    navigate(route) {
        popUpTo(graph.startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
