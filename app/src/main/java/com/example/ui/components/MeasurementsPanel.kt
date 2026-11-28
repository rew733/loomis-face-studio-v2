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
import com.example.model.LandmarkCategory
import com.example.model.LandmarkPoint
import com.example.model.NormalizedPoint
import com.example.model.PaperScalePreset
import com.example.model.PortraitAnalysisResult
import com.example.model.ProportionMeasurement
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAtelierOverlayColors
import java.util.Locale

private data class RulerDimensionItem(
    val titleAr: String,
    val valueCm: Float,
    val noteAr: String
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
    modifier: Modifier = Modifier
) {
    val overlayColors = LocalAtelierOverlayColors.current
    var selectedCategory by remember { mutableStateOf<LandmarkCategory?>(null) }

    val drawingScale = remember(analysis, paperScalePreset, customHeadHeightCm) {
        analysis.computeDrawingScale(
            preset = paperScalePreset,
            customHeadHeightCm = customHeadHeightCm
        )
    }

    val pts = analysis.landmarkMap
    val topOfHead = pts["topOfHead"] ?: NormalizedPoint(0.5f, 0.2f)
    val hairline = pts["hairlineCenter"] ?: NormalizedPoint(0.5f, 0.3f)
    val glabella = pts["glabella"] ?: NormalizedPoint(0.5f, 0.45f)
    val noseBase = pts["noseBaseCenter"] ?: NormalizedPoint(0.5f, 0.62f)
    val chinTip = pts["chinTip"] ?: NormalizedPoint(0.5f, 0.80f)
    val leftEyeOuter = pts["leftEyeOuter"]
    val leftEyeInner = pts["leftEyeInner"]
    val rightEyeInner = pts["rightEyeInner"]
    val rightEyeOuter = pts["rightEyeOuter"]
    val noseLeftWing = pts["noseLeftWing"]
    val noseRightWing = pts["noseRightWing"]
    val mouthLeft = pts["mouthLeftCorner"]
    val mouthRight = pts["mouthRightCorner"]
    val leftCheek = pts["leftCheekbone"]
    val rightCheek = pts["rightCheekbone"]
    val leftJaw = pts["leftJawCorner"]
    val rightJaw = pts["rightJawCorner"]

    val totalHeadHeightCm = remember(drawingScale, topOfHead, chinTip) {
        drawingScale.distanceCm(topOfHead, chinTip)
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

    val rulerDimensions = remember(drawingScale, analysis) {
        val avgEyeCm = if (leftEyeOuter != null && leftEyeInner != null && rightEyeInner != null && rightEyeOuter != null) {
            (drawingScale.distanceCm(leftEyeOuter, leftEyeInner) + drawingScale.distanceCm(rightEyeInner, rightEyeOuter)) * 0.5f
        } else {
            totalHeadHeightCm * 0.14f
        }
        val eyeGapCm = if (leftEyeInner != null && rightEyeInner != null) {
            drawingScale.distanceCm(leftEyeInner, rightEyeInner)
        } else {
            avgEyeCm
        }
        val noseWidthCm = if (noseLeftWing != null && noseRightWing != null) {
            drawingScale.distanceCm(noseLeftWing, noseRightWing)
        } else {
            eyeGapCm
        }
        val mouthWidthCm = if (mouthLeft != null && mouthRight != null) {
            drawingScale.distanceCm(mouthLeft, mouthRight)
        } else {
            avgEyeCm * 1.6f
        }
        val faceWidthCm = if (leftCheek != null && rightCheek != null) {
            drawingScale.distanceCm(leftCheek, rightCheek)
        } else {
            totalHeadHeightCm * 0.68f
        }
        val jawWidthCm = if (leftJaw != null && rightJaw != null) {
            drawingScale.distanceCm(leftJaw, rightJaw)
        } else {
            faceWidthCm * 0.78f
        }

        listOf(
            RulerDimensionItem(
                titleAr = "الطول الكلي للرأس",
                valueCm = totalHeadHeightCm,
                noteAr = "من قمة الجمجمة حتى طرف الذقن"
            ),
            RulerDimensionItem(
                titleAr = "قطر دائرة لوميس",
                valueCm = sphereDiameterCm,
                noteAr = String.format(Locale.US, "نصف القطر: %.1f سم", sphereDiameterCm * 0.5f)
            ),
            RulerDimensionItem(
                titleAr = "عرض الوجه (الوجنتان)",
                valueCm = faceWidthCm,
                noteAr = "أعرض مسافة أفقية للوجه"
            ),
            RulerDimensionItem(
                titleAr = "عرض العين الواحدة",
                valueCm = avgEyeCm,
                noteAr = "وحدة القياس الكلاسيكية للوجه"
            ),
            RulerDimensionItem(
                titleAr = "المسافة بين العينين",
                valueCm = eyeGapCm,
                noteAr = "بين الزاويتين الداخليتين"
            ),
            RulerDimensionItem(
                titleAr = "عرض الأنف",
                valueCm = noseWidthCm,
                noteAr = "بين جناحي الأنف الأيمن والأيسر"
            ),
            RulerDimensionItem(
                titleAr = "عرض الفم",
                valueCm = mouthWidthCm,
                noteAr = "من زاوية الفم اليسرى إلى اليمنى"
            ),
            RulerDimensionItem(
                titleAr = "عرض الفك السفلي",
                valueCm = jawWidthCm,
                noteAr = "بين زاويتي انكسار الفك"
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

        // 1. Direct Ruler Dimensions Grid in Centimeters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "القياسات الأساسية بالمسطرة (سنتيمتر)",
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

        // 2. Visual Facial Thirds Comparison Bar (Centimeters + Percent)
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
                    Text(
                        text = "أطوال الأثلاث الكلاسيكية بالسنتيمتر",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val t = analysis.thirdsData
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(t.upperPercent.coerceAtLeast(10f))
                                .height(28.dp)
                                .background(overlayColors.sanguine),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f سم", upperThirdCm),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(t.middlePercent.coerceAtLeast(10f))
                                .height(28.dp)
                                .background(overlayColors.blueprint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f سم", middleThirdCm),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(t.lowerPercent.coerceAtLeast(10f))
                                .height(28.dp)
                                .background(overlayColors.verdigris),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f سم", lowerThirdCm),
                                style = MaterialTheme.typography.labelSmall,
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

        // 4. Detailed Proportion Ratios
        item {
            Text(
                text = "نسب التوازن الكلاسيكية",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(analysis.measurements) { metric ->
            ProportionMetricCard(metric = metric)
        }

        // 5. Coordinates Table in Centimeters
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "مواقع الملامح بالسنتيمتر (من حافة الورقة ومن مركز الدائرة)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "اضغط على أي معلم لتحديد موقعه على لوحة الرسم. X من اليسار، وY من الأعلى.",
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
                sphereCenter = analysis.loomis.sphereCenter,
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
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.titleAr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
private fun ProportionMetricCard(metric: ProportionMeasurement) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = metric.measuredValue,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "المرجع الكلاسيكي: ${metric.idealReference}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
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
    sphereCenter: NormalizedPoint,
    drawingScale: DrawingScaleMetrics,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val cmCoord = drawingScale.toCmCoordLabel(landmark.point)
    val relativeCenterAr = drawingScale.toRelativeFromCenterAr(landmark.point, sphereCenter)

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
                        text = cmCoord,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = relativeCenterAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
