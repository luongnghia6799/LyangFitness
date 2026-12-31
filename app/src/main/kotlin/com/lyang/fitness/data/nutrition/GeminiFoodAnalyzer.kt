package com.lyang.fitness.data.nutrition

import android.graphics.Bitmap
import android.util.Base64
import com.lyang.fitness.data.model.DetectedFoodItem
import com.lyang.fitness.data.model.FoodAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class GeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String = "",
)

sealed interface ModelListOutcome {
    data class Success(val models: List<GeminiModelInfo>) : ModelListOutcome
    data class Error(val message: String) : ModelListOutcome
}

sealed interface FoodAnalysisOutcome {
    data class Success(val result: FoodAnalysisResult) : FoodAnalysisOutcome
    data class Error(
        val message: String,
        val isApiKeyIssue: Boolean = false,
        val isModelIssue: Boolean = false,
    ) : FoodAnalysisOutcome
}

/**
 * Calls Google Gemini multimodal REST API (using plain HttpURLConnection + org.json,
 * matching AppUpdateChecker) to list available models and analyze food photos.
 */
object GeminiFoodAnalyzer {
    private const val API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val TIMEOUT_MS = 35_000
    private const val LIST_TIMEOUT_MS = 15_000
    private const val MAX_IMAGE_DIM = 1024
    private const val JPEG_QUALITY = 82

    private const val ANALYSIS_PROMPT = """
Bạn là chuyên gia dinh dưỡng am hiểu ẩm thực Việt Nam và quốc tế.
Hãy phân tích bức ảnh đồ ăn này, nhận diện tất cả các món ăn/thành phần chính có thể thấy và ước tính calo cùng macronutrients (protein, carb, fat) một cách thực tế.

Yêu cầu bắt buộc:
- Chỉ trả về JSON hợp lệ theo đúng cấu trúc dưới đây, không kèm markdown hay giải thích ngoài JSON.
- Tên món ăn và ghi chú viết bằng tiếng Việt tự nhiên (ví dụ: "Cơm tấm sườn nướng", "Phở bò tái", "Trứng ốp la", "Ức gà áp chảo").
- Nếu trong ảnh không có đồ ăn/đồ uống, trả về "items": [] và giải thích ngắn trong "summaryNote".
- Mỗi phần tử trong "items" phải có:
  - "name": string (tên món)
  - "portionLabel": string (ví dụ: "1 tô vừa", "1 đĩa", "1 quả", "100g")
  - "portionGrams": number (khối lượng ước tính bằng gram, > 0)
  - "calories": integer (kcal ước tính)
  - "proteinG": number (gram đạm)
  - "carbG": number (gram tinh bột)
  - "fatG": number (gram chất béo)

Cấu trúc JSON:
{
  "mealTitle": "Tên tổng quát của bữa ăn",
  "summaryNote": "Ghi chú ngắn về độ chính xác hoặc cách chế biến (dầu mỡ, nước sốt...)",
  "items": [
    {
      "name": "Tên món",
      "portionLabel": "1 phần",
      "portionGrams": 250,
      "calories": 350,
      "proteinG": 20,
      "carbG": 40,
      "fatG": 10
    }
  ]
}
"""

    suspend fun fetchAvailableModels(apiKey: String): ModelListOutcome = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext ModelListOutcome.Error(
                "Hãy nhập Gemini API Key trước khi tải danh sách model.",
            )
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("$API_BASE?pageSize=100&key=$trimmedKey")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = LIST_TIMEOUT_MS
                readTimeout = LIST_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val apiMessage = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                return@withContext ModelListOutcome.Error(
                    when (code) {
                        400, 401, 403 -> "API Key không hợp lệ hoặc không có quyền (HTTP $code)."
                        429 -> "Đã vượt giới hạn lượt gọi. Hãy đợi ít phút rồi thử lại."
                        else -> "Không tải được model (HTTP $code)${if (apiMessage.isNotEmpty()) ": $apiMessage" else ""}"
                    }
                )
            }

            val modelsJson = JSONObject(body).optJSONArray("models") ?: JSONArray()
            val list = mutableListOf<GeminiModelInfo>()
            for (i in 0 until modelsJson.length()) {
                val obj = modelsJson.optJSONObject(i) ?: continue
                val rawName = obj.optString("name").trim()
                val id = NutritionPreferences.normalizeModelId(rawName)
                if (id.isEmpty() || !id.startsWith("gemini", ignoreCase = true)) continue

                // Skip non-text/non-vision utility models
                val lower = id.lowercase()
                if (lower.contains("embedding") || lower.contains("tts") || lower.contains("imagen") || lower.contains("veo") || lower.contains("aqa")) {
                    continue
                }

                val methods = obj.optJSONArray("supportedGenerationMethods")
                var supportsGenerate = false
                if (methods != null) {
                    for (m in 0 until methods.length()) {
                        if (methods.optString(m) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                }
                if (!supportsGenerate) continue

                val displayName = obj.optString("displayName").trim().ifEmpty { id }
                val description = obj.optString("description").trim()
                list.add(GeminiModelInfo(id = id, displayName = displayName, description = description))
            }

            if (list.isEmpty()) {
                return@withContext ModelListOutcome.Error(
                    "Không tìm thấy model Gemini hỗ trợ generateContent cho key này.",
                )
            }

            val sorted = list.sortedWith(
                compareByDescending<GeminiModelInfo> { it.id == NutritionPreferences.DEFAULT_MODEL }
                    .thenByDescending { it.id.contains("flash-lite", ignoreCase = true) }
                    .thenByDescending { it.id.contains("flash", ignoreCase = true) }
                    .thenByDescending { it.id }
            )
            ModelListOutcome.Success(sorted)
        } catch (e: Exception) {
            ModelListOutcome.Error(
                "Lỗi mạng khi tải danh sách model: ${e.localizedMessage ?: "không rõ"}",
            )
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun analyzeFoodImage(
        bitmap: Bitmap,
        apiKey: String,
        modelName: String = NutritionPreferences.DEFAULT_MODEL,
    ): FoodAnalysisOutcome = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext FoodAnalysisOutcome.Error(
                message = "Bạn chưa nhập Gemini API Key. Hãy nhấn nút Cài đặt (⚙️) để thêm key miễn phí từ Google AI Studio.",
                isApiKeyIssue = true,
            )
        }

        val cleanModel = NutritionPreferences.normalizeModelId(modelName)
            .ifEmpty { NutritionPreferences.DEFAULT_MODEL }
        val jpegBase64 = encodeBitmapToBase64(bitmap)
        val requestBody = buildRequestJson(jpegBase64)

        var conn: HttpURLConnection? = null
        try {
            val url = URL("$API_BASE/$cleanModel:generateContent?key=$trimmedKey")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            conn.outputStream.use { out ->
                out.write(requestBody.toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                return@withContext mapHttpError(code, body)
            }

            parseGeminiResponse(body)
        } catch (e: Exception) {
            FoodAnalysisOutcome.Error(
                message = "Không thể kết nối đến Gemini API: ${e.localizedMessage ?: "lỗi mạng"}",
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun encodeBitmapToBase64(source: Bitmap): String {
        val maxSide = maxOf(source.width, source.height)
        val scaled = if (maxSide > MAX_IMAGE_DIM) {
            val scale = MAX_IMAGE_DIM.toFloat() / maxSide.toFloat()
            val w = (source.width * scale).toInt().coerceAtLeast(1)
            val h = (source.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        if (scaled !== source) {
            scaled.recycle()
        }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun buildRequestJson(base64Jpeg: String): String {
        val inlineData = JSONObject()
            .put("mime_type", "image/jpeg")
            .put("data", base64Jpeg)

        val parts = JSONArray()
            .put(JSONObject().put("text", ANALYSIS_PROMPT.trimIndent()))
            .put(JSONObject().put("inline_data", inlineData))

        val contents = JSONArray()
            .put(JSONObject().put("parts", parts))

        val generationConfig = JSONObject()
            .put("temperature", 0.2)
            .put("responseMimeType", "application/json")

        return JSONObject()
            .put("contents", contents)
            .put("generationConfig", generationConfig)
            .toString()
    }

    private fun parseGeminiResponse(rawBody: String): FoodAnalysisOutcome {
        return try {
            val root = JSONObject(rawBody)
            val candidates = root.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                return FoodAnalysisOutcome.Error(
                    "Gemini không trả về kết quả cho ảnh này. Hãy thử chụp lại rõ hơn nhé.",
                )
            }

            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                        if (partText.isNotEmpty()) append(partText)
                    }
                }
            }.trim()

            if (text.isEmpty()) {
                return FoodAnalysisOutcome.Error("Phản hồi từ AI rỗng. Vui lòng thử lại.")
            }

            val cleaned = text
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val payload = JSONObject(cleaned)
            val mealTitle = payload.optString("mealTitle").trim().ifEmpty { "Bữa ăn đã quét" }
            val summaryNote = payload.optString("summaryNote").trim()
            val itemsArray = payload.optJSONArray("items") ?: JSONArray()

            val detectedItems = mutableListOf<DetectedFoodItem>()
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val portionLabel = obj.optString("portionLabel").trim().ifEmpty { "1 phần" }
                val portionGrams = obj.optDouble("portionGrams", 100.0).coerceAtLeast(1.0)
                val calories = obj.optInt("calories", 0).coerceAtLeast(0)
                val protein = obj.optDouble("proteinG", 0.0).coerceAtLeast(0.0)
                val carb = obj.optDouble("carbG", 0.0).coerceAtLeast(0.0)
                val fat = obj.optDouble("fatG", 0.0).coerceAtLeast(0.0)

                detectedItems.add(
                    DetectedFoodItem(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        portionLabel = portionLabel,
                        portionGrams = portionGrams,
                        calories = calories,
                        proteinG = protein,
                        carbG = carb,
                        fatG = fat,
                    )
                )
            }

            if (detectedItems.isEmpty()) {
                FoodAnalysisOutcome.Error(
                    summaryNote.ifEmpty { "Không phát hiện thấy đồ ăn trong ảnh. Hãy thử chụp gần và đủ sáng hơn." },
                )
            } else {
                FoodAnalysisOutcome.Success(
                    FoodAnalysisResult(
                        mealTitle = mealTitle,
                        items = detectedItems,
                        summaryNote = summaryNote,
                    )
                )
            }
        } catch (e: Exception) {
            FoodAnalysisOutcome.Error(
                "Không đọc được dữ liệu dinh dưỡng từ AI (${e.localizedMessage ?: "JSON không hợp lệ"}).",
            )
        }
    }

    private fun mapHttpError(code: Int, body: String): FoodAnalysisOutcome {
        val apiMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")

        return when (code) {
            404 -> FoodAnalysisOutcome.Error(
                message = "Model hiện tại không còn khả dụng hoặc không tồn tại (HTTP 404). Hãy mở Cài đặt → bấm \"Tải danh sách model\" để chọn model mới nhé.\n\nChi tiết: $apiMessage",
                isModelIssue = true,
            )

            400, 401, 403 -> FoodAnalysisOutcome.Error(
                message = if (apiMessage.contains("API key", ignoreCase = true) || code == 401 || code == 403) {
                    "API Key không hợp lệ hoặc không có quyền truy cập. Vui lòng kiểm tra lại key trong Cài đặt."
                } else {
                    "Yêu cầu không hợp lệ (HTTP $code): ${apiMessage.ifEmpty { "kiểm tra lại ảnh hoặc API Key" }}"
                },
                isApiKeyIssue = true,
            )

            429 -> FoodAnalysisOutcome.Error(
                message = "Bạn đã vượt quá giới hạn lượt gọi miễn phí của Gemini. Hãy đợi ít phút hoặc chọn model khác trong Cài đặt.",
                isModelIssue = true,
            )

            else -> FoodAnalysisOutcome.Error(
                message = "Lỗi Gemini API (HTTP $code)${if (apiMessage.isNotEmpty()) ": $apiMessage" else ""}",
            )
        }
    }
}
