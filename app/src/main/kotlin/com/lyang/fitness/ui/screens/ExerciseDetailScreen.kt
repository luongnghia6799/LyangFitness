package com.lyang.fitness.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    exercise: Exercise,
    library: ExerciseLibrary,
    preferredSex: ExerciseSex,
    routines: List<Routine>,
    onChangeSex: (ExerciseSex) -> Unit,
    onAddToRoutine: (Long, Exercise) -> Unit,
    onBack: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    var playing by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1f) }
    var frame by remember(exercise.id) { mutableIntStateOf(0) }
    var seekTarget by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var selectedMuscle by remember(exercise.id) { mutableIntStateOf(0) }
    var selectedMistake by remember(exercise.id) { mutableStateOf<Exercise.Mistake?>(null) }
    var showWrongForm by remember(exercise.id) { mutableStateOf(true) }
    var playerError by remember(exercise.id) { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun toggleMistake(mistake: Exercise.Mistake) {
        if (mistake != selectedMistake) {
            selectedMistake = mistake
            showWrongForm = true
        } else if (showWrongForm) {
            showWrongForm = false
        } else {
            selectedMistake = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        exercise.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (routines.isNotEmpty()) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Thêm vào lịch tập")
                        }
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
            // Body sex toggle + muscle pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Nhóm cơ tác động",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow {
                    ExerciseSex.entries.forEachIndexed { idx, body ->
                        SegmentedButton(
                            selected = preferredSex == body,
                            onClick = { onChangeSex(body) },
                            shape = SegmentedButtonDefaults.itemShape(idx, ExerciseSex.entries.size),
                            label = { Text(if (body == ExerciseSex.MALE) "Nam" else "Nữ") },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                exercise.muscles.forEachIndexed { idx, muscle ->
                    val muscleIndex = idx + 1
                    val pct = (muscle.share * 100).toInt()
                    FilterChip(
                        selected = selectedMuscle == muscleIndex,
                        onClick = {
                            selectedMuscle = if (selectedMuscle == muscleIndex) 0 else muscleIndex
                        },
                        label = {
                            Text("${ExerciseCatalogRepository.muscleLabelVi(muscle.name)} ($pct%)")
                        },
                    )
                }
            }

            // 3D OpenGL Player
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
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
                    onFrame = { frame = it },
                    onError = { playerError = it.message ?: it.toString() },
                )

                playerError?.let { err ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        shape = RoundedCornerShape(12.dp),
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

            // Mistakes / Form Comparison pills
            if (exercise.mistakes.isNotEmpty()) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = "So sánh lỗi sai / form đúng (chạm để chuyển)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        exercise.mistakes.forEach { mistake ->
                            val active = mistake == selectedMistake
                            val chipLabel = when {
                                !active -> mistake.label
                                showWrongForm -> "${mistake.label} • Sai"
                                else -> "${mistake.label} • Đúng"
                            }
                            FilterChip(
                                selected = active,
                                onClick = { toggleMistake(mistake) },
                                label = { Text(chipLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (showWrongForm) CoralPrimary else EmeraldGood,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }
                }
            }

            // Playback controls
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = {
                            playing = !playing
                            seekTarget = null
                        }
                    ) {
                        Icon(
                            if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playing) "Tạm dừng" else "Phát",
                        )
                    }

                    val maxFrame = (exercise.frames - 1).coerceAtLeast(1)
                    Slider(
                        value = frame.coerceIn(0, maxFrame).toFloat(),
                        onValueChange = {
                            playing = false
                            seekTarget = it.toInt()
                        },
                        valueRange = 0f..maxFrame.toFloat(),
                        modifier = Modifier.weight(1f),
                    )

                    FilledTonalButton(
                        onClick = { speed = if (speed == 1f) 0.5f else 1f },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (speed == 1f) "1×" else "0.5×")
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Thêm vào lịch tập") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    routines.forEach { routine ->
                        TextButton(
                            onClick = {
                                onAddToRoutine(routine.id, exercise)
                                showAddDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(routine.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Đóng")
                }
            },
        )
    }
}
