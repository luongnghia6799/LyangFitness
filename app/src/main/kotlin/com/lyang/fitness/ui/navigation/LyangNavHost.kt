package com.lyang.fitness.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lyang.fitness.ui.screens.ActiveWorkoutScreen
import com.lyang.fitness.ui.screens.BodyStatsScreen
import com.lyang.fitness.ui.screens.ExerciseDetailScreen
import com.lyang.fitness.ui.screens.ExerciseLibraryScreen
import com.lyang.fitness.ui.screens.HistoryScreen
import com.lyang.fitness.ui.screens.RoutineEditorScreen
import com.lyang.fitness.ui.screens.WorkoutScreen
import com.lyang.fitness.ui.viewmodel.FitnessViewModel

private enum class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    WORKOUT("tab_workout", "Tập luyện", Icons.Default.FitnessCenter),
    LIBRARY("tab_library", "Bài tập 3D", Icons.Default.AccessibilityNew),
    HISTORY("tab_history", "Lịch sử", Icons.Default.History),
    BODY("tab_body", "Cơ thể", Icons.Default.MonitorWeight),
}

@Composable
fun LyangNavHost(viewModel: FitnessViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val bodyMetrics by viewModel.bodyMetrics.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val restTimerSeconds by viewModel.restTimerSeconds.collectAsStateWithLifecycle()
    val restTimerTotal by viewModel.restTimerTotal.collectAsStateWithLifecycle()
    val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()

    val showBottomBar = BottomTab.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomTab.WORKOUT.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BottomTab.WORKOUT.route) {
                WorkoutScreen(
                    routines = routines,
                    activeWorkout = activeWorkout,
                    elapsedSeconds = elapsedSeconds,
                    onStartEmpty = {
                        viewModel.startEmptyWorkout()
                        navController.navigate("active_workout")
                    },
                    onResumeActive = {
                        navController.navigate("active_workout")
                    },
                    onStartRoutine = { routine ->
                        viewModel.startWorkoutFromRoutine(routine)
                        navController.navigate("active_workout")
                    },
                    onCreateRoutine = {
                        navController.navigate("routine_editor/0")
                    },
                    onEditRoutine = { routine ->
                        navController.navigate("routine_editor/${routine.id}")
                    },
                    onDeleteRoutine = viewModel::deleteRoutine,
                )
            }

            composable(BottomTab.LIBRARY.route) {
                ExerciseLibraryScreen(
                    catalogState = catalogState,
                    onSelectExercise = { ex ->
                        navController.navigate("exercise_detail/${ex.id}")
                    },
                )
            }

            composable(BottomTab.HISTORY.route) {
                val records = remember(sessions) { viewModel.computeExerciseRecords() }
                HistoryScreen(
                    sessions = sessions,
                    records = records,
                    getProgressPoints = viewModel::computeProgressPoints,
                    onDeleteSession = viewModel::deleteWorkoutSession,
                )
            }

            composable(BottomTab.BODY.route) {
                BodyStatsScreen(
                    metrics = bodyMetrics,
                    onAddMetric = viewModel::addBodyMetric,
                    onDeleteMetric = viewModel::deleteBodyMetric,
                )
            }

            composable(
                route = "exercise_detail/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("exerciseId").orEmpty()
                val exercise = viewModel.findExercise(id)
                if (exercise != null) {
                    ExerciseDetailScreen(
                        exercise = exercise,
                        library = viewModel.exerciseLibrary,
                        preferredSex = preferredSex,
                        routines = routines,
                        onChangeSex = viewModel::setPreferredSex,
                        onAddToRoutine = viewModel::addExerciseToRoutine,
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            composable(
                route = "routine_editor/{routineId}",
                arguments = listOf(navArgument("routineId") { type = NavType.LongType }),
            ) { entry ->
                val routineId = entry.arguments?.getLong("routineId") ?: 0L
                val existing = routines.firstOrNull { it.id == routineId }
                RoutineEditorScreen(
                    initialRoutine = existing,
                    catalogState = catalogState,
                    onSave = viewModel::saveRoutine,
                    onBack = { navController.popBackStack() },
                )
            }

            composable("active_workout") {
                val current = activeWorkout
                if (current != null) {
                    ActiveWorkoutScreen(
                        workout = current,
                        elapsedSeconds = elapsedSeconds,
                        restTimerSeconds = restTimerSeconds,
                        restTimerTotal = restTimerTotal,
                        catalogState = catalogState,
                        exerciseLibrary = viewModel.exerciseLibrary,
                        preferredSex = preferredSex,
                        findExercise = viewModel::findExercise,
                        onAddExercise = viewModel::addExerciseToActiveWorkout,
                        onRemoveExercise = viewModel::removeExerciseFromActiveWorkout,
                        onUpdateSet = viewModel::updateActiveSet,
                        onAddSet = viewModel::addSetToActiveExercise,
                        onRemoveSet = viewModel::removeSetFromActiveExercise,
                        onUpdateNotes = viewModel::updateActiveWorkoutNotes,
                        onStartRest = viewModel::startRestTimer,
                        onAdjustRest = viewModel::adjustRestTimer,
                        onStopRest = viewModel::stopRestTimer,
                        onFinish = {
                            viewModel.finishActiveWorkout {
                                navController.popBackStack()
                            }
                        },
                        onDiscard = {
                            viewModel.discardActiveWorkout()
                            navController.popBackStack()
                        },
                        onMinimize = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
