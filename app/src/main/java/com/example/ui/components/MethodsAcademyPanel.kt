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
import com.example.ui.theme.LocalAtelierOverlayColors

@Composable
fun MethodsAcademyPanel(
    activeMethod: DrawingMethod,
    onApplyMethod: (DrawingMethod) -> Unit,
    onOpenTutorialMode: () -> Unit,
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
            MethodGuideCard(
                method = method,
                isActive = method == activeMethod,
                onApply = { onApplyMethod(method) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MethodGuideCard(
    method: DrawingMethod,
    isActive: Boolean,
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
