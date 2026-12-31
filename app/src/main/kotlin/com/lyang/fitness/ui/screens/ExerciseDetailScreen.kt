package com.lyang.fitness.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarOrangeLight
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import kotlinx.coroutines.delay

private val DetailPillShape = RoundedCornerShape(50)
private val DetailConsoleShape = RoundedCornerShape(28.dp)
private val DetailDialogShape = RoundedCornerShape(28.dp)

private val PlayBtnFill: Color get() = CoralPrimary.copy(alpha = 0.92f)
private val LightConsoleGlass = Color(0xCCFFFFFF)
private val DarkConsoleGlass = Color(0xB8181D2A)
private val LightConsoleRim = Color(0x240F172A)
private val DarkConsoleRim = Color(0x2EFFFFFF)

@Composable
fun ExerciseDetailScreen(
    exercise: Exercise,
    library: ExerciseLibrary,
    preferredSex: ExerciseSex,
    routines: List<Routine>,
    isScreenActive: Boolean = true,
    onChangeSex: (ExerciseSex) -> Unit,
    onAddToRoutine: (Long, Exercise) -> Unit,
    onBack: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val pageBg = MaterialTheme.colorScheme.background
    val haptic = LocalHapticFeedback.current

    var playing by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1f) }
    var frame by remember(exercise.id) { mutableIntStateOf(0) }
    var seekTarget by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var selectedMuscle by remember(exercise.id) { mutableIntStateOf(0) }
    var selectedMistake by remember(exercise.id) { mutableStateOf<Exercise.Mistake?>(null) }
    var showWrongForm by remember(exercise.id) { mutableStateOf(true) }
    var playerError by remember(exercise.id) { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }
    var mount3DPlayer by remember { mutableStateOf(false) }
    var firstFrameReady by remember(exercise.id) { mutableStateOf(false) }
    var reveal3D by remember { mutableStateOf(false) }

    // Wait for enter slide transition before mounting GLSurfaceView, then lift curtain once first 3D frame renders
    LaunchedEffect(isScreenActive, exiting) {
        if (isScreenActive && !exiting) {
            delay(265L)
            mount3DPlayer = true
            // Safety fallback so curtain always lifts even if onFrame does not fire
            delay(450L)
            if (!exiting) reveal3D = true
        } else {
            reveal3D = false
            mount3DPlayer = false
        }
    }

    LaunchedEffect(mount3DPlayer, firstFrameReady, exiting) {
        if (mount3DPlayer && firstFrameReady && !exiting) {
            reveal3D = true
        }
    }

    val curtainAlpha by animateFloatAsState(
        targetValue = if (reveal3D) 0f else 1f,
        animationSpec = tween(180),
        label = "detail3DCurtain",
    )

    fun handleBack() {
        if (exiting) return
        exiting = true
        reveal3D = false
        mount3DPlayer = false
        onBack()
    }

    BackHandler(enabled = !exiting) {
        handleBack()
    }

    fun toggleMistake(mistake: Exercise.Mistake) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (mistake != selectedMistake) {
            selectedMistake = mistake
            showWrongForm = true
        } else if (showWrongForm) {
            showWrongForm = false
        } else {
            selectedMistake = null
        }
    }

    val consoleFill = if (isDark) DarkConsoleGlass else LightConsoleGlass
    val consoleRim = if (isDark) DarkConsoleRim else LightConsoleRim
    val primarySummary = remember(exercise.id) {
        exercise.muscles
            .sortedByDescending { it.share }
            .take(2)
            .joinToString(" • ") {
                "${ExerciseCatalogRepository.muscleLabelVi(it.name)} ${(it.share * 100).toInt()}%"
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .navigationBarsPadding(),
    ) {
        // 1. Immersive Full-Screen 3D Studio Viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 96.dp, bottom = if (exercise.mistakes.isNotEmpty()) 136.dp else 72.dp),
        ) {
            if (isScreenActive && !exiting && mount3DPlayer) {
                ExercisePlayer(
                    exercise = exercise,
                    library = library,
                    modifier = Modifier.fillMaxSize(),
                    sex = preferredSex,
                    playing = playing,
                    speed = speed,
                    frame = seekTarget,
                    mistake = selectedMistake,
                    wrong = showWrongForm,
                    muscle = selectedMuscle,
                    theme = if (isDark) ExerciseTheme.DARK else ExerciseTheme.LIGHT,
                    accent = CoralPrimary,
                    onMuscle = { selectedMuscle = it },
                    onFrame = { f ->
                        frame = f
                        if (!firstFrameReady) firstFrameReady = true
                    },
                    onError = { playerError = it.message ?: it.toString() },
                )
            }

            // Seamless edge fade + zero-flicker curtain reveal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val edgeFade = Brush.verticalGradient(
                            0.0f to pageBg,
                            0.08f to Color.Transparent,
                            0.88f to Color.Transparent,
                            1.0f to pageBg,
                        )
                        onDrawBehind {
                            drawRect(brush = edgeFade)
                            if (curtainAlpha > 0.005f) {
                                drawRect(color = pageBg.copy(alpha = curtainAlpha))
                            }
                        }
                    },
            )

            playerError?.let { err ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = "Không tải được mô hình 3D: $err",
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        // 2. Floating Top Bar + Muscle Activation Pills
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = ::handleBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (primarySummary.isNotEmpty()) {
                        Text(
                            text = primarySummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val isFemale = preferredSex == ExerciseSex.FEMALE
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChangeSex(if (isFemale) ExerciseSex.MALE else ExerciseSex.FEMALE)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp),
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

                if (routines.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PlayBtnFill)
                            .clickable { showAddDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.AddCircle,
                            contentDescription = "Thêm vào lịch tập",
                            tint = Color.White,
                            secondaryTint = Color.White.copy(alpha = 0.45f),
                            size = 20.dp,
                        )
                    }
                }
            }

            // Sleek Muscle Activation Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                exercise.muscles.forEachIndexed { idx, muscle ->
                    val muscleIndex = idx + 1
                    val pct = (muscle.share * 100).toInt()
                    val isSelected = selectedMuscle == muscleIndex
                    DetailFilterPill(
                        text = "${ExerciseCatalogRepository.muscleLabelVi(muscle.name)} $pct%",
                        selected = isSelected,
                        selectedColor = CoralPrimary,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMuscle = if (isSelected) 0 else muscleIndex
                        },
                    )
                }
            }
        }

        // 3. Bottom Unified Shadowless Gradient Studio Console
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Live Floating Form Status Pill above the console when comparing a mistake
            AnimatedVisibility(
                visible = selectedMistake != null,
                enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f),
                exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.9f),
            ) {
                val activeMistake = selectedMistake ?: return@AnimatedVisibility
                val badgeColor by animateColorAsState(
                    targetValue = if (showWrongForm) CoralPrimary else EmeraldGood,
                    animationSpec = tween(180),
                    label = "mistakeBadgeColor",
                )
                Surface(
                    shape = DetailPillShape,
                    color = badgeColor,
                ) {
                    Text(
                        text = if (showWrongForm) "Lỗi sai: ${activeMistake.label}" else "Form đúng: ${activeMistake.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            // Flat Frosted-Glass Console (Mistakes + Playback)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DetailConsoleShape)
                    .background(consoleFill)
                    .border(BorderStroke(0.85.dp, consoleRim), DetailConsoleShape)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (exercise.mistakes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(SolarOrangeSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Stars,
                                contentDescription = "So sánh lỗi sai",
                                tint = CoralPrimary,
                                size = 14.dp,
                            )
                        }

                        exercise.mistakes.forEach { mistake ->
                            val active = mistake == selectedMistake
                            val chipLabel = when {
                                !active -> mistake.label
                                showWrongForm -> "${mistake.label} • Sai"
                                else -> "${mistake.label} • Đúng"
                            }
                            DetailFilterPill(
                                text = chipLabel,
                                selected = active,
                                selectedColor = if (showWrongForm) CoralPrimary else EmeraldGood,
                                onClick = { toggleMistake(mistake) },
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }

                // Playback Controls Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PlayBtnFill)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                playing = !playing
                                seekTarget = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = playing,
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.78f))
                                    .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.78f))
                            },
                            label = "playPauseAnim",
                        ) { isPlaying ->
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Tạm dừng" else "Phát",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    val maxFrame = (exercise.frames - 1).coerceAtLeast(1)
                    SmoothFrameScrubber(
                        progressProvider = {
                            (frame.coerceIn(0, maxFrame).toFloat() / maxFrame.toFloat()).coerceIn(0f, 1f)
                        },
                        onSeek = { p ->
                            playing = false
                            seekTarget = (p * maxFrame).toInt().coerceIn(0, maxFrame)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    // 3-step Speed Pill (0.5× -> 1× -> 1.5×)
                    val speedLabel = when (speed) {
                        0.5f -> "0.5×"
                        1.5f -> "1.5×"
                        else -> "1×"
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            speed = when (speed) {
                                1f -> 0.5f
                                0.5f -> 1.5f
                                else -> 1f
                            }
                        },
                        shape = DetailPillShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.height(38.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = speedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (speed != 1f) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExerciseToRoutineDialog(
            exerciseName = exercise.name,
            routines = routines,
            onSelectRoutine = { routineId ->
                onAddToRoutine(routineId, exercise)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun SmoothFrameScrubber(
    progressProvider: () -> Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackBg = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val thumbFill = MaterialTheme.colorScheme.surface
    var isDragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(32.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onSeek((offset.x / w).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        onSeek((offset.x / w).coerceIn(0f, 1f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        onSeek((change.position.x / w).coerceIn(0f, 1f))
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = 6.dp.toPx()
            val thumbOuterR = if (isDragging) 9.5.dp.toPx() else 8.dp.toPx()
            val thumbInnerR = thumbOuterR - 2.6.dp.toPx()
            val pad = thumbOuterR
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val corner = CornerRadius(trackH / 2f, trackH / 2f)

            drawRoundRect(
                color = trackBg,
                topLeft = Offset(pad, centerY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = corner,
            )

            val progress = progressProvider().coerceIn(0f, 1f)
            val activeW = (usableW * progress).coerceIn(0f, usableW)
            if (activeW > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(SolarOrangeLight, CoralPrimary),
                        startX = pad,
                        endX = pad + activeW,
                    ),
                    topLeft = Offset(pad, centerY - trackH / 2f),
                    size = Size(activeW, trackH),
                    cornerRadius = corner,
                )
            }

            val thumbX = pad + activeW
            drawCircle(
                color = CoralPrimary,
                radius = thumbOuterR,
                center = Offset(thumbX, centerY),
            )
            drawCircle(
                color = thumbFill,
                radius = thumbInnerR,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@Composable
private fun DetailFilterPill(
    text: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) selectedColor else MaterialTheme.colorScheme.surface,
        animationSpec = tween(160),
        label = "detailPillBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(160),
        label = "detailPillText",
    )

    Surface(
        onClick = onClick,
        shape = DetailPillShape,
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun AddExerciseToRoutineDialog(
    exerciseName: String,
    routines: List<Routine>,
    onSelectRoutine: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = DetailDialogShape,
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(SolarOrangeSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Dumbbell,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 20.dp,
                            )
                        }
                        Column {
                            Text(
                                text = "Thêm vào lịch tập",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    routines.forEach { routine ->
                        Surface(
                            onClick = { onSelectRoutine(routine.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = routine.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${routine.exercises.size} bài tập hiện có",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                SolarIcon(
                                    icon = SolarIcons.AddCircle,
                                    contentDescription = null,
                                    tint = CoralPrimary,
                                    size = 20.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
