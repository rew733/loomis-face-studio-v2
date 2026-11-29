package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DrawingScaleMetrics
import com.example.model.HighlightedMeasurement
import com.example.model.MeasurementRulerSegment
import com.example.model.NormalizedPoint
import com.example.model.PortraitAnalysisResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.abs

enum class FeatureDistanceCategory(val labelAr: String) {
    EYES_BROWS("العينان والحاجبان"),
    FACE_EDGES("حدود الخد والوجه"),
    NOSE("الأنف"),
    MOUTH_CHIN("الفم والذقن")
}

data class FeatureDistanceItem(
    val id: String,
    val category: FeatureDistanceCategory,
    val titleAr: String,
    val subtitleAr: String,
    val distanceCm: Float,
    val dxCm: Float,
    val dyCm: Float,
    val highlight: HighlightedMeasurement
)

/**
 * Builds comprehensive centimeter distances between neighboring facial landmarks
 * (eyebrows to near/far eyelids, outer eye corners to actual cheek/face edges,
 * nose to upper lip, lower lip to chin, lip heights, mouth corners to cheek/jaw edges, etc.).
 */
fun buildFeatureDistanceItems(
    analysis: PortraitAnalysisResult,
    drawingScale: DrawingScaleMetrics
): List<FeatureDistanceItem> {
    val pts = analysis.landmarkMap
    val headBounds = analysis.computeHeadBounds()

    val topOfHead = pts["topOfHead"] ?: NormalizedPoint(headBounds.centerX, headBounds.topY)
    val hairline = pts["hairlineCenter"] ?: NormalizedPoint(headBounds.centerX, headBounds.topY + 0.1f)
    val glabella = pts["glabella"] ?: NormalizedPoint(headBounds.centerX, headBounds.centerY)

    val leftBrowInner = pts["leftBrowInner"] ?: NormalizedPoint(glabella.x - 0.04f, glabella.y)
    val leftBrowArch = pts["leftBrowArch"] ?: NormalizedPoint(glabella.x - 0.12f, glabella.y - 0.02f)
    val leftBrowBottom = pts["leftBrowBottom"] ?: NormalizedPoint(leftBrowArch.x, leftBrowArch.y + 0.014f)
    val rightBrowInner = pts["rightBrowInner"] ?: NormalizedPoint(glabella.x + 0.04f, glabella.y)
    val rightBrowArch = pts["rightBrowArch"] ?: NormalizedPoint(glabella.x + 0.12f, glabella.y - 0.02f)
    val rightBrowBottom = pts["rightBrowBottom"] ?: NormalizedPoint(rightBrowArch.x, rightBrowArch.y + 0.014f)

    val leftEyeOuter = pts["leftEyeOuter"] ?: NormalizedPoint(glabella.x - 0.18f, glabella.y + 0.05f)
    val leftEyeCenter = pts["leftEyeCenter"] ?: NormalizedPoint(glabella.x - 0.12f, glabella.y + 0.05f)
    val leftEyeInner = pts["leftEyeInner"] ?: NormalizedPoint(glabella.x - 0.06f, glabella.y + 0.05f)
    val leftEyeUpperLid = pts["leftEyeUpperLid"] ?: NormalizedPoint(leftEyeCenter.x, leftEyeCenter.y - 0.015f)
    val leftEyeLowerLid = pts["leftEyeLowerLid"] ?: NormalizedPoint(leftEyeCenter.x, leftEyeCenter.y + 0.015f)

    val rightEyeInner = pts["rightEyeInner"] ?: NormalizedPoint(glabella.x + 0.06f, glabella.y + 0.05f)
    val rightEyeCenter = pts["rightEyeCenter"] ?: NormalizedPoint(glabella.x + 0.12f, glabella.y + 0.05f)
    val rightEyeOuter = pts["rightEyeOuter"] ?: NormalizedPoint(glabella.x + 0.18f, glabella.y + 0.05f)
    val rightEyeUpperLid = pts["rightEyeUpperLid"] ?: NormalizedPoint(rightEyeCenter.x, rightEyeCenter.y - 0.015f)
    val rightEyeLowerLid = pts["rightEyeLowerLid"] ?: NormalizedPoint(rightEyeCenter.x, rightEyeCenter.y + 0.015f)

    val noseTip = pts["noseTip"] ?: NormalizedPoint(glabella.x, glabella.y + 0.15f)
    val noseBase = pts["noseBaseCenter"] ?: NormalizedPoint(glabella.x, noseTip.y + 0.03f)
    val noseLeftWing = pts["noseLeftWing"] ?: NormalizedPoint(noseBase.x - 0.06f, noseBase.y)
    val noseRightWing = pts["noseRightWing"] ?: NormalizedPoint(noseBase.x + 0.06f, noseBase.y)

    val mouthLeft = pts["mouthLeftCorner"] ?: NormalizedPoint(leftEyeCenter.x, noseBase.y + 0.09f)
    val mouthRight = pts["mouthRightCorner"] ?: NormalizedPoint(rightEyeCenter.x, noseBase.y + 0.09f)
    val upperLip = pts["upperLipCenter"] ?: NormalizedPoint(noseBase.x, noseBase.y + 0.06f)
    val lowerLip = pts["lowerLipCenter"] ?: NormalizedPoint(noseBase.x, noseBase.y + 0.12f)
    val mouthCenterLine = pts["mouthCenterLine"] ?: NormalizedPoint(
        (upperLip.x + lowerLip.x) * 0.5f,
        (upperLip.y + lowerLip.y) * 0.5f
    )
    val chinTip = pts["chinTip"] ?: NormalizedPoint(noseBase.x, headBounds.bottomY)

    val leftCheek = pts["leftCheekbone"] ?: NormalizedPoint(headBounds.leftX, noseTip.y)
    val rightCheek = pts["rightCheekbone"] ?: NormalizedPoint(headBounds.rightX, noseTip.y)
    val leftJaw = pts["leftJawCorner"] ?: NormalizedPoint(headBounds.leftX + 0.03f, mouthLeft.y)
    val rightJaw = pts["rightJawCorner"] ?: NormalizedPoint(headBounds.rightX - 0.03f, mouthRight.y)
    val earTop = pts["earTop"] ?: NormalizedPoint(headBounds.rightX, glabella.y + 0.03f)
    val earBottom = pts["earBottom"] ?: NormalizedPoint(headBounds.rightX, noseBase.y)

    val leftFaceEdgeAtEye = pts["leftFaceEdgeAtEye"] ?: NormalizedPoint(leftCheek.x, leftEyeOuter.y)
    val rightFaceEdgeAtEye = pts["rightFaceEdgeAtEye"] ?: NormalizedPoint(rightCheek.x, rightEyeOuter.y)
    val leftFaceEdgeAtNose = pts["leftFaceEdgeAtNose"] ?: NormalizedPoint(leftCheek.x, noseLeftWing.y)
    val rightFaceEdgeAtNose = pts["rightFaceEdgeAtNose"] ?: NormalizedPoint(rightCheek.x, noseRightWing.y)
    val leftFaceEdgeAtMouth = pts["leftFaceEdgeAtMouth"] ?: NormalizedPoint(leftJaw.x, mouthLeft.y)
    val rightFaceEdgeAtMouth = pts["rightFaceEdgeAtMouth"] ?: NormalizedPoint(rightJaw.x, mouthRight.y)

    fun fmt(cm: Float): String = String.format(Locale.US, "%.1f سم", cm)

    fun item(
        id: String,
        category: FeatureDistanceCategory,
        titleAr: String,
        subtitleAr: String,
        start: NormalizedPoint,
        end: NormalizedPoint,
        extraSegment: MeasurementRulerSegment? = null
    ): FeatureDistanceItem {
        val dist = drawingScale.distanceCm(start, end)
        val dx = abs(end.x - start.x) * drawingScale.widthCm
        val dy = abs(end.y - start.y) * drawingScale.heightCm
        val segs = buildList {
            add(MeasurementRulerSegment(start = start, end = end, labelAr = fmt(dist)))
            if (extraSegment != null) add(extraSegment)
        }
        return FeatureDistanceItem(
            id = id,
            category = category,
            titleAr = titleAr,
            subtitleAr = subtitleAr,
            distanceCm = dist,
            dxCm = dx,
            dyCm = dy,
            highlight = HighlightedMeasurement(
                id = "feat_dist_$id",
                titleAr = titleAr,
                valueLabelAr = fmt(dist),
                subtitleAr = subtitleAr,
                segments = segs
            )
        )
    }

    val nearestEyeToEar = if (abs(earTop.x - rightEyeOuter.x) <= abs(earTop.x - leftEyeOuter.x)) {
        rightEyeOuter to "نهاية العين اليمنى إلى أعلى الأذن"
    } else {
        leftEyeOuter to "نهاية العين اليسرى إلى أعلى الأذن"
    }

    return listOf(
        // --- 1. EYES & EYEBROWS (العينان والحاجبان) ---
        item(
            id = "right_brow_near_lash",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "الحاجب الأيمن ← الرمش القريب (الجفن العلوي)",
            subtitleAr = "المسافة العمودية من أسفل الحاجب الأيمن حتى الجفن العلوي للعين اليمنى.",
            start = rightBrowBottom,
            end = rightEyeUpperLid
        ),
        item(
            id = "right_brow_far_lash",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "الحاجب الأيمن ← الرمش البعيد (الجفن السفلي)",
            subtitleAr = "المسافة الكلية من الحاجب الأيمن حتى خط الرمش السفلي للعين اليمنى.",
            start = rightBrowBottom,
            end = rightEyeLowerLid
        ),
        item(
            id = "left_brow_near_lash",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "الحاجب الأيسر ← الرمش القريب (الجفن العلوي)",
            subtitleAr = "المسافة العمودية من أسفل الحاجب الأيسر حتى الجفن العلوي للعين اليسرى.",
            start = leftBrowBottom,
            end = leftEyeUpperLid
        ),
        item(
            id = "left_brow_far_lash",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "الحاجب الأيسر ← الرمش البعيد (الجفن السفلي)",
            subtitleAr = "المسافة الكلية من الحاجب الأيسر حتى خط الرمش السفلي للعين اليسرى.",
            start = leftBrowBottom,
            end = leftEyeLowerLid
        ),
        item(
            id = "right_eye_opening",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "فتحة العين اليمنى (الجفن العلوي ← السفلي)",
            subtitleAr = "ارتفاع فتحة العين اليمنى بين الرمش العلوي والرمش السفلي.",
            start = rightEyeUpperLid,
            end = rightEyeLowerLid
        ),
        item(
            id = "left_eye_opening",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "فتحة العين اليسرى (الجفن العلوي ← السفلي)",
            subtitleAr = "ارتفاع فتحة العين اليسرى بين الرمش العلوي والرمش السفلي.",
            start = leftEyeUpperLid,
            end = leftEyeLowerLid
        ),
        item(
            id = "right_eye_width",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "عرض العين اليمنى (الزاوية الداخلية ← الخارجية)",
            subtitleAr = "الطول الأفقي الكامل لفتحة العين اليمنى.",
            start = rightEyeInner,
            end = rightEyeOuter
        ),
        item(
            id = "left_eye_width",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "عرض العين اليسرى (الزاوية الخارجية ← الداخلية)",
            subtitleAr = "الطول الأفقي الكامل لفتحة العين اليسرى.",
            start = leftEyeOuter,
            end = leftEyeInner
        ),
        item(
            id = "between_eyes",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "المسافة بين العينين (الزاويتين الداخليتين)",
            subtitleAr = "الفراغ بين مدمع العين اليسرى ومدمع العين اليمنى فوق جسر الأنف.",
            start = leftEyeInner,
            end = rightEyeInner
        ),
        item(
            id = "between_brows",
            category = FeatureDistanceCategory.EYES_BROWS,
            titleAr = "المسافة بين الحاجبين (عند القطب)",
            subtitleAr = "عرض الفراغ الفاصل بين بداية الحاجب الأيسر والحاجب الأيمن.",
            start = leftBrowInner,
            end = rightBrowInner
        ),

        // --- 2. ACTUAL FACE / CHEEK EDGES & HEAD (حدود الخد والوجه) ---
        item(
            id = "right_eye_to_face_edge",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "نهاية العين اليمنى ← حافة الخد/الوجه اليمنى",
            subtitleAr = "المسافة الفعلية من الزاوية الخارجية للعين اليمنى حتى حافة الصدغ/الخد من جهتها.",
            start = rightEyeOuter,
            end = rightFaceEdgeAtEye
        ),
        item(
            id = "left_eye_to_face_edge",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "نهاية العين اليسرى ← حافة الخد/الوجه اليسرى",
            subtitleAr = "المسافة الفعلية من الزاوية الخارجية للعين اليسرى حتى حافة الصدغ/الخد من جهتها.",
            start = leftEyeOuter,
            end = leftFaceEdgeAtEye
        ),
        item(
            id = "nose_right_to_cheek_edge",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "جناح الأنف الأيمن ← حافة الخد اليمنى",
            subtitleAr = "اتساع الخد الأيمن من طرف فتحة الأنف اليمنى حتى حد الوجه الجانبي الفعلي.",
            start = noseRightWing,
            end = rightFaceEdgeAtNose
        ),
        item(
            id = "nose_left_to_cheek_edge",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "جناح الأنف الأيسر ← حافة الخد اليسرى",
            subtitleAr = "اتساع الخد الأيسر من طرف فتحة الأنف اليسرى حتى حد الوجه الجانبي الفعلي.",
            start = noseLeftWing,
            end = leftFaceEdgeAtNose
        ),
        item(
            id = "mouth_right_to_cheek_edge",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "زاوية الفم اليمنى ← حافة الوجه/الفك اليمنى",
            subtitleAr = "المسافة من زاوية الفم اليمنى حتى حافة الخد والفك الفعلية من جهتها.",
            start = mouthRight,
            end = rightFaceEdgeAtMouth
        ),
        item(
            id = "mouth_left_to_cheek_edge",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "زاوية الفم اليسرى ← حافة الوجه/الفك اليسرى",
            subtitleAr = "المسافة من زاوية الفم اليسرى حتى حافة الخد والفك الفعلية من جهتها.",
            start = mouthLeft,
            end = leftFaceEdgeAtMouth
        ),
        item(
            id = "top_to_hairline",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "قمة الرأس ← منبت الشعر",
            subtitleAr = "ارتفاع كتلة الشعر وأعلى الجمجمة قبل بداية الجبهة.",
            start = topOfHead,
            end = hairline
        ),
        item(
            id = "hairline_to_brow",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = "منبت الشعر ← الحاجبين (ارتفاع الجبهة)",
            subtitleAr = "ارتفاع الجبهة الكامل على المحور المركزي للوجه.",
            start = hairline,
            end = glabella
        ),
        item(
            id = "eye_to_ear",
            category = FeatureDistanceCategory.FACE_EDGES,
            titleAr = nearestEyeToEar.second,
            subtitleAr = "عمق المسافة الجانبية من الزاوية الخارجية للعين نحو منبت الأذن.",
            start = nearestEyeToEar.first,
            end = earTop,
            extraSegment = MeasurementRulerSegment(
                start = earTop,
                end = earBottom,
                labelAr = "طول الأذن ${fmt(drawingScale.distanceCm(earTop, earBottom))}",
                isSecondary = true
            )
        ),

        // --- 3. NOSE RELATIONS (الأنف) ---
        item(
            id = "glabella_to_nose_tip",
            category = FeatureDistanceCategory.NOSE,
            titleAr = "بين الحاجبين ← أرنبة (طرف) الأنف",
            subtitleAr = "طول جسر الأنف الظاهر من القطب حتى مقدمة الأنف.",
            start = glabella,
            end = noseTip
        ),
        item(
            id = "glabella_to_nose_base",
            category = FeatureDistanceCategory.NOSE,
            titleAr = "بين الحاجبين ← نهاية (قاعدة) الأنف",
            subtitleAr = "الطول الكلي للأنف حتى نقطة اتصاله بالشفة العليا.",
            start = glabella,
            end = noseBase
        ),
        item(
            id = "nose_width",
            category = FeatureDistanceCategory.NOSE,
            titleAr = "عرض الأنف (بين الجناحين)",
            subtitleAr = "المسافة بين الطرف الخارجي لجناح الأنف الأيسر والأيمن.",
            start = noseLeftWing,
            end = noseRightWing
        ),
        item(
            id = "right_eye_inner_to_nose_wing",
            category = FeatureDistanceCategory.NOSE,
            titleAr = "الزاوية الداخلية للعين اليمنى ← جناح الأنف الأيمن",
            subtitleAr = "المسافة المائلة/العمودية لضبط موقع جناح الأنف الأيمن تحت مدمع العين.",
            start = rightEyeInner,
            end = noseRightWing
        ),
        item(
            id = "left_eye_inner_to_nose_wing",
            category = FeatureDistanceCategory.NOSE,
            titleAr = "الزاوية الداخلية للعين اليسرى ← جناح الأنف الأيسر",
            subtitleAr = "المسافة المائلة/العمودية لضبط موقع جناح الأنف الأيسر تحت مدمع العين.",
            start = leftEyeInner,
            end = noseLeftWing
        ),

        // --- 4. MOUTH & CHIN RELATIONS (الفم والذقن) ---
        item(
            id = "nose_base_to_upper_lip",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "نهاية الأنف ← الشفة العليا (النثرة)",
            subtitleAr = "المسافة الفاصلة بين قاعدة الأنف وأعلى قوس الشفة العليا.",
            start = noseBase,
            end = upperLip
        ),
        item(
            id = "upper_lip_thickness",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "سماكة الشفة العليا",
            subtitleAr = "من قوس الشفة العليا حتى خط التقاء الشفتين في المنتصف.",
            start = upperLip,
            end = mouthCenterLine
        ),
        item(
            id = "lower_lip_thickness",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "سماكة الشفة السفلى",
            subtitleAr = "من خط التقاء الشفتين حتى الحد السفلي للشفة السفلى.",
            start = mouthCenterLine,
            end = lowerLip
        ),
        item(
            id = "mouth_total_height",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "ارتفاع الفم الكلي (الشفة العليا ← السفلى)",
            subtitleAr = "الارتفاع الكامل للشفتين معاً في منتصف الفم.",
            start = upperLip,
            end = lowerLip
        ),
        item(
            id = "mouth_width",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "عرض الفم (بين الزاويتين)",
            subtitleAr = "المسافة الأفقية من زاوية الفم اليسرى إلى زاوية الفم اليمنى.",
            start = mouthLeft,
            end = mouthRight
        ),
        item(
            id = "lower_lip_to_chin",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "الشفة السفلى ← طرف الذقن",
            subtitleAr = "ارتفاع كتلة الذقن أسفل الشفة السفلى حتى نهاية الوجه من الأسفل.",
            start = lowerLip,
            end = chinTip
        ),
        item(
            id = "right_eye_to_mouth_corner",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "مركز العين اليمنى ← زاوية الفم اليمنى",
            subtitleAr = "المسافة المباشرة لضبط نزول زاوية الفم اليمنى بالنسبة لبؤبؤ العين.",
            start = rightEyeCenter,
            end = mouthRight
        ),
        item(
            id = "left_eye_to_mouth_corner",
            category = FeatureDistanceCategory.MOUTH_CHIN,
            titleAr = "مركز العين اليسرى ← زاوية الفم اليسرى",
            subtitleAr = "المسافة المباشرة لضبط نزول زاوية الفم اليسرى بالنسبة لبؤبؤ العين.",
            start = leftEyeCenter,
            end = mouthLeft
        )
    )
}

@Composable
fun FeatureDistanceCard(
    item: FeatureDistanceItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("feature_distance_card_${item.id}")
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
                    imageVector = Icons.Rounded.Straighten,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "عرض المسافة على الوجه",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "المسافة: %.1f سم", item.distanceCm),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "أفقي %.1f سم • عمودي %.1f سم",
                            item.dxCm,
                            item.dyCm
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
