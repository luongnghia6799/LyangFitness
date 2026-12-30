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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseSex
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.ui.components.AnatomyMapCache
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.BodyGender
import com.lyang.fitness.ui.components.BodySide
import com.lyang.fitness.ui.components.ParsedAnatomyPart
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import java.text.NumberFormat
import java.util.Locale

private val AnatomyPillShape = RoundedCornerShape(50)
private val AnatomyCardShape = RoundedCornerShape(24.dp)
private val AnatomyExCardShape = RoundedCornerShape(20.dp)

private val HeatLow = Color(0xFFFFC89B)
private val HeatMid = Color(0xFFFF8A33)
private val HeatHigh = Color(0xFFFF5500)

private enum class AnatomyMode {
    EXPLORE,
    HEATMAP,
}

@Immutable
private data class MuscleWeeklyLoad(
    val sets: Int,
    val volumeKg: Double,
)

@Composable
fun AnatomyScreen(
    catalogState: CatalogState,
    sessions: List<WorkoutSession>,
    preferredSex: ExerciseSex,
    findExercise: (String) -> Exercise?,
    onChangeSex: (ExerciseSex) -> Unit,
    onSelectExercise: (Exercise) -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var mode by remember { mutableStateOf(AnatomyMode.EXPLORE) }
    var side by remember { mutableStateOf(BodySide.FRONT) }
    var selectedSlug by remember { mutableStateOf("chest") }
    var hoveredSlug by remember { mutableStateOf<String?>(null) }

    val flipRotation by animateFloatAsState(
        targetValue = if (side == BodySide.BACK) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "flipBtnRotation",
    )

    val gender = if (preferredSex == ExerciseSex.MALE) BodyGender.MALE else BodyGender.FEMALE
    val anatomyView = remember(gender, side) {
        AnatomyMapCache.getView(context, gender, side)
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

    val neutralBodyColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val muscleIdleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val muscleStrokeColor = MaterialTheme.colorScheme.background.copy(alpha = 0.92f)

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
            contentPadding = PaddingValues(top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // 1. Ultra-Clean Top Utility Bar (Status pill + Icon-Only Controls — no redundant page title!)
        item(key = "anatomy_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = AnatomyPillShape,
                    color = if (mode == AnatomyMode.HEATMAP) CoralPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (mode == AnatomyMode.HEATMAP) CoralPrimary.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SolarIcon(
                            icon = if (mode == AnatomyMode.HEATMAP) SolarIcons.Fire else SolarIcons.Anatomy,
                            contentDescription = null,
                            tint = CoralPrimary,
                            size = 14.dp,
                        )
                        Text(
                            text = if (mode == AnatomyMode.EXPLORE) {
                                side.labelVi
                            } else {
                                "7 ngày • $totalWeeklySets set"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (mode == AnatomyMode.HEATMAP) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }

                // Compact Icon Controls: [Explore | Heatmap] + [Flip] + [Male/Female]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Icon segmented toggle: Explore vs 7-Day Heatmap
                    Surface(
                        shape = AnatomyPillShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            IconToggleSegment(
                                icon = SolarIcons.Search,
                                contentDescription = "Khám phá cơ",
                                selected = mode == AnatomyMode.EXPLORE,
                                onClick = { mode = AnatomyMode.EXPLORE },
                            )
                            IconToggleSegment(
                                icon = SolarIcons.Fire,
                                contentDescription = "Bản đồ nhiệt 7 ngày",
                                selected = mode == AnatomyMode.HEATMAP,
                                onClick = { mode = AnatomyMode.HEATMAP },
                            )
                        }
                    }

                    // Flip Front / Back icon button
                    val backActive = side == BodySide.BACK
                    val flipBg by animateColorAsState(
                        targetValue = if (backActive) SolarOrangeSoft else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(160),
                        label = "flipBg",
                    )
                    Surface(
                        onClick = {
                            val nextSide = if (side == BodySide.FRONT) BodySide.BACK else BodySide.FRONT
                            side = nextSide
                            hoveredSlug = null
                            selectedSlug = if (nextSide == BodySide.FRONT) "chest" else "upper-back"
                        },
                        shape = CircleShape,
                        color = flipBg,
                        border = BorderStroke(
                            1.dp,
                            if (backActive) CoralPrimary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FlipCameraAndroid,
                                contentDescription = "Xoay trước / sau",
                                tint = if (backActive) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer { rotationZ = flipRotation },
                            )
                        }
                    }

                    // Male / Female icon toggle button
                    val isFemale = preferredSex == ExerciseSex.FEMALE
                    Surface(
                        onClick = {
                            onChangeSex(if (isFemale) ExerciseSex.MALE else ExerciseSex.FEMALE)
                            hoveredSlug = null
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.size(38.dp),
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
        }

        // 2. Centerpiece Frameless Sculpted Anatomical Figure
        item(key = "anatomy_canvas", contentType = "canvas") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(352.dp)
                        .drawWithCache {
                            val glow = Brush.radialGradient(
                                colors = listOf(
                                    CoralPrimary.copy(alpha = 0.08f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width / 2f, size.height * 0.45f),
                                radius = size.height * 0.46f,
                            )
                            onDrawBehind { drawRect(brush = glow) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .height(342.dp)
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
                                                isActive -> CoralPrimary.copy(alpha = 0.35f)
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
                                                color = if (isActive && mode == AnatomyMode.HEATMAP) CoralPrimary else muscleStrokeColor,
                                                style = Stroke(width = if (isActive && mode == AnatomyMode.HEATMAP) strokeSvg * 2.2f else strokeSvg),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = mode == AnatomyMode.HEATMAP,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(140)),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeatLegendDot(color = muscleIdleColor, label = "0 set")
                        HeatLegendDot(color = HeatLow, label = "1–3")
                        HeatLegendDot(color = HeatMid, label = "4–7")
                        HeatLegendDot(color = HeatHigh, label = "8+ set")
                    }
                }
            }
        }

        // 3. Dashboard-Themed Engraved Muscle Inspector Bento Card
        if (activePart != null) {
            item(key = "muscle_inspector", contentType = "inspector") {
                AnimatedContent(
                    targetState = activePart,
                    transitionSpec = {
                        (fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 6 })
                            .togetherWith(fadeOut(tween(110)))
                    },
                    label = "inspectorTransition",
                ) { part ->
                    MuscleInspectorCard(
                        part = part,
                        exerciseCount = matchingExercises.size,
                        weeklyLoad = activePartLoad,
                        onOpenLibrary = onOpenLibrary,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }

        // 4. Dashboard-Themed Engraved Exercise Carousel
        if (matchingExercises.isNotEmpty() && activePart != null) {
            item(key = "muscle_exercises_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append("Bài tập ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CoralPrimary)) {
                                append(activePart.labelVi)
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        onClick = onOpenLibrary,
                        shape = AnatomyPillShape,
                        color = CoralPrimary.copy(alpha = 0.16f),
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

            item(key = "muscle_exercises_carousel", contentType = "carousel") {
                val topExercises = remember(matchingExercises) { matchingExercises.take(12) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = topExercises,
                        key = { it.id },
                    ) { ex ->
                        AnatomyExerciseTile(
                            exercise = ex,
                            targetRawMuscles = activePart.rawMuscleNames,
                            onClick = { onSelectExercise(ex) },
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun IconToggleSegment(
    icon: com.lyang.fitness.ui.icons.SolarDuotoneVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) CoralPrimary else Color.Transparent,
        animationSpec = tween(160),
        label = "iconSegBg",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "iconSegTint",
    )
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SolarIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint,
            secondaryTint = tint.copy(alpha = if (selected) 0.45f else 0.34f),
            size = 17.dp,
        )
    }
}

@Composable
private fun MuscleInspectorCard(
    part: ParsedAnatomyPart,
    exerciseCount: Int,
    weeklyLoad: MuscleWeeklyLoad,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val volumeFormatted = remember(weeklyLoad.volumeKg) {
        val rounded = weeklyLoad.volumeKg.toLong()
        NumberFormat.getIntegerInstance(Locale.US).format(rounded)
    }

    Surface(
        onClick = onOpenLibrary,
        shape = AnatomyCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(AnatomyCardShape),
        ) {
            // Engraved Solar Anatomy watermark matching Dashboard Bento style
            SolarIcon(
                icon = if (weeklyLoad.sets > 0) SolarIcons.Fire else SolarIcons.Dumbbell,
                contentDescription = null,
                tint = CoralPrimary.copy(alpha = 0.12f),
                secondaryTint = CoralPrimary.copy(alpha = 0.05f),
                size = 64.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 14.dp)
                    .graphicsLayer { rotationZ = -12f },
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = part.labelVi,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = AnatomyPillShape,
                            color = CoralPrimary.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "$exerciseCount bài",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (weeklyLoad.sets > 0) {
                                "7 ngày: ${weeklyLoad.sets} set • $volumeFormatted kg"
                            } else {
                                "Tuần này chưa tập"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (weeklyLoad.sets > 0) EmeraldGood else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (weeklyLoad.sets > 0) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CoralPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    SolarIcon(
                        icon = SolarIcons.ArrowRight,
                        contentDescription = "Mở thư viện",
                        tint = Color.White,
                        size = 18.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnatomyExerciseTile(
    exercise: Exercise,
    targetRawMuscles: Set<String>,
    onClick: () -> Unit,
) {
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

    Surface(
        onClick = onClick,
        shape = AnatomyExCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .width(172.dp)
            .height(106.dp)
            .pressScale(0.96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(AnatomyExCardShape),
        ) {
            // Engraved Solar Dumbbell watermark in bottom-right corner (matching Dashboard tiles)
            SolarIcon(
                icon = SolarIcons.Dumbbell,
                contentDescription = null,
                tint = CoralPrimary.copy(alpha = 0.11f),
                secondaryTint = CoralPrimary.copy(alpha = 0.05f),
                size = 46.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 10.dp)
                    .graphicsLayer { rotationZ = -16f },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = AnatomyPillShape,
                        color = CoralPrimary.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "$primaryLabel $sharePct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (exercise.mistakes.isNotEmpty()) {
                        SolarIcon(
                            icon = SolarIcons.Stars,
                            contentDescription = "Có sửa lỗi 3D",
                            tint = CoralPrimary,
                            size = 14.dp,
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
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
