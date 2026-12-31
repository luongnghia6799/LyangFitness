package com.lyang.fitness.data.workout

import app.talktofit.exerciseplayer.Exercise
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.RoutineExercise
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.repository.EquipmentFilter
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.data.repository.MuscleGroupFilter

enum class SmartEquipmentMode(val labelVi: String) {
    FULL_GYM("Full Gym"),
    DUMBBELL_ONLY("Tạ đơn"),
    BODYWEIGHT("Không dụng cụ"),
}

enum class ProPlanCategory(val labelVi: String) {
    ALL("Tất cả"),
    HYPERTROPHY("Tăng cơ"),
    STRENGTH("Sức mạnh"),
    HOME("Tại nhà"),
    FAT_LOSS("Giảm mỡ"),
}

data class ProExerciseTemplate(
    val keyword: String,
    val fallbackMuscle: MuscleGroupFilter,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int = 90,
)

data class ProPlanDay(
    val dayLabel: String,
    val title: String,
    val focusVi: String,
    val exercises: List<ProExerciseTemplate>,
)

data class ProTrainingPlan(
    val id: String,
    val title: String,
    val authorTag: String,
    val durationLabel: String,
    val daysPerWeek: Int,
    val levelVi: String,
    val category: ProPlanCategory,
    val summary: String,
    val equipmentNote: String,
    val days: List<ProPlanDay>,
)

data class SmartWorkoutSuggestion(
    val routine: Routine,
    val undertrainedGroups: List<MuscleGroupFilter>,
    val equipmentMode: SmartEquipmentMode,
)

object SmartWorkoutGenerator {
    private val targetGroups = listOf(
        MuscleGroupFilter.CHEST,
        MuscleGroupFilter.BACK,
        MuscleGroupFilter.LEGS,
        MuscleGroupFilter.SHOULDERS,
        MuscleGroupFilter.ARMS,
        MuscleGroupFilter.CORE,
    )

    fun generate(
        sessions: List<WorkoutSession>,
        allExercises: List<Exercise>,
        findExercise: (String) -> Exercise?,
        equipmentMode: SmartEquipmentMode,
    ): SmartWorkoutSuggestion {
        val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        val recentSessions = sessions.filter { it.startedAt >= cutoff }
        val setsByGroup = targetGroups.associateWith { 0 }.toMutableMap()

        for (session in recentSessions) {
            for (set in session.sets) {
                if (!set.completed) continue
                val ex = findExercise(set.exerciseId) ?: continue
                val primary = ex.muscles.maxByOrNull { it.share }?.name ?: continue
                val group = targetGroups.firstOrNull { primary in it.rawMuscles } ?: continue
                setsByGroup[group] = (setsByGroup[group] ?: 0) + 1
            }
        }

        // Pick top 3 least-trained muscle groups in the last 7 days
        val undertrained = setsByGroup.entries
            .sortedBy { it.value }
            .take(3)
            .map { it.key }

        val pool = allExercises.filter { ex ->
            when (equipmentMode) {
                SmartEquipmentMode.FULL_GYM -> true
                SmartEquipmentMode.DUMBBELL_ONLY ->
                    ExerciseCatalogRepository.matchesEquipment(ex, EquipmentFilter.DUMBBELL) ||
                        ExerciseCatalogRepository.matchesEquipment(ex, EquipmentFilter.BODYWEIGHT)
                SmartEquipmentMode.BODYWEIGHT ->
                    ExerciseCatalogRepository.matchesEquipment(ex, EquipmentFilter.BODYWEIGHT)
            }
        }.ifEmpty { allExercises }

        val picked = mutableListOf<Exercise>()
        val usedIds = HashSet<String>()

        for (group in undertrained) {
            val candidates = pool
                .filter { ex ->
                    ex.id !in usedIds &&
                        ex.muscles.any { it.name in group.rawMuscles && it.share >= 0.45f }
                }
                .sortedWith(
                    compareByDescending<Exercise> { it.mistakes.isNotEmpty() }
                        .thenByDescending { ex ->
                            ex.muscles.filter { it.name in group.rawMuscles }.maxOfOrNull { it.share } ?: 0f
                        },
                )
            for (ex in candidates.take(2)) {
                picked.add(ex)
                usedIds.add(ex.id)
            }
        }

        val routineExercises = picked.mapIndexed { idx, ex ->
            RoutineExercise(
                exerciseId = ex.id,
                exerciseName = ex.name,
                targetSets = if (idx < 2) 4 else 3,
                targetReps = if (equipmentMode == SmartEquipmentMode.BODYWEIGHT) 15 else 10,
                restSeconds = if (idx < 2) 90 else 60,
            )
        }

        val focusLabel = undertrained.take(2).joinToString(" & ") { it.labelVi }
        val routine = Routine(
            id = 0L,
            name = "Gợi ý thông minh • $focusLabel",
            description = "Tự động chọn từ nhóm cơ ít tập 7 ngày qua (${equipmentMode.labelVi})",
            exercises = routineExercises,
        )

        return SmartWorkoutSuggestion(
            routine = routine,
            undertrainedGroups = undertrained,
            equipmentMode = equipmentMode,
        )
    }
}

object ProTrainingPlansRepository {
    val plans: List<ProTrainingPlan> = listOf(
        ProTrainingPlan(
            id = "ppl_pro_8w",
            title = "Push / Pull / Legs Chuyên Sâu",
            authorTag = "Giáo án Hypertrophy • Chuẩn Khoa Học",
            durationLabel = "8 tuần (2 tháng)",
            daysPerWeek = 6,
            levelVi = "Trung bình – Nâng cao",
            category = ProPlanCategory.HYPERTROPHY,
            summary = "Tối ưu tần suất 2 lần/tuần cho mọi nhóm cơ với khối lượng chuẩn khoa học 14–18 set/nhóm cơ.",
            equipmentNote = "Full Gym (Tạ đòn, Tạ đơn, Cáp)",
            days = listOf(
                ProPlanDay(
                    dayLabel = "Buổi 1 & 4",
                    title = "Push • Ngực, Vai trước & Tay sau",
                    focusVi = "Đẩy ngang + Đẩy dọc + Cô lập tay sau",
                    exercises = listOf(
                        ProExerciseTemplate("barbell bench press", MuscleGroupFilter.CHEST, 4, 8, 120),
                        ProExerciseTemplate("incline dumbbell", MuscleGroupFilter.CHEST, 3, 10, 90),
                        ProExerciseTemplate("overhead press", MuscleGroupFilter.SHOULDERS, 3, 8, 90),
                        ProExerciseTemplate("lateral raise", MuscleGroupFilter.SHOULDERS, 3, 14, 60),
                        ProExerciseTemplate("tricep", MuscleGroupFilter.ARMS, 3, 12, 60),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Buổi 2 & 5",
                    title = "Pull • Lưng Xô, Vai sau & Tay trước",
                    focusVi = "Kéo dọc + Kéo ngang + Cô lập tay trước",
                    exercises = listOf(
                        ProExerciseTemplate("pull-up", MuscleGroupFilter.BACK, 4, 8, 120),
                        ProExerciseTemplate("barbell row", MuscleGroupFilter.BACK, 4, 8, 90),
                        ProExerciseTemplate("lat pulldown", MuscleGroupFilter.BACK, 3, 10, 90),
                        ProExerciseTemplate("face pull", MuscleGroupFilter.SHOULDERS, 3, 15, 60),
                        ProExerciseTemplate("bicep curl", MuscleGroupFilter.ARMS, 3, 12, 60),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Buổi 3 & 6",
                    title = "Legs • Đùi trước, Đùi sau & Mông",
                    focusVi = "Squat nền tảng + Hip Hinge + Bắp chân",
                    exercises = listOf(
                        ProExerciseTemplate("barbell squat", MuscleGroupFilter.LEGS, 4, 8, 150),
                        ProExerciseTemplate("romanian deadlift", MuscleGroupFilter.LEGS, 4, 10, 120),
                        ProExerciseTemplate("lunge", MuscleGroupFilter.LEGS, 3, 12, 90),
                        ProExerciseTemplate("leg curl", MuscleGroupFilter.LEGS, 3, 12, 60),
                        ProExerciseTemplate("calf raise", MuscleGroupFilter.LEGS, 4, 15, 60),
                    ),
                ),
            ),
        ),
        ProTrainingPlan(
            id = "upper_lower_8w",
            title = "Upper / Lower Cân Bằng 4 Ngày",
            authorTag = "Giáo án Powerbuilding",
            durationLabel = "8 tuần (2 tháng)",
            daysPerWeek = 4,
            levelVi = "Mọi trình độ",
            category = ProPlanCategory.HYPERTROPHY,
            summary = "Chia 2 buổi Thân trên + 2 buổi Thân dưới mỗi tuần, hồi phục cực tốt mà vẫn tăng cơ và sức mạnh đều.",
            equipmentNote = "Full Gym",
            days = listOf(
                ProPlanDay(
                    dayLabel = "Thứ 2",
                    title = "Upper A • Sức mạnh Thân trên",
                    focusVi = "Compound nặng Ngực & Lưng",
                    exercises = listOf(
                        ProExerciseTemplate("barbell bench press", MuscleGroupFilter.CHEST, 4, 6, 120),
                        ProExerciseTemplate("barbell row", MuscleGroupFilter.BACK, 4, 8, 120),
                        ProExerciseTemplate("dumbbell shoulder press", MuscleGroupFilter.SHOULDERS, 3, 10, 90),
                        ProExerciseTemplate("hammer curl", MuscleGroupFilter.ARMS, 3, 12, 60),
                        ProExerciseTemplate("tricep", MuscleGroupFilter.ARMS, 3, 12, 60),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Thứ 3",
                    title = "Lower A • Đùi trước & Core",
                    focusVi = "Squat + Leg Press + Bụng",
                    exercises = listOf(
                        ProExerciseTemplate("barbell squat", MuscleGroupFilter.LEGS, 4, 6, 150),
                        ProExerciseTemplate("leg press", MuscleGroupFilter.LEGS, 3, 10, 90),
                        ProExerciseTemplate("leg curl", MuscleGroupFilter.LEGS, 3, 12, 60),
                        ProExerciseTemplate("plank", MuscleGroupFilter.CORE, 3, 45, 60),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Thứ 5",
                    title = "Upper B • Phì đại Thân trên",
                    focusVi = "Ngực trên + Xô + Vai giữa",
                    exercises = listOf(
                        ProExerciseTemplate("incline dumbbell", MuscleGroupFilter.CHEST, 4, 10, 90),
                        ProExerciseTemplate("lat pulldown", MuscleGroupFilter.BACK, 4, 10, 90),
                        ProExerciseTemplate("cable fly", MuscleGroupFilter.CHEST, 3, 12, 60),
                        ProExerciseTemplate("lateral raise", MuscleGroupFilter.SHOULDERS, 4, 15, 60),
                        ProExerciseTemplate("curl", MuscleGroupFilter.ARMS, 3, 12, 60),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Thứ 6",
                    title = "Lower B • Đùi sau & Mông",
                    focusVi = "RDL + Bulgarian Split Squat + Bắp chân",
                    exercises = listOf(
                        ProExerciseTemplate("romanian deadlift", MuscleGroupFilter.LEGS, 4, 8, 120),
                        ProExerciseTemplate("bulgarian split squat", MuscleGroupFilter.LEGS, 3, 10, 90),
                        ProExerciseTemplate("hip thrust", MuscleGroupFilter.LEGS, 3, 12, 90),
                        ProExerciseTemplate("calf raise", MuscleGroupFilter.LEGS, 4, 15, 60),
                    ),
                ),
            ),
        ),
        ProTrainingPlan(
            id = "strength_5x5_12w",
            title = "5×5 Sức Mạnh Nền Tảng",
            authorTag = "Giáo án Strength Classic",
            durationLabel = "12 tuần (3 tháng)",
            daysPerWeek = 3,
            levelVi = "Người mới – Trung bình",
            category = ProPlanCategory.STRENGTH,
            summary = "Tập trung 5 bài compound kinh điển (Squat, Bench, Deadlift, OHP, Row), tăng tạ tuyến tính mỗi buổi.",
            equipmentNote = "Tạ đòn (Barbell) & Giá đỡ",
            days = listOf(
                ProPlanDay(
                    dayLabel = "Buổi A (T2 / T6)",
                    title = "5×5 A • Squat, Bench & Row",
                    focusVi = "3 bài đa khớp cốt lõi",
                    exercises = listOf(
                        ProExerciseTemplate("barbell squat", MuscleGroupFilter.LEGS, 5, 5, 180),
                        ProExerciseTemplate("barbell bench press", MuscleGroupFilter.CHEST, 5, 5, 180),
                        ProExerciseTemplate("barbell row", MuscleGroupFilter.BACK, 5, 5, 150),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Buổi B (T4)",
                    title = "5×5 B • Squat, OHP & Deadlift",
                    focusVi = "Tối đa lực đẩy vai & kéo lưng",
                    exercises = listOf(
                        ProExerciseTemplate("barbell squat", MuscleGroupFilter.LEGS, 5, 5, 180),
                        ProExerciseTemplate("overhead press", MuscleGroupFilter.SHOULDERS, 5, 5, 150),
                        ProExerciseTemplate("deadlift", MuscleGroupFilter.BACK, 3, 5, 180),
                    ),
                ),
            ),
        ),
        ProTrainingPlan(
            id = "dumbbell_home_4w",
            title = "Tạ Đơn Tại Nhà 4 Tuần",
            authorTag = "Home Gym Pro",
            durationLabel = "4 tuần (1 tháng)",
            daysPerWeek = 4,
            levelVi = "Mọi trình độ",
            category = ProPlanCategory.HOME,
            summary = "Chỉ cần 1 cặp tạ đơn điều chỉnh là đủ xây dựng cơ bắp toàn diện ngay tại phòng khách.",
            equipmentNote = "Chỉ cần Tạ đơn (Dumbbell)",
            days = listOf(
                ProPlanDay(
                    dayLabel = "Thứ 2 & 5",
                    title = "Thân trên Tạ đơn",
                    focusVi = "Ngực, Lưng, Vai & Tay với Dumbbell",
                    exercises = listOf(
                        ProExerciseTemplate("dumbbell bench", MuscleGroupFilter.CHEST, 4, 10, 90),
                        ProExerciseTemplate("dumbbell row", MuscleGroupFilter.BACK, 4, 10, 90),
                        ProExerciseTemplate("arnold press", MuscleGroupFilter.SHOULDERS, 3, 12, 75),
                        ProExerciseTemplate("dumbbell lateral raise", MuscleGroupFilter.SHOULDERS, 3, 15, 60),
                        ProExerciseTemplate("hammer curl", MuscleGroupFilter.ARMS, 3, 12, 60),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Thứ 3 & 6",
                    title = "Thân dưới & Core Tạ đơn",
                    focusVi = "Goblet Squat, RDL & Lunge",
                    exercises = listOf(
                        ProExerciseTemplate("goblet squat", MuscleGroupFilter.LEGS, 4, 12, 90),
                        ProExerciseTemplate("dumbbell romanian", MuscleGroupFilter.LEGS, 4, 10, 90),
                        ProExerciseTemplate("dumbbell lunge", MuscleGroupFilter.LEGS, 3, 12, 75),
                        ProExerciseTemplate("dumbbell calf", MuscleGroupFilter.LEGS, 3, 15, 60),
                        ProExerciseTemplate("crunch", MuscleGroupFilter.CORE, 3, 20, 45),
                    ),
                ),
            ),
        ),
        ProTrainingPlan(
            id = "bodyweight_shred_4w",
            title = "Bodyweight Đốt Mỡ 4 Tuần",
            authorTag = "Calisthenics & Conditioning",
            durationLabel = "4 tuần (1 tháng)",
            daysPerWeek = 4,
            levelVi = "Người mới – Trung bình",
            category = ProPlanCategory.FAT_LOSS,
            summary = "Không cần dụng cụ, nghỉ ngắn 45s giữ nhịp tim cao, siết cơ và đốt năng lượng cực nhanh.",
            equipmentNote = "Không cần dụng cụ (Bodyweight)",
            days = listOf(
                ProPlanDay(
                    dayLabel = "Buổi A (T2 / T5)",
                    title = "Đẩy & Core Không Dụng Cụ",
                    focusVi = "Hít đất biến thể + Siết bụng",
                    exercises = listOf(
                        ProExerciseTemplate("push-up", MuscleGroupFilter.CHEST, 4, 15, 45),
                        ProExerciseTemplate("archer push-up", MuscleGroupFilter.CHEST, 3, 10, 60),
                        ProExerciseTemplate("pike push", MuscleGroupFilter.SHOULDERS, 3, 12, 60),
                        ProExerciseTemplate("plank", MuscleGroupFilter.CORE, 3, 45, 45),
                        ProExerciseTemplate("mountain climber", MuscleGroupFilter.CORE, 3, 30, 45),
                    ),
                ),
                ProPlanDay(
                    dayLabel = "Buổi B (T3 / T6)",
                    title = "Chân & Mông Đốt Mỡ",
                    focusVi = "Squat + Lunge + Glute Bridge",
                    exercises = listOf(
                        ProExerciseTemplate("bodyweight squat", MuscleGroupFilter.LEGS, 4, 20, 45),
                        ProExerciseTemplate("reverse lunge", MuscleGroupFilter.LEGS, 3, 16, 45),
                        ProExerciseTemplate("glute bridge", MuscleGroupFilter.LEGS, 4, 15, 45),
                        ProExerciseTemplate("wall sit", MuscleGroupFilter.LEGS, 3, 45, 45),
                    ),
                ),
            ),
        ),
    )

    fun resolveDayToRoutine(
        plan: ProTrainingPlan,
        day: ProPlanDay,
        allExercises: List<Exercise>,
    ): Routine {
        val used = HashSet<String>()
        val resolved = day.exercises.mapNotNull { tmpl ->
            val kw = tmpl.keyword.lowercase()
            val exact = allExercises.firstOrNull { ex ->
                ex.id !in used && (ex.name.lowercase().contains(kw) || ex.id.lowercase().contains(kw.replace(" ", "-")))
            }
            val match = exact ?: allExercises.firstOrNull { ex ->
                ex.id !in used && ex.muscles.any { it.name in tmpl.fallbackMuscle.rawMuscles && it.share >= 0.45f }
            }
            match?.let { ex ->
                used.add(ex.id)
                RoutineExercise(
                    exerciseId = ex.id,
                    exerciseName = ex.name,
                    targetSets = tmpl.sets,
                    targetReps = tmpl.reps,
                    restSeconds = tmpl.restSeconds,
                )
            }
        }
        return Routine(
            id = 0L,
            name = day.title,
            description = "${plan.title} • ${day.dayLabel}",
            exercises = resolved,
        )
    }
}
