package com.lyang.fitness.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talktofit.exerciseplayer.Exercise
import com.lyang.fitness.BuildConfig
import com.lyang.fitness.R
import com.lyang.fitness.data.update.UpdateCheckState
import com.lyang.fitness.data.model.ActiveWorkoutState
import com.lyang.fitness.data.model.BodyMetric
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.data.workout.ProTrainingPlansRepository
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.ProPlansEntryCard
import com.lyang.fitness.ui.components.ProTrainingPlansSheet
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.proPlanBackgroundRes
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.icons.SolarDuotoneVector
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.InkBlack
import com.lyang.fitness.ui.theme.SolarAccentTint
import com.lyang.fitness.ui.theme.SolarOrangeLight
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

// Hoisted shapes & brushes to avoid per-frame / per-recomposition allocations
private val PillShape = RoundedCornerShape(50)
private val CardShape26 = RoundedCornerShape(26.dp)
private val CardShape22 = RoundedCornerShape(22.dp)
private val TileShape16 = RoundedCornerShape(16.dp)
private val DialogShape24 = RoundedCornerShape(24.dp)

private val AvatarGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(SolarOrangeLight, CoralPrimary),
    )
private val TodayFlameGradient: Brush
    get() = Brush.verticalGradient(
        colors = listOf(SolarOrangeLight, CoralPrimary),
    )
private val OrbGradient: Brush
    get() = Brush.radialGradient(
        colors = listOf(SolarOrangeLight, CoralPrimary, CoralDark),
    )
private val TileBgPalette: List<Color>
    get() = listOf(
        SolarOrangeSoft,
        Color(0xFFEAF2FF),
        Color(0xFFE9F8F1),
        Color(0xFFF3ECFF),
    )
private val TileTintPalette: List<Color>
    get() = listOf(
        CoralPrimary,
        Color(0xFF2563EB),
        Color(0xFF059669),
        Color(0xFF7C3AED),
    )

@Immutable
private data class WeekDayStatus(
    val label: String,
    val isToday: Boolean,
    val completed: Boolean,
    val minutes: Int,
)

@Immutable
private data class DashboardSnapshot(
    val weekDays: List<WeekDayStatus>,
    val streakDays: Int,
    val weeklySessionsCount: Int,
    val weeklyMinutes: Int,
    val weeklyVolumeKg: Double,
    val todayCompleted: Boolean,
)

@Immutable
private data class ExerciseTileUi(
    val id: String,
    val name: String,
    val badge: String,
)

private sealed interface RoutineListEntry {
    val key: String
    data class Single(val routine: Routine) : RoutineListEntry {
        override val key: String = "single_${routine.id}"
    }
    data class PlanGroup(
        val planTitle: String,
        val routines: List<Routine>,
    ) : RoutineListEntry {
        override val key: String = "plan_$planTitle"
    }
}

private fun groupRoutinesForDisplay(routines: List<Routine>): List<RoutineListEntry> {
    val knownPlanTitles = ProTrainingPlansRepository.plans.map { it.title }.toSet()
    val prefixCounts = routines
        .mapNotNull { it.description.substringBefore(" • ", missingDelimiterValue = "").trim().ifEmpty { null } }
        .groupingBy { it }
        .eachCount()

    fun extractPlanTitle(r: Routine): String? {
        val prefix = r.description.substringBefore(" • ", missingDelimiterValue = "").trim()
        return if (prefix.isNotEmpty() && (prefix in knownPlanTitles || (prefixCounts[prefix] ?: 0) >= 2)) {
            prefix
        } else {
            null
        }
    }

    val groupedByPlan = LinkedHashMap<String, MutableList<Routine>>()
    val order = mutableListOf<Any>() // String (planTitle) or Routine

    for (r in routines) {
        val planTitle = extractPlanTitle(r)
        if (planTitle != null) {
            val list = groupedByPlan[planTitle]
            if (list == null) {
                groupedByPlan[planTitle] = mutableListOf(r)
                order.add(planTitle)
            } else {
                list.add(r)
            }
        } else {
            order.add(r)
        }
    }

    return order.map { item ->
        when (item) {
            is String -> {
                val list = groupedByPlan[item]!!
                RoutineListEntry.PlanGroup(planTitle = item, routines = list)
            }
            is Routine -> RoutineListEntry.Single(item)
            else -> error("Unexpected entry")
        }
    }
}

@Composable
fun WorkoutScreen(
    routines: List<Routine>,
    sessions: List<WorkoutSession>,
    bodyMetrics: List<BodyMetric>,
    catalogState: CatalogState,
    activeWorkout: ActiveWorkoutState?,
    elapsedSecondsFlow: StateFlow<Long>,
    userAvatar: Bitmap?,
    updateState: UpdateCheckState,
    findExercise: (String) -> Exercise?,
    onUpdateAvatar: (Uri) -> Unit,
    onClearAvatar: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onStartEmpty: () -> Unit,
    onResumeActive: () -> Unit,
    onStartRoutine: (Routine) -> Unit,
    onCreateRoutine: () -> Unit,
    onSaveRoutine: (Routine) -> Unit = {},
    onEditRoutine: (Routine) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    onOpenBodyStats: () -> Unit,
    onOpenHistory: () -> Unit,
    todayCalories: Int = 0,
    calorieGoal: Int = 2000,
    onOpenNutrition: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    var pendingDelete by remember { mutableStateOf<Routine?>(null) }
    var pendingDeletePlan by remember { mutableStateOf<RoutineListEntry.PlanGroup?>(null) }
    var showWeeklySummary by remember { mutableStateOf(false) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var showProPlansSheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUpdateAvatar(uri)
            showAvatarSheet = false
        }
    }

    val snapshot = remember(sessions) { computeDashboardSnapshot(sessions) }
    val routineEntries = remember(routines) { groupRoutinesForDisplay(routines) }
    val latestMetric = bodyMetrics.firstOrNull()
    val featuredRoutine = routines.firstOrNull()
    val lastSession = sessions.firstOrNull()
    val catalogCount = (catalogState as? CatalogState.Ready)?.exercises?.size
    val fallbackCatalogTiles = remember(catalogState) {
        (catalogState as? CatalogState.Ready)
            ?.exercises
            ?.take(4)
            ?.map { ExerciseTileUi(it.id, it.name, "3D") }
            ?: emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.DASHBOARD)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // 1. Top Header
        item(key = "header", contentType = "header") {
            DashboardHeader(
                userAvatar = userAvatar,
                hasActivityToday = snapshot.todayCompleted,
                streakDays = snapshot.streakDays,
                onAvatarClick = { showAvatarSheet = true },
                onBellClick = { showWeeklySummary = true },
                onSettingsClick = onOpenSettings,
            )
        }

        // 2. Weekly Streak Strip (100% real sessions data)
        item(key = "weekly_strip", contentType = "weekly_strip") {
            WeeklyActivityStrip(days = snapshot.weekDays)
        }

        // 3. Pill Search Bar -> 3D Exercise Library (shows real catalog count)
        item(key = "search_pill", contentType = "search_pill") {
            QuickSearchPillBar(
                catalogCount = catalogCount,
                onClick = onOpenLibrary,
            )
        }

        // 4. Hero Plan Card (real featured routine or first-time setup)
        item(key = "hero_card", contentType = "hero_card") {
            HeroCoachCard(
                featuredRoutine = featuredRoutine,
                weeklySessions = snapshot.weeklySessionsCount,
                onPrimaryAction = {
                    if (featuredRoutine != null) {
                        onStartRoutine(featuredRoutine)
                    } else {
                        onCreateRoutine()
                    }
                },
            )
        }

        // 5. Real Bento Stats Strip (Streak / Weekly Volume / Latest Weight)
        item(key = "real_stats", contentType = "real_stats") {
            RealMetricsStrip(
                streakDays = snapshot.streakDays,
                todayCompleted = snapshot.todayCompleted,
                weeklyVolumeKg = snapshot.weeklyVolumeKg,
                latestMetric = latestMetric,
                onHistoryClick = onOpenHistory,
                onBodyClick = onOpenBodyStats,
            )
        }

        // 5b. Nutrition & AI Food Calorie Scanner Entry Card
        item(key = "nutrition_card", contentType = "nutrition_card") {
            com.lyang.fitness.ui.components.CalorieScannerEntryCard(
                todayCalories = todayCalories,
                calorieGoal = calorieGoal,
                onClick = onOpenNutrition,
            )
        }

        // 6. Ongoing / Next Workout Card (isolated live timer — zero full-screen recomposition)
        item(key = "ongoing_card", contentType = "ongoing_card") {
            OngoingWorkoutCard(
                activeWorkout = activeWorkout,
                elapsedSecondsFlow = elapsedSecondsFlow,
                fallbackRoutine = featuredRoutine,
                lastSession = lastSession,
                fallbackCatalogTiles = fallbackCatalogTiles,
                findExercise = findExercise,
                onActionClick = {
                    when {
                        activeWorkout != null -> onResumeActive()
                        featuredRoutine != null -> onStartRoutine(featuredRoutine)
                        else -> onStartEmpty()
                    }
                },
                onExerciseClick = onOpenExerciseDetail,
            )
        }

        // 6b. Pro Training Plans Entry Card
        item(key = "pro_plans_entry", contentType = "pro_plans") {
            ProPlansEntryCard(onClick = { showProPlansSheet = true })
        }

        // 7. Routines Section Header
        item(key = "routines_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("Lịch tập ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append("của bạn")
                        }
                        if (routineEntries.isNotEmpty()) {
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                )
                            ) {
                                append(" (${routineEntries.size})")
                            }
                        }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Surface(
                    onClick = onCreateRoutine,
                    shape = PillShape,
                    color = SolarOrangeSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SolarIcon(
                            icon = SolarIcons.AddCircle,
                            contentDescription = null,
                            tint = CoralPrimary,
                            size = 16.dp,
                        )
                        Text(
                            text = "Tạo mới",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralPrimary,
                        )
                    }
                }
            }
        }

        if (routineEntries.isEmpty()) {
            item(key = "empty_routines", contentType = "empty_routines") {
                EmptyRoutinesCard(
                    onCreateRoutine = onCreateRoutine,
                    onStartEmpty = onStartEmpty,
                )
            }
        } else {
            items(
                items = routineEntries,
                key = { it.key },
                contentType = { if (it is RoutineListEntry.PlanGroup) "plan_group_card" else "routine_card" },
            ) { entry ->
                when (entry) {
                    is RoutineListEntry.PlanGroup -> {
                        GroupedPlanRoutineCard(
                            planTitle = entry.planTitle,
                            routines = entry.routines,
                            onStartDay = onStartRoutine,
                            onEditDay = onEditRoutine,
                            onDeletePlan = { pendingDeletePlan = entry },
                            modifier = Modifier.animateItem(),
                        )
                    }

                    is RoutineListEntry.Single -> {
                        val routine = entry.routine
                        val avgMinutes = remember(sessions, routine.id) {
                            val matched = sessions.filter { it.routineId == routine.id }
                            if (matched.isEmpty()) null
                            else (matched.map { it.durationSeconds }.average() / 60.0).toInt().coerceAtLeast(1)
                        }
                        StyledRoutineCard(
                            routine = routine,
                            avgMinutes = avgMinutes,
                            findExercise = findExercise,
                            onStart = { onStartRoutine(routine) },
                            onEdit = { onEditRoutine(routine) },
                            onDelete = { pendingDelete = routine },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
    }

    if (showProPlansSheet) {
        val allExercises = (catalogState as? CatalogState.Ready)?.exercises.orEmpty()
        ProTrainingPlansSheet(
            allExercises = allExercises,
            onStartDay = { routine ->
                showProPlansSheet = false
                onStartRoutine(routine)
            },
            onSavePlanRoutines = { planRoutines ->
                planRoutines.forEach(onSaveRoutine)
                showProPlansSheet = false
            },
            onDismiss = { showProPlansSheet = false },
        )
    }

    pendingDeletePlan?.let { group ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlan = null },
            title = { Text("Xoá giáo án?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Xoá toàn bộ giáo án \"${group.planTitle}\" (${group.routines.size} buổi) khỏi danh sách lịch tập?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        group.routines.forEach { onDeleteRoutine(it.id) }
                        pendingDeletePlan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Xoá tất cả", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlan = null }) { Text("Huỷ") }
            },
        )
    }

    if (showAvatarSheet) {
        AvatarPickerDialog(
            userAvatar = userAvatar,
            updateState = updateState,
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onResetDefault = {
                onClearAvatar()
                showAvatarSheet = false
            },
            onOpenBodyStats = {
                showAvatarSheet = false
                onOpenBodyStats()
            },
            onCheckForUpdates = onCheckForUpdates,
            onDismiss = { showAvatarSheet = false },
        )
    }

    if (showWeeklySummary) {
        WeeklySummaryDialog(
            snapshot = snapshot,
            latestMetric = latestMetric,
            onDismiss = { showWeeklySummary = false },
            onOpenHistory = {
                showWeeklySummary = false
                onOpenHistory()
            },
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = DialogShape24,
            title = { Text("Xoá lịch tập?", fontWeight = FontWeight.Bold) },
            text = { Text("Bạn có chắc muốn xoá \"${target.name}\"? Lịch sử các buổi đã tập vẫn được giữ lại.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutine(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Xoá", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Huỷ")
                }
            },
        )
    }
}

@Composable
private fun WeeklySummaryDialog(
    snapshot: DashboardSnapshot,
    latestMetric: BodyMetric?,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val weekRangeLabel = remember {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val end = start.plusDays(6)
        String.format(
            Locale.US,
            "%02d/%02d – %02d/%02d",
            start.dayOfMonth,
            start.monthValue,
            end.dayOfMonth,
            end.monthValue,
        )
    }

    val volumeNumber = remember(snapshot.weeklyVolumeKg) {
        if (snapshot.weeklyVolumeKg >= 1000.0) {
            String.format(Locale.US, "%.1f", snapshot.weeklyVolumeKg / 1000.0)
        } else {
            snapshot.weeklyVolumeKg.toLong().toString()
        }
    }
    val volumeUnit = if (snapshot.weeklyVolumeKg >= 1000.0) "tấn" else "kg"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SolarOrangeSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Chart,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 22.dp,
                            )
                        }
                        Column {
                            Text(
                                text = "Tổng kết tuần này",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = weekRangeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // 7-day completion strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Tiến độ trong tuần",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${snapshot.weeklySessionsCount} / 7 ngày",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CoralPrimary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            snapshot.weekDays.forEach { day ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(PillShape)
                                            .background(
                                                when {
                                                    day.completed -> CoralPrimary
                                                    day.isToday -> CoralPrimary.copy(alpha = 0.28f)
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                                }
                                            ),
                                    )
                                    Text(
                                        text = day.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (day.isToday || day.completed) FontWeight.Bold else FontWeight.Normal,
                                        color = if (day.isToday || day.completed) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 2x2 Engraved Bento Grid (100% real data)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryEngravedTile(
                            icon = SolarIcons.Fire,
                            accent = CoralPrimary,
                            label = "Chuỗi liên tiếp",
                            value = "${snapshot.streakDays}",
                            unit = "ngày",
                            modifier = Modifier.weight(1f),
                        )
                        SummaryEngravedTile(
                            icon = SolarIcons.Stopwatch,
                            accent = Color(0xFF7C3AED),
                            label = "Tổng thời gian",
                            value = "${snapshot.weeklyMinutes}",
                            unit = "phút",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryEngravedTile(
                            icon = SolarIcons.Dumbbell,
                            accent = Color(0xFF2563EB),
                            label = "Khối lượng tuần",
                            value = volumeNumber,
                            unit = volumeUnit,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryEngravedTile(
                            icon = SolarIcons.Scale,
                            accent = Color(0xFF059669),
                            label = "Cân nặng gần nhất",
                            value = latestMetric?.let { formatCleanDecimal(it.weightKg) } ?: "—",
                            unit = if (latestMetric != null) "kg" else "",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Footer actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = onOpenHistory,
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Xem lịch sử",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Đóng",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryEngravedTile(
    icon: SolarDuotoneVector,
    accent: Color,
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier.height(82.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp)),
        ) {
            SolarIcon(
                icon = icon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.14f),
                secondaryTint = accent.copy(alpha = 0.06f),
                size = 48.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 10.dp)
                    .graphicsLayer { rotationZ = -10f },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = onSurface,
                            )
                        ) {
                            append(value)
                        }
                        if (unit.isNotEmpty()) {
                            withStyle(
                                SpanStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = muted,
                                )
                            ) {
                                append(" $unit")
                            }
                        }
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AvatarPickerDialog(
    userAvatar: Bitmap?,
    updateState: UpdateCheckState,
    onPickPhoto: () -> Unit,
    onResetDefault: () -> Unit,
    onOpenBodyStats: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Ảnh đại diện",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Large circular preview
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .border(2.dp, CoralPrimary.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (userAvatar != null) {
                        Image(
                            bitmap = userAvatar.asImageBitmap(),
                            contentDescription = "Avatar hiện tại",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.avatar_default),
                            contentDescription = "Avatar mặc định",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Button(
                    onClick = onPickPhoto,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralPrimary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .pressScale(0.96f),
                ) {
                    Text(
                        text = "Chọn ảnh từ thư viện",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (userAvatar != null) {
                        Surface(
                            onClick = onResetDefault,
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Dùng mặc định",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenBodyStats,
                        shape = PillShape,
                        color = SolarOrangeSoft,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Chỉ số cơ thể",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                            )
                        }
                    }
                }

                // App Version + Manual Check for Updates (GitHub Release SHA)
                val statusText = when (updateState) {
                    is UpdateCheckState.Checking -> "Đang kiểm tra bản mới trên GitHub..."
                    is UpdateCheckState.UpToDate -> {
                        val tagSuffix = updateState.latestTag?.let { " ($it)" } ?: ""
                        "Đã là bản mới nhất$tagSuffix ✓"
                    }
                    is UpdateCheckState.UpdateAvailable ->
                        "Có bản mới ${updateState.release.tagName} (${updateState.release.shortSha})"
                    is UpdateCheckState.Error -> updateState.message
                    is UpdateCheckState.Idle ->
                        "Phiên bản v${BuildConfig.VERSION_NAME} • ${BuildConfig.GIT_SHA.take(7)}"
                }
                val statusColor = when (updateState) {
                    is UpdateCheckState.UpdateAvailable -> CoralPrimary
                    is UpdateCheckState.Error -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    onClick = {
                        if (updateState !is UpdateCheckState.Checking) {
                            onCheckForUpdates()
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(0.97f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Kiểm tra cập nhật",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        SolarIcon(
                            icon = SolarIcons.Stars,
                            contentDescription = null,
                            tint = CoralPrimary,
                            size = 18.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    userAvatar: Bitmap?,
    hasActivityToday: Boolean,
    streakDays: Int,
    onAvatarClick: () -> Unit,
    onBellClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Chào buổi sáng"
            hour < 18 -> "Chào buổi chiều"
            else -> "Chào buổi tối"
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .clickable(onClick = onAvatarClick)
                .padding(end = 8.dp),
        ) {
            if (userAvatar != null) {
                Image(
                    bitmap = userAvatar.asImageBitmap(),
                    contentDescription = "Đổi ảnh đại diện",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, CoralPrimary.copy(alpha = 0.55f), CircleShape),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.avatar_default),
                    contentDescription = "Đổi ảnh đại diện",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "LyangFitness",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (streakDays > 0) {
                        Surface(
                            shape = PillShape,
                            color = SolarOrangeSoft,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                SolarIcon(
                                    icon = SolarIcons.Fire,
                                    contentDescription = null,
                                    tint = CoralPrimary,
                                    size = 12.dp,
                                )
                                Text(
                                    text = "$streakDays",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .pressScale(0.92f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onBellClick),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = SolarIcons.Bell,
                    contentDescription = "Tổng kết tuần",
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 21.dp,
                )
                if (hasActivityToday) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 9.dp, end = 9.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(CoralPrimary),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .pressScale(0.92f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Cài đặt",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun WeeklyActivityStrip(days: List<WeekDayStatus>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEach { day ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (day.isToday) MaterialTheme.colorScheme.surfaceVariant
                            else Color.Transparent
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = day.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (day.isToday) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                when {
                    day.isToday -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .border(1.5.dp, CoralPrimary, CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(TodayFlameGradient),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Fire,
                                contentDescription = "Hôm nay",
                                tint = Color.White,
                                secondaryTint = Color.White.copy(alpha = 0.45f),
                                size = 19.dp,
                            )
                        }
                    }

                    day.completed -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .border(1.5.dp, InkBlack, CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(InkBlack),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.CheckRead,
                                contentDescription = "Hoàn thành",
                                tint = Color.White,
                                secondaryTint = Color.White.copy(alpha = 0.55f),
                                size = 18.dp,
                            )
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                }

                // Strictly real minutes (never fake 30m)
                Text(
                    text = if (day.minutes > 0) "${day.minutes}m" else "—",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (day.minutes > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (day.minutes > 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickSearchPillBar(
    catalogCount: Int?,
    onClick: () -> Unit,
) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val promptText = remember(catalogCount, onSurfaceColor) {
        buildAnnotatedString {
            append("Khám phá ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = onSurfaceColor)) {
                append(if (catalogCount != null) "$catalogCount bài tập 3D" else "thư viện 3D")
            }
            append(" & nhóm cơ...")
        }
    }

    Surface(
        onClick = onClick,
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(OrbGradient),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = SolarIcons.Stars,
                    contentDescription = null,
                    tint = Color.White,
                    secondaryTint = Color.White.copy(alpha = 0.5f),
                    size = 20.dp,
                )
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text = promptText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = SolarIcons.Search,
                    contentDescription = "Tìm bài tập",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 18.dp,
                )
            }
        }
    }
}

@Composable
private fun HeroCoachCard(
    featuredRoutine: Routine?,
    weeklySessions: Int,
    onPrimaryAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(192.dp)
            .pressScale(0.975f)
            .clip(CardShape26)
            .clickable(onClick = onPrimaryAction),
    ) {
        // Minimal editorial vector illustration
        Image(
            painter = painterResource(id = R.drawable.illus_hero_plan),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Clean left-side readability scrim (cached on GPU)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scrim = Brush.horizontalGradient(
                        0.0f to Color(0xCC0B101A),
                        0.58f to Color(0x550B101A),
                        1.0f to Color.Transparent,
                    )
                    onDrawBehind { drawRect(brush = scrim) }
                },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = PillShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SolarIcon(
                            icon = SolarIcons.Stars,
                            contentDescription = null,
                            tint = Color.White,
                            secondaryTint = Color.White.copy(alpha = 0.5f),
                            size = 14.dp,
                        )
                        Text(
                            text = if (featuredRoutine != null) "Kế hoạch đề xuất" else "Lyang Coach",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                if (weeklySessions > 0) {
                    Surface(
                        shape = PillShape,
                        color = Color.Black.copy(alpha = 0.34f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                    ) {
                        Text(
                            text = "$weeklySessions buổi tuần này",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Text(
                text = if (featuredRoutine != null) {
                    featuredRoutine.name
                } else {
                    "Thiết lập lịch tập riêng cho bạn"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                lineHeight = 26.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.68f),
            )

            val haptic = LocalHapticFeedback.current
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPrimaryAction()
                },
                shape = PillShape,
                color = CoralPrimary.copy(alpha = 0.94f),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .height(40.dp)
                    .pressScale(0.94f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SolarIcon(
                        icon = SolarIcons.PlayCircle,
                        contentDescription = null,
                        tint = Color.White,
                        size = 16.dp,
                    )
                    Text(
                        text = if (featuredRoutine != null) {
                            "Tập ngay • ${featuredRoutine.exercises.size} bài"
                        } else {
                            "Tạo lịch tập đầu tiên"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun RealMetricsStrip(
    streakDays: Int,
    todayCompleted: Boolean,
    weeklyVolumeKg: Double,
    latestMetric: BodyMetric?,
    onHistoryClick: () -> Unit,
    onBodyClick: () -> Unit,
) {
    val volumeNumber = remember(weeklyVolumeKg) {
        when {
            weeklyVolumeKg >= 1000.0 -> String.format(Locale.US, "%.1f", weeklyVolumeKg / 1000.0)
            else -> weeklyVolumeKg.toLong().toString()
        }
    }
    val volumeUnit = if (weeklyVolumeKg >= 1000.0) "tấn" else "kg"

    val weightNumber = remember(latestMetric) {
        latestMetric?.let { formatCleanDecimal(it.weightKg) } ?: "—"
    }
    val weightUnit = if (latestMetric != null) "kg" else ""
    val weightCaption = remember(latestMetric) {
        val bmi = latestMetric?.bmi
        when {
            bmi != null -> "BMI ${formatCleanDecimal(bmi)}"
            latestMetric != null -> "Cân nặng"
            else -> "Thêm chỉ số"
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MetricBentoCard(
            icon = SolarIcons.Fire,
            accentColor = CoralPrimary,
            primaryValue = streakDays.toString(),
            unit = "ngày",
            label = if (todayCompleted) "Hôm nay ✓" else "Chuỗi tập",
            highlightLabel = todayCompleted,
            onClick = onHistoryClick,
            modifier = Modifier.weight(1f),
        )
        MetricBentoCard(
            icon = SolarIcons.Chart,
            accentColor = Color(0xFF2563EB),
            primaryValue = volumeNumber,
            unit = volumeUnit,
            label = "Tạ tuần này",
            highlightLabel = false,
            onClick = onHistoryClick,
            modifier = Modifier.weight(1f),
        )
        MetricBentoCard(
            icon = SolarIcons.Scale,
            accentColor = Color(0xFF059669),
            primaryValue = weightNumber,
            unit = weightUnit,
            label = weightCaption,
            highlightLabel = latestMetric == null,
            onClick = onBodyClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricBentoCard(
    icon: SolarDuotoneVector,
    accentColor: Color,
    primaryValue: String,
    unit: String,
    label: String,
    highlightLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = CardShape22,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .height(92.dp)
            .pressScale(0.96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CardShape22),
        ) {
            // Engraved watermark Solar Duotone icon tucked into the bottom-right corner
            SolarIcon(
                icon = icon,
                contentDescription = null,
                tint = accentColor.copy(alpha = 0.14f),
                secondaryTint = accentColor.copy(alpha = 0.07f),
                size = 56.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 12.dp)
                    .graphicsLayer { rotationZ = -10f },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (highlightLabel) FontWeight.Bold else FontWeight.Medium,
                    color = if (highlightLabel) accentColor else muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = onSurface,
                            )
                        ) {
                            append(primaryValue)
                        }
                        if (unit.isNotEmpty()) {
                            withStyle(
                                SpanStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = muted,
                                )
                            ) {
                                append(" $unit")
                            }
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OngoingWorkoutCard(
    activeWorkout: ActiveWorkoutState?,
    elapsedSecondsFlow: StateFlow<Long>,
    fallbackRoutine: Routine?,
    lastSession: WorkoutSession?,
    fallbackCatalogTiles: List<ExerciseTileUi>,
    findExercise: (String) -> Exercise?,
    onActionClick: () -> Unit,
    onExerciseClick: (String) -> Unit,
) {
    val previewExercises: List<ExerciseTileUi> = remember(activeWorkout, fallbackRoutine, lastSession, fallbackCatalogTiles) {
        when {
            activeWorkout != null && activeWorkout.exercises.isNotEmpty() ->
                activeWorkout.exercises.take(4).map {
                    ExerciseTileUi(
                        id = it.exerciseId,
                        name = it.exerciseName,
                        badge = "${it.sets.count { s -> s.completed }}/${it.sets.size}",
                    )
                }
            fallbackRoutine != null && fallbackRoutine.exercises.isNotEmpty() ->
                fallbackRoutine.exercises.take(4).map {
                    ExerciseTileUi(
                        id = it.exerciseId,
                        name = it.exerciseName,
                        badge = "${it.targetSets}×${it.targetReps}",
                    )
                }
            lastSession != null && lastSession.sets.isNotEmpty() ->
                lastSession.sets
                    .groupBy { it.exerciseId }
                    .entries
                    .take(4)
                    .map { (exId, exSets) ->
                        ExerciseTileUi(
                            id = exId,
                            name = exSets.first().exerciseName,
                            badge = "${exSets.size} set",
                        )
                    }
            else -> fallbackCatalogTiles
        }
    }

    val muscleSummary = remember(previewExercises, activeWorkout, fallbackRoutine, lastSession) {
        val muscles = previewExercises
            .mapNotNull { findExercise(it.id) }
            .flatMap { ex -> ex.muscles.sortedByDescending { it.share }.take(2).map { it.name } }
            .distinct()
            .take(3)
            .map { ExerciseCatalogRepository.muscleLabelVi(it) }
        when {
            muscles.isNotEmpty() -> muscles.joinToString(" • ")
            activeWorkout != null -> "${activeWorkout.completedSetsCount} set đã hoàn thành"
            fallbackRoutine != null && fallbackRoutine.description.isNotBlank() -> fallbackRoutine.description
            lastSession != null -> "Khối lượng: ${formatVolumeKg(lastSession.totalVolume)}"
            else -> "Ghi nhận mức tạ & số lần lặp thực tế"
        }
    }

    if (activeWorkout != null) {
        // LIVE SESSION HERO CARD — Dark Solar Studio HUD style
        val totalSets = remember(activeWorkout.exercises) {
            activeWorkout.exercises.sumOf { it.sets.size }
        }
        val completedSets = activeWorkout.completedSetsCount
        val progress = if (totalSets > 0) (completedSets.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f) else 0f
        val volumeText = remember(activeWorkout.totalVolume) {
            NumberFormat.getIntegerInstance(Locale.US).format(activeWorkout.totalVolume.toLong())
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(0.985f)
                .clip(CardShape26)
                .drawWithCache {
                    val bg = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0E131F),
                            Color(0xFF182236),
                            Color(0xFF22304A),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    val glow = Brush.radialGradient(
                        colors = listOf(CoralPrimary.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.16f),
                        radius = size.width * 0.6f,
                    )
                    onDrawBehind {
                        drawRect(brush = bg)
                        drawRect(brush = glow)
                    }
                }
                .clickable(onClick = onActionClick)
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Top Row: Live badge + Workout Title + Flat Coral Continue Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(CoralPrimary),
                            )
                            Text(
                                text = "ĐANG TẬP LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Bold,
                                color = SolarAccentTint,
                            )
                        }
                        Text(
                            text = activeWorkout.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Surface(
                        onClick = onActionClick,
                        shape = PillShape,
                        color = CoralPrimary.copy(alpha = 0.92f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier.pressScale(0.93f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            SolarIcon(
                                icon = SolarIcons.PlayCircle,
                                contentDescription = null,
                                tint = Color.White,
                                size = 15.dp,
                            )
                            Text(
                                text = "Tiếp tục",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }

                // Middle Row: Digital Timer + Live Set & Volume Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LiveElapsedMetricText(elapsedSecondsFlow = elapsedSecondsFlow)

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (totalSets > 0) "$completedSets/$totalSets" else "$completedSets",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = "SET",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = volumeText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = "KG TẠ",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                        }
                    }
                }

                // Sleek Completion Progress Bar
                if (totalSets > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(PillShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(5.dp)
                                .clip(PillShape)
                                .background(
                                    Brush.horizontalGradient(listOf(SolarOrangeLight, CoralPrimary))
                                ),
                        )
                    }
                }

                // Bottom Quick Exercise Progress Chips (2x2 clean horizontal pills)
                if (previewExercises.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        previewExercises.chunked(2).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowTiles.forEach { tile ->
                                    Surface(
                                        onClick = { onExerciseClick(tile.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .pressScale(0.96f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = tile.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White.copy(alpha = 0.92f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = tile.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SolarAccentTint,
                                            )
                                        }
                                    }
                                }
                                if (rowTiles.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // IDLE / NEXT UP WORKOUT CARD — Clean Flat Modern Card
    val sectionLabel = when {
        fallbackRoutine != null -> "Buổi tập kế tiếp"
        lastSession != null -> "Buổi tập gần nhất"
        else -> "Tập tự do nhanh"
    }

    val subBadgeText = remember(fallbackRoutine, lastSession) {
        when {
            fallbackRoutine != null -> "${fallbackRoutine.exercises.size} bài • ${fallbackRoutine.exercises.sumOf { it.targetSets }} set"
            lastSession != null -> "${(lastSession.durationSeconds / 60).coerceAtLeast(1)} phút • ${lastSession.sets.size} set"
            else -> null
        }
    }

    Surface(
        shape = CardShape26,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(SolarOrangeSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.Dumbbell,
                            contentDescription = null,
                            tint = CoralPrimary,
                            size = 16.dp,
                        )
                    }
                    Text(
                        text = sectionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    onClick = onActionClick,
                    shape = PillShape,
                    color = CoralPrimary.copy(alpha = 0.92f),
                    modifier = Modifier.pressScale(0.94f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SolarIcon(
                            icon = SolarIcons.PlayCircle,
                            contentDescription = null,
                            tint = Color.White,
                            size = 15.dp,
                        )
                        Text(
                            text = "Bắt đầu",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val headline = when {
                    fallbackRoutine != null -> fallbackRoutine.name
                    lastSession != null -> lastSession.title
                    else -> "Buổi tập tự do"
                }
                Text(
                    text = headline,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (subBadgeText != null) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Text(
                            text = subBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = muscleSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (previewExercises.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    previewExercises.chunked(2).forEachIndexed { rowIdx, rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            rowTiles.forEachIndexed { colIdx, tile ->
                                val tileTint = TileTintPalette[(rowIdx * 2 + colIdx) % TileTintPalette.size]
                                Surface(
                                    onClick = { onExerciseClick(tile.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressScale(0.96f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = tile.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tile.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tileTint,
                                        )
                                    }
                                }
                            }
                            if (rowTiles.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveElapsedMetricText(elapsedSecondsFlow: StateFlow<Long>) {
    val elapsedSeconds by elapsedSecondsFlow.collectAsStateWithLifecycle()
    val hours = elapsedSeconds / 3600
    val mins = (elapsedSeconds % 3600) / 60
    val secs = elapsedSeconds % 60
    val formatted = if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
    Text(
        text = formatted,
        fontSize = 32.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
        letterSpacing = (-1).sp,
    )
}

@Composable
private fun GroupedPlanRoutineCard(
    planTitle: String,
    routines: List<Routine>,
    onStartDay: (Routine) -> Unit,
    onEditDay: (Routine) -> Unit,
    onDeletePlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgRes = remember(planTitle) { proPlanBackgroundRes(planTitle) }

    Surface(
        shape = CardShape22,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Plan Group Editorial Banner Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
            ) {
                Image(
                    painter = painterResource(id = bgRes),
                    contentDescription = planTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val scrim = Brush.horizontalGradient(
                                0.0f to Color(0xEC0B101B),
                                0.65f to Color(0xB80E1422),
                                1.0f to Color(0x500E1422),
                            )
                            onDrawBehind { drawRect(brush = scrim) }
                        },
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = PillShape,
                            color = CoralPrimary.copy(alpha = 0.28f),
                        ) {
                            Text(
                                text = "GIÁO ÁN • ${routines.size} BUỔI",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = SolarAccentTint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = planTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        onClick = onDeletePlan,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(34.dp)
                            .pressScale(0.92f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SolarIcon(
                                icon = SolarIcons.Trash,
                                contentDescription = "Xoá giáo án",
                                tint = Color.White.copy(alpha = 0.85f),
                                size = 16.dp,
                            )
                        }
                    }
                }
            }

            // Nested Sub-Sessions inside this 1 Plan Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                routines.forEach { dayRoutine ->
                    val daySubLabel = dayRoutine.description
                        .substringAfter(" • ", missingDelimiterValue = "")
                        .trim()
                    val totalSets = dayRoutine.exercises.sumOf { it.targetSets }

                    Surface(
                        shape = TileShape16,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (daySubLabel.isNotEmpty()) {
                                    Text(
                                        text = daySubLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralPrimary,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = dayRoutine.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${dayRoutine.exercises.size} bài • $totalSets set",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Surface(
                                onClick = { onEditDay(dayRoutine) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(32.dp)
                                    .pressScale(0.92f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    SolarIcon(
                                        icon = SolarIcons.Edit,
                                        contentDescription = "Chỉnh sửa buổi",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 15.dp,
                                    )
                                }
                            }

                            Surface(
                                onClick = { onStartDay(dayRoutine) },
                                shape = PillShape,
                                color = CoralPrimary.copy(alpha = 0.92f),
                                modifier = Modifier.pressScale(0.94f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    SolarIcon(
                                        icon = SolarIcons.PlayCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        size = 14.dp,
                                    )
                                    Text(
                                        text = "Tập",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StyledRoutineCard(
    routine: Routine,
    avgMinutes: Int?,
    findExercise: (String) -> Exercise?,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalSets = remember(routine) { routine.exercises.sumOf { it.targetSets } }
    val rawPrimaryMuscles = remember(routine) {
        routine.exercises
            .mapNotNull { findExercise(it.exerciseId) }
            .flatMap { ex -> ex.muscles.sortedByDescending { it.share }.take(2).map { it.name } }
            .distinct()
    }
    val musclesVi = remember(rawPrimaryMuscles) {
        rawPrimaryMuscles.take(3).map { ExerciseCatalogRepository.muscleLabelVi(it) }
    }
    val illustrationRes = remember(routine.name, rawPrimaryMuscles) {
        resolveRoutineIllustration(routine.name, rawPrimaryMuscles)
    }
    val exercisePreview = remember(routine) {
        if (routine.exercises.isEmpty()) ""
        else {
            val head = routine.exercises.take(2).joinToString(" • ") { it.exerciseName }
            if (routine.exercises.size > 2) "$head +${routine.exercises.size - 2}" else head
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(CardShape26),
    ) {
        // Minimal editorial workout illustration matched to this routine's real muscles
        Image(
            painter = painterResource(id = illustrationRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cached dark readability scrim (left & bottom)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val leftScrim = Brush.horizontalGradient(
                        0.0f to Color(0xA60B0E17),
                        0.54f to Color(0x400B0E17),
                        1.0f to Color.Transparent,
                    )
                    val bottomScrim = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.6f to Color(0x220B0E17),
                        1.0f to Color(0x990B0E17),
                    )
                    onDrawBehind {
                        drawRect(brush = leftScrim)
                        drawRect(brush = bottomScrim)
                    }
                },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: frosted metadata pills + frosted edit/delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DarkFrostedPill(
                        icon = SolarIcons.Dumbbell,
                        text = "${routine.exercises.size} bài • $totalSets set",
                    )
                    if (avgMinutes != null) {
                        DarkFrostedPill(
                            icon = SolarIcons.Clock,
                            text = "TB ${avgMinutes}m",
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onEdit,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.32f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SolarIcon(
                                icon = SolarIcons.Edit,
                                contentDescription = "Sửa",
                                tint = Color.White,
                                secondaryTint = Color.White.copy(alpha = 0.45f),
                                size = 16.dp,
                            )
                        }
                    }
                    Surface(
                        onClick = onDelete,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.32f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SolarIcon(
                                icon = SolarIcons.Trash,
                                contentDescription = "Xoá",
                                tint = Color.White,
                                secondaryTint = Color.White.copy(alpha = 0.45f),
                                size = 16.dp,
                            )
                        }
                    }
                }
            }

            // Middle: bold white routine title + muscles + exercises preview
            Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                Text(
                    text = routine.name,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (musclesVi.isNotEmpty() || routine.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (musclesVi.isNotEmpty()) musclesVi.joinToString(" • ") else routine.description,
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarAccentTint,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (exercisePreview.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = exercisePreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Bottom: interactive "Swipe to Start" pill slider!
            SwipeToStartPill(
                label = "Trượt để bắt đầu",
                onUnlocked = onStart,
                modifier = Modifier.width(214.dp),
            )
        }
    }
}

@Composable
private fun SwipeToStartPill(
    label: String,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pillHeight = 44.dp
    val thumbSize = 36.dp
    val padPx = with(density) { 4.dp.toPx() }
    val thumbPx = with(density) { thumbSize.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val maxDragPx = (trackWidthPx - thumbPx - padPx * 2f).coerceAtLeast(1f)
    val dragOffset = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(pillHeight)
            .clip(PillShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(SolarOrangeLight, CoralPrimary, CoralDark),
                )
            )
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(maxDragPx) {
                detectHorizontalDragGestures(
                    onDragStart = { triggered = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        if (!triggered) {
                            val next = (dragOffset.value + dragAmount).coerceIn(0f, maxDragPx)
                            scope.launch { dragOffset.snapTo(next) }
                        }
                    },
                    onDragEnd = {
                        if (!triggered && dragOffset.value >= maxDragPx * 0.72f) {
                            triggered = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onUnlocked()
                            // Reset silently after navigation transition finishes (no competing spring!)
                            scope.launch {
                                kotlinx.coroutines.delay(380L)
                                dragOffset.snapTo(0f)
                                triggered = false
                            }
                        } else {
                            scope.launch {
                                dragOffset.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffset.animateTo(
                                0f,
                                spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                            )
                        }
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Label fades smoothly on GPU without recomposing during drag
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 36.dp, end = 14.dp)
                .graphicsLayer {
                    val p = (dragOffset.value / maxDragPx).coerceIn(0f, 1f)
                    alpha = (1f - p * 1.45f).coerceIn(0f, 1f)
                },
        )

        // Sliding white arrow circle (pure GPU translationX!)
        Box(
            modifier = Modifier
                .padding(start = 4.dp)
                .graphicsLayer { translationX = dragOffset.value }
                .size(thumbSize)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            SolarIcon(
                icon = SolarIcons.ArrowRight,
                contentDescription = "Trượt để bắt đầu",
                tint = InkBlack,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun DarkFrostedPill(
    icon: SolarDuotoneVector,
    text: String,
) {
    Surface(
        shape = PillShape,
        color = Color.Black.copy(alpha = 0.36f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            SolarIcon(
                icon = icon,
                contentDescription = null,
                tint = Color.White,
                secondaryTint = Color.White.copy(alpha = 0.45f),
                size = 13.dp,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
    }
}

@DrawableRes
private fun resolveRoutineIllustration(
    routineName: String,
    primaryMuscles: List<String>,
): Int {
    val lower = routineName.lowercase()
    val muscleSet = primaryMuscles.toSet()

    return when {
        muscleSet.any { it in setOf("Quads", "Hamstrings", "Glutes", "Calves") } ||
            lower.contains("leg") || lower.contains("chân") || lower.contains("mông") || lower.contains("lower") ->
            R.drawable.illus_legs_lower

        muscleSet.any { it in setOf("Lats", "Upper Back", "Lower Back", "Traps") } ||
            lower.contains("pull") || lower.contains("back") || lower.contains("lưng") || lower.contains("xô") ->
            R.drawable.illus_back_pull

        muscleSet.any { it == "Chest" } ||
            lower.contains("push") || lower.contains("chest") || lower.contains("ngực") || lower.contains("upper") ->
            R.drawable.illus_upper_push

        muscleSet.any { it in setOf("Front Delts", "Side Delts", "Rear Delts", "Biceps", "Triceps", "Forearms") } ||
            lower.contains("arm") || lower.contains("vai") || lower.contains("tay") || lower.contains("shoulder") ->
            R.drawable.illus_arms_shoulders

        else -> R.drawable.illus_core_fullbody
    }
}

@Composable
private fun EmptyRoutinesCard(
    onCreateRoutine: () -> Unit,
    onStartEmpty: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(CardShape26),
    ) {
        Image(
            painter = painterResource(id = R.drawable.illus_core_fullbody),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scrim = Brush.horizontalGradient(
                        0.0f to Color(0xA60C0D12),
                        0.56f to Color(0x400C0D12),
                        1.0f to Color.Transparent,
                    )
                    onDrawBehind { drawRect(brush = scrim) }
                },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = PillShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    SolarIcon(
                        icon = SolarIcons.Bolt,
                        contentDescription = null,
                        tint = CoralPrimary,
                        size = 14.dp,
                    )
                    Text(
                        text = "Bắt đầu hành trình",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth(0.75f)) {
                Text(
                    text = "Chưa có lịch tập nào",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Tạo lịch Push/Pull/Legs hoặc tập tự do ngay bây giờ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onCreateRoutine,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.height(38.dp),
                ) {
                    SolarIcon(
                        icon = SolarIcons.AddCircle,
                        contentDescription = null,
                        tint = Color.White,
                        size = 16.dp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Tạo lịch tập", style = MaterialTheme.typography.labelLarge)
                }
                Surface(
                    onClick = onStartEmpty,
                    shape = PillShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.PlayCircle,
                            contentDescription = null,
                            tint = Color.White,
                            size = 16.dp,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Tập tự do",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

private fun computeDashboardSnapshot(sessions: List<WorkoutSession>): DashboardSnapshot {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val endOfWeek = startOfWeek.plusDays(6)
    val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

    val sessionsByDate = sessions.groupBy {
        Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate()
    }

    val weekDays = (0..6).map { offset ->
        val date = startOfWeek.plusDays(offset.toLong())
        val daySessions = sessionsByDate[date].orEmpty()
        val mins = if (daySessions.isEmpty()) 0
        else (daySessions.sumOf { it.durationSeconds } / 60L).toInt().coerceAtLeast(1)
        WeekDayStatus(
            label = labels[offset],
            isToday = date == today,
            completed = daySessions.isNotEmpty(),
            minutes = mins,
        )
    }

    // Calculate real consecutive-day streak ending today or yesterday
    val activeDates = sessionsByDate.keys
    var streak = 0
    var cursor = if (today in activeDates) today else today.minusDays(1)
    while (cursor in activeDates) {
        streak++
        cursor = cursor.minusDays(1)
    }

    val thisWeekSessions = sessions.filter { s ->
        val d = Instant.ofEpochMilli(s.startedAt).atZone(zone).toLocalDate()
        !d.isBefore(startOfWeek) && !d.isAfter(endOfWeek)
    }

    return DashboardSnapshot(
        weekDays = weekDays,
        streakDays = streak,
        weeklySessionsCount = weekDays.count { it.completed },
        weeklyMinutes = weekDays.sumOf { it.minutes },
        weeklyVolumeKg = thisWeekSessions.sumOf { it.totalVolume },
        todayCompleted = today in activeDates,
    )
}

private fun formatVolumeKg(volume: Double): String {
    val rounded = volume.toLong()
    val formatted = NumberFormat.getIntegerInstance(Locale.US).format(rounded)
    return "$formatted kg"
}

private fun formatCompactVolume(volume: Double): String {
    return when {
        volume >= 1000.0 -> String.format(Locale.US, "%.1f tấn", volume / 1000.0)
        else -> "${volume.toLong()} kg"
    }
}

private fun formatCleanDecimal(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}
