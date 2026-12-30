package com.lyang.fitness.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class FitnessDatabase(context: Context) : SQLiteOpenHelper(
    context,
    DB_NAME,
    null,
    DB_VERSION,
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE routines (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE routine_exercises (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                routine_id INTEGER NOT NULL REFERENCES routines(id) ON DELETE CASCADE,
                exercise_id TEXT NOT NULL,
                exercise_name TEXT NOT NULL,
                order_index INTEGER NOT NULL,
                target_sets INTEGER NOT NULL DEFAULT 3,
                target_reps INTEGER NOT NULL DEFAULT 10,
                rest_seconds INTEGER NOT NULL DEFAULT 90
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE workout_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                routine_id INTEGER,
                title TEXT NOT NULL,
                started_at INTEGER NOT NULL,
                ended_at INTEGER NOT NULL,
                duration_seconds INTEGER NOT NULL,
                total_volume REAL NOT NULL DEFAULT 0,
                notes TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE workout_sets (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL REFERENCES workout_sessions(id) ON DELETE CASCADE,
                exercise_id TEXT NOT NULL,
                exercise_name TEXT NOT NULL,
                set_number INTEGER NOT NULL,
                weight_kg REAL NOT NULL DEFAULT 0,
                reps INTEGER NOT NULL DEFAULT 0,
                completed INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE body_metrics (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                recorded_at INTEGER NOT NULL,
                weight_kg REAL NOT NULL,
                height_cm REAL,
                body_fat_pct REAL,
                chest_cm REAL,
                waist_cm REAL,
                arm_cm REAL,
                notes TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_routine_ex_routine ON routine_exercises(routine_id)")
        db.execSQL("CREATE INDEX idx_workout_sets_session ON workout_sets(session_id)")
        db.execSQL("CREATE INDEX idx_workout_sets_exercise ON workout_sets(exercise_id)")
        db.execSQL("CREATE INDEX idx_body_metrics_date ON body_metrics(recorded_at)")

        createNutritionTables(db)
        seedStarterRoutines(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createNutritionTables(db)
        }
    }

    private fun createNutritionTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meal_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                logged_at INTEGER NOT NULL,
                date_key TEXT NOT NULL,
                meal_type TEXT NOT NULL,
                title TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                photo_path TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meal_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                meal_id INTEGER NOT NULL REFERENCES meal_entries(id) ON DELETE CASCADE,
                name TEXT NOT NULL,
                portion_label TEXT NOT NULL DEFAULT '',
                portion_grams REAL NOT NULL DEFAULT 100,
                calories INTEGER NOT NULL DEFAULT 0,
                protein_g REAL NOT NULL DEFAULT 0,
                carb_g REAL NOT NULL DEFAULT 0,
                fat_g REAL NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_meal_entries_date ON meal_entries(date_key)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_meal_items_meal ON meal_items(meal_id)")
    }

    private fun seedStarterRoutines(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        insertStarterRoutine(
            db = db,
            name = "Push Day (Ngực • Vai • Tay sau)",
            description = "Lịch đẩy cơ bản tập trung sức mạnh thân trên",
            createdAt = now,
            exercises = listOf(
                Triple("barbell-bench-press", "Barbell Bench Press", Triple(4, 8, 120)),
                Triple("barbell-overhead-press", "Barbell Overhead Press", Triple(3, 8, 120)),
                Triple("dumbbell-lateral-raise", "Dumbbell Lateral Raise", Triple(3, 15, 60)),
                Triple("cable-rope-overhead-tricep-extension", "Cable Rope Overhead Tricep Extension", Triple(3, 12, 75)),
            ),
        )
        insertStarterRoutine(
            db = db,
            name = "Pull Day (Lưng • Xô • Tay trước)",
            description = "Kéo lưng rộng, dày lưng và tay trước",
            createdAt = now + 1,
            exercises = listOf(
                Triple("pull-ups", "Pull Ups", Triple(4, 8, 120)),
                Triple("lat-pulldown", "Lat Pulldown", Triple(3, 12, 90)),
                Triple("barbell-deadlift", "Barbell Deadlift", Triple(3, 5, 150)),
                Triple("barbell-upright-row", "Barbell Upright Row", Triple(3, 12, 75)),
            ),
        )
        insertStarterRoutine(
            db = db,
            name = "Leg Day (Đùi • Mông • Bụng)",
            description = "Tập thân dưới toàn diện kết hợp core",
            createdAt = now + 2,
            exercises = listOf(
                Triple("barbell-squat", "Barbell Squat", Triple(4, 6, 150)),
                Triple("machine-leg-press", "Machine Leg Press", Triple(3, 12, 120)),
                Triple("lying-leg-curl", "Lying Leg Curl", Triple(3, 12, 75)),
                Triple("forward-lunge", "Forward Lunge", Triple(3, 10, 90)),
                Triple("front-plank-on-elbows", "Front Plank on Elbows", Triple(3, 45, 60)),
            ),
        )
    }

    private fun insertStarterRoutine(
        db: SQLiteDatabase,
        name: String,
        description: String,
        createdAt: Long,
        exercises: List<Triple<String, String, Triple<Int, Int, Int>>>,
    ) {
        val routineValues = ContentValues().apply {
            put("name", name)
            put("description", description)
            put("created_at", createdAt)
        }
        val routineId = db.insert("routines", null, routineValues)
        exercises.forEachIndexed { index, (exId, exName, config) ->
            val (sets, reps, rest) = config
            val itemValues = ContentValues().apply {
                put("routine_id", routineId)
                put("exercise_id", exId)
                put("exercise_name", exName)
                put("order_index", index)
                put("target_sets", sets)
                put("target_reps", reps)
                put("rest_seconds", rest)
            }
            db.insert("routine_exercises", null, itemValues)
        }
    }

    companion object {
        private const val DB_NAME = "lyang_fitness.db"
        private const val DB_VERSION = 2
    }
}
