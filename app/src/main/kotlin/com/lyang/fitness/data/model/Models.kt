package com.lyang.fitness.data.model

data class Routine(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val exercises: List<RoutineExercise> = emptyList(),
)

data class RoutineExercise(
    val id: Long = 0,
    val routineId: Long = 0,
    val exerciseId: String,
    val exerciseName: String,
    val orderIndex: Int = 0,
    val targetSets: Int = 3,
    val targetReps: Int = 10,
    val restSeconds: Int = 90,
)

data class WorkoutSession(
    val id: Long = 0,
    val routineId: Long? = null,
    val title: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val totalVolume: Double,
    val notes: String = "",
    val sets: List<WorkoutSet> = emptyList(),
)

data class WorkoutSet(
    val id: Long = 0,
    val sessionId: Long = 0,
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val completed: Boolean = true,
) {
    val volume: Double get() = weightKg * reps
    /** Epley estimated 1RM formula. */
    val estimatedOneRepMax: Double
        get() = if (reps <= 1) weightKg else weightKg * (1.0 + reps / 30.0)
}

data class BodyMetric(
    val id: Long = 0,
    val recordedAt: Long = System.currentTimeMillis(),
    val weightKg: Double,
    val heightCm: Double? = null,
    val bodyFatPct: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val armCm: Double? = null,
    val notes: String = "",
) {
    val bmi: Double?
        get() {
            val h = heightCm ?: return null
            if (h <= 0.0) return null
            val meters = h / 100.0
            return weightKg / (meters * meters)
        }
}

data class ExerciseProgressPoint(
    val sessionDate: Long,
    val maxWeightKg: Double,
    val estimated1Rm: Double,
    val totalVolume: Double,
)

data class ExerciseRecordSummary(
    val exerciseId: String,
    val exerciseName: String,
    val bestWeightKg: Double,
    val best1Rm: Double,
    val sessionCount: Int,
)

/** In-memory editable state for an active workout session. */
data class ActiveWorkoutState(
    val routineId: Long? = null,
    val title: String = "Buổi tập tự do",
    val startedAt: Long = System.currentTimeMillis(),
    val exercises: List<ActiveExerciseBlock> = emptyList(),
    val notes: String = "",
) {
    val completedSetsCount: Int
        get() = exercises.sumOf { block -> block.sets.count { it.completed } }

    val totalVolume: Double
        get() = exercises.sumOf { block ->
            block.sets.filter { it.completed }.sumOf { it.weightKg * it.reps }
        }
}

data class ActiveExerciseBlock(
    val exerciseId: String,
    val exerciseName: String,
    val restSeconds: Int = 90,
    val sets: List<ActiveSetEntry>,
)

data class ActiveSetEntry(
    val setNumber: Int,
    val weightInput: String = "",
    val repsInput: String = "10",
    val completed: Boolean = false,
) {
    val weightKg: Double get() = weightInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val reps: Int get() = repsInput.toIntOrNull() ?: 0
}
