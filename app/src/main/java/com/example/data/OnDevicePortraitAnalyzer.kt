package com.example.data

import android.graphics.Bitmap
import android.graphics.PointF
import com.example.model.DrawingStep
import com.example.model.NormalizedPoint
import com.example.model.PortraitAnalysisResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 100% on-device portrait geometry analyzer powered by Google ML Kit Face Detection.
 * Works completely offline with zero Firebase, App Check, or API key requirements.
 */
class OnDevicePortraitAnalyzer {

    private val detectorOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .setMinFaceSize(0.10f)
        .build()

    suspend fun analyze(bitmap: Bitmap): PortraitAnalysisResult {
        val faces = detectFaces(bitmap)
        val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
            ?: throw IllegalArgumentException(
                "لم يتم العثور على وجه واضح عبر المحرك المحلي. اختر صورة بورتريه أقرب أو استخدم دليل لوميس اليدوي."
            )

        val imgW = bitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = bitmap.height.toFloat().coerceAtLeast(1f)
        val aspectRatio = imgW / imgH

        fun norm(p: PointF): NormalizedPoint = NormalizedPoint(p.x / imgW, p.y / imgH).clamped()
        fun avgPoint(points: List<PointF>): NormalizedPoint? {
            if (points.isEmpty()) return null
            val mx = points.map { it.x }.average().toFloat()
            val my = points.map { it.y }.average().toFloat()
            return NormalizedPoint(mx / imgW, my / imgH).clamped()
        }

        val box = face.boundingBox
        val boxLeft = box.left / imgW
        val boxRight = box.right / imgW
        val boxTop = box.top / imgH
        val boxBottom = box.bottom / imgH
        val boxW = (boxRight - boxLeft).coerceAtLeast(0.08f)
        val boxH = (boxBottom - boxTop).coerceAtLeast(0.08f)
        val boxCenterX = (boxLeft + boxRight) * 0.5f

        val faceOval = face.getContour(FaceContour.FACE)?.points.orEmpty()

        // Eyes: sort contours strictly by X so "viewerLeft" ALWAYS has smaller X than "viewerRight"
        val eyeContours = listOfNotNull(
            face.getContour(FaceContour.LEFT_EYE)?.points?.takeIf { it.isNotEmpty() },
            face.getContour(FaceContour.RIGHT_EYE)?.points?.takeIf { it.isNotEmpty() }
        ).sortedBy { pts -> pts.map { it.x }.average() }

        val landmarkEyes = listOfNotNull(
            face.getLandmark(FaceLandmark.LEFT_EYE)?.position,
            face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        ).sortedBy { it.x }

        val leftEyeContour = eyeContours.getOrNull(0)
        val rightEyeContour = eyeContours.getOrNull(1)

        val leftEyeCenter = leftEyeContour?.let { avgPoint(it) }
            ?: landmarkEyes.getOrNull(0)?.let(::norm)
            ?: NormalizedPoint(boxCenterX - boxW * 0.21f, boxTop + boxH * 0.36f)
        val rightEyeCenter = rightEyeContour?.let { avgPoint(it) }
            ?: landmarkEyes.getOrNull(1)?.let(::norm)
            ?: NormalizedPoint(boxCenterX + boxW * 0.21f, boxTop + boxH * 0.36f)

        val leftEyeOuter = leftEyeContour?.minByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(leftEyeCenter.x - boxW * 0.09f, leftEyeCenter.y)
        val leftEyeInner = leftEyeContour?.maxByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(leftEyeCenter.x + boxW * 0.09f, leftEyeCenter.y)
        val leftEyeUpperLid = leftEyeContour?.minByOrNull { it.y }?.let(::norm)
            ?: NormalizedPoint(leftEyeCenter.x, leftEyeCenter.y - boxH * 0.022f)
        val leftEyeLowerLid = leftEyeContour?.maxByOrNull { it.y }?.let(::norm)
            ?: NormalizedPoint(leftEyeCenter.x, leftEyeCenter.y + boxH * 0.022f)

        val rightEyeInner = rightEyeContour?.minByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(rightEyeCenter.x - boxW * 0.09f, rightEyeCenter.y)
        val rightEyeOuter = rightEyeContour?.maxByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(rightEyeCenter.x + boxW * 0.09f, rightEyeCenter.y)
        val rightEyeUpperLid = rightEyeContour?.minByOrNull { it.y }?.let(::norm)
            ?: NormalizedPoint(rightEyeCenter.x, rightEyeCenter.y - boxH * 0.022f)
        val rightEyeLowerLid = rightEyeContour?.maxByOrNull { it.y }?.let(::norm)
            ?: NormalizedPoint(rightEyeCenter.x, rightEyeCenter.y + boxH * 0.022f)

        // Eyebrows: sort by X so viewer-left eyebrow is index 0
        val browContours = listOfNotNull(
            face.getContour(FaceContour.LEFT_EYEBROW_TOP)?.points?.takeIf { it.isNotEmpty() },
            face.getContour(FaceContour.RIGHT_EYEBROW_TOP)?.points?.takeIf { it.isNotEmpty() }
        ).sortedBy { pts -> pts.map { it.x }.average() }

        val browBottomContours = listOfNotNull(
            face.getContour(FaceContour.LEFT_EYEBROW_BOTTOM)?.points?.takeIf { it.isNotEmpty() },
            face.getContour(FaceContour.RIGHT_EYEBROW_BOTTOM)?.points?.takeIf { it.isNotEmpty() }
        ).sortedBy { pts -> pts.map { it.x }.average() }

        val leftBrowPts = browContours.getOrNull(0)
        val rightBrowPts = browContours.getOrNull(1)
        val leftBrowBotPts = browBottomContours.getOrNull(0)
        val rightBrowBotPts = browBottomContours.getOrNull(1)

        val leftBrowOuter = leftBrowPts?.minByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(leftEyeOuter.x, leftEyeCenter.y - boxH * 0.09f)
        val leftBrowInner = leftBrowPts?.maxByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(leftEyeInner.x, leftEyeCenter.y - boxH * 0.10f)
        val leftBrowArch = leftBrowPts?.minByOrNull { it.y }?.let(::norm)
            ?: NormalizedPoint(leftEyeCenter.x, min(leftBrowOuter.y, leftBrowInner.y) - boxH * 0.02f)
        val leftBrowBottom = leftBrowBotPts?.getOrNull(leftBrowBotPts.size / 2)?.let(::norm)
            ?: NormalizedPoint(leftBrowArch.x, leftBrowArch.y + boxH * 0.018f)

        val rightBrowInner = rightBrowPts?.minByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(rightEyeInner.x, rightEyeCenter.y - boxH * 0.10f)
        val rightBrowOuter = rightBrowPts?.maxByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(rightEyeOuter.x, rightEyeCenter.y - boxH * 0.09f)
        val rightBrowArch = rightBrowPts?.minByOrNull { it.y }?.let(::norm)
            ?: NormalizedPoint(rightEyeCenter.x, min(rightBrowOuter.y, rightBrowInner.y) - boxH * 0.02f)
        val rightBrowBottom = rightBrowBotPts?.getOrNull(rightBrowBotPts.size / 2)?.let(::norm)
            ?: NormalizedPoint(rightBrowArch.x, rightBrowArch.y + boxH * 0.018f)

        val glabella = NormalizedPoint(
            (leftBrowInner.x + rightBrowInner.x) * 0.5f,
            (leftBrowInner.y + rightBrowInner.y) * 0.5f
        ).clamped()

        // Nose
        val noseBridgePts = face.getContour(FaceContour.NOSE_BRIDGE)?.points.orEmpty()
        val noseBottomPts = face.getContour(FaceContour.NOSE_BOTTOM)?.points.orEmpty()
        val noseLandmark = face.getLandmark(FaceLandmark.NOSE_BASE)?.position?.let(::norm)

        val noseBridge = noseBridgePts.firstOrNull()?.let(::norm)
            ?: NormalizedPoint((leftEyeInner.x + rightEyeInner.x) * 0.5f, (leftEyeInner.y + rightEyeInner.y) * 0.5f)
        val noseTip = noseBridgePts.lastOrNull()?.let(::norm)
            ?: noseLandmark
            ?: NormalizedPoint(glabella.x, glabella.y + boxH * 0.30f)
        val noseBaseCenter = noseBottomPts.getOrNull(noseBottomPts.size / 2)?.let(::norm)
            ?: noseLandmark
            ?: NormalizedPoint(noseTip.x, noseTip.y + boxH * 0.05f)
        val noseLeftWing = noseBottomPts.minByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(noseBaseCenter.x - boxW * 0.11f, noseBaseCenter.y - boxH * 0.015f)
        val noseRightWing = noseBottomPts.maxByOrNull { it.x }?.let(::norm)
            ?: NormalizedPoint(noseBaseCenter.x + boxW * 0.11f, noseBaseCenter.y - boxH * 0.015f)

        // Mouth
        val upperLipPts = face.getContour(FaceContour.UPPER_LIP_TOP)?.points.orEmpty()
        val upperLipBottomPts = face.getContour(FaceContour.UPPER_LIP_BOTTOM)?.points.orEmpty()
        val lowerLipTopPts = face.getContour(FaceContour.LOWER_LIP_TOP)?.points.orEmpty()
        val lowerLipPts = face.getContour(FaceContour.LOWER_LIP_BOTTOM)?.points.orEmpty()
        val allLipPts = upperLipPts + lowerLipPts
        val mouthLandmarks = listOfNotNull(
            face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position,
            face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        ).sortedBy { it.x }

        val mouthLeftCorner = allLipPts.minByOrNull { it.x }?.let(::norm)
            ?: mouthLandmarks.getOrNull(0)?.let(::norm)
            ?: NormalizedPoint(leftEyeCenter.x, noseBaseCenter.y + boxH * 0.16f)
        val mouthRightCorner = allLipPts.maxByOrNull { it.x }?.let(::norm)
            ?: mouthLandmarks.getOrNull(1)?.let(::norm)
            ?: NormalizedPoint(rightEyeCenter.x, noseBaseCenter.y + boxH * 0.16f)
        val upperLipCenter = upperLipPts.getOrNull(upperLipPts.size / 2)?.let(::norm)
            ?: NormalizedPoint((mouthLeftCorner.x + mouthRightCorner.x) * 0.5f, (mouthLeftCorner.y + mouthRightCorner.y) * 0.5f - boxH * 0.025f)
        val lowerLipCenter = lowerLipPts.getOrNull(lowerLipPts.size / 2)?.let(::norm)
            ?: NormalizedPoint((mouthLeftCorner.x + mouthRightCorner.x) * 0.5f, (mouthLeftCorner.y + mouthRightCorner.y) * 0.5f + boxH * 0.04f)
        val seamUpper = upperLipBottomPts.getOrNull(upperLipBottomPts.size / 2)?.let(::norm)
        val seamLower = lowerLipTopPts.getOrNull(lowerLipTopPts.size / 2)?.let(::norm)
        val mouthCenterLine = when {
            seamUpper != null && seamLower != null -> NormalizedPoint(
                (seamUpper.x + seamLower.x) * 0.5f,
                (seamUpper.y + seamLower.y) * 0.5f
            ).clamped()
            seamUpper != null -> seamUpper
            seamLower != null -> seamLower
            else -> NormalizedPoint(
                (upperLipCenter.x + lowerLipCenter.x) * 0.5f,
                (upperLipCenter.y + lowerLipCenter.y) * 0.5f
            ).clamped()
        }

        // Real 3D Euler Angles from ML Kit
        // Note: ML Kit headEulerAngleY > 0 means head turned toward viewer's left (subject's right).
        // Invert sign so +yaw = facing viewer's right, -yaw = facing viewer's left (matching Loomis guide convention).
        val yawDegrees = (-face.headEulerAngleY).coerceIn(-75f, 75f)
        val pitchDegrees = face.headEulerAngleX.coerceIn(-40f, 40f)

        // Build exact tilted head orthonormal basis in pixel space:
        // uAxis points viewer-left -> viewer-right along the eye line
        // vAxis points perpendicular downward from forehead -> chin
        val eyeDxPx = (rightEyeCenter.x - leftEyeCenter.x) * imgW
        val eyeDyPx = (rightEyeCenter.y - leftEyeCenter.y) * imgH
        val eyeDistPx = hypot(eyeDxPx, eyeDyPx).coerceAtLeast(1f)
        val ux = eyeDxPx / eyeDistPx
        val uy = eyeDyPx / eyeDistPx
        val vx = -uy
        val vy = ux
        val computedTiltFromEyesDeg = Math.toDegrees(kotlin.math.atan2(uy.toDouble(), ux.toDouble())).toFloat()
            .coerceIn(-35f, 35f)
        val tiltDegrees = if (eyeDistPx > imgW * 0.04f) {
            computedTiltFromEyesDeg
        } else {
            (-face.headEulerAngleZ).coerceIn(-35f, 35f)
        }

        fun toPx(p: NormalizedPoint): Pair<Float, Float> = (p.x * imgW) to (p.y * imgH)
        fun fromPx(px: Float, py: Float): NormalizedPoint = NormalizedPoint(px / imgW, py / imgH).clamped()
        fun projectAlongV(from: NormalizedPoint, to: NormalizedPoint): Float {
            val (fx, fy) = toPx(from)
            val (tx, ty) = toPx(to)
            return (tx - fx) * vx + (ty - fy) * vy
        }
        fun projectAlongU(from: NormalizedPoint, to: NormalizedPoint): Float {
            val (fx, fy) = toPx(from)
            val (tx, ty) = toPx(to)
            return (tx - fx) * ux + (ty - fy) * uy
        }

        // Chin & forehead points from ML Kit Face Oval Contour (projected along tilted vAxis!)
        val (glabPxX, glabPxY) = toPx(glabella)
        val chinTip = faceOval.maxByOrNull { p ->
            (p.x - glabPxX) * vx + (p.y - glabPxY) * vy
        }?.let(::norm) ?: NormalizedPoint(noseBaseCenter.x, boxBottom)

        val foreheadTop = faceOval.minByOrNull { p ->
            (p.x - glabPxX) * vx + (p.y - glabPxY) * vy
        }?.let(::norm) ?: fromPx(glabPxX - vx * (boxH * imgH * 0.34f), glabPxY - vy * (boxH * imgH * 0.34f))

        // Cheekbones (widest face-oval points along tilted uAxis around nose-bridge/tip height)
        val noseBridgeV = projectAlongV(glabella, noseBridge)
        val noseBaseV = projectAlongV(glabella, noseBaseCenter).coerceAtLeast(eyeDistPx * 0.55f)
        val cheekBand = faceOval.filter { p ->
            val pv = (p.x - glabPxX) * vx + (p.y - glabPxY) * vy
            pv in (noseBridgeV - noseBaseV * 0.25f)..(noseBaseV + noseBaseV * 0.25f)
        }
        val leftCheekbone = (cheekBand.minByOrNull { p ->
            (p.x - glabPxX) * ux + (p.y - glabPxY) * uy
        } ?: faceOval.minByOrNull { p ->
            (p.x - glabPxX) * ux + (p.y - glabPxY) * uy
        })?.let(::norm) ?: NormalizedPoint(boxLeft, noseTip.y)

        val rightCheekbone = (cheekBand.maxByOrNull { p ->
            (p.x - glabPxX) * ux + (p.y - glabPxY) * uy
        } ?: faceOval.maxByOrNull { p ->
            (p.x - glabPxX) * ux + (p.y - glabPxY) * uy
        })?.let(::norm) ?: NormalizedPoint(boxRight, noseTip.y)

        // Jaw corners (face-oval points along lower third around mouth level)
        val lowerLipV = projectAlongV(glabella, lowerLipCenter)
        val jawBand = faceOval.filter { p ->
            val pv = (p.x - glabPxX) * vx + (p.y - glabPxY) * vy
            pv in (noseBaseV + noseBaseV * 0.15f)..(lowerLipV + noseBaseV * 0.45f)
        }
        val leftJawCorner = jawBand.minByOrNull { p ->
            (p.x - glabPxX) * ux + (p.y - glabPxY) * uy
        }?.let(::norm) ?: NormalizedPoint(leftCheekbone.x + boxW * 0.08f, mouthLeftCorner.y + boxH * 0.06f)

        val rightJawCorner = jawBand.maxByOrNull { p ->
            (p.x - glabPxX) * ux + (p.y - glabPxY) * uy
        }?.let(::norm) ?: NormalizedPoint(rightCheekbone.x - boxW * 0.08f, mouthRightCorner.y + boxH * 0.06f)

        // Actual cheek / temple / jaw face-oval edge at the exact tilted height of eyes, nose, and mouth
        fun findActualFaceEdgeAtLevel(reference: NormalizedPoint, isLeftSide: Boolean, fallback: NormalizedPoint): NormalizedPoint {
            if (faceOval.size < 6) return fallback
            val targetV = projectAlongV(glabella, reference)
            val sidePts = faceOval.map { pt ->
                val relX = pt.x - glabPxX
                val relY = pt.y - glabPxY
                Triple(pt, relX * ux + relY * uy, relX * vx + relY * vy)
            }.filter { (_, u, _) ->
                if (isLeftSide) u < -eyeDistPx * 0.25f else u > eyeDistPx * 0.25f
            }
            if (sidePts.isEmpty()) return fallback
            val bandHalf = (eyeDistPx * 0.35f).coerceAtLeast(12f)
            val nearBand = sidePts.filter { (_, _, v) -> abs(v - targetV) <= bandHalf }
            val chosen = if (nearBand.isNotEmpty()) {
                if (isLeftSide) nearBand.minByOrNull { it.second } else nearBand.maxByOrNull { it.second }
            } else {
                sidePts.minByOrNull { abs(it.third - targetV) }
            } ?: return fallback
            // Project onto the exact tilted horizontal line passing through the reference point
            val chosenU = chosen.second
            val edgePxX = glabPxX + ux * chosenU + vx * targetV
            val edgePxY = glabPxY + uy * chosenU + vy * targetV
            return fromPx(edgePxX, edgePxY)
        }

        val leftFaceEdgeAtEye = findActualFaceEdgeAtLevel(leftEyeOuter, isLeftSide = true, fallback = NormalizedPoint(leftCheekbone.x, leftEyeOuter.y))
        val rightFaceEdgeAtEye = findActualFaceEdgeAtLevel(rightEyeOuter, isLeftSide = false, fallback = NormalizedPoint(rightCheekbone.x, rightEyeOuter.y))
        val leftFaceEdgeAtNose = findActualFaceEdgeAtLevel(noseLeftWing, isLeftSide = true, fallback = NormalizedPoint(leftCheekbone.x, noseLeftWing.y))
        val rightFaceEdgeAtNose = findActualFaceEdgeAtLevel(noseRightWing, isLeftSide = false, fallback = NormalizedPoint(rightCheekbone.x, noseRightWing.y))
        val leftFaceEdgeAtMouth = findActualFaceEdgeAtLevel(mouthLeftCorner, isLeftSide = true, fallback = NormalizedPoint(leftJawCorner.x, mouthLeftCorner.y))
        val rightFaceEdgeAtMouth = findActualFaceEdgeAtLevel(mouthRightCorner, isLeftSide = false, fallback = NormalizedPoint(rightJawCorner.x, mouthRightCorner.y))

        // Classical Andrew Loomis Cranial Sphere tightly fitted in the tilted head frame:
        // - Middle third = brow (glabella) to nose base along vAxis
        // - Face width = left cheekbone to right cheekbone along uAxis
        val midThirdPx = noseBaseV.coerceIn(imgH * 0.06f, imgH * 0.34f)
        val faceWidthPx = abs(projectAlongU(leftCheekbone, rightCheekbone)).coerceIn(imgW * 0.10f, imgW * 0.85f)

        // Tightly fit the cranial sphere radius to the actual skull width & vertical thirds
        // (In Loomis, sphere diameter ≈ face width × 1.06, and R ≈ 1.42 × middle third)
        val radiusFromWidth = faceWidthPx * 0.53f
        val radiusFromThird = midThirdPx * 1.40f
        val sphereRadiusPx = (radiusFromWidth * 0.65f + radiusFromThird * 0.35f)
            .coerceIn(min(imgW, imgH) * 0.09f, min(imgW, imgH) * 0.42f)

        // True geometric circle in pixel space -> convert to normalized X and Y radii
        val sphereRadiusX = (sphereRadiusPx / imgW).coerceIn(0.08f, 0.42f)
        val sphereRadiusY = (sphereRadiusPx / imgH).coerceIn(0.08f, 0.42f)

        // Place sphere center on the tilted central face axis right near the brow/eye bridge
        val yawRad = Math.toRadians(yawDegrees.toDouble())
        val sinYaw = sin(yawRad).toFloat()
        val cosYaw = cos(yawRad).toFloat()
        val midCheekPxX = (leftCheekbone.x + rightCheekbone.x) * 0.5f * imgW
        val midCheekPxY = (leftCheekbone.y + rightCheekbone.y) * 0.5f * imgH
        // Blend glabella horizontal alignment with cheekbone midpoint, plus small 3/4 skull back-shift
        val axisAnchorU = ((midCheekPxX - glabPxX) * ux + (midCheekPxY - glabPxY) * uy) * 0.35f -
            sinYaw * sphereRadiusPx * 0.18f
        // Center vertically at glabella + slight drop (0.12 × midThirdPx) so top sits at skull crown & bottom near nose base
        val sphereCenterPxX = glabPxX + ux * axisAnchorU + vx * (midThirdPx * 0.12f)
        val sphereCenterPxY = glabPxY + uy * axisAnchorU + vy * (midThirdPx * 0.12f)
        val sphereCenter = fromPx(sphereCenterPxX, sphereCenterPxY)

        // Hairline & Top of Head strictly aligned along the tilted central axis!
        val detectedForeheadUpPx = (-projectAlongV(glabella, foreheadTop)).coerceIn(midThirdPx * 0.65f, midThirdPx * 1.25f)
        val upperThirdPx = (detectedForeheadUpPx * 0.45f + midThirdPx * 0.55f)
        val hairlineCenter = fromPx(
            glabPxX - vx * upperThirdPx,
            glabPxY - vy * upperThirdPx
        )
        // Top of skull kisses the top crown of the Loomis cranial sphere along the tilted axis
        val topOfHead = fromPx(
            sphereCenterPxX - vx * sphereRadiusPx,
            sphereCenterPxY - vy * sphereRadiusPx
        )

        val visibleSide = when {
            abs(yawDegrees) < 12f -> "both"
            yawDegrees > 0f -> "left"
            else -> "right"
        }

        // Loomis 2/3 Side Plane Oval in the tilted head frame
        val sideDir = if (yawDegrees >= 0f) -1f else 1f
        val sidePlaneRadiusPxY = sphereRadiusPx * 0.667f
        val sidePlaneRadiusPxX = if (abs(yawDegrees) < 12f) {
            sphereRadiusPx * 0.08f
        } else {
            sphereRadiusPx * 0.667f * abs(sinYaw).coerceAtLeast(0.28f)
        }
        val sidePlaneRadiusX = (sidePlaneRadiusPxX / imgW).coerceIn(0.03f, 0.28f)
        val sidePlaneRadiusY = (sidePlaneRadiusPxY / imgH).coerceIn(0.05f, 0.30f)
        val sideOffsetPx = sideDir * sphereRadiusPx * 0.745f * cosYaw.coerceAtLeast(0.12f)
        val sidePlaneCenter = fromPx(
            sphereCenterPxX + ux * sideOffsetPx,
            sphereCenterPxY + uy * sideOffsetPx
        )

        // Ears from ML Kit landmarks or Loomis side-plane anchor (tilted frame)
        val earLandmarks = listOfNotNull(
            face.getLandmark(FaceLandmark.LEFT_EAR)?.position?.let(::norm),
            face.getLandmark(FaceLandmark.RIGHT_EAR)?.position?.let(::norm)
        )
        val chosenEar = when (visibleSide) {
            "left" -> earLandmarks.minByOrNull { it.x }
            "right" -> earLandmarks.maxByOrNull { it.x }
            else -> earLandmarks.firstOrNull()
        }
        val earBaseX = (chosenEar?.x ?: sidePlaneCenter.x) * imgW
        val earBaseY = (chosenEar?.y ?: sidePlaneCenter.y) * imgH
        val earTop = fromPx(earBaseX - vx * (midThirdPx * 0.42f), earBaseY - vy * (midThirdPx * 0.42f))
        val earBottom = fromPx(earBaseX + vx * (midThirdPx * 0.58f), earBaseY + vy * (midThirdPx * 0.58f))

        val landmarkMap = mapOf(
            "topOfHead" to topOfHead,
            "hairlineCenter" to hairlineCenter,
            "glabella" to glabella,
            "leftBrowInner" to leftBrowInner,
            "leftBrowArch" to leftBrowArch,
            "leftBrowOuter" to leftBrowOuter,
            "rightBrowInner" to rightBrowInner,
            "rightBrowArch" to rightBrowArch,
            "rightBrowOuter" to rightBrowOuter,
            "leftEyeOuter" to leftEyeOuter,
            "leftEyeCenter" to leftEyeCenter,
            "leftEyeInner" to leftEyeInner,
            "rightEyeInner" to rightEyeInner,
            "rightEyeCenter" to rightEyeCenter,
            "rightEyeOuter" to rightEyeOuter,
            "noseBridge" to noseBridge,
            "noseTip" to noseTip,
            "noseBaseCenter" to noseBaseCenter,
            "noseLeftWing" to noseLeftWing,
            "noseRightWing" to noseRightWing,
            "mouthLeftCorner" to mouthLeftCorner,
            "mouthRightCorner" to mouthRightCorner,
            "upperLipCenter" to upperLipCenter,
            "lowerLipCenter" to lowerLipCenter,
            "chinTip" to chinTip,
            "leftCheekbone" to leftCheekbone,
            "rightCheekbone" to rightCheekbone,
            "leftJawCorner" to leftJawCorner,
            "rightJawCorner" to rightJawCorner,
            "earTop" to earTop,
            "earBottom" to earBottom,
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

        // Pedagogical Arabic classifications derived from real geometry
        val poseLabelAr = when {
            abs(yawDegrees) < 12f -> "وضعية أمامية مباشرة"
            yawDegrees in 12f..55f -> "زاوية ثلاثة أرباع نحو اليمين"
            yawDegrees in -55f..-12f -> "زاوية ثلاثة أرباع نحو اليسار"
            yawDegrees > 55f -> "بروفيل جانبي نحو اليمين"
            else -> "بروفيل جانبي نحو اليسار"
        }

        val faceHeightPx = hypot(
            (chinTip.x - hairlineCenter.x) * aspectRatio,
            (chinTip.y - hairlineCenter.y)
        ).coerceAtLeast(0.05f)
        val cheekWidthPx = abs(rightCheekbone.x - leftCheekbone.x) * aspectRatio
        val jawWidthPx = abs(rightJawCorner.x - leftJawCorner.x) * aspectRatio
        val whRatio = cheekWidthPx / faceHeightPx
        val jawRatio = jawWidthPx / cheekWidthPx.coerceAtLeast(0.01f)

        val faceShapeAr = when {
            whRatio > 0.84f && jawRatio > 0.82f -> "مربع منحوت"
            whRatio > 0.84f -> "مستدير ممتلئ"
            jawRatio < 0.72f -> "مثلثي / قلبي"
            whRatio < 0.66f -> "مستطيل طولي"
            else -> "بيضاوي متوازن"
        }

        val lightingDirectionAr = "تحليل هندسي محلي (ML Kit)"
        val yawStr = String.format(Locale.US, "%+.0f°", yawDegrees)
        val tiltStr = String.format(Locale.US, "%+.0f°", tiltDegrees)
        val simplificationSummaryAr =
            "بورتريه في $poseLabelAr (دوران $yawStr وميل $tiltStr) بشكل وجه $faceShapeAr. ابدأ بالكرة القحفية للوميس وقصّ المستوى الجانبي المتناسب مع زاوية الرأس قبل إسقاط الأثلاث الأفقية وبناء كتلة الفك."

        val tailoredSteps = buildLocalTailoredSteps(
            poseLabelAr = poseLabelAr,
            faceShapeAr = faceShapeAr,
            yawDegrees = yawDegrees,
            tiltDegrees = tiltDegrees
        )

        return PortraitGeometryBuilder.buildResult(
            poseLabelAr = poseLabelAr,
            faceShapeAr = faceShapeAr,
            lightingDirectionAr = lightingDirectionAr,
            simplificationSummaryAr = simplificationSummaryAr,
            yawDegrees = yawDegrees,
            pitchDegrees = pitchDegrees,
            aiTiltDegrees = tiltDegrees,
            visibleSide = visibleSide,
            sphereCenter = sphereCenter,
            sphereRadiusX = sphereRadiusX,
            sphereRadiusY = sphereRadiusY,
            sidePlaneCenter = sidePlaneCenter,
            sidePlaneRadiusX = sidePlaneRadiusX,
            sidePlaneRadiusY = sidePlaneRadiusY,
            pts = landmarkMap,
            rawSteps = tailoredSteps,
            imageAspectRatio = aspectRatio
        )
    }

    private fun buildLocalTailoredSteps(
        poseLabelAr: String,
        faceShapeAr: String,
        yawDegrees: Float,
        tiltDegrees: Float
    ): List<DrawingStep> {
        val isFront = abs(yawDegrees) < 12f
        val sideCue = if (isFront) {
            "لأن الوضعية أمامية، قُصّ شريحتين متناظرتين رفيعتين على الصدغين الأيمن والأيسر بثلثي قطر الكرة."
        } else {
            val sideName = if (yawDegrees > 0f) "الأيسر" else "الأيمن"
            "ارسم البيضاوي الجانبي المقصوص في الجانب $sideName للجمجمة بمقدار ثلثي نصف قطر الكرة لتحديد الصدغ وموضع الأذن."
        }

        return listOf(
            DrawingStep(
                stepNumber = 1,
                titleAr = "رسم الكرة القحفية",
                instructionAr = "ابدأ برسم الكرة القحفية الأساسية بخط خفيف بحيث تغطي أعلى الجمجمة حتى مستوى قاعدة الأنف تقريباً مع مراعاة ميل الرأس (${String.format(Locale.US, "%+.0f°", tiltDegrees)}).",
                keyTipAr = "لا تضغط بالقلم في هذه المرحلة؛ الكرة هي الهيكل الحجمي للرأس بأكمله وليست حدود الوجه فقط.",
                coordinateCue = "",
                visualStage = 1
            ),
            DrawingStep(
                stepNumber = 2,
                titleAr = "قصّ المستوى الجانبي ومحور الوجه",
                instructionAr = "$sideCue ثم مرّر المحور المركزي العمودي للوجه بما يطابق $poseLabelAr.",
                keyTipAr = "تقاطع خط الحاجب مع المحور المركزي (القطب) يحدد فوراً اتجاه النظر ثلاثي الأبعاد.",
                coordinateCue = "",
                visualStage = 2
            ),
            DrawingStep(
                stepNumber = 3,
                titleAr = "تقسيم الأثلاث الأفقية للوجه",
                instructionAr = "قسّم الواجهة إلى ثلاثة أثلاث متقاربة: منبت الشعر ← خط الحاجب ← قاعدة الأنف ← طرف الذقن بموازاة ميل العينين.",
                keyTipAr = "حافظ على توازي الخطوط الأفقية الأربعة مع زاوية ميل الرأس لتجنّب اعوجاج الملامح.",
                coordinateCue = "",
                visualStage = 3
            ),
            DrawingStep(
                stepNumber = 4,
                titleAr = "بناء الفك وموضع الأذن",
                instructionAr = "أنزل خطي الفك من الصدغين نحو زاويتي الفك ثم إلى طرف الذقن بما يعكس شكل الوجه ($faceShapeAr)، وثبّت الأذن بين خط الحاجب وقاعدة الأنف.",
                keyTipAr = "زاوية انكسار الفك تقع غالباً عند مستوى الفم، وتغييرها يغيّر شبه البورتريه بالكامل.",
                coordinateCue = "",
                visualStage = 4
            ),
            DrawingStep(
                stepNumber = 5,
                titleAr = "تموضع محاجر العينين والحاجبين",
                instructionAr = "حدد تجويف العينين أسفل خط الحاجب مباشرة، وقِس المسافة بين الزاويتين الداخليتين للعينين بمقدار عرض عين واحدة.",
                keyTipAr = "ارسم محجر العين ككتلة مظلّلة خفيفة قبل رسم الجفون والحدقة لتحصل على عمق تشريحي.",
                coordinateCue = "",
                visualStage = 5
            ),
            DrawingStep(
                stepNumber = 6,
                titleAr = "تبسيط منشور الأنف وكتلة الفم",
                instructionAr = "ابنِ الأنف كمنشور هندسي له سطح علوي وسطحان جانبيان وقاعدة سفلية، ثم ارسم خط الفم في الثلث العلوي بين الأنف والذقن.",
                keyTipAr = "استعن بخطوط الشاقول: جناحا الأنف يحاذيان الزاويتين الداخليتين للعينين، وزاويتا الفم تحاذيان مركزي البؤبؤين.",
                coordinateCue = "",
                visualStage = 6
            ),
            DrawingStep(
                stepNumber = 7,
                titleAr = "مستويات أسارو والضوء والظل",
                instructionAr = "افصل السطوح المواجهة للضوء عن سطوح الظل (أسفل الحاجبين، جانب الأنف، أسفل الشفة السفلى، وحد الفك) بتظليل متدرج.",
                keyTipAr = "وحّد درجات الظل أولاً في طبقة واحدة متجانسة قبل إبراز اللمعات والتفاصيل الدقيقة.",
                coordinateCue = "",
                visualStage = 7
            )
        )
    }

    private suspend fun detectFaces(bitmap: Bitmap): List<Face> =
        suspendCancellableCoroutine { continuation ->
            val detector = FaceDetection.getClient(detectorOptions)
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            detector.process(inputImage)
                .addOnSuccessListener { faces ->
                    detector.close()
                    if (continuation.isActive) {
                        continuation.resume(faces)
                    }
                }
                .addOnFailureListener { error ->
                    detector.close()
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
            continuation.invokeOnCancellation {
                detector.close()
            }
        }
}
