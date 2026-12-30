package com.lyang.fitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.RoutineExercise
import com.lyang.fitness.data.repository.CatalogState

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (initialRoutine == null) "Tạo lịch tập mới" else "Chỉnh sửa lịch tập",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(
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
                        }
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Lưu")
                    }
                },
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên lịch tập (vd: Push Day, Upper Body)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Ghi chú / Mục tiêu (tuỳ chọn)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Danh sách bài tập (${exercises.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedButton(onClick = { showPicker = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Thêm bài")
                    }
                }
            }

            itemsIndexed(exercises) { index, item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${index + 1}. ${item.exerciseName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    exercises = exercises.filterIndexed { i, _ -> i != index }
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Xoá bài")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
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
                                label = "Nghỉ (giây)",
                                value = item.restSeconds,
                                onChange = { v ->
                                    exercises = exercises.mapIndexed { i, e ->
                                        if (i == index) e.copy(restSeconds = v.coerceIn(15, 600)) else e
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                            )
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
private fun NumberChipField(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }
            text = digits
            digits.toIntOrNull()?.let(onChange)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.width(80.dp),
        shape = RoundedCornerShape(10.dp),
    )
}
