package com.lyang.fitness.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import kotlinx.coroutines.flow.StateFlow
import com.lyang.fitness.data.model.ActiveExerciseBlock
import com.lyang.fitness.data.model.ActiveWorkoutState
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarAccentTint
import com.lyang.fitness.ui.theme.SolarOrangeLight
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

private val ActivePillShape = RoundedCornerShape(50)
private val ActiveHudShape = RoundedCornerShape(26.dp)
private val ActiveCardShape = RoundedCornerShape(24.dp)
private val ActiveSetInputShape = RoundedCornerShape(12.dp)
private val ActiveDialogShape = RoundedCornerShape(28.dp)

private val FinishBtnGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(SolarOrangeLight, CoralPrimary, CoralDark),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    workout: ActiveWorkoutState,
    elapsedSecondsFlow: StateFlow<Long>,
    restTimerSecondsFlow: StateFlow<Int>,
    restTimerTotalFlow: StateFlow<Int>,
    catalogState: CatalogState,
    exerciseLibrary: ExerciseLibrary,
    preferredSex: ExerciseSex,
    findExercise: (String) -> Exercise?,
    onAddExercise: (Exercise) -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onUpdateSet: (Int, Int, String?, String?, Boolean?) -> Unit,
    onAddSet: (Int) -> Unit,
    onRemoveSet: (Int, Int) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onStartRest: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onStopRest: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    onMinimize: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var pendingRestSeconds by remember { mutableStateOf<Int?>(null) }
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        pendingRestSeconds?.let { sec ->
            onStartRest(sec)
            pendingRestSeconds = null
        }
    }

    fun triggerRestTimer(sec: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingRestSeconds = sec
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStartRest(sec)
        }
    }
    var showPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var previewExercise by remember { mutableStateOf<Exercise?>(null) }

    val totalPlannedSets = remember(workout.exercises) {
        workout.exercises.sumOf { it.sets.size }
    }
    val completedSets = workout.completedSetsCount
    val progressFraction = if (totalPlannedSets > 0) {
        (completedSets.toFloat() / totalPlannedSets.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.ACTIVE_WORKOUT)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // 1. Clean Minimal Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onMinimize,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(40.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Thu gọn",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Surface(
                    onClick = { showDiscardConfirm = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(40.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SolarIcon(
                            icon = SolarIcons.Trash,
                            contentDescription = "Huỷ buổi tập",
                            tint = MaterialTheme.colorScheme.error,
                            size = 18.dp,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .pressScale(0.94f)
                        .clip(ActivePillShape)
                        .background(FinishBtnGradient)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFinish()
                        }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Hoàn thành",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }

            // 2. Scrollable Live Studio Content
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Dark Live Studio HUD (Stopwatch + Progress Bar + Morphing Rest Timer!)
                item(key = "live_hud", contentType = "hud") {
                    LiveSessionHudCard(
                        elapsedSecondsFlow = elapsedSecondsFlow,
                        completedSets = completedSets,
                        totalSets = totalPlannedSets,
                        totalVolumeKg = workout.totalVolume,
                        progressFraction = progressFraction,
                        restTimerSecondsFlow = restTimerSecondsFlow,
                        restTimerTotalFlow = restTimerTotalFlow,
                        onStartRest = ::triggerRestTimer,
                        onAdjustRest = { delta ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustRest(delta)
                        },
                        onStopRest = onStopRest,
                    )
                }

                if (workout.exercises.isEmpty()) {
                    item(key = "empty_active") {
                        Surface(
                            onClick = { showPicker = true },
                            shape = ActiveCardShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(0.98f),
                        ) {
                            Column(
                                modifier = Modifier.padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(SolarOrangeSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SolarIcon(
                                        icon = SolarIcons.Dumbbell,
                                        contentDescription = null,
                                        tint = CoralPrimary,
                                        size = 26.dp,
                                    )
                                }
                                Text(
                                    text = "Sẵn sàng bắt đầu buổi tập",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "Chạm để chọn bài từ thư viện 3D và ghi nhận mức tạ thực tế.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = workout.exercises,
                        key = { idx, block -> "${block.exerciseId}_$idx" },
                    ) { exIdx, block ->
                        ActiveExerciseCard(
                            index = exIdx + 1,
                            block = block,
                            canPreview3d = findExercise(block.exerciseId) != null,
                            onPreview3d = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                previewExercise = findExercise(block.exerciseId)
                            },
                            onRemoveExercise = { onRemoveExercise(exIdx) },
                            onUpdateSet = { setIdx, w, r, done ->
                                onUpdateSet(exIdx, setIdx, w, r, done)
                            },
                            onAddSet = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddSet(exIdx)
                            },
                            onRemoveSet = { setIdx -> onRemoveSet(exIdx, setIdx) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                // Add Exercise CTA Pill
                item(key = "add_exercise_btn") {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showPicker = true
                        },
                        shape = ActivePillShape,
                        color = SolarOrangeSoft,
                        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressScale(0.97f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.AddCircle,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 19.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Thêm bài tập từ thư viện 3D",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                            )
                        }
                    }
                }

                // Notes soft-filled card
                item(key = "workout_notes") {
                    Surface(
                        shape = ActiveCardShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Ghi chú buổi tập",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (workout.notes.isEmpty()) {
                                    Text(
                                        text = "Cảm giác tập, độ nặng, lưu ý cho buổi sau...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    )
                                }
                                BasicTextField(
                                    value = workout.notes,
                                    onValueChange = onUpdateNotes,
                                    maxLines = 3,
                                    cursorBrush = SolidColor(CoralPrimary),
                                    textStyle = TextStyle(
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ExerciseLibraryScreen(
                catalogState = catalogState,
                exerciseLibrary = exerciseLibrary,
                preferredSex = preferredSex,
                pickerMode = true,
                onSelectExercise = { ex ->
                    onAddExercise(ex)
                    showPicker = false
                },
            )
        }
    }

    previewExercise?.let { ex ->
        val isDark = isSystemInDarkTheme()
        Dialog(
            onDismissRequest = { previewExercise = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = ActiveDialogShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = ex.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { previewExercise = null },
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(20.dp)),
                    ) {
                        ExercisePlayer(
                            exercise = ex,
                            library = exerciseLibrary,
                            modifier = Modifier.fillMaxSize(),
                            sex = preferredSex,
                            playing = true,
                            theme = if (isDark) ExerciseTheme.DARK else ExerciseTheme.LIGHT,
                            accent = CoralPrimary,
                        )
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        Dialog(
            onDismissRequest = { showDiscardConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = ActiveDialogShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Huỷ buổi tập này?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Dữ liệu các set bạn vừa nhập trong buổi này sẽ không được lưu lại.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = { showDiscardConfirm = false },
                            shape = ActivePillShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Tập tiếp",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Button(
                            onClick = {
                                showDiscardConfirm = false
                                onDiscard()
                            },
                            shape = ActivePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Text(
                                text = "Huỷ buổi",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSessionHudCard(
    elapsedSecondsFlow: StateFlow<Long>,
    completedSets: Int,
    totalSets: Int,
    totalVolumeKg: Double,
    progressFraction: Float,
    restTimerSecondsFlow: StateFlow<Int>,
    restTimerTotalFlow: StateFlow<Int>,
    onStartRest: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onStopRest: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "liveBeacon")
    val beaconAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beaconAlpha",
    )
    val smoothProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "sessionProgress",
    )
    val volumeFormatted = remember(totalVolumeKg) {
        NumberFormat.getIntegerInstance(Locale.US).format(totalVolumeKg.toLong())
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ActiveHudShape)
            .drawWithCache {
                val bg = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0E131F),
                        Color(0xFF192338),
                        Color(0xFF23324D),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val glow = Brush.radialGradient(
                    colors = listOf(CoralPrimary.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.2f),
                    radius = size.width * 0.55f,
                )
                onDrawBehind {
                    drawRect(brush = bg)
                    drawRect(brush = glow)
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Row: Pulsing LIVE indicator + Stopwatch + Real Volume & Sets
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer { alpha = beaconAlpha }
                                .clip(CircleShape)
                                .background(CoralPrimary),
                        )
                        Text(
                            text = "ĐANG TẬP LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold,
                            color = SolarAccentTint,
                        )
                    }

                    LiveHudStopwatchText(elapsedSecondsFlow = elapsedSecondsFlow)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    HudMiniStat(
                        value = if (totalSets > 0) "$completedSets/$totalSets" else "$completedSets",
                        label = "SET",
                    )
                    HudMiniStat(
                        value = "$volumeFormatted",
                        label = "KG TẠ",
                    )
                }
            }

            // Smooth Animated Session Completion Bar
            if (totalSets > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(ActivePillShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(smoothProgress)
                            .fillMaxHeight()
                            .clip(ActivePillShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(SolarOrangeLight, CoralPrimary),
                                )
                            ),
                    )
                }
            }

            // Morphing Rest Timer / Quick Rest Bar isolated in its own recomposition scope!
            HudRestTimerSection(
                restTimerSecondsFlow = restTimerSecondsFlow,
                restTimerTotalFlow = restTimerTotalFlow,
                onStartRest = onStartRest,
                onAdjustRest = onAdjustRest,
                onStopRest = onStopRest,
            )
        }
    }
}

@Composable
private fun LiveHudStopwatchText(elapsedSecondsFlow: StateFlow<Long>) {
    val elapsedSeconds by elapsedSecondsFlow.collectAsStateWithLifecycle()
    Text(
        text = formatDuration(elapsedSeconds),
        fontSize = 30.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.5).sp,
        color = Color.White,
    )
}

@Composable
private fun HudRestTimerSection(
    restTimerSecondsFlow: StateFlow<Int>,
    restTimerTotalFlow: StateFlow<Int>,
    onStartRest: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onStopRest: () -> Unit,
) {
    val restTimerSeconds by restTimerSecondsFlow.collectAsStateWithLifecycle()
    val restTimerTotal by restTimerTotalFlow.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = restTimerSeconds > 0,
        transitionSpec = {
            (fadeIn(tween(200)) + expandVertically(tween(200)))
                .togetherWith(fadeOut(tween(150)) + shrinkVertically(tween(150)))
        },
        label = "hudRestMorph",
    ) { isResting ->
        if (isResting) {
            val restTarget = (restTimerSeconds.toFloat() / restTimerTotal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val restSmooth by animateFloatAsState(
                targetValue = restTarget,
                animationSpec = tween(420),
                label = "hudRestBar",
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoralPrimary.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Stopwatch,
                                contentDescription = null,
                                tint = SolarAccentTint,
                                size = 16.dp,
                            )
                            Text(
                                text = "Nghỉ ${formatDuration(restTimerSeconds.toLong())}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DarkHudActionChip("-15s") { onAdjustRest(-15) }
                            DarkHudActionChip("+15s") { onAdjustRest(15) }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable(onClick = onStopRest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Bỏ qua",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(ActivePillShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(restSmooth)
                                .fillMaxHeight()
                                .clip(ActivePillShape)
                                .background(CoralPrimary),
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SolarIcon(
                        icon = SolarIcons.Stopwatch,
                        contentDescription = null,
                        tint = SolarAccentTint,
                        size = 15.dp,
                    )
                    Text(
                        text = "Nghỉ nhanh",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60, 90, 120, 180).forEach { sec ->
                        DarkHudActionChip("${sec}s") { onStartRest(sec) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
            color = Color.White.copy(alpha = 0.58f),
        )
    }
}

@Composable
private fun DarkHudActionChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ActivePillShape,
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.pressScale(0.92f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun ActiveExerciseCard(
    index: Int,
    block: ActiveExerciseBlock,
    canPreview3d: Boolean,
    onPreview3d: () -> Unit,
    onRemoveExercise: () -> Unit,
    onUpdateSet: (Int, String?, String?, Boolean?) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    // Defer expanding card #1 until after the 260ms page-slide completes so Frame-0 has 0 BasicTextFields
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index == 1) {
            delay(270L)
            expanded = true
        }
    }

    val doneCount = block.sets.count { it.completed }
    val allDone = block.sets.isNotEmpty() && doneCount == block.sets.size

    val badgeBg by animateColorAsState(
        targetValue = if (allDone) EmeraldGood else SolarOrangeSoft,
        animationSpec = tween(220),
        label = "exBadgeBg",
    )
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "chevronRot",
    )
    val borderCol by animateColorAsState(
        targetValue = if (allDone) EmeraldGood.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "exBorderCol",
    )

    Surface(
        shape = ActiveCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (allDone) 1.5.dp else 1.dp, borderCol),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Header (tappable to collapse/expand — rounded clip so hover/ripple never bleeds square!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = allDone,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.6f))
                                .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120)))
                        },
                        label = "exDoneBadge",
                    ) { finished ->
                        if (finished) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Hoàn thành",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                text = "$index",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CoralPrimary,
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.exerciseName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (allDone) "Đã xong $doneCount/${block.sets.size} set ✓"
                        else "$doneCount / ${block.sets.size} set",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allDone) EmeraldGood else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (canPreview3d) {
                    Surface(
                        onClick = onPreview3d,
                        shape = ActivePillShape,
                        color = SolarOrangeSoft,
                        modifier = Modifier.pressScale(0.92f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Stars,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 13.dp,
                            )
                            Text(
                                text = "3D",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = CoralPrimary,
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Thu gọn / Mở rộng",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRot },
                )
            }

            // Smooth collapsible Set Table
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "SET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(34.dp),
                        )
                        Text(
                            text = "TẠ (KG)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "REP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "XONG",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(42.dp),
                        )
                    }

                    block.sets.forEachIndexed { setIdx, entry ->
                        val rowBg by animateColorAsState(
                            targetValue = if (entry.completed) EmeraldGood.copy(alpha = 0.13f) else Color.Transparent,
                            animationSpec = tween(180),
                            label = "setRowBg_$setIdx",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(rowBg)
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${entry.setNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (entry.completed) EmeraldGood else MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            CompactSetInput(
                                value = entry.weightInput,
                                placeholder = "0",
                                keyboardType = KeyboardType.Decimal,
                                onValueChange = { onUpdateSet(setIdx, it, null, null) },
                                modifier = Modifier.weight(1f),
                            )

                            CompactSetInput(
                                value = entry.repsInput,
                                placeholder = "10",
                                keyboardType = KeyboardType.Number,
                                onValueChange = { onUpdateSet(setIdx, null, it.filter(Char::isDigit), null) },
                                modifier = Modifier.weight(1f),
                            )

                            val checkBg by animateColorAsState(
                                targetValue = if (entry.completed) EmeraldGood else MaterialTheme.colorScheme.surface,
                                animationSpec = tween(160),
                                label = "checkBg_$setIdx",
                            )
                            val checkScale by animateFloatAsState(
                                targetValue = if (entry.completed) 1.1f else 1f,
                                animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
                                label = "checkScale_$setIdx",
                            )
                            Box(
                                modifier = Modifier.width(42.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSet(setIdx, null, null, !entry.completed)
                                    },
                                    shape = CircleShape,
                                    color = checkBg,
                                    border = if (entry.completed) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                    ),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .graphicsLayer {
                                            scaleX = checkScale
                                            scaleY = checkScale
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Hoàn thành set",
                                            tint = if (entry.completed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Controls: Add set, Remove set, Delete Exercise
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = onAddSet,
                                shape = ActivePillShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier.pressScale(0.95f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    SolarIcon(
                                        icon = SolarIcons.AddCircle,
                                        contentDescription = null,
                                        tint = CoralPrimary,
                                        size = 15.dp,
                                    )
                                    Text(
                                        text = "Thêm set",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            if (block.sets.size > 1) {
                                Surface(
                                    onClick = { onRemoveSet(block.sets.lastIndex) },
                                    shape = ActivePillShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.pressScale(0.95f),
                                ) {
                                    Text(
                                        text = "Bớt set",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        IconButton(onClick = onRemoveExercise, modifier = Modifier.size(32.dp)) {
                            SolarIcon(
                                icon = SolarIcons.Trash,
                                contentDescription = "Xoá bài",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 18.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSetInput(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = tween(150),
        label = "setInputBorder",
    )

    Surface(
        shape = ActiveSetInputShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.height(38.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(CoralPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
    }
}
