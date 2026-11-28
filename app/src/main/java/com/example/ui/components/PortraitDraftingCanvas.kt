package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.DrawingMethod
import com.example.model.DrawingScaleMetrics
import com.example.model.HeadBounds
import com.example.model.HighlightedMeasurement
import com.example.model.NormalizedPoint
import com.example.model.PlaneShade
import com.example.model.PortraitAnalysisResult
import com.example.model.SketchStroke
import com.example.ui.theme.AtelierOverlayColors
import com.example.ui.theme.LocalAtelierOverlayColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PortraitDraftingCanvas(
    bitmap: Bitmap,
    analysis: PortraitAnalysisResult?,
    selectedMethod: DrawingMethod,
    photoOpacity: Float,
    showConstruction: Boolean,
    showLandmarks: Boolean,
    showCoordinateBadges: Boolean,
    selectedLandmarkId: String?,
    progressiveStage: Int?, // null = show full analysis; 1..7 = progressive step-by-step highlight
    isPracticeSketchMode: Boolean,
    useSanguinePencil: Boolean,
    sketchStrokes: List<SketchStroke>,
    onLandmarkSelected: (String?) -> Unit,
    onStrokeFinished: (List<NormalizedPoint>) -> Unit,
    drawingScale: DrawingScaleMetrics? = null,
    highlightedMeasurement: HighlightedMeasurement? = null,
    modifier: Modifier = Modifier
) {
    val overlayColors = LocalAtelierOverlayColors.current
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val viewportState = rememberZoomableViewportState(key = bitmap, minScale = 1f, maxScale = 5f)
    val activeDragPoints = remember { mutableStateListOf<NormalizedPoint>() }

    fun computeFitRect(canvasW: Float, canvasH: Float): Rect {
        if (canvasW <= 0f || canvasH <= 0f) return Rect.Zero
        val imgW = bitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = min(canvasW / imgW, canvasH / imgH)
        val drawW = imgW * scale
        val drawH = imgH * scale
        val left = (canvasW - drawW) * 0.5f
        val top = (canvasH - drawH) * 0.5f
        return Rect(left, top, left + drawW, top + drawH)
    }

    fun contentPosToNormalized(contentPos: Offset): NormalizedPoint? {
        val cw = viewportState.viewportSize.width.toFloat()
        val ch = viewportState.viewportSize.height.toFloat()
        val rect = computeFitRect(cw, ch)
        if (rect.width <= 1f || rect.height <= 1f) return null
        val nx = (contentPos.x - rect.left) / rect.width
        val ny = (contentPos.y - rect.top) / rect.height
        if (nx !in -0.05f..1.05f || ny !in -0.05f..1.05f) return null
        return NormalizedPoint(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f))
    }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }
    val badgeBgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
    }

    ZoomableImageViewport(
        state = viewportState,
        gesturesEnabled = !isPracticeSketchMode,
        showZoomControls = true,
        onSingleTapContent = { contentOffset ->
            if (analysis == null || !showLandmarks) return@ZoomableImageViewport
            val normTap = contentPosToNormalized(contentOffset) ?: return@ZoomableImageViewport
            val nearest = analysis.landmarks.minByOrNull { lm ->
                hypot(lm.point.x - normTap.x, lm.point.y - normTap.y)
            }
            val hitThreshold = (0.085f / viewportState.scale).coerceAtLeast(0.03f)
            if (nearest != null && hypot(nearest.point.x - normTap.x, nearest.point.y - normTap.y) < hitThreshold) {
                onLandmarkSelected(nearest.id)
            }
        },
        modifier = modifier
            .background(overlayColors.paperCanvas)
            .testTag("portrait_drafting_canvas")
    ) { zoom, pan ->
        val sketchGestureModifier = if (isPracticeSketchMode) {
            Modifier.pointerInput(bitmap, viewportState) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        activeDragPoints.clear()
                        contentPosToNormalized(viewportState.screenToContent(startOffset))?.let {
                            activeDragPoints.add(it)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        contentPosToNormalized(viewportState.screenToContent(change.position))?.let {
                            activeDragPoints.add(it)
                        }
                    },
                    onDragEnd = {
                        if (activeDragPoints.size >= 2) {
                            onStrokeFinished(activeDragPoints.toList())
                        }
                        activeDragPoints.clear()
                    },
                    onDragCancel = { activeDragPoints.clear() }
                )
            }
        } else {
            Modifier
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(sketchGestureModifier)
        ) {
            val fitRect = computeFitRect(size.width, size.height)
            drawSketchbookPaperGrid(overlayColors.paperGrid)

            withTransform({
                translate(left = pan.x, top = pan.y)
                scale(scaleX = zoom, scaleY = zoom, pivot = Offset(size.width * 0.5f, size.height * 0.5f))
            }) {
                // 1. Reference Portrait Photo
                if (photoOpacity > 0.01f) {
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(fitRect.left.roundToInt(), fitRect.top.roundToInt()),
                        dstSize = IntSize(fitRect.width.roundToInt(), fitRect.height.roundToInt()),
                        alpha = photoOpacity
                    )
                }

                // 2. Geometric Construction Overlay
                if (analysis != null) {
                    fun toCanvas(p: NormalizedPoint): Offset = Offset(
                        x = fitRect.left + p.x * fitRect.width,
                        y = fitRect.top + p.y * fitRect.height
                    )

                    val effectiveScale = drawingScale ?: analysis.computeDrawingScale()
                    val headBounds = analysis.computeHeadBounds()

                    if (showConstruction) {
                        val stage = progressiveStage
                        when (selectedMethod) {
                            DrawingMethod.LOOMIS -> drawLoomisOverlay(
                                analysis = analysis,
                                fitRect = fitRect,
                                toCanvas = ::toCanvas,
                                colors = overlayColors,
                                stage = stage,
                                labelPaint = labelPaint,
                                badgeBgPaint = badgeBgPaint
                            )
                            DrawingMethod.REILLY -> drawReillyOverlay(
                                analysis = analysis,
                                fitRect = fitRect,
                                toCanvas = ::toCanvas,
                                colors = overlayColors,
                                stage = stage
                            )
                            DrawingMethod.ASARO -> drawAsaroOverlay(
                                analysis = analysis,
                                toCanvas = ::toCanvas,
                                colors = overlayColors,
                                stage = stage
                            )
                            DrawingMethod.GRID -> drawGridProportionsOverlay(
                                analysis = analysis,
                                headBounds = headBounds,
                                drawingScale = effectiveScale,
                                fitRect = fitRect,
                                toCanvas = ::toCanvas,
                                colors = overlayColors,
                                stage = stage,
                                labelPaint = labelPaint,
                                badgeBgPaint = badgeBgPaint
                            )
                            DrawingMethod.SIMPLIFIED -> drawSimplifiedShapesOverlay(
                                analysis = analysis,
                                fitRect = fitRect,
                                toCanvas = ::toCanvas,
                                colors = overlayColors,
                                stage = stage
                            )
                        }

                        // 3. Landmark Pins & Head-Anchored Centimeter Callouts
                        if (showLandmarks) {
                            drawLandmarkNodes(
                                analysis = analysis,
                                headBounds = headBounds,
                                drawingScale = effectiveScale,
                                toCanvas = ::toCanvas,
                                selectedLandmarkId = selectedLandmarkId,
                                showAllCoords = showCoordinateBadges || selectedMethod == DrawingMethod.GRID,
                                stage = stage,
                                colors = overlayColors,
                                labelPaint = labelPaint,
                                badgeBgPaint = badgeBgPaint
                            )
                        }
                    }

                    // 3b. Active Tapped Measurement Highlight Ruler Overlay (always visible when selected)
                    if (highlightedMeasurement != null) {
                        drawHighlightedMeasurementOverlay(
                            measurement = highlightedMeasurement,
                            headBounds = headBounds,
                            fitRect = fitRect,
                            toCanvas = ::toCanvas,
                            colors = overlayColors,
                            labelPaint = labelPaint,
                            badgeBgPaint = badgeBgPaint
                        )
                    }
                }

                // 4. User's Interactive Practice Sketch Strokes
                val allStrokes = if (activeDragPoints.size >= 2) {
                    sketchStrokes + SketchStroke(activeDragPoints.toList(), useSanguinePencil)
                } else {
                    sketchStrokes
                }
                for (stroke in allStrokes) {
                    if (stroke.points.size < 2) continue
                    val path = Path()
                    val first = Offset(
                        fitRect.left + stroke.points.first().x * fitRect.width,
                        fitRect.top + stroke.points.first().y * fitRect.height
                    )
                    path.moveTo(first.x, first.y)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        path.lineTo(
                            fitRect.left + pt.x * fitRect.width,
                            fitRect.top + pt.y * fitRect.height
                        )
                    }
                    drawPath(
                        path = path,
                        color = if (stroke.isSanguine) overlayColors.sanguine else overlayColors.graphite,
                        style = Stroke(
                            width = 5.5f / zoom,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSketchbookPaperGrid(gridColor: Color) {
    val step = 36f
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawLoomisOverlay(
    analysis: PortraitAnalysisResult,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    stage: Int?,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    val loomis = analysis.loomis
    val dashed = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
    fun showStage(req: Int): Boolean = stage == null || stage >= req
    fun strokeAlpha(req: Int): Float = when {
        stage == null -> 0.92f
        stage == req -> 1.0f
        else -> 0.45f
    }
    fun strokeW(req: Int, base: Float): Float = if (stage == req) base * 1.45f else base

    // Stage 1: Main Cranial Sphere
    if (showStage(1)) {
        val sc = toCanvas(loomis.sphereCenter)
        val rx = loomis.sphereRadiusX * fitRect.width
        val ry = loomis.sphereRadiusY * fitRect.height
        val sphereTopLeft = Offset(sc.x - rx, sc.y - ry)
        val sphereSize = Size(rx * 2f, ry * 2f)

        drawOval(
            color = colors.sanguine.copy(alpha = if (stage == 1) 0.12f else 0.04f),
            topLeft = sphereTopLeft,
            size = sphereSize
        )
        drawOval(
            color = colors.sanguine.copy(alpha = strokeAlpha(1)),
            topLeft = sphereTopLeft,
            size = sphereSize,
            style = Stroke(width = strokeW(1, 4.5f))
        )
        // Sphere center crosshair
        val cross = 12f
        drawLine(colors.sanguine.copy(alpha = strokeAlpha(1)), Offset(sc.x - cross, sc.y), Offset(sc.x + cross, sc.y), strokeWidth = 3f)
        drawLine(colors.sanguine.copy(alpha = strokeAlpha(1)), Offset(sc.x, sc.y - cross), Offset(sc.x, sc.y + cross), strokeWidth = 3f)
    }

    // Stage 2: Side Plane Cut Oval(s) & Curved Center Axis
    if (showStage(2)) {
        val sc = toCanvas(loomis.sphereCenter)
        val rx = loomis.sphereRadiusX * fitRect.width
        val ry = loomis.sphereRadiusY * fitRect.height

        if (abs(analysis.yawDegrees) < 12f) {
            // Front view: draw symmetrical left & right shaved temple slices on the outer edges
            val cutDistX = rx * 0.75f
            val sliceHalfW = rx * 0.08f
            val sliceHalfH = ry * 0.667f
            for (cutX in listOf(sc.x - cutDistX, sc.x + cutDistX)) {
                val topLeft = Offset(cutX - sliceHalfW, sc.y - sliceHalfH)
                val ovalSize = Size(sliceHalfW * 2f, sliceHalfH * 2f)
                drawOval(
                    color = colors.blueprint.copy(alpha = if (stage == 2) 0.14f else 0.05f),
                    topLeft = topLeft,
                    size = ovalSize
                )
                drawOval(
                    color = colors.blueprint.copy(alpha = strokeAlpha(2)),
                    topLeft = topLeft,
                    size = ovalSize,
                    style = Stroke(width = strokeW(2, 3.6f))
                )
                drawLine(
                    color = colors.blueprint.copy(alpha = strokeAlpha(2) * 0.85f),
                    start = Offset(cutX, sc.y - sliceHalfH),
                    end = Offset(cutX, sc.y + sliceHalfH),
                    strokeWidth = 2.4f,
                    pathEffect = dashed
                )
            }
        } else {
            val spc = toCanvas(loomis.sidePlaneCenter)
            val srx = loomis.sidePlaneRadiusX * fitRect.width
            val sry = loomis.sidePlaneRadiusY * fitRect.height
            val sideTopLeft = Offset(spc.x - srx, spc.y - sry)
            val sideSize = Size(srx * 2f, sry * 2f)

            drawOval(
                color = colors.blueprint.copy(alpha = if (stage == 2) 0.16f else 0.06f),
                topLeft = sideTopLeft,
                size = sideSize
            )
            drawOval(
                color = colors.blueprint.copy(alpha = strokeAlpha(2)),
                topLeft = sideTopLeft,
                size = sideSize,
                style = Stroke(width = strokeW(2, 4f))
            )
            // Side-plane internal cross
            drawLine(
                color = colors.blueprint.copy(alpha = strokeAlpha(2) * 0.85f),
                start = Offset(spc.x - srx, spc.y),
                end = Offset(spc.x + srx, spc.y),
                strokeWidth = 2.5f,
                pathEffect = dashed
            )
            drawLine(
                color = colors.blueprint.copy(alpha = strokeAlpha(2) * 0.85f),
                start = Offset(spc.x, spc.y - sry),
                end = Offset(spc.x, spc.y + sry),
                strokeWidth = 2.5f,
                pathEffect = dashed
            )
        }

        // Vertical central meridian axis
        drawSmoothCurve(
            points = loomis.centerAxisPoints.map(toCanvas),
            color = colors.sanguine.copy(alpha = strokeAlpha(2)),
            strokeWidth = strokeW(2, 4.2f)
        )
    }

    // Stage 3: Horizontal Facial Thirds Lines
    if (showStage(3)) {
        val bands = listOf(
            loomis.hairlineLine to "الشعر",
            loomis.browLine to "الحاجب",
            loomis.noseBaseLine to "الأنف",
            loomis.chinLine to "الذقن"
        )
        for ((seg, shortLabel) in bands) {
            val p1 = toCanvas(seg.start)
            val p2 = toCanvas(seg.end)
            drawLine(
                color = colors.gold.copy(alpha = strokeAlpha(3)),
                start = p1,
                end = p2,
                strokeWidth = strokeW(3, 3.4f),
                pathEffect = if (stage == 3) null else dashed,
                cap = StrokeCap.Round
            )
            drawCanvasPillLabel(
                text = shortLabel,
                position = Offset(p2.x + 6f, p2.y),
                bgColor = colors.graphite.copy(alpha = 0.82f),
                textColor = colors.gold,
                labelPaint = labelPaint,
                bgPaint = badgeBgPaint
            )
        }
    }

    // Stage 4: Jawline Drop & Ear Anchor
    if (showStage(4)) {
        val jawPts = loomis.jawlinePoints.map(toCanvas)
        if (jawPts.size >= 3) {
            val jawPath = Path().apply {
                moveTo(jawPts.first().x, jawPts.first().y)
                for (i in 1 until jawPts.size) {
                    lineTo(jawPts[i].x, jawPts[i].y)
                }
            }
            drawPath(
                path = jawPath,
                color = colors.verdigris.copy(alpha = strokeAlpha(4)),
                style = Stroke(width = strokeW(4, 4.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        // Ear placement line & bracket
        val eTop = toCanvas(loomis.earTop)
        val eBot = toCanvas(loomis.earBottom)
        val earMid = Offset((eTop.x + eBot.x) * 0.5f, (eTop.y + eBot.y) * 0.5f)
        val earH = hypot(eBot.x - eTop.x, eBot.y - eTop.y).coerceAtLeast(24f)
        val earW = earH * 0.44f
        drawOval(
            color = colors.verdigris.copy(alpha = strokeAlpha(4)),
            topLeft = Offset(earMid.x - earW * 0.5f, earMid.y - earH * 0.5f),
            size = Size(earW, earH),
            style = Stroke(width = strokeW(4, 3.2f), pathEffect = dashed)
        )
    }

    // Stage 5: Eyes & Brows Construction
    if (showStage(5)) {
        drawEyesAndBrowsConstruction(analysis, toCanvas, colors.blueprint.copy(alpha = strokeAlpha(5)), strokeW(5, 3.4f))
    }

    // Stage 6: Nose & Mouth Construction
    if (showStage(6)) {
        drawNoseAndMouthConstruction(analysis, toCanvas, colors.sanguine.copy(alpha = strokeAlpha(6)), strokeW(6, 3.4f))
    }

    // Stage 7: Light Planar Hints
    if (stage == 7) {
        drawAsaroOverlay(analysis, toCanvas, colors, stage = null, alphaMultiplier = 0.55f)
    }
}

private fun DrawScope.drawReillyOverlay(
    analysis: PortraitAnalysisResult,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    stage: Int?
) {
    // Subtle cranial reference sphere
    val sc = toCanvas(analysis.loomis.sphereCenter)
    val rx = analysis.loomis.sphereRadiusX * fitRect.width
    val ry = analysis.loomis.sphereRadiusY * fitRect.height
    drawOval(
        color = colors.gold.copy(alpha = 0.35f),
        topLeft = Offset(sc.x - rx, sc.y - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
    )

    val visibleCount = if (stage == null) analysis.reillyRhythms.size else ((stage * analysis.reillyRhythms.size + 6) / 7).coerceIn(1, analysis.reillyRhythms.size)
    analysis.reillyRhythms.take(visibleCount).forEachIndexed { idx, curve ->
        val isLatest = stage != null && idx == visibleCount - 1
        val color = when {
            isLatest -> colors.gold
            curve.isPrimary -> colors.blueprint
            else -> colors.sanguine
        }
        drawSmoothCurve(
            points = curve.points.map(toCanvas),
            color = color.copy(alpha = if (isLatest) 1f else 0.88f),
            strokeWidth = if (isLatest) 6f else if (curve.isPrimary) 4.2f else 3f
        )
    }
}

private fun DrawScope.drawAsaroOverlay(
    analysis: PortraitAnalysisResult,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    stage: Int?,
    alphaMultiplier: Float = 1f
) {
    val visibleCount = if (stage == null) analysis.asaroPlanes.size else ((stage * analysis.asaroPlanes.size + 6) / 7).coerceIn(2, analysis.asaroPlanes.size)
    analysis.asaroPlanes.take(visibleCount).forEach { facet ->
        if (facet.vertices.size < 3) return@forEach
        val path = Path().apply {
            val first = toCanvas(facet.vertices.first())
            moveTo(first.x, first.y)
            for (i in 1 until facet.vertices.size) {
                val p = toCanvas(facet.vertices[i])
                lineTo(p.x, p.y)
            }
            close()
        }
        val fill = when (facet.shade) {
            PlaneShade.LIGHT -> colors.lightPlane
            PlaneShade.MIDTONE -> colors.midPlane
            PlaneShade.SHADOW -> colors.shadowPlane
        }
        drawPath(path = path, color = fill.copy(alpha = fill.alpha * alphaMultiplier))
        drawPath(
            path = path,
            color = colors.verdigris.copy(alpha = 0.9f * alphaMultiplier),
            style = Stroke(width = 2.8f, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawGridProportionsOverlay(
    analysis: PortraitAnalysisResult,
    headBounds: HeadBounds,
    drawingScale: DrawingScaleMetrics,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    stage: Int?,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    val pts = analysis.landmarkMap

    // Exact Head Bounding Box (Top-to-Chin & Side-to-Side)
    val boxLeft = toCanvas(headBounds.topLeft).x
    val boxRight = toCanvas(headBounds.topRight).x
    val boxTop = toCanvas(headBounds.topLeft).y
    val boxBottom = toCanvas(headBounds.bottomLeft).y
    drawRect(
        color = colors.blueprint.copy(alpha = 0.85f),
        topLeft = Offset(boxLeft, boxTop),
        size = Size((boxRight - boxLeft).coerceAtLeast(20f), (boxBottom - boxTop).coerceAtLeast(20f)),
        style = Stroke(width = 3f)
    )

    // Top width & side height badges in cm
    drawCanvasPillLabel(
        text = String.format(Locale.US, "عرض %.1f سم", drawingScale.headWidthCm(headBounds)),
        position = Offset((boxLeft + boxRight) * 0.5f - 54f, boxTop - 18f),
        bgColor = colors.graphite.copy(alpha = 0.88f),
        textColor = colors.blueprint,
        labelPaint = labelPaint,
        bgPaint = badgeBgPaint
    )

    // 5-Eye proportional vertical columns
    val colStep = (boxRight - boxLeft) / 5f
    for (i in 1..4) {
        val x = boxLeft + colStep * i
        drawLine(
            color = colors.blueprint.copy(alpha = 0.45f),
            start = Offset(x, boxTop),
            end = Offset(x, boxBottom),
            strokeWidth = 1.8f,
            pathEffect = dashed
        )
    }

    // Horizontal Thirds rulers + exact cm badges
    val hairline = pts["hairlineCenter"] ?: NormalizedPoint(headBounds.centerX, headBounds.topY + 0.1f)
    val glabella = pts["glabella"] ?: NormalizedPoint(headBounds.centerX, headBounds.centerY)
    val noseBase = pts["noseBaseCenter"] ?: NormalizedPoint(headBounds.centerX, headBounds.centerY + 0.15f)
    val chinTip = pts["chinTip"] ?: NormalizedPoint(headBounds.centerX, headBounds.bottomY)

    val hairlineY = toCanvas(analysis.loomis.hairlineLine.start).y
    val browY = toCanvas(analysis.loomis.browLine.start).y
    val noseY = toCanvas(analysis.loomis.noseBaseLine.start).y
    val chinY = toCanvas(analysis.loomis.chinLine.start).y
    val rulerX = (boxLeft - 24f).coerceAtLeast(fitRect.left + 8f)

    listOf(hairlineY, browY, noseY, chinY).forEach { y ->
        drawLine(
            color = colors.sanguine.copy(alpha = 0.85f),
            start = Offset(rulerX, y),
            end = Offset(boxRight + 10f, y),
            strokeWidth = 2.6f
        )
    }

    // Ruler spine with live cm labels
    drawLine(colors.gold, Offset(rulerX, hairlineY), Offset(rulerX, chinY), strokeWidth = 4f)
    val labels = listOf(
        ((hairlineY + browY) * 0.5f) to String.format(Locale.US, "%.1f سم", drawingScale.distanceCm(hairline, glabella)),
        ((browY + noseY) * 0.5f) to String.format(Locale.US, "%.1f سم", drawingScale.distanceCm(glabella, noseBase)),
        ((noseY + chinY) * 0.5f) to String.format(Locale.US, "%.1f سم", drawingScale.distanceCm(noseBase, chinTip))
    )
    for ((midY, cmText) in labels) {
        drawCanvasPillLabel(
            text = cmText,
            position = Offset(rulerX + 4f, midY),
            bgColor = colors.graphite.copy(alpha = 0.88f),
            textColor = colors.gold,
            labelPaint = labelPaint,
            bgPaint = badgeBgPaint
        )
    }

    // Vertical Sight-Size Plumb Lines (Pupils -> Mouth, Inner Eyes -> Nose Wings)
    if (stage == null || stage >= 4) {
        analysis.plumbLines.forEach { seg ->
            drawLine(
                color = colors.gold.copy(alpha = 0.9f),
                start = toCanvas(seg.start),
                end = toCanvas(seg.end),
                strokeWidth = 2.8f,
                pathEffect = dashed
            )
        }
    }
}

private fun DrawScope.drawSimplifiedShapesOverlay(
    analysis: PortraitAnalysisResult,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    stage: Int?
) {
    val pts = analysis.landmarkMap
    // 1. Cranial sphere
    val sc = toCanvas(analysis.loomis.sphereCenter)
    val rx = analysis.loomis.sphereRadiusX * fitRect.width
    val ry = analysis.loomis.sphereRadiusY * fitRect.height
    drawOval(
        color = colors.sanguine.copy(alpha = 0.85f),
        topLeft = Offset(sc.x - rx, sc.y - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 4.2f)
    )

    // 2. Egg/Jaw polygon silhouette
    if (stage == null || stage >= 3) {
        val jawPts = analysis.loomis.jawlinePoints.map(toCanvas)
        if (jawPts.size >= 3) {
            drawSmoothCurve(jawPts, colors.graphite.copy(alpha = 0.9f), 4.5f)
        }
    }

    // 3. Almond Eyes + Brow Bars
    if (stage == null || stage >= 5) {
        drawEyesAndBrowsConstruction(analysis, toCanvas, colors.blueprint, 4f)
    }

    // 4. Trapezoid Nose Prism & Simplified Bow Lips
    if (stage == null || stage >= 6) {
        drawNoseAndMouthConstruction(analysis, toCanvas, colors.sanguine, 4f)
    }

    // 5. Center balance line
    val glabella = pts["glabella"]
    val chin = pts["chinTip"]
    if (glabella != null && chin != null) {
        drawLine(
            color = colors.gold.copy(alpha = 0.7f),
            start = toCanvas(glabella),
            end = toCanvas(chin),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
    }
}

private fun DrawScope.drawEyesAndBrowsConstruction(
    analysis: PortraitAnalysisResult,
    toCanvas: (NormalizedPoint) -> Offset,
    color: Color,
    strokeWidth: Float
) {
    val pts = analysis.landmarkMap
    fun drawEyeAlmond(outerKey: String, centerKey: String, innerKey: String) {
        val outer = pts[outerKey]?.let(toCanvas) ?: return
        val center = pts[centerKey]?.let(toCanvas) ?: return
        val inner = pts[innerKey]?.let(toCanvas) ?: return
        val eyeW = hypot(inner.x - outer.x, inner.y - outer.y).coerceAtLeast(14f)
        val halfH = eyeW * 0.24f

        val path = Path().apply {
            moveTo(outer.x, outer.y)
            quadraticTo(center.x, center.y - halfH * 1.4f, inner.x, inner.y)
            quadraticTo(center.x, center.y + halfH * 1.25f, outer.x, outer.y)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
        drawCircle(color = color, radius = (eyeW * 0.12f).coerceIn(3.5f, 8f), center = center, style = Stroke(width = 2.5f))
    }

    drawEyeAlmond("leftEyeOuter", "leftEyeCenter", "leftEyeInner")
    drawEyeAlmond("rightEyeInner", "rightEyeCenter", "rightEyeOuter")

    val lb = listOfNotNull(pts["leftBrowOuter"], pts["leftBrowArch"], pts["leftBrowInner"]).map(toCanvas)
    val rb = listOfNotNull(pts["rightBrowInner"], pts["rightBrowArch"], pts["rightBrowOuter"]).map(toCanvas)
    drawSmoothCurve(lb, color, strokeWidth * 1.1f)
    drawSmoothCurve(rb, color, strokeWidth * 1.1f)
}

private fun DrawScope.drawNoseAndMouthConstruction(
    analysis: PortraitAnalysisResult,
    toCanvas: (NormalizedPoint) -> Offset,
    color: Color,
    strokeWidth: Float
) {
    val pts = analysis.landmarkMap
    val bridge = pts["noseBridge"]?.let(toCanvas)
    val tip = pts["noseTip"]?.let(toCanvas)
    val base = pts["noseBaseCenter"]?.let(toCanvas)
    val leftW = pts["noseLeftWing"]?.let(toCanvas)
    val rightW = pts["noseRightWing"]?.let(toCanvas)

    if (bridge != null && tip != null && leftW != null && rightW != null && base != null) {
        val nosePrism = Path().apply {
            moveTo(bridge.x, bridge.y)
            lineTo(leftW.x, leftW.y)
            lineTo(base.x, base.y)
            lineTo(rightW.x, rightW.y)
            close()
        }
        drawPath(nosePrism, color = color, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
        drawLine(color, bridge, tip, strokeWidth = strokeWidth * 0.9f)
        drawLine(color, leftW, tip, strokeWidth = strokeWidth * 0.7f)
        drawLine(color, rightW, tip, strokeWidth = strokeWidth * 0.7f)
    }

    val mLeft = pts["mouthLeftCorner"]?.let(toCanvas)
    val mRight = pts["mouthRightCorner"]?.let(toCanvas)
    val uLip = pts["upperLipCenter"]?.let(toCanvas)
    val lLip = pts["lowerLipCenter"]?.let(toCanvas)
    if (mLeft != null && mRight != null && uLip != null && lLip != null) {
        val lipPath = Path().apply {
            moveTo(mLeft.x, mLeft.y)
            quadraticTo(uLip.x, uLip.y, mRight.x, mRight.y)
            quadraticTo(lLip.x, lLip.y, mLeft.x, mLeft.y)
            close()
        }
        drawPath(lipPath, color = color, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
        drawLine(color, mLeft, mRight, strokeWidth = strokeWidth * 0.85f)
    }
}

private fun DrawScope.drawLandmarkNodes(
    analysis: PortraitAnalysisResult,
    headBounds: HeadBounds,
    drawingScale: DrawingScaleMetrics,
    toCanvas: (NormalizedPoint) -> Offset,
    selectedLandmarkId: String?,
    showAllCoords: Boolean,
    stage: Int?,
    colors: AtelierOverlayColors,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    val keyIdsForGrid = setOf("glabella", "leftEyeCenter", "rightEyeCenter", "noseTip", "upperLipCenter", "chinTip")
    val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

    // If a landmark is selected, draw the head bounding box + direct rulers from top-of-head and sides
    val selectedLm = analysis.landmarks.firstOrNull { it.id == selectedLandmarkId }
    if (selectedLm != null && stage == null) {
        val boxTL = toCanvas(headBounds.topLeft)
        val boxBR = toCanvas(headBounds.bottomRight)
        drawRect(
            color = colors.blueprint.copy(alpha = 0.55f),
            topLeft = boxTL,
            size = Size((boxBR.x - boxTL.x).coerceAtLeast(16f), (boxBR.y - boxTL.y).coerceAtLeast(16f)),
            style = Stroke(width = 2.2f, pathEffect = dashed)
        )
        val pos = toCanvas(selectedLm.point)
        // Vertical ruler from top of head down to landmark
        val topAnchor = Offset(pos.x, boxTL.y)
        drawLine(colors.graphite.copy(alpha = 0.8f), topAnchor, pos, strokeWidth = 5.5f)
        drawLine(colors.gold, topAnchor, pos, strokeWidth = 3f)
        drawLine(colors.gold, Offset(pos.x - 10f, boxTL.y), Offset(pos.x + 10f, boxTL.y), strokeWidth = 3f)
        val fromTopCm = drawingScale.fromHeadTopCm(selectedLm.point, headBounds)
        if (fromTopCm >= 0.2f) {
            drawCanvasPillLabel(
                text = String.format(Locale.US, "↓ %.1f سم", fromTopCm),
                position = Offset(pos.x + 10f, (boxTL.y + pos.y) * 0.5f),
                bgColor = colors.graphite.copy(alpha = 0.90f),
                textColor = colors.gold,
                labelPaint = labelPaint,
                bgPaint = badgeBgPaint
            )
        }
        // Horizontal ruler from left side of head to landmark
        val leftAnchor = Offset(boxTL.x, pos.y)
        drawLine(colors.graphite.copy(alpha = 0.8f), leftAnchor, pos, strokeWidth = 5.5f)
        drawLine(colors.blueprint, leftAnchor, pos, strokeWidth = 3f)
        drawLine(colors.blueprint, Offset(boxTL.x, pos.y - 10f), Offset(boxTL.x, pos.y + 10f), strokeWidth = 3f)
        val fromLeftCm = drawingScale.fromHeadLeftCm(selectedLm.point, headBounds)
        if (fromLeftCm >= 0.2f) {
            drawCanvasPillLabel(
                text = String.format(Locale.US, "← %.1f سم", fromLeftCm),
                position = Offset((boxTL.x + pos.x) * 0.5f - 36f, pos.y - 26f),
                bgColor = colors.graphite.copy(alpha = 0.90f),
                textColor = colors.blueprint,
                labelPaint = labelPaint,
                bgPaint = badgeBgPaint
            )
        }
        // Dashed horizontal guide to right side edge
        val rightAnchor = Offset(boxBR.x, pos.y)
        drawLine(colors.blueprint.copy(alpha = 0.7f), pos, rightAnchor, strokeWidth = 2.2f, pathEffect = dashed)
    }

    analysis.landmarks.forEach { lm ->
        val pos = toCanvas(lm.point)
        val isSelected = lm.id == selectedLandmarkId
        val pinRadius = if (isSelected) 11f else 5.5f

        if (isSelected) {
            drawCircle(
                color = colors.gold.copy(alpha = 0.30f),
                radius = 24f,
                center = pos
            )
            drawCircle(
                color = colors.gold,
                radius = pinRadius,
                center = pos
            )
            drawCircle(
                color = colors.graphite,
                radius = pinRadius,
                center = pos,
                style = Stroke(width = 3f)
            )
        } else if (stage == null || stage >= 5 || lm.id in setOf("topOfHead", "hairlineCenter", "glabella", "noseBaseCenter", "chinTip")) {
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = pinRadius,
                center = pos
            )
            drawCircle(
                color = colors.sanguine,
                radius = pinRadius,
                center = pos,
                style = Stroke(width = 2.4f)
            )
            if (showAllCoords && lm.id in keyIdsForGrid) {
                drawCanvasPillLabel(
                    text = drawingScale.toCompactHeadCmLabel(lm.point, headBounds),
                    position = Offset(pos.x + 10f, pos.y - 10f),
                    bgColor = colors.graphite.copy(alpha = 0.80f),
                    textColor = Color.White,
                    labelPaint = labelPaint,
                    bgPaint = badgeBgPaint
                )
            }
        }
    }
}

private fun DrawScope.drawHighlightedMeasurementOverlay(
    measurement: HighlightedMeasurement,
    headBounds: HeadBounds,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    // 1. Optional glowing head bounding box (top-to-chin & side-to-side)
    if (measurement.showHeadBoundsBox) {
        val tl = toCanvas(headBounds.topLeft)
        val br = toCanvas(headBounds.bottomRight)
        val boxW = (br.x - tl.x).coerceAtLeast(20f)
        val boxH = (br.y - tl.y).coerceAtLeast(20f)
        drawRect(
            color = colors.gold.copy(alpha = 0.09f),
            topLeft = tl,
            size = Size(boxW, boxH)
        )
        drawRect(
            color = colors.graphite.copy(alpha = 0.85f),
            topLeft = tl,
            size = Size(boxW, boxH),
            style = Stroke(width = 7f)
        )
        drawRect(
            color = colors.gold,
            topLeft = tl,
            size = Size(boxW, boxH),
            style = Stroke(width = 3.6f)
        )
    }

    // 2. Optional highlighted Loomis circle
    if (measurement.circleCenter != null && measurement.circleRadiusX != null && measurement.circleRadiusY != null) {
        val sc = toCanvas(measurement.circleCenter)
        val rx = measurement.circleRadiusX * fitRect.width
        val ry = measurement.circleRadiusY * fitRect.height
        val topLeft = Offset(sc.x - rx, sc.y - ry)
        val ovalSize = Size(rx * 2f, ry * 2f)
        drawOval(color = colors.gold.copy(alpha = 0.12f), topLeft = topLeft, size = ovalSize)
        drawOval(color = colors.graphite.copy(alpha = 0.85f), topLeft = topLeft, size = ovalSize, style = Stroke(width = 8f))
        drawOval(color = colors.gold, topLeft = topLeft, size = ovalSize, style = Stroke(width = 4.5f))
    }

    // 3. Dimension ruler segments with perpendicular caliper end-ticks and bold cm badges
    measurement.segments.forEachIndexed { idx, seg ->
        val p1 = toCanvas(seg.start)
        val p2 = toCanvas(seg.end)
        val mainColor = if (seg.isSecondary) colors.blueprint else colors.gold
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val tickHalf = 14f

        // High-contrast dark backing + bright colored ruler line
        drawLine(colors.graphite.copy(alpha = 0.9f), p1, p2, strokeWidth = 8.5f, cap = StrokeCap.Round)
        drawLine(mainColor, p1, p2, strokeWidth = 4.6f, cap = StrokeCap.Round)

        // Perpendicular caliper end ticks at start & end
        for (pt in listOf(p1, p2)) {
            val t1 = Offset(pt.x - nx * tickHalf, pt.y - ny * tickHalf)
            val t2 = Offset(pt.x + nx * tickHalf, pt.y + ny * tickHalf)
            drawLine(colors.graphite.copy(alpha = 0.9f), t1, t2, strokeWidth = 7f, cap = StrokeCap.Round)
            drawLine(mainColor, t1, t2, strokeWidth = 3.8f, cap = StrokeCap.Round)
            drawCircle(color = colors.graphite, radius = 8f, center = pt)
            drawCircle(color = mainColor, radius = 5f, center = pt)
        }

        // Pill badge centered along the segment (slightly staggered if multiple segments)
        if (seg.labelAr.isNotBlank()) {
            val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
            val offsetSign = if (idx % 2 == 0) -1f else 1f
            val isMostlyVertical = abs(dy) > abs(dx)
            val pillPos = if (isMostlyVertical) {
                Offset(mid.x + 14f * offsetSign, mid.y)
            } else {
                Offset(mid.x - 44f, mid.y + 26f * offsetSign)
            }
            drawCanvasPillLabel(
                text = seg.labelAr,
                position = pillPos,
                bgColor = colors.graphite.copy(alpha = 0.95f),
                textColor = mainColor,
                labelPaint = labelPaint,
                bgPaint = badgeBgPaint
            )
        }
    }
}

private fun DrawScope.drawSmoothCurve(
    points: List<Offset>,
    color: Color,
    strokeWidth: Float
) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        if (points.size == 2) {
            lineTo(points[1].x, points[1].y)
        } else {
            for (i in 1 until points.size - 1) {
                val midX = (points[i].x + points[i + 1].x) * 0.5f
                val midY = (points[i].y + points[i + 1].y) * 0.5f
                quadraticTo(points[i].x, points[i].y, midX, midY)
            }
            lineTo(points.last().x, points.last().y)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawCanvasPillLabel(
    text: String,
    position: Offset,
    bgColor: Color,
    textColor: Color,
    labelPaint: Paint,
    bgPaint: Paint
) {
    val paddingH = 10f
    val paddingV = 6f
    val textW = labelPaint.measureText(text)
    val fm = labelPaint.fontMetrics
    val textH = fm.descent - fm.ascent

    val left = position.x.coerceIn(6f, (size.width - textW - paddingH * 2 - 6f).coerceAtLeast(6f))
    val top = (position.y - textH * 0.5f - paddingV).coerceIn(6f, (size.height - textH - paddingV * 2 - 6f).coerceAtLeast(6f))

    bgPaint.color = bgColor.toArgb()
    labelPaint.color = textColor.toArgb()

    drawContext.canvas.nativeCanvas.apply {
        drawRoundRect(
            left,
            top,
            left + textW + paddingH * 2f,
            top + textH + paddingV * 2f,
            10f,
            10f,
            bgPaint
        )
        drawText(text, left + paddingH, top + paddingV - fm.ascent, labelPaint)
    }
}
