package com.lyang.fitness.ui.navigation

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.update.UpdateCheckState
import com.lyang.fitness.ui.components.LyangPreloadOverlay
import com.lyang.fitness.ui.components.UpdateAvailableDialog
import com.lyang.fitness.ui.icons.SolarDuotoneVector
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.screens.ActiveWorkoutScreen
import com.lyang.fitness.ui.screens.AnatomyScreen
import com.lyang.fitness.ui.screens.BodyStatsScreen
import com.lyang.fitness.ui.screens.ExerciseDetailScreen
import com.lyang.fitness.ui.screens.ExerciseLibraryScreen
import com.lyang.fitness.ui.screens.HistoryScreen
import com.lyang.fitness.ui.screens.NutritionScreen
import com.lyang.fitness.ui.screens.RoutineEditorScreen
import com.lyang.fitness.ui.screens.WorkoutScreen
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.viewmodel.FitnessViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Concentric rounded geometry for the shadowless gradient floating dock
private val SideDockShape = RoundedCornerShape(18.dp)
private val QuickActionGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFF963E), CoralPrimary, CoralDark),
)
private val ActivePillGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFF9338), CoralPrimary, Color(0xFFE85600)),
)
private val LightDockGradient = Brush.verticalGradient(
    colors = listOf(Color(0xF8FFFFFF), Color(0xF2EFEFF4)),
)
private val DarkDockGradient = Brush.verticalGradient(
    colors = listOf(Color(0xF2262B3A), Color(0xF2171A24)),
)
private val LightDockBorderGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFDCDCE4)),
)
private val DarkDockBorderGradient = Brush.verticalGradient(
    colors = listOf(Color(0x4DFFFFFF), Color(0x1AFFFFFF)),
)

private val TabWidthDp = 46.dp
private val TabGapDp = 2.dp
private val CapsuleInnerPaddingDp = 4.dp
private val CapsuleHeightDp = 48.dp
private val ActivePillHeightDp = 40.dp
private val SideButtonSizeDp = 52.dp

private val SmoothEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private const val ROUTE_MAIN_PAGER = "main_pager"

// Ordered left-to-right to match HorizontalPager pages & Floating Pill layout
private enum class BottomTab(val pageIndex: Int, val label: String) {
    BODY(0, "Cơ thể"),
    WORKOUT(1, "Tập luyện"),
    ANATOMY(2, "Giải phẫu"),
    LIBRARY(3, "Bài tập 3D"),
    HISTORY(4, "Lịch sử"),
}

private fun BottomTab.solarIcon(): SolarDuotoneVector = when (this) {
    BottomTab.WORKOUT -> SolarIcons.Home
    BottomTab.ANATOMY -> SolarIcons.Anatomy
    BottomTab.LIBRARY -> SolarIcons.Dumbbell
    BottomTab.HISTORY -> SolarIcons.Clock
    BottomTab.BODY -> SolarIcons.User
}

@Composable
fun LyangNavHost(viewModel: FitnessViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val scope = rememberCoroutineScope()

    // Non-ticking state flows only at top-level NavHost (zero 1Hz full-tree recompositions!)
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val bodyMetrics by viewModel.bodyMetrics.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val preferredSex by viewModel.preferredSex.collectAsStateWithLifecycle()
    val userAvatar by viewModel.userAvatar.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val meals by viewModel.meals.collectAsStateWithLifecycle()
    val nutritionGoals by viewModel.nutritionGoals.collectAsStateWithLifecycle()
    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
    val geminiModel by viewModel.geminiModel.collectAsStateWithLifecycle()
    val availableGeminiModels by viewModel.availableGeminiModels.collectAsStateWithLifecycle()
    val selectedNutritionDate by viewModel.selectedNutritionDate.collectAsStateWithLifecycle()
    val foodAnalysisState by viewModel.foodAnalysisState.collectAsStateWithLifecycle()

    val todayDateKey = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val todayCalories = remember(meals, todayDateKey) {
        meals.filter { it.dateKey == todayDateKey }.sumOf { it.totalCalories }
    }

    // HorizontalPager holds all 5 main tabs for silky 1:1 swipe & zero-recomposition tab slides
    val pagerState = rememberPagerState(
        initialPage = BottomTab.WORKOUT.pageIndex,
        pageCount = { BottomTab.entries.size },
    )

    // Branded Preload Overlay: shows smoothly until 3D catalog finishes loading (+ min 850ms)
    var minSplashDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(850L)
        minSplashDone = true
    }
    val showPreload = !minSplashDone || catalogState is CatalogState.Loading

    val isMainPagerActive = currentRoute == ROUTE_MAIN_PAGER || currentRoute == null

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
                    fadeIn(animationSpec = tween(220, easing = SmoothEaseOut)) +
                        scaleIn(
                            animationSpec = tween(260, easing = SmoothEaseOut),
                            initialScale = 0.94f,
                        )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetScale = 1.03f,
                        )
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(200, easing = SmoothEaseOut)) +
                        scaleIn(
                            animationSpec = tween(240, easing = SmoothEaseOut),
                            initialScale = 1.03f,
                        )
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetScale = 0.94f,
                        )
                },
            ) {
                composable(ROUTE_MAIN_PAGER) {
                    val records = remember(sessions) { viewModel.computeExerciseRecords() }

                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (page) {
                            BottomTab.BODY.pageIndex -> {
                                BodyStatsScreen(
                                    metrics = bodyMetrics,
                                    catalogState = catalogState,
                                    exerciseLibrary = viewModel.exerciseLibrary,
                                    preferredSex = preferredSex,
                                    isScreenActive = isMainPagerActive &&
                                        pagerState.currentPage == BottomTab.BODY.pageIndex,
                                    onChangeSex = viewModel::setPreferredSex,
                                    onAddMetric = viewModel::addBodyMetric,
                                    onDeleteMetric = viewModel::deleteBodyMetric,
                                    todayCalories = todayCalories,
                                    calorieGoal = nutritionGoals.calories,
                                    onOpenNutrition = { navController.navigate("nutrition") },
                                )
                            }

                            BottomTab.WORKOUT.pageIndex -> {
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
                                    onOpenNutrition = { navController.navigate("nutrition") },
                                )
                            }

                            BottomTab.ANATOMY.pageIndex -> {
                                AnatomyScreen(
                                    catalogState = catalogState,
                                    sessions = sessions,
                                    preferredSex = preferredSex,
                                    findExercise = viewModel::findExercise,
                                    onChangeSex = viewModel::setPreferredSex,
                                    onSelectExercise = { ex ->
                                        navController.navigate("exercise_detail/${ex.id}")
                                    },
                                    onOpenLibrary = { animateToTab(BottomTab.LIBRARY) },
                                )
                            }

                            BottomTab.LIBRARY.pageIndex -> {
                                ExerciseLibraryScreen(
                                    catalogState = catalogState,
                                    onSelectExercise = { ex ->
                                        navController.navigate("exercise_detail/${ex.id}")
                                    },
                                )
                            }

                            BottomTab.HISTORY.pageIndex -> {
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
                ) { entry ->
                    val id = entry.arguments?.getString("exerciseId").orEmpty()
                    val exercise = viewModel.findExercise(id)
                    if (exercise != null) {
                        ExerciseDetailScreen(
                            exercise = exercise,
                            library = viewModel.exerciseLibrary,
                            preferredSex = preferredSex,
                            routines = routines,
                            isScreenActive = currentRoute?.startsWith("exercise_detail") == true,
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
                    val existing = routines.firstOrNull { it.id == routineId }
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
                            animationSpec = tween(250, easing = SmoothEaseOut),
                            initialOffsetX = { it },
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(230, easing = SmoothEaseOut),
                            targetOffsetX = { it },
                        )
                    },
                ) {
                    val current = activeWorkout
                    if (current != null) {
                        ActiveWorkoutScreen(
                            workout = current,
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
                    route = "nutrition",
                ) {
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
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                FloatingPillBottomBar(
                    currentPage = pagerState.currentPage,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    hasActiveWorkout = activeWorkout != null,
                    onSelectTab = ::animateToTab,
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

        // Branded Preload Overlay on top of the entire window (including status bar)
        LyangPreloadOverlay(
            visible = showPreload,
            statusText = when (val cs = catalogState) {
                is CatalogState.Ready -> "Sẵn sàng ${cs.exercises.size} bài tập 3D"
                else -> "Đang nạp thư viện 3D..."
            },
        )

        // Automatic / Manual GitHub Release SHA Update Dialog
        val available = updateState as? UpdateCheckState.UpdateAvailable
        if (showUpdateDialog && available != null && !showPreload) {
            UpdateAvailableDialog(
                currentSha = available.currentSha,
                release = available.release,
                onDismiss = viewModel::dismissUpdateDialog,
            )
        }
    }
}

@Composable
private fun FloatingPillBottomBar(
    currentPage: Int,
    pageOffsetFraction: Float,
    hasActiveWorkout: Boolean,
    onSelectTab: (BottomTab) -> Unit,
    onQuickAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val bodySelected = currentPage == BottomTab.BODY.pageIndex
    val centerTabs = remember {
        listOf(BottomTab.WORKOUT, BottomTab.ANATOMY, BottomTab.LIBRARY, BottomTab.HISTORY)
    }

    val dockGradient = if (isDark) DarkDockGradient else LightDockGradient
    val dockBorderBrush = if (isDark) DarkDockBorderGradient else LightDockBorderGradient
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Live finger-tracked pill position across center tabs (pages 1..4 -> index 0..3)!
    val stepPx = with(density) { (TabWidthDp + TabGapDp).toPx() }
    val continuousPage = currentPage.toFloat() + pageOffsetFraction
    val centerTrackPos = (continuousPage - 1f).coerceIn(0f, (centerTabs.size - 1).toFloat())
    val indicatorAlpha = continuousPage.coerceIn(0f, 1f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left larger shadowless gradient squircle (Body / Profile — Page 0)
        val leftInteraction = remember { MutableInteractionSource() }
        val leftPressed by leftInteraction.collectIsPressedAsState()
        val leftScale by animateFloatAsState(
            targetValue = if (leftPressed) 0.92f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "leftScale",
        )
        val leftIconTint by animateColorAsState(
            targetValue = if (bodySelected) Color.White else MaterialTheme.colorScheme.onSurface,
            animationSpec = tween(200),
            label = "leftTint",
        )
        Box(
            modifier = Modifier
                .size(SideButtonSizeDp)
                .graphicsLayer {
                    scaleX = leftScale
                    scaleY = leftScale
                }
                .clip(SideDockShape)
                .background(if (bodySelected) QuickActionGradient else dockGradient)
                .then(
                    if (bodySelected) Modifier
                    else Modifier.border(BorderStroke(1.dp, dockBorderBrush), SideDockShape)
                )
                .clickable(
                    interactionSource = leftInteraction,
                    indication = null,
                    onClick = {
                        if (!bodySelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelectTab(BottomTab.BODY)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            SolarIcon(
                icon = BottomTab.BODY.solarIcon(),
                contentDescription = BottomTab.BODY.label,
                tint = leftIconTint,
                secondaryTint = leftIconTint.copy(alpha = if (bodySelected) 0.45f else 0.34f),
                size = 23.dp,
            )
        }

        // Center shadowless gradient stadium pill — supports swipe tracking AND hold-and-drag!
        var isDraggingPill by remember { mutableStateOf(false) }
        var dragTrackPos by remember { mutableFloatStateOf(centerTrackPos) }
        var lastHapticIdx by remember { mutableIntStateOf(-1) }
        val innerPadPx = with(density) { CapsuleInnerPaddingDp.toPx() }
        val tabWidthPx = with(density) { TabWidthDp.toPx() }
        val maxIdx = (centerTabs.size - 1).toFloat()

        val displayTrackPos = if (isDraggingPill) dragTrackPos else centerTrackPos
        val displayAlpha = if (isDraggingPill) 1f else indicatorAlpha
        val activeHoveredIdx = if (isDraggingPill) {
            dragTrackPos.roundToInt().coerceIn(0, centerTabs.lastIndex)
        } else {
            (currentPage - 1).coerceIn(-1, centerTabs.lastIndex)
        }
        val pillScaleX by animateFloatAsState(
            targetValue = if (isDraggingPill) 1.16f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "dragPillScaleX",
        )
        val pillScaleY by animateFloatAsState(
            targetValue = if (isDraggingPill) 1.14f else 1f,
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
                visible = isDraggingPill && activeHoveredIdx in centerTabs.indices,
                enter = fadeIn(tween(120)) + scaleIn(tween(160, easing = SmoothEaseOut), initialScale = 0.8f),
                exit = fadeOut(tween(140)) + scaleOut(tween(120), targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        val centerOffset = (displayTrackPos - maxIdx / 2f) * stepPx
                        IntOffset(x = centerOffset.roundToInt(), y = with(density) { (-38).dp.roundToPx() })
                    },
            ) {
                val hoveredLabel = centerTabs.getOrNull(activeHoveredIdx)?.label.orEmpty()
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xEE1F2432) else Color(0xEE111216),
                    border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = hoveredLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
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
                    .background(dockGradient)
                    .border(
                        BorderStroke(
                            width = if (isDraggingPill) 1.25.dp else 1.dp,
                            brush = if (isDraggingPill) QuickActionGradient else dockBorderBrush,
                        ),
                        CircleShape,
                    )
                    .pointerInput(centerTabs.size) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDraggingPill = true
                                val pos = ((startOffset.x - innerPadPx - tabWidthPx / 2f) / stepPx)
                                    .coerceIn(-0.08f, maxIdx + 0.08f)
                                dragTrackPos = pos
                                val idx = pos.roundToInt().coerceIn(0, centerTabs.lastIndex)
                                lastHapticIdx = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                val targetIdx = dragTrackPos.roundToInt().coerceIn(0, centerTabs.lastIndex)
                                isDraggingPill = false
                                lastHapticIdx = -1
                                onSelectTab(centerTabs[targetIdx])
                            },
                            onDragCancel = {
                                isDraggingPill = false
                                lastHapticIdx = -1
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val pos = ((change.position.x - innerPadPx - tabWidthPx / 2f) / stepPx)
                                    .coerceIn(-0.08f, maxIdx + 0.08f)
                                dragTrackPos = pos
                                val idx = pos.roundToInt().coerceIn(0, centerTabs.lastIndex)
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
                            alpha = displayAlpha
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                        .width(TabWidthDp)
                        .height(ActivePillHeightDp)
                        .clip(CircleShape)
                        .background(ActivePillGradient)
                        .then(
                            if (isDraggingPill) {
                                Modifier.border(BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)), CircleShape)
                            } else {
                                Modifier
                            }
                        ),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TabGapDp),
                ) {
                    centerTabs.forEachIndexed { index, tab ->
                        val selected = if (isDraggingPill) {
                            index == activeHoveredIdx
                        } else {
                            currentPage == tab.pageIndex
                        }
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(140),
                            label = "tabTint_${tab.pageIndex}",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                selected && isDraggingPill -> 1.22f
                                selected -> 1.08f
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
                                size = 21.dp,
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

        // Right larger shadowless luminous orange gradient squircle (Quick Start / Resume)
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
                .background(QuickActionGradient)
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
                size = 24.dp,
            )
        }
    }
}
