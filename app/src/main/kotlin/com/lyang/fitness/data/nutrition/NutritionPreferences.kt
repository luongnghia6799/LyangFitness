package com.lyang.fitness.data.nutrition

import android.content.Context
import com.lyang.fitness.data.model.NutritionGoals

/**
 * Persists daily nutrition goals, selected Gemini model, and API key locally.
 */
class NutritionPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadApiKey(): String = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty().trim()

    fun saveApiKey(apiKey: String) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, apiKey.trim()).apply()
    }

    fun loadModelName(): String {
        val raw = prefs.getString(KEY_GEMINI_MODEL, DEFAULT_MODEL).orEmpty().trim()
        return normalizeModelId(raw).ifEmpty { DEFAULT_MODEL }
    }

    fun saveModelName(modelName: String) {
        val clean = normalizeModelId(modelName).ifEmpty { DEFAULT_MODEL }
        prefs.edit().putString(KEY_GEMINI_MODEL, clean).apply()
    }

    fun loadGoals(): NutritionGoals = NutritionGoals(
        calories = prefs.getInt(KEY_GOAL_CALORIES, 2000).coerceIn(800, 10000),
        proteinG = prefs.getInt(KEY_GOAL_PROTEIN, 140).coerceIn(20, 500),
        carbG = prefs.getInt(KEY_GOAL_CARB, 220).coerceIn(20, 1000),
        fatG = prefs.getInt(KEY_GOAL_FAT, 65).coerceIn(10, 300),
    )

    fun saveGoals(goals: NutritionGoals) {
        prefs.edit()
            .putInt(KEY_GOAL_CALORIES, goals.calories.coerceIn(800, 10000))
            .putInt(KEY_GOAL_PROTEIN, goals.proteinG.coerceIn(20, 500))
            .putInt(KEY_GOAL_CARB, goals.carbG.coerceIn(20, 1000))
            .putInt(KEY_GOAL_FAT, goals.fatG.coerceIn(10, 300))
            .apply()
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

        private const val PREFS_NAME = "lyang_nutrition_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model_name"
        private const val KEY_GOAL_CALORIES = "goal_calories"
        private const val KEY_GOAL_PROTEIN = "goal_protein_g"
        private const val KEY_GOAL_CARB = "goal_carb_g"
        private const val KEY_GOAL_FAT = "goal_fat_g"

        fun normalizeModelId(raw: String): String =
            raw.trim().removePrefix("models/").trim()
    }
}
