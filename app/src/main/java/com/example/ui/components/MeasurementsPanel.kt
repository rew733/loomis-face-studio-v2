package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DrawingScaleMetrics
import com.example.model.HeadBounds
import com.example.model.HighlightedMeasurement
import com.example.model.LandmarkCategory
import com.example.model.LandmarkPoint
import com.example.model.MeasurementRulerSegment
import com.example.model.NormalizedPoint
import com.example.model.PaperScalePreset
import com.example.model.PortraitAnalysisResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAtelierOverlayColors
import java.util.Locale
import kotlin.math.abs

private data class RulerDimensionItem(
    val id: String,
    val titleAr: String,
    val valueCm: Float,
    val noteAr: String,
    val highlight: HighlightedMeasurement
)

private data class InteractiveBalanceMetric(
    val id: String,
    val titleAr: String,
    val measuredValueCm: String,
    val idealReferenceCm: String,
    val explanationAr: String,
    val balanceScore: Float,
    val highlight: HighlightedMeasurement
)

@Composable
fun MeasurementsPanel(
    analysis: PortraitAnalysisResult,
    selectedLandmarkId: String?,
    paperScalePreset: PaperScalePreset,
    customHeadHeightCm: Float?,
    onSelectPaperScalePreset: (PaperScalePreset) -> Unit,
    onCustomHeadHeightChange: (Float) -> Unit,
    onInspectLandmarkOnCanvas: (String) -> Unit,
    onInspectMeasurementOnCanvas: (HighlightedMeasurement) -> Unit,
    modifier: Modifier = Modifier
) {
    val overlayColors = LocalAtelierOverlayColors.current
    var selectedCategory by remember { mutableStateOf<LandmarkCategory?>(null) }
    var selectedDistanceCategory by remember { mutableStateOf<FeatureDistanceCategory?>(null) }

    val headBounds = remember(analysis) { analysis.computeHeadBounds() }
    val drawingScale = remember(analysis, paperScalePreset, customHeadHeightCm) {
        analysis.computeDrawingScale(
            preset = paperScalePreset,
            customHeadHeightCm = customHeadHeightCm
        )
    }
    val featureDistances = remember(analysis, drawingScale) {
        buildFeatureDistanceItems(analysis, drawingScale)
    }
    val filteredFeatureDistances = remember(featureDistances, selectedDistanceCategory) {
        if (selectedDistanceCategory == null) featureDistances
        else featureDistances.filter { it.category == selectedDistanceCategory }
    }

    val pts = analysis.landmarkMap
    val topOfHead = pts["topOfHead"] ?: NormalizedPoint(headBounds.centerX, headBounds.topY)
    val hairline = pts["hairlineCenter"] ?: NormalizedPoint(headBounds.centerX, headBounds.topY + 0.1f)
    val glabella = pts["glabella"] ?: NormalizedPoint(headBounds.centerX, headBounds.centerY)
    val noseBase = pts["noseBaseCenter"] ?: NormalizedPoint(headBounds.centerX, headBounds.centerY + 0.16f)
    val chinTip = pts["chinTip"] ?: NormalizedPoint(headBounds.centerX, headBounds.bottomY)
    val leftEyeOuter = pts["leftEyeOuter"] ?: NormalizedPoint(headBounds.leftX + 0.08f, glabella.y + 0.05f)
    val leftEyeCenter = pts["leftEyeCenter"] ?: NormalizedPoint(headBounds.leftX + 0.14f, glabella.y + 0.05f)
    val leftEyeInner = pts["leftEyeInner"] ?: NormalizedPoint(headBounds.centerX - 0.06f, glabella.y + 0.05f)
    val rightEyeInner = pts["rightEyeInner"] ?: NormalizedPoint(headBounds.centerX + 0.06f, glabella.y + 0.05f)
    val rightEyeCenter = pts["rightEyeCenter"] ?: NormalizedPoint(headBounds.rightX - 0.14f, glabella.y + 0.05f)
    val rightEyeOuter = pts["rightEyeOuter"] ?: NormalizedPoint(headBounds.rightX - 0.08f, glabella.y + 0.05f)
    val noseLeftWing = pts["noseLeftWing"] ?: NormalizedPoint(headBounds.centerX - 0.06f, noseBase.y)
    val noseRightWing = pts["noseRightWing"] ?: NormalizedPoint(headBounds.centerX + 0.06f, noseBase.y)
    val mouthLeft = pts["mouthLeftCorner"] ?: NormalizedPoint(headBounds.centerX - 0.10f, noseBase.y + 0.10f)
    val mouthRight = pts["mouthRightCorner"] ?: NormalizedPoint(headBounds.centerX + 0.10f, noseBase.y + 0.10f)
    val leftCheek = pts["leftCheekbone"] ?: NormalizedPoint(headBounds.leftX, glabella.y + 0.12f)
    val rightCheek = pts["rightCheekbone"] ?: NormalizedPoint(headBounds.rightX, glabella.y + 0.12f)
    val leftJaw = pts["leftJawCorner"] ?: NormalizedPoint(headBounds.leftX + 0.04f, mouthLeft.y + 0.04f)
    val rightJaw = pts["rightJawCorner"] ?: NormalizedPoint(headBounds.rightX - 0.04f, mouthRight.y + 0.04f)

    val totalHeadHeightCm = remember(drawingScale, headBounds) {
        drawingScale.headHeightCm(headBounds)
    }
    val totalHeadWidthCm = remember(drawingScale, headBounds) {
        drawingScale.headWidthCm(headBounds)
    }
    val upperThirdCm = remember(drawingScale, hairline, glabella) {
        drawingScale.distanceCm(hairline, glabella)
    }
    val middleThirdCm = remember(drawingScale, glabella, noseBase) {
        drawingScale.distanceCm(glabella, noseBase)
    }
    val lowerThirdCm = remember(drawingScale, noseBase, chinTip) {
        drawingScale.distanceCm(noseBase, chinTip)
    }
    val sphereDiameterCm = remember(drawingScale, analysis.loomis) {
        ((analysis.loomis.sphereRadiusX * drawingScale.widthCm) +
            (analysis.loomis.sphereRadiusY * drawingScale.heightCm))
    }

    val headBoundsHighlight = remember(drawingScale, headBounds, totalHeadHeightCm, totalHeadWidthCm) {
        val hStr = String.format(Locale.US, "%.1f سم", totalHeadHeightCm)
        val wStr = String.format(Locale.US, "%.1f سم", totalHeadWidthCm)
        HighlightedMeasurement(
            id = "head_bounds_box",
            titleAr = "حدود الرأس الكاملة (الأعلى للذقن والجانبين)",
            valueLabelAr = String.format(Locale.US, "طول %.1f × عرض %.1f سم", totalHeadHeightCm, totalHeadWidthCm),
            subtitleAr = "ابدأ برسم هذا المستطيل على ورقتك لتحديد حدود الرأس من أعلى الجمجمة للذقن ومن الجانب الأيسر للأيمن.",
            showHeadBoundsBox = true,
            segments = listOf(
                MeasurementRulerSegment(
                    start = NormalizedPoint(headBounds.centerX, headBounds.topY),
                    end = NormalizedPoint(headBounds.centerX, headBounds.bottomY),
                    labelAr = "الطول $hStr",
                    isSecondary = false
                ),
                MeasurementRulerSegment(
                    start = NormalizedPoint(headBounds.leftX, headBounds.centerY),
                    end = NormalizedPoint(headBounds.rightX, headBounds.centerY),
                    labelAr = "العرض $wStr",
                    isSecondary = true
                )
            )
        )
    }

    val rulerDimensions = remember(drawingScale, analysis, headBounds) {
        val leftEyeCm = drawingScale.distanceCm(leftEyeOuter, leftEyeInner)
        val rightEyeCm = drawingScale.distanceCm(rightEyeInner, rightEyeOuter)
        val avgEyeCm = (leftEyeCm + rightEyeCm) * 0.5f
        val eyeGapCm = drawingScale.distanceCm(leftEyeInner, rightEyeInner)
        val noseWidthCm = drawingScale.distanceCm(noseLeftWing, noseRightWing)
        val mouthWidthCm = drawingScale.distanceCm(mouthLeft, mouthRight)
        val faceWidthCm = drawingScale.distanceCm(leftCheek, rightCheek)
        val jawWidthCm = drawingScale.distanceCm(leftJaw, rightJaw)
        val sc = analysis.loomis.sphereCenter
        val srx = analysis.loomis.sphereRadiusX
        val sry = analysis.loomis.sphereRadiusY

        fun fmt(v: Float) = String.format(Locale.US, "%.1f سم", v)

        listOf(
            RulerDimensionItem(
                id = "head_height",
                titleAr = "الطول الكلي للرأس",
                valueCm = totalHeadHeightCm,
                noteAr = "من أعلى الرأس حتى طرف الذقن",
                highlight = HighlightedMeasurement(
                    id = "head_height",
                    titleAr = "الطول الكلي للرأس (من الأعلى للذقن)",
                    valueLabelAr = fmt(totalHeadHeightCm),
                    subtitleAr = "المسافة العمودية الكاملة من قمة الجمجمة إلى طرف الذقن.",
                    showHeadBoundsBox = true,
                    segments = listOf(
                        MeasurementRulerSegment(
                            start = NormalizedPoint(topOfHead.x, headBounds.topY),
                            end = NormalizedPoint(chinTip.x, headBounds.bottomY),
                            labelAr = fmt(totalHeadHeightCm)
                        )
                    )
                )
            ),
            RulerDimensionItem(
                id = "loomis_diameter",
                titleAr = "قطر دائرة لوميس",
                valueCm = sphereDiameterCm,
                noteAr = String.format(Locale.US, "نصف القطر: %.1f سم", sphereDiameterCm * 0.5f),
                highlight = HighlightedMeasurement(
                    id = "loomis_diameter",
                    titleAr = "قطر دائرة لوميس القحفية",
                    valueLabelAr = fmt(sphereDiameterCm),
                    subtitleAr = String.format(Locale.US, "افتح الفرجار أو المسطرة بنصف قطر %.1f سم لرسم الكرة القحفية.", sphereDiameterCm * 0.5f),
                    circleCenter = sc,
                    circleRadiusX = srx,
                    circleRadiusY = sry,
                    segments = listOf(
                        MeasurementRulerSegment(
                            start = NormalizedPoint((sc.x - srx).coerceAtLeast(0.01f), sc.y),
                            end = NormalizedPoint((sc.x + srx).coerceAtMost(0.99f), sc.y),
                            labelAr = "القطر ${fmt(sphereDiameterCm)}"
                        )
                    )
                )
            ),
            RulerDimensionItem(
                id = "face_width",
                titleAr = "عرض الوجه (الجانبين)",
                valueCm = faceWidthCm,
                noteAr = "المسافة الأفقية بين الوجنتين",
                highlight = HighlightedMeasurement(
                    id = "face_width",
                    titleAr = "عرض الوجه بين الوجنتين",
                    valueLabelAr = fmt(faceWidthCm),
                    subtitleAr = "المسافة الأفقية من عظمة الوجنة اليسرى إلى اليمنى.",
                    showHeadBoundsBox = true,
                    segments = listOf(
                        MeasurementRulerSegment(leftCheek, rightCheek, fmt(faceWidthCm))
                    )
                )
            ),
            RulerDimensionItem(
                id = "eye_width",
                titleAr = "عرض العين الواحدة",
                valueCm = avgEyeCm,
                noteAr = "وحدة القياس الكلاسيكية للوجه",
                highlight = HighlightedMeasurement(
                    id = "eye_width",
                    titleAr = "عرض العين الواحدة",
                    valueLabelAr = fmt(avgEyeCm),
                    subtitleAr = String.format(Locale.US, "العين اليسرى %.1f سم • العين اليمنى %.1f سم.", leftEyeCm, rightEyeCm),
                    segments = listOf(
                        MeasurementRulerSegment(leftEyeOuter, leftEyeInner, fmt(leftEyeCm), isSecondary = false),
                        MeasurementRulerSegment(rightEyeInner, rightEyeOuter, fmt(rightEyeCm), isSecondary = true)
                    )
                )
            ),
            RulerDimensionItem(
                id = "inter_eye_gap",
                titleAr = "المسافة بين العينين",
                valueCm = eyeGapCm,
                noteAr = "بين الزاويتين الداخليتين",
                highlight = HighlightedMeasurement(
                    id = "inter_eye_gap",
                    titleAr = "المسافة بين العينين",
                    valueLabelAr = fmt(eyeGapCm),
                    subtitleAr = "المسافة الأفقية بين الزاوية الداخلية للعين اليسرى واليمنى.",
                    segments = listOf(
                        MeasurementRulerSegment(leftEyeInner, rightEyeInner, fmt(eyeGapCm))
                    )
                )
            ),
            RulerDimensionItem(
                id = "nose_width",
                titleAr = "عرض الأنف",
                valueCm = noseWidthCm,
                noteAr = "بين جناحي الأنف الأيمن والأيسر",
                highlight = HighlightedMeasurement(
                    id = "nose_width",
                    titleAr = "عرض الأنف (بين الجناحين)",
                    valueLabelAr = fmt(noseWidthCm),
                    subtitleAr = "المسافة الأفقية بين أقصى طرفي جناحي الأنف.",
                    segments = listOf(
                        MeasurementRulerSegment(noseLeftWing, noseRightWing, fmt(noseWidthCm))
                    )
                )
            ),
            RulerDimensionItem(
                id = "mouth_width",
                titleAr = "عرض الفم",
                valueCm = mouthWidthCm,
                noteAr = "من زاوية الفم اليسرى إلى اليمنى",
                highlight = HighlightedMeasurement(
                    id = "mouth_width",
                    titleAr = "عرض الفم بين الزاويتين",
                    valueLabelAr = fmt(mouthWidthCm),
                    subtitleAr = "المسافة الأفقية الكاملة من زاوية الفم اليسرى إلى اليمنى.",
                    segments = listOf(
                        MeasurementRulerSegment(mouthLeft, mouthRight, fmt(mouthWidthCm))
                    )
                )
            ),
            RulerDimensionItem(
                id = "jaw_width",
                titleAr = "عرض الفك السفلي",
                valueCm = jawWidthCm,
                noteAr = "بين زاويتي انكسار الفك",
                highlight = HighlightedMeasurement(
                    id = "jaw_width",
                    titleAr = "عرض الفك السفلي",
                    valueLabelAr = fmt(jawWidthCm),
                    subtitleAr = "المسافة الأفقية بين نقطتي انكسار الفك السفلي.",
                    segments = listOf(
                        MeasurementRulerSegment(leftJaw, rightJaw, fmt(jawWidthCm))
                    )
                )
            )
        )
    }

    val interactiveBalanceMetrics = remember(drawingScale, analysis, headBounds) {
        val leftEyeCm = drawingScale.distanceCm(leftEyeOuter, leftEyeInner)
        val rightEyeCm = drawingScale.distanceCm(rightEyeInner, rightEyeOuter)
        val avgEyeCm = ((leftEyeCm + rightEyeCm) * 0.5f).coerceAtLeast(0.1f)
        val eyeGapCm = drawingScale.distanceCm(leftEyeInner, rightEyeInner)
        val noseWidthCm = drawingScale.distanceCm(noseLeftWing, noseRightWing)
        val mouthWidthCm = drawingScale.distanceCm(mouthLeft, mouthRight)
        val pupilDistCm = drawingScale.distanceCm(leftEyeCenter, rightEyeCenter).coerceAtLeast(0.1f)
        val avgThirdCm = (upperThirdCm + middleThirdCm + lowerThirdCm) / 3f
        val idealHeadWidthCm = totalHeadHeightCm / 1.45f
        val eyeVerticalDiffCm = abs(rightEyeCenter.y - leftEyeCenter.y) * drawingScale.heightCm

        val rawScores = analysis.measurements.map { it.balanceScore }
        fun scoreAt(i: Int) = rawScores.getOrElse(i) { 0.8f }
        fun fmt(v: Float) = String.format(Locale.US, "%.1f سم", v)

        listOf(
            InteractiveBalanceMetric(
                id = "balance_thirds",
                titleAr = "توازن الأثلاث الكلاسيكية",
                measuredValueCm = String.format(Locale.US, "%.1f / %.1f / %.1f سم", upperThirdCm, middleThirdCm, lowerThirdCm),
                idealReferenceCm = String.format(Locale.US, "متوسط كل ثلث: %.1f سم", avgThirdCm),
                explanationAr = "أطوال الجبهة والأنف والذقن بالسنتيمتر. اضغط لرؤية الأثلاث الثلاثة بالمسطرة على الوجه.",
                balanceScore = scoreAt(0),
                highlight = HighlightedMeasurement(
                    id = "balance_thirds",
                    titleAr = "توازن الأثلاث الكلاسيكية",
                    valueLabelAr = String.format(Locale.US, "%.1f / %.1f / %.1f سم", upperThirdCm, middleThirdCm, lowerThirdCm),
                    subtitleAr = "الجبهة ← الأنف ← الذقن على المحور العمودي للوجه.",
                    segments = listOf(
                        MeasurementRulerSegment(hairline, glabella, "الجبهة ${fmt(upperThirdCm)}", isSecondary = false),
                        MeasurementRulerSegment(glabella, noseBase, "الأنف ${fmt(middleThirdCm)}", isSecondary = true),
                        MeasurementRulerSegment(noseBase, chinTip, "الذقن ${fmt(lowerThirdCm)}", isSecondary = false)
                    )
                )
            ),
            InteractiveBalanceMetric(
                id = "balance_inter_eye",
                titleAr = "المسافة بين العينين مقارنة بعرض العين",
                measuredValueCm = String.format(Locale.US, "التباعد %.1f سم • العين %.1f سم", eyeGapCm, avgEyeCm),
                idealReferenceCm = String.format(Locale.US, "المثالي المساوي لعرض العين: %.1f سم", avgEyeCm),
                explanationAr = "قارن عرض العين الواحدة بالمسافة الفاصلة بين الزاويتين الداخليتين مباشرة بالسنتيمتر.",
                balanceScore = scoreAt(1),
                highlight = HighlightedMeasurement(
                    id = "balance_inter_eye",
                    titleAr = "التباعد بين العينين مقابل عرض العين",
                    valueLabelAr = String.format(Locale.US, "%.1f سم مقابل %.1f سم", eyeGapCm, avgEyeCm),
                    subtitleAr = "الخط الذهبي للمسافة بين العينين والأزرق لعرض العين الواحدة.",
                    segments = listOf(
                        MeasurementRulerSegment(leftEyeInner, rightEyeInner, "بين العينين ${fmt(eyeGapCm)}", isSecondary = false),
                        MeasurementRulerSegment(leftEyeOuter, leftEyeInner, "العين ${fmt(leftEyeCm)}", isSecondary = true)
                    )
                )
            ),
            InteractiveBalanceMetric(
                id = "balance_nose_vs_eye_gap",
                titleAr = "عرض الأنف مقابل تباعد العينين",
                measuredValueCm = String.format(Locale.US, "الأنف %.1f سم • التباعد %.1f سم", noseWidthCm, eyeGapCm),
                idealReferenceCm = String.format(Locale.US, "المثالي المساوي لتباعد العينين: %.1f سم", eyeGapCm),
                explanationAr = "يعرض اتساع جناحي الأنف مقارنة بالمسافة بين الزاويتين الداخليتين للعينين.",
                balanceScore = scoreAt(2),
                highlight = HighlightedMeasurement(
                    id = "balance_nose_vs_eye_gap",
                    titleAr = "عرض الأنف مقارنة بتباعد العينين",
                    valueLabelAr = String.format(Locale.US, "الأنف %.1f سم / التباعد %.1f سم", noseWidthCm, eyeGapCm),
                    subtitleAr = "قارن الخط الذهبي لعرض الأنف مع الخط الأزرق بين العينين.",
                    segments = listOf(
                        MeasurementRulerSegment(noseLeftWing, noseRightWing, "الأنف ${fmt(noseWidthCm)}", isSecondary = false),
                        MeasurementRulerSegment(leftEyeInner, rightEyeInner, "التباعد ${fmt(eyeGapCm)}", isSecondary = true)
                    )
                )
            ),
            InteractiveBalanceMetric(
                id = "balance_mouth_vs_pupils",
                titleAr = "اتساع الفم مقابل البؤبؤين",
                measuredValueCm = String.format(Locale.US, "الفم %.1f سم • البؤبؤان %.1f سم", mouthWidthCm, pupilDistCm),
                idealReferenceCm = String.format(Locale.US, "المثالي (~92%% من البؤبؤين): %.1f سم", pupilDistCm * 0.92f),
                explanationAr = "قارن عرض الفم بين الزاويتين بالمسافة بين مركزي بؤبؤي العينين بالسنتيمتر.",
                balanceScore = scoreAt(3),
                highlight = HighlightedMeasurement(
                    id = "balance_mouth_vs_pupils",
                    titleAr = "عرض الفم مقابل البعد بين البؤبؤين",
                    valueLabelAr = String.format(Locale.US, "الفم %.1f سم / البؤبؤان %.1f سم", mouthWidthCm, pupilDistCm),
                    subtitleAr = "الخط الذهبي لعرض الفم والأزرق للمسافة بين البؤبؤين.",
                    segments = listOf(
                        MeasurementRulerSegment(mouthLeft, mouthRight, "الفم ${fmt(mouthWidthCm)}", isSecondary = false),
                        MeasurementRulerSegment(leftEyeCenter, rightEyeCenter, "البؤبؤان ${fmt(pupilDistCm)}", isSecondary = true)
                    )
                )
            ),
            InteractiveBalanceMetric(
                id = "balance_head_box",
                titleAr = "عرض الرأس مقابل طوله الكلي",
                measuredValueCm = String.format(Locale.US, "عرض %.1f سم × طول %.1f سم", totalHeadWidthCm, totalHeadHeightCm),
                idealReferenceCm = String.format(Locale.US, "العرض الكلاسيكي لهذا الطول: %.1f سم", idealHeadWidthCm),
                explanationAr = "المقاس الكلي لإطار حدود الرأس من الجانبين ومن أعلى الرأس للذقن.",
                balanceScore = scoreAt(4),
                highlight = headBoundsHighlight
            ),
            InteractiveBalanceMetric(
                id = "balance_eye_tilt",
                titleAr = "ميل خط العينين",
                measuredValueCm = String.format(Locale.US, "%.1f° (فرق ارتفاع %.1f سم)", analysis.tiltDegrees, eyeVerticalDiffCm),
                idealReferenceCm = "0.0° (أفقي تماماً — فرق 0.0 سم)",
                explanationAr = "فرق الارتفاع بالسنتيمتر بين مركز العين اليسرى واليمنى للحفاظ على توازن الخطوط الأفقية.",
                balanceScore = scoreAt(5),
                highlight = HighlightedMeasurement(
                    id = "balance_eye_tilt",
                    titleAr = "خط ميل العينين",
                    valueLabelAr = String.format(Locale.US, "%.1f° (فرق %.1f سم)", analysis.tiltDegrees, eyeVerticalDiffCm),
                    subtitleAr = "ارسم جميع خطوط الملامح الأفقية موازية لهذا الخط المائل.",
                    segments = listOf(
                        MeasurementRulerSegment(
                            start = leftEyeOuter,
                            end = rightEyeOuter,
                            labelAr = String.format(Locale.US, "ميل %.1f° (فرق %.1f سم)", analysis.tiltDegrees, eyeVerticalDiffCm)
                        )
                    )
                )
            )
        )
    }

    val filteredLandmarks = remember(analysis.landmarks, selectedCategory) {
        if (selectedCategory == null) analysis.landmarks
        else analysis.landmarks.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.testTag("measurements_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Sketchbook Paper Scale Selector (Centimeters Ruler Reference)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Straighten,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مقاس ورقة الرسم بالمسطرة (سم)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = drawingScale.scaleLabelAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaperScalePreset.entries, key = { it.name }) { preset ->
                            val selected = customHeadHeightCm == null && paperScalePreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPaperScalePreset(preset) },
                                label = { Text("${preset.titleAr} (${preset.dimensionsLabelAr})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("paper_scale_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تخصيص ارتفاع الرأس على ورقتك",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f سم", totalHeadHeightCm),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = totalHeadHeightCm.coerceIn(10f, 35f),
                            onValueChange = onCustomHeadHeightChange,
                            valueRange = 10f..35f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_head_height_cm_slider")
                        )
                    }
                }
            }
        }

        // 0.5 Head Bounding Box Banner Card (Top-to-Chin & Side-to-Side) — Tap to show on face!
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onInspectMeasurementOnCanvas(headBoundsHighlight) }
                    .testTag("measurement_head_bounds_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CropFree,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "إطار حدود الرأس (مرجع المسطرة)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "عرض على الوجه",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "من أعلى الرأس للذقن",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f سم", totalHeadHeightCm),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "من الجانب الأيسر للأيمن",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f سم", totalHeadWidthCm),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    Text(
                        text = "اضغط هنا أو على أي قياس بالأسفل للانتقال مباشرة إلى الوجه وتحديده بالمسطرة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. Direct Ruler Dimensions Grid in Centimeters (ALL clickable -> highlight on face)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "القياسات الأساسية بالمسطرة (اضغط للتحديد على الوجه)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                rulerDimensions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { dim ->
                            RulerDimensionCard(
                                item = dim,
                                onClick = { onInspectMeasurementOnCanvas(dim.highlight) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. Visual Facial Thirds Comparison Bar (Clickable segments in cm)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "أطوال الأثلاث الكلاسيكية بالسنتيمتر",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    val t = analysis.thirdsData
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(t.upperPercent.coerceAtLeast(15f))
                                .height(48.dp)
                                .background(overlayColors.sanguine)
                                .clickable {
                                    onInspectMeasurementOnCanvas(
                                        HighlightedMeasurement(
                                            id = "third_upper",
                                            titleAr = "الثلث العلوي (الجبهة)",
                                            valueLabelAr = String.format(Locale.US, "%.1f سم", upperThirdCm),
                                            subtitleAr = "المسافة العمودية من منبت الشعر حتى خط الحاجبين (القطب).",
                                            segments = listOf(
                                                MeasurementRulerSegment(
                                                    hairline,
                                                    glabella,
                                                    String.format(Locale.US, "الجبهة %.1f سم", upperThirdCm)
                                                )
                                            )
                                        )
                                    )
                                }
                                .testTag("third_upper_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f سم", upperThirdCm),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(t.middlePercent.coerceAtLeast(15f))
                                .height(48.dp)
                                .background(overlayColors.blueprint)
                                .clickable {
                                    onInspectMeasurementOnCanvas(
                                        HighlightedMeasurement(
                                            id = "third_middle",
                                            titleAr = "الثلث الأوسط (الأنف)",
                                            valueLabelAr = String.format(Locale.US, "%.1f سم", middleThirdCm),
                                            subtitleAr = "المسافة العمودية من خط الحاجبين حتى قاعدة الأنف.",
                                            segments = listOf(
                                                MeasurementRulerSegment(
                                                    glabella,
                                                    noseBase,
                                                    String.format(Locale.US, "الأنف %.1f سم", middleThirdCm)
                                                )
                                            )
                                        )
                                    )
                                }
                                .testTag("third_middle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f سم", middleThirdCm),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(t.lowerPercent.coerceAtLeast(15f))
                                .height(48.dp)
                                .background(overlayColors.verdigris)
                                .clickable {
                                    onInspectMeasurementOnCanvas(
                                        HighlightedMeasurement(
                                            id = "third_lower",
                                            titleAr = "الثلث السفلي (الذقن)",
                                            valueLabelAr = String.format(Locale.US, "%.1f سم", lowerThirdCm),
                                            subtitleAr = "المسافة العمودية من قاعدة الأنف حتى طرف الذقن.",
                                            segments = listOf(
                                                MeasurementRulerSegment(
                                                    noseBase,
                                                    chinTip,
                                                    String.format(Locale.US, "الذقن %.1f سم", lowerThirdCm)
                                                )
                                            )
                                        )
                                    )
                                }
                                .testTag("third_lower_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f سم", lowerThirdCm),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LegendDot(
                            String.format(Locale.US, "الجبهة %.1f سم", upperThirdCm),
                            overlayColors.sanguine
                        )
                        LegendDot(
                            String.format(Locale.US, "الأنف %.1f سم", middleThirdCm),
                            overlayColors.blueprint
                        )
                        LegendDot(
                            String.format(Locale.US, "الذقن %.1f سم", lowerThirdCm),
                            overlayColors.verdigris
                        )
                    }
                }
            }
        }

        // 3. Pose & Lighting Diagnostic Summary
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "تشخيص وضعية الرأس والإضاءة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PoseAngleBadge(
                            label = "الالتفاف (Yaw)",
                            value = String.format(Locale.US, "%+.0f°", analysis.yawDegrees),
                            modifier = Modifier.weight(1f)
                        )
                        PoseAngleBadge(
                            label = "الارتفاع (Pitch)",
                            value = String.format(Locale.US, "%+.0f°", analysis.pitchDegrees),
                            modifier = Modifier.weight(1f)
                        )
                        PoseAngleBadge(
                            label = "الميل (Tilt)",
                            value = String.format(Locale.US, "%+.1f°", analysis.tiltDegrees),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RotateRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${analysis.poseLabelAr}  •  شكل الوجه: ${analysis.faceShapeAr}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = analysis.lightingDirectionAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Text(
                            text = analysis.simplificationSummaryAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // 4. Detailed Proportion Comparisons in Centimeters (ALL Clickable -> Highlight on Face)
        item {
            Text(
                text = "نسب التوازن الكلاسيكية بالسنتيمتر (اضغط للعرض على الوجه)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(interactiveBalanceMetrics, key = { it.id }) { metric ->
            ProportionMetricCard(
                metric = metric,
                onClick = { onInspectMeasurementOnCanvas(metric.highlight) }
            )
        }

        // 5. Feature-to-Feature Centimeter Distances (المسافات بين جميع ملامح الوجه)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "المسافات بين ملامح الوجه (سم)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "المسافات المباشرة بين كل مَعلمين (الحاجب والجفن القريب/البعيد، العين وحافة الخد الفعلية، الأنف والشفة العليا، الشفة السفلى والذقن...). اضغط على أي قياس لإبرازه على الوجه.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedDistanceCategory == null,
                            onClick = { selectedDistanceCategory = null },
                            label = { Text("الكل (${featureDistances.size})") },
                            modifier = Modifier.testTag("feature_dist_filter_all")
                        )
                    }
                    items(FeatureDistanceCategory.entries) { distCategory ->
                        FilterChip(
                            selected = selectedDistanceCategory == distCategory,
                            onClick = { selectedDistanceCategory = distCategory },
                            label = { Text(distCategory.labelAr) },
                            modifier = Modifier.testTag("feature_dist_filter_${distCategory.name.lowercase()}")
                        )
                    }
                }
            }
        }

        items(filteredFeatureDistances, key = { "feat_dist_${it.id}" }) { distItem ->
            FeatureDistanceCard(
                item = distItem,
                onClick = { onInspectMeasurementOnCanvas(distItem.highlight) }
            )
        }

        // 6. Head-Anchored Landmarks Table in Centimeters (Top-to-Chin & Side-to-Side)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "مواقع الملامح بالنسبة لحدود الرأس (سم)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "تُقاس كل نقطة من حدود الرأس فقط (الطول %.1f سم من الأعلى للذقن × العرض %.1f سم من الجانبين). اضغط على أي معلم لتحديده بالمسطرة على الوجه.",
                        totalHeadHeightCm,
                        totalHeadWidthCm
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("الكل (${analysis.landmarks.size})") }
                        )
                    }
                    items(LandmarkCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.labelAr) }
                        )
                    }
                }
            }
        }

        items(filteredLandmarks, key = { it.id }) { landmark ->
            LandmarkCoordinateRow(
                landmark = landmark,
                headBounds = headBounds,
                drawingScale = drawingScale,
                isSelected = landmark.id == selectedLandmarkId,
                onClick = { onInspectLandmarkOnCanvas(landmark.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RulerDimensionCard(
    item: RulerDimensionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("ruler_dim_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.titleAr,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "تحديد على الوجه",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = String.format(Locale.US, "%.1f سم", item.valueCm),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = item.noteAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PoseAngleBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProportionMetricCard(
    metric: InteractiveBalanceMetric,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("balance_metric_${metric.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metric.titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "عرض على الوجه",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = metric.measuredValueCm,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            LinearProgressIndicator(
                progress = { metric.balanceScore },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )

            Text(
                text = metric.idealReferenceCm,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary
            )
            Text(
                text = metric.explanationAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LandmarkCoordinateRow(
    landmark: LandmarkPoint,
    headBounds: HeadBounds,
    drawingScale: DrawingScaleMetrics,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val verticalFromHead = drawingScale.toHeadVerticalLabelAr(landmark.point, headBounds)
    val sidesFromHead = drawingScale.toHeadSidesLabelAr(landmark.point, headBounds)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("landmark_row_${landmark.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = landmark.nameAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = landmark.noteAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = verticalFromHead,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = sidesFromHead,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
