package com.lyang.fitness.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.RoutineExercise
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.SolarOrangeSoft

private val EditorPillShape = RoundedCornerShape(50)
private val EditorCardShape = RoundedCornerShape(22.dp)
private val EditorInputShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    initialRoutine: Routine?,
    catalogState: CatalogState,
    onSave: (Routine) -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(initialRoutine?.id) { mutableStateOf(initialRoutine?.name ?: "") }
    var description by remember(initialRoutine?.id) { mutableStateOf(initialRoutine?.description ?: "") }
    var exercises by remember(initialRoutine?.id) {
        mutableStateOf(initialRoutine?.exercises ?: emptyList())
    }
    var showPicker by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.LIBRARY)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
        // 1. Custom Clean Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.size(38.dp),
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

            Text(
                text = if (initialRoutine == null) "Tạo lịch tập mới" else "Chỉnh sửa lịch tập",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Routine(
                            id = initialRoutine?.id ?: 0L,
                            name = name.trim(),
                            description = description.trim(),
                            createdAt = initialRoutine?.createdAt ?: System.currentTimeMillis(),
                            exercises = exercises.mapIndexed { idx, ex -> ex.copy(orderIndex = idx) },
                        )
                    )
                    onBack()
                },
                shape = EditorPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                modifier = Modifier.height(38.dp),
            ) {
                Text(
                    text = "Lưu",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // 2. Editor Form & Exercise List
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "name_input") {
                EditorSoftInput(
                    label = "Tên lịch tập *",
                    value = name,
                    placeholder = "vd: Push Day, Upper Body, Chân & Mông...",
                    onValueChange = { name = it },
                )
            }

            item(key = "desc_input") {
                EditorSoftInput(
                    label = "Ghi chú / Mục tiêu",
                    value = description,
                    placeholder = "Tập trung tăng sức mạnh hoặc hypertrophy (tuỳ chọn)...",
                    onValueChange = { description = it },
                    maxLines = 2,
                )
            }

            item(key = "exercises_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Danh sách bài tập (${exercises.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    Surface(
                        onClick = { showPicker = true },
                        shape = EditorPillShape,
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
                                text = "Thêm bài",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                            )
                        }
                    }
                }
            }

            if (exercises.isEmpty()) {
                item(key = "empty_routine_exercises") {
                    Surface(
                        onClick = { showPicker = true },
                        shape = EditorCardShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(SolarOrangeSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                SolarIcon(
                                    icon = SolarIcons.Dumbbell,
                                    contentDescription = null,
                                    tint = CoralPrimary,
                                    size = 22.dp,
                                )
                            }
                            Text(
                                text = "Chưa có bài tập nào",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Chạm để chọn bài tập từ thư viện 3D",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = exercises,
                    key = { idx, item -> "${item.exerciseId}_$idx" },
                ) { index, item ->
                    Surface(
                        shape = EditorCardShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(SolarOrangeSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CoralPrimary,
                                    )
                                }
                                Text(
                                    text = item.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        exercises = exercises.filterIndexed { i, _ -> i != index }
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    SolarIcon(
                                        icon = SolarIcons.Trash,
                                        contentDescription = "Xoá bài",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 18.dp,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumberChipField(
                                    label = "Set",
                                    value = item.targetSets,
                                    onChange = { v ->
                                        exercises = exercises.mapIndexed { i, e ->
                                            if (i == index) e.copy(targetSets = v.coerceIn(1, 20)) else e
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                NumberChipField(
                                    label = "Rep",
                                    value = item.targetReps,
                                    onChange = { v ->
                                        exercises = exercises.mapIndexed { i, e ->
                                            if (i == index) e.copy(targetReps = v.coerceIn(1, 100)) else e
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                NumberChipField(
                                    label = "Nghỉ (s)",
                                    value = item.restSeconds,
                                    onChange = { v ->
                                        exercises = exercises.mapIndexed { i, e ->
                                            if (i == index) e.copy(restSeconds = v.coerceIn(15, 600)) else e
                                        }
                                    },
                                    modifier = Modifier.weight(1.1f),
                                )
                            }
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
                pickerMode = true,
                onSelectExercise = { chosen ->
                    exercises = exercises + RoutineExercise(
                        exerciseId = chosen.id,
                        exerciseName = chosen.name,
                        orderIndex = exercises.size,
                        targetSets = 3,
                        targetReps = 10,
                        restSeconds = 90,
                    )
                    showPicker = false
                },
            )
        }
    }
}

@Composable
private fun EditorSoftInput(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    maxLines: Int = 1,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = tween(160),
        label = "editorBorder",
    )

    Surface(
        shape = EditorInputShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) CoralPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        maxLines = maxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = maxLines == 1,
                    maxLines = maxLines,
                    cursorBrush = SolidColor(CoralPrimary),
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
        }
    }
}

@Composable
private fun NumberChipField(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }
                    text = digits
                    digits.toIntOrNull()?.let(onChange)
                },
                singleLine = true,
                cursorBrush = SolidColor(CoralPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.width(64.dp),
            )
        }
    }
}
