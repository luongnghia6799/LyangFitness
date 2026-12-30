package com.lyang.fitness.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import com.lyang.fitness.data.model.ActiveExerciseBlock
import com.lyang.fitness.data.model.ActiveWorkoutState
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.ui.theme.CoralPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    workout: ActiveWorkoutState,
    elapsedSeconds: Long,
    restTimerSeconds: Int,
    restTimerTotal: Int,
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
    var showPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var previewExercise by remember { mutableStateOf<Exercise?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            workout.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${formatDuration(elapsedSeconds)} • ${workout.completedSetsCount} set • ${workout.totalVolume.toInt()} kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onMinimize) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Thu gọn")
                    }
                },
                actions = {
                    TextButton(onClick = { showDiscardConfirm = true }) {
                        Text("Huỷ", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = onFinish,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text("Xong")
                    }
                },
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Live Rest Timer bar
            if (restTimerSeconds > 0) {
                RestTimerCard(
                    secondsLeft = restTimerSeconds,
                    totalSeconds = restTimerTotal,
                    onAdjust = onAdjustRest,
                    onStop = onStopRest,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Nghỉ nhanh:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    listOf(60, 90, 120, 180).forEach { sec ->
                        FilledTonalButton(
                            onClick = { onStartRest(sec) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Text("${sec}s", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(workout.exercises) { exIdx, block ->
                    ActiveExerciseCard(
                        block = block,
                        canPreview3d = findExercise(block.exerciseId) != null,
                        onPreview3d = { previewExercise = findExercise(block.exerciseId) },
                        onRemoveExercise = { onRemoveExercise(exIdx) },
                        onUpdateSet = { setIdx, w, r, done ->
                            onUpdateSet(exIdx, setIdx, w, r, done)
                        },
                        onAddSet = { onAddSet(exIdx) },
                        onRemoveSet = { setIdx -> onRemoveSet(exIdx, setIdx) },
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Thêm bài tập từ thư viện 3D")
                    }
                }

                item {
                    OutlinedTextField(
                        value = workout.notes,
                        onValueChange = onUpdateNotes,
                        label = { Text("Ghi chú buổi tập (cảm giác, độ nặng...)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                    )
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
                onSelectExercise = { ex ->
                    onAddExercise(ex)
                    showPicker = false
                },
            )
        }
    }

    previewExercise?.let { ex ->
        val isDark = isSystemInDarkTheme()
        AlertDialog(
            onDismissRequest = { previewExercise = null },
            title = { Text(ex.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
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
            },
            confirmButton = {
                TextButton(onClick = { previewExercise = null }) {
                    Text("Đóng")
                }
            },
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Huỷ buổi tập này?") },
            text = { Text("Dữ liệu các set bạn vừa nhập trong buổi này sẽ không được lưu.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDiscard()
                    }
                ) {
                    Text("Huỷ buổi tập", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Tập tiếp")
                }
            },
        )
    }
}

@Composable
private fun RestTimerCard(
    secondsLeft: Int,
    totalSeconds: Int,
    onAdjust: (Int) -> Unit,
    onStop: () -> Unit,
) {
    val progress = (secondsLeft.toFloat() / totalSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.size(8.dp))
                Text(
                    "Nghỉ giữa hiệp: ${formatDuration(secondsLeft.toLong())}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onAdjust(-15) }) { Text("-15s") }
                TextButton(onClick = { onAdjust(15) }) { Text("+15s") }
                IconButton(onClick = onStop, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Bỏ qua")
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ActiveExerciseCard(
    block: ActiveExerciseBlock,
    canPreview3d: Boolean,
    onPreview3d: () -> Unit,
    onRemoveExercise: () -> Unit,
    onUpdateSet: (Int, String?, String?, Boolean?) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = block.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (canPreview3d) {
                    IconButton(onClick = onPreview3d) {
                        Icon(
                            Icons.Default.ViewInAr,
                            contentDescription = "Xem 3D",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(onClick = onRemoveExercise) {
                    Icon(Icons.Default.Delete, contentDescription = "Xoá bài")
                }
            }

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Set", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.5f))
                Text("Tạ (kg)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.2f))
                Text("Rep", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                Text("Xong", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.7f))
            }

            block.sets.forEachIndexed { setIdx, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "#${entry.setNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(0.5f),
                    )
                    OutlinedTextField(
                        value = entry.weightInput,
                        onValueChange = { onUpdateSet(setIdx, it, null, null) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(
                        value = entry.repsInput,
                        onValueChange = { onUpdateSet(setIdx, null, it.filter(Char::isDigit), null) },
                        placeholder = { Text("10") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    )
                    Box(modifier = Modifier.weight(0.7f), contentAlignment = Alignment.Center) {
                        FilledIconToggleButton(
                            checked = entry.completed,
                            onCheckedChange = { checked -> onUpdateSet(setIdx, null, null, checked) },
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Hoàn thành set")
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onAddSet) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Thêm set")
                }
                if (block.sets.size > 1) {
                    TextButton(onClick = { onRemoveSet(block.sets.lastIndex) }) {
                        Text("Bớt set", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
