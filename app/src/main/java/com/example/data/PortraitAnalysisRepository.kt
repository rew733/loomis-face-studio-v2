package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.model.DrawingStep
import com.example.model.NormalizedPoint
import com.example.model.PortraitAnalysisResult
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.util.Locale

private const val REPO_TAG = "PortraitAnalysisRepo"

data class AnalysisOutcome(
    val result: PortraitAnalysisResult,
    val engineBadgeAr: String,
    val fallbackNoticeAr: String? = null
)

class PortraitAnalysisRepository(
    private val onDeviceAnalyzer: OnDevicePortraitAnalyzer = OnDevicePortraitAnalyzer(),
    private val directGeminiAnalyzer: DirectGeminiAnalyzer = DirectGeminiAnalyzer()
) {

    fun isFirebaseReady(context: Context): Boolean = runCatching {
        FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    }.getOrDefault(false)

    private fun pointSchema(description: String): Schema = Schema.obj(
        properties = mapOf(
            "x" to Schema.double(description = "Normalized X coordinate from 0.0 (left edge) to 1.0 (right edge)"),
            "y" to Schema.double(description = "Normalized Y coordinate from 0.0 (top edge) to 1.0 (bottom edge)")
        ),
        description = description
    )

    private val analysisSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "faceDetected" to Schema.boolean(description = "True if a clear human face/head is visible in the image"),
                "poseLabelAr" to Schema.string(description = "Short Arabic head pose description, e.g. 'زاوية ثلاثة أرباع نحو اليسار' or 'وضعية أمامية مباشرة'"),
                "faceShapeAr" to Schema.string(description = "Short Arabic face shape classification, e.g. 'بيضاوي' or 'مربع منحوت'"),
                "lightingDirectionAr" to Schema.string(description = "Short Arabic lighting direction, e.g. 'إضاءة جانبية من اليسار العلوي'"),
                "simplificationSummaryAr" to Schema.string(description = "2 concise Arabic sentences explaining how an artist simplifies this specific head and face into basic 3D forms"),
                "yawDegrees" to Schema.double(description = "Head horizontal turn in degrees (-60 left to +60 right, 0 front)"),
                "pitchDegrees" to Schema.double(description = "Head vertical tilt up/down in degrees (-30 down to +30 up)"),
                "tiltDegrees" to Schema.double(description = "Head sideways roll tilt in degrees (-30 to +30)"),
                "visibleSide" to Schema.enumeration(
                    values = listOf("left", "right", "both"),
                    description = "Which side of the head (viewer's perspective) shows the Loomis flattened side plane"
                ),
                "sphereCenter" to pointSchema("Center of the Andrew Loomis cranial sphere (roughly between the temples/upper cheekbones)"),
                "sphereRadiusX" to Schema.double(description = "Horizontal radius of the Loomis cranial sphere (fraction of image width, 0.08..0.42)"),
                "sphereRadiusY" to Schema.double(description = "Vertical radius of the Loomis cranial sphere (fraction of image height, 0.08..0.42)"),
                "sidePlaneCenter" to pointSchema("Center of the Loomis cut side-plane oval near the temple/ear"),
                "sidePlaneRadiusX" to Schema.double(description = "Horizontal radius of the side-plane oval"),
                "sidePlaneRadiusY" to Schema.double(description = "Vertical radius of the side-plane oval"),
                "landmarks" to Schema.obj(
                    properties = mapOf(
                        "topOfHead" to pointSchema("Top edge of the cranium (skull top)"),
                        "hairlineCenter" to pointSchema("Center of the forehead hairline"),
                        "glabella" to pointSchema("Center point directly between the eyebrows"),
                        "leftBrowInner" to pointSchema("Inner corner of viewer's left eyebrow"),
                        "leftBrowArch" to pointSchema("Highest arch of viewer's left eyebrow"),
                        "leftBrowOuter" to pointSchema("Outer tail of viewer's left eyebrow"),
                        "rightBrowInner" to pointSchema("Inner corner of viewer's right eyebrow"),
                        "rightBrowArch" to pointSchema("Highest arch of viewer's right eyebrow"),
                        "rightBrowOuter" to pointSchema("Outer tail of viewer's right eyebrow"),
                        "leftEyeOuter" to pointSchema("Outer corner of viewer's left eye"),
                        "leftEyeCenter" to pointSchema("Pupil center of viewer's left eye"),
                        "leftEyeInner" to pointSchema("Inner corner of viewer's left eye"),
                        "rightEyeInner" to pointSchema("Inner corner of viewer's right eye"),
                        "rightEyeCenter" to pointSchema("Pupil center of viewer's right eye"),
                        "rightEyeOuter" to pointSchema("Outer corner of viewer's right eye"),
                        "noseBridge" to pointSchema("Nose bridge between the eyes"),
                        "noseTip" to pointSchema("Tip of the nose"),
                        "noseBaseCenter" to pointSchema("Subnasale base where nose meets philtrum"),
                        "noseLeftWing" to pointSchema("Outer edge of viewer's left nostril wing"),
                        "noseRightWing" to pointSchema("Outer edge of viewer's right nostril wing"),
                        "mouthLeftCorner" to pointSchema("Viewer's left corner of the mouth"),
                        "mouthRightCorner" to pointSchema("Viewer's right corner of the mouth"),
                        "upperLipCenter" to pointSchema("Center dip (Cupid's bow) of the upper lip"),
                        "lowerLipCenter" to pointSchema("Bottom center border of the lower lip"),
                        "chinTip" to pointSchema("Lowest center point of the chin"),
                        "leftCheekbone" to pointSchema("Outer contour of viewer's left cheekbone"),
                        "rightCheekbone" to pointSchema("Outer contour of viewer's right cheekbone"),
                        "leftJawCorner" to pointSchema("Viewer's left mandible jaw corner"),
                        "rightJawCorner" to pointSchema("Viewer's right mandible jaw corner"),
                        "earTop" to pointSchema("Top attachment point of the most visible ear"),
                        "earBottom" to pointSchema("Bottom earlobe of the most visible ear")
                    ),
                    description = "Exact normalized (0.0..1.0) coordinates of all facial landmarks in viewer coordinates"
                ),
                "drawingSteps" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "stepNumber" to Schema.integer(description = "Step index 1 to 7"),
                            "titleAr" to Schema.string(description = "Short Arabic title of this drawing step"),
                            "instructionAr" to Schema.string(description = "Clear actionable Arabic instruction specific to this exact portrait"),
                            "keyTipAr" to Schema.string(description = "Practical artist tip to avoid common mistakes on this portrait")
                        )
                    ),
                    description = "Exactly 7 progressive Arabic drawing steps from Loomis sphere -> side plane -> thirds -> jawline -> eyes -> nose/mouth -> shading"
                )
            )
        )
    }

    private fun createFirebaseModel(modelName: String) = Firebase.ai.generativeModel(
        modelName = sanitizeGeminiModelName(modelName),
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = analysisSchema
            temperature = 0.2f
        }
    )

    suspend fun testPersonalGeminiModel(
        apiKey: String,
        modelName: String
    ): Result<String> = directGeminiAnalyzer.testModelConnection(
        apiKey = apiKey,
        modelName = modelName
    )

    private fun buildAnalysisPrompt(aspectRatio: Float): String = """
        You are an elite classical portrait drawing master specializing in the Andrew Loomis method, Frank Reilly abstraction, and Asaro planes.
        Carefully measure this portrait photograph with extreme geometric precision.
        
        COORDINATE SYSTEM RULES (CRITICAL):
        - All coordinates MUST be normalized floats between 0.0 and 1.0 relative to the full image dimensions:
          - x = 0.0 is the far LEFT edge of the image; x = 1.0 is the far RIGHT edge of the image.
          - y = 0.0 is the TOP edge of the image; y = 1.0 is the BOTTOM edge of the image.
        - "left" and "right" in landmark keys ALWAYS refer to the VIEWER'S left and VIEWER'S right side of the image (so leftEyeCenter.x < rightEyeCenter.x).
        - Measure the actual pixel positions of every facial feature in THIS exact photo—do not guess generic centered coordinates!
        - For the Andrew Loomis cranial sphere:
          - sphereCenter should sit inside the upper skull (roughly at eye/brow height horizontally centered on the full cranium, NOT just the visible face mask).
          - sphereRadiusX and sphereRadiusY should fit the cranium top-to-nose-base sphere tightly (remember: because the image aspect ratio is ${"%.2f".format(Locale.US, aspectRatio)}, a circular sphere in pixels has sphereRadiusX / sphereRadiusY ≈ ${"%.2f".format(Locale.US, 1f / aspectRatio)}).
          - sidePlaneCenter is the center of the cut oval on the visible side of the skull near the ear/temple (approximately 2/3 the radius of the main sphere).
        - Write all text fields (poseLabelAr, faceShapeAr, lightingDirectionAr, simplificationSummaryAr, and the 7 drawingSteps) in clear, refined, pedagogical Arabic tailored specifically to THIS portrait's head turn, proportions, and shadows.
        - Provide exactly 7 progressive drawingSteps matching stages 1..7:
          1: الكرة القحفية (Loomis sphere)
          2: المستوى الجانبي ومحور الاتجاه (Side plane & center axis)
          3: تقسيم الأثلاث الأفقية (Hairline, brow, nose, chin bands)
          4: بناء الفك والأذن (Jawline drop & ear placement)
          5: تموضع العينين والحاجبين (Eye sockets & brows with eye-width unit)
          6: تبسيط الأنف والفم (Nose prism & mouth alignment)
          7: مستويات الضوء والظل والتفاصيل (Asaro planes & shading)
    """.trimIndent()

    suspend fun analyzePortrait(
        context: Context,
        bitmap: Bitmap,
        config: AnalysisEngineConfig
    ): AnalysisOutcome {
        val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
        val appContext = context.applicationContext

        val modelName = config.effectiveGeminiModel
        return when (config.mode) {
            AnalysisEngineMode.ON_DEVICE_MLKIT -> {
                val result = onDeviceAnalyzer.analyze(bitmap)
                AnalysisOutcome(
                    result = result,
                    engineBadgeAr = "محرك محلي ML Kit"
                )
            }

            AnalysisEngineMode.FIREBASE_AI -> {
                val result = analyzeViaFirebaseAi(bitmap, aspectRatio, modelName)
                AnalysisOutcome(
                    result = result,
                    engineBadgeAr = "Firebase ($modelName)"
                )
            }

            AnalysisEngineMode.PERSONAL_GEMINI_API -> {
                val result = analyzeViaPersonalGeminiKey(bitmap, aspectRatio, config.personalApiKey, modelName)
                AnalysisOutcome(
                    result = result,
                    engineBadgeAr = "Gemini ($modelName)"
                )
            }

            AnalysisEngineMode.AUTO -> {
                // 1. If user saved a personal Gemini API key, try direct Gemini first
                if (config.personalApiKey.isNotBlank()) {
                    try {
                        val result = analyzeViaPersonalGeminiKey(bitmap, aspectRatio, config.personalApiKey, modelName)
                        return AnalysisOutcome(
                            result = result,
                            engineBadgeAr = "Gemini ($modelName)"
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(REPO_TAG, "Personal Gemini API failed in AUTO mode; falling back to on-device ML Kit", e)
                        val localResult = onDeviceAnalyzer.analyze(bitmap)
                        return AnalysisOutcome(
                            result = localResult,
                            engineBadgeAr = "محرك محلي ML Kit",
                            fallbackNoticeAr = "تعذر الاتصال بالموديل ($modelName)، فتم التحليل تلقائياً عبر ML Kit المحلي."
                        )
                    }
                }

                // 2. If FirebaseApp is initialized, try Firebase AI Logic first
                if (isFirebaseReady(appContext)) {
                    try {
                        val result = analyzeViaFirebaseAi(bitmap, aspectRatio, modelName)
                        return AnalysisOutcome(
                            result = result,
                            engineBadgeAr = "Firebase ($modelName)"
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(REPO_TAG, "Firebase AI Logic failed in AUTO mode; falling back to on-device ML Kit", e)
                        val localResult = onDeviceAnalyzer.analyze(bitmap)
                        return AnalysisOutcome(
                            result = localResult,
                            engineBadgeAr = "محرك محلي ML Kit",
                            fallbackNoticeAr = "تعذر الاتصال السحابي بـ Firebase ($modelName)، فتم التحليل فورياً عبر محرك ML Kit المحلي."
                        )
                    }
                }

                // 3. Otherwise run on-device ML Kit immediately with zero Firebase failure
                val localResult = onDeviceAnalyzer.analyze(bitmap)
                AnalysisOutcome(
                    result = localResult,
                    engineBadgeAr = "محرك محلي ML Kit"
                )
            }
        }
    }

    private suspend fun analyzeViaFirebaseAi(
        bitmap: Bitmap,
        aspectRatio: Float,
        modelName: String
    ): PortraitAnalysisResult {
        val prompt = buildAnalysisPrompt(aspectRatio)
        val response = createFirebaseModel(modelName).generateContent(
            content {
                image(bitmap)
                text(prompt)
            }
        )
        val jsonText = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("لم يُرجع نموذج التحليل ($modelName) استجابة صالحة. يرجى المحاولة مجدداً.")
        return parseResponse(jsonText, aspectRatio)
    }

    private suspend fun analyzeViaPersonalGeminiKey(
        bitmap: Bitmap,
        aspectRatio: Float,
        apiKey: String,
        modelName: String
    ): PortraitAnalysisResult {
        val prompt = buildAnalysisPrompt(aspectRatio)
        val jsonText = directGeminiAnalyzer.requestAnalysisJson(
            bitmap = bitmap,
            prompt = prompt,
            apiKey = apiKey,
            modelName = modelName
        )
        return parseResponse(jsonText, aspectRatio)
    }

    private fun parseResponse(jsonText: String, imageAspectRatio: Float): PortraitAnalysisResult {
        val trimmed = jsonText.trim()
        val cleanJson = if (trimmed.startsWith("```")) {
            val firstNewline = trimmed.indexOf('\n')
            val withoutOpen = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```json").removePrefix("```")
            withoutOpen.trim().removeSuffix("```").trim()
        } else {
            trimmed
        }
        val root = JSONObject(cleanJson)
        val faceDetected = root.optBoolean("faceDetected", true)
        if (!faceDetected) {
            throw IllegalArgumentException("لم يتم التعرف على وجه واضح في هذه الصورة. يرجى اختيار صورة بورتريه بملامح واضحة.")
        }

        fun JSONObject.optPoint(key: String, fallback: NormalizedPoint): NormalizedPoint {
            val obj = optJSONObject(key) ?: return fallback
            val x = obj.optDouble("x", fallback.x.toDouble()).toFloat()
            val y = obj.optDouble("y", fallback.y.toDouble()).toFloat()
            return NormalizedPoint(x, y).clamped()
        }

        val sphereCenter = root.optPoint("sphereCenter", NormalizedPoint(0.5f, 0.42f))
        val sphereRadiusX = root.optDouble("sphereRadiusX", 0.24).toFloat().coerceIn(0.08f, 0.42f)
        val sphereRadiusY = root.optDouble("sphereRadiusY", 0.20).toFloat().coerceIn(0.08f, 0.42f)

        val sidePlaneCenter = root.optPoint(
            "sidePlaneCenter",
            NormalizedPoint((sphereCenter.x + sphereRadiusX * 0.45f).coerceIn(0.1f, 0.9f), sphereCenter.y + 0.02f)
        )
        val sidePlaneRadiusX = root.optDouble("sidePlaneRadiusX", (sphereRadiusX * 0.55f).toDouble()).toFloat()
        val sidePlaneRadiusY = root.optDouble("sidePlaneRadiusY", (sphereRadiusY * 0.65f).toDouble()).toFloat()

        val landmarksObj = root.optJSONObject("landmarks") ?: JSONObject()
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

        val landmarkMap = mutableMapOf<String, NormalizedPoint>()
        for (key in landmarkKeys) {
            val pObj = landmarksObj.optJSONObject(key)
            if (pObj != null && pObj.has("x") && pObj.has("y")) {
                landmarkMap[key] = NormalizedPoint(
                    x = pObj.optDouble("x", 0.5).toFloat(),
                    y = pObj.optDouble("y", 0.5).toFloat()
                ).clamped()
            }
        }

        val stepsArray = root.optJSONArray("drawingSteps")
        val rawSteps = mutableListOf<DrawingStep>()
        if (stepsArray != null) {
            for (i in 0 until stepsArray.length()) {
                val item = stepsArray.optJSONObject(i) ?: continue
                rawSteps.add(
                    DrawingStep(
                        stepNumber = item.optInt("stepNumber", i + 1),
                        titleAr = item.optString("titleAr", "الخطوة ${i + 1}"),
                        instructionAr = item.optString("instructionAr", ""),
                        keyTipAr = item.optString("keyTipAr", ""),
                        coordinateCue = "",
                        visualStage = (i + 1).coerceIn(1, 7)
                    )
                )
            }
        }

        return PortraitGeometryBuilder.buildResult(
            poseLabelAr = root.optString("poseLabelAr", "بورتريه كلاسيكي"),
            faceShapeAr = root.optString("faceShapeAr", "بيضاوي متوازن"),
            lightingDirectionAr = root.optString("lightingDirectionAr", "إضاءة استوديو متوازنة"),
            simplificationSummaryAr = root.optString(
                "simplificationSummaryAr",
                "ابدأ ببناء الكرة القحفية وتحديد اتجاه المحور المركزي، ثم قسّم الوجه إلى ثلاثة أثلاث متناسبة قبل تفصيل الملامح."
            ),
            yawDegrees = root.optDouble("yawDegrees", 0.0).toFloat(),
            pitchDegrees = root.optDouble("pitchDegrees", 0.0).toFloat(),
            aiTiltDegrees = root.optDouble("tiltDegrees", 0.0).toFloat(),
            visibleSide = root.optString("visibleSide", "right"),
            sphereCenter = sphereCenter,
            sphereRadiusX = sphereRadiusX,
            sphereRadiusY = sphereRadiusY,
            sidePlaneCenter = sidePlaneCenter,
            sidePlaneRadiusX = sidePlaneRadiusX,
            sidePlaneRadiusY = sidePlaneRadiusY,
            pts = landmarkMap,
            rawSteps = rawSteps,
            imageAspectRatio = imageAspectRatio
        )
    }
}
