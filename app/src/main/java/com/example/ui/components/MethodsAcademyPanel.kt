package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DrawingMethod
import com.example.model.DrawingScaleMetrics
import com.example.model.NormalizedPoint
import com.example.model.PortraitAnalysisResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAtelierOverlayColors
import java.util.Locale

@Composable
fun MethodsAcademyPanel(
    activeMethod: DrawingMethod,
    onApplyMethod: (DrawingMethod) -> Unit,
    onOpenTutorialMode: () -> Unit,
    analysis: PortraitAnalysisResult? = null,
    drawingScale: DrawingScaleMetrics? = null,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("methods_academy_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "موسوعة طرق بناء البورتريه",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تعرّف على فلسفة كل مدرسة هندسية وطبّقها مباشرة على صورتك المرفوعة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onOpenTutorialMode,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("academy_open_tutorial_button")
                ) {
                    Text(
                        text = "افتح وضع التمرين على قوالب زوايا لوميس (أمامي، جانبي، 3/4)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        items(DrawingMethod.entries) { method ->
            val liveCmCue = if (analysis != null && drawingScale != null) {
                buildMethodLiveCmSummary(method, analysis, drawingScale)
            } else {
                null
            }
            MethodGuideCard(
                method = method,
                isActive = method == activeMethod,
                liveCmCue = liveCmCue,
                onApply = { onApplyMethod(method) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

private fun buildMethodLiveCmSummary(
    method: DrawingMethod,
    analysis: PortraitAnalysisResult,
    scale: DrawingScaleMetrics
): String {
    val bounds = analysis.computeHeadBounds()
    val headH = scale.headHeightCm(bounds)
    val headW = scale.headWidthCm(bounds)
    val pts = analysis.landmarkMap
    val sphereD = (analysis.loomis.sphereRadiusX * scale.widthCm) + (analysis.loomis.sphereRadiusY * scale.heightCm)
    val hairline = pts["hairlineCenter"] ?: NormalizedPoint(bounds.centerX, bounds.topY + 0.1f)
    val glabella = pts["glabella"] ?: NormalizedPoint(bounds.centerX, bounds.centerY)
    val noseBase = pts["noseBaseCenter"] ?: NormalizedPoint(bounds.centerX, bounds.centerY + 0.16f)
    val chinTip = pts["chinTip"] ?: NormalizedPoint(bounds.centerX, bounds.bottomY)
    val u3 = scale.distanceCm(hairline, glabella)
    val m3 = scale.distanceCm(glabella, noseBase)
    val l3 = scale.distanceCm(noseBase, chinTip)
    val leftEyeOuter = pts["leftEyeOuter"]
    val leftEyeInner = pts["leftEyeInner"]
    val rightEyeInner = pts["rightEyeInner"]
    val rightEyeOuter = pts["rightEyeOuter"]
    val avgEye = if (leftEyeOuter != null && leftEyeInner != null && rightEyeInner != null && rightEyeOuter != null) {
        (scale.distanceCm(leftEyeOuter, leftEyeInner) + scale.distanceCm(rightEyeInner, rightEyeOuter)) * 0.5f
    } else headW * 0.18f
    val eyeGap = if (leftEyeInner != null && rightEyeInner != null) scale.distanceCm(leftEyeInner, rightEyeInner) else avgEye
    val noseW = if (pts["noseLeftWing"] != null && pts["noseRightWing"] != null) {
        scale.distanceCm(pts["noseLeftWing"]!!, pts["noseRightWing"]!!)
    } else eyeGap
    val mouthW = if (pts["mouthLeftCorner"] != null && pts["mouthRightCorner"] != null) {
        scale.distanceCm(pts["mouthLeftCorner"]!!, pts["mouthRightCorner"]!!)
    } else avgEye * 1.6f
    val jawW = if (pts["leftJawCorner"] != null && pts["rightJawCorner"] != null) {
        scale.distanceCm(pts["leftJawCorner"]!!, pts["rightJawCorner"]!!)
    } else headW * 0.72f

    return when (method) {
        DrawingMethod.LOOMIS -> String.format(
            Locale.US,
            "مقاسات صورتك (سم): قطر الكرة %.1f سم • الطول %.1f سم • الأثلاث %.1f / %.1f / %.1f سم",
            sphereD, headH, u3, m3, l3
        )
        DrawingMethod.REILLY -> String.format(
            Locale.US,
            "مقاسات صورتك (سم): عرض الرأس %.1f سم • عرض الفك %.1f سم • عرض الفم %.1f سم",
            headW, jawW, mouthW
        )
        DrawingMethod.ASARO -> String.format(
            Locale.US,
            "مقاسات صورتك (سم): سطح الجبهة %.1f سم • سطح الأنف %.1f سم • كتلة الذقن %.1f سم",
            u3, m3, l3
        )
        DrawingMethod.GRID -> String.format(
            Locale.US,
            "مقاسات صورتك (سم): حدود الرأس %.1f × %.1f سم • العين %.1f سم • التباعد %.1f سم",
            headW, headH, avgEye, eyeGap
        )
        DrawingMethod.SIMPLIFIED -> String.format(
            Locale.US,
            "مقاسات صورتك (سم): إطار البيضة %.1f × %.1f سم • الأنف %.1f سم • الفم %.1f سم",
            headW, headH, noseW, mouthW
        )
    }
}

@Composable
private fun MethodGuideCard(
    method: DrawingMethod,
    isActive: Boolean,
    liveCmCue: String?,
    onApply: () -> Unit
) {
    val overlayColors = LocalAtelierOverlayColors.current

    val detailedBullets = when (method) {
        DrawingMethod.LOOMIS -> listOf(
            "تبدأ بكرة تمثل الجمجمة مع قص جانبين مسطحين عند الصدغين.",
            "يُقسّم الوجه إلى 3 أثلاث متساوية: منبت الشعر، الحاجب، قاعدة الأنف، والذقن.",
            "مثالية لرسم الرأس من أي زاوية دوران (أمامية، ثلاثة أرباع، جانبية)."
        )
        DrawingMethod.REILLY -> listOf(
            "تعتمد على 6 خطوط إيقاعية منحنية تربط العضلات والعظام بسلاسة.",
            "تربط قوس الحاجب بجسر الأنف والوجنتين وزوايا الفم في تدفق واحد.",
            "تمنع الجمود الهندسي وتمنح البورتريه حيوية وتشابهاً سريعاً."
        )
        DrawingMethod.ASARO -> listOf(
            "تحوّل منحنيات الوجه الناعمة إلى سطوح هندسية واضحة الزوايا.",
            "تسهل فصل مناطق النور المباشر والدرجات الوسطى والظل الأساسي.",
            "أساسية لإتقان التظليل الواقعي بالفحم أو الرصاص أو الألوان الزيتية."
        )
        DrawingMethod.GRID -> listOf(
            "تستخدم عرض العين كوحدة قياس ذهبية لتوزيع الملامح بدقة رياضية.",
            "خطوط الشاقول تتحقق من محاذاة جناح الأنف مع زاوية العين والفم مع البؤبؤ.",
            "تضبط الإحداثيات النسبية لكل نقطة ملمح لتجنب أخطاء الانحراف."
        )
        DrawingMethod.SIMPLIFIED -> listOf(
            "تجرّد الوجه من التفاصيل المشتّتة إلى أشكال بدائية (بيضة، شبه منحرف، لوز).",
            "تساعد المبتدئ على رؤية الكتل الكبرى قبل الانشغال بالرموش والتجاعيد.",
            "مثالية للتدريب السريع (Sketching) قبل البدء بالتفاصيل الدقيقة."
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live mini architectural diagram
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.size(74.dp)
                ) {
                    Canvas(modifier = Modifier.padding(10.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.46f
                        val r = size.minDimension * 0.38f
                        when (method) {
                            DrawingMethod.LOOMIS -> {
                                drawCircle(overlayColors.sanguine, r, Offset(cx, cy), style = Stroke(3f))
                                drawOval(
                                    overlayColors.blueprint,
                                    Offset(cx + r * 0.1f, cy - r * 0.65f),
                                    Size(r * 0.72f, r * 1.3f),
                                    style = Stroke(2.5f)
                                )
                                drawLine(overlayColors.gold, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 2.5f)
                                drawLine(overlayColors.sanguine, Offset(cx - r * 0.15f, cy - r), Offset(cx - r * 0.15f, cy + r * 1.25f), strokeWidth = 2.5f)
                            }
                            DrawingMethod.REILLY -> {
                                val p1 = Path().apply {
                                    moveTo(cx - r, cy - r * 0.3f)
                                    quadraticTo(cx, cy - r * 0.8f, cx + r, cy - r * 0.3f)
                                }
                                val p2 = Path().apply {
                                    moveTo(cx - r * 0.8f, cy)
                                    quadraticTo(cx, cy + r * 1.1f, cx + r * 0.8f, cy)
                                }
                                drawPath(p1, overlayColors.blueprint, style = Stroke(3.2f))
                                drawPath(p2, overlayColors.sanguine, style = Stroke(3.2f))
                                drawOval(overlayColors.gold, Offset(cx - r * 0.45f, cy + r * 0.1f), Size(r * 0.9f, r * 0.65f), style = Stroke(2.2f))
                            }
                            DrawingMethod.ASARO -> {
                                val facet = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r * 0.85f, cy - r * 0.2f)
                                    lineTo(cx + r * 0.55f, cy + r)
                                    lineTo(cx - r * 0.55f, cy + r)
                                    lineTo(cx - r * 0.85f, cy - r * 0.2f)
                                    close()
                                }
                                drawPath(facet, overlayColors.lightPlane)
                                drawPath(facet, overlayColors.verdigris, style = Stroke(3f))
                                drawLine(overlayColors.verdigris, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 2.2f)
                                drawLine(overlayColors.verdigris, Offset(cx - r * 0.85f, cy - r * 0.2f), Offset(cx + r * 0.85f, cy - r * 0.2f), strokeWidth = 2.2f)
                            }
                            DrawingMethod.GRID -> {
                                val dashed = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                                drawRect(overlayColors.blueprint, Offset(cx - r, cy - r), Size(r * 2, r * 2.1f), style = Stroke(2.5f))
                                for (i in 1..2) {
                                    val x = cx - r + (r * 2f / 3f) * i
                                    drawLine(overlayColors.gold, Offset(x, cy - r), Offset(x, cy + r * 1.1f), strokeWidth = 2f, pathEffect = dashed)
                                }
                                for (j in 1..2) {
                                    val y = cy - r + (r * 2.1f / 3f) * j
                                    drawLine(overlayColors.sanguine, Offset(cx - r, y), Offset(cx + r, y), strokeWidth = 2f)
                                }
                            }
                            DrawingMethod.SIMPLIFIED -> {
                                drawOval(overlayColors.sanguine, Offset(cx - r * 0.8f, cy - r), Size(r * 1.6f, r * 2.1f), style = Stroke(3.2f))
                                drawLine(overlayColors.blueprint, Offset(cx - r * 0.45f, cy - r * 0.1f), Offset(cx - r * 0.12f, cy - r * 0.1f), strokeWidth = 3f)
                                drawLine(overlayColors.blueprint, Offset(cx + r * 0.12f, cy - r * 0.1f), Offset(cx + r * 0.45f, cy - r * 0.1f), strokeWidth = 3f)
                                drawLine(overlayColors.gold, Offset(cx, cy - r * 0.1f), Offset(cx, cy + r * 0.35f), strokeWidth = 2.5f)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = method.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = method.focusAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                detailedBullets.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (liveCmCue != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveCmCue,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            FilledTonalButton(
                onClick = onApply,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apply_method_${method.name.lowercase()}")
            ) {
                Text(
                    text = if (isActive) "مُفعّلة الآن — افتح لوحة التحليل" else "طبّق ${method.titleAr} على صورتك",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
