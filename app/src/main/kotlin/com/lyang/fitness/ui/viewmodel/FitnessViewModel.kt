package com.lyang.fitness.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExerciseSex
import com.lyang.fitness.BuildConfig
import com.lyang.fitness.LyangFitnessApp
import com.lyang.fitness.data.update.AppUpdateChecker
import com.lyang.fitness.data.update.UpdateCheckState
import com.lyang.fitness.data.model.ActiveExerciseBlock
import com.lyang.fitness.data.model.ActiveSetEntry
import com.lyang.fitness.data.model.ActiveWorkoutState
import com.lyang.fitness.data.model.BodyMetric
import com.lyang.fitness.data.model.ExerciseProgressPoint
import com.lyang.fitness.data.model.ExerciseRecordSummary
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.model.WorkoutSet
import com.lyang.fitness.data.repository.CatalogState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FitnessViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LyangFitnessApp
    private val catalogRepo = app.catalogRepository
    private val fitnessRepo = app.fitnessRepository

    val exerciseLibrary: ExerciseLibrary get() = catalogRepo.library
    val catalogState: StateFlow<CatalogState> = catalogRepo.state
    val routines: StateFlow<List<Routine>> = fitnessRepo.routines
    val sessions: StateFlow<List<WorkoutSession>> = fitnessRepo.sessions
    val bodyMetrics: StateFlow<List<BodyMetric>> = fitnessRepo.bodyMetrics

    private val _preferredSex = MutableStateFlow(ExerciseSex.MALE)
    val preferredSex: StateFlow<ExerciseSex> = _preferredSex.asStateFlow()

    private val _userAvatar = MutableStateFlow<Bitmap?>(null)
    val userAvatar: StateFlow<Bitmap?> = _userAvatar.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val avatarFile: File get() = File(app.filesDir, "user_avatar.jpg")

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutState?> = _activeWorkout.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _restTimerSeconds = MutableStateFlow(0)
    val restTimerSeconds: StateFlow<Int> = _restTimerSeconds.asStateFlow()

    private val _restTimerTotal = MutableStateFlow(90)
    val restTimerTotal: StateFlow<Int> = _restTimerTotal.asStateFlow()

    private var stopwatchJob: Job? = null
    private var restTimerJob: Job? = null

    init {
        viewModelScope.launch {
            catalogRepo.loadIfNeeded()
        }
        viewModelScope.launch {
            fitnessRepo.refreshAll()
        }
        viewModelScope.launch {
            loadSavedAvatar()
        }
        viewModelScope.launch {
            delay(2_200L)
            checkForUpdates(silent = true)
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_updateState.value is UpdateCheckState.Checking) return
        viewModelScope.launch {
            if (!silent) {
                _updateState.value = UpdateCheckState.Checking
            }
            val result = AppUpdateChecker.checkLatestRelease(
                localSha = BuildConfig.GIT_SHA,
                githubRepo = BuildConfig.GITHUB_REPO,
            )
            if (silent && result is UpdateCheckState.Error) {
                // Don't bother user with network errors on silent background launch check
                _updateState.value = UpdateCheckState.Idle
                return@launch
            }
            _updateState.value = result
            if (result is UpdateCheckState.UpdateAvailable) {
                _showUpdateDialog.value = true
            }
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    private suspend fun loadSavedAvatar() {
        val loaded = withContext(Dispatchers.IO) {
            if (!avatarFile.exists()) return@withContext null
            runCatching { BitmapFactory.decodeFile(avatarFile.absolutePath) }.getOrNull()
        }
        _userAvatar.value = loaded
    }

    fun updateUserAvatar(uri: Uri) {
        viewModelScope.launch {
            val savedBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = app.contentResolver.openInputStream(uri)?.use { input ->
                        BitmapFactory.decodeStream(input)
                    } ?: return@runCatching null

                    // Center-crop square and scale cleanly to 320x320 for crisp, lightweight avatar
                    val side = minOf(raw.width, raw.height)
                    val left = (raw.width - side) / 2
                    val top = (raw.height - side) / 2
                    val square = Bitmap.createBitmap(raw, left, top, side, side, Matrix(), true)
                    val scaled = Bitmap.createScaledBitmap(square, 320, 320, true)
                    if (square != raw && square != scaled) square.recycle()
                    if (raw != scaled) raw.recycle()

                    FileOutputStream(avatarFile).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    scaled
                }.getOrNull()
            }
            if (savedBitmap != null) {
                _userAvatar.value = savedBitmap
            }
        }
    }

    fun clearUserAvatar() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { if (avatarFile.exists()) avatarFile.delete() }
            }
            _userAvatar.value = null
        }
    }

    fun setPreferredSex(sex: ExerciseSex) {
        _preferredSex.value = sex
    }

    fun findExercise(id: String): Exercise? = catalogRepo.findById(id)

    fun saveRoutine(routine: Routine) {
        viewModelScope.launch {
            fitnessRepo.saveRoutine(routine)
        }
    }

    fun addExerciseToRoutine(routineId: Long, exercise: Exercise) {
        viewModelScope.launch {
            fitnessRepo.addExerciseToRoutine(routineId, exercise.id, exercise.name)
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            fitnessRepo.deleteRoutine(routineId)
        }
    }

    fun startEmptyWorkout() {
        val now = System.currentTimeMillis()
        _activeWorkout.value = ActiveWorkoutState(
            routineId = null,
            title = "Buổi tập tự do",
            startedAt = now,
            exercises = emptyList(),
        )
        startStopwatch(now)
    }

    fun startWorkoutFromRoutine(routine: Routine) {
        val now = System.currentTimeMillis()
        // Zero DB I/O on Main Thread so navigation transition is locked 120fps!
        val initialBlocks = routine.exercises.map { ex ->
            val sets = (1..ex.targetSets).map { setNum ->
                ActiveSetEntry(
                    setNumber = setNum,
                    weightInput = "",
                    repsInput = ex.targetReps.toString(),
                    completed = false,
                )
            }
            ActiveExerciseBlock(
                exerciseId = ex.exerciseId,
                exerciseName = ex.exerciseName,
                restSeconds = ex.restSeconds,
                sets = sets,
            )
        }
        _activeWorkout.value = ActiveWorkoutState(
            routineId = routine.id,
            title = routine.name,
            startedAt = now,
            exercises = initialBlocks,
        )
        startStopwatch(now)

        // Pre-fill previous weights/reps asynchronously off the UI thread
        val exerciseIds = routine.exercises.map { it.exerciseId }.distinct()
        if (exerciseIds.isNotEmpty()) {
            viewModelScope.launch {
                val historyByEx = withContext(Dispatchers.IO) {
                    exerciseIds.associateWith { id -> fitnessRepo.getLastSetsForExercise(id) }
                }
                _activeWorkout.update { state ->
                    if (state == null || state.startedAt != now) return@update state
                    val enriched = state.exercises.map { block ->
                        val prevSets = historyByEx[block.exerciseId].orEmpty()
                        if (prevSets.isEmpty()) return@map block
                        val updatedSets = block.sets.mapIndexed { idx, entry ->
                            if (entry.completed || entry.weightInput.isNotEmpty()) return@mapIndexed entry
                            val prev = prevSets.getOrNull(idx) ?: return@mapIndexed entry
                            entry.copy(
                                weightInput = formatCleanNumber(prev.weightKg),
                                repsInput = prev.reps.toString(),
                            )
                        }
                        block.copy(sets = updatedSets)
                    }
                    state.copy(exercises = enriched)
                }
            }
        }
    }

    fun addExerciseToActiveWorkout(exercise: Exercise) {
        val previousSets = fitnessRepo.getLastSetsForExercise(exercise.id)
        val initialSets = if (previousSets.isNotEmpty()) {
            previousSets.mapIndexed { idx, prev ->
                ActiveSetEntry(
                    setNumber = idx + 1,
                    weightInput = formatCleanNumber(prev.weightKg),
                    repsInput = prev.reps.toString(),
                    completed = false,
                )
            }
        } else {
            (1..3).map { ActiveSetEntry(setNumber = it, weightInput = "", repsInput = "10") }
        }
        _activeWorkout.update { state ->
            state?.copy(
                exercises = state.exercises + ActiveExerciseBlock(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    restSeconds = 90,
                    sets = initialSets,
                )
            )
        }
    }

    fun removeExerciseFromActiveWorkout(exerciseIndex: Int) {
        _activeWorkout.update { state ->
            state?.copy(
                exercises = state.exercises.filterIndexed { i, _ -> i != exerciseIndex }
            )
        }
    }

    fun updateActiveSet(
        exerciseIndex: Int,
        setIndex: Int,
        weightInput: String? = null,
        repsInput: String? = null,
        completed: Boolean? = null,
    ) {
        var triggerRest: Int? = null
        _activeWorkout.update { state ->
            if (state == null) return@update null
            val updatedExercises = state.exercises.mapIndexed { eIdx, block ->
                if (eIdx != exerciseIndex) return@mapIndexed block
                val updatedSets = block.sets.mapIndexed { sIdx, entry ->
                    if (sIdx != setIndex) return@mapIndexed entry
                    val newCompleted = completed ?: entry.completed
                    if (completed == true && !entry.completed) {
                        triggerRest = block.restSeconds
                    }
                    entry.copy(
                        weightInput = weightInput ?: entry.weightInput,
                        repsInput = repsInput ?: entry.repsInput,
                        completed = newCompleted,
                    )
                }
                block.copy(sets = updatedSets)
            }
            state.copy(exercises = updatedExercises)
        }
        triggerRest?.let { startRestTimer(it) }
    }

    fun addSetToActiveExercise(exerciseIndex: Int) {
        _activeWorkout.update { state ->
            if (state == null) return@update null
            val updated = state.exercises.mapIndexed { idx, block ->
                if (idx != exerciseIndex) return@mapIndexed block
                val last = block.sets.lastOrNull()
                val nextSet = ActiveSetEntry(
                    setNumber = block.sets.size + 1,
                    weightInput = last?.weightInput ?: "",
                    repsInput = last?.repsInput ?: "10",
                    completed = false,
                )
                block.copy(sets = block.sets + nextSet)
            }
            state.copy(exercises = updated)
        }
    }

    fun removeSetFromActiveExercise(exerciseIndex: Int, setIndex: Int) {
        _activeWorkout.update { state ->
            if (state == null) return@update null
            val updated = state.exercises.mapIndexed { idx, block ->
                if (idx != exerciseIndex) return@mapIndexed block
                val remaining = block.sets
                    .filterIndexed { i, _ -> i != setIndex }
                    .mapIndexed { i, s -> s.copy(setNumber = i + 1) }
                block.copy(sets = remaining)
            }
            state.copy(exercises = updated)
        }
    }

    fun updateActiveWorkoutNotes(notes: String) {
        _activeWorkout.update { it?.copy(notes = notes) }
    }

    fun finishActiveWorkout(onSaved: () -> Unit = {}) {
        val current = _activeWorkout.value ?: return
        val endedAt = System.currentTimeMillis()
        val duration = ((endedAt - current.startedAt) / 1000L).coerceAtLeast(1L)
        val sets = current.exercises.flatMap { block ->
            block.sets.filter { it.completed }.map { entry ->
                WorkoutSet(
                    exerciseId = block.exerciseId,
                    exerciseName = block.exerciseName,
                    setNumber = entry.setNumber,
                    weightKg = entry.weightKg,
                    reps = entry.reps,
                    completed = true,
                )
            }
        }
        val session = WorkoutSession(
            routineId = current.routineId,
            title = current.title,
            startedAt = current.startedAt,
            endedAt = endedAt,
            durationSeconds = duration,
            totalVolume = sets.sumOf { it.volume },
            notes = current.notes,
            sets = sets,
        )
        viewModelScope.launch {
            fitnessRepo.saveWorkoutSession(session)
            discardActiveWorkout()
            onSaved()
        }
    }

    fun discardActiveWorkout() {
        stopwatchJob?.cancel()
        restTimerJob?.cancel()
        _activeWorkout.value = null
        _elapsedSeconds.value = 0L
        _restTimerSeconds.value = 0
    }

    fun startRestTimer(seconds: Int) {
        val clamped = seconds.coerceIn(10, 600)
        restTimerJob?.cancel()
        _restTimerTotal.value = clamped
        _restTimerSeconds.value = clamped
        restTimerJob = viewModelScope.launch {
            while (_restTimerSeconds.value > 0) {
                delay(1000L)
                _restTimerSeconds.update { (it - 1).coerceAtLeast(0) }
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val next = (_restTimerSeconds.value + deltaSeconds).coerceIn(0, 600)
        if (next == 0) {
            stopRestTimer()
        } else {
            _restTimerSeconds.value = next
            if (next > _restTimerTotal.value) _restTimerTotal.value = next
        }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _restTimerSeconds.value = 0
    }

    fun deleteWorkoutSession(sessionId: Long) {
        viewModelScope.launch {
            fitnessRepo.deleteWorkoutSession(sessionId)
        }
    }

    fun addBodyMetric(metric: BodyMetric) {
        viewModelScope.launch {
            fitnessRepo.addBodyMetric(metric)
        }
    }

    fun deleteBodyMetric(id: Long) {
        viewModelScope.launch {
            fitnessRepo.deleteBodyMetric(id)
        }
    }

    fun computeExerciseRecords(): List<ExerciseRecordSummary> = fitnessRepo.computeExerciseRecords()

    fun computeProgressPoints(exerciseId: String): List<ExerciseProgressPoint> =
        fitnessRepo.computeProgressPoints(exerciseId)

    private fun startStopwatch(startedAt: Long) {
        stopwatchJob?.cancel()
        stopwatchJob = viewModelScope.launch {
            while (true) {
                _elapsedSeconds.value = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    companion object {
        fun formatCleanNumber(value: Double): String {
            return if (value == value.toLong().toDouble()) {
                value.toLong().toString()
            } else {
                String.format("%.1f", value)
            }
        }
    }
}
