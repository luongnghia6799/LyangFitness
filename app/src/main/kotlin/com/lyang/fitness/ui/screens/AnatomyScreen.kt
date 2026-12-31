package com.lyang.fitness.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExerciseSex
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.data.workout.SmartEquipmentMode
import com.lyang.fitness.data.workout.SmartWorkoutGenerator
import kotlinx.coroutines.launch
import com.lyang.fitness.ui.components.AnatomyMapCache
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.BodyGender
import com.lyang.fitness.ui.components.BodySide
import com.lyang.fitness.ui.components.ExerciseThumbnailRenderer
import com.lyang.fitness.ui.components.ParsedAnatomyPart
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarAccentTint
import com.lyang.fitness.ui.theme.SolarOrangeLight
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import java.text.NumberFormat
import java.util.Locale

private val AnatomyPillShape = RoundedCornerShape(50)
private val AnatomyStageShape = RoundedCornerShape(28.dp)
private val AnatomyStripShape = RoundedCornerShape(22.dp)
private val AnatomyExCardShape = RoundedCornerShape(20.dp)

private val HeatLow: Color get() = CoralPrimary.copy(alpha = 0.42f)
private val HeatMid: Color get() = SolarOrangeLight
private val HeatHigh: Color get() = CoralPrimary

private enum class AnatomyMode(val labelVi: String) {
    EXPLORE("Khám phá"),
    HEATMAP("Nhiệt 7 ngày"),
}

@Immutable
private data class MuscleWeeklyLoad(
    val sets: Int,
    val volumeKg: Double,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnatomyScreen(
    catalogState: CatalogState,
    sessions: List<WorkoutSession>,
    preferredSex: ExerciseSex,
    exerciseLibrary: ExerciseLibrary? = null,
    findExercise: (String) -> Exercise?,
    onChangeSex: (ExerciseSex) -> Unit,
    onSelectExercise: (Exercise) -> Unit,
    onOpenLibrary: () -> Unit,
    onStartSmartWorkout: (Routine) -> Unit = {},
    onSaveSmartRoutine: (Routine) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()

    var mode by remember { mutableStateOf(AnatomyMode.EXPLORE) }
    var side by remember { mutableStateOf(BodySide.FRONT) }
    var selectedSlug by remember { mutableStateOf("chest") }
    var hoveredSlug by remember { mutableStateOf<String?>(null) }
    var showSmartSheet by remember { mutableStateOf(false) }
    var smartEquipMode by remember { mutableStateOf(SmartEquipmentMode.FULL_GYM) }

    val flipRotation by animateFloatAsState(
        targetValue = if (side == BodySide.BACK) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "flipBtnRotation",
    )

    val gender = if (preferredSex == ExerciseSex.MALE) BodyGender.MALE else BodyGender.FEMALE
    val anatomyView = remember(gender, side) {
        AnatomyMapCache.getView(context, gender, side)
    }

    val selectableParts = remember(anatomyView) {
        anatomyView?.parts
            ?.filter { it.filter != null }
            ?.distinctBy { it.slug }
            .orEmpty()
    }

    val allExercises = (catalogState as? CatalogState.Ready)?.exercises.orEmpty()

    // Compute real 7-day training load per raw muscle from actual logged sessions
    val weeklyLoadByRawMuscle = remember(sessions, allExercises) {
        val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        val recentSessions = sessions.filter { it.startedAt >= cutoff }
        val setsMap = mutableMapOf<String, Int>()
        val volMap = mutableMapOf<String, Double>()

        for (session in recentSessions) {
            for (set in session.sets) {
                if (!set.completed) continue
                val ex = findExercise(set.exerciseId) ?: continue
                val primaryMuscles = ex.muscles.filter { it.share >= 0.35f }
                val targets = primaryMuscles.ifEmpty { ex.muscles.take(1) }
                for (m in targets) {
                    setsMap[m.name] = (setsMap[m.name] ?: 0) + 1
                    volMap[m.name] = (volMap[m.name] ?: 0.0) + set.volume
                }
            }
        }
        setsMap.keys.associateWith { name ->
            MuscleWeeklyLoad(sets = setsMap[name] ?: 0, volumeKg = volMap[name] ?: 0.0)
        }
    }

    val totalWeeklySets = remember(weeklyLoadByRawMuscle) {
        weeklyLoadByRawMuscle.values.sumOf { it.sets }
    }

    val activePart: ParsedAnatomyPart? = remember(anatomyView, hoveredSlug, selectedSlug) {
        val parts = anatomyView?.parts.orEmpty()
        val slug = hoveredSlug ?: selectedSlug
        parts.firstOrNull { it.slug == slug && it.filter != null }
            ?: parts.firstOrNull { it.filter != null }
    }

    val matchingExercises = remember(allExercises, activePart) {
        val rawSet = activePart?.rawMuscleNames.orEmpty()
        if (rawSet.isEmpty()) emptyList()
        else allExercises
            .filter { ex -> ex.muscles.any { it.name in rawSet && it.share >= 0.35f } }
            .sortedByDescending { ex ->
                ex.muscles.filter { it.name in rawSet }.maxOfOrNull { it.share } ?: 0f
            }
    }

    val activePartLoad = remember(activePart, weeklyLoadByRawMuscle) {
        val rawSet = activePart?.rawMuscleNames.orEmpty()
        var sets = 0
        var vol = 0.0
        for (raw in rawSet) {
            val l = weeklyLoadByRawMuscle[raw] ?: continue
            sets += l.sets
            vol += l.volumeKg
        }
        MuscleWeeklyLoad(sets = sets, volumeKg = vol)
    }

    // Crisp studio contrast colors inside the dark framed stage
    val neutralBodyColor = Color.White.copy(alpha = 0.14f)
    val muscleIdleColor = Color.White.copy(alpha = 0.26f)
    val muscleStrokeColor = Color(0xFF131A29)

    fun hitTest(pos: Offset, canvasSize: Size): ParsedAnatomyPart? {
        val view = anatomyView ?: return null
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return null
        val vx = (view.minX + (pos.x / canvasSize.width) * view.width).toInt()
        val vy = (view.minY + (pos.y / canvasSize.height) * view.height).toInt()
        return view.parts.asReversed().firstOrNull { part ->
            part.filter != null && part.regions.any { it.contains(vx, vy) }
        }
    }

    fun loadForPart(part: ParsedAnatomyPart): Int {
        var total = 0
        for (raw in part.rawMuscleNames) {
            total += weeklyLoadByRawMuscle[raw]?.sets ?: 0
        }
        return total
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.ANATOMY)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // 1. Clean Studio Header: Title + Mode Switcher + Gender Toggle
        item(key = "anatomy_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Giải phẫu cơ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        text = if (mode == AnatomyMode.HEATMAP) {
                            "Bản đồ nhiệt 7 ngày • $totalWeeklySets set"
                        } else {
                            "Chạm trực tiếp lên nhóm cơ để xem bài 3D"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Gender toggle circle
                val isFemale = preferredSex == ExerciseSex.FEMALE
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChangeSex(if (isFemale) ExerciseSex.MALE else ExerciseSex.FEMALE)
                        hoveredSlug = null
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(38.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFemale) Icons.Rounded.Female else Icons.Rounded.Male,
                            contentDescription = "Đổi giới tính",
                            tint = CoralPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // 2. Flat Segmented Mode Bar (Khám phá | Nhiệt 7 ngày)
        item(key = "mode_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(AnatomyPillShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AnatomyMode.entries.forEach { itemMode ->
                    val selected = mode == itemMode
                    Surface(
                        onClick = {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = itemMode
                            }
                        },
                        shape = AnatomyPillShape,
                        color = if (selected) CoralPrimary.copy(alpha = 0.92f) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .pressScale(0.96f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        ) {
                            SolarIcon(
                                icon = if (itemMode == AnatomyMode.EXPLORE) SolarIcons.Anatomy else SolarIcons.Fire,
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 15.dp,
                            )
                            Text(
                                text = itemMode.labelVi,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 3. Framed Dark Solar Studio Anatomy Stage
        item(key = "anatomy_stage") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(368.dp)
                    .clip(AnatomyStageShape)
                    .drawWithCache {
                        val bg = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0E131F),
                                Color(0xFF172033),
                                Color(0xFF1F2B42),
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        )
                        val spotlight = Brush.radialGradient(
                            colors = listOf(
                                CoralPrimary.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width / 2f, size.height * 0.45f),
                            radius = size.height * 0.48f,
                        )
                        onDrawBehind {
                            drawRect(brush = bg)
                            drawRect(brush = spotlight)
                        }
                    }
                    .border(BorderStroke(0.85.dp, Color.White.copy(alpha = 0.14f)), AnatomyStageShape),
            ) {
                // Interactive Sculpted Figure centered in stage
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 18.dp, bottom = 22.dp)
                        .height(312.dp)
                        .aspectRatio(
                            if (anatomyView != null) anatomyView.width / anatomyView.height else 0.5f
                        )
                        .pointerInput(gender, side) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Move || event.type == PointerEventType.Enter) {
                                        val pos = event.changes.firstOrNull()?.position
                                        if (pos != null) {
                                            hoveredSlug = hitTest(pos, Size(size.width.toFloat(), size.height.toFloat()))?.slug
                                        }
                                    } else if (event.type == PointerEventType.Exit) {
                                        hoveredSlug = null
                                    }
                                }
                            }
                        }
                        .pointerInput(gender, side) {
                            detectTapGestures { pos ->
                                val hit = hitTest(pos, Size(size.width.toFloat(), size.height.toFloat()))
                                if (hit != null) {
                                    if (hit.slug != selectedSlug) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    selectedSlug = hit.slug
                                    hoveredSlug = null
                                }
                            }
                        }
                        .pointerInput(gender, side) {
                            detectDragGestures(
                                onDragStart = { pos ->
                                    val hit = hitTest(pos, Size(size.width.toFloat(), size.height.toFloat()))
                                    if (hit != null) {
                                        if (hit.slug != hoveredSlug) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        hoveredSlug = hit.slug
                                    }
                                },
                                onDrag = { change, _ ->
                                    val hit = hitTest(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                                    if (hit != null && hit.slug != hoveredSlug) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        hoveredSlug = hit.slug
                                    }
                                },
                                onDragEnd = {
                                    hoveredSlug?.let { selectedSlug = it }
                                    hoveredSlug = null
                                },
                                onDragCancel = { hoveredSlug = null },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val view = anatomyView ?: return@Canvas
                        val sx = size.width / view.width
                        val sy = size.height / view.height
                        val strokeSvg = 1.6f / sx

                        withTransform({
                            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                            translate(left = -view.minX, top = -view.minY)
                        }) {
                            for (part in view.parts) {
                                val isActive = part.slug == (hoveredSlug ?: selectedSlug)
                                val fillColor = when {
                                    part.filter == null -> neutralBodyColor
                                    mode == AnatomyMode.HEATMAP -> {
                                        val sets = loadForPart(part)
                                        when {
                                            sets >= 8 -> HeatHigh
                                            sets >= 4 -> HeatMid
                                            sets >= 1 -> HeatLow
                                            isActive -> CoralPrimary.copy(alpha = 0.45f)
                                            else -> muscleIdleColor
                                        }
                                    }
                                    isActive -> CoralPrimary
                                    else -> muscleIdleColor
                                }

                                for (p in part.paths) {
                                    drawPath(path = p, color = fillColor)
                                    if (part.filter != null) {
                                        drawPath(
                                            path = p,
                                            color = if (isActive && mode == AnatomyMode.HEATMAP) Color.White else muscleStrokeColor,
                                            style = Stroke(width = if (isActive && mode == AnatomyMode.HEATMAP) strokeSvg * 2.2f else strokeSvg),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top-left floating glass badge: Live Active Muscle Name
                activePart?.let { part ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                            .clip(AnatomyPillShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)), AnatomyPillShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        AnimatedContent(
                            targetState = part.labelVi,
                            transitionSpec = { fadeIn(tween(140)).togetherWith(fadeOut(tween(100))) },
                            label = "stageMuscleLabel",
                        ) { label ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CoralPrimary),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Top-right floating glass button: Flip Front / Back
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextSide = if (side == BodySide.FRONT) BodySide.BACK else BodySide.FRONT
                        side = nextSide
                        hoveredSlug = null
                        selectedSlug = if (nextSide == BodySide.FRONT) "chest" else "upper-back"
                    },
                    shape = AnatomyPillShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .pressScale(0.92f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlipCameraAndroid,
                            contentDescription = "Xoay trước / sau",
                            tint = SolarAccentTint,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { rotationZ = flipRotation },
                        )
                        Text(
                            text = if (side == BodySide.FRONT) "Trước" else "Sau",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }

                // Bottom-center stage overlay: Heatmap Legend OR subtle explore hint
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                ) {
                    AnimatedVisibility(
                        visible = mode == AnatomyMode.HEATMAP,
                        enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(140)) + fadeOut(tween(120)),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(AnatomyPillShape)
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeatLegendDot(color = muscleIdleColor, label = "0")
                            HeatLegendDot(color = HeatLow, label = "1–3")
                            HeatLegendDot(color = HeatMid, label = "4–7")
                            HeatLegendDot(color = HeatHigh, label = "8+ set")
                        }
                    }
                }
            }
        }

        // 4. Quick Muscle Jump Pills for the current side
        if (selectableParts.isNotEmpty()) {
            item(key = "muscle_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    items(selectableParts, key = { "${side.name}_${it.slug}" }) { part ->
                        val isSelected = activePart?.slug == part.slug
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) CoralPrimary.copy(alpha = 0.92f) else MaterialTheme.colorScheme.surfaceVariant,
                            animationSpec = tween(150),
                            label = "muscleChipBg",
                        )
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSlug = part.slug
                                hoveredSlug = null
                            },
                            shape = AnatomyPillShape,
                            color = chipBg,
                            border = if (isSelected) null else BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.pressScale(0.94f),
                        ) {
                            Text(
                                text = part.labelVi,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // 5. Compact Single-Row Muscle Stats Strip
        if (activePart != null) {
            item(key = "muscle_stats_strip") {
                val volFormatted = remember(activePartLoad.volumeKg) {
                    NumberFormat.getIntegerInstance(Locale.US).format(activePartLoad.volumeKg.toLong())
                }
                Surface(
                    shape = AnatomyStripShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        AnatomyStatColumn(
                            value = "${activePartLoad.sets}",
                            label = "SET / 7 NGÀY",
                            accent = if (activePartLoad.sets > 0) EmeraldGood else MaterialTheme.colorScheme.onSurface,
                        )
                        AnatomyStatColumn(
                            value = "$volFormatted kg",
                            label = "KHỐI LƯỢNG",
                            accent = MaterialTheme.colorScheme.onSurface,
                        )
                        AnatomyStatColumn(
                            value = "${matchingExercises.size} bài",
                            label = "THƯ VIỆN 3D",
                            accent = CoralPrimary,
                        )
                    }
                }
            }
        }

        // 5b. Smart 7-Day Workout Generator Banner (auto-builds workout for undertrained muscles!)
        if (allExercises.isNotEmpty()) {
            item(key = "smart_workout_banner") {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSmartSheet = true
                    },
                    shape = AnatomyStripShape,
                    color = CoralPrimary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .pressScale(0.97f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CoralPrimary.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                size = 18.dp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tạo buổi tập cho cơ chưa tập",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Tự động chọn 5–6 bài 3D từ nhóm cơ ít tập 7 ngày qua",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SolarIcon(
                            icon = SolarIcons.ArrowRight,
                            contentDescription = null,
                            tint = CoralPrimary,
                            size = 18.dp,
                        )
                    }
                }
            }
        }

        // 6. Matching Exercises Section + Real 3D Preview Cards
        if (matchingExercises.isNotEmpty() && activePart != null) {
            item(key = "muscle_exercises_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Bài tập ${activePart.labelVi}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        onClick = onOpenLibrary,
                        shape = AnatomyPillShape,
                        color = CoralPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.pressScale(0.94f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Tất cả",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                            )
                            SolarIcon(
                                icon = SolarIcons.ArrowRight,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 12.dp,
                            )
                        }
                    }
                }
            }

            item(key = "muscle_exercises_carousel") {
                val topExercises = remember(matchingExercises) { matchingExercises.take(12) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = topExercises,
                        key = { it.id },
                    ) { ex ->
                        AnatomyExerciseCard(
                            exercise = ex,
                            targetRawMuscles = activePart.rawMuscleNames,
                            exerciseLibrary = exerciseLibrary,
                            preferredSex = preferredSex,
                            isDark = isDark,
                            onClick = { onSelectExercise(ex) },
                        )
                    }
                }
            }
        }
    }
    }

    if (showSmartSheet && allExercises.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        val suggestion = remember(sessions, allExercises, smartEquipMode) {
            SmartWorkoutGenerator.generate(
                sessions = sessions,
                allExercises = allExercises,
                findExercise = findExercise,
                equipmentMode = smartEquipMode,
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showSmartSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gợi ý buổi tập hôm nay",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Ưu tiên cơ ít tập 7 ngày qua: ${suggestion.undertrainedGroups.joinToString(", ") { it.labelVi }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Surface(
                        onClick = {
                            scope.launch {
                                runCatching { sheetState.hide() }
                                showSmartSheet = false
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(34.dp)
                            .pressScale(0.92f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Đóng", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Equipment Mode Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AnatomyPillShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SmartEquipmentMode.entries.forEach { eqMode ->
                        val selected = smartEquipMode == eqMode
                        Surface(
                            onClick = { smartEquipMode = eqMode },
                            shape = AnatomyPillShape,
                            color = if (selected) CoralPrimary.copy(alpha = 0.92f) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .pressScale(0.95f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = eqMode.labelVi,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Preview generated exercises
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    suggestion.routine.exercises.forEachIndexed { idx, re ->
                        Surface(
                            onClick = {
                                findExercise(re.exerciseId)?.let { ex ->
                                    showSmartSheet = false
                                    onSelectExercise(ex)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(0.97f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(SolarOrangeSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CoralPrimary,
                                    )
                                }
                                Text(
                                    text = re.exerciseName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${re.targetSets}×${re.targetReps}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralPrimary,
                                )
                            }
                        }
                    }
                }

                // Action Row: Save Routine | Start Now
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = {
                            scope.launch {
                                runCatching { sheetState.hide() }
                                showSmartSheet = false
                                onSaveSmartRoutine(suggestion.routine)
                            }
                        },
                        shape = AnatomyPillShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .pressScale(0.95f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Lưu lịch",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp)
                            .pressScale(0.95f)
                            .clip(AnatomyPillShape)
                            .background(CoralPrimary.copy(alpha = 0.92f))
                            .clickable {
                                scope.launch {
                                    runCatching { sheetState.hide() }
                                    showSmartSheet = false
                                    onStartSmartWorkout(suggestion.routine)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Tập ngay",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnatomyStatColumn(
    value: String,
    label: String,
    accent: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AnatomyExerciseCard(
    exercise: Exercise,
    targetRawMuscles: Set<String>,
    exerciseLibrary: ExerciseLibrary?,
    preferredSex: ExerciseSex,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val accentArgb = remember { CoralPrimary.toArgb() }
    val sharePct = remember(exercise.id, targetRawMuscles) {
        val share = exercise.muscles
            .filter { it.name in targetRawMuscles }
            .maxOfOrNull { it.share }
            ?: exercise.muscles.firstOrNull()?.share
            ?: 0f
        (share * 100).toInt()
    }
    val primaryLabel = remember(exercise.id, targetRawMuscles) {
        val match = exercise.muscles.firstOrNull { it.name in targetRawMuscles } ?: exercise.muscles.firstOrNull()
        match?.let { ExerciseCatalogRepository.muscleLabelVi(it.name) } ?: ""
    }

    var previewBitmap by remember(exercise.id, preferredSex, isDark) {
        mutableStateOf(
            ExerciseThumbnailRenderer.getCached(
                exerciseId = exercise.id,
                sex = preferredSex,
                isDark = isDark,
            ),
        )
    }

    LaunchedEffect(exercise.id, preferredSex, isDark, exerciseLibrary) {
        if (previewBitmap == null && exerciseLibrary != null) {
            previewBitmap = ExerciseThumbnailRenderer.loadOrRender(
                context = context,
                library = exerciseLibrary,
                exercise = exercise,
                sex = preferredSex,
                isDark = isDark,
                accentArgb = accentArgb,
            )
        }
    }

    Surface(
        onClick = onClick,
        shape = AnatomyExCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(218.dp)
            .height(94.dp)
            .pressScale(0.96f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left 3D Preview Thumbnail
            val thumbBg = if (isDark) Color(0xFF141824) else Color(0xFFF3F4F8)
            Box(
                modifier = Modifier
                    .size(width = 62.dp, height = 74.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(thumbBg)
                    .border(
                        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = exercise.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    SolarIcon(
                        icon = SolarIcons.Dumbbell,
                        contentDescription = null,
                        tint = CoralPrimary.copy(alpha = 0.45f),
                        size = 24.dp,
                    )
                }
            }

            // Right Exercise Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Surface(
                        shape = AnatomyPillShape,
                        color = CoralPrimary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "$primaryLabel $sharePct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (exercise.mistakes.isNotEmpty()) {
                        SolarIcon(
                            icon = SolarIcons.Stars,
                            contentDescription = "Có sửa lỗi 3D",
                            tint = CoralPrimary,
                            size = 13.dp,
                        )
                    }
                }

                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HeatLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}
