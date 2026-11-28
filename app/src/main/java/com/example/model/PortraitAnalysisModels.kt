package com.example.model

import androidx.annotation.DrawableRes

enum class DrawingMethod(
    val titleAr: String,
    val shortTitleAr: String,
    val subtitleAr: String,
    val focusAr: String
) {
    LOOMIS(
        titleAr = "طريقة لوميس",
        shortTitleAr = "لوميس",
        subtitleAr = "الكرة القحفية والمستوى الجانبي والأثلاث",
        focusAr = "بناء حجم الرأس ثلاثي الأبعاد وتحديد زاوية الالتفاف بدقة."
    ),
    REILLY(
        titleAr = "طريقة رايلي",
        shortTitleAr = "رايلي",
        subtitleAr = "الخطوط الإيقاعية وانسيابية العضلات",
        focusAr = "ربط الملامح بخطوط منحنية انسيابية تمنح البورتريه حياة وطبيعية."
    ),
    ASARO(
        titleAr = "مستويات أسارو",
        shortTitleAr = "أسارو",
        subtitleAr = "تقسيم الوجه إلى سطوح هندسية للضوء والظل",
        focusAr = "تبسيط المنحنيات المعقدة إلى مستويات مسطحة لفهم الإضاءة والتظليل."
    ),
    GRID(
        titleAr = "الشبكة والنسب",
        shortTitleAr = "الشبكة",
        subtitleAr = "خطوط الشاقول ووحدة العين والإحداثيات",
        focusAr = "التحقق الرياضي من محاذاة الملامح العمودية والأفقية بدقة عالية."
    ),
    SIMPLIFIED(
        titleAr = "التبسيط الهندسي",
        shortTitleAr = "التبسيط",
        subtitleAr = "أشكال أولية بسيطة (بيضة، شبه منحرف، لوز)",
        focusAr = "تجريد الوجه إلى أبسط أشكاله الهندسية لتسهيل الرسم للمبتدئين."
    )
}

enum class LandmarkCategory(val labelAr: String) {
    CRANIUM("الجمجمة والمحور"),
    EYES("العينان والحاجبان"),
    NOSE("الأنف"),
    MOUTH("الفم"),
    CONTOUR("الفك والأذن")
}

data class NormalizedPoint(
    val x: Float,
    val y: Float
) {
    fun clamped(): NormalizedPoint = NormalizedPoint(
        x = x.coerceIn(0.01f, 0.99f),
        y = y.coerceIn(0.01f, 0.99f)
    )

    fun toPercentLabel(): String {
        val px = (x * 100f)
        val py = (y * 100f)
        return String.format(java.util.Locale.US, "X:%.1f%%  Y:%.1f%%", px, py)
    }

    fun toCompactCoord(): String {
        return String.format(java.util.Locale.US, "(%.2f, %.2f)", x, y)
    }
}

data class LandmarkPoint(
    val id: String,
    val nameAr: String,
    val category: LandmarkCategory,
    val point: NormalizedPoint,
    val noteAr: String
)

data class LineSegment(
    val start: NormalizedPoint,
    val end: NormalizedPoint,
    val labelAr: String = ""
)

data class LoomisGeometry(
    val sphereCenter: NormalizedPoint,
    val sphereRadiusX: Float,
    val sphereRadiusY: Float,
    val sidePlaneCenter: NormalizedPoint,
    val sidePlaneRadiusX: Float,
    val sidePlaneRadiusY: Float,
    val visibleSide: String,
    val hairlineLine: LineSegment,
    val browLine: LineSegment,
    val noseBaseLine: LineSegment,
    val chinLine: LineSegment,
    val centerAxisPoints: List<NormalizedPoint>,
    val jawlinePoints: List<NormalizedPoint>,
    val earTop: NormalizedPoint,
    val earBottom: NormalizedPoint
)

data class ReillyRhythmCurve(
    val nameAr: String,
    val points: List<NormalizedPoint>,
    val isPrimary: Boolean = true
)

enum class PlaneShade {
    LIGHT, MIDTONE, SHADOW
}

data class AsaroPlaneFacet(
    val nameAr: String,
    val vertices: List<NormalizedPoint>,
    val shade: PlaneShade
)

data class ProportionMeasurement(
    val titleAr: String,
    val measuredValue: String,
    val idealReference: String,
    val explanationAr: String,
    val balanceScore: Float // 0f..1f closeness to classical proportion
)

data class FacialThirdsData(
    val upperPercent: Float,
    val middlePercent: Float,
    val lowerPercent: Float
)

data class DrawingStep(
    val stepNumber: Int,
    val titleAr: String,
    val instructionAr: String,
    val keyTipAr: String,
    val coordinateCue: String,
    val visualStage: Int // 1..7
)

enum class PaperScalePreset(
    val titleAr: String,
    val dimensionsLabelAr: String,
    val widthCm: Float,
    val heightCm: Float,
    val fixedHeadHeightCm: Float? = null
) {
    A4("ورقة A4", "21 × 29.7 سم", 21.0f, 29.7f),
    A5("ورقة A5", "14.8 × 21 سم", 14.8f, 21.0f),
    A3("ورقة A3", "29.7 × 42 سم", 29.7f, 42.0f),
    LIFE_SIZE("حجم طبيعي", "رأس 22 سم", 21.0f, 29.7f, fixedHeadHeightCm = 22.0f)
}

data class HeadBounds(
    val topY: Float,
    val bottomY: Float,
    val leftX: Float,
    val rightX: Float
) {
    val centerX: Float get() = (leftX + rightX) * 0.5f
    val centerY: Float get() = (topY + bottomY) * 0.5f
    val topLeft: NormalizedPoint get() = NormalizedPoint(leftX, topY)
    val topRight: NormalizedPoint get() = NormalizedPoint(rightX, topY)
    val bottomLeft: NormalizedPoint get() = NormalizedPoint(leftX, bottomY)
    val bottomRight: NormalizedPoint get() = NormalizedPoint(rightX, bottomY)
}

data class MeasurementRulerSegment(
    val start: NormalizedPoint,
    val end: NormalizedPoint,
    val labelAr: String,
    val isSecondary: Boolean = false
)

data class HighlightedMeasurement(
    val id: String,
    val titleAr: String,
    val valueLabelAr: String,
    val subtitleAr: String,
    val segments: List<MeasurementRulerSegment>,
    val showHeadBoundsBox: Boolean = false,
    val circleCenter: NormalizedPoint? = null,
    val circleRadiusX: Float? = null,
    val circleRadiusY: Float? = null
)

data class DrawingScaleMetrics(
    val widthCm: Float,
    val heightCm: Float,
    val scaleLabelAr: String
) {
    fun xCm(p: NormalizedPoint): Float = p.x * widthCm
    fun yCm(p: NormalizedPoint): Float = p.y * heightCm

    fun distanceCm(a: NormalizedPoint, b: NormalizedPoint): Float =
        kotlin.math.hypot((b.x - a.x) * widthCm, (b.y - a.y) * heightCm)

    fun headHeightCm(bounds: HeadBounds): Float =
        ((bounds.bottomY - bounds.topY) * heightCm).coerceAtLeast(0.1f)

    fun headWidthCm(bounds: HeadBounds): Float =
        ((bounds.rightX - bounds.leftX) * widthCm).coerceAtLeast(0.1f)

    fun fromHeadTopCm(p: NormalizedPoint, bounds: HeadBounds): Float =
        ((p.y - bounds.topY) * heightCm).coerceAtLeast(0f)

    fun toHeadChinCm(p: NormalizedPoint, bounds: HeadBounds): Float =
        ((bounds.bottomY - p.y) * heightCm).coerceAtLeast(0f)

    fun fromHeadLeftCm(p: NormalizedPoint, bounds: HeadBounds): Float =
        ((p.x - bounds.leftX) * widthCm).coerceAtLeast(0f)

    fun fromHeadRightCm(p: NormalizedPoint, bounds: HeadBounds): Float =
        ((bounds.rightX - p.x) * widthCm).coerceAtLeast(0f)

    fun toHeadVerticalLabelAr(p: NormalizedPoint, bounds: HeadBounds): String =
        String.format(
            java.util.Locale.US,
            "من أعلى الرأس: %.1f سم  •  للذقن: %.1f سم",
            fromHeadTopCm(p, bounds),
            toHeadChinCm(p, bounds)
        )

    fun toHeadSidesLabelAr(p: NormalizedPoint, bounds: HeadBounds): String =
        String.format(
            java.util.Locale.US,
            "من الجانب الأيسر: %.1f سم  •  من الأيمن: %.1f سم",
            fromHeadLeftCm(p, bounds),
            fromHeadRightCm(p, bounds)
        )

    fun toCompactHeadCmLabel(p: NormalizedPoint, bounds: HeadBounds): String =
        String.format(
            java.util.Locale.US,
            "أعلى %.1f • يسار %.1f سم",
            fromHeadTopCm(p, bounds),
            fromHeadLeftCm(p, bounds)
        )

    fun toCmCoordLabel(p: NormalizedPoint): String =
        String.format(java.util.Locale.US, "X: %.1f سم  •  Y: %.1f سم", xCm(p), yCm(p))

    fun toCompactCmLabel(p: NormalizedPoint): String =
        String.format(java.util.Locale.US, "%.1f , %.1f سم", xCm(p), yCm(p))

    fun toRelativeFromCenterAr(p: NormalizedPoint, center: NormalizedPoint): String {
        val dxCm = (p.x - center.x) * widthCm
        val dyCm = (p.y - center.y) * heightCm
        val hPart = when {
            kotlin.math.abs(dxCm) < 0.15f -> "على المحور"
            dxCm > 0f -> String.format(java.util.Locale.US, "%.1f سم يمين", dxCm)
            else -> String.format(java.util.Locale.US, "%.1f سم يسار", -dxCm)
        }
        val vPart = when {
            kotlin.math.abs(dyCm) < 0.15f -> "مستوى المركز"
            dyCm > 0f -> String.format(java.util.Locale.US, "%.1f سم أسفل", dyCm)
            else -> String.format(java.util.Locale.US, "%.1f سم أعلى", -dyCm)
        }
        return "من مركز الدائرة: $hPart • $vPart"
    }
}

data class PortraitAnalysisResult(
    val poseLabelAr: String,
    val faceShapeAr: String,
    val lightingDirectionAr: String,
    val simplificationSummaryAr: String,
    val yawDegrees: Float,
    val pitchDegrees: Float,
    val tiltDegrees: Float,
    val imageAspectRatio: Float,
    val loomis: LoomisGeometry,
    val landmarks: List<LandmarkPoint>,
    val landmarkMap: Map<String, NormalizedPoint>,
    val reillyRhythms: List<ReillyRhythmCurve>,
    val asaroPlanes: List<AsaroPlaneFacet>,
    val plumbLines: List<LineSegment>,
    val thirdsData: FacialThirdsData,
    val measurements: List<ProportionMeasurement>,
    val steps: List<DrawingStep>
) {
    fun computeHeadBounds(): HeadBounds {
        val topY = listOfNotNull(
            landmarkMap["topOfHead"]?.y,
            loomis.sphereCenter.y - loomis.sphereRadiusY
        ).minOrNull()?.coerceIn(0.01f, 0.90f) ?: 0.15f

        val bottomY = listOfNotNull(
            landmarkMap["chinTip"]?.y,
            loomis.chinLine.start.y,
            loomis.chinLine.end.y
        ).maxOrNull()?.coerceIn((topY + 0.08f).coerceAtMost(0.98f), 0.99f) ?: 0.85f

        val leftX = listOfNotNull(
            landmarkMap["leftCheekbone"]?.x,
            landmarkMap["leftJawCorner"]?.x,
            landmarkMap["leftEyeOuter"]?.x,
            loomis.sphereCenter.x - loomis.sphereRadiusX
        ).minOrNull()?.coerceIn(0.01f, 0.90f) ?: 0.25f

        val rightX = listOfNotNull(
            landmarkMap["rightCheekbone"]?.x,
            landmarkMap["rightJawCorner"]?.x,
            landmarkMap["rightEyeOuter"]?.x,
            loomis.sphereCenter.x + loomis.sphereRadiusX
        ).maxOrNull()?.coerceIn((leftX + 0.08f).coerceAtMost(0.98f), 0.99f) ?: 0.75f

        return HeadBounds(topY = topY, bottomY = bottomY, leftX = leftX, rightX = rightX)
    }

    fun computeDrawingScale(
        preset: PaperScalePreset = PaperScalePreset.A4,
        customHeadHeightCm: Float? = null
    ): DrawingScaleMetrics {
        val ar = imageAspectRatio.coerceIn(0.35f, 2.8f)
        val bounds = computeHeadBounds()
        val targetHeadH = customHeadHeightCm ?: preset.fixedHeadHeightCm
        if (targetHeadH != null) {
            val headNormY = (bounds.bottomY - bounds.topY).coerceAtLeast(0.12f)
            val heightCm = (targetHeadH / headNormY).coerceIn(10f, 120f)
            val widthCm = heightCm * ar
            val label = if (customHeadHeightCm != null) {
                String.format(java.util.Locale.US, "ارتفاع الرأس المخصص: %.1f سم", targetHeadH)
            } else {
                "${preset.titleAr} (${preset.dimensionsLabelAr})"
            }
            return DrawingScaleMetrics(widthCm = widthCm, heightCm = heightCm, scaleLabelAr = label)
        }
        val usableW = (preset.widthCm - 2f).coerceAtLeast(8f)
        val usableH = (preset.heightCm - 2f).coerceAtLeast(8f)
        val fitH = kotlin.math.min(usableH, usableW / ar)
        val fitW = fitH * ar
        return DrawingScaleMetrics(
            widthCm = fitW,
            heightCm = fitH,
            scaleLabelAr = "${preset.titleAr} (منطقة الرسم ${String.format(java.util.Locale.US, "%.1f × %.1f سم", fitW, fitH)})"
        )
    }

    fun liveStepCueCm(stage: Int, scale: DrawingScaleMetrics): String {
        val bounds = computeHeadBounds()
        val headH = scale.headHeightCm(bounds)
        val headW = scale.headWidthCm(bounds)
        val sphereDiameterCm = (loomis.sphereRadiusX * scale.widthCm) + (loomis.sphereRadiusY * scale.heightCm)
        val hairline = landmarkMap["hairlineCenter"] ?: NormalizedPoint(bounds.centerX, bounds.topY + 0.1f)
        val glabella = landmarkMap["glabella"] ?: NormalizedPoint(bounds.centerX, bounds.centerY)
        val noseBase = landmarkMap["noseBaseCenter"] ?: NormalizedPoint(bounds.centerX, bounds.centerY + 0.15f)
        val chinTip = landmarkMap["chinTip"] ?: NormalizedPoint(bounds.centerX, bounds.bottomY)
        val upperThird = scale.distanceCm(hairline, glabella)
        val middleThird = scale.distanceCm(glabella, noseBase)
        val lowerThird = scale.distanceCm(noseBase, chinTip)
        val leftJaw = landmarkMap["leftJawCorner"]
        val rightJaw = landmarkMap["rightJawCorner"]
        val jawWidth = if (leftJaw != null && rightJaw != null) scale.distanceCm(leftJaw, rightJaw) else headW * 0.72f
        val leftEyeOuter = landmarkMap["leftEyeOuter"]
        val leftEyeInner = landmarkMap["leftEyeInner"]
        val rightEyeInner = landmarkMap["rightEyeInner"]
        val rightEyeOuter = landmarkMap["rightEyeOuter"]
        val avgEye = if (leftEyeOuter != null && leftEyeInner != null && rightEyeInner != null && rightEyeOuter != null) {
            (scale.distanceCm(leftEyeOuter, leftEyeInner) + scale.distanceCm(rightEyeInner, rightEyeOuter)) * 0.5f
        } else {
            headW * 0.18f
        }
        val eyeGap = if (leftEyeInner != null && rightEyeInner != null) scale.distanceCm(leftEyeInner, rightEyeInner) else avgEye
        val noseLeft = landmarkMap["noseLeftWing"]
        val noseRight = landmarkMap["noseRightWing"]
        val noseW = if (noseLeft != null && noseRight != null) scale.distanceCm(noseLeft, noseRight) else eyeGap
        val mouthLeft = landmarkMap["mouthLeftCorner"]
        val mouthRight = landmarkMap["mouthRightCorner"]
        val mouthW = if (mouthLeft != null && mouthRight != null) scale.distanceCm(mouthLeft, mouthRight) else avgEye * 1.6f

        return when (stage) {
            1 -> String.format(java.util.Locale.US, "حدود الرأس: %.1f × %.1f سم • قطر الدائرة: %.1f سم", headW, headH, sphereDiameterCm)
            2 -> String.format(java.util.Locale.US, "عرض الرأس: %.1f سم • ميل العينين: %+.1f°", headW, tiltDegrees)
            3 -> String.format(java.util.Locale.US, "الجبهة %.1f سم • الأنف %.1f سم • الذقن %.1f سم", upperThird, middleThird, lowerThird)
            4 -> String.format(java.util.Locale.US, "أعلى الرأس للذقن: %.1f سم • عرض الفك: %.1f سم", headH, jawWidth)
            5 -> String.format(java.util.Locale.US, "عرض العين: %.1f سم • بين العينين: %.1f سم", avgEye, eyeGap)
            6 -> String.format(java.util.Locale.US, "عرض الأنف: %.1f سم • عرض الفم: %.1f سم", noseW, mouthW)
            else -> String.format(java.util.Locale.US, "إطار الرأس الكامل: %.1f × %.1f سم", headW, headH)
        }
    }
}

data class StudioSamplePortrait(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val poseTagAr: String,
    @DrawableRes val drawableRes: Int
)

data class SketchStroke(
    val points: List<NormalizedPoint>,
    val isSanguine: Boolean
)
