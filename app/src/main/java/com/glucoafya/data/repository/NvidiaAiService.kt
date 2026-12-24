package com.glucoafya.data.repository

import com.glucoafya.data.model.AiPredictionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object NvidiaAiService {
    const val DEFAULT_KEY = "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"
    const val DEFAULT_MODEL = "nvidia/nemotron-3.5-lightning-30b-a3b"
    const val BASE_URL = "https://integrate.api.nvidia.com/v1/chat/completions"

    var currentApiKey: String = DEFAULT_KEY

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun predictGlycemicImpact(
        mealDescription: String,
        currentGlucose: Int,
        apiKey: String = currentApiKey
    ): Result<AiPredictionResult> = withContext(Dispatchers.IO) {
        try {
            val prompt = buildPrompt(mealDescription, currentGlucose)
            val requestBody = buildJsonObject {
                put("model", DEFAULT_MODEL)
                putJsonArray("messages") {
                    addJsonObject {
                        put("role", "system")
                        put("content", "You are a clinical nutritionist AI specializing in diabetes management. Respond in JSON only.")
                    }
                    addJsonObject {
                        put("role", "user")
                        put("content", prompt)
                    }
                }
                put("temperature", 0.3)
                put("max_tokens", 400)
            }.toString()

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(requestBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("API error: ${response.code}"))
            }
            val body = response.body?.string()
                ?: return@withContext Result.failure(Exception("Empty response"))
            val parsed = json.parseToJsonElement(body).jsonObject
            val content = parsed["choices"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                ?: return@withContext Result.failure(Exception("No content in response"))

            parseAiResponse(content, mealDescription)
        } catch (e: Exception) {
            // offline heuristic fallback
            Result.success(heuristicFallback(mealDescription, currentGlucose))
        }
    }

    private fun buildPrompt(meal: String, glucose: Int): String = """
        Patient's current blood glucose: $glucose mg/dL.
        Meal described: "$meal"
        
        Respond ONLY with valid JSON in this exact format:
        {
          "predictedSpike": <integer mg/dL increase>,
          "glycemicImpact": "<Low|Medium|High>",
          "recommendation": "<one sentence clinical recommendation>",
          "confidence": <0.0-1.0>
        }
    """.trimIndent()

    private fun parseAiResponse(content: String, meal: String): Result<AiPredictionResult> {
        return try {
            // extract JSON from response
            val jsonStr = content.substringAfter("{").substringBeforeLast("}").let { "{$it}" }
            val obj = json.parseToJsonElement(jsonStr).jsonObject
            Result.success(
                AiPredictionResult(
                    mealDescription = meal,
                    predictedSpike = obj["predictedSpike"]?.jsonPrimitive?.int ?: 30,
                    glycemicImpact = obj["glycemicImpact"]?.jsonPrimitive?.content ?: "Medium",
                    recommendation = obj["recommendation"]?.jsonPrimitive?.content ?: "Monitor blood glucose.",
                    confidence = obj["confidence"]?.jsonPrimitive?.float ?: 0.7f
                )
            )
        } catch (e: Exception) {
            Result.success(heuristicFallback(meal, 100))
        }
    }

    private fun heuristicFallback(meal: String, glucose: Int): AiPredictionResult {
        val lower = meal.lowercase()
        val highGI = listOf("rice", "bread", "sugar", "soda", "juice", "cake", "potato", "white")
        val lowGI = listOf("salad", "vegetable", "protein", "chicken", "fish", "egg", "nuts")
        val spike = when {
            highGI.any { lower.contains(it) } -> 45
            lowGI.any { lower.contains(it) } -> 15
            else -> 28
        }
        val impact = when {
            spike > 35 -> "High"
            spike > 20 -> "Medium"
            else -> "Low"
        }
        return AiPredictionResult(
            mealDescription = meal,
            predictedSpike = spike,
            glycemicImpact = impact,
            recommendation = "Based on meal composition, $impact glycemic impact is expected. ${if (spike > 35) "Consider portion control." else "Good choice for glucose management."}",
            confidence = 0.6f
        )
    }
}
