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
        apiKey: String
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) {
            "يرجى إدخال مفتاح Gemini API الشخصي في إعدادات محرك التحليل أولاً."
        }

        val imageStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, imageStream)
        val base64Image = Base64.encodeToString(imageStream.toByteArray(), Base64.NO_WRAP)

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
            put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", buildJsonResponseSchema())
                    .put("temperature", 0.2)
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", cleanKey)
            .addHeader("Content-Type", "application/json")
            .post(requestPayload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiErrorMessage = runCatching {
                    JSONObject(bodyText).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()

                val friendlyMsg = when (response.code) {
                    400, 401, 403 -> "مفتاح Gemini API غير صالح أو مرفوض (${response.code}). تحقق من المفتاح في الإعدادات."
                    429 -> "تم تجاوز حد الطلبات لمفتاح Gemini API (429). انتظر قليلاً أو استخدم التحليل المحلي ML Kit."
                    else -> "تعذر الاتصال بخدمة Gemini (${response.code})${if (apiErrorMessage.isNotBlank()) ": $apiErrorMessage" else ""}"
                }
                throw IllegalStateException(friendlyMsg)
            }

            val root = JSONObject(bodyText)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text").orEmpty()
            if (text.isBlank()) {
                throw IllegalStateException("لم يُرجع Gemini استجابة JSON صالحة. يرجى المحاولة مرة أخرى.")
            }
            text
        }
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
