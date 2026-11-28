package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Direct Gemini REST API analyzer used ONLY when the user explicitly provides their own
 * personal Gemini API key in the in-app Analysis Engine Settings dialog.
 * The API key is sent strictly via the x-goog-api-key HTTPS header and never logged.
 */
class DirectGeminiAnalyzer {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(55, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun requestAnalysisJson(
        bitmap: Bitmap,
        prompt: String,
        apiKey: String,
        modelName: String = DEFAULT_GEMINI_MODEL
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) {
            "يرجى إدخال مفتاح Gemini API الشخصي في إعدادات موديل Gemini أولاً."
        }
        val cleanModel = sanitizeGeminiModelName(modelName)

        val imageStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, imageStream)
        val base64Image = Base64.encodeToString(imageStream.toByteArray(), Base64.NO_WRAP)

        // Attempt 1: strict responseSchema JSON mode
        val firstAttempt = executeGenerateContent(
            base64Image = base64Image,
            prompt = prompt,
            apiKey = cleanKey,
            modelName = cleanModel,
            includeResponseSchema = true
        )
        if (firstAttempt.isSuccess) {
            return@withContext stripMarkdownJsonFences(firstAttempt.bodyOrText)
        }

        // Some custom/preview Gemini models reject large nested responseSchema with HTTP 400.
        // Retry once with responseMimeType = "application/json" and explicit JSON key instructions.
        if (firstAttempt.httpCode == 400) {
            val fallbackPrompt = buildString {
                append(prompt)
                append("\n\nCRITICAL OUTPUT FORMAT:\n")
                append("Return ONLY a valid raw JSON object (no markdown fences, no commentary) containing keys: ")
                append("faceDetected, poseLabelAr, faceShapeAr, lightingDirectionAr, simplificationSummaryAr, ")
                append("yawDegrees, pitchDegrees, tiltDegrees, visibleSide ('left'|'right'|'both'), ")
                append("sphereCenter {x,y}, sphereRadiusX, sphereRadiusY, sidePlaneCenter {x,y}, sidePlaneRadiusX, sidePlaneRadiusY, ")
                append("landmarks {topOfHead, hairlineCenter, glabella, leftBrowInner, leftBrowArch, leftBrowOuter, ")
                append("rightBrowInner, rightBrowArch, rightBrowOuter, leftEyeOuter, leftEyeCenter, leftEyeInner, ")
                append("rightEyeInner, rightEyeCenter, rightEyeOuter, noseBridge, noseTip, noseBaseCenter, ")
                append("noseLeftWing, noseRightWing, mouthLeftCorner, mouthRightCorner, upperLipCenter, lowerLipCenter, ")
                append("chinTip, leftCheekbone, rightCheekbone, leftJawCorner, rightJawCorner, earTop, earBottom}, ")
                append("drawingSteps [{stepNumber, titleAr, instructionAr, keyTipAr}].")
            }
            val secondAttempt = executeGenerateContent(
                base64Image = base64Image,
                prompt = fallbackPrompt,
                apiKey = cleanKey,
                modelName = cleanModel,
                includeResponseSchema = false
            )
            if (secondAttempt.isSuccess) {
                return@withContext stripMarkdownJsonFences(secondAttempt.bodyOrText)
            }
            throw IllegalStateException(buildFriendlyErrorMessage(secondAttempt.httpCode, cleanModel, secondAttempt.errorMessage))
        }

        throw IllegalStateException(buildFriendlyErrorMessage(firstAttempt.httpCode, cleanModel, firstAttempt.errorMessage))
    }

    suspend fun testModelConnection(
        apiKey: String,
        modelName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = sanitizeGeminiModelName(modelName)
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("أدخل مفتاح Gemini API الشخصي أولاً لاختبار الاتصال بالموديل ($cleanModel).")
            )
        }

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", "Reply with only: OK"))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().put("maxOutputTokens", 16)
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", cleanKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = extractApiError(bodyText)
                    throw IllegalStateException(buildFriendlyErrorMessage(response.code, cleanModel, apiMsg))
                }
                val text = extractCandidateText(bodyText)
                if (text.isBlank()) {
                    throw IllegalStateException("الموديل ($cleanModel) استجاب ولكن بدون نص. جرّب موديلاً آخر.")
                }
                "تم الاتصال بنجاح بالموديل: $cleanModel"
            }
        }
    }

    private data class GenerateAttempt(
        val isSuccess: Boolean,
        val httpCode: Int,
        val bodyOrText: String,
        val errorMessage: String
    )

    private fun executeGenerateContent(
        base64Image: String,
        prompt: String,
        apiKey: String,
        modelName: String,
        includeResponseSchema: Boolean
    ): GenerateAttempt {
        val generationConfig = JSONObject()
            .put("responseMimeType", "application/json")
            .put("temperature", 0.2)
        if (includeResponseSchema) {
            generationConfig.put("responseSchema", buildJsonResponseSchema())
        }

        val requestPayload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", base64Image)
                                )
                            )
                            .put(JSONObject().put("text", prompt))
                    )
                )
            )
            put("generationConfig", generationConfig)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(requestPayload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return client.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                GenerateAttempt(
                    isSuccess = false,
                    httpCode = response.code,
                    bodyOrText = "",
                    errorMessage = extractApiError(bodyText)
                )
            } else {
                val text = extractCandidateText(bodyText)
                if (text.isBlank()) {
                    GenerateAttempt(
                        isSuccess = false,
                        httpCode = 500,
                        bodyOrText = "",
                        errorMessage = "لم يُرجع الموديل ($modelName) استجابة JSON صالحة."
                    )
                } else {
                    GenerateAttempt(
                        isSuccess = true,
                        httpCode = response.code,
                        bodyOrText = text,
                        errorMessage = ""
                    )
                }
            }
        }
    }

    private fun extractCandidateText(bodyText: String): String = runCatching {
        val root = JSONObject(bodyText)
        val candidates = root.optJSONArray("candidates")
        val firstCandidate = candidates?.optJSONObject(0)
        val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
        if (parts == null) return@runCatching ""
        buildString {
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                if (partText.isNotBlank()) append(partText)
            }
        }
    }.getOrDefault("")

    private fun extractApiError(bodyText: String): String = runCatching {
        JSONObject(bodyText).optJSONObject("error")?.optString("message").orEmpty()
    }.getOrDefault("")

    private fun buildFriendlyErrorMessage(httpCode: Int, modelName: String, apiErrorMessage: String): String {
        val detailSuffix = if (apiErrorMessage.isNotBlank()) "\n($apiErrorMessage)" else ""
        return when (httpCode) {
            404 -> "الموديل ($modelName) غير موجود أو غير مدعوم. افتح تبويب «موديل Gemini» واختر موديلاً متاحاً مثل gemini-2.5-flash.$detailSuffix"
            401, 403 -> "مفتاح Gemini API غير صالح أو مرفوض ($httpCode). تحقق من المفتاح في تبويب «موديل Gemini».$detailSuffix"
            400 -> "طلب غير مقبول من الموديل ($modelName) (400). تحقق من اسم الموديل والمفتاح.$detailSuffix"
            429 -> "تم تجاوز حد الطلبات لمفتاح Gemini API (429). انتظر قليلاً أو استخدم التحليل المحلي ML Kit.$detailSuffix"
            else -> "تعذر الاتصال بالموديل ($modelName) ($httpCode).$detailSuffix"
        }
    }

    private fun stripMarkdownJsonFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutOpen = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```json").removePrefix("```")
        return withoutOpen.trim().removeSuffix("```").trim()
    }

    private fun pointJsonSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject()
                .put("x", JSONObject().put("type", "NUMBER"))
                .put("y", JSONObject().put("type", "NUMBER"))
        )
        put("required", JSONArray().put("x").put("y"))
    }

    private fun buildJsonResponseSchema(): JSONObject {
        val landmarkKeys = listOf(
            "topOfHead", "hairlineCenter", "glabella",
            "leftBrowInner", "leftBrowArch", "leftBrowOuter",
            "rightBrowInner", "rightBrowArch", "rightBrowOuter",
            "leftEyeOuter", "leftEyeCenter", "leftEyeInner",
            "rightEyeInner", "rightEyeCenter", "rightEyeOuter",
            "noseBridge", "noseTip", "noseBaseCenter", "noseLeftWing", "noseRightWing",
            "mouthLeftCorner", "mouthRightCorner", "upperLipCenter", "lowerLipCenter",
            "chinTip", "leftCheekbone", "rightCheekbone", "leftJawCorner", "rightJawCorner",
            "earTop", "earBottom"
        )
        val landmarksProps = JSONObject()
        for (key in landmarkKeys) {
            landmarksProps.put(key, pointJsonSchema())
        }

        val stepItemSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject()
                    .put("stepNumber", JSONObject().put("type", "INTEGER"))
                    .put("titleAr", JSONObject().put("type", "STRING"))
                    .put("instructionAr", JSONObject().put("type", "STRING"))
                    .put("keyTipAr", JSONObject().put("type", "STRING"))
            )
            put("required", JSONArray().put("stepNumber").put("titleAr").put("instructionAr").put("keyTipAr"))
        }

        return JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject()
                    .put("faceDetected", JSONObject().put("type", "BOOLEAN"))
                    .put("poseLabelAr", JSONObject().put("type", "STRING"))
                    .put("faceShapeAr", JSONObject().put("type", "STRING"))
                    .put("lightingDirectionAr", JSONObject().put("type", "STRING"))
                    .put("simplificationSummaryAr", JSONObject().put("type", "STRING"))
                    .put("yawDegrees", JSONObject().put("type", "NUMBER"))
                    .put("pitchDegrees", JSONObject().put("type", "NUMBER"))
                    .put("tiltDegrees", JSONObject().put("type", "NUMBER"))
                    .put(
                        "visibleSide",
                        JSONObject()
                            .put("type", "STRING")
                            .put("enum", JSONArray().put("left").put("right").put("both"))
                    )
                    .put("sphereCenter", pointJsonSchema())
                    .put("sphereRadiusX", JSONObject().put("type", "NUMBER"))
                    .put("sphereRadiusY", JSONObject().put("type", "NUMBER"))
                    .put("sidePlaneCenter", pointJsonSchema())
                    .put("sidePlaneRadiusX", JSONObject().put("type", "NUMBER"))
                    .put("sidePlaneRadiusY", JSONObject().put("type", "NUMBER"))
                    .put(
                        "landmarks",
                        JSONObject()
                            .put("type", "OBJECT")
                            .put("properties", landmarksProps)
                    )
                    .put(
                        "drawingSteps",
                        JSONObject()
                            .put("type", "ARRAY")
                            .put("items", stepItemSchema)
                    )
            )
        }
    }
}
