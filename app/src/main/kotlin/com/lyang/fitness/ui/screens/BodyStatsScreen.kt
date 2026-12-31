package com.lyang.fitness.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import com.lyang.fitness.data.model.BodyMetric
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.ChartPoint
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.AmberWarn
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BodyPillShape = RoundedCornerShape(50)
private val BodyZoneChipShape = RoundedCornerShape(16.dp)
private val BodyCardShape = RoundedCornerShape(24.dp)
private val BodyDialogShape = RoundedCornerShape(28.dp)
private val BodyInputShape = RoundedCornerShape(16.dp)

@Immutable
private enum class BodyZone(val labelVi: String, val targetMuscles: Set<String>) {
    ALL("Toàn thân", emptySet()),
    CHEST("Ngực", setOf("Chest")),
    WAIST("Eo", setOf("Core", "Obliques")),
    ARM("Bắp tay", setOf("Biceps", "Triceps")),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyStatsScreen(
    metrics: List<BodyMetric>,
    catalogState: CatalogState,
    exerciseLibrary: ExerciseLibrary,
    preferredSex: ExerciseSex,
    isScreenActive: Boolean = true,
    onChangeSex: (ExerciseSex) -> Unit,
    onAddMetric: (BodyMetric) -> Unit,
    onDeleteMetric: (Long) -> Unit,
    todayCalories: Int = 0,
    calorieGoal: Int = 2000,
    onOpenNutrition: () -> Unit = {},
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var selectedZone by remember { mutableStateOf(BodyZone.ALL) }
    var mount3DPlayer by remember { mutableStateOf(false) }
    var reveal3D by remember { mutableStateOf(false) }

    // Wait for tab transition (260ms) to finish before mounting GLSurfaceView,
    // then fade away the matching pageBg curtain for zero flicker.
    LaunchedEffect(isScreenActive) {
        if (isScreenActive) {
            delay(215L)
            mount3DPlayer = true
            delay(80L)
            reveal3D = true
        } else {
            reveal3D = false
            mount3DPlayer = false
        }
    }

    val curtainAlpha by animateFloatAsState(
        targetValue = if (reveal3D) 0f else 1f,
        animationSpec = tween(220),
        label = "body3DCurtain",
    )

    val latest = metrics.firstOrNull()
    val previous = metrics.getOrNull(1)
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val shortDate = remember { SimpleDateFormat("dd/MM", Locale.getDefault()) }

    val zoneExercises = remember(catalogState) {
        val list = (catalogState as? CatalogState.Ready)?.exercises.orEmpty()
        buildZoneExerciseMap(list)
    }
    val activeExercise = zoneExercises[selectedZone] ?: zoneExercises[BodyZone.ALL]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.BODY)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Frameless Full-Bleed 3D Body Studio (stays mounted while scrolling up/down!)
            FullBleed3DBodyHero(
                exercise = activeExercise,
                library = exerciseLibrary,
                preferredSex = preferredSex,
                show3DPlayer = isScreenActive && mount3DPlayer,
                curtainAlpha = curtainAlpha,
                selectedZone = selectedZone,
                latestMetric = latest,
                previousMetric = previous,
                onChangeSex = onChangeSex,
                onSelectZone = { zone ->
                    selectedZone = if (selectedZone == zone && zone != BodyZone.ALL) BodyZone.ALL else zone
                },
                onOpenAddDialog = { showAddDialog = true },
            )

            // 2. Seamless Adaptive Weight Trend Section
            if (latest != null) {
                val chronological = remember(metrics) { metrics.reversed() }
                val chartPoints = remember(chronological) {
                    chronological.map {
                        ChartPoint(
                            label = shortDate.format(Date(it.recordedAt)),
                            value = it.weightKg.toFloat(),
                        )
                    }
                }
                val delta = remember(latest, previous) {
                    if (previous != null) latest.weightKg - previous.weightKg else null
                }
                SeamlessWeightTrendCard(
                    latestWeight = latest.weightKg,
                    weightDelta = delta,
                    points = chartPoints,
                    onAddClick = { showAddDialog = true },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            } else {
                Surface(
                    shape = BodyCardShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SolarOrangeSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Scale,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 22.dp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Chưa có số đo cơ thể",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Bắt đầu ghi cân nặng & số đo vòng thật để theo dõi tiến bộ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 2b. Nutrition & AI Food Calorie Scanner Entry Card
            com.lyang.fitness.ui.components.CalorieScannerEntryCard(
                todayCalories = todayCalories,
                calorieGoal = calorieGoal,
                onClick = onOpenNutrition,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            // 3. Compact History Entry Card (opens virtualized Bottom Sheet on tap)
            if (metrics.isNotEmpty() && latest != null) {
                val latestDateStr = remember(latest.recordedAt) {
                    dateFormatter.format(Date(latest.recordedAt))
                }
                CompactHistoryTriggerCard(
                    totalCount = metrics.size,
                    latestSummary = "${formatBodyDecimal(latest.weightKg)} kg • $latestDateStr",
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Lịch sử ghi nhận",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${metrics.size} bản ghi thực tế",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = {
                            showHistorySheet = false
                            showAddDialog = true
                        },
                        shape = BodyPillShape,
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
                                size = 15.dp,
                            )
                            Text(
                                text = "Ghi mới",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                            )
                        }
                    }
                }

                if (metrics.isEmpty()) {
                    Text(
                        text = "Chưa có bản ghi nào.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    Surface(
                        shape = BodyCardShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(
                                items = metrics,
                                key = { _, item -> item.id },
                                contentType = { _, _ -> "sheet_metric_row" },
                            ) { index, item ->
                                BodyMetricTimelineRow(
                                    item = item,
                                    isLatest = index == 0,
                                    formattedDate = remember(item.recordedAt) {
                                        dateFormatter.format(Date(item.recordedAt))
                                    },
                                    onDelete = { onDeleteMetric(item.id) },
                                )
                                if (index < metrics.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBodyMetricDialog(
            defaultHeight = latest?.heightCm?.let { String.format(Locale.US, "%.0f", it) } ?: "",
            onDismiss = { showAddDialog = false },
            onSave = { metric ->
                onAddMetric(metric)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun FullBleed3DBodyHero(
    exercise: Exercise?,
    library: ExerciseLibrary,
    preferredSex: ExerciseSex,
    show3DPlayer: Boolean,
    curtainAlpha: Float,
    selectedZone: BodyZone,
    latestMetric: BodyMetric?,
    previousMetric: BodyMetric?,
    onChangeSex: (ExerciseSex) -> Unit,
    onSelectZone: (BodyZone) -> Unit,
    onOpenAddDialog: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val highlightMuscleIndex = remember(exercise, selectedZone) {
        if (exercise == null || selectedZone == BodyZone.ALL) 0
        else {
            val idx = exercise.muscles.indexOfFirst { it.name in selectedZone.targetMuscles }
            if (idx >= 0) idx + 1 else 1
        }
    }
    val weightDelta = remember(latestMetric, previousMetric) {
        if (latestMetric != null && previousMetric != null) {
            latestMetric.weightKg - previousMetric.weightKg
        } else null
    }
    val bmi = latestMetric?.bmi
    val bmiColor = when {
        bmi == null -> CoralPrimary
        bmi < 18.5 -> Color(0xFF0284C7)
        bmi < 23.0 -> EmeraldGood
        bmi < 25.0 -> AmberWarn
        else -> CoralPrimary
    }

    val pageBg = MaterialTheme.colorScheme.background

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Ultra-clean Top Utility Bar (no redundant page title — status pill + Nam/Nữ + Quick Add)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = BodyPillShape,
                color = if (selectedZone == BodyZone.ALL) MaterialTheme.colorScheme.surfaceVariant else SolarOrangeSoft,
                border = BorderStroke(
                    1.dp,
                    if (selectedZone == BodyZone.ALL) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    else CoralPrimary.copy(alpha = 0.35f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SolarIcon(
                        icon = SolarIcons.Stars,
                        contentDescription = null,
                        tint = CoralPrimary,
                        size = 14.dp,
                    )
                    Text(
                        text = if (selectedZone == BodyZone.ALL) "3D • Xoay 360°" else selectedZone.labelVi,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedZone == BodyZone.ALL) MaterialTheme.colorScheme.onSurface else CoralPrimary,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = BodyPillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        SexToggleChip(
                            label = "Nam",
                            selected = preferredSex == ExerciseSex.MALE,
                            onClick = { onChangeSex(ExerciseSex.MALE) },
                        )
                        SexToggleChip(
                            label = "Nữ",
                            selected = preferredSex == ExerciseSex.FEMALE,
                            onClick = { onChangeSex(ExerciseSex.FEMALE) },
                        )
                    }
                }

                Surface(
                    onClick = onOpenAddDialog,
                    shape = CircleShape,
                    color = CoralPrimary,
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SolarIcon(
                            icon = SolarIcons.AddCircle,
                            contentDescription = "Ghi mới",
                            tint = Color.White,
                            secondaryTint = Color.White.copy(alpha = 0.45f),
                            size = 20.dp,
                        )
                    }
                }
            }
        }

        // 2. 100% Unobstructed Frameless 3D Viewport with seamless top & bottom dissolve fades
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
        ) {
            if (exercise != null && show3DPlayer) {
                ExercisePlayer(
                    exercise = exercise,
                    library = library,
                    modifier = Modifier.fillMaxSize(),
                    sex = preferredSex,
                    playing = false,
                    speed = 1f,
                    frame = 0,
                    muscle = highlightMuscleIndex,
                    theme = if (isDark) ExerciseTheme.DARK else ExerciseTheme.LIGHT,
                    accent = CoralPrimary,
                )
            } else if (exercise == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Đang tải mô hình 3D...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Seamless top & bottom dissolve gradients + smooth reveal curtain (zero mount flicker!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val edgeFade = Brush.verticalGradient(
                            0.0f to pageBg,
                            0.12f to Color.Transparent,
                            0.82f to Color.Transparent,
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
        }

        // 2. Clean Below-Model Zone Selector Strip (zero overlap on 3D figure!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ZoneSelectorChip(
                label = "Toàn thân",
                value = latestMetric?.heightCm?.let { "${formatBodyDecimal(it)}cm" } ?: "3D",
                selected = selectedZone == BodyZone.ALL,
                onClick = { onSelectZone(BodyZone.ALL) },
                modifier = Modifier.weight(1f),
            )
            ZoneSelectorChip(
                label = "Ngực",
                value = latestMetric?.chestCm?.let { "${formatBodyDecimal(it)}cm" } ?: "--",
                selected = selectedZone == BodyZone.CHEST,
                onClick = { onSelectZone(BodyZone.CHEST) },
                modifier = Modifier.weight(1f),
            )
            ZoneSelectorChip(
                label = "Eo",
                value = latestMetric?.waistCm?.let { "${formatBodyDecimal(it)}cm" } ?: "--",
                selected = selectedZone == BodyZone.WAIST,
                onClick = { onSelectZone(BodyZone.WAIST) },
                modifier = Modifier.weight(1f),
            )
            ZoneSelectorChip(
                label = "Bắp tay",
                value = latestMetric?.armCm?.let { "${formatBodyDecimal(it)}cm" } ?: "--",
                selected = selectedZone == BodyZone.ARM,
                onClick = { onSelectZone(BodyZone.ARM) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(14.dp))

        // 3. Minimal Editorial Inline Stats Bar (clean typography + hairline dividers, not heavy cards)
        val weightSub = when {
            weightDelta != null && kotlin.math.abs(weightDelta) >= 0.05 -> {
                val sign = if (weightDelta > 0) "+" else ""
                "${sign}${formatBodyDecimal(weightDelta)} kg"
            }
            latestMetric != null -> "Mới nhất"
            else -> "Chạm thêm"
        }
        val thirdLabel = if (latestMetric?.bodyFatPct != null) "Mỡ cơ thể" else "Chiều cao"
        val thirdValue = when {
            latestMetric?.bodyFatPct != null -> "${formatBodyDecimal(latestMetric.bodyFatPct)}%"
            latestMetric?.heightCm != null -> "${formatBodyDecimal(latestMetric.heightCm)} cm"
            else -> "—"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(BodyCardShape)
                .clickable(onClick = onOpenAddDialog)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InlineStatColumn(
                label = "Cân nặng",
                value = latestMetric?.let { "${formatBodyDecimal(it.weightKg)} kg" } ?: "—",
                caption = weightSub,
                captionColor = EmeraldGood,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            )
            InlineStatColumn(
                label = "BMI",
                value = bmi?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                caption = bmi?.let(::bmiCategoryVi) ?: "Nhập chiều cao",
                captionColor = bmiColor,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            )
            InlineStatColumn(
                label = thirdLabel,
                value = thirdValue,
                caption = if (latestMetric?.bodyFatPct != null) "Body fat" else "Cơ thể",
                captionColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ZoneSelectorChip(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) CoralPrimary else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(180),
        label = "zoneChipBg",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "zoneChipLabel",
    )
    val valueColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "zoneChipVal",
    )

    Surface(
        onClick = onClick,
        shape = BodyZoneChipShape,
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InlineStatColumn(
    label: String,
    value: String,
    caption: String,
    captionColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = captionColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SeamlessWeightTrendCard(
    latestWeight: Double,
    weightDelta: Double?,
    points: List<ChartPoint>,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val dotCenter = MaterialTheme.colorScheme.surface

    Surface(
        shape = BodyCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: title + latest weight + delta / quick add
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Xu hướng cân nặng",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${formatBodyDecimal(latestWeight)} kg",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (weightDelta != null && kotlin.math.abs(weightDelta) >= 0.05) {
                            val sign = if (weightDelta > 0) "+" else ""
                            val deltaColor = if (weightDelta <= 0) EmeraldGood else CoralPrimary
                            Surface(
                                shape = BodyPillShape,
                                color = deltaColor.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "$sign${formatBodyDecimal(weightDelta)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onAddClick,
                    shape = BodyPillShape,
                    color = SolarOrangeSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SolarIcon(
                            icon = SolarIcons.AddCircle,
                            contentDescription = null,
                            tint = CoralPrimary,
                            size = 14.dp,
                        )
                        Text(
                            text = "Ghi mới",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CoralPrimary,
                        )
                    }
                }
            }

            if (points.size >= 2) {
                val minVal = points.minOf { it.value }
                val maxVal = points.maxOf { it.value }
                val span = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                ) {
                    val padX = 10.dp.toPx()
                    val padY = 12.dp.toPx()
                    val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padY * 2).coerceAtLeast(1f)

                    for (i in 0..2) {
                        val y = padY + chartH * (i / 2f)
                        drawLine(
                            color = gridColor,
                            start = Offset(padX, y),
                            end = Offset(size.width - padX, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    val coords = points.mapIndexed { idx, pt ->
                        val x = padX + chartW * (idx.toFloat() / (points.size - 1).toFloat())
                        val norm = (pt.value - minVal) / span
                        val y = padY + chartH * (1f - norm)
                        Offset(x, y)
                    }

                    // Smooth cubic curve
                    val strokePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coords.last().x, padY + chartH)
                        lineTo(coords.first().x, padY + chartH)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(CoralPrimary.copy(alpha = 0.22f), Color.Transparent),
                            startY = padY,
                            endY = padY + chartH,
                        ),
                    )
                    drawPath(
                        path = strokePath,
                        color = CoralPrimary,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    coords.forEach { pt ->
                        drawCircle(color = CoralPrimary, radius = 4.5.dp.toPx(), center = pt)
                        drawCircle(color = dotCenter, radius = 2.dp.toPx(), center = pt)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${points.first().label} • Thấp ${String.format(Locale.US, "%.1f", minVal)} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${points.last().label} • Cao ${String.format(Locale.US, "%.1f", maxVal)} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                // Clean, compact single-record baseline instead of a giant empty chart box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CoralPrimary),
                        )
                        Text(
                            text = "Đã ghi mốc đầu tiên (${points.firstOrNull()?.label ?: ""}). Ghi thêm 1 lần nữa để vẽ biểu đồ xu hướng.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHistoryTriggerCard(
    totalCount: Int,
    latestSummary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = BodyCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(BodyCardShape),
        ) {
            // Engraved Solar Clock watermark tucked into bottom-right corner
            SolarIcon(
                icon = SolarIcons.Clock,
                contentDescription = null,
                tint = CoralPrimary.copy(alpha = 0.12f),
                secondaryTint = CoralPrimary.copy(alpha = 0.05f),
                size = 56.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 12.dp)
                    .graphicsLayer { rotationZ = -12f },
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Lịch sử ghi nhận",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = BodyPillShape,
                            color = SolarOrangeSoft,
                        ) {
                            Text(
                                text = "$totalCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = CoralPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "Gần nhất: $latestSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    SolarIcon(
                        icon = SolarIcons.ArrowRight,
                        contentDescription = "Mở lịch sử",
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 17.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BodyMetricTimelineRow(
    item: BodyMetric,
    isLatest: Boolean,
    formattedDate: String,
    onDelete: () -> Unit,
) {
    val extras = remember(item) {
        buildList {
            item.bmi?.let { add("BMI ${String.format(Locale.US, "%.1f", it)}") }
            item.bodyFatPct?.let { add("Mỡ ${formatBodyDecimal(it)}%") }
            item.chestCm?.let { add("Ngực ${formatBodyDecimal(it)}") }
            item.waistCm?.let { add("Eo ${formatBodyDecimal(it)}") }
            item.armCm?.let { add("Tay ${formatBodyDecimal(it)}") }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Timeline indicator dot
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isLatest) CoralPrimary else MaterialTheme.colorScheme.outline),
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${formatBodyDecimal(item.weightKg)} kg",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "• $formattedDate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isLatest) {
                    Surface(
                        shape = BodyPillShape,
                        color = SolarOrangeSoft,
                    ) {
                        Text(
                            text = "Mới nhất",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            if (extras.isNotEmpty()) {
                Text(
                    text = extras.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.notes.isNotBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            SolarIcon(
                icon = SolarIcons.Trash,
                contentDescription = "Xoá",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun SexToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) CoralPrimary else Color.Transparent,
        animationSpec = tween(180),
        label = "sexBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "sexText",
    )
    Box(
        modifier = Modifier
            .clip(BodyPillShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
        )
    }
}

@Composable
private fun AddBodyMetricDialog(
    defaultHeight: String,
    onDismiss: () -> Unit,
    onSave: (BodyMetric) -> Unit,
) {
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf(defaultHeight) }
    var bodyFat by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    fun parse(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

    val parsedWeight = parse(weight)
    val parsedHeight = parse(height)
    val liveBmi = remember(parsedWeight, parsedHeight) {
        if (parsedWeight != null && parsedHeight != null && parsedHeight > 50.0) {
            val m = parsedHeight / 100.0
            parsedWeight / (m * m)
        } else null
    }
    val liveBmiColor = when {
        liveBmi == null -> CoralPrimary
        liveBmi < 18.5 -> Color(0xFF0284C7)
        liveBmi < 23.0 -> EmeraldGood
        liveBmi < 25.0 -> AmberWarn
        else -> CoralPrimary
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = BodyDialogShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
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
                                icon = SolarIcons.Scale,
                                contentDescription = null,
                                tint = CoralPrimary,
                                size = 22.dp,
                            )
                        }
                        Column {
                            Text(
                                text = "Ghi chỉ số cơ thể",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Cập nhật số đo thực tế hôm nay",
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

                // Live BMI preview strip (smooth expand/collapse when weight & height are valid)
                AnimatedVisibility(
                    visible = liveBmi != null,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(140)),
                ) {
                    val bmiVal = liveBmi ?: return@AnimatedVisibility
                    Surface(
                        shape = BodyInputShape,
                        color = liveBmiColor.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, liveBmiColor.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "BMI dự kiến",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", bmiVal),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = liveBmiColor,
                                )
                                Surface(
                                    shape = BodyPillShape,
                                    color = liveBmiColor,
                                ) {
                                    Text(
                                        text = bmiCategoryVi(bmiVal),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 1: Core metrics
                Text(
                    text = "CHỈ SỐ CHÍNH",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemedMetricInput(
                        label = "Cân nặng *",
                        value = weight,
                        onValueChange = { weight = it },
                        unit = "kg",
                        placeholder = "68.5",
                        modifier = Modifier.weight(1f),
                    )
                    ThemedMetricInput(
                        label = "Chiều cao",
                        value = height,
                        onValueChange = { height = it },
                        unit = "cm",
                        placeholder = "172",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Section 2: Measurements & Body Fat
                Text(
                    text = "SỐ ĐO VÒNG & % MỠ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemedMetricInput(
                        label = "Mỡ cơ thể",
                        value = bodyFat,
                        onValueChange = { bodyFat = it },
                        unit = "%",
                        placeholder = "16.0",
                        modifier = Modifier.weight(1f),
                    )
                    ThemedMetricInput(
                        label = "Vòng eo",
                        value = waist,
                        onValueChange = { waist = it },
                        unit = "cm",
                        placeholder = "76",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemedMetricInput(
                        label = "Vòng ngực",
                        value = chest,
                        onValueChange = { chest = it },
                        unit = "cm",
                        placeholder = "98",
                        modifier = Modifier.weight(1f),
                    )
                    ThemedMetricInput(
                        label = "Bắp tay",
                        value = arm,
                        onValueChange = { arm = it },
                        unit = "cm",
                        placeholder = "36",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Notes input
                ThemedMetricInput(
                    label = "Ghi chú",
                    value = notes,
                    onValueChange = { notes = it },
                    unit = "",
                    placeholder = "Cảm nhận hôm nay (tuỳ chọn)...",
                    keyboardType = KeyboardType.Text,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(2.dp))

                // Footer CTA buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = onDismiss,
                        shape = BodyPillShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Huỷ",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Button(
                        enabled = parsedWeight != null,
                        onClick = {
                            val w = parsedWeight ?: return@Button
                            onSave(
                                BodyMetric(
                                    weightKg = w,
                                    heightCm = parsedHeight,
                                    bodyFatPct = parse(bodyFat),
                                    chestCm = parse(chest),
                                    waistCm = parse(waist),
                                    armCm = parse(arm),
                                    notes = notes.trim(),
                                )
                            )
                        },
                        shape = BodyPillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp),
                    ) {
                        Text(
                            text = "Lưu chỉ số",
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
private fun ThemedMetricInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = tween(160),
        label = "inputBorder",
    )

    Surface(
        shape = BodyInputShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) CoralPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        cursorBrush = SolidColor(CoralPrimary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        textStyle = TextStyle(
                            fontSize = if (keyboardType == KeyboardType.Decimal) 17.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                    )
                }
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Picks clean standing/bodyweight 3D exercises from the loaded catalog for each body zone
 * so tapping Ngực / Eo / Bắp tay highlights that exact muscle region on the 3D model.
 */
private fun buildZoneExerciseMap(exercises: List<Exercise>): Map<BodyZone, Exercise> {
    if (exercises.isEmpty()) return emptyMap()

    fun pickFor(muscles: Set<String>, preferKeywords: List<String>): Exercise? {
        val candidates = exercises.filter { ex ->
            ex.muscles.any { it.name in muscles && it.share >= 0.4f }
        }
        return preferKeywords.firstNotNullOfOrNull { kw ->
            candidates.firstOrNull { it.name.lowercase().contains(kw) }
        } ?: candidates.firstOrNull()
    }

    val standingAll = exercises.firstOrNull {
        val n = it.name.lowercase()
        n.contains("arm circles") || n.contains("jumping jack") || n.contains("bodyweight squat")
    } ?: exercises.first()

    return buildMap {
        put(BodyZone.ALL, standingAll)
        pickFor(BodyZone.CHEST.targetMuscles, listOf("standing", "cable fly", "push-up", "chest"))
            ?.let { put(BodyZone.CHEST, it) }
        pickFor(BodyZone.WAIST.targetMuscles, listOf("standing", "twist", "side bend", "core", "plank"))
            ?.let { put(BodyZone.WAIST, it) }
        pickFor(BodyZone.ARM.targetMuscles, listOf("hammer curl", "bicep curl", "curl", "tricep"))
            ?.let { put(BodyZone.ARM, it) }
    }
}

private fun formatBodyDecimal(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

private fun bmiCategoryVi(bmi: Double): String = when {
    bmi < 18.5 -> "Thiếu cân"
    bmi < 23.0 -> "Bình thường"
    bmi < 25.0 -> "Thừa cân nhẹ"
    else -> "Thừa cân"
}
