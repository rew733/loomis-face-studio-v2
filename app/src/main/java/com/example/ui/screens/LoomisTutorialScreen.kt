package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LoomisAngleTemplate
import com.example.model.LoomisTutorialCatalog
import com.example.model.NormalizedPoint
import com.example.model.SketchStroke
import com.example.ui.components.ZoomableImageViewport
import com.example.ui.components.rememberZoomableViewportState
import com.example.ui.theme.AtelierOverlayColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAtelierOverlayColors
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoomisTutorialScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val templates = remember { LoomisTutorialCatalog.templates }
    var selectedTemplate by remember { mutableStateOf(templates[1]) } // Default to iconic 3/4 Right
    var activeStepIndex by remember(selectedTemplate.id) { mutableIntStateOf(0) }
    var showFullTemplate by remember(selectedTemplate.id) { mutableStateOf(false) }
    var templateOpacity by remember { mutableFloatStateOf(0.85f) }
    var isPanZoomMode by remember { mutableStateOf(false) }
    var useSanguinePencil by remember { mutableStateOf(false) }

    val completedStrokes = remember(selectedTemplate.id) { mutableStateListOf<SketchStroke>() }
    val activeDragPoints = remember { mutableStateListOf<NormalizedPoint>() }
    val viewportState = rememberZoomableViewportState(key = selectedTemplate.id, minScale = 1f, maxScale = 5f)
    val overlayColors = LocalAtelierOverlayColors.current

    val currentStep = selectedTemplate.steps[activeStepIndex.coerceIn(0, selectedTemplate.steps.lastIndex)]
    val renderStage: Int? = if (showFullTemplate) null else currentStep.stage

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tutorial_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "وضع التمرين على زوايا لوميس",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedTemplate.titleAr} • ${selectedTemplate.difficultyAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("loomis_tutorial_screen")
        ) {
            // Horizontal Angle Template Picker
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("tutorial_angle_selector_row")
            ) {
                items(templates, key = { it.id }) { template ->
                    AngleTemplateCard(
                        template = template,
                        isSelected = template.id == selectedTemplate.id,
                        onClick = { selectedTemplate = template }
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val isWide = maxWidth >= 720.dp

                val canvasComposable: @Composable (Modifier) -> Unit = { canvasModifier ->
                    Box(
                        modifier = canvasModifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(overlayColors.paperCanvas)
                    ) {
                        ZoomableImageViewport(
                            state = viewportState,
                            gesturesEnabled = isPanZoomMode,
                            showZoomControls = true,
                            modifier = Modifier.fillMaxSize()
                        ) { zoom, pan ->
                            val drawModifier = if (!isPanZoomMode) {
                                Modifier.pointerInput(selectedTemplate.id, viewportState) {
                                    detectDragGestures(
                                        onDragStart = { startOffset ->
                                            activeDragPoints.clear()
                                            val cw = viewportState.viewportSize.width.toFloat().coerceAtLeast(1f)
                                            val ch = viewportState.viewportSize.height.toFloat().coerceAtLeast(1f)
                                            val contentPt = viewportState.screenToContent(startOffset)
                                            activeDragPoints.add(
                                                NormalizedPoint(
                                                    (contentPt.x / cw).coerceIn(0f, 1f),
                                                    (contentPt.y / ch).coerceIn(0f, 1f)
                                                )
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val cw = viewportState.viewportSize.width.toFloat().coerceAtLeast(1f)
                                            val ch = viewportState.viewportSize.height.toFloat().coerceAtLeast(1f)
                                            val contentPt = viewportState.screenToContent(change.position)
                                            activeDragPoints.add(
                                                NormalizedPoint(
                                                    (contentPt.x / cw).coerceIn(0f, 1f),
                                                    (contentPt.y / ch).coerceIn(0f, 1f)
                                                )
                                            )
                                        },
                                        onDragEnd = {
                                            if (activeDragPoints.size >= 2) {
                                                completedStrokes.add(
                                                    SketchStroke(
                                                        points = activeDragPoints.toList(),
                                                        isSanguine = useSanguinePencil
                                                    )
                                                )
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
                                    .then(drawModifier)
                                    .testTag("tutorial_practice_canvas")
                            ) {
                                drawTutorialPaperGrid(overlayColors.paperGrid)

                                withTransform({
                                    translate(left = pan.x, top = pan.y)
                                    scale(scaleX = zoom, scaleY = zoom, pivot = Offset(size.width * 0.5f, size.height * 0.5f))
                                }) {
                                    // 1. Loomis Angle Template Guide
                                    if (templateOpacity > 0.01f) {
                                        drawLoomisAngleTemplate(
                                            template = selectedTemplate,
                                            stage = renderStage,
                                            opacity = templateOpacity,
                                            colors = overlayColors
                                        )
                                    }

                                    // 2. Learner's Freehand Practice Strokes
                                    val strokesToRender = if (activeDragPoints.size >= 2) {
                                        completedStrokes + SketchStroke(activeDragPoints.toList(), useSanguinePencil)
                                    } else {
                                        completedStrokes
                                    }
                                    for (stroke in strokesToRender) {
                                        if (stroke.points.size < 2) continue
                                        val path = Path().apply {
                                            moveTo(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
                                            for (i in 1 until stroke.points.size) {
                                                lineTo(stroke.points[i].x * size.width, stroke.points[i].y * size.height)
                                            }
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

                            // Floating Sketch vs Pan/Zoom Toggle Pill
                            Surface(
                                onClick = { isPanZoomMode = !isPanZoomMode },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isPanZoomMode) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .testTag("tutorial_draw_pan_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPanZoomMode) Icons.Rounded.PanTool else Icons.Rounded.Brush,
                                        contentDescription = null,
                                        tint = if (isPanZoomMode) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isPanZoomMode) "وضع التكبير والتنقل" else "وضع الرسم المباشر",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isPanZoomMode) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                val coachingDeck: @Composable (Modifier) -> Unit = { deckModifier ->
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = deckModifier
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Drawing tools & template opacity
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    FilterChip(
                                        selected = showFullTemplate,
                                        onClick = { showFullTemplate = !showFullTemplate },
                                        leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(if (showFullTemplate) "كامل القالب" else "خطوة بخطوة") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        modifier = Modifier.testTag("tutorial_full_template_toggle")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = useSanguinePencil,
                                        onClick = { useSanguinePencil = !useSanguinePencil },
                                        leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(if (useSanguinePencil) "قلم أحمر" else "قلم فحم") }
                                    )
                                }
                                item {
                                    FilledTonalButton(
                                        onClick = {
                                            if (completedStrokes.isNotEmpty()) {
                                                completedStrokes.removeAt(completedStrokes.lastIndex)
                                            }
                                        },
                                        enabled = completedStrokes.isNotEmpty(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("tutorial_undo_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.cd_undo), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.undo_stroke))
                                    }
                                }
                                item {
                                    FilledTonalButton(
                                        onClick = { completedStrokes.clear() },
                                        enabled = completedStrokes.isNotEmpty(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("tutorial_clear_button")
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.cd_clear), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.clear_sketch))
                                    }
                                }
                            }

                            // Template Opacity Slider
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "وضوح القالب ${(templateOpacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = templateOpacity,
                                    onValueChange = { templateOpacity = it },
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .testTag("tutorial_opacity_slider")
                                )
                            }

                            // Step Indicator & Progress
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الخطوة ${currentStep.stage} من ${selectedTemplate.steps.size}: ${currentStep.titleAr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = selectedTemplate.angleTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (activeStepIndex + 1).toFloat() / selectedTemplate.steps.size.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            AnimatedContent(targetState = currentStep, label = "tutorial_step_anim") { step ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = step.instructionAr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = step.tipAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }

                            // Step Navigation
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { activeStepIndex = (activeStepIndex - 1).coerceAtLeast(0) },
                                    enabled = activeStepIndex > 0,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tutorial_prev_step_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.step_previous))
                                }
                                Button(
                                    onClick = {
                                        activeStepIndex = (activeStepIndex + 1).coerceAtMost(selectedTemplate.steps.lastIndex)
                                    },
                                    enabled = activeStepIndex < selectedTemplate.steps.lastIndex,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("tutorial_next_step_button")
                                ) {
                                    Text(
                                        text = if (activeStepIndex < selectedTemplate.steps.lastIndex) {
                                            stringResource(R.string.step_next)
                                        } else {
                                            "أتممت التمرين!"
                                        }
                                    )
                                    if (activeStepIndex < selectedTemplate.steps.lastIndex) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        canvasComposable(
                            Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        ) {
                            coachingDeck(Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        canvasComposable(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        coachingDeck(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AngleTemplateCard(
    template: LoomisAngleTemplate,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val overlayColors = LocalAtelierOverlayColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tutorial_template_${template.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Live mini Loomis wireframe diagram for this angle
            Canvas(modifier = Modifier.size(54.dp)) {
                drawLoomisAngleTemplate(
                    template = template,
                    stage = null,
                    opacity = 0.95f,
                    colors = overlayColors,
                    isThumbnail = true
                )
            }
            Text(
                text = template.shortTitleAr,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.angleTag,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

private fun DrawScope.drawTutorialPaperGrid(gridColor: Color) {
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

private fun DrawScope.drawLoomisAngleTemplate(
    template: LoomisAngleTemplate,
    stage: Int?,
    opacity: Float,
    colors: AtelierOverlayColors,
    isThumbnail: Boolean = false
) {
    val scaleFactor = if (isThumbnail) 0.42f else 0.30f
    val r = min(size.width, size.height) * scaleFactor
    val center = Offset(size.width * 0.5f, size.height * (if (isThumbnail) 0.43f else 0.40f))
    val baseStroke = if (isThumbnail) 2.2f else 4.2f
    val dashed = PathEffect.dashPathEffect(floatArrayOf(if (isThumbnail) 5f else 13f, if (isThumbnail) 4f else 9f), 0f)

    fun show(req: Int): Boolean = stage == null || stage >= req
    fun alphaFor(req: Int): Float {
        val stageAlpha = when {
            stage == null -> 0.92f
            stage == req -> 1.0f
            else -> 0.40f
        }
        return (stageAlpha * opacity).coerceIn(0f, 1f)
    }
    fun widthFor(req: Int, mul: Float = 1f): Float =
        if (stage == req && !isThumbnail) baseStroke * mul * 1.45f else baseStroke * mul

    val sideRadiusY = r * 0.667f
    val thirdStep = sideRadiusY
    val crossX = center.x + template.yaw * r
    val crossY = center.y + template.pitch * r
    val hairlineY = crossY - thirdStep
    val noseY = crossY + thirdStep
    val chinY = noseY + thirdStep * (1f - template.pitch * 0.25f)

    // Stage 1: Main Cranial Sphere
    if (show(1)) {
        drawCircle(
            color = colors.sanguine.copy(alpha = 0.06f * opacity),
            radius = r,
            center = center
        )
        drawCircle(
            color = colors.sanguine.copy(alpha = alphaFor(1)),
            radius = r,
            center = center,
            style = Stroke(width = widthFor(1))
        )
    }

    // Stage 2: Cut Side Plane(s)
    if (show(2)) {
        if (template.isFullProfile) {
            // Pure Side Profile: Full centered 2/3 circle
            drawCircle(
                color = colors.blueprint.copy(alpha = 0.10f * opacity),
                radius = sideRadiusY,
                center = center
            )
            drawCircle(
                color = colors.blueprint.copy(alpha = alphaFor(2)),
                radius = sideRadiusY,
                center = center,
                style = Stroke(width = widthFor(2, 0.9f))
            )
            drawLine(
                color = colors.blueprint.copy(alpha = alphaFor(2) * 0.8f),
                start = Offset(center.x - sideRadiusY, center.y),
                end = Offset(center.x + sideRadiusY, center.y),
                strokeWidth = widthFor(2, 0.55f),
                pathEffect = dashed
            )
            drawLine(
                color = colors.blueprint.copy(alpha = alphaFor(2) * 0.8f),
                start = Offset(center.x, center.y - sideRadiusY),
                end = Offset(center.x, center.y + sideRadiusY),
                strokeWidth = widthFor(2, 0.55f),
                pathEffect = dashed
            )
        } else if (abs(template.yaw) < 0.08f) {
            // Pure Front View: Symmetric trimmed slices on both left and right edges
            val sliceX = r * 0.86f
            val sliceHalfH = sqrt((r * r - sliceX * sliceX).coerceAtLeast(0f)).coerceAtLeast(sideRadiusY * 0.85f)
            drawLine(
                color = colors.blueprint.copy(alpha = alphaFor(2)),
                start = Offset(center.x - sliceX, center.y - sliceHalfH),
                end = Offset(center.x - sliceX, center.y + sliceHalfH),
                strokeWidth = widthFor(2, 0.9f)
            )
            drawLine(
                color = colors.blueprint.copy(alpha = alphaFor(2)),
                start = Offset(center.x + sliceX, center.y - sliceHalfH),
                end = Offset(center.x + sliceX, center.y + sliceHalfH),
                strokeWidth = widthFor(2, 0.9f)
            )
        } else {
            // Three-Quarters View: Cut Side-Plane Oval opposite head turn
            val sideDir = if (template.yaw >= 0f) -1f else 1f
            val sideCenter = Offset(center.x + sideDir * r * 0.42f, center.y - template.pitch * r * 0.12f)
            val sideRadiusX = sideRadiusY * (0.45f + abs(template.yaw) * 0.42f)
            drawOval(
                color = colors.blueprint.copy(alpha = 0.11f * opacity),
                topLeft = Offset(sideCenter.x - sideRadiusX, sideCenter.y - sideRadiusY),
                size = Size(sideRadiusX * 2f, sideRadiusY * 2f)
            )
            drawOval(
                color = colors.blueprint.copy(alpha = alphaFor(2)),
                topLeft = Offset(sideCenter.x - sideRadiusX, sideCenter.y - sideRadiusY),
                size = Size(sideRadiusX * 2f, sideRadiusY * 2f),
                style = Stroke(width = widthFor(2, 0.9f))
            )
            drawLine(
                color = colors.blueprint.copy(alpha = alphaFor(2) * 0.8f),
                start = Offset(sideCenter.x - sideRadiusX, sideCenter.y),
                end = Offset(sideCenter.x + sideRadiusX, sideCenter.y),
                strokeWidth = widthFor(2, 0.55f),
                pathEffect = dashed
            )
            drawLine(
                color = colors.blueprint.copy(alpha = alphaFor(2) * 0.8f),
                start = Offset(sideCenter.x, sideCenter.y - sideRadiusY),
                end = Offset(sideCenter.x, sideCenter.y + sideRadiusY),
                strokeWidth = widthFor(2, 0.55f),
                pathEffect = dashed
            )
        }
    }

    // Stage 3: Center Cross (Curved Brow Equator + Vertical Meridian / Front Profile Line)
    if (show(3)) {
        if (template.isFullProfile) {
            val frontX = center.x + r
            drawLine(
                color = colors.gold.copy(alpha = alphaFor(3)),
                start = Offset(center.x - r, center.y),
                end = Offset(frontX + r * 0.14f, center.y),
                strokeWidth = widthFor(3, 0.9f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = colors.sanguine.copy(alpha = alphaFor(3)),
                start = Offset(frontX, hairlineY),
                end = Offset(frontX, chinY),
                strokeWidth = widthFor(3, 0.95f),
                cap = StrokeCap.Round
            )
        } else {
            val browPath = Path().apply {
                moveTo(center.x - r, center.y)
                quadraticTo(center.x, center.y + template.pitch * r * 1.9f, center.x + r, center.y)
            }
            drawPath(
                path = browPath,
                color = colors.gold.copy(alpha = alphaFor(3)),
                style = Stroke(width = widthFor(3, 0.9f), cap = StrokeCap.Round)
            )
            val meridianPath = Path().apply {
                moveTo(center.x, center.y - r)
                quadraticTo(center.x + template.yaw * r * 1.65f, center.y, center.x + template.yaw * r * 0.94f, noseY)
                lineTo(crossX, chinY)
            }
            drawPath(
                path = meridianPath,
                color = colors.sanguine.copy(alpha = alphaFor(3)),
                style = Stroke(width = widthFor(3, 0.95f), cap = StrokeCap.Round)
            )
        }
    }

    // Stage 4: Horizontal Thirds Bands & Ear Quadrant
    if (show(4)) {
        val span = if (template.isFullProfile) r * 1.08f else r * 0.9f
        val hairPath = Path().apply {
            moveTo(center.x - span * 0.78f, hairlineY - template.pitch * r * 0.35f)
            quadraticTo(center.x, hairlineY + template.pitch * r * 0.45f, center.x + span * 0.78f, hairlineY - template.pitch * r * 0.35f)
        }
        val nosePath = Path().apply {
            moveTo(center.x - span * 0.85f, noseY - template.pitch * r * 0.35f)
            quadraticTo(center.x, noseY + template.pitch * r * 0.5f, center.x + span * 0.85f, noseY - template.pitch * r * 0.35f)
        }
        drawPath(hairPath, colors.gold.copy(alpha = alphaFor(4) * 0.85f), style = Stroke(width = widthFor(4, 0.65f), pathEffect = dashed))
        drawPath(nosePath, colors.gold.copy(alpha = alphaFor(4) * 0.88f), style = Stroke(width = widthFor(4, 0.7f), pathEffect = dashed))

        // Ear Oval Anchor
        val earH = thirdStep * 0.92f
        val earW = earH * 0.42f
        if (template.isFullProfile) {
            drawOval(
                color = colors.verdigris.copy(alpha = alphaFor(4)),
                topLeft = Offset(center.x - earW * 1.05f, center.y + earH * 0.05f),
                size = Size(earW, earH),
                style = Stroke(width = widthFor(4, 0.75f))
            )
        } else if (abs(template.yaw) < 0.08f) {
            // Both ears on front view
            drawOval(
                color = colors.verdigris.copy(alpha = alphaFor(4)),
                topLeft = Offset(center.x - r * 0.98f, center.y),
                size = Size(earW * 0.6f, earH),
                style = Stroke(width = widthFor(4, 0.7f))
            )
            drawOval(
                color = colors.verdigris.copy(alpha = alphaFor(4)),
                topLeft = Offset(center.x + r * 0.98f - earW * 0.6f, center.y),
                size = Size(earW * 0.6f, earH),
                style = Stroke(width = widthFor(4, 0.7f))
            )
        } else {
            val sideDir = if (template.yaw >= 0f) -1f else 1f
            val earX = center.x + sideDir * r * 0.56f
            drawOval(
                color = colors.verdigris.copy(alpha = alphaFor(4)),
                topLeft = Offset(earX - earW * 0.5f, center.y - template.pitch * r * 0.1f),
                size = Size(earW, earH),
                style = Stroke(width = widthFor(4, 0.75f))
            )
        }
    }

    // Stage 5: Jawline Drop & Stylized Feature Placement Markers
    if (show(5)) {
        val jawPath = Path().apply {
            if (template.isFullProfile) {
                val frontX = center.x + r
                moveTo(center.x, center.y + sideRadiusY * 0.4f)
                lineTo(center.x + r * 0.12f, noseY + thirdStep * 0.35f)
                lineTo(frontX - r * 0.06f, chinY)
                lineTo(frontX, noseY + thirdStep * 0.45f)
                // Profile nose wedge
                lineTo(frontX + r * 0.24f, noseY - thirdStep * 0.12f)
                lineTo(frontX, center.y + thirdStep * 0.1f)
            } else if (abs(template.yaw) < 0.08f) {
                val sliceX = r * 0.86f
                moveTo(center.x - sliceX, center.y + sideRadiusY * 0.2f)
                lineTo(center.x - r * 0.72f, noseY + thirdStep * 0.35f)
                lineTo(center.x, chinY)
                lineTo(center.x + r * 0.72f, noseY + thirdStep * 0.35f)
                lineTo(center.x + sliceX, center.y + sideRadiusY * 0.2f)
            } else {
                val sideDir = if (template.yaw >= 0f) -1f else 1f
                val sideCenterX = center.x + sideDir * r * 0.42f
                val jawCorner = Offset(sideCenterX, noseY + thirdStep * 0.28f)
                val farCheek = Offset(center.x - sideDir * r * 0.84f, crossY + thirdStep * 0.48f)
                moveTo(sideCenterX, center.y)
                lineTo(jawCorner.x, jawCorner.y)
                lineTo(crossX, chinY)
                lineTo(farCheek.x, farCheek.y)
            }
        }
        drawPath(
            path = jawPath,
            color = colors.verdigris.copy(alpha = alphaFor(5)),
            style = Stroke(width = widthFor(5, 0.9f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
