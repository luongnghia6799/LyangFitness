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
import com.lyang.fitness.data.model.DetectedFoodItem
import com.lyang.fitness.data.model.ExerciseProgressPoint
import com.lyang.fitness.data.model.ExerciseRecordSummary
import com.lyang.fitness.data.model.MealEntry
import com.lyang.fitness.data.model.MealItem
import com.lyang.fitness.data.model.MealType
import com.lyang.fitness.data.model.NutritionGoals
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.model.WorkoutSet
import com.lyang.fitness.data.coach.CoachChatMessage
import com.lyang.fitness.data.coach.CoachReplyOutcome
import com.lyang.fitness.data.coach.GeminiCoachClient
import com.lyang.fitness.data.nutrition.FoodAnalysisOutcome
import com.lyang.fitness.data.nutrition.GeminiFoodAnalyzer
import com.lyang.fitness.data.nutrition.GeminiModelInfo
import com.lyang.fitness.data.nutrition.ModelListOutcome
import com.lyang.fitness.data.nutrition.NutritionPreferences
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.workout.RestTimerNotifier
import com.lyang.fitness.data.workout.WorkoutLiveService
import com.lyang.fitness.ui.theme.AppThemeState
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

sealed interface GeminiModelsUiState {
    data object Idle : GeminiModelsUiState
    data object Loading : GeminiModelsUiState
    data class Loaded(val models: List<GeminiModelInfo>) : GeminiModelsUiState
    data class Error(val message: String) : GeminiModelsUiState
}

sealed interface FoodAnalysisUiState {
    data object Idle : FoodAnalysisUiState
    data class Analyzing(val previewBitmap: Bitmap) : FoodAnalysisUiState
    data class Ready(
        val previewBitmap: Bitmap?,
        val photoPath: String?,
        val mealTitle: String,
        val mealType: MealType,
        val summaryNote: String,
        val items: List<DetectedFoodItem>,
    ) : FoodAnalysisUiState
    data class Error(
        val message: String,
        val isApiKeyIssue: Boolean,
        val isModelIssue: Boolean = false,
        val previewBitmap: Bitmap?,
    ) : FoodAnalysisUiState
}

class FitnessViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LyangFitnessApp
    private val catalogRepo = app.catalogRepository
    private val fitnessRepo = app.fitnessRepository
    private val nutritionPrefs = NutritionPreferences(application)

    val exerciseLibrary: ExerciseLibrary get() = catalogRepo.library
    val catalogState: StateFlow<CatalogState> = catalogRepo.state
    val routines: StateFlow<List<Routine>> = fitnessRepo.routines
    val sessions: StateFlow<List<WorkoutSession>> = fitnessRepo.sessions
    val bodyMetrics: StateFlow<List<BodyMetric>> = fitnessRepo.bodyMetrics
    val meals: StateFlow<List<MealEntry>> = fitnessRepo.meals

    private val _nutritionGoals = MutableStateFlow(nutritionPrefs.loadGoals())
    val nutritionGoals: StateFlow<NutritionGoals> = _nutritionGoals.asStateFlow()

    private val _geminiApiKey = MutableStateFlow(nutritionPrefs.loadApiKey())
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _geminiModel = MutableStateFlow(nutritionPrefs.loadModelName())
    val geminiModel: StateFlow<String> = _geminiModel.asStateFlow()

    private val _availableGeminiModels = MutableStateFlow<GeminiModelsUiState>(GeminiModelsUiState.Idle)
    val availableGeminiModels: StateFlow<GeminiModelsUiState> = _availableGeminiModels.asStateFlow()

    private val _selectedNutritionDate = MutableStateFlow(LocalDate.now())
    val selectedNutritionDate: StateFlow<LocalDate> = _selectedNutritionDate.asStateFlow()

    private val _foodAnalysisState = MutableStateFlow<FoodAnalysisUiState>(FoodAnalysisUiState.Idle)
    val foodAnalysisState: StateFlow<FoodAnalysisUiState> = _foodAnalysisState.asStateFlow()

    private val _coachMessages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
    val coachMessages: StateFlow<List<CoachChatMessage>> = _coachMessages.asStateFlow()

    private val _coachSending = MutableStateFlow(false)
    val coachSending: StateFlow<Boolean> = _coachSending.asStateFlow()

    private val dateKeyFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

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
        refreshLiveWorkoutPill()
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
        refreshLiveWorkoutPill()

        // Pre-fill previous weights/reps asynchronously off the UI thread (after 260ms slide finishes)
        val exerciseIds = routine.exercises.map { it.exerciseId }.distinct()
        if (exerciseIds.isNotEmpty()) {
            viewModelScope.launch {
                val historyByEx = withContext(Dispatchers.IO) {
                    exerciseIds.associateWith { id -> fitnessRepo.getLastSetsForExercise(id) }
                }
                if (historyByEx.values.all { it.isEmpty() }) return@launch
                val elapsed = System.currentTimeMillis() - now
                if (elapsed < 300L) delay(300L - elapsed)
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
        if (triggerRest != null) {
            startRestTimer(triggerRest!!)
        } else if (completed != null) {
            refreshLiveWorkoutPill()
        }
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
        restEndTimeMs = 0L
        WorkoutLiveService.stop(app)
    }

    private var restEndTimeMs: Long = 0L

    private fun refreshLiveWorkoutPill() {
        val state = _activeWorkout.value
        if (state == null) {
            WorkoutLiveService.stop(app)
            return
        }
        val accentArgb = AppThemeState.palette.primary.toArgb()
        val totalSets = state.exercises.sumOf { it.sets.size }
        val currentEx = state.exercises.firstOrNull { block -> block.sets.any { !it.completed } }?.exerciseName
            ?: state.exercises.firstOrNull()?.exerciseName
        WorkoutLiveService.update(
            context = app,
            workoutTitle = state.title,
            startedAtMs = state.startedAt,
            completedSets = state.completedSetsCount,
            totalSets = totalSets,
            currentExercise = currentEx,
            restEndTimeMs = restEndTimeMs,
            restTotalSeconds = _restTimerTotal.value,
            accentArgb = accentArgb,
        )
    }

    fun startRestTimer(seconds: Int) {
        val clamped = seconds.coerceIn(10, 600)
        restTimerJob?.cancel()
        _restTimerTotal.value = clamped
        _restTimerSeconds.value = clamped
        restEndTimeMs = System.currentTimeMillis() + clamped * 1000L
        refreshLiveWorkoutPill()
        restTimerJob = viewModelScope.launch {
            while (true) {
                val rem = ((restEndTimeMs - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
                _restTimerSeconds.value = rem
                if (rem <= 0) break
                delay(500L)
            }
            restEndTimeMs = 0L
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val currentRem = if (restEndTimeMs > 0L) {
            ((restEndTimeMs - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
        } else {
            _restTimerSeconds.value
        }
        val next = (currentRem + deltaSeconds).coerceIn(0, 600)
        if (next == 0) {
            stopRestTimer()
        } else {
            _restTimerSeconds.value = next
            if (next > _restTimerTotal.value) _restTimerTotal.value = next
            restEndTimeMs = System.currentTimeMillis() + next * 1000L
            refreshLiveWorkoutPill()
        }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _restTimerSeconds.value = 0
        restEndTimeMs = 0L
        refreshLiveWorkoutPill()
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

    // -----------------------------------------------------------------------
    // Nutrition & AI Food Calorie Detection
    // -----------------------------------------------------------------------

    fun selectNutritionDate(date: LocalDate) {
        _selectedNutritionDate.value = date
    }

    fun shiftNutritionDate(days: Long) {
        _selectedNutritionDate.update { it.plusDays(days) }
    }

    fun saveGeminiApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        nutritionPrefs.saveApiKey(trimmed)
        _geminiApiKey.value = trimmed
    }

    fun saveGeminiModel(modelName: String) {
        val clean = NutritionPreferences.normalizeModelId(modelName)
            .ifEmpty { NutritionPreferences.DEFAULT_MODEL }
        nutritionPrefs.saveModelName(clean)
        _geminiModel.value = clean
    }

    fun fetchGeminiModels(apiKeyInput: String? = null) {
        val effectiveKey = apiKeyInput?.trim()?.ifBlank { null }
            ?: _geminiApiKey.value.ifBlank { BuildConfig.DEFAULT_GEMINI_API_KEY }
        viewModelScope.launch {
            _availableGeminiModels.value = GeminiModelsUiState.Loading
            when (val outcome = GeminiFoodAnalyzer.fetchAvailableModels(effectiveKey)) {
                is ModelListOutcome.Success -> {
                    _availableGeminiModels.value = GeminiModelsUiState.Loaded(outcome.models)
                }

                is ModelListOutcome.Error -> {
                    _availableGeminiModels.value = GeminiModelsUiState.Error(outcome.message)
                }
            }
        }
    }

    fun updateNutritionGoals(goals: NutritionGoals) {
        nutritionPrefs.saveGoals(goals)
        _nutritionGoals.value = goals
    }

    fun clearFoodAnalysisState() {
        _foodAnalysisState.value = FoodAnalysisUiState.Idle
    }

    fun analyzeFoodPhoto(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(uri, maxSize = 1280) }
            if (bitmap == null) {
                _foodAnalysisState.value = FoodAnalysisUiState.Error(
                    message = "Không thể đọc ảnh đã chọn. Vui lòng thử ảnh khác.",
                    isApiKeyIssue = false,
                    previewBitmap = null,
                )
                return@launch
            }
            val savedPath = withContext(Dispatchers.IO) { persistMealPhoto(bitmap) }
            runGeminiAnalysis(bitmap, savedPath)
        }
    }

    fun retryLastFoodAnalysis() {
        val current = _foodAnalysisState.value
        val bitmap = when (current) {
            is FoodAnalysisUiState.Error -> current.previewBitmap
            is FoodAnalysisUiState.Ready -> current.previewBitmap
            else -> null
        } ?: return
        val existingPath = (current as? FoodAnalysisUiState.Ready)?.photoPath
        viewModelScope.launch {
            val savedPath = existingPath ?: withContext(Dispatchers.IO) { persistMealPhoto(bitmap) }
            runGeminiAnalysis(bitmap, savedPath)
        }
    }

    private suspend fun runGeminiAnalysis(bitmap: Bitmap, photoPath: String?) {
        _foodAnalysisState.value = FoodAnalysisUiState.Analyzing(bitmap)
        val effectiveKey = _geminiApiKey.value.ifBlank { BuildConfig.DEFAULT_GEMINI_API_KEY }
        val effectiveModel = _geminiModel.value.ifBlank { NutritionPreferences.DEFAULT_MODEL }
        when (val outcome = GeminiFoodAnalyzer.analyzeFoodImage(bitmap, effectiveKey, effectiveModel)) {
            is FoodAnalysisOutcome.Success -> {
                _foodAnalysisState.value = FoodAnalysisUiState.Ready(
                    previewBitmap = bitmap,
                    photoPath = photoPath,
                    mealTitle = outcome.result.mealTitle,
                    mealType = suggestMealTypeByTime(),
                    summaryNote = outcome.result.summaryNote,
                    items = outcome.result.items,
                )
            }

            is FoodAnalysisOutcome.Error -> {
                _foodAnalysisState.value = FoodAnalysisUiState.Error(
                    message = outcome.message,
                    isApiKeyIssue = outcome.isApiKeyIssue,
                    isModelIssue = outcome.isModelIssue,
                    previewBitmap = bitmap,
                )
            }
        }
    }

    fun updatePendingMealTitle(title: String) {
        _foodAnalysisState.update { state ->
            if (state is FoodAnalysisUiState.Ready) state.copy(mealTitle = title) else state
        }
    }

    fun updatePendingMealType(mealType: MealType) {
        _foodAnalysisState.update { state ->
            if (state is FoodAnalysisUiState.Ready) state.copy(mealType = mealType) else state
        }
    }

    fun updateDetectedItem(updated: DetectedFoodItem) {
        _foodAnalysisState.update { state ->
            if (state is FoodAnalysisUiState.Ready) {
                state.copy(items = state.items.map { if (it.id == updated.id) updated else it })
            } else {
                state
            }
        }
    }

    fun removeDetectedItem(itemId: String) {
        _foodAnalysisState.update { state ->
            if (state is FoodAnalysisUiState.Ready) {
                state.copy(items = state.items.filterNot { it.id == itemId })
            } else {
                state
            }
        }
    }

    fun addItemToPendingMeal(item: DetectedFoodItem) {
        _foodAnalysisState.update { state ->
            if (state is FoodAnalysisUiState.Ready) {
                state.copy(items = state.items + item)
            } else {
                state
            }
        }
    }

    fun savePendingAnalyzedMeal(onSaved: () -> Unit = {}) {
        val state = _foodAnalysisState.value as? FoodAnalysisUiState.Ready ?: return
        if (state.items.isEmpty()) return
        val dateKey = _selectedNutritionDate.value.format(dateKeyFormatter)
        val entry = MealEntry(
            loggedAt = System.currentTimeMillis(),
            dateKey = dateKey,
            mealType = state.mealType,
            title = state.mealTitle.trim().ifEmpty { state.mealType.labelVi },
            notes = state.summaryNote,
            photoPath = state.photoPath,
            items = state.items.map { it.toMealItem() },
        )
        viewModelScope.launch {
            fitnessRepo.saveMealEntry(entry)
            _foodAnalysisState.value = FoodAnalysisUiState.Idle
            onSaved()
        }
    }

    fun saveManualMealEntry(
        title: String,
        mealType: MealType,
        itemName: String,
        portionGrams: Double,
        calories: Int,
        proteinG: Double,
        carbG: Double,
        fatG: Double,
    ) {
        val dateKey = _selectedNutritionDate.value.format(dateKeyFormatter)
        val cleanName = itemName.trim().ifEmpty { title.trim() }.ifEmpty { "Món ăn" }
        val entry = MealEntry(
            loggedAt = System.currentTimeMillis(),
            dateKey = dateKey,
            mealType = mealType,
            title = title.trim().ifEmpty { cleanName },
            items = listOf(
                MealItem(
                    name = cleanName,
                    portionLabel = "${portionGrams.toInt()}g",
                    portionGrams = portionGrams.coerceAtLeast(1.0),
                    calories = calories.coerceAtLeast(0),
                    proteinG = proteinG.coerceAtLeast(0.0),
                    carbG = carbG.coerceAtLeast(0.0),
                    fatG = fatG.coerceAtLeast(0.0),
                )
            ),
        )
        viewModelScope.launch {
            fitnessRepo.saveMealEntry(entry)
        }
    }

    fun deleteMealEntry(mealId: Long) {
        viewModelScope.launch {
            fitnessRepo.deleteMealEntry(mealId)
        }
    }

    private fun suggestMealTypeByTime(): MealType {
        val hour = LocalTime.now().hour
        return when (hour) {
            in 4..10 -> MealType.BREAKFAST
            in 11..14 -> MealType.LUNCH
            in 17..21 -> MealType.DINNER
            else -> MealType.SNACK
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxSize: Int): Bitmap? {
        return runCatching {
            val resolver = app.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxSize || boundsOpts.outHeight / sampleSize > maxSize) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            // Respect EXIF orientation when available
            val rotation = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    val exif = android.media.ExifInterface(stream)
                    when (exif.getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL,
                    )) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (rotated !== raw) raw.recycle()
                rotated
            } else {
                raw
            }
        }.getOrNull()
    }

    private fun persistMealPhoto(bitmap: Bitmap): String? {
        return runCatching {
            val dir = File(app.filesDir, "meal_photos").apply { mkdirs() }
            val file = File(dir, "meal_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    // -----------------------------------------------------------------------
    // Lyang AI Coach Chatbot
    // -----------------------------------------------------------------------

    fun sendCoachMessage(rawText: String, imageUri: Uri? = null) {
        val trimmed = rawText.trim()
        if ((trimmed.isEmpty() && imageUri == null) || _coachSending.value) return

        val finalText = trimmed.ifEmpty {
            "Hãy xem ảnh này và tư vấn giúp mình (máy tập / tư thế / bài tập hoặc dinh dưỡng)."
        }

        _coachSending.value = true

        viewModelScope.launch {
            val bitmap = if (imageUri != null) {
                withContext(Dispatchers.IO) { decodeScaledBitmap(imageUri, 1024) }
            } else {
                null
            }
            val userMsg = CoachChatMessage(
                isUser = true,
                text = finalText,
                imageBitmap = bitmap,
            )
            val updatedHistory = _coachMessages.value + userMsg
            _coachMessages.value = updatedHistory

            val effectiveKey = _geminiApiKey.value.trim().ifEmpty { BuildConfig.DEFAULT_GEMINI_API_KEY.trim() }
            val allExercises = (catalogState.value as? CatalogState.Ready)?.exercises.orEmpty()
            val latestBody = bodyMetrics.value.firstOrNull()
            val goals = _nutritionGoals.value
            val recentCount = sessions.value.count {
                it.startedAt >= System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
            }
            val contextSummary = buildString {
                append("Mục tiêu dinh dưỡng: ${goals.calories} kcal (P ${goals.proteinG}g / C ${goals.carbG}g / F ${goals.fatG}g). ")
                if (latestBody != null) {
                    append("Cân nặng gần nhất: ${formatCleanNumber(latestBody.weightKg)} kg")
                    latestBody.heightCm?.let { append(", cao ${formatCleanNumber(it)} cm") }
                    append(". ")
                }
                append("Số buổi tập trong 7 ngày qua: $recentCount buổi. ")
                append("Thư viện app có ${allExercises.size} bài tập 3D.")
            }

            when (
                val outcome = GeminiCoachClient.sendChat(
                    apiKey = effectiveKey,
                    modelName = _geminiModel.value,
                    history = updatedHistory,
                    userContextSummary = contextSummary,
                    allExercises = allExercises,
                )
            ) {
                is CoachReplyOutcome.Success -> {
                    _coachMessages.update {
                        it + CoachChatMessage(
                            isUser = false,
                            text = outcome.text,
                            generatedPlan = outcome.plan,
                        )
                    }
                }

                is CoachReplyOutcome.Error -> {
                    _coachMessages.update {
                        it + CoachChatMessage(
                            isUser = false,
                            text = outcome.message,
                            isError = true,
                        )
                    }
                }
            }
            _coachSending.value = false
        }
    }

    fun clearCoachChat() {
        _coachMessages.value = emptyList()
    }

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
