package com.lyang.fitness.data.repository

import android.content.ContentValues
import com.lyang.fitness.data.db.FitnessDatabase
import com.lyang.fitness.data.model.BodyMetric
import com.lyang.fitness.data.model.ExerciseProgressPoint
import com.lyang.fitness.data.model.ExerciseRecordSummary
import com.lyang.fitness.data.model.MealEntry
import com.lyang.fitness.data.model.MealItem
import com.lyang.fitness.data.model.MealType
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.RoutineExercise
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.data.model.WorkoutSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class FitnessRepository(private val dbHelper: FitnessDatabase) {

    private val _routines = MutableStateFlow<List<Routine>>(emptyList())
    val routines: StateFlow<List<Routine>> = _routines.asStateFlow()

    private val _sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
    val sessions: StateFlow<List<WorkoutSession>> = _sessions.asStateFlow()

    private val _bodyMetrics = MutableStateFlow<List<BodyMetric>>(emptyList())
    val bodyMetrics: StateFlow<List<BodyMetric>> = _bodyMetrics.asStateFlow()

    private val _meals = MutableStateFlow<List<MealEntry>>(emptyList())
    val meals: StateFlow<List<MealEntry>> = _meals.asStateFlow()

    suspend fun refreshAll() {
        withContext(Dispatchers.IO) {
            _routines.value = queryRoutines()
            _sessions.value = querySessions()
            _bodyMetrics.value = queryBodyMetrics()
            _meals.value = queryMeals()
        }
    }

    suspend fun saveRoutine(routine: Routine): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val routineId = if (routine.id == 0L) {
                val values = ContentValues().apply {
                    put("name", routine.name.trim())
                    put("description", routine.description.trim())
                    put("created_at", routine.createdAt)
                }
                db.insert("routines", null, values)
            } else {
                val values = ContentValues().apply {
                    put("name", routine.name.trim())
                    put("description", routine.description.trim())
                }
                db.update("routines", values, "id = ?", arrayOf(routine.id.toString()))
                db.delete("routine_exercises", "routine_id = ?", arrayOf(routine.id.toString()))
                routine.id
            }

            routine.exercises.forEachIndexed { index, ex ->
                val values = ContentValues().apply {
                    put("routine_id", routineId)
                    put("exercise_id", ex.exerciseId)
                    put("exercise_name", ex.exerciseName)
                    put("order_index", index)
                    put("target_sets", ex.targetSets)
                    put("target_reps", ex.targetReps)
                    put("rest_seconds", ex.restSeconds)
                }
                db.insert("routine_exercises", null, values)
            }
            db.setTransactionSuccessful()
            _routines.value = queryRoutines()
            routineId
        } finally {
            db.endTransaction()
        }
    }

    suspend fun addExerciseToRoutine(
        routineId: Long,
        exerciseId: String,
        exerciseName: String,
    ) = withContext(Dispatchers.IO) {
        val existing = queryRoutines().firstOrNull { it.id == routineId } ?: return@withContext
        val updated = existing.copy(
            exercises = existing.exercises + RoutineExercise(
                routineId = routineId,
                exerciseId = exerciseId,
                exerciseName = exerciseName,
                orderIndex = existing.exercises.size,
                targetSets = 3,
                targetReps = 10,
                restSeconds = 90,
            )
        )
        saveRoutine(updated)
    }

    suspend fun deleteRoutine(routineId: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete("routines", "id = ?", arrayOf(routineId.toString()))
        _routines.value = queryRoutines()
    }

    suspend fun saveWorkoutSession(session: WorkoutSession): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                if (session.routineId != null) put("routine_id", session.routineId) else putNull("routine_id")
                put("title", session.title)
                put("started_at", session.startedAt)
                put("ended_at", session.endedAt)
                put("duration_seconds", session.durationSeconds)
                put("total_volume", session.totalVolume)
                put("notes", session.notes)
            }
            val sessionId = db.insert("workout_sessions", null, values)
            for (set in session.sets) {
                val setValues = ContentValues().apply {
                    put("session_id", sessionId)
                    put("exercise_id", set.exerciseId)
                    put("exercise_name", set.exerciseName)
                    put("set_number", set.setNumber)
                    put("weight_kg", set.weightKg)
                    put("reps", set.reps)
                    put("completed", if (set.completed) 1 else 0)
                }
                db.insert("workout_sets", null, setValues)
            }
            db.setTransactionSuccessful()
            _sessions.value = querySessions()
            sessionId
        } finally {
            db.endTransaction()
        }
    }

    suspend fun deleteWorkoutSession(sessionId: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete("workout_sessions", "id = ?", arrayOf(sessionId.toString()))
        _sessions.value = querySessions()
    }

    suspend fun addBodyMetric(metric: BodyMetric): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("recorded_at", metric.recordedAt)
            put("weight_kg", metric.weightKg)
            metric.heightCm?.let { put("height_cm", it) } ?: putNull("height_cm")
            metric.bodyFatPct?.let { put("body_fat_pct", it) } ?: putNull("body_fat_pct")
            metric.chestCm?.let { put("chest_cm", it) } ?: putNull("chest_cm")
            metric.waistCm?.let { put("waist_cm", it) } ?: putNull("waist_cm")
            metric.armCm?.let { put("arm_cm", it) } ?: putNull("arm_cm")
            put("notes", metric.notes.trim())
        }
        val id = dbHelper.writableDatabase.insert("body_metrics", null, values)
        _bodyMetrics.value = queryBodyMetrics()
        id
    }

    suspend fun deleteBodyMetric(id: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete("body_metrics", "id = ?", arrayOf(id.toString()))
        _bodyMetrics.value = queryBodyMetrics()
    }

    fun getLastSetsForExercise(exerciseId: String): List<WorkoutSet> {
        val lastSession = _sessions.value.firstOrNull { session ->
            session.sets.any { it.exerciseId == exerciseId && it.completed }
        } ?: return emptyList()
        return lastSession.sets.filter { it.exerciseId == exerciseId && it.completed }
    }

    fun computeExerciseRecords(): List<ExerciseRecordSummary> {
        val sessionsList = _sessions.value
        val byExercise = mutableMapOf<String, MutableList<Pair<Long, List<WorkoutSet>>>>()
        for (session in sessionsList) {
            session.sets
                .filter { it.completed && it.reps > 0 }
                .groupBy { it.exerciseId }
                .forEach { (exId, sets) ->
                    byExercise.getOrPut(exId) { mutableListOf() }.add(session.startedAt to sets)
                }
        }
        return byExercise.map { (exId, entries) ->
            val name = entries.first().second.first().exerciseName
            val allSets = entries.flatMap { it.second }
            ExerciseRecordSummary(
                exerciseId = exId,
                exerciseName = name,
                bestWeightKg = allSets.maxOfOrNull { it.weightKg } ?: 0.0,
                best1Rm = allSets.maxOfOrNull { it.estimatedOneRepMax } ?: 0.0,
                sessionCount = entries.size,
            )
        }.sortedByDescending { it.sessionCount }
    }

    fun computeProgressPoints(exerciseId: String): List<ExerciseProgressPoint> {
        return _sessions.value
            .sortedBy { it.startedAt }
            .mapNotNull { session ->
                val sets = session.sets.filter { it.exerciseId == exerciseId && it.completed && it.reps > 0 }
                if (sets.isEmpty()) return@mapNotNull null
                ExerciseProgressPoint(
                    sessionDate = session.startedAt,
                    maxWeightKg = sets.maxOf { it.weightKg },
                    estimated1Rm = sets.maxOf { it.estimatedOneRepMax },
                    totalVolume = sets.sumOf { it.volume },
                )
            }
    }

    private fun queryRoutines(): List<Routine> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<Routine>()
        db.rawQuery(
            "SELECT id, name, description, created_at FROM routines ORDER BY created_at ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val exercises = queryRoutineExercises(id)
                result.add(
                    Routine(
                        id = id,
                        name = cursor.getString(1),
                        description = cursor.getString(2),
                        createdAt = cursor.getLong(3),
                        exercises = exercises,
                    )
                )
            }
        }
        return result
    }

    private fun queryRoutineExercises(routineId: Long): List<RoutineExercise> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<RoutineExercise>()
        db.rawQuery(
            """
            SELECT id, routine_id, exercise_id, exercise_name, order_index, target_sets, target_reps, rest_seconds
            FROM routine_exercises
            WHERE routine_id = ?
            ORDER BY order_index ASC
            """.trimIndent(),
            arrayOf(routineId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    RoutineExercise(
                        id = cursor.getLong(0),
                        routineId = cursor.getLong(1),
                        exerciseId = cursor.getString(2),
                        exerciseName = cursor.getString(3),
                        orderIndex = cursor.getInt(4),
                        targetSets = cursor.getInt(5),
                        targetReps = cursor.getInt(6),
                        restSeconds = cursor.getInt(7),
                    )
                )
            }
        }
        return list
    }

    private fun querySessions(): List<WorkoutSession> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<WorkoutSession>()
        db.rawQuery(
            """
            SELECT id, routine_id, title, started_at, ended_at, duration_seconds, total_volume, notes
            FROM workout_sessions
            ORDER BY started_at DESC
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                list.add(
                    WorkoutSession(
                        id = id,
                        routineId = if (cursor.isNull(1)) null else cursor.getLong(1),
                        title = cursor.getString(2),
                        startedAt = cursor.getLong(3),
                        endedAt = cursor.getLong(4),
                        durationSeconds = cursor.getLong(5),
                        totalVolume = cursor.getDouble(6),
                        notes = cursor.getString(7),
                        sets = queryWorkoutSets(id),
                    )
                )
            }
        }
        return list
    }

    private fun queryWorkoutSets(sessionId: Long): List<WorkoutSet> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<WorkoutSet>()
        db.rawQuery(
            """
            SELECT id, session_id, exercise_id, exercise_name, set_number, weight_kg, reps, completed
            FROM workout_sets
            WHERE session_id = ?
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(sessionId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    WorkoutSet(
                        id = cursor.getLong(0),
                        sessionId = cursor.getLong(1),
                        exerciseId = cursor.getString(2),
                        exerciseName = cursor.getString(3),
                        setNumber = cursor.getInt(4),
                        weightKg = cursor.getDouble(5),
                        reps = cursor.getInt(6),
                        completed = cursor.getInt(7) == 1,
                    )
                )
            }
        }
        return list
    }

    private fun queryBodyMetrics(): List<BodyMetric> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<BodyMetric>()
        db.rawQuery(
            """
            SELECT id, recorded_at, weight_kg, height_cm, body_fat_pct, chest_cm, waist_cm, arm_cm, notes
            FROM body_metrics
            ORDER BY recorded_at DESC
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    BodyMetric(
                        id = cursor.getLong(0),
                        recordedAt = cursor.getLong(1),
                        weightKg = cursor.getDouble(2),
                        heightCm = if (cursor.isNull(3)) null else cursor.getDouble(3),
                        bodyFatPct = if (cursor.isNull(4)) null else cursor.getDouble(4),
                        chestCm = if (cursor.isNull(5)) null else cursor.getDouble(5),
                        waistCm = if (cursor.isNull(6)) null else cursor.getDouble(6),
                        armCm = if (cursor.isNull(7)) null else cursor.getDouble(7),
                        notes = cursor.getString(8),
                    )
                )
            }
        }
        return list
    }

    suspend fun saveMealEntry(entry: MealEntry): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put("logged_at", entry.loggedAt)
                put("date_key", entry.dateKey)
                put("meal_type", entry.mealType.dbValue)
                put("title", entry.title.trim())
                put("notes", entry.notes.trim())
                if (entry.photoPath != null) put("photo_path", entry.photoPath) else putNull("photo_path")
            }
            val mealId = if (entry.id == 0L) {
                db.insert("meal_entries", null, values)
            } else {
                db.update("meal_entries", values, "id = ?", arrayOf(entry.id.toString()))
                db.delete("meal_items", "meal_id = ?", arrayOf(entry.id.toString()))
                entry.id
            }

            for (item in entry.items) {
                val itemValues = ContentValues().apply {
                    put("meal_id", mealId)
                    put("name", item.name.trim())
                    put("portion_label", item.portionLabel.trim())
                    put("portion_grams", item.portionGrams)
                    put("calories", item.calories)
                    put("protein_g", item.proteinG)
                    put("carb_g", item.carbG)
                    put("fat_g", item.fatG)
                }
                db.insert("meal_items", null, itemValues)
            }
            db.setTransactionSuccessful()
            _meals.value = queryMeals()
            mealId
        } finally {
            db.endTransaction()
        }
    }

    suspend fun deleteMealEntry(mealId: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete("meal_entries", "id = ?", arrayOf(mealId.toString()))
        _meals.value = queryMeals()
    }

    private fun queryMeals(): List<MealEntry> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<MealEntry>()
        db.rawQuery(
            """
            SELECT id, logged_at, date_key, meal_type, title, notes, photo_path
            FROM meal_entries
            ORDER BY logged_at DESC
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                list.add(
                    MealEntry(
                        id = id,
                        loggedAt = cursor.getLong(1),
                        dateKey = cursor.getString(2),
                        mealType = MealType.fromDb(cursor.getString(3)),
                        title = cursor.getString(4),
                        notes = cursor.getString(5),
                        photoPath = if (cursor.isNull(6)) null else cursor.getString(6),
                        items = queryMealItems(id),
                    )
                )
            }
        }
        return list
    }

    private fun queryMealItems(mealId: Long): List<MealItem> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<MealItem>()
        db.rawQuery(
            """
            SELECT id, meal_id, name, portion_label, portion_grams, calories, protein_g, carb_g, fat_g
            FROM meal_items
            WHERE meal_id = ?
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(mealId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    MealItem(
                        id = cursor.getLong(0),
                        mealId = cursor.getLong(1),
                        name = cursor.getString(2),
                        portionLabel = cursor.getString(3),
                        portionGrams = cursor.getDouble(4),
                        calories = cursor.getInt(5),
                        proteinG = cursor.getDouble(6),
                        carbG = cursor.getDouble(7),
                        fatG = cursor.getDouble(8),
                    )
                )
            }
        }
        return list
    }
}
