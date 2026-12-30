package com.lyang.fitness.data.repository

import android.content.Context
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

enum class MuscleGroupFilter(val labelVi: String, val rawMuscles: Set<String>) {
    ALL("Tất cả", emptySet()),
    CHEST("Ngực", setOf("Chest")),
    BACK("Lưng & Xô", setOf("Lats", "Upper Back", "Lower Back", "Traps")),
    LEGS("Chân & Mông", setOf("Quads", "Hamstrings", "Glutes", "Calves", "Adductors", "Abductors", "Hip Flexors", "Tibialis")),
    SHOULDERS("Vai", setOf("Front Delts", "Side Delts", "Rear Delts", "Neck")),
    ARMS("Tay", setOf("Biceps", "Triceps", "Forearms")),
    CORE("Bụng & Core", setOf("Core", "Obliques")),
}

sealed interface CatalogState {
    data object Loading : CatalogState
    data class Ready(
        val exercises: List<Exercise>,
        val countsByGroup: Map<MuscleGroupFilter, Int> = emptyMap(),
        val spotlightExercises: List<Exercise> = emptyList(),
    ) : CatalogState
    data class MissingAssets(val message: String) : CatalogState
}

class ExerciseCatalogRepository(context: Context) {
    val library: ExerciseLibrary = ExerciseLibrary(context.assets, DATA_FOLDER)

    private val _state = MutableStateFlow<CatalogState>(CatalogState.Loading)
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    private var byId: Map<String, Exercise> = emptyMap()

    suspend fun loadIfNeeded() {
        if (_state.value is CatalogState.Ready) return
        _state.value = CatalogState.Loading
        withContext(Dispatchers.IO) {
            try {
                val list = library.exercises().sortedBy { it.name }
                byId = list.associateBy { it.id }
                val counts = MuscleGroupFilter.entries.associateWith { group ->
                    if (group == MuscleGroupFilter.ALL) list.size
                    else list.count { ex ->
                        ex.muscles.any { it.name in group.rawMuscles && it.share >= 0.4f }
                    }
                }
                val spotlight = list
                    .filter { it.mistakes.size >= 2 }
                    .sortedByDescending { it.mistakes.size }
                    .take(8)
                _state.value = CatalogState.Ready(
                    exercises = list,
                    countsByGroup = counts,
                    spotlightExercises = spotlight,
                )
            } catch (e: Exception) {
                _state.value = CatalogState.MissingAssets(
                    "Chưa tìm thấy dữ liệu 3D trong app/src/main/assets/data.\n" +
                        "Hãy chạy script scripts/sync-exercise-data.sh (macOS/Linux) " +
                        "hoặc scripts\\sync-exercise-data.ps1 (Windows) rồi build lại app.\n\n" +
                        "Chi tiết: ${e.message ?: e::class.simpleName}"
                )
            }
        }
    }

    fun findById(id: String): Exercise? = byId[id]

    companion object {
        private const val DATA_FOLDER = "data"

        private val muscleViMap = mapOf(
            "Chest" to "Ngực",
            "Lats" to "Xô",
            "Upper Back" to "Lưng trên",
            "Lower Back" to "Lưng dưới",
            "Traps" to "Cầu vai",
            "Quads" to "Đùi trước",
            "Hamstrings" to "Đùi sau",
            "Glutes" to "Mông",
            "Calves" to "Bắp chân",
            "Adductors" to "Đùi trong",
            "Abductors" to "Đùi ngoài",
            "Hip Flexors" to "Gập hông",
            "Tibialis" to "Cẳng chân trước",
            "Front Delts" to "Vai trước",
            "Side Delts" to "Vai giữa",
            "Rear Delts" to "Vai sau",
            "Neck" to "Cổ",
            "Biceps" to "Tay trước",
            "Triceps" to "Tay sau",
            "Forearms" to "Cẳng tay",
            "Core" to "Bụng",
            "Obliques" to "Liên sườn",
        )

        fun muscleLabelVi(rawName: String): String = muscleViMap[rawName] ?: rawName
    }
}
