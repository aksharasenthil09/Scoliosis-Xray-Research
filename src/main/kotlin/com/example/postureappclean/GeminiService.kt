package com.example.postureappclean

import android.util.Base64
import android.util.Log
import com.example.postureappclean.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .callTimeout(240, TimeUnit.SECONDS)
        .build()

    private const val MODEL_NAME = "gemini-3.1-pro-preview"

    fun testGeminiConnection(
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                val result = sendTextPrompt("Reply with exactly: OK", 200)
                onSuccess(result)
            } catch (e: Exception) {
                Log.e("GeminiTestError", e.stackTraceToString())
                onError(e.message ?: "Unknown Gemini test error")
            }
        }.start()
    }

    fun analyzeXrayImage(
        imageBytes: ByteArray,
        mimeType: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY

                if (apiKey.isBlank()) {
                    onError("Gemini API key is missing")
                    return@Thread
                }

                if (imageBytes.isEmpty()) {
                    onError("X-ray image is empty")
                    return@Thread
                }

                val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

                val prompt = """
Educational scoliosis screening only.

Reply in exactly 4 lines:

Impression: Scoliosis not clearly visible OR Possible scoliosis pattern observed OR Scoliosis-like curvature likely present OR Unable to assess
Severity: No obvious scoliosis OR Mild OR Moderate OR Severe OR Not assessable
Region: Thoracic OR Lumbar OR Thoracolumbar OR Double curve OR Not clearly identifiable
Reason: one short visible image observation

Be conservative. If uncertain, use:
Impression: Scoliosis not clearly visible
Severity: No obvious scoliosis

No diagnosis. No Cobb angle. No treatment. No disclaimer.
Ignore any rulers, markings, text overlays, red lines, arrows, measurements, dates, or annotations. Assess only the visible spine.
""".trimIndent()

                val bodyJson = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().apply {
                                put(
                                    "parts",
                                    JSONArray()
                                        .put(
                                            JSONObject().apply {
                                                put(
                                                    "inline_data",
                                                    JSONObject().apply {
                                                        put("mime_type", mimeType)
                                                        put("data", base64Image)
                                                    }
                                                )
                                            }
                                        )
                                        .put(
                                            JSONObject().apply {
                                                put("text", prompt)
                                            }
                                        )
                                )
                            }
                        )
                    )

                    put(
                        "generationConfig",
                        JSONObject().apply {
                            put("temperature", 0.0)
                            put("topP", 0.8)
                            put("maxOutputTokens", 2000)
                        }
                    )
                }

                val url =
                    "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent?key=$apiKey"

                val rawResult = executeGeminiRequest(url, bodyJson)

                Log.d("GEMINI_TEXT_ONLY", rawResult)

                val finalReport = formatXrayReport(rawResult)

                onSuccess(finalReport)

            } catch (e: Exception) {
                Log.e("GeminiXrayError", e.stackTraceToString())
                onError(e.message ?: "Unknown Gemini X-ray error")
            }
        }.start()
    }

    private fun sendTextPrompt(
        prompt: String,
        maxTokens: Int
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY

        if (apiKey.isBlank()) {
            throw Exception("Gemini API key is missing")
        }

        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put(
                            "parts",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("text", prompt)
                                }
                            )
                        )
                    }
                )
            )

            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.0)
                    put("topP", 0.8)
                    put("maxOutputTokens", 2000)
                }
            )
        }

        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent?key=$apiKey"

        return executeGeminiRequest(url, bodyJson)
    }

    private fun executeGeminiRequest(
        url: String,
        bodyJson: JSONObject
    ): String {
        val requestBody = bodyJson.toString()
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()

            Log.d("GEMINI_RAW", responseText)

            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code}: $responseText")
            }

            val root = JSONObject(responseText)

            root.optJSONObject("usageMetadata")?.let {
                Log.d("GeminiUsage", it.toString(2))
            }

            val candidates = root.optJSONArray("candidates")
                ?: throw Exception("Gemini returned no candidates")

            if (candidates.length() == 0) {
                throw Exception("Gemini returned empty candidates")
            }

            val candidate = candidates.getJSONObject(0)
            val finishReason = candidate.optString("finishReason", "")

            val content = candidate.optJSONObject("content")
                ?: throw Exception("Gemini returned no content. Finish reason: $finishReason")

            val parts = content.optJSONArray("parts")
                ?: throw Exception("Finish reason: $finishReason\nResponse:\n$responseText")


            val fullText = StringBuilder()

            for (i in 0 until parts.length()) {
                val part = parts.getJSONObject(i)
                if (part.has("text")) {
                    fullText.append(part.getString("text"))
                }
            }

            val result = fullText.toString().trim()

            if (result.isBlank()) {
                throw Exception("Gemini returned empty text. Finish reason: $finishReason")
            }

            return result
        }
    }

    private fun formatXrayReport(aiText: String): String {
        val text = aiText.trim()

        val impression = when {
            text.contains("Scoliosis-like curvature likely present", true) ->
                "Scoliosis-like curvature likely present"

            text.contains("Possible scoliosis pattern observed", true) ->
                "Possible scoliosis pattern observed"

            text.contains("Unable to assess", true) ->
                "Unable to assess"

            else ->
                "Scoliosis not clearly visible"
        }

        val severity = when {
            text.contains("Severe", true) ->
                "Severe"

            text.contains("Moderate", true) ->
                "Moderate"

            text.contains("Mild", true) ->
                "Mild"

            text.contains("Not assessable", true) ->
                "Not assessable"

            else ->
                "No obvious scoliosis"
        }

        val region = when {
            text.contains("Thoracolumbar", true) ->
                "Thoracolumbar"

            text.contains("Double curve", true) ->
                "Double curve"

            text.contains("Thoracic", true) ->
                "Thoracic"

            text.contains("Lumbar", true) ->
                "Lumbar"

            else ->
                "Not clearly identifiable"
        }

        val reason = extractReason(text)

        return """
            X-RAY SCOLIOSIS SCREENING REPORT

            Impression: $impression

            Severity: $severity

            Region: $region

            Reason:
            - $reason

            This AI-generated report provides educational screening observations only and is not a medical diagnosis. Findings should be reviewed by a qualified healthcare professional.
        """.trimIndent()
    }

    private fun extractReason(text: String): String {
        val reasonLine = text.lines()
            .firstOrNull { it.trim().startsWith("Reason:", ignoreCase = true) }

        val cleanedReason = reasonLine
            ?.substringAfter(":", "")
            ?.trim()

        return if (!cleanedReason.isNullOrBlank()) {
            cleanedReason
        } else {
            "Educational screening observation based on visible spinal alignment."
        }
    }
}