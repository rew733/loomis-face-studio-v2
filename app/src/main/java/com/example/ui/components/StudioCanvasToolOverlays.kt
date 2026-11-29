package com.example.ui.components

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.CmTransferGridState
import com.example.model.CompareViewMode
import com.example.model.DrawingCompareState
import com.example.model.DrawingScaleMetrics
import com.example.model.FreeRulerState
import com.example.model.HeadBounds
import com.example.model.NormalizedPoint
import com.example.model.PlumbLineState
import com.example.ui.theme.AtelierOverlayColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws the user's photographed paper drawing overlaid on the reference portrait,
 * supporting both semi-transparent Blend mode and interactive Split-Curtain wipe mode
 * with drag pan, scale, rotation, and horizontal mirror alignment.
 */
internal fun DrawScope.drawCompareDrawingOverlay(
    compareImage: ImageBitmap,
    state: DrawingCompareState,
    fitRect: Rect,
    colors: AtelierOverlayColors,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    if (!state.enabled) return

    val imgW = compareImage.width.toFloat().coerceAtLeast(1f)
    val imgH = compareImage.height.toFloat().coerceAtLeast(1f)
    val baseFit = min(fitRect.width / imgW, fitRect.height / imgH)
    val drawW = imgW * baseFit
    val drawH = imgH * baseFit
    val baseLeft = fitRect.left + (fitRect.width - drawW) * 0.5f
    val baseTop = fitRect.top + (fitRect.height - drawH) * 0.5f
    val pivot = Offset(
        x = fitRect.left + fitRect.width * 0.5f + state.offsetX * fitRect.width,
        y = fitRect.top + fitRect.height * 0.5f + state.offsetY * fitRect.height
    )

    fun drawTransformedDrawing(alpha: Float) {
        withTransform({
            translate(
                left = state.offsetX * fitRect.width,
                top = state.offsetY * fitRect.height
            )
            rotate(degrees = state.rotationDegrees, pivot = Offset(fitRect.center.x, fitRect.center.y))
            scale(
                scaleX = if (state.mirrorHorizontal) -state.scale else state.scale,
                scaleY = state.scale,
                pivot = Offset(fitRect.center.x, fitRect.center.y)
            )
        }) {
            drawImage(
                image = compareImage,
                dstOffset = IntOffset(baseLeft.roundToInt(), baseTop.roundToInt()),
                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                alpha = alpha
            )
        }
    }

    when (state.viewMode) {
        CompareViewMode.BLEND -> {
            clipRect(
                left = fitRect.left,
                top = fitRect.top,
                right = fitRect.right,
                bottom = fitRect.bottom
            ) {
                drawTransformedDrawing(alpha = state.opacity.coerceIn(0.05f, 1f))
            }
        }
        CompareViewMode.SPLIT_CURTAIN -> {
            val splitX = fitRect.left + fitRect.width * state.splitFraction.coerceIn(0.05f, 0.95f)
            // Left side of curtain = user's paper drawing at full clarity; right side = reference portrait
            clipRect(
                left = fitRect.left,
                top = fitRect.top,
                right = splitX,
                bottom = fitRect.bottom
            ) {
                drawTransformedDrawing(alpha = 0.98f)
            }

            // Crisp curtain divider line & central drag handle
            drawLine(
                color = colors.graphite.copy(alpha = 0.9f),
                start = Offset(splitX, fitRect.top),
                end = Offset(splitX, fitRect.bottom),
                strokeWidth = 7f
            )
            drawLine(
                color = colors.gold,
                start = Offset(splitX, fitRect.top),
                end = Offset(splitX, fitRect.bottom),
                strokeWidth = 3.5f
            )
            val handleCenter = Offset(splitX, fitRect.center.y)
            drawCircle(color = colors.graphite, radius = 22f, center = handleCenter)
            drawCircle(color = colors.gold, radius = 18f, center = handleCenter)
            drawCircle(color = colors.graphite, radius = 6f, center = handleCenter)

            // Side labels ("رسمتك" vs "المرجع")
            drawToolPillLabel(
                text = "رسمتك",
                position = Offset((splitX - 90f).coerceAtLeast(fitRect.left + 8f), fitRect.top + 32f),
                bgColor = colors.graphite.copy(alpha = 0.9f),
                textColor = colors.gold,
                labelPaint = labelPaint,
                bgPaint = badgeBgPaint
            )
            drawToolPillLabel(
                text = "المرجع",
                position = Offset((splitX + 12f).coerceAtMost(fitRect.right - 88f), fitRect.top + 32f),
                bgColor = colors.graphite.copy(alpha = 0.9f),
                textColor = Color.White,
                labelPaint = labelPaint,
                bgPaint = badgeBgPaint
            )
        }
    }
}

/**
 * Draws a real centimeter-calibrated transfer grid (e.g., 1cm, 2cm, 3cm squares)
 * with labeled column headers (A, B, C...) and row numbers (1, 2, 3...) for accurate paper transfer.
 */
internal fun DrawScope.drawCmTransferGrid(
    gridState: CmTransferGridState,
    drawingScale: DrawingScaleMetrics,
    fitRect: Rect,
    colors: AtelierOverlayColors,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    if (!gridState.enabled) return
    val cellCm = gridState.cellSizeCm.coerceIn(0.5f, 10f)
    val pxPerCmX = fitRect.width / drawingScale.widthCm.coerceAtLeast(1f)
    val pxPerCmY = fitRect.height / drawingScale.heightCm.coerceAtLeast(1f)
    val stepX = (cellCm * pxPerCmX).coerceAtLeast(18f)
    val stepY = (cellCm * pxPerCmY).coerceAtLeast(18f)

    val gridLineColor = Color(0xFF38BDF8).copy(alpha = 0.62f) // Crisp drafting cyan
    val diagonalColor = Color(0xFF38BDF8).copy(alpha = 0.25f)
    val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

    // Outer frame
    drawRect(
        color = gridLineColor.copy(alpha = 0.9f),
        topLeft = Offset(fitRect.left, fitRect.top),
        size = Size(fitRect.width, fitRect.height),
        style = Stroke(width = 2.6f)
    )

    // Vertical lines + Column letters (A, B, C...)
    val xLines = mutableListOf<Float>()
    var cx = fitRect.left
    while (cx <= fitRect.right + 0.5f) {
        xLines.add(cx.coerceAtMost(fitRect.right))
        cx += stepX
    }
    if (xLines.last() < fitRect.right - 2f) xLines.add(fitRect.right)

    val yLines = mutableListOf<Float>()
    var cy = fitRect.top
    while (cy <= fitRect.bottom + 0.5f) {
        yLines.add(cy.coerceAtMost(fitRect.bottom))
        cy += stepY
    }
    if (yLines.last() < fitRect.bottom - 2f) yLines.add(fitRect.bottom)

    // Optional cell diagonals for sighting angles inside every square
    if (gridState.showDiagonals) {
        for (col in 0 until xLines.size - 1) {
            for (row in 0 until yLines.size - 1) {
                val x0 = xLines[col]
                val x1 = xLines[col + 1]
                val y0 = yLines[row]
                val y1 = yLines[row + 1]
                drawLine(diagonalColor, Offset(x0, y0), Offset(x1, y1), strokeWidth = 1.2f, pathEffect = dashed)
                drawLine(diagonalColor, Offset(x1, y0), Offset(x0, y1), strokeWidth = 1.2f, pathEffect = dashed)
            }
        }
    }

    // Draw vertical lines
    for (i in 1 until xLines.size - 1) {
        val x = xLines[i]
        drawLine(
            color = gridLineColor,
            start = Offset(x, fitRect.top),
            end = Offset(x, fitRect.bottom),
            strokeWidth = if (i % 2 == 0) 2.2f else 1.5f
        )
    }

    // Draw horizontal lines
    for (i in 1 until yLines.size - 1) {
        val y = yLines[i]
        drawLine(
            color = gridLineColor,
            start = Offset(fitRect.left, y),
            end = Offset(fitRect.right, y),
            strokeWidth = if (i % 2 == 0) 2.2f else 1.5f
        )
    }

    // Column Header Pills (A, B, C...)
    val prevSize = labelPaint.textSize
    labelPaint.textSize = 21f
    val colCount = xLines.size - 1
    val labelStrideX = if (stepX < 40f) 2 else 1
    for (col in 0 until colCount step labelStrideX) {
        val midX = (xLines[col] + xLines[col + 1]) * 0.5f
        val colName = columnIndexToLetters(col)
        drawToolPillLabel(
            text = colName,
            position = Offset(midX - 11f, fitRect.top + 24f),
            bgColor = colors.graphite.copy(alpha = 0.85f),
            textColor = Color(0xFF7DD3FC),
            labelPaint = labelPaint,
            bgPaint = badgeBgPaint
        )
    }

    // Row Number Pills (1, 2, 3...)
    val rowCount = yLines.size - 1
    val labelStrideY = if (stepY < 36f) 2 else 1
    for (row in 0 until rowCount step labelStrideY) {
        val midY = (yLines[row] + yLines[row + 1]) * 0.5f
        drawToolPillLabel(
            text = "${row + 1}",
            position = Offset(fitRect.left + 8f, midY + 7f),
            bgColor = colors.graphite.copy(alpha = 0.85f),
            textColor = Color(0xFF7DD3FC),
            labelPaint = labelPaint,
            bgPaint = badgeBgPaint
        )
    }
    labelPaint.textSize = prevSize
}

/**
 * Draws an interactive vertical + horizontal Plumb Line crosshair that the artist drags
 * anywhere across the portrait to verify vertical & horizontal alignment in cm.
 */
internal fun DrawScope.drawPlumbLineOverlay(
    plumbState: PlumbLineState,
    headBounds: HeadBounds?,
    drawingScale: DrawingScaleMetrics,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    if (!plumbState.enabled) return

    val pos = toCanvas(plumbState.point)
    val plumbColor = Color(0xFFF59E0B) // Luminous amber-gold plumb line
    val dashed = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

    // Soft glow behind full vertical & horizontal alignment lines
    drawLine(plumbColor.copy(alpha = 0.22f), Offset(pos.x, fitRect.top), Offset(pos.x, fitRect.bottom), strokeWidth = 10f)
    drawLine(plumbColor.copy(alpha = 0.22f), Offset(fitRect.left, pos.y), Offset(fitRect.right, pos.y), strokeWidth = 10f)

    // Dark outline + crisp amber plumb lines
    drawLine(colors.graphite.copy(alpha = 0.85f), Offset(pos.x, fitRect.top), Offset(pos.x, fitRect.bottom), strokeWidth = 5f)
    drawLine(plumbColor, Offset(pos.x, fitRect.top), Offset(pos.x, fitRect.bottom), strokeWidth = 2.8f)

    drawLine(colors.graphite.copy(alpha = 0.85f), Offset(fitRect.left, pos.y), Offset(fitRect.right, pos.y), strokeWidth = 4.6f)
    drawLine(plumbColor.copy(alpha = 0.92f), Offset(fitRect.left, pos.y), Offset(fitRect.right, pos.y), strokeWidth = 2.4f, pathEffect = dashed)

    // Plumb bob weight diamond at bottom edge of vertical line
    val bobY = fitRect.bottom - 18f
    drawCircle(color = colors.graphite, radius = 9f, center = Offset(pos.x, bobY))
    drawCircle(color = plumbColor, radius = 6f, center = Offset(pos.x, bobY))

    // Central draggable crosshair knob
    drawCircle(color = plumbColor.copy(alpha = 0.24f), radius = 34f, center = pos)
    drawCircle(color = colors.graphite.copy(alpha = 0.92f), radius = 15f, center = pos)
    drawCircle(color = plumbColor, radius = 11f, center = pos, style = Stroke(width = 3.2f))
    drawCircle(color = Color.White, radius = 4f, center = pos)

    // Live cm telemetry relative to head bounds (or paper edges if no head bounds)
    val readout = if (headBounds != null) {
        val fromTop = drawingScale.fromHeadTopCm(plumbState.point, headBounds)
        val fromLeft = drawingScale.fromHeadLeftCm(plumbState.point, headBounds)
        String.format(Locale.US, "شاقول ↓%.1f سم  ←%.1f سم", fromTop, fromLeft)
    } else {
        String.format(Locale.US, "شاقول X:%.1f  Y:%.1f سم", drawingScale.xCm(plumbState.point), drawingScale.yCm(plumbState.point))
    }

    val pillX = (pos.x + 18f).coerceIn(fitRect.left + 8f, (fitRect.right - 220f).coerceAtLeast(fitRect.left + 8f))
    val pillY = (pos.y - 26f).coerceIn(fitRect.top + 36f, fitRect.bottom - 20f)
    drawToolPillLabel(
        text = readout,
        position = Offset(pillX, pillY),
        bgColor = colors.graphite.copy(alpha = 0.95f),
        textColor = plumbColor,
        labelPaint = labelPaint,
        bgPaint = badgeBgPaint
    )
}

/**
 * Draws an interactive two-point Free Caliper Ruler measuring exact distance in cm,
 * horizontal/vertical spans (ΔX, ΔY), and inclination angle (°) between draggable handles A & B.
 */
internal fun DrawScope.drawFreeRulerOverlay(
    rulerState: FreeRulerState,
    drawingScale: DrawingScaleMetrics,
    fitRect: Rect,
    toCanvas: (NormalizedPoint) -> Offset,
    colors: AtelierOverlayColors,
    labelPaint: Paint,
    badgeBgPaint: Paint
) {
    if (!rulerState.enabled) return

    val pA = toCanvas(rulerState.pointA)
    val pB = toCanvas(rulerState.pointB)
    val rulerColor = Color(0xFF34D399) // Crisp emerald caliper ruler
    val dashed = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)

    // Subtle right-triangle ΔX / ΔY guides
    val corner = Offset(pB.x, pA.y)
    if (abs(pB.x - pA.x) > 14f && abs(pB.y - pA.y) > 14f) {
        drawLine(rulerColor.copy(alpha = 0.45f), pA, corner, strokeWidth = 2f, pathEffect = dashed)
        drawLine(rulerColor.copy(alpha = 0.45f), corner, pB, strokeWidth = 2f, pathEffect = dashed)
    }

    // Glowing main caliper line
    drawLine(rulerColor.copy(alpha = 0.26f), pA, pB, strokeWidth = 18f, cap = StrokeCap.Round)
    drawLine(colors.graphite.copy(alpha = 0.92f), pA, pB, strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(rulerColor, pA, pB, strokeWidth = 3.8f, cap = StrokeCap.Round)

    // Ruler centimeter ticks along the segment
    val segLenPx = hypot(pB.x - pA.x, pB.y - pA.y)
    val distCm = drawingScale.distanceCm(rulerState.pointA, rulerState.pointB)
    if (segLenPx > 32f && distCm >= 1f) {
        val ux = (pB.x - pA.x) / segLenPx
        val uy = (pB.y - pA.y) / segLenPx
        val nx = -uy
        val ny = ux
        val tickCount = distCm.toInt().coerceAtMost(25)
        for (cm in 1..tickCount) {
            val frac = cm.toFloat() / distCm
            if (frac >= 0.97f) break
            val tx = pA.x + (pB.x - pA.x) * frac
            val ty = pA.y + (pB.y - pA.y) * frac
            val tickHalf = if (cm % 5 == 0) 11f else 6.5f
            drawLine(
                color = rulerColor,
                start = Offset(tx - nx * tickHalf, ty - ny * tickHalf),
                end = Offset(tx + nx * tickHalf, ty + ny * tickHalf),
                strokeWidth = 2.4f
            )
        }
    }

    // Draggable End Handles A & B
    listOf(pA to "A", pB to "B").forEach { (pt, tag) ->
        drawCircle(color = rulerColor.copy(alpha = 0.25f), radius = 32f, center = pt)
        drawCircle(color = colors.graphite, radius = 15f, center = pt)
        drawCircle(color = rulerColor, radius = 12f, center = pt)
        drawCircle(color = Color.White, radius = 4.5f, center = pt)
        drawToolPillLabel(
            text = tag,
            position = Offset(pt.x - 10f, pt.y - 26f),
            bgColor = colors.graphite.copy(alpha = 0.92f),
            textColor = rulerColor,
            labelPaint = labelPaint,
            bgPaint = badgeBgPaint
        )
    }

    // Distance + Angle Readout Pill at Midpoint
    val dxCm = abs(rulerState.pointB.x - rulerState.pointA.x) * drawingScale.widthCm
    val dyCm = abs(rulerState.pointB.y - rulerState.pointA.y) * drawingScale.heightCm
    val rawAngleDeg = Math.toDegrees(atan2((pB.y - pA.y).toDouble(), (pB.x - pA.x).toDouble())).toFloat()
    val normAngleDeg = abs(
        when {
            rawAngleDeg > 90f -> 180f - rawAngleDeg
            rawAngleDeg < -90f -> -180f - rawAngleDeg
            else -> rawAngleDeg
        }
    )

    val label = String.format(
        Locale.US,
        "%.1f سم  •  %.0f° (أفقي %.1f | عمودي %.1f)",
        distCm,
        normAngleDeg,
        dxCm,
        dyCm
    )
    val midX = ((pA.x + pB.x) * 0.5f - 110f).coerceIn(fitRect.left + 8f, (fitRect.right - 260f).coerceAtLeast(fitRect.left + 8f))
    val midY = ((pA.y + pB.y) * 0.5f + 36f).coerceIn(fitRect.top + 38f, fitRect.bottom - 18f)
    drawToolPillLabel(
        text = label,
        position = Offset(midX, midY),
        bgColor = colors.graphite.copy(alpha = 0.96f),
        textColor = rulerColor,
        labelPaint = labelPaint,
        bgPaint = badgeBgPaint
    )
}

private fun columnIndexToLetters(index: Int): String {
    val letters = StringBuilder()
    var n = index
    while (true) {
        letters.insert(0, ('A'.code + (n % 26)).toChar())
        n = n / 26 - 1
        if (n < 0) break
    }
    return letters.toString()
}

private fun DrawScope.drawToolPillLabel(
    text: String,
    position: Offset,
    bgColor: Color,
    textColor: Color,
    labelPaint: Paint,
    bgPaint: Paint
) {
    val textW = labelPaint.measureText(text)
    val padX = 9f
    val padY = 6f
    val left = position.x.coerceIn(6f, (size.width - textW - padX * 2 - 6f).coerceAtLeast(6f))
    val baseline = position.y.coerceIn(30f, (size.height - 10f).coerceAtLeast(30f))
    val rect = android.graphics.RectF(
        left - padX,
        baseline - labelPaint.textSize - padY * 0.3f,
        left + textW + padX,
        baseline + padY
    )
    bgPaint.color = bgColor.toArgb()
    labelPaint.color = textColor.toArgb()
    drawContext.canvas.nativeCanvas.drawRoundRect(rect, 9f, 9f, bgPaint)
    drawContext.canvas.nativeCanvas.drawText(text, left, baseline, labelPaint)
}
