package com.lyang.fitness.data.coach

import android.graphics.Bitmap
import android.util.Base64
import app.talktofit.exerciseplayer.Exercise
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.model.RoutineExercise
import com.lyang.fitness.data.nutrition.NutritionPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class AiPlanExercise(
    val name: String,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int,
    val matchedExerciseId: String? = null,
)

data class AiPlanDay(
    val dayLabel: String,
    val title: String,
    val exercises: List<AiPlanExercise>,
)

data class AiGeneratedPlan(
    val planTitle: String,
    val summary: String,
    val days: List<AiPlanDay>,
) {
    fun dayToRoutine(day: AiPlanDay): Routine {
        return Routine(
            id = 0L,
            name = day.title,
            description = "$planTitle • ${day.dayLabel}",
            exercises = day.exercises.map { ex ->
                RoutineExercise(
                    exerciseId = ex.matchedExerciseId ?: ex.name.lowercase().replace(Regex("[^a-z0-9]+"), "-"),
                    exerciseName = ex.name,
                    targetSets = ex.sets.coerceIn(1, 10),
                    targetReps = ex.reps.coerceIn(1, 100),
                    restSeconds = ex.restSeconds.coerceIn(15, 300),
                )
            },
        )
    }

    fun toRoutines(): List<Routine> = days.map(::dayToRoutine)
}

data class CoachChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val generatedPlan: AiGeneratedPlan? = null,
    val isError: Boolean = false,
)

sealed interface CoachReplyOutcome {
    data class Success(val text: String, val plan: AiGeneratedPlan?) : CoachReplyOutcome
    data class Error(val message: String, val isApiKeyIssue: Boolean = false) : CoachReplyOutcome
}

object GeminiCoachClient {
    private const val API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val TIMEOUT_MS = 35_000

    private val planBlockRegex = Regex("\\[PLAN_JSON]\\s*(\\{[\\s\\S]*?\\})\\s*\\[/PLAN_JSON]")

    suspend fun sendChat(
        apiKey: String,
        modelName: String,
        history: List<CoachChatMessage>,
        userContextSummary: String,
        allExercises: List<Exercise>,
    ): CoachReplyOutcome = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext CoachReplyOutcome.Error(
                message = "Chưa có Gemini API Key. Hãy nhập key ở Cài đặt dinh dưỡng & AI để trò chuyện với AI Coach.",
                isApiKeyIssue = true,
            )
        }

        val normalizedModel = NutritionPreferences.normalizeModelId(modelName)
            .ifEmpty { NutritionPreferences.DEFAULT_MODEL }

        val systemText = buildString {
            appendLine("Bạn là Lyang AI Coach — huấn luyện viên thể hình & dinh dưỡng cá nhân chuyên nghiệp, thân thiện, trả lời bằng tiếng Việt ngắn gọn, rõ ràng, thực tế.")
            appendLine("Thông tin người dùng hiện tại: $userContextSummary")
            appendLine()
            appendLine("Quy tắc:")
            appendLine("1. Tư vấn kỹ thuật bài tập, chọn bài thay thế, dinh dưỡng, hồi phục dựa trên khoa học thể hình.")
            appendLine("2. CHỈ KHI người dùng yêu cầu lên lịch tập, lên plan, gợi ý buổi tập hoặc danh sách bài tập cụ thể, hãy viết giải thích ngắn gọn rồi kèm ĐÚNG 1 khối JSON ở cuối câu trả lời theo định dạng:")
            appendLine("[PLAN_JSON]")
            appendLine("""{"planTitle":"Tên giáo án ngắn gọn","summary":"Mô tả 1 câu","days":[{"dayLabel":"Buổi 1","title":"Tên buổi tập","exercises":[{"name":"Barbell Bench Press","sets":4,"reps":8,"restSeconds":90}]}]}""")
            appendLine("[/PLAN_JSON]")
            appendLine("3. Trong JSON, trường \"name\" của mỗi bài tập NÊN dùng tên tiếng Anh phổ biến chuẩn gym (ví dụ: Barbell Bench Press, Incline Dumbbell Press, Barbell Squat, Romanian Deadlift, Lat Pulldown, Dumbbell Row, Overhead Press, Lateral Raise, Push-Up, Bodyweight Squat, Plank) để app tự khớp với mô hình 3D.")
            appendLine("4. Không dùng markdown code fence ``` bên trong hoặc quanh [PLAN_JSON].")
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("$API_BASE/$normalizedModel:generateContent?key=$trimmedKey")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val contents = JSONArray()
            val recentHistory = history.takeLast(14).filter { !it.isError }
            recentHistory.forEachIndexed { idx, msg ->
                val role = if (msg.isUser) "user" else "model"
                val partText = if (msg.generatedPlan != null) {
                    "${msg.text}\n(Đã tạo giáo án: ${msg.generatedPlan.planTitle})"
                } else {
                    msg.text
                }
                val parts = JSONArray()
                // Attach image bytes for the latest user photo (and recent photo messages)
                if (msg.imageBitmap != null && idx >= recentHistory.size - 2) {
                    val base64 = encodeBitmapBase64(msg.imageBitmap)
                    parts.put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64)
                            },
                        ),
                    )
                }
                parts.put(JSONObject().put("text", partText))
                contents.put(
                    JSONObject().apply {
                        put("role", role)
                        put("parts", parts)
                    },
                )
            }

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText))),
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.65)
                        put("maxOutputTokens", 1400)
                    },
                )
            }

            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val apiMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                val isKey = code == 400 && apiMsg.contains("API key", ignoreCase = true) || code == 401 || code == 403
                val friendly = when {
                    isKey -> "API Key không hợp lệ hoặc bị từ chối. Hãy kiểm tra lại trong Cài đặt AI."
                    code == 429 -> "Đã chạm giới hạn lượt gọi Gemini API. Hãy đợi vài giây hoặc đổi model khác."
                    apiMsg.isNotBlank() -> "Lỗi Gemini ($code): $apiMsg"
                    else -> "Không kết nối được Gemini (HTTP $code)."
                }
                return@withContext CoachReplyOutcome.Error(friendly, isApiKeyIssue = isKey)
            }

            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates")
            val rawText = candidates
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()

            if (rawText.isEmpty()) {
                return@withContext CoachReplyOutcome.Error("AI không trả về nội dung. Hãy thử hỏi lại nhé.")
            }

            val (cleanText, parsedPlan) = extractPlan(rawText, allExercises)
            CoachReplyOutcome.Success(
                text = cleanText.ifBlank { "Mình đã lên xong lịch tập cho bạn bên dưới nhé!" },
                plan = parsedPlan,
            )
        } catch (e: Exception) {
            CoachReplyOutcome.Error("Lỗi mạng hoặc kết nối AI: ${e.message ?: e::class.simpleName}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun encodeBitmapBase64(source: Bitmap): String {
        val maxDim = 1024
        val w = source.width
        val h = source.height
        val scaled = if (w > maxDim || h > maxDim) {
            val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
            Bitmap.createScaledBitmap(
                source,
                (w * ratio).toInt().coerceAtLeast(1),
                (h * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            source
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
        if (scaled !== source) scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun extractPlan(rawText: String, allExercises: List<Exercise>): Pair<String, AiGeneratedPlan?> {
        val match = planBlockRegex.find(rawText) ?: return rawText to null
        val jsonStr = match.groupValues[1]
        val cleanText = rawText.replace(match.value, "").trim()

        val plan = runCatching {
            val obj = JSONObject(jsonStr)
            val planTitle = obj.optString("planTitle").trim().ifEmpty { "Giáo án AI Coach" }
            val summary = obj.optString("summary").trim()
            val daysArr = obj.optJSONArray("days") ?: JSONArray()
            val days = buildList {
                for (i in 0 until daysArr.length()) {
                    val dObj = daysArr.optJSONObject(i) ?: continue
                    val dayLabel = dObj.optString("dayLabel").trim().ifEmpty { "Buổi ${i + 1}" }
                    val title = dObj.optString("title").trim().ifEmpty { dayLabel }
                    val exArr = dObj.optJSONArray("exercises") ?: JSONArray()
                    val exercises = buildList {
                        for (j in 0 until exArr.length()) {
                            val eObj = exArr.optJSONObject(j) ?: continue
                            val rawName = eObj.optString("name").trim()
                            if (rawName.isEmpty()) continue
                            val matched = matchCatalogExercise(rawName, allExercises)
                            add(
                                AiPlanExercise(
                                    name = matched?.name ?: rawName,
                                    sets = eObj.optInt("sets", 3).coerceIn(1, 10),
                                    reps = eObj.optInt("reps", 10).coerceIn(1, 100),
                                    restSeconds = eObj.optInt("restSeconds", 90).coerceIn(15, 300),
                                    matchedExerciseId = matched?.id,
                                ),
                            )
                        }
                    }
                    if (exercises.isNotEmpty()) {
                        add(AiPlanDay(dayLabel = dayLabel, title = title, exercises = exercises))
                    }
                }
            }
            if (days.isEmpty()) null else AiGeneratedPlan(planTitle = planTitle, summary = summary, days = days)
        }.getOrNull()

        return cleanText to plan
    }

    private fun matchCatalogExercise(query: String, allExercises: List<Exercise>): Exercise? {
        if (allExercises.isEmpty()) return null
        val q = query.lowercase().trim()
        allExercises.firstOrNull { it.name.equals(q, ignoreCase = true) }?.let { return it }
        allExercises.firstOrNull { it.name.lowercase().contains(q) || q.contains(it.name.lowercase()) }?.let { return it }

        val tokens = q.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        if (tokens.isEmpty()) return null
        return allExercises
            .map { ex ->
                val exTokens = ex.name.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
                val overlap = tokens.intersect(exTokens).size
                ex to overlap
            }
            .filter { it.second >= 1 }
            .maxByOrNull { it.second }
            ?.first
    }
}
