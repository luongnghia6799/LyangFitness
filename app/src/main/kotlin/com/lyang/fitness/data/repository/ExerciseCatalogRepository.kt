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

enum class EquipmentFilter(val labelVi: String) {
    ALL("Tất cả"),
    BODYWEIGHT("Không dụng cụ"),
    DUMBBELL("Tạ đơn"),
    BARBELL("Tạ đòn"),
    MACHINE("Máy tập"),
    CABLE("Dây cáp"),
    BAND("Kháng lực"),
    KETTLEBELL("Tạ ấm"),
    PULL_UP_BAR("Xà đơn"),
    OTHER("Bóng / Khác"),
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

        private val barbellRegex = Regex(
            "barbell|ez-?bar|trap-?bar|landmine|smith|zercher|front squat|belt squat|pause squat",
            RegexOption.IGNORE_CASE,
        )
        private val dumbbellRegex = Regex("dumbbell|goblet", RegexOption.IGNORE_CASE)
        private val cableRegex = Regex("cable|pulley|lat pulldown", RegexOption.IGNORE_CASE)
        private val machineRegex = Regex(
            "machine|leg press|leg curl|leg extension|pec deck|hack|lever|assisted|preacher|" +
                "treadmill|elliptical|bike|rower|erg|ski|arc-trainer|trainer",
            RegexOption.IGNORE_CASE,
        )
        private val kettlebellRegex = Regex("kettlebell", RegexOption.IGNORE_CASE)
        private val bandRegex = Regex("band|trx|suspension", RegexOption.IGNORE_CASE)
        private val pullUpBarRegex = Regex("pull-?up|chin-?up|dip|hanging|ring", RegexOption.IGNORE_CASE)
        private val otherEquipmentRegex = Regex(
            "bench|medicine|stability|swiss|bosu|box|ball\\b|roller|wheel|sled|rope|plate|sandbag|foam|weighted",
            RegexOption.IGNORE_CASE,
        )

        fun hasEquipment(exercise: Exercise): Boolean {
            val text = "${exercise.id} ${exercise.name}"
            if (text.contains("bodyweight", ignoreCase = true)) return false
            return barbellRegex.containsMatchIn(text) ||
                dumbbellRegex.containsMatchIn(text) ||
                cableRegex.containsMatchIn(text) ||
                machineRegex.containsMatchIn(text) ||
                kettlebellRegex.containsMatchIn(text) ||
                bandRegex.containsMatchIn(text) ||
                pullUpBarRegex.containsMatchIn(text) ||
                otherEquipmentRegex.containsMatchIn(text)
        }

        fun matchesEquipment(exercise: Exercise, filter: EquipmentFilter): Boolean {
            if (filter == EquipmentFilter.ALL) return true
            val text = "${exercise.id} ${exercise.name}"
            return when (filter) {
                EquipmentFilter.ALL -> true
                EquipmentFilter.BODYWEIGHT -> !hasEquipment(exercise)
                EquipmentFilter.DUMBBELL -> dumbbellRegex.containsMatchIn(text)
                EquipmentFilter.BARBELL -> barbellRegex.containsMatchIn(text)
                EquipmentFilter.MACHINE -> machineRegex.containsMatchIn(text)
                EquipmentFilter.CABLE -> cableRegex.containsMatchIn(text)
                EquipmentFilter.BAND -> bandRegex.containsMatchIn(text)
                EquipmentFilter.KETTLEBELL -> kettlebellRegex.containsMatchIn(text)
                EquipmentFilter.PULL_UP_BAR -> pullUpBarRegex.containsMatchIn(text)
                EquipmentFilter.OTHER -> otherEquipmentRegex.containsMatchIn(text)
            }
        }

        fun muscleLabelVi(rawName: String): String = muscleViMap[rawName] ?: rawName
    }
}
