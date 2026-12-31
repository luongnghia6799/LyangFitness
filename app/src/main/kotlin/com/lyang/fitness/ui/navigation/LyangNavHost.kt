package com.lyang.fitness.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lyang.fitness.R
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.update.UpdateCheckState
import com.lyang.fitness.ui.components.ExerciseThumbnailRenderer
import com.lyang.fitness.ui.components.LyangPreloadOverlay
import com.lyang.fitness.ui.components.UpdateAvailableDialog
import com.lyang.fitness.ui.icons.SolarDuotoneVector
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.screens.ActiveWorkoutScreen
import com.lyang.fitness.ui.screens.AiCoachScreen
import com.lyang.fitness.ui.screens.AnatomyScreen
import com.lyang.fitness.ui.screens.BodyStatsScreen
import com.lyang.fitness.ui.screens.ExerciseDetailScreen
import com.lyang.fitness.ui.screens.ExerciseLibraryScreen
import com.lyang.fitness.ui.screens.HistoryScreen
import com.lyang.fitness.ui.screens.NutritionScreen
import com.lyang.fitness.ui.screens.RoutineEditorScreen
import com.lyang.fitness.ui.screens.SettingsScreen
import com.lyang.fitness.ui.screens.WorkoutScreen
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.viewmodel.FitnessViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Flat airy frosted-glass styling for the floating dock pills
private val SideDockShape = CircleShape
private val FlatAccentFill: Color get() = CoralPrimary.copy(alpha = 0.92f)
private val LightGlassFill = Color(0xCCFFFFFF)
private val DarkGlassFill = Color(0xB8181D2A)
private val LightGlassBorder = Color(0x240F172A)
private val DarkGlassBorder = Color(0x2EFFFFFF)
private val AccentGlassBorder = Color(0x38FFFFFF)

private val TabWidthDp = 42.dp
private val TabGapDp = 1.dp
private val CapsuleInnerPaddingDp = 4.dp
private val CapsuleHeightDp = 48.dp
private val ActivePillHeightDp = 40.dp
private val SideButtonSizeDp = 48.dp

private val SmoothEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private const val ROUTE_MAIN_PAGER = "main_pager"

// All 6 main tabs unified inside the single flat-glass floating pill
private enum class BottomTab(val pageIndex: Int, val label: String) {
    WORKOUT(0, "Tập luyện"),
    ANATOMY(1, "Giải phẫu"),
    LIBRARY(2, "Bài tập 3D"),
    NUTRITION(3, "Calories AI"),
    HISTORY(4, "Lịch sử"),
    BODY(5, "Cơ thể"),
}

private fun BottomTab.solarIcon(): SolarDuotoneVector = when (this) {
    BottomTab.WORKOUT -> SolarIcons.Home
    BottomTab.ANATOMY -> SolarIcons.Anatomy
    BottomTab.LIBRARY -> SolarIcons.Dumbbell
    BottomTab.NUTRITION -> SolarIcons.Fire
    BottomTab.HISTORY -> SolarIcons.Clock
    BottomTab.BODY -> SolarIcons.User
}

@Composable
fun LyangNavHost(viewModel: FitnessViewModel) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    // HorizontalPager holds all 5 main tabs for silky 1:1 swipe & zero-recomposition tab slides
    val pagerState = rememberPagerState(
        initialPage = BottomTab.WORKOUT.pageIndex,
        pageCount = { BottomTab.entries.size },
    )

    fun animateToTab(tab: BottomTab) {
        scope.launch {
            pagerState.animateScrollToPage(
                page = tab.pageIndex,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 420f,
                ),
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_MAIN_PAGER,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    fadeIn(animationSpec = tween(190, easing = SmoothEaseOut)) +
                        scaleIn(
                            animationSpec = tween(220, easing = SmoothEaseOut),
                            initialScale = 0.95f,
                        )
                },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = {
                    fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            animationSpec = tween(190, easing = FastOutSlowInEasing),
                            targetScale = 0.95f,
                        )
                },
            ) {
                composable(
                    route = ROUTE_MAIN_PAGER,
                    exitTransition = {
                        val target = targetState.destination.route
                        if (target == "active_workout" || target == "ai_coach" || target == "settings" || target?.startsWith("exercise_detail") == true) {
                            slideOutHorizontally(
                                animationSpec = tween(260, easing = SmoothEaseOut),
                                targetOffsetX = { -it },
                            )
                        } else {
                            ExitTransition.None
                        }
                    },
                    popEnterTransition = {
                        val source = initialState.destination.route
                        if (source == "active_workout" || source == "ai_coach" || source == "settings" || source?.startsWith("exercise_detail") == true) {
                            slideInHorizontally(
                                animationSpec = tween(280, easing = SmoothEaseOut),
                                initialOffsetX = { -it },
                            )
                        } else {
                            EnterTransition.None
                        }
                    },
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (page) {
                            BottomTab.BODY.pageIndex -> {
                                val backStack by navController.currentBackStackEntryAsState()
                                val isMainActive = backStack?.destination?.route == ROUTE_MAIN_PAGER ||
                                    backStack?.destination?.route == null
                                val bodyMetrics by viewModel.bodyMetrics.collectAsStateWithLifecycle()
                                val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
                                val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
                                val meals by viewModel.meals.collectAsStateWithLifecycle()
                                val nutritionGoals by viewModel.nutritionGoals.collectAsStateWithLifecycle()
                                val todayDateKey = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
                                val todayCalories = remember(meals, todayDateKey) {
                                    meals.filter { it.dateKey == todayDateKey }.sumOf { it.totalCalories }
                                }
                                BodyStatsScreen(
                                    metrics = bodyMetrics,
                                    catalogState = catalogState,
                                    exerciseLibrary = viewModel.exerciseLibrary,
                                    preferredSex = preferredSex,
                                    isScreenActive = isMainActive &&
                                        pagerState.currentPage == BottomTab.BODY.pageIndex,
                                    onChangeSex = viewModel::setPreferredSex,
                                    onAddMetric = viewModel::addBodyMetric,
                                    onDeleteMetric = viewModel::deleteBodyMetric,
                                    todayCalories = todayCalories,
                                    calorieGoal = nutritionGoals.calories,
                                    onOpenNutrition = { animateToTab(BottomTab.NUTRITION) },
                                )
                            }

                            BottomTab.WORKOUT.pageIndex -> {
                                val routines by viewModel.routines.collectAsStateWithLifecycle()
                                val sessions by viewModel.sessions.collectAsStateWithLifecycle()
                                val bodyMetrics by viewModel.bodyMetrics.collectAsStateWithLifecycle()
                                val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
                                val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
                                val userAvatar by viewModel.userAvatar.collectAsStateWithLifecycle()
                                val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                                val meals by viewModel.meals.collectAsStateWithLifecycle()
                                val nutritionGoals by viewModel.nutritionGoals.collectAsStateWithLifecycle()
                                val todayDateKey = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
                                val todayCalories = remember(meals, todayDateKey) {
                                    meals.filter { it.dateKey == todayDateKey }.sumOf { it.totalCalories }
                                }
                                WorkoutScreen(
                                    routines = routines,
                                    sessions = sessions,
                                    bodyMetrics = bodyMetrics,
                                    catalogState = catalogState,
                                    activeWorkout = activeWorkout,
                                    elapsedSecondsFlow = viewModel.elapsedSeconds,
                                    userAvatar = userAvatar,
                                    updateState = updateState,
                                    findExercise = viewModel::findExercise,
                                    onUpdateAvatar = viewModel::updateUserAvatar,
                                    onClearAvatar = viewModel::clearUserAvatar,
                                    onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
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
                                    onSaveRoutine = viewModel::saveRoutine,
                                    onEditRoutine = { routine ->
                                        navController.navigate("routine_editor/${routine.id}")
                                    },
                                    onDeleteRoutine = viewModel::deleteRoutine,
                                    onOpenLibrary = { animateToTab(BottomTab.LIBRARY) },
                                    onOpenExerciseDetail = { id -> navController.navigate("exercise_detail/$id") },
                                    onOpenBodyStats = { animateToTab(BottomTab.BODY) },
                                    onOpenHistory = { animateToTab(BottomTab.HISTORY) },
                                    todayCalories = todayCalories,
                                    calorieGoal = nutritionGoals.calories,
                                    onOpenNutrition = { animateToTab(BottomTab.NUTRITION) },
                                    onOpenAiCoach = { navController.navigate("ai_coach") },
                                    onOpenSettings = { navController.navigate("settings") },
                                )
                            }

                            BottomTab.ANATOMY.pageIndex -> {
                                val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
                                val sessions by viewModel.sessions.collectAsStateWithLifecycle()
                                val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
                                AnatomyScreen(
                                    catalogState = catalogState,
                                    sessions = sessions,
                                    preferredSex = preferredSex,
                                    exerciseLibrary = viewModel.exerciseLibrary,
                                    findExercise = viewModel::findExercise,
                                    onChangeSex = viewModel::setPreferredSex,
                                    onSelectExercise = { ex ->
                                        navController.navigate("exercise_detail/${ex.id}")
                                    },
                                    onOpenLibrary = { animateToTab(BottomTab.LIBRARY) },
                                    onStartSmartWorkout = { routine ->
                                        viewModel.startWorkoutFromRoutine(routine)
                                        navController.navigate("active_workout")
                                    },
                                    onSaveSmartRoutine = viewModel::saveRoutine,
                                )
                            }

                            BottomTab.LIBRARY.pageIndex -> {
                                val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
                                val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
                                ExerciseLibraryScreen(
                                    catalogState = catalogState,
                                    exerciseLibrary = viewModel.exerciseLibrary,
                                    preferredSex = preferredSex,
                                    onSelectExercise = { ex ->
                                        navController.navigate("exercise_detail/${ex.id}")
                                    },
                                )
                            }

                            BottomTab.NUTRITION.pageIndex -> {
                                val meals by viewModel.meals.collectAsStateWithLifecycle()
                                val nutritionGoals by viewModel.nutritionGoals.collectAsStateWithLifecycle()
                                val selectedNutritionDate by viewModel.selectedNutritionDate.collectAsStateWithLifecycle()
                                val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
                                val geminiModel by viewModel.geminiModel.collectAsStateWithLifecycle()
                                val availableGeminiModels by viewModel.availableGeminiModels.collectAsStateWithLifecycle()
                                val foodAnalysisState by viewModel.foodAnalysisState.collectAsStateWithLifecycle()
                                NutritionScreen(
                                    meals = meals,
                                    goals = nutritionGoals,
                                    selectedDate = selectedNutritionDate,
                                    apiKey = geminiApiKey,
                                    modelName = geminiModel,
                                    modelsState = availableGeminiModels,
                                    analysisState = foodAnalysisState,
                                    onBack = { animateToTab(BottomTab.WORKOUT) },
                                    onShiftDate = viewModel::shiftNutritionDate,
                                    onAnalyzePhoto = viewModel::analyzeFoodPhoto,
                                    onRetryAnalysis = viewModel::retryLastFoodAnalysis,
                                    onClearAnalysis = viewModel::clearFoodAnalysisState,
                                    onUpdatePendingTitle = viewModel::updatePendingMealTitle,
                                    onUpdatePendingType = viewModel::updatePendingMealType,
                                    onUpdateDetectedItem = viewModel::updateDetectedItem,
                                    onRemoveDetectedItem = viewModel::removeDetectedItem,
                                    onAddDetectedItem = viewModel::addItemToPendingMeal,
                                    onSavePendingMeal = { viewModel.savePendingAnalyzedMeal() },
                                    onSaveManualMeal = viewModel::saveManualMealEntry,
                                    onDeleteMeal = viewModel::deleteMealEntry,
                                    onSaveGoals = viewModel::updateNutritionGoals,
                                    onSaveApiKey = viewModel::saveGeminiApiKey,
                                    onSaveModel = viewModel::saveGeminiModel,
                                    onFetchModels = viewModel::fetchGeminiModels,
                                    showBackButton = false,
                                )
                            }

                            BottomTab.HISTORY.pageIndex -> {
                                val sessions by viewModel.sessions.collectAsStateWithLifecycle()
                                val records = remember(sessions) { viewModel.computeExerciseRecords() }
                                HistoryScreen(
                                    sessions = sessions,
                                    records = records,
                                    getProgressPoints = viewModel::computeProgressPoints,
                                    onDeleteSession = viewModel::deleteWorkoutSession,
                                )
                            }
                        }
                    }
                }

                composable(
                    route = "exercise_detail/{exerciseId}",
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
                    enterTransition = {
                        slideInHorizontally(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            initialOffsetX = { it },
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(240, easing = SmoothEaseOut),
                            targetOffsetX = { it },
                        )
                    },
                ) { entry ->
                    val id = entry.arguments?.getString("exerciseId").orEmpty()
                    val exercise = remember(id) { viewModel.findExercise(id) }
                    val backStack by navController.currentBackStackEntryAsState()
                    val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
                    val routines by viewModel.routines.collectAsStateWithLifecycle()
                    if (exercise != null) {
                        ExerciseDetailScreen(
                            exercise = exercise,
                            library = viewModel.exerciseLibrary,
                            preferredSex = preferredSex,
                            routines = routines,
                            isScreenActive = backStack?.destination?.route?.startsWith("exercise_detail") == true,
                            onChangeSex = viewModel::setPreferredSex,
                            onAddToRoutine = viewModel::addExerciseToRoutine,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }

                composable(
                    route = "routine_editor/{routineId}",
                    arguments = listOf(navArgument("routineId") { type = NavType.LongType }),
                    enterTransition = {
                        slideInVertically(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            initialOffsetY = { it / 6 },
                        ) + fadeIn(tween(180, easing = SmoothEaseOut))
                    },
                    popExitTransition = {
                        slideOutVertically(
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            targetOffsetY = { it / 6 },
                        ) + fadeOut(tween(150))
                    },
                ) { entry ->
                    val routineId = entry.arguments?.getLong("routineId") ?: 0L
                    val routines by viewModel.routines.collectAsStateWithLifecycle()
                    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
                    val existing = remember(routines, routineId) { routines.firstOrNull { it.id == routineId } }
                    RoutineEditorScreen(
                        initialRoutine = existing,
                        catalogState = catalogState,
                        onSave = viewModel::saveRoutine,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = "active_workout",
                    enterTransition = {
                        slideInHorizontally(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            initialOffsetX = { it },
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(240, easing = SmoothEaseOut),
                            targetOffsetX = { it },
                        )
                    },
                ) {
                    val current by viewModel.activeWorkout.collectAsStateWithLifecycle()
                    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
                    val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
                    val active = current
                    if (active != null) {
                        ActiveWorkoutScreen(
                            workout = active,
                            elapsedSecondsFlow = viewModel.elapsedSeconds,
                            restTimerSecondsFlow = viewModel.restTimerSeconds,
                            restTimerTotalFlow = viewModel.restTimerTotal,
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

                composable(
                    route = "ai_coach",
                    enterTransition = {
                        slideInHorizontally(
                            animationSpec = tween(280, easing = SmoothEaseOut),
                            initialOffsetX = { it },
                        )
                    },
                    exitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            targetOffsetX = { -it },
                        )
                    },
                    popEnterTransition = {
                        slideInHorizontally(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            initialOffsetX = { -it },
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(280, easing = SmoothEaseOut),
                            targetOffsetX = { it },
                        )
                    },
                ) {
                    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
                    val coachSending by viewModel.coachSending.collectAsStateWithLifecycle()
                    val geminiModel by viewModel.geminiModel.collectAsStateWithLifecycle()
                    AiCoachScreen(
                        messages = coachMessages,
                        isSending = coachSending,
                        modelName = geminiModel,
                        onSendMessage = viewModel::sendCoachMessage,
                        onClearChat = viewModel::clearCoachChat,
                        onStartRoutine = { routine ->
                            viewModel.startWorkoutFromRoutine(routine)
                            navController.navigate("active_workout")
                        },
                        onSaveRoutines = { list -> list.forEach(viewModel::saveRoutine) },
                        onOpenExerciseDetail = { id -> navController.navigate("exercise_detail/$id") },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = "settings",
                    enterTransition = {
                        slideInHorizontally(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            initialOffsetX = { it },
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            targetOffsetX = { it },
                        )
                    },
                ) {
                    val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
                    val nutritionGoals by viewModel.nutritionGoals.collectAsStateWithLifecycle()
                    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
                    val geminiModel by viewModel.geminiModel.collectAsStateWithLifecycle()
                    val availableGeminiModels by viewModel.availableGeminiModels.collectAsStateWithLifecycle()
                    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        preferredSex = preferredSex,
                        nutritionGoals = nutritionGoals,
                        geminiApiKey = geminiApiKey,
                        geminiModel = geminiModel,
                        modelsState = availableGeminiModels,
                        updateState = updateState,
                        onChangeSex = viewModel::setPreferredSex,
                        onSaveNutritionGoals = viewModel::updateNutritionGoals,
                        onSaveApiKey = viewModel::saveGeminiApiKey,
                        onSaveModel = viewModel::saveGeminiModel,
                        onFetchModels = viewModel::fetchGeminiModels,
                        onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = "nutrition",
                ) {
                    val meals by viewModel.meals.collectAsStateWithLifecycle()
                    val nutritionGoals by viewModel.nutritionGoals.collectAsStateWithLifecycle()
                    val selectedNutritionDate by viewModel.selectedNutritionDate.collectAsStateWithLifecycle()
                    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
                    val geminiModel by viewModel.geminiModel.collectAsStateWithLifecycle()
                    val availableGeminiModels by viewModel.availableGeminiModels.collectAsStateWithLifecycle()
                    val foodAnalysisState by viewModel.foodAnalysisState.collectAsStateWithLifecycle()
                    NutritionScreen(
                        meals = meals,
                        goals = nutritionGoals,
                        selectedDate = selectedNutritionDate,
                        apiKey = geminiApiKey,
                        modelName = geminiModel,
                        modelsState = availableGeminiModels,
                        analysisState = foodAnalysisState,
                        onBack = { navController.popBackStack() },
                        onShiftDate = viewModel::shiftNutritionDate,
                        onAnalyzePhoto = viewModel::analyzeFoodPhoto,
                        onRetryAnalysis = viewModel::retryLastFoodAnalysis,
                        onClearAnalysis = viewModel::clearFoodAnalysisState,
                        onUpdatePendingTitle = viewModel::updatePendingMealTitle,
                        onUpdatePendingType = viewModel::updatePendingMealType,
                        onUpdateDetectedItem = viewModel::updateDetectedItem,
                        onRemoveDetectedItem = viewModel::removeDetectedItem,
                        onAddDetectedItem = viewModel::addItemToPendingMeal,
                        onSavePendingMeal = { viewModel.savePendingAnalyzedMeal() },
                        onSaveManualMeal = viewModel::saveManualMealEntry,
                        onDeleteMeal = viewModel::deleteMealEntry,
                        onSaveGoals = viewModel::updateNutritionGoals,
                        onSaveApiKey = viewModel::saveGeminiApiKey,
                        onSaveModel = viewModel::saveGeminiModel,
                        onFetchModels = viewModel::fetchGeminiModels,
                    )
                }
            }

            // Isolated dock + thumbnail GL pause controller (never recomposes NavHost!)
            FloatingDockOverlay(
                navController = navController,
                pagerState = pagerState,
                viewModel = viewModel,
                onSelectTab = ::animateToTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }

        // Isolated global preload & update overlays (never recompose NavHost!)
        GlobalAppOverlays(viewModel = viewModel)
    }
}

@Composable
private fun FloatingDockOverlay(
    navController: androidx.navigation.NavHostController,
    pagerState: androidx.compose.foundation.pager.PagerState,
    viewModel: FitnessViewModel,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val isMainPagerActive = currentRoute == ROUTE_MAIN_PAGER || currentRoute == null
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()

    // Allow offscreen 3D thumbnail rendering only when actively viewing Library or Anatomy while idle
    val isThumbTabIdle = isMainPagerActive &&
        (pagerState.currentPage == BottomTab.LIBRARY.pageIndex ||
            pagerState.currentPage == BottomTab.ANATOMY.pageIndex) &&
        !pagerState.isScrollInProgress
    LaunchedEffect(isThumbTabIdle) {
        ExerciseThumbnailRenderer.setPaused(!isThumbTabIdle)
    }

    AnimatedVisibility(
        visible = isMainPagerActive,
        enter = slideInVertically(
            animationSpec = tween(240, easing = SmoothEaseOut),
            initialOffsetY = { it },
        ) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            targetOffsetY = { it },
        ) + fadeOut(animationSpec = tween(150)),
        modifier = modifier,
    ) {
        FloatingPillBottomBar(
            currentPage = pagerState.currentPage,
            pageOffsetFraction = pagerState.currentPageOffsetFraction,
            hasActiveWorkout = activeWorkout != null,
            onSelectTab = onSelectTab,
            onOpenAiCoach = { navController.navigate("ai_coach") },
            onQuickAction = {
                if (activeWorkout != null) {
                    navController.navigate("active_workout")
                } else {
                    viewModel.startEmptyWorkout()
                    navController.navigate("active_workout")
                }
            },
        )
    }
}

@Composable
private fun GlobalAppOverlays(viewModel: FitnessViewModel) {
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()

    var minSplashDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(850L)
        minSplashDone = true
    }
    val showPreload = !minSplashDone || catalogState is CatalogState.Loading

    LyangPreloadOverlay(
        visible = showPreload,
        statusText = when (val cs = catalogState) {
            is CatalogState.Ready -> "Sẵn sàng ${cs.exercises.size} bài tập 3D"
            else -> "Đang nạp thư viện 3D..."
        },
    )

    val available = updateState as? UpdateCheckState.UpdateAvailable
    if (showUpdateDialog && available != null && !showPreload) {
        UpdateAvailableDialog(
            currentSha = available.currentSha,
            release = available.release,
            onDismiss = viewModel::dismissUpdateDialog,
        )
    }
}

@Composable
private fun FloatingPillBottomBar(
    currentPage: Int,
    pageOffsetFraction: Float,
    hasActiveWorkout: Boolean,
    onSelectTab: (BottomTab) -> Unit,
    onOpenAiCoach: () -> Unit,
    onQuickAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val allTabs = remember { BottomTab.entries }

    val glassFill = if (isDark) DarkGlassFill else LightGlassFill
    val glassBorder = if (isDark) DarkGlassBorder else LightGlassBorder
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Live finger-tracked pill position across ALL 6 tabs (pages 0..5)!
    val stepPx = with(density) { (TabWidthDp + TabGapDp).toPx() }
    val continuousPage = (currentPage.toFloat() + pageOffsetFraction)
        .coerceIn(0f, (allTabs.size - 1).toFloat())

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Unified Flat-Glass Stadium Pill (all 6 tabs including Calories AI & Me!) — swipe + hold-and-drag
        var isDraggingPill by remember { mutableStateOf(false) }
        var dragTrackPos by remember { mutableFloatStateOf(continuousPage) }
        var settledDragTargetIdx by remember { mutableStateOf<Int?>(null) }
        var lastHapticIdx by remember { mutableIntStateOf(-1) }
        val innerPadPx = with(density) { CapsuleInnerPaddingDp.toPx() }
        val tabWidthPx = with(density) { TabWidthDp.toPx() }
        val maxIdx = (allTabs.size - 1).toFloat()

        // Release the drag lock once HorizontalPager reaches the dropped tab (or after a short safety timeout)
        LaunchedEffect(settledDragTargetIdx, currentPage, pageOffsetFraction) {
            val target = settledDragTargetIdx ?: return@LaunchedEffect
            if (currentPage == target && kotlin.math.abs(pageOffsetFraction) < 0.02f) {
                settledDragTargetIdx = null
            }
        }
        LaunchedEffect(settledDragTargetIdx) {
            if (settledDragTargetIdx != null) {
                delay(450L)
                settledDragTargetIdx = null
            }
        }

        val targetDropPos by animateFloatAsState(
            targetValue = settledDragTargetIdx?.toFloat() ?: dragTrackPos,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
            label = "pillDropSettle",
        )
        val displayTrackPos = when {
            isDraggingPill -> dragTrackPos
            settledDragTargetIdx != null -> targetDropPos
            else -> continuousPage
        }
        val activeHoveredIdx = when {
            isDraggingPill -> dragTrackPos.roundToInt().coerceIn(0, allTabs.lastIndex)
            settledDragTargetIdx != null -> settledDragTargetIdx!!
            else -> currentPage.coerceIn(0, allTabs.lastIndex)
        }
        val pillScaleX by animateFloatAsState(
            targetValue = if (isDraggingPill) 1.14f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "dragPillScaleX",
        )
        val pillScaleY by animateFloatAsState(
            targetValue = if (isDraggingPill) 1.12f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "dragPillScaleY",
        )
        val capsuleLiftScale by animateFloatAsState(
            targetValue = if (isDraggingPill) 1.03f else 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "capsuleLift",
        )

        Box(contentAlignment = Alignment.Center) {
            // Floating tab label tooltip bubble shown above the dragged pill
            androidx.compose.animation.AnimatedVisibility(
                visible = isDraggingPill && activeHoveredIdx in allTabs.indices,
                enter = fadeIn(tween(120)) + scaleIn(tween(160, easing = SmoothEaseOut), initialScale = 0.8f),
                exit = fadeOut(tween(140)) + scaleOut(tween(120), targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val centerOffset = (displayTrackPos - maxIdx / 2f) * stepPx
                        IntOffset(x = centerOffset.roundToInt(), y = with(density) { (-38).dp.roundToPx() })
                    },
            ) {
                val hoveredLabel = allTabs.getOrNull(activeHoveredIdx)?.label.orEmpty()
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xCC181D2A) else Color(0xE6FFFFFF),
                    border = BorderStroke(0.85.dp, if (isDark) DarkGlassBorder else LightGlassBorder),
                ) {
                    Text(
                        text = hoveredLabel,
                        color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = capsuleLiftScale
                        scaleY = capsuleLiftScale
                    }
                    .height(CapsuleHeightDp)
                    .clip(CircleShape)
                    .background(glassFill)
                    .border(
                        BorderStroke(
                            width = if (isDraggingPill) 1.dp else 0.85.dp,
                            color = if (isDraggingPill) CoralPrimary.copy(alpha = 0.55f) else glassBorder,
                        ),
                        CircleShape,
                    )
                    .pointerInput(allTabs.size) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                settledDragTargetIdx = null
                                isDraggingPill = true
                                val pos = ((startOffset.x - innerPadPx - tabWidthPx / 2f) / stepPx)
                                    .coerceIn(-0.08f, maxIdx + 0.08f)
                                dragTrackPos = pos
                                val idx = pos.roundToInt().coerceIn(0, allTabs.lastIndex)
                                lastHapticIdx = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                val targetIdx = dragTrackPos.roundToInt().coerceIn(0, allTabs.lastIndex)
                                settledDragTargetIdx = targetIdx
                                isDraggingPill = false
                                lastHapticIdx = -1
                                onSelectTab(allTabs[targetIdx])
                            },
                            onDragCancel = {
                                settledDragTargetIdx = null
                                isDraggingPill = false
                                lastHapticIdx = -1
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val pos = ((change.position.x - innerPadPx - tabWidthPx / 2f) / stepPx)
                                    .coerceIn(-0.08f, maxIdx + 0.08f)
                                dragTrackPos = pos
                                val idx = pos.roundToInt().coerceIn(0, allTabs.lastIndex)
                                if (idx != lastHapticIdx) {
                                    lastHapticIdx = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        )
                    }
                    .padding(CapsuleInnerPaddingDp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = displayTrackPos * stepPx
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                        .width(TabWidthDp)
                        .height(ActivePillHeightDp)
                        .clip(CircleShape)
                        .background(FlatAccentFill)
                        .border(BorderStroke(0.75.dp, AccentGlassBorder), CircleShape),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TabGapDp),
                ) {
                    allTabs.forEachIndexed { index, tab ->
                        val selected = index == activeHoveredIdx
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(140),
                            label = "tabTint_${tab.pageIndex}",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                selected && isDraggingPill -> 1.2f
                                selected -> 1.06f
                                else -> 1f
                            },
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "tabScale_${tab.pageIndex}",
                        )
                        val tabInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .width(TabWidthDp)
                                .height(ActivePillHeightDp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = null,
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelectTab(tab)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = tab.solarIcon(),
                                contentDescription = tab.label,
                                tint = iconTint,
                                secondaryTint = iconTint.copy(alpha = if (selected) 0.45f else 0.34f),
                                size = 20.dp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                            )
                        }
                    }
                }
            }
        }

        // Right Action Stack: AI Coach Glass Button directly above Quick Start '+' Button
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val aiInteraction = remember { MutableInteractionSource() }
            val aiPressed by aiInteraction.collectIsPressedAsState()
            val aiScale by animateFloatAsState(
                targetValue = if (aiPressed) 0.90f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "aiCoachScale",
            )
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .graphicsLayer {
                        scaleX = aiScale
                        scaleY = aiScale
                    }
                    .clip(SideDockShape)
                    .background(glassFill)
                    .border(BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.5f)), SideDockShape)
                    .clickable(
                        interactionSource = aiInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenAiCoach()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Lyang AI Coach",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(CircleShape),
                )
            }

            // Bottom: Flat-Glass Coral Circle (Quick Start / Resume Workout)
            val rightInteraction = remember { MutableInteractionSource() }
            val rightPressed by rightInteraction.collectIsPressedAsState()
            val rightScale by animateFloatAsState(
                targetValue = if (rightPressed) 0.90f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "rightScale",
            )
            Box(
                modifier = Modifier
                    .size(SideButtonSizeDp)
                    .graphicsLayer {
                        scaleX = rightScale
                        scaleY = rightScale
                    }
                    .clip(SideDockShape)
                    .background(FlatAccentFill)
                    .border(BorderStroke(0.85.dp, AccentGlassBorder), SideDockShape)
                    .clickable(
                        interactionSource = rightInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickAction()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = if (hasActiveWorkout) SolarIcons.PlayCircle else SolarIcons.AddCircle,
                    contentDescription = if (hasActiveWorkout) "Tiếp tục tập" else "Tập tự do",
                    tint = Color.White,
                    secondaryTint = Color.White.copy(alpha = 0.45f),
                    size = 22.dp,
                )
            }
        }
    }
}
