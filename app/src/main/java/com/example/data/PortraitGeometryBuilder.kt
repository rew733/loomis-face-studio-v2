package com.example.data

import com.example.model.AsaroPlaneFacet
import com.example.model.DrawingStep
import com.example.model.FacialThirdsData
import com.example.model.LandmarkCategory
import com.example.model.LandmarkPoint
import com.example.model.LineSegment
import com.example.model.LoomisGeometry
import com.example.model.NormalizedPoint
import com.example.model.PlaneShade
import com.example.model.PortraitAnalysisResult
import com.example.model.ProportionMeasurement
import com.example.model.ReillyRhythmCurve
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object PortraitGeometryBuilder {

    fun buildResult(
        poseLabelAr: String,
        faceShapeAr: String,
        lightingDirectionAr: String,
        simplificationSummaryAr: String,
        yawDegrees: Float,
        pitchDegrees: Float,
        aiTiltDegrees: Float,
        visibleSide: String,
        sphereCenter: NormalizedPoint,
        sphereRadiusX: Float,
        sphereRadiusY: Float,
        sidePlaneCenter: NormalizedPoint,
        sidePlaneRadiusX: Float,
        sidePlaneRadiusY: Float,
        pts: Map<String, NormalizedPoint>,
        rawSteps: List<DrawingStep>,
        imageAspectRatio: Float
    ): PortraitAnalysisResult {
        fun pt(key: String, fallback: NormalizedPoint): NormalizedPoint =
            (pts[key] ?: fallback).clamped()

        val topOfHead = pt("topOfHead", NormalizedPoint(sphereCenter.x, (sphereCenter.y - sphereRadiusY).coerceAtLeast(0.05f)))
        val hairline = pt("hairlineCenter", NormalizedPoint(sphereCenter.x, sphereCenter.y - sphereRadiusY * 0.65f))
        val glabella = pt("glabella", NormalizedPoint(sphereCenter.x, sphereCenter.y - sphereRadiusY * 0.05f))

        val leftEyeInner = pt("leftEyeInner", NormalizedPoint(glabella.x - sphereRadiusX * 0.18f, glabella.y + sphereRadiusY * 0.14f))
        val leftEyeCenter = pt("leftEyeCenter", NormalizedPoint(glabella.x - sphereRadiusX * 0.36f, glabella.y + sphereRadiusY * 0.14f))
        val leftEyeOuter = pt("leftEyeOuter", NormalizedPoint(glabella.x - sphereRadiusX * 0.54f, glabella.y + sphereRadiusY * 0.14f))

        val rightEyeInner = pt("rightEyeInner", NormalizedPoint(glabella.x + sphereRadiusX * 0.18f, glabella.y + sphereRadiusY * 0.14f))
        val rightEyeCenter = pt("rightEyeCenter", NormalizedPoint(glabella.x + sphereRadiusX * 0.36f, glabella.y + sphereRadiusY * 0.14f))
        val rightEyeOuter = pt("rightEyeOuter", NormalizedPoint(glabella.x + sphereRadiusX * 0.54f, glabella.y + sphereRadiusY * 0.14f))

        val leftBrowInner = pt("leftBrowInner", NormalizedPoint(leftEyeInner.x, glabella.y))
        val leftBrowArch = pt("leftBrowArch", NormalizedPoint(leftEyeCenter.x, glabella.y - sphereRadiusY * 0.06f))
        val leftBrowOuter = pt("leftBrowOuter", NormalizedPoint(leftEyeOuter.x, glabella.y + sphereRadiusY * 0.02f))

        val rightBrowInner = pt("rightBrowInner", NormalizedPoint(rightEyeInner.x, glabella.y))
        val rightBrowArch = pt("rightBrowArch", NormalizedPoint(rightEyeCenter.x, glabella.y - sphereRadiusY * 0.06f))
        val rightBrowOuter = pt("rightBrowOuter", NormalizedPoint(rightEyeOuter.x, glabella.y + sphereRadiusY * 0.02f))

        val noseBridge = pt("noseBridge", NormalizedPoint(glabella.x, (leftEyeInner.y + rightEyeInner.y) * 0.5f))
        val noseTip = pt("noseTip", NormalizedPoint(glabella.x, glabella.y + sphereRadiusY * 0.65f))
        val noseBase = pt("noseBaseCenter", NormalizedPoint(glabella.x, noseTip.y + sphereRadiusY * 0.12f))
        val noseLeftWing = pt("noseLeftWing", NormalizedPoint(noseBase.x - sphereRadiusX * 0.22f, noseBase.y - sphereRadiusY * 0.04f))
        val noseRightWing = pt("noseRightWing", NormalizedPoint(noseBase.x + sphereRadiusX * 0.22f, noseBase.y - sphereRadiusY * 0.04f))

        val mouthLeft = pt("mouthLeftCorner", NormalizedPoint(leftEyeCenter.x, noseBase.y + sphereRadiusY * 0.36f))
        val mouthRight = pt("mouthRightCorner", NormalizedPoint(rightEyeCenter.x, noseBase.y + sphereRadiusY * 0.36f))
        val upperLip = pt("upperLipCenter", NormalizedPoint((mouthLeft.x + mouthRight.x) * 0.5f, noseBase.y + sphereRadiusY * 0.28f))
        val lowerLip = pt("lowerLipCenter", NormalizedPoint((mouthLeft.x + mouthRight.x) * 0.5f, noseBase.y + sphereRadiusY * 0.44f))

        val chinTip = pt("chinTip", NormalizedPoint(noseBase.x, noseBase.y + sphereRadiusY * 0.85f))

        val leftCheek = pt("leftCheekbone", NormalizedPoint(sphereCenter.x - sphereRadiusX * 0.85f, noseBridge.y + sphereRadiusY * 0.28f))
        val rightCheek = pt("rightCheekbone", NormalizedPoint(sphereCenter.x + sphereRadiusX * 0.85f, noseBridge.y + sphereRadiusY * 0.28f))
        val leftJaw = pt("leftJawCorner", NormalizedPoint(sphereCenter.x - sphereRadiusX * 0.72f, mouthLeft.y + sphereRadiusY * 0.14f))
        val rightJaw = pt("rightJawCorner", NormalizedPoint(sphereCenter.x + sphereRadiusX * 0.72f, mouthRight.y + sphereRadiusY * 0.14f))

        val earTop = pt("earTop", NormalizedPoint(sidePlaneCenter.x, glabella.y + sphereRadiusY * 0.08f))
        val earBottom = pt("earBottom", NormalizedPoint(sidePlaneCenter.x, noseBase.y + sphereRadiusY * 0.04f))

        // Aspect-corrected eye-line tilt angle & orthonormal head frame (in normalized aspect space)
        val dxEyes = (rightEyeCenter.x - leftEyeCenter.x) * imageAspectRatio
        val dyEyes = (rightEyeCenter.y - leftEyeCenter.y)
        val computedTiltRad = if (abs(dxEyes) > 0.01f) atan2(dyEyes, dxEyes) else Math.toRadians(aiTiltDegrees.toDouble()).toFloat()
        val computedTiltDeg = Math.toDegrees(computedTiltRad.toDouble()).toFloat().coerceIn(-35f, 35f)

        val cosA = cos(computedTiltRad)
        val sinA = sin(computedTiltRad)
        // Unit axis along face centerline downward in aspect-scaled coordinates (x*ar, y)
        val vxA = -sinA
        val vyA = cosA

        // Project any point onto the straight tilted centerline anchored at glabella (prevents crooked bands)
        fun projectOntoCenterAxis(p: NormalizedPoint): NormalizedPoint {
            val relX = (p.x - glabella.x) * imageAspectRatio
            val relY = p.y - glabella.y
            val t = relX * vxA + relY * vyA
            return NormalizedPoint(
                x = glabella.x + (t * vxA) / imageAspectRatio,
                y = glabella.y + t * vyA
            ).clamped()
        }

        // Helper to build strictly parallel tilted horizontal Loomis band lines centered on the head axis
        val halfSpanAspect = (sphereRadiusX * imageAspectRatio * 1.18f).coerceIn(0.10f, 0.45f)
        fun tiltedLine(anchor: NormalizedPoint, spanAspect: Float, label: String): LineSegment {
            val centeredAnchor = if (abs(yawDegrees) < 15f) projectOntoCenterAxis(anchor) else anchor
            val dxNorm = (spanAspect * cosA) / imageAspectRatio
            val dyNorm = spanAspect * sinA
            return LineSegment(
                start = NormalizedPoint(centeredAnchor.x - dxNorm, centeredAnchor.y - dyNorm).clamped(),
                end = NormalizedPoint(centeredAnchor.x + dxNorm, centeredAnchor.y + dyNorm).clamped(),
                labelAr = label
            )
        }

        val hairlineLine = tiltedLine(hairline, halfSpanAspect * 0.94f, "خط منبت الشعر")
        val browLine = tiltedLine(glabella, halfSpanAspect * 1.04f, "خط الحاجب")
        val noseBaseLine = tiltedLine(noseBase, halfSpanAspect * 0.96f, "قاعدة الأنف")
        val chinLine = tiltedLine(chinTip, halfSpanAspect * 0.80f, "خط الذقن")

        val centerAxis = if (abs(yawDegrees) < 12f) {
            // Crisp straight tilted meridian from top of skull to chin in front view
            listOf(
                projectOntoCenterAxis(topOfHead),
                projectOntoCenterAxis(hairline),
                glabella,
                projectOntoCenterAxis(noseBase),
                projectOntoCenterAxis(chinTip)
            )
        } else {
            listOf(topOfHead, hairline, glabella, noseBridge, noseTip, upperLip, lowerLip, chinTip)
        }
        val jawline = listOf(leftCheek, leftJaw, chinTip, rightJaw, rightCheek)

        val loomis = LoomisGeometry(
            sphereCenter = sphereCenter.clamped(),
            sphereRadiusX = sphereRadiusX.coerceIn(0.08f, 0.42f),
            sphereRadiusY = sphereRadiusY.coerceIn(0.08f, 0.42f),
            sidePlaneCenter = sidePlaneCenter.clamped(),
            sidePlaneRadiusX = sidePlaneRadiusX.coerceIn(0.03f, 0.28f),
            sidePlaneRadiusY = sidePlaneRadiusY.coerceIn(0.05f, 0.30f),
            visibleSide = visibleSide,
            hairlineLine = hairlineLine,
            browLine = browLine,
            noseBaseLine = noseBaseLine,
            chinLine = chinLine,
            centerAxisPoints = centerAxis,
            jawlinePoints = jawline,
            earTop = earTop,
            earBottom = earBottom
        )

        // Build landmark list with descriptive Arabic notes
        val allLandmarks = listOf(
            LandmarkPoint("topOfHead", "قمة الجمجمة", LandmarkCategory.CRANIUM, topOfHead, "أعلى نقطة في الكرة القحفية لقياس الطول الكلي للرأس."),
            LandmarkPoint("hairlineCenter", "منبت الشعر", LandmarkCategory.CRANIUM, hairline, "بداية الثلث العلوي للوجه على المحور المركزي."),
            LandmarkPoint("glabella", "القطب (بين الحاجبين)", LandmarkCategory.CRANIUM, glabella, "تقاطع خط الحاجب مع المحور المركزي ومفتاح التناظر."),
            LandmarkPoint("leftEyeOuter", "الزاوية الخارجية للعين اليسرى", LandmarkCategory.EYES, leftEyeOuter, "تحدد نهاية قوس الحاجب وبداية الصدغ الأيسر."),
            LandmarkPoint("leftEyeCenter", "مركز العين اليسرى", LandmarkCategory.EYES, leftEyeCenter, "مرجع الشاقول العمودي المحاذي لزاوية الفم اليسرى."),
            LandmarkPoint("leftEyeInner", "الزاوية الداخلية للعين اليسرى", LandmarkCategory.EYES, leftEyeInner, "تنزل منها خطوط الشاقول لتحديد جناح الأنف الأيسر."),
            LandmarkPoint("rightEyeInner", "الزاوية الداخلية للعين اليمنى", LandmarkCategory.EYES, rightEyeInner, "تنزل منها خطوط الشاقول لتحديد جناح الأنف الأيمن."),
            LandmarkPoint("rightEyeCenter", "مركز العين اليمنى", LandmarkCategory.EYES, rightEyeCenter, "مرجع الشاقول العمودي المحاذي لزاوية الفم اليمنى."),
            LandmarkPoint("rightEyeOuter", "الزاوية الخارجية للعين اليمنى", LandmarkCategory.EYES, rightEyeOuter, "تحدد عرض محجر العين اليمنى على القوس الأفقي."),
            LandmarkPoint("noseBridge", "جسر الأنف", LandmarkCategory.NOSE, noseBridge, "نقطة انكسار المستوى بين الجبهة وظهر الأنف."),
            LandmarkPoint("noseTip", "أرنبة الأنف", LandmarkCategory.NOSE, noseTip, "أقرب نقطة بارزة نحو المشاهد وتحدد عمق الوجه."),
            LandmarkPoint("noseBaseCenter", "قاعدة الأنف", LandmarkCategory.NOSE, noseBase, "نهاية الثلث الأوسط للوجه ومستوى أسفل الأذن."),
            LandmarkPoint("noseLeftWing", "جناح الأنف الأيسر", LandmarkCategory.NOSE, noseLeftWing, "يتماشى غالباً مع الزاوية الداخلية للعين اليسرى."),
            LandmarkPoint("noseRightWing", "جناح الأنف الأيمن", LandmarkCategory.NOSE, noseRightWing, "يتماشى غالباً مع الزاوية الداخلية للعين اليمنى."),
            LandmarkPoint("mouthLeftCorner", "زاوية الفم اليسرى", LandmarkCategory.MOUTH, mouthLeft, "تقع تقريباً على الشاقول النازل من بؤبؤ العين اليسرى."),
            LandmarkPoint("mouthRightCorner", "زاوية الفم اليمنى", LandmarkCategory.MOUTH, mouthRight, "تقع تقريباً على الشاقول النازل من بؤبؤ العين اليمنى."),
            LandmarkPoint("upperLipCenter", "قوس الشفة العليا", LandmarkCategory.MOUTH, upperLip, "يقع تقريباً عند الثلث الأول من المسافة بين الأنف والذقن."),
            LandmarkPoint("lowerLipCenter", "أسفل الشفة السفلى", LandmarkCategory.MOUTH, lowerLip, "يحدد ظل الشفة السفلى وبداية منحنى الذقن."),
            LandmarkPoint("chinTip", "طرف الذقن", LandmarkCategory.CONTOUR, chinTip, "نهاية الثلث السفلي للوجه ونقطة تلاقي خطي الفك."),
            LandmarkPoint("leftJawCorner", "زاوية الفك اليسرى", LandmarkCategory.CONTOUR, leftJaw, "نقطة انكسار الفك السفلي عند مستوى الفم تقريباً."),
            LandmarkPoint("rightJawCorner", "زاوية الفك اليمنى", LandmarkCategory.CONTOUR, rightJaw, "نقطة انكسار الفك السفلي المقابلة لزاوية الفم."),
            LandmarkPoint("leftCheekbone", "عظمة الوجنة اليسرى", LandmarkCategory.CONTOUR, leftCheek, "تحدد أعرض نقطة في منتصف الوجه وبداية انحدار الخد."),
            LandmarkPoint("rightCheekbone", "عظمة الوجنة اليمنى", LandmarkCategory.CONTOUR, rightCheek, "تحدد الكتلة الوجنية اليمنى واتجاه الإضاءة."),
            LandmarkPoint("earTop", "أعلى الأذن", LandmarkCategory.CONTOUR, earTop, "يتوازى مع خط الحاجب في الوضعية المستقيمة."),
            LandmarkPoint("earBottom", "شحمة الأذن", LandmarkCategory.CONTOUR, earBottom, "تتوازى مع خط قاعدة الأنف.")
        )

        val leftEyeSpan = hypot((leftEyeInner.x - leftEyeOuter.x) * imageAspectRatio, leftEyeInner.y - leftEyeOuter.y).coerceAtLeast(0.03f)
        val rightEyeSpan = hypot((rightEyeOuter.x - rightEyeInner.x) * imageAspectRatio, rightEyeOuter.y - rightEyeInner.y).coerceAtLeast(0.03f)
        val leftEyeUpperLid = pt("leftEyeUpperLid", NormalizedPoint(leftEyeCenter.x, leftEyeCenter.y - leftEyeSpan * 0.22f))
        val leftEyeLowerLid = pt("leftEyeLowerLid", NormalizedPoint(leftEyeCenter.x, leftEyeCenter.y + leftEyeSpan * 0.20f))
        val rightEyeUpperLid = pt("rightEyeUpperLid", NormalizedPoint(rightEyeCenter.x, rightEyeCenter.y - rightEyeSpan * 0.22f))
        val rightEyeLowerLid = pt("rightEyeLowerLid", NormalizedPoint(rightEyeCenter.x, rightEyeCenter.y + rightEyeSpan * 0.20f))
        val leftBrowBottom = pt("leftBrowBottom", NormalizedPoint(leftBrowArch.x, leftBrowArch.y + leftEyeSpan * 0.14f))
        val rightBrowBottom = pt("rightBrowBottom", NormalizedPoint(rightBrowArch.x, rightBrowArch.y + rightEyeSpan * 0.14f))
        val mouthCenterLine = pt("mouthCenterLine", NormalizedPoint((upperLip.x + lowerLip.x) * 0.5f, (upperLip.y + lowerLip.y) * 0.5f))
        val leftFaceEdgeAtEye = pt("leftFaceEdgeAtEye", NormalizedPoint(leftCheek.x, leftEyeOuter.y))
        val rightFaceEdgeAtEye = pt("rightFaceEdgeAtEye", NormalizedPoint(rightCheek.x, rightEyeOuter.y))
        val leftFaceEdgeAtNose = pt("leftFaceEdgeAtNose", NormalizedPoint(leftCheek.x, noseLeftWing.y))
        val rightFaceEdgeAtNose = pt("rightFaceEdgeAtNose", NormalizedPoint(rightCheek.x, noseRightWing.y))
        val leftFaceEdgeAtMouth = pt("leftFaceEdgeAtMouth", NormalizedPoint(leftJaw.x, mouthLeft.y))
        val rightFaceEdgeAtMouth = pt("rightFaceEdgeAtMouth", NormalizedPoint(rightJaw.x, mouthRight.y))

        val canonicalMap = allLandmarks.associate { it.id to it.point } + mapOf(
            "leftBrowInner" to leftBrowInner,
            "leftBrowArch" to leftBrowArch,
            "leftBrowOuter" to leftBrowOuter,
            "rightBrowInner" to rightBrowInner,
            "rightBrowArch" to rightBrowArch,
            "rightBrowOuter" to rightBrowOuter,
            "leftEyeUpperLid" to leftEyeUpperLid,
            "leftEyeLowerLid" to leftEyeLowerLid,
            "rightEyeUpperLid" to rightEyeUpperLid,
            "rightEyeLowerLid" to rightEyeLowerLid,
            "leftBrowBottom" to leftBrowBottom,
            "rightBrowBottom" to rightBrowBottom,
            "mouthCenterLine" to mouthCenterLine,
            "leftFaceEdgeAtEye" to leftFaceEdgeAtEye,
            "rightFaceEdgeAtEye" to rightFaceEdgeAtEye,
            "leftFaceEdgeAtNose" to leftFaceEdgeAtNose,
            "rightFaceEdgeAtNose" to rightFaceEdgeAtNose,
            "leftFaceEdgeAtMouth" to leftFaceEdgeAtMouth,
            "rightFaceEdgeAtMouth" to rightFaceEdgeAtMouth
        )

        // Build Reilly rhythmic abstraction curves from exact landmarks
        val reillyRhythms = buildReillyCurves(
            hairline, glabella,
            leftBrowOuter, leftBrowArch, leftBrowInner,
            rightBrowInner, rightBrowArch, rightBrowOuter,
            noseBridge, noseLeftWing, noseTip, noseRightWing, noseBase,
            leftCheek, rightCheek, mouthLeft, upperLip, mouthRight, lowerLip,
            leftJaw, rightJaw, chinTip
        )

        // Build Asaro geometric planes from exact landmarks
        val asaroPlanes = buildAsaroPlanes(
            hairline, glabella,
            leftBrowOuter, leftBrowArch, rightBrowArch, rightBrowOuter,
            leftEyeOuter, rightEyeOuter,
            noseBridge, noseTip, noseBase, noseLeftWing, noseRightWing,
            leftCheek, rightCheek, mouthLeft, mouthRight, upperLip, lowerLip,
            leftJaw, rightJaw, chinTip, lightingDirectionAr, yawDegrees
        )

        // Build vertical sight-size plumb lines
        val plumbLines = listOf(
            LineSegment(
                start = NormalizedPoint(leftEyeCenter.x, (leftBrowArch.y - 0.04f).coerceAtLeast(0.04f)),
                end = NormalizedPoint(leftEyeCenter.x, (chinTip.y + 0.02f).coerceAtMost(0.96f)),
                labelAr = "شاقول البؤبؤ الأيسر"
            ),
            LineSegment(
                start = NormalizedPoint(rightEyeCenter.x, (rightBrowArch.y - 0.04f).coerceAtLeast(0.04f)),
                end = NormalizedPoint(rightEyeCenter.x, (chinTip.y + 0.02f).coerceAtMost(0.96f)),
                labelAr = "شاقول البؤبؤ الأيمن"
            ),
            LineSegment(
                start = NormalizedPoint(leftEyeInner.x, leftEyeInner.y),
                end = NormalizedPoint(leftEyeInner.x, noseBase.y + 0.04f),
                labelAr = "محاذاة الأنف اليسرى"
            ),
            LineSegment(
                start = NormalizedPoint(rightEyeInner.x, rightEyeInner.y),
                end = NormalizedPoint(rightEyeInner.x, noseBase.y + 0.04f),
                labelAr = "محاذاة الأنف اليمنى"
            )
        )

        // Compute exact mathematical facial measurements from normalized coordinates
        fun dist(a: NormalizedPoint, b: NormalizedPoint): Float {
            val dx = (b.x - a.x) * imageAspectRatio
            val dy = (b.y - a.y)
            return hypot(dx, dy)
        }

        val upperThird = dist(hairline, glabella).coerceAtLeast(0.01f)
        val middleThird = dist(glabella, noseBase).coerceAtLeast(0.01f)
        val lowerThird = dist(noseBase, chinTip).coerceAtLeast(0.01f)
        val totalFaceHeight = upperThird + middleThird + lowerThird

        val upperPct = (upperThird / totalFaceHeight) * 100f
        val middlePct = (middleThird / totalFaceHeight) * 100f
        val lowerPct = (lowerThird / totalFaceHeight) * 100f
        val thirdsData = FacialThirdsData(upperPct, middlePct, lowerPct)

        val leftEyeW = dist(leftEyeOuter, leftEyeInner).coerceAtLeast(0.01f)
        val rightEyeW = dist(rightEyeInner, rightEyeOuter).coerceAtLeast(0.01f)
        val avgEyeW = (leftEyeW + rightEyeW) * 0.5f
        val interOcularDist = dist(leftEyeInner, rightEyeInner)
        val interOcularEyeUnits = interOcularDist / avgEyeW

        val noseWidth = dist(noseLeftWing, noseRightWing)
        val noseToInterOcular = noseWidth / interOcularDist.coerceAtLeast(0.01f)

        val mouthWidth = dist(mouthLeft, mouthRight)
        val interPupilDist = dist(leftEyeCenter, rightEyeCenter).coerceAtLeast(0.01f)
        val mouthToPupilRatio = mouthWidth / interPupilDist

        val totalHeadHeight = dist(topOfHead, chinTip).coerceAtLeast(0.05f)
        val cheekWidth = dist(leftCheek, rightCheek).coerceAtLeast(0.05f)
        val headWidthToHeight = cheekWidth / totalHeadHeight

        val thirdsDeviation = (abs(upperPct - 33.3f) + abs(middlePct - 33.3f) + abs(lowerPct - 33.3f)) / 3f
        val thirdsBalance = (1f - (thirdsDeviation / 20f)).coerceIn(0.25f, 1f)

        val measurements = listOf(
            ProportionMeasurement(
                titleAr = "توازن الأثلاث الكلاسيكية",
                measuredValue = String.format(Locale.US, "%.0f%% / %.0f%% / %.0f%%", upperPct, middlePct, lowerPct),
                idealReference = "33% / 33% / 33%",
                explanationAr = "نسبة الجبهة إلى الأنف إلى الجزء السفلي من الذقن؛ استخدم هذه النسب الفعلية عند تقسيم المحور العمودي.",
                balanceScore = thirdsBalance
            ),
            ProportionMeasurement(
                titleAr = "المسافة بين العينين (وحدة العين)",
                measuredValue = String.format(Locale.US, "%.2f عرض عين", interOcularEyeUnits),
                idealReference = "1.00 عرض عين",
                explanationAr = "قِس عرض العين الواحدة ثم انقلها بين الزاويتين الداخليتين لضبط تباعد العينين بدقة.",
                balanceScore = (1f - abs(interOcularEyeUnits - 1.0f) / 0.8f).coerceIn(0.3f, 1f)
            ),
            ProportionMeasurement(
                titleAr = "نسبة عرض الأنف إلى تباعد العينين",
                measuredValue = String.format(Locale.US, "%.2f ×", noseToInterOcular),
                idealReference = "1.00 ×",
                explanationAr = "تحدد مدى اتساع جناحي الأنف مقارنة بخطي الشاقول النازلين من الزاويتين الداخليتين للعينين.",
                balanceScore = (1f - abs(noseToInterOcular - 1.0f) / 0.7f).coerceIn(0.3f, 1f)
            ),
            ProportionMeasurement(
                titleAr = "نسبة اتساع الفم إلى بؤبؤي العينين",
                measuredValue = String.format(Locale.US, "%.0f%%", mouthToPupilRatio * 100f),
                idealReference = "90% – 100%",
                explanationAr = "ارسم خطين عموديين خفيفين من مركزي البؤبؤين للأسفل لتحديد زوايا الفم دون مبالغة.",
                balanceScore = (1f - abs(mouthToPupilRatio - 0.92f) / 0.6f).coerceIn(0.3f, 1f)
            ),
            ProportionMeasurement(
                titleAr = "نسبة عرض الرأس إلى طوله",
                measuredValue = String.format(Locale.US, "1 : %.2f", 1f / headWidthToHeight.coerceAtLeast(0.2f)),
                idealReference = "1 : 1.45",
                explanationAr = "النسبة الكلية لإطار الجمجمة والوجنتين مقارنة بالارتفاع من قمة الرأس حتى الذقن.",
                balanceScore = (1f - abs((1f / headWidthToHeight) - 1.45f) / 0.8f).coerceIn(0.3f, 1f)
            ),
            ProportionMeasurement(
                titleAr = "زاوية ميل خط العينين",
                measuredValue = String.format(Locale.US, "%.1f°", computedTiltDeg),
                idealReference = "0.0° (أفقي)",
                explanationAr = "احرص على إمالة جميع الخطوط الأفقية (الحاجب، العينين، الأنف، الفم) بنفس هذه الزاوية للحفاظ على التناغم.",
                balanceScore = (1f - abs(computedTiltDeg) / 25f).coerceIn(0.35f, 1f)
            )
        )

        // Enrich steps with real centimeter cues (A4 reference scale) matching each stage
        val finalSteps = enrichStepsWithCoordinates(
            rawSteps = rawSteps,
            sphereCenter = sphereCenter,
            sphereRadiusY = sphereRadiusY,
            sidePlaneCenter = sidePlaneCenter,
            glabella = glabella,
            noseBase = noseBase,
            chinTip = chinTip,
            leftEyeCenter = leftEyeCenter,
            rightEyeCenter = rightEyeCenter,
            upperLip = upperLip,
            computedTiltDeg = computedTiltDeg,
            thirdsData = thirdsData,
            imageAspectRatio = imageAspectRatio
        )

        return PortraitAnalysisResult(
            poseLabelAr = poseLabelAr,
            faceShapeAr = faceShapeAr,
            lightingDirectionAr = lightingDirectionAr,
            simplificationSummaryAr = simplificationSummaryAr,
            yawDegrees = yawDegrees,
            pitchDegrees = pitchDegrees,
            tiltDegrees = computedTiltDeg,
            imageAspectRatio = imageAspectRatio,
            loomis = loomis,
            landmarks = allLandmarks,
            landmarkMap = canonicalMap,
            reillyRhythms = reillyRhythms,
            asaroPlanes = asaroPlanes,
            plumbLines = plumbLines,
            thirdsData = thirdsData,
            measurements = measurements,
            steps = finalSteps
        )
    }

    private fun buildReillyCurves(
        hairline: NormalizedPoint,
        glabella: NormalizedPoint,
        leftBrowOuter: NormalizedPoint,
        leftBrowArch: NormalizedPoint,
        leftBrowInner: NormalizedPoint,
        rightBrowInner: NormalizedPoint,
        rightBrowArch: NormalizedPoint,
        rightBrowOuter: NormalizedPoint,
        noseBridge: NormalizedPoint,
        noseLeftWing: NormalizedPoint,
        noseTip: NormalizedPoint,
        noseRightWing: NormalizedPoint,
        noseBase: NormalizedPoint,
        leftCheek: NormalizedPoint,
        rightCheek: NormalizedPoint,
        mouthLeft: NormalizedPoint,
        upperLip: NormalizedPoint,
        mouthRight: NormalizedPoint,
        lowerLip: NormalizedPoint,
        leftJaw: NormalizedPoint,
        rightJaw: NormalizedPoint,
        chinTip: NormalizedPoint
    ): List<ReillyRhythmCurve> {
        val leftBrowNose = ReillyRhythmCurve(
            nameAr = "إيقاع الحاجب الأيسر والأنف",
            points = listOf(leftBrowOuter, leftBrowArch, leftBrowInner, noseBridge, noseLeftWing, noseTip),
            isPrimary = true
        )
        val rightBrowNose = ReillyRhythmCurve(
            nameAr = "إيقاع الحاجب الأيمن والأنف",
            points = listOf(rightBrowOuter, rightBrowArch, rightBrowInner, noseBridge, noseRightWing, noseTip),
            isPrimary = true
        )
        val foreheadArch = ReillyRhythmCurve(
            nameAr = "قوس الجبهة العلوي",
            points = listOf(leftBrowOuter, NormalizedPoint((leftBrowArch.x + hairline.x) * 0.5f, hairline.y + 0.02f), hairline, NormalizedPoint((rightBrowArch.x + hairline.x) * 0.5f, hairline.y + 0.02f), rightBrowOuter),
            isPrimary = false
        )
        val leftCheekRhythm = ReillyRhythmCurve(
            nameAr = "إيقاع الوجنة اليسرى إلى الفم",
            points = listOf(leftBrowOuter, leftCheek, mouthLeft, chinTip),
            isPrimary = true
        )
        val rightCheekRhythm = ReillyRhythmCurve(
            nameAr = "إيقاع الوجنة اليمنى إلى الفم",
            points = listOf(rightBrowOuter, rightCheek, mouthRight, chinTip),
            isPrimary = true
        )
        val muzzleLeft = ReillyRhythmCurve(
            nameAr = "إيقاع خط الابتسامة الأيسر",
            points = listOf(noseLeftWing, mouthLeft, lowerLip, chinTip),
            isPrimary = false
        )
        val muzzleRight = ReillyRhythmCurve(
            nameAr = "إيقاع خط الابتسامة الأيمن",
            points = listOf(noseRightWing, mouthRight, lowerLip, chinTip),
            isPrimary = false
        )
        val lipBow = ReillyRhythmCurve(
            nameAr = "إيقاع الشفتين",
            points = listOf(mouthLeft, upperLip, mouthRight),
            isPrimary = true
        )
        val jawSweep = ReillyRhythmCurve(
            nameAr = "انسيابية الفك والذقن",
            points = listOf(leftCheek, leftJaw, chinTip, rightJaw, rightCheek),
            isPrimary = true
        )
        return listOf(
            leftBrowNose, rightBrowNose, foreheadArch,
            leftCheekRhythm, rightCheekRhythm,
            muzzleLeft, muzzleRight, lipBow, jawSweep
        )
    }

    private fun buildAsaroPlanes(
        hairline: NormalizedPoint,
        glabella: NormalizedPoint,
        leftBrowOuter: NormalizedPoint,
        leftBrowArch: NormalizedPoint,
        rightBrowArch: NormalizedPoint,
        rightBrowOuter: NormalizedPoint,
        leftEyeOuter: NormalizedPoint,
        rightEyeOuter: NormalizedPoint,
        noseBridge: NormalizedPoint,
        noseTip: NormalizedPoint,
        noseBase: NormalizedPoint,
        noseLeftWing: NormalizedPoint,
        noseRightWing: NormalizedPoint,
        leftCheek: NormalizedPoint,
        rightCheek: NormalizedPoint,
        mouthLeft: NormalizedPoint,
        mouthRight: NormalizedPoint,
        upperLip: NormalizedPoint,
        lowerLip: NormalizedPoint,
        leftJaw: NormalizedPoint,
        rightJaw: NormalizedPoint,
        chinTip: NormalizedPoint,
        lightingDirectionAr: String,
        yawDegrees: Float
    ): List<AsaroPlaneFacet> {
        val lightFromLeft = lightingDirectionAr.contains("يسار") || (!lightingDirectionAr.contains("يمين") && yawDegrees < 0)
        val leftSideShade = if (lightFromLeft) PlaneShade.LIGHT else PlaneShade.SHADOW
        val rightSideShade = if (lightFromLeft) PlaneShade.SHADOW else PlaneShade.LIGHT

        val foreheadLeftTop = NormalizedPoint((hairline.x + leftBrowArch.x) * 0.5f, hairline.y + 0.015f)
        val foreheadRightTop = NormalizedPoint((hairline.x + rightBrowArch.x) * 0.5f, hairline.y + 0.015f)

        return listOf(
            AsaroPlaneFacet(
                nameAr = "مستوى الجبهة المركزي",
                vertices = listOf(foreheadLeftTop, hairline, foreheadRightTop, rightBrowArch, glabella, leftBrowArch),
                shade = PlaneShade.LIGHT
            ),
            AsaroPlaneFacet(
                nameAr = "صدغ الجبهة الأيسر",
                vertices = listOf(foreheadLeftTop, leftBrowArch, leftBrowOuter, leftCheek),
                shade = leftSideShade
            ),
            AsaroPlaneFacet(
                nameAr = "صدغ الجبهة الأيمن",
                vertices = listOf(foreheadRightTop, rightBrowOuter, rightCheek, rightBrowArch),
                shade = rightSideShade
            ),
            AsaroPlaneFacet(
                nameAr = "ظهر الأنف",
                vertices = listOf(glabella, noseBridge, noseTip),
                shade = PlaneShade.LIGHT
            ),
            AsaroPlaneFacet(
                nameAr = "جانب الأنف الأيسر",
                vertices = listOf(noseBridge, noseLeftWing, noseTip),
                shade = leftSideShade
            ),
            AsaroPlaneFacet(
                nameAr = "جانب الأنف الأيمن",
                vertices = listOf(noseBridge, noseTip, noseRightWing),
                shade = rightSideShade
            ),
            AsaroPlaneFacet(
                nameAr = "قاعدة الأنف السفلية",
                vertices = listOf(noseLeftWing, noseTip, noseRightWing, noseBase),
                shade = PlaneShade.SHADOW
            ),
            AsaroPlaneFacet(
                nameAr = "مستوى الوجنة اليسرى",
                vertices = listOf(leftEyeOuter, leftCheek, leftJaw, mouthLeft, noseLeftWing),
                shade = if (lightFromLeft) PlaneShade.LIGHT else PlaneShade.MIDTONE
            ),
            AsaroPlaneFacet(
                nameAr = "مستوى الوجنة اليمنى",
                vertices = listOf(rightEyeOuter, noseRightWing, mouthRight, rightJaw, rightCheek),
                shade = if (lightFromLeft) PlaneShade.MIDTONE else PlaneShade.LIGHT
            ),
            AsaroPlaneFacet(
                nameAr = "اسطوانة الشفة العليا",
                vertices = listOf(noseLeftWing, noseBase, noseRightWing, mouthRight, upperLip, mouthLeft),
                shade = PlaneShade.MIDTONE
            ),
            AsaroPlaneFacet(
                nameAr = "كتلة الذقن السفلية",
                vertices = listOf(mouthLeft, lowerLip, mouthRight, rightJaw, chinTip, leftJaw),
                shade = PlaneShade.SHADOW
            )
        )
    }

    private fun enrichStepsWithCoordinates(
        rawSteps: List<DrawingStep>,
        sphereCenter: NormalizedPoint,
        sphereRadiusY: Float,
        sidePlaneCenter: NormalizedPoint,
        glabella: NormalizedPoint,
        noseBase: NormalizedPoint,
        chinTip: NormalizedPoint,
        leftEyeCenter: NormalizedPoint,
        rightEyeCenter: NormalizedPoint,
        upperLip: NormalizedPoint,
        computedTiltDeg: Float,
        thirdsData: FacialThirdsData,
        imageAspectRatio: Float
    ): List<DrawingStep> {
        val ar = imageAspectRatio.coerceIn(0.35f, 2.8f)
        val fitH = kotlin.math.min(27.7f, 19.0f / ar)
        val fitW = fitH * ar
        fun cmPt(p: NormalizedPoint): String =
            String.format(Locale.US, "(%.1f , %.1f سم)", p.x * fitW, p.y * fitH)
        val sphereDiameterCm = sphereRadiusY * 2f * fitH
        val eyeGapCm = hypot((rightEyeCenter.x - leftEyeCenter.x) * fitW, (rightEyeCenter.y - leftEyeCenter.y) * fitH)

        val stageCoordinateCues = mapOf(
            1 to "مركز الكرة ${cmPt(sphereCenter)} | قطر الدائرة ${String.format(Locale.US, "%.1f سم", sphereDiameterCm)}",
            2 to "المستوى الجانبي ${cmPt(sidePlaneCenter)} | ميل ${String.format(Locale.US, "%.1f°", computedTiltDeg)}",
            3 to "الأثلاث: ${String.format(Locale.US, "%.0f%% / %.0f%% / %.0f%%", thirdsData.upperPercent, thirdsData.middlePercent, thirdsData.lowerPercent)}",
            4 to "طرف الذقن ${cmPt(chinTip)}",
            5 to "البعد بين البؤبؤين ${String.format(Locale.US, "%.1f سم", eyeGapCm)} | ${cmPt(leftEyeCenter)} و ${cmPt(rightEyeCenter)}",
            6 to "قاعدة الأنف ${cmPt(noseBase)} | الفم ${cmPt(upperLip)}",
            7 to "القطب ${cmPt(glabella)} ← تظليل المستويات واللمسات الأخيرة"
        )

        if (rawSteps.size >= 5) {
            return rawSteps.sortedBy { it.stepNumber }.mapIndexed { index, step ->
                val stage = (index + 1).coerceIn(1, 7)
                step.copy(
                    stepNumber = index + 1,
                    visualStage = stage,
                    coordinateCue = stageCoordinateCues[stage] ?: step.coordinateCue
                )
            }
        }

        // Fallback structured 7-step classical sequence using actual analyzed coordinates if model returned fewer steps
        return listOf(
            DrawingStep(1, "رسم الكرة القحفية (لوميس)", "ابدأ برسم دائرة خفيفة تمثل كتلة الجمجمة الأساسية حول المركز المحدد.", "حافظ على خفة ضغط القلم لأنها خطوط تأسيسية.", stageCoordinateCues[1]!!, 1),
            DrawingStep(2, "قص المستوى الجانبي والمحور", "ارسم البيضاوي الجانبي عند الصدغ ثم حدد المحور العمودي المنحني لتوجيه اتجاه الوجه.", "هذا القطع يحدد فوراً مدى التفاف الرأس يميناً أو يساراً.", stageCoordinateCues[2]!!, 2),
            DrawingStep(3, "تقسيم الأثلاث الأفقية", "ارسم خطوط منبت الشعر والحاجب وقاعدة الأنف والذقن بنفس زاوية ميل العينين.", "راقب التناسب الفعلي للأثلاث لتجنب استطالة الوجه.", stageCoordinateCues[3]!!, 3),
            DrawingStep(4, "إسقاط الفك والأذن", "مدّ خط الفك من منتصف المستوى الجانبي نزولاً إلى زاوية الفك ثم إلى طرف الذقن، وضع الأذن بين الحاجب والأنف.", "لاحظ انكسار الفك الحاد قبل الوصول للذقن.", stageCoordinateCues[4]!!, 4),
            DrawingStep(5, "تموضع محجر العينين والحاجبين", "حدّد مواقع العينين باستخدام وحدة عرض العين مع الحفاظ على المسافة بينهما.", "ارسم قوس الحاجب ككتلة هندسية قبل رسم تفاصيل الجفن.", stageCoordinateCues[5]!!, 5),
            DrawingStep(6, "بناء الأنف والفم بالمحاذاة", "بسّط الأنف إلى شبه منحرف ثلاثي الأبعاد، واضبط زوايا الفم بمحاذاة الشاقول النازل من البؤبؤين.", "الشفة العليا أدكن قليلاً لأنها تميل بعيداً عن الضوء.", stageCoordinateCues[6]!!, 6),
            DrawingStep(7, "توحيد المستويات والتظليل", "افصل مناطق النور عن الظل وفق مستويات أسارو، ثم عزّز خطوط المحيط وأضف التظليل المتدرج.", "ابدأ بتظليل الظلال الأساسية ككتلة واحدة قبل التفاصيل الدقيقة.", stageCoordinateCues[7]!!, 7)
        )
    }
}
