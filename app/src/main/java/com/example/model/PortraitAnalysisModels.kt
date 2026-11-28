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
)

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
