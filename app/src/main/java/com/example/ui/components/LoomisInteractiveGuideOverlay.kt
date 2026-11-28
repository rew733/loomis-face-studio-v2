package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DrawingScaleMetrics
import com.example.model.PortraitAnalysisResult
import com.example.ui.theme.AtelierOverlayColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAtelierOverlayColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import kotlin.math.asin
import kotlin.math.PI

@Immutable
data class LoomisGuideState(
    val centerX: Float = 0.5f,
    val centerY: Float = 0.44f,
    val radius: Float = 0.24f, // fraction of min(fitWidth, fitHeight)
    val yaw: Float = 0.0f,     // -0.92..0.92 (0 = front, ±0.42 = 3/4, ±0.88 = side)
    val pitch: Float = 0.0f,   // -0.55..0.55 (vertical 3D head pitch)
    val tiltDegrees: Float = 0f
) {
    companion object {
        fun fromAnalysis(analysis: PortraitAnalysisResult): LoomisGuideState {
            val l = analysis.loomis
            val normalizedYaw = if (abs(analysis.yawDegrees) < 8f) {
                0f
            } else {
                (analysis.yawDegrees / 90f).coerceIn(-0.92f, 0.92f)
            }
            val normalizedPitch = (-analysis.pitchDegrees / 50f).coerceIn(-0.5f, 0.5f)
            val avgRadius = ((l.sphereRadiusX + l.sphereRadiusY) * 0.5f).coerceIn(0.12f, 0.40f)
            return LoomisGuideState(
                centerX = l.sphereCenter.x.coerceIn(0.15f, 0.85f),
                centerY = l.sphereCenter.y.coerceIn(0.15f, 0.85f),
                radius = avgRadius,
                yaw = normalizedYaw,
                pitch = normalizedPitch,
                tiltDegrees = analysis.tiltDegrees.coerceIn(-35f, 35f)
            )
        }
    }
}

private data class LoomisAnglePreset(
    val id: String,
    val labelAr: String,
    val yaw: Float,
    val pitch: Float = 0f
)

private val LOOMIS_ANGLE_PRESETS = listOf(
    LoomisAnglePreset("front", "أمامي", yaw = 0.0f),
    LoomisAnglePreset("3q_right", "3/4 يمين", yaw = 0.42f),
    LoomisAnglePreset("3q_left", "3/4 يسار", yaw = -0.42f),
    LoomisAnglePreset("side_right", "جانبي يمين", yaw = 0.88f),
    LoomisAnglePreset("side_left", "جانبي يسار", yaw = -0.88f)
)

private enum class ActiveGuideHandle {
    NONE,
    CENTER_MOVE,
    CROSS_AIM,
    RADIUS_RESIZE
}

/**
 * Interactive drawing guide composable that renders the Andrew Loomis head construction
 * (cranial circle, 3D cross meridian & brow equator, front symmetrical temple slices or
 * turned side-plane oval, thirds, and jaw drop) directly over a portrait image preview
 * with draggable calibration handles and one-tap angle presets.
 */
@Composable
fun LoomisInteractiveGuideOverlay(
    bitmap: Bitmap,
    guideState: LoomisGuideState,
    photoOpacity: Float,
    onGuideStateChange: (LoomisGuideState) -> Unit,
    onResetGuide: () -> Unit,
    drawingScale: DrawingScaleMetrics? = null,
    modifier: Modifier = Modifier
) {
    val overlayColors = LocalAtelierOverlayColors.current
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val currentGuide by rememberUpdatedState(guideState)
    val currentOnChange by rememberUpdatedState(onGuideStateChange)
    val viewportState = rememberZoomableViewportState(key = bitmap, minScale = 1f, maxScale = 5f)

    var isPanZoomInspectMode by remember { mutableStateOf(false) }
    var activeHandle by remember { mutableStateOf(ActiveGuideHandle.NONE) }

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

    fun rotateOffset(v: Offset, deg: Float): Offset {
        val rad = Math.toRadians(deg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Offset(v.x * c - v.y * s, v.x * s + v.y * c)
    }

    fun computeHandles(rect: Rect, state: LoomisGuideState): Triple<Offset, Offset, Offset> {
        val center = Offset(
            rect.left + state.centerX * rect.width,
            rect.top + state.centerY * rect.height
        )
        val rPx = state.radius * min(rect.width, rect.height)
        val yawRad = state.yaw * (PI / 2.0)
        val sinY = sin(yawRad).toFloat()
        val crossLocal = Offset(sinY * rPx * 0.92f, state.pitch * rPx)
        val crossWorld = center + rotateOffset(crossLocal, state.tiltDegrees)
        val resizeLocal = Offset(rPx, 0f)
        val resizeWorld = center + rotateOffset(resizeLocal, state.tiltDegrees)
        return Triple(center, crossWorld, resizeWorld)
    }

    Column(
        modifier = modifier.testTag("loomis_interactive_guide_overlay"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Zoomable & Pannable Interactive Canvas over Image Preview
        ZoomableImageViewport(
            state = viewportState,
            gesturesEnabled = isPanZoomInspectMode,
            showZoomControls = true,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(overlayColors.paperCanvas)
        ) { zoom, pan ->
            val dragModifier = if (!isPanZoomInspectMode) {
                Modifier.pointerInput(bitmap, viewportState) {
                    detectDragGestures(
                        onDragStart = { startScreenPos ->
                            val startPos = viewportState.screenToContent(startScreenPos)
                            val rect = computeFitRect(
                                viewportState.viewportSize.width.toFloat(),
                                viewportState.viewportSize.height.toFloat()
                            )
                            val (center, crossPos, resizePos) = computeHandles(rect, currentGuide)
                            val distCross = hypot(startPos.x - crossPos.x, startPos.y - crossPos.y)
                            val distResize = hypot(startPos.x - resizePos.x, startPos.y - resizePos.y)
                            val distCenter = hypot(startPos.x - center.x, startPos.y - center.y)
                            val rPx = currentGuide.radius * min(rect.width, rect.height)
                            val handleHitPx = 68f / viewportState.scale.coerceAtLeast(1f)

                            activeHandle = when {
                                distResize < handleHitPx -> ActiveGuideHandle.RADIUS_RESIZE
                                // When front view (center and cross overlap), prioritize moving the circle unless
                                // grabbing slightly closer to the gold handle or circle is already positioned.
                                distCross < handleHitPx && distCenter > handleHitPx * 0.45f -> ActiveGuideHandle.CROSS_AIM
                                distCenter < handleHitPx -> ActiveGuideHandle.CENTER_MOVE
                                distCross < handleHitPx -> ActiveGuideHandle.CROSS_AIM
                                distCenter < rPx * 0.92f -> ActiveGuideHandle.CENTER_MOVE
                                else -> ActiveGuideHandle.CENTER_MOVE
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val rect = computeFitRect(
                                viewportState.viewportSize.width.toFloat(),
                                viewportState.viewportSize.height.toFloat()
                            )
                            if (rect.width <= 1f || rect.height <= 1f) return@detectDragGestures
                            val minDim = min(rect.width, rect.height).coerceAtLeast(1f)
                            val state = currentGuide
                            val center = Offset(
                                rect.left + state.centerX * rect.width,
                                rect.top + state.centerY * rect.height
                            )
                            val contentPos = viewportState.screenToContent(change.position)
                            val scaledDrag = dragAmount / viewportState.scale.coerceAtLeast(1f)

                            when (activeHandle) {
                                ActiveGuideHandle.CENTER_MOVE -> {
                                    val nextX = (state.centerX + scaledDrag.x / rect.width).coerceIn(0.12f, 0.88f)
                                    val nextY = (state.centerY + scaledDrag.y / rect.height).coerceIn(0.12f, 0.88f)
                                    currentOnChange(state.copy(centerX = nextX, centerY = nextY))
                                }
                                ActiveGuideHandle.RADIUS_RESIZE -> {
                                    val distPx = hypot(contentPos.x - center.x, contentPos.y - center.y)
                                    val nextRadius = (distPx / minDim).coerceIn(0.10f, 0.44f)
                                    currentOnChange(state.copy(radius = nextRadius))
                                }
                                ActiveGuideHandle.CROSS_AIM -> {
                                    val rPx = (state.radius * minDim).coerceAtLeast(24f)
                                    val localVec = rotateOffset(contentPos - center, -state.tiltDegrees)
                                    val sinNorm = (localVec.x / (rPx * 0.92f)).coerceIn(-0.99f, 0.99f)
                                    val rawYaw = (asin(sinNorm) / (PI / 2.0)).toFloat().coerceIn(-0.92f, 0.92f)
                                    val snappedYaw = if (abs(rawYaw) < 0.06f) 0f else rawYaw
                                    val nextPitch = (localVec.y / rPx).coerceIn(-0.55f, 0.55f)
                                    currentOnChange(state.copy(yaw = snappedYaw, pitch = nextPitch))
                                }
                                ActiveGuideHandle.NONE -> Unit
                            }
                        },
                        onDragEnd = { activeHandle = ActiveGuideHandle.NONE },
                        onDragCancel = { activeHandle = ActiveGuideHandle.NONE }
                    )
                }
            } else {
                Modifier
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(dragModifier)
            ) {
                val fitRect = computeFitRect(size.width, size.height)
                if (fitRect.width <= 1f || fitRect.height <= 1f) return@Canvas

                // Subtle drafting paper grid
                drawGuideGrid(overlayColors.paperGrid)

                withTransform({
                    translate(left = pan.x, top = pan.y)
                    scale(scaleX = zoom, scaleY = zoom, pivot = Offset(size.width * 0.5f, size.height * 0.5f))
                }) {
                    // Image Preview
                    if (photoOpacity > 0.01f) {
                        drawImage(
                            image = imageBitmap,
                            dstOffset = IntOffset(fitRect.left.roundToInt(), fitRect.top.roundToInt()),
                            dstSize = IntSize(fitRect.width.roundToInt(), fitRect.height.roundToInt()),
                            alpha = photoOpacity
                        )
                    }

                    // Draw Interactive Loomis Circle, Cross, Side-Plane & Thirds
                    drawInteractiveLoomisConstruction(
                        fitRect = fitRect,
                        state = guideState,
                        activeHandle = activeHandle,
                        colors = overlayColors
                    )
                }
            }

            // Mode Switch Pill: Calibrate Loomis Handles vs Pan & Zoom Inspect
            Surface(
                onClick = { isPanZoomInspectMode = !isPanZoomInspectMode },
                shape = RoundedCornerShape(14.dp),
                color = if (isPanZoomInspectMode) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .testTag("loomis_guide_pan_mode_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (isPanZoomInspectMode) MaterialTheme.colorScheme.onSecondary
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPanZoomInspectMode) "وضع التكبير والتفحص" else "سحب مقابض لوميس",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPanZoomInspectMode) MaterialTheme.colorScheme.onSecondary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Interactive Angle Presets, Telemetry & Tilt Calibration Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // One-tap Head Angle Presets (Front, 3/4, Side)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LOOMIS_ANGLE_PRESETS, key = { it.id }) { preset ->
                        val isSelected = when (preset.id) {
                            "front" -> abs(guideState.yaw) < 0.10f
                            "3q_right" -> guideState.yaw in 0.10f..0.68f
                            "3q_left" -> guideState.yaw in -0.68f..-0.10f
                            "side_right" -> guideState.yaw > 0.68f
                            "side_left" -> guideState.yaw < -0.68f
                            else -> false
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onGuideStateChange(
                                    guideState.copy(
                                        yaw = preset.yaw,
                                        pitch = preset.pitch
                                    )
                                )
                            },
                            label = {
                                Text(
                                    text = preset.labelAr,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("loomis_preset_${preset.id}")
                        )
                    }
                }

                val poseSummaryAr = when {
                    abs(guideState.yaw) < 0.10f -> "أمامي"
                    abs(guideState.yaw) > 0.68f -> "جانبي"
                    else -> "ثلاثة أرباع"
                }

                val effectiveScale = remember(drawingScale, bitmap) {
                    if (drawingScale != null) {
                        drawingScale
                    } else {
                        val ar = (bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)).coerceIn(0.35f, 2.8f)
                        val fitH = min(27.7f, 19.0f / ar)
                        DrawingScaleMetrics(widthCm = fitH * ar, heightCm = fitH, scaleLabelAr = "ورقة A4")
                    }
                }
                val radiusCm = guideState.radius * min(effectiveScale.widthCm, effectiveScale.heightCm)
                val diameterCm = radiusCm * 2f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s  •  قطر %.1f سم (نق %.1f سم)  •  Yaw %+.0f°",
                            poseSummaryAr,
                            diameterCm,
                            radiusCm,
                            guideState.yaw * 90f
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalIconButton(
                        onClick = onResetGuide,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("reset_loomis_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reset_view),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "ميل الرأس %+.0f°", guideState.tiltDegrees),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Slider(
                        value = guideState.tiltDegrees,
                        onValueChange = { tilt ->
                            onGuideStateChange(guideState.copy(tiltDegrees = tilt))
                        },
                        valueRange = -35f..35f,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .testTag("loomis_tilt_slider")
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawGuideGrid(gridColor: Color) {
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

private fun DrawScope.drawInteractiveLoomisConstruction(
    fitRect: Rect,
    state: LoomisGuideState,
    activeHandle: ActiveGuideHandle,
    colors: AtelierOverlayColors
) {
    val center = Offset(
        fitRect.left + state.centerX * fitRect.width,
        fitRect.top + state.centerY * fitRect.height
    )
    val r = state.radius * min(fitRect.width, fitRect.height)
    val dashed = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)

    // True 3D spherical projection for Loomis head method
    val yawRad = state.yaw * (PI / 2.0)
    val cosY = cos(yawRad).toFloat()
    val sinY = sin(yawRad).toFloat()
    val sideR = r * 0.667f                  // Loomis 2/3 cranial cut radius
    val cutDist = r * 0.745f                // sqrt(1 - (2/3)^2) distance from center to flat temple cut
    val isFrontView = abs(state.yaw) < 0.10f

    withTransform({
        rotate(degrees = state.tiltDegrees, pivot = center)
    }) {
        // 1. Cranial Circle (Loomis Ball)
        drawCircle(
            color = colors.sanguine.copy(alpha = 0.06f),
            radius = r,
            center = center
        )
        drawCircle(
            color = colors.sanguine,
            radius = r,
            center = center,
            style = Stroke(width = if (activeHandle == ActiveGuideHandle.RADIUS_RESIZE) 6f else 4.5f)
        )

        // 2. Loomis Cut Side-Planes (Symmetrical outer temple slices for Front View, 3D oval when turned)
        val crossX = center.x + sinY * r * 0.92f
        val crossY = center.y + state.pitch * r
        val thirdStep = sideR
        val hairlineY = crossY - thirdStep
        val noseY = crossY + thirdStep
        val chinY = noseY + thirdStep

        if (isFrontView) {
            val leftCutX = center.x - cutDist * cosY
            val rightCutX = center.x + cutDist * cosY
            val sliceHalfW = (r * 0.055f).coerceAtLeast(sideR * abs(sinY))

            // Draw symmetrical left & right shaved temple slices on the outer edges of the head
            for (cutX in listOf(leftCutX, rightCutX)) {
                drawOval(
                    color = colors.blueprint.copy(alpha = 0.10f),
                    topLeft = Offset(cutX - sliceHalfW, center.y - sideR),
                    size = Size(sliceHalfW * 2f, sideR * 2f)
                )
                drawOval(
                    color = colors.blueprint,
                    topLeft = Offset(cutX - sliceHalfW, center.y - sideR),
                    size = Size(sliceHalfW * 2f, sideR * 2f),
                    style = Stroke(width = 3.2f)
                )
                drawLine(
                    color = colors.blueprint.copy(alpha = 0.85f),
                    start = Offset(cutX, center.y - sideR),
                    end = Offset(cutX, center.y + sideR),
                    strokeWidth = 2.4f,
                    pathEffect = dashed
                )
            }
        } else {
            val sideDir = if (state.yaw >= 0f) -1f else 1f
            val sideCenter = Offset(center.x + sideDir * cutDist * cosY, center.y)
            val sideRadiusX = (sideR * abs(sinY)).coerceIn(r * 0.08f, sideR)

            drawOval(
                color = colors.blueprint.copy(alpha = 0.12f),
                topLeft = Offset(sideCenter.x - sideRadiusX, sideCenter.y - sideR),
                size = Size(sideRadiusX * 2f, sideR * 2f)
            )
            drawOval(
                color = colors.blueprint,
                topLeft = Offset(sideCenter.x - sideRadiusX, sideCenter.y - sideR),
                size = Size(sideRadiusX * 2f, sideR * 2f),
                style = Stroke(width = 3.5f)
            )
            // Side-plane crosshairs (brow level & ear/jaw axis)
            drawLine(
                color = colors.blueprint.copy(alpha = 0.8f),
                start = Offset(sideCenter.x - sideRadiusX, sideCenter.y),
                end = Offset(sideCenter.x + sideRadiusX, sideCenter.y),
                strokeWidth = 2.2f,
                pathEffect = dashed
            )
            drawLine(
                color = colors.blueprint.copy(alpha = 0.8f),
                start = Offset(sideCenter.x, sideCenter.y - sideR),
                end = Offset(sideCenter.x, sideCenter.y + sideR),
                strokeWidth = 2.2f,
                pathEffect = dashed
            )
        }

        // 3. Loomis Cross — Horizontal Brow Line (Curved Equator)
        val browPath = Path().apply {
            moveTo(center.x - r, center.y)
            quadraticTo(center.x, center.y + state.pitch * r * 1.9f, center.x + r, center.y)
        }
        drawPath(
            path = browPath,
            color = colors.gold,
            style = Stroke(width = if (activeHandle == ActiveGuideHandle.CROSS_AIM) 5.5f else 4f, cap = StrokeCap.Round)
        )

        // Hairline (+2/3 R up), Nose Base (-2/3 R down), & Chin Drop (+4/3 R down)
        val chordHalfWidth = sqrt((r * r - thirdStep * thirdStep).coerceAtLeast(0f))
        drawLine(
            color = colors.gold.copy(alpha = 0.72f),
            start = Offset(center.x - chordHalfWidth, hairlineY),
            end = Offset(center.x + chordHalfWidth, hairlineY),
            strokeWidth = 2.4f,
            pathEffect = dashed
        )
        drawLine(
            color = colors.gold.copy(alpha = 0.78f),
            start = Offset(center.x - r * 0.84f, noseY),
            end = Offset(center.x + r * 0.84f, noseY),
            strokeWidth = 2.6f,
            pathEffect = dashed
        )
        drawLine(
            color = colors.gold.copy(alpha = 0.85f),
            start = Offset(crossX - r * 0.42f, chinY),
            end = Offset(crossX + r * 0.42f, chinY),
            strokeWidth = 3f
        )

        // 4. Loomis Cross — Vertical Face Meridian
        val meridianPath = Path().apply {
            if (isFrontView) {
                moveTo(center.x, center.y - r)
                lineTo(crossX, chinY)
            } else {
                moveTo(center.x, center.y - r)
                quadraticTo(
                    center.x + sinY * r * 1.35f,
                    center.y,
                    center.x + sinY * r * 0.92f,
                    noseY
                )
                lineTo(crossX, chinY)
            }
        }
        drawPath(
            path = meridianPath,
            color = colors.sanguine,
            style = Stroke(width = if (activeHandle == ActiveGuideHandle.CROSS_AIM) 5.5f else 4.2f, cap = StrokeCap.Round)
        )

        // 5. Jawline Construction
        val jawPath = Path().apply {
            if (isFrontView) {
                val leftCutX = center.x - cutDist * cosY
                val rightCutX = center.x + cutDist * cosY
                val leftJaw = Offset(center.x - cutDist * 0.84f, noseY + thirdStep * 0.28f)
                val rightJaw = Offset(center.x + cutDist * 0.84f, noseY + thirdStep * 0.28f)
                moveTo(leftCutX, center.y)
                lineTo(leftJaw.x, leftJaw.y)
                lineTo(crossX, chinY)
                lineTo(rightJaw.x, rightJaw.y)
                lineTo(rightCutX, center.y)
            } else {
                val sideDir = if (state.yaw >= 0f) -1f else 1f
                val sideCenter = Offset(center.x + sideDir * cutDist * cosY, center.y)
                val jawCorner = Offset(sideCenter.x, noseY + thirdStep * 0.26f)
                val farCheek = Offset(
                    center.x - sideDir * r * (0.76f * cosY + 0.14f),
                    crossY + thirdStep * 0.52f
                )
                moveTo(sideCenter.x, sideCenter.y)
                lineTo(jawCorner.x, jawCorner.y)
                lineTo(crossX, chinY)
                lineTo(farCheek.x, farCheek.y)
            }
        }
        drawPath(
            path = jawPath,
            color = colors.verdigris.copy(alpha = 0.88f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )

        // 6. Interactive Draggable Handles
        // Center Move Pin
        drawHandlePin(
            pos = center,
            fill = colors.sanguine,
            ring = Color.White,
            active = activeHandle == ActiveGuideHandle.CENTER_MOVE
        )
        // Cross Intersection Aim Pin (yaw/pitch) — offset ring slightly if overlapping center so both remain visible
        val aimPinPos = Offset(crossX, crossY)
        if (hypot(aimPinPos.x - center.x, aimPinPos.y - center.y) > 8f) {
            drawHandlePin(
                pos = aimPinPos,
                fill = colors.gold,
                ring = colors.graphite,
                active = activeHandle == ActiveGuideHandle.CROSS_AIM
            )
        }
        // Outer Circle Radius Resize Pin
        drawHandlePin(
            pos = Offset(center.x + r, center.y),
            fill = colors.blueprint,
            ring = Color.White,
            active = activeHandle == ActiveGuideHandle.RADIUS_RESIZE
        )
    }
}

private fun DrawScope.drawHandlePin(
    pos: Offset,
    fill: Color,
    ring: Color,
    active: Boolean
) {
    val outerR = if (active) 26f else 18f
    val innerR = if (active) 13f else 10f
    drawCircle(color = fill.copy(alpha = 0.28f), radius = outerR, center = pos)
    drawCircle(color = fill, radius = innerR, center = pos)
    drawCircle(color = ring, radius = innerR, center = pos, style = Stroke(width = 3f))
}
