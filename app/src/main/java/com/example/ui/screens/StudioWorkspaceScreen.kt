package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignCenter
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveToolPanel
import com.example.model.CompareViewMode
import com.example.model.DrawingMethod
import com.example.model.DrawingScaleMetrics
import com.example.model.HeadBounds
import com.example.model.HighlightedMeasurement
import com.example.model.NormalizedPoint
import com.example.model.PaperScalePreset
import com.example.model.PortraitAnalysisResult
import com.example.model.ValueMapMode
import com.example.ui.AnalysisUiState
import com.example.ui.AtelierUiState
import com.example.ui.StudioTab
import com.example.ui.components.CmTransferGridToolPanel
import com.example.ui.components.DrawingCompareToolPanel
import com.example.ui.components.LoomisGuideState
import com.example.ui.components.LoomisInteractiveGuideOverlay
import com.example.ui.components.MeasurementsPanel
import com.example.ui.components.MethodsAcademyPanel
import com.example.ui.components.PortraitDraftingCanvas
import com.example.ui.components.ValueMapToolPanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioWorkspaceScreen(
    uiState: AtelierUiState,
    onBackHome: () -> Unit,
    onPickNewPhoto: () -> Unit,
    onRetryAnalysis: () -> Unit,
    onSelectMethod: (DrawingMethod) -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onToggleConstruction: () -> Unit,
    onToggleLandmarks: () -> Unit,
    onToggleCoordinateBadges: () -> Unit,
    onSelectLandmark: (String?) -> Unit,
    onNextStep: () -> Unit,
    onPrevStep: () -> Unit,
    onJumpStep: (Int) -> Unit,
    onTogglePracticeMode: () -> Unit,
    onTogglePencilColor: () -> Unit,
    onStrokeFinished: (List<NormalizedPoint>) -> Unit,
    onUndoStroke: () -> Unit,
    onClearSketch: () -> Unit,
    onToggleInteractiveLoomisGuide: () -> Unit,
    onUpdateLoomisGuide: (LoomisGuideState) -> Unit,
    onResetLoomisGuide: () -> Unit,
    onOpenTutorialMode: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onSelectPaperScalePreset: (PaperScalePreset) -> Unit,
    onCustomHeadHeightChange: (Float) -> Unit,
    onInspectLandmarkOnCanvas: (String) -> Unit,
    onClearLandmarkFocus: () -> Unit,
    onInspectMeasurementOnCanvas: (HighlightedMeasurement) -> Unit,
    onClearHighlightedMeasurement: () -> Unit,
    onToggleToolPanel: (ActiveToolPanel) -> Unit,
    onCloseToolPanel: () -> Unit,
    onSelectValueMapMode: (ValueMapMode) -> Unit,
    onUpdateValueMapBias: (Float) -> Unit,
    onTogglePlumbLine: () -> Unit,
    onUpdatePlumbLine: (NormalizedPoint) -> Unit,
    onToggleFreeRuler: () -> Unit,
    onUpdateFreeRuler: (NormalizedPoint, NormalizedPoint) -> Unit,
    onToggleCmGrid: () -> Unit,
    onSelectCmGridCellSize: (Float) -> Unit,
    onToggleCmGridDiagonals: () -> Unit,
    onPickCompareDrawing: () -> Unit,
    onClearCompareDrawing: () -> Unit,
    onSelectCompareViewMode: (CompareViewMode) -> Unit,
    onUpdateCompareOpacity: (Float) -> Unit,
    onUpdateCompareSplit: (Float) -> Unit,
    onUpdateCompareOffset: (Float, Float) -> Unit,
    onUpdateCompareScale: (Float) -> Unit,
    onUpdateCompareRotation: (Float) -> Unit,
    onToggleCompareMirror: () -> Unit,
    onResetCompareAlignment: () -> Unit
) {
    BackHandler(onBack = onBackHome)

    val analysisResult = (uiState.analysisState as? AnalysisUiState.Success)?.result

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("workspace_back_button")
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
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (analysisResult != null) {
                            val badge = uiState.activeEngineBadgeAr?.let { " • $it" }.orEmpty()
                            Text(
                                text = "${analysisResult.poseLabelAr}$badge",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenEngineSettings,
                        modifier = Modifier.testTag("workspace_engine_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "إعدادات محرك التحليل"
                        )
                    }
                    FilledTonalButton(
                        onClick = onPickNewPhoto,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("change_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.change_photo),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (analysisResult != null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp
                ) {
                    NavigationBarItem(
                        selected = uiState.activeTab == StudioTab.CANVAS,
                        onClick = { onSelectTab(StudioTab.CANVAS) },
                        icon = { Icon(Icons.Rounded.Architecture, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_canvas)) },
                        modifier = Modifier.testTag("nav_tab_canvas")
                    )
                    NavigationBarItem(
                        selected = uiState.activeTab == StudioTab.STEPS,
                        onClick = { onSelectTab(StudioTab.STEPS) },
                        icon = { Icon(Icons.Rounded.FormatListNumbered, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_steps)) },
                        modifier = Modifier.testTag("nav_tab_steps")
                    )
                    NavigationBarItem(
                        selected = uiState.activeTab == StudioTab.MEASUREMENTS,
                        onClick = { onSelectTab(StudioTab.MEASUREMENTS) },
                        icon = { Icon(Icons.Rounded.Straighten, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_measurements)) },
                        modifier = Modifier.testTag("nav_tab_measurements")
                    )
                    NavigationBarItem(
                        selected = uiState.activeTab == StudioTab.ACADEMY,
                        onClick = { onSelectTab(StudioTab.ACADEMY) },
                        icon = { Icon(Icons.Rounded.AutoStories, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_academy)) },
                        modifier = Modifier.testTag("nav_tab_academy")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState.analysisState) {
                AnalysisUiState.Idle, AnalysisUiState.Analyzing -> {
                    AnalyzingOverlayState(bitmap = uiState.activeBitmap)
                }
                is AnalysisUiState.Error -> {
                    val bitmap = uiState.activeBitmap
                    if (uiState.isInteractiveLoomisGuide && bitmap != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "وضع دليل لوميس اليدوي (دون تحليل سحابي)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledTonalButton(
                                        onClick = onRetryAnalysis,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(stringResource(R.string.error_retry))
                                    }
                                }
                            }
                            LoomisInteractiveGuideOverlay(
                                bitmap = bitmap,
                                guideState = uiState.loomisGuideState,
                                photoOpacity = uiState.photoOpacity,
                                onGuideStateChange = onUpdateLoomisGuide,
                                onResetGuide = onResetLoomisGuide,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    } else {
                        ErrorAnalysisState(
                            message = state.message,
                            canUseManualGuide = bitmap != null,
                            onRetry = onRetryAnalysis,
                            onPickAnother = onPickNewPhoto,
                            onUseManualGuide = onToggleInteractiveLoomisGuide,
                            onOpenEngineSettings = onOpenEngineSettings
                        )
                    }
                }
                is AnalysisUiState.Success -> {
                    val bitmap = uiState.activeBitmap
                    if (bitmap != null) {
                        val activeDrawingScale = remember(state.result, uiState.paperScalePreset, uiState.customHeadHeightCm) {
                            state.result.computeDrawingScale(uiState.paperScalePreset, uiState.customHeadHeightCm)
                        }
                        when (uiState.activeTab) {
                            StudioTab.CANVAS -> CanvasStudioContent(
                                uiState = uiState,
                                analysis = state.result,
                                drawingScale = activeDrawingScale,
                                onSelectMethod = onSelectMethod,
                                onOpacityChange = onOpacityChange,
                                onToggleConstruction = onToggleConstruction,
                                onToggleLandmarks = onToggleLandmarks,
                                onToggleCoordinateBadges = onToggleCoordinateBadges,
                                onSelectLandmark = onSelectLandmark,
                                onClearLandmarkFocus = onClearLandmarkFocus,
                                onClearHighlightedMeasurement = onClearHighlightedMeasurement,
                                onTogglePracticeMode = onTogglePracticeMode,
                                onTogglePencilColor = onTogglePencilColor,
                                onStrokeFinished = onStrokeFinished,
                                onUndoStroke = onUndoStroke,
                                onClearSketch = onClearSketch,
                                onToggleInteractiveLoomisGuide = onToggleInteractiveLoomisGuide,
                                onUpdateLoomisGuide = onUpdateLoomisGuide,
                                onResetLoomisGuide = onResetLoomisGuide,
                                onToggleToolPanel = onToggleToolPanel,
                                onCloseToolPanel = onCloseToolPanel,
                                onSelectValueMapMode = onSelectValueMapMode,
                                onUpdateValueMapBias = onUpdateValueMapBias,
                                onTogglePlumbLine = onTogglePlumbLine,
                                onUpdatePlumbLine = onUpdatePlumbLine,
                                onToggleFreeRuler = onToggleFreeRuler,
                                onUpdateFreeRuler = onUpdateFreeRuler,
                                onToggleCmGrid = onToggleCmGrid,
                                onSelectCmGridCellSize = onSelectCmGridCellSize,
                                onToggleCmGridDiagonals = onToggleCmGridDiagonals,
                                onPickCompareDrawing = onPickCompareDrawing,
                                onClearCompareDrawing = onClearCompareDrawing,
                                onSelectCompareViewMode = onSelectCompareViewMode,
                                onUpdateCompareOpacity = onUpdateCompareOpacity,
                                onUpdateCompareSplit = onUpdateCompareSplit,
                                onUpdateCompareOffset = onUpdateCompareOffset,
                                onUpdateCompareScale = onUpdateCompareScale,
                                onUpdateCompareRotation = onUpdateCompareRotation,
                                onToggleCompareMirror = onToggleCompareMirror,
                                onResetCompareAlignment = onResetCompareAlignment
                            )
                            StudioTab.STEPS -> StepByStepCoachContent(
                                uiState = uiState,
                                analysis = state.result,
                                drawingScale = activeDrawingScale,
                                onSelectMethod = onSelectMethod,
                                onOpacityChange = onOpacityChange,
                                onNextStep = onNextStep,
                                onPrevStep = onPrevStep,
                                onJumpStep = onJumpStep,
                                onTogglePracticeMode = onTogglePracticeMode,
                                onTogglePencilColor = onTogglePencilColor,
                                onStrokeFinished = onStrokeFinished,
                                onUndoStroke = onUndoStroke,
                                onClearSketch = onClearSketch
                            )
                            StudioTab.MEASUREMENTS -> MeasurementsPanel(
                                analysis = state.result,
                                selectedLandmarkId = uiState.selectedLandmarkId,
                                paperScalePreset = uiState.paperScalePreset,
                                customHeadHeightCm = uiState.customHeadHeightCm,
                                onSelectPaperScalePreset = onSelectPaperScalePreset,
                                onCustomHeadHeightChange = onCustomHeadHeightChange,
                                onInspectLandmarkOnCanvas = onInspectLandmarkOnCanvas,
                                onInspectMeasurementOnCanvas = onInspectMeasurementOnCanvas,
                                modifier = Modifier.fillMaxSize()
                            )
                            StudioTab.ACADEMY -> MethodsAcademyPanel(
                                activeMethod = uiState.selectedMethod,
                                onApplyMethod = { method ->
                                    onSelectMethod(method)
                                    onSelectTab(StudioTab.CANVAS)
                                },
                                onOpenTutorialMode = onOpenTutorialMode,
                                analysis = state.result,
                                drawingScale = activeDrawingScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasStudioContent(
    uiState: AtelierUiState,
    analysis: PortraitAnalysisResult,
    drawingScale: DrawingScaleMetrics,
    onSelectMethod: (DrawingMethod) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onToggleConstruction: () -> Unit,
    onToggleLandmarks: () -> Unit,
    onToggleCoordinateBadges: () -> Unit,
    onSelectLandmark: (String?) -> Unit,
    onClearLandmarkFocus: () -> Unit,
    onClearHighlightedMeasurement: () -> Unit,
    onTogglePracticeMode: () -> Unit,
    onTogglePencilColor: () -> Unit,
    onStrokeFinished: (List<NormalizedPoint>) -> Unit,
    onUndoStroke: () -> Unit,
    onClearSketch: () -> Unit,
    onToggleInteractiveLoomisGuide: () -> Unit,
    onUpdateLoomisGuide: (LoomisGuideState) -> Unit,
    onResetLoomisGuide: () -> Unit,
    onToggleToolPanel: (ActiveToolPanel) -> Unit,
    onCloseToolPanel: () -> Unit,
    onSelectValueMapMode: (ValueMapMode) -> Unit,
    onUpdateValueMapBias: (Float) -> Unit,
    onTogglePlumbLine: () -> Unit,
    onUpdatePlumbLine: (NormalizedPoint) -> Unit,
    onToggleFreeRuler: () -> Unit,
    onUpdateFreeRuler: (NormalizedPoint, NormalizedPoint) -> Unit,
    onToggleCmGrid: () -> Unit,
    onSelectCmGridCellSize: (Float) -> Unit,
    onToggleCmGridDiagonals: () -> Unit,
    onPickCompareDrawing: () -> Unit,
    onClearCompareDrawing: () -> Unit,
    onSelectCompareViewMode: (CompareViewMode) -> Unit,
    onUpdateCompareOpacity: (Float) -> Unit,
    onUpdateCompareSplit: (Float) -> Unit,
    onUpdateCompareOffset: (Float, Float) -> Unit,
    onUpdateCompareScale: (Float) -> Unit,
    onUpdateCompareRotation: (Float) -> Unit,
    onToggleCompareMirror: () -> Unit,
    onResetCompareAlignment: () -> Unit
) {
    val bitmap = uiState.activeBitmap ?: return
    val selectedLandmark = remember(analysis.landmarks, uiState.selectedLandmarkId) {
        analysis.landmarks.firstOrNull { it.id == uiState.selectedLandmarkId }
    }
    val headBounds = remember(analysis) { analysis.computeHeadBounds() }
    val highlighted = uiState.highlightedMeasurement

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (uiState.isInteractiveLoomisGuide) {
                    LoomisInteractiveGuideOverlay(
                        bitmap = bitmap,
                        guideState = uiState.loomisGuideState,
                        photoOpacity = uiState.photoOpacity,
                        onGuideStateChange = onUpdateLoomisGuide,
                        onResetGuide = onResetLoomisGuide,
                        drawingScale = drawingScale,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .padding(12.dp)
                    )
                } else {
                    PortraitDraftingCanvas(
                        bitmap = bitmap,
                        analysis = analysis,
                        selectedMethod = uiState.selectedMethod,
                        photoOpacity = uiState.photoOpacity,
                        showConstruction = uiState.showConstruction,
                        showLandmarks = uiState.showLandmarks,
                        showCoordinateBadges = uiState.showCoordinateBadges,
                        selectedLandmarkId = uiState.selectedLandmarkId,
                        progressiveStage = null,
                        isPracticeSketchMode = uiState.isPracticeSketchMode,
                        useSanguinePencil = uiState.useSanguinePencil,
                        sketchStrokes = uiState.sketchStrokes,
                        onLandmarkSelected = onSelectLandmark,
                        onStrokeFinished = onStrokeFinished,
                        drawingScale = drawingScale,
                        highlightedMeasurement = highlighted,
                        isFocusHighlightActive = uiState.isLandmarkFocusActive,
                        valueMapBitmap = uiState.valueMapBitmap,
                        cmGridState = uiState.cmGridState,
                        plumbLineState = uiState.plumbLineState,
                        onUpdatePlumbLine = onUpdatePlumbLine,
                        freeRulerState = uiState.freeRulerState,
                        onUpdateFreeRuler = onUpdateFreeRuler,
                        compareBitmap = uiState.compareBitmap,
                        drawingCompareState = uiState.drawingCompareState,
                        onUpdateCompareOffset = onUpdateCompareOffset,
                        onUpdateCompareSplit = onUpdateCompareSplit,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MethodSelectorRow(uiState.selectedMethod, onSelectMethod)
                    if (highlighted != null) {
                        HighlightedMeasurementBanner(
                            measurement = highlighted,
                            onClear = onClearHighlightedMeasurement
                        )
                    } else {
                        SelectedLandmarkInspectorCard(
                            landmark = selectedLandmark,
                            drawingScale = drawingScale,
                            headBounds = headBounds,
                            isFocusActive = uiState.isLandmarkFocusActive,
                            onClearFocus = onClearLandmarkFocus
                        )
                    }
                    DraftingControlDeck(
                        uiState = uiState,
                        drawingScale = drawingScale,
                        onOpacityChange = onOpacityChange,
                        onToggleConstruction = onToggleConstruction,
                        onToggleLandmarks = onToggleLandmarks,
                        onToggleCoordinateBadges = onToggleCoordinateBadges,
                        onTogglePracticeMode = onTogglePracticeMode,
                        onTogglePencilColor = onTogglePencilColor,
                        onUndoStroke = onUndoStroke,
                        onClearSketch = onClearSketch,
                        onToggleInteractiveLoomisGuide = onToggleInteractiveLoomisGuide,
                        onToggleToolPanel = onToggleToolPanel,
                        onCloseToolPanel = onCloseToolPanel,
                        onSelectValueMapMode = onSelectValueMapMode,
                        onUpdateValueMapBias = onUpdateValueMapBias,
                        onTogglePlumbLine = onTogglePlumbLine,
                        onToggleFreeRuler = onToggleFreeRuler,
                        onToggleCmGrid = onToggleCmGrid,
                        onSelectCmGridCellSize = onSelectCmGridCellSize,
                        onToggleCmGridDiagonals = onToggleCmGridDiagonals,
                        onPickCompareDrawing = onPickCompareDrawing,
                        onClearCompareDrawing = onClearCompareDrawing,
                        onSelectCompareViewMode = onSelectCompareViewMode,
                        onUpdateCompareOpacity = onUpdateCompareOpacity,
                        onUpdateCompareSplit = onUpdateCompareSplit,
                        onUpdateCompareScale = onUpdateCompareScale,
                        onUpdateCompareRotation = onUpdateCompareRotation,
                        onToggleCompareMirror = onToggleCompareMirror,
                        onResetCompareAlignment = onResetCompareAlignment
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                MethodSelectorRow(
                    selectedMethod = uiState.selectedMethod,
                    onSelectMethod = onSelectMethod,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    if (uiState.isInteractiveLoomisGuide) {
                        LoomisInteractiveGuideOverlay(
                            bitmap = bitmap,
                            guideState = uiState.loomisGuideState,
                            photoOpacity = uiState.photoOpacity,
                            onGuideStateChange = onUpdateLoomisGuide,
                            onResetGuide = onResetLoomisGuide,
                            drawingScale = drawingScale,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PortraitDraftingCanvas(
                            bitmap = bitmap,
                            analysis = analysis,
                            selectedMethod = uiState.selectedMethod,
                            photoOpacity = uiState.photoOpacity,
                            showConstruction = uiState.showConstruction,
                            showLandmarks = uiState.showLandmarks,
                            showCoordinateBadges = uiState.showCoordinateBadges,
                            selectedLandmarkId = uiState.selectedLandmarkId,
                            progressiveStage = null,
                            isPracticeSketchMode = uiState.isPracticeSketchMode,
                            useSanguinePencil = uiState.useSanguinePencil,
                            sketchStrokes = uiState.sketchStrokes,
                            onLandmarkSelected = onSelectLandmark,
                            onStrokeFinished = onStrokeFinished,
                            drawingScale = drawingScale,
                            highlightedMeasurement = highlighted,
                            isFocusHighlightActive = uiState.isLandmarkFocusActive,
                            valueMapBitmap = uiState.valueMapBitmap,
                            cmGridState = uiState.cmGridState,
                            plumbLineState = uiState.plumbLineState,
                            onUpdatePlumbLine = onUpdatePlumbLine,
                            freeRulerState = uiState.freeRulerState,
                            onUpdateFreeRuler = onUpdateFreeRuler,
                            compareBitmap = uiState.compareBitmap,
                            drawingCompareState = uiState.drawingCompareState,
                            onUpdateCompareOffset = onUpdateCompareOffset,
                            onUpdateCompareSplit = onUpdateCompareSplit,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (highlighted != null) {
                            HighlightedMeasurementBanner(
                                measurement = highlighted,
                                onClear = onClearHighlightedMeasurement,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                                    .fillMaxWidth()
                            )
                        } else if (selectedLandmark != null && uiState.showLandmarks && !uiState.plumbLineState.enabled && !uiState.freeRulerState.enabled && !uiState.drawingCompareState.enabled) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                border = BorderStroke(
                                    width = if (uiState.isLandmarkFocusActive) 1.5.dp else 1.dp,
                                    color = if (uiState.isLandmarkFocusActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                ),
                                tonalElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        start = 12.dp,
                                        end = if (uiState.isLandmarkFocusActive) 4.dp else 12.dp,
                                        top = 8.dp,
                                        bottom = 8.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = selectedLandmark.nameAr,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (uiState.isLandmarkFocusActive) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "مُميَّز",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = drawingScale.toHeadVerticalLabelAr(selectedLandmark.point, headBounds),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = drawingScale.toHeadSidesLabelAr(selectedLandmark.point, headBounds),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (uiState.isLandmarkFocusActive) {
                                        IconButton(
                                            onClick = onClearLandmarkFocus,
                                            modifier = Modifier.testTag("clear_landmark_focus_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "إظهار جميع الخطوط",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DraftingControlDeck(
                    uiState = uiState,
                    drawingScale = drawingScale,
                    onOpacityChange = onOpacityChange,
                    onToggleConstruction = onToggleConstruction,
                    onToggleLandmarks = onToggleLandmarks,
                    onToggleCoordinateBadges = onToggleCoordinateBadges,
                    onTogglePracticeMode = onTogglePracticeMode,
                    onTogglePencilColor = onTogglePencilColor,
                    onUndoStroke = onUndoStroke,
                    onClearSketch = onClearSketch,
                    onToggleInteractiveLoomisGuide = onToggleInteractiveLoomisGuide,
                    onToggleToolPanel = onToggleToolPanel,
                    onCloseToolPanel = onCloseToolPanel,
                    onSelectValueMapMode = onSelectValueMapMode,
                    onUpdateValueMapBias = onUpdateValueMapBias,
                    onTogglePlumbLine = onTogglePlumbLine,
                    onToggleFreeRuler = onToggleFreeRuler,
                    onToggleCmGrid = onToggleCmGrid,
                    onSelectCmGridCellSize = onSelectCmGridCellSize,
                    onToggleCmGridDiagonals = onToggleCmGridDiagonals,
                    onPickCompareDrawing = onPickCompareDrawing,
                    onClearCompareDrawing = onClearCompareDrawing,
                    onSelectCompareViewMode = onSelectCompareViewMode,
                    onUpdateCompareOpacity = onUpdateCompareOpacity,
                    onUpdateCompareSplit = onUpdateCompareSplit,
                    onUpdateCompareScale = onUpdateCompareScale,
                    onUpdateCompareRotation = onUpdateCompareRotation,
                    onToggleCompareMirror = onToggleCompareMirror,
                    onResetCompareAlignment = onResetCompareAlignment,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun StepByStepCoachContent(
    uiState: AtelierUiState,
    analysis: PortraitAnalysisResult,
    drawingScale: DrawingScaleMetrics,
    onSelectMethod: (DrawingMethod) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onNextStep: () -> Unit,
    onPrevStep: () -> Unit,
    onJumpStep: (Int) -> Unit,
    onTogglePracticeMode: () -> Unit,
    onTogglePencilColor: () -> Unit,
    onStrokeFinished: (List<NormalizedPoint>) -> Unit,
    onUndoStroke: () -> Unit,
    onClearSketch: () -> Unit
) {
    val bitmap = uiState.activeBitmap ?: return
    val steps = analysis.steps
    val safeIndex = uiState.currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps[safeIndex]
    val liveCmStepCue = remember(analysis, currentStep.visualStage, drawingScale) {
        analysis.liveStepCueCm(currentStep.visualStage, drawingScale)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Step Progress Timeline Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            itemsIndexed(steps) { idx, step ->
                val isCurrent = idx == safeIndex
                val isDone = idx < safeIndex
                FilterChip(
                    selected = isCurrent,
                    onClick = { onJumpStep(idx) },
                    label = {
                        Text(
                            text = "${step.stepNumber}. ${step.titleAr.take(14)}",
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = if (isDone) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.testTag("step_pill_${step.stepNumber}")
                )
            }
        }

        // Progressive Synced Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
        ) {
            PortraitDraftingCanvas(
                bitmap = bitmap,
                analysis = analysis,
                selectedMethod = uiState.selectedMethod,
                photoOpacity = uiState.photoOpacity,
                showConstruction = true,
                showLandmarks = true,
                showCoordinateBadges = false,
                selectedLandmarkId = null,
                progressiveStage = currentStep.visualStage,
                isPracticeSketchMode = uiState.isPracticeSketchMode,
                useSanguinePencil = uiState.useSanguinePencil,
                sketchStrokes = uiState.sketchStrokes,
                onLandmarkSelected = {},
                onStrokeFinished = onStrokeFinished,
                drawingScale = drawingScale,
                modifier = Modifier.fillMaxSize()
            )

            // Practice Sketch floating mini toolbar inside Step mode
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.isPracticeSketchMode) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    tonalElevation = 4.dp
                ) {
                    IconButton(
                        onClick = onTogglePracticeMode,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("step_practice_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Brush,
                            contentDescription = stringResource(R.string.practice_sketch_on),
                            tint = if (uiState.isPracticeSketchMode) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (uiState.isPracticeSketchMode) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Row {
                            IconButton(onClick = onTogglePencilColor, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = if (uiState.useSanguinePencil) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onUndoStroke,
                                enabled = uiState.sketchStrokes.isNotEmpty(),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.cd_undo))
                            }
                            IconButton(
                                onClick = onClearSketch,
                                enabled = uiState.sketchStrokes.isNotEmpty(),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.cd_clear))
                            }
                        }
                    }
                }
            }
        }

        // Guided Step Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الخطوة ${currentStep.stepNumber} من ${steps.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Text(
                            text = liveCmStepCue,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (safeIndex + 1).toFloat() / steps.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                AnimatedContent(targetState = currentStep, label = "step_transition") { step ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = step.titleAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = step.instructionAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (step.keyTipAr.isNotBlank()) {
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
                                    text = step.keyTipAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                // Compact Opacity Slider for tracing comfort
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "شفافية الصورة ${(uiState.photoOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = uiState.photoOpacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Previous / Next Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrevStep,
                        enabled = safeIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("step_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.step_previous))
                    }
                    Button(
                        onClick = onNextStep,
                        enabled = safeIndex < steps.lastIndex,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("step_next_button")
                    ) {
                        Text(
                            text = if (safeIndex < steps.lastIndex) stringResource(R.string.step_next)
                            else stringResource(R.string.step_completed)
                        )
                        if (safeIndex < steps.lastIndex) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodSelectorRow(
    selectedMethod: DrawingMethod,
    onSelectMethod: (DrawingMethod) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(DrawingMethod.entries) { method ->
            val selected = method == selectedMethod
            FilterChip(
                selected = selected,
                onClick = { onSelectMethod(method) },
                label = {
                    Text(
                        text = method.titleAr,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("method_chip_${method.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun HighlightedMeasurementBanner(
    measurement: HighlightedMeasurement,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        tonalElevation = 6.dp,
        modifier = modifier.testTag("highlighted_measurement_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = measurement.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = measurement.valueLabelAr,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = measurement.subtitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.testTag("clear_highlighted_measurement_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "إغلاق تحديد القياس",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SelectedLandmarkInspectorCard(
    landmark: com.example.model.LandmarkPoint?,
    drawingScale: DrawingScaleMetrics,
    headBounds: HeadBounds,
    isFocusActive: Boolean = false,
    onClearFocus: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isFocusActive) 1.5.dp else 1.dp,
            color = if (isFocusActive) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (landmark != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = landmark.nameAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (isFocusActive) {
                        IconButton(
                            onClick = onClearFocus,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("clear_landmark_focus_wide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إظهار جميع الخطوط",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = drawingScale.toHeadVerticalLabelAr(landmark.point, headBounds),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = drawingScale.toHeadSidesLabelAr(landmark.point, headBounds),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = landmark.noteAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = stringResource(R.string.landmark_tap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DraftingControlDeck(
    uiState: AtelierUiState,
    drawingScale: DrawingScaleMetrics,
    onOpacityChange: (Float) -> Unit,
    onToggleConstruction: () -> Unit,
    onToggleLandmarks: () -> Unit,
    onToggleCoordinateBadges: () -> Unit,
    onTogglePracticeMode: () -> Unit,
    onTogglePencilColor: () -> Unit,
    onUndoStroke: () -> Unit,
    onClearSketch: () -> Unit,
    onToggleInteractiveLoomisGuide: () -> Unit,
    onToggleToolPanel: (ActiveToolPanel) -> Unit,
    onCloseToolPanel: () -> Unit,
    onSelectValueMapMode: (ValueMapMode) -> Unit,
    onUpdateValueMapBias: (Float) -> Unit,
    onTogglePlumbLine: () -> Unit,
    onToggleFreeRuler: () -> Unit,
    onToggleCmGrid: () -> Unit,
    onSelectCmGridCellSize: (Float) -> Unit,
    onToggleCmGridDiagonals: () -> Unit,
    onPickCompareDrawing: () -> Unit,
    onClearCompareDrawing: () -> Unit,
    onSelectCompareViewMode: (CompareViewMode) -> Unit,
    onUpdateCompareOpacity: (Float) -> Unit,
    onUpdateCompareSplit: (Float) -> Unit,
    onUpdateCompareScale: (Float) -> Unit,
    onUpdateCompareRotation: (Float) -> Unit,
    onToggleCompareMirror: () -> Unit,
    onResetCompareAlignment: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Contextual Tool Drawer (Value Map, cm Transfer Grid, or Paper Drawing Compare)
            when (uiState.activeToolPanel) {
                ActiveToolPanel.VALUE_MAP -> ValueMapToolPanel(
                    state = uiState.valueMapState,
                    onSelectMode = onSelectValueMapMode,
                    onThresholdBiasChange = onUpdateValueMapBias,
                    onClosePanel = onCloseToolPanel
                )
                ActiveToolPanel.CM_GRID -> CmTransferGridToolPanel(
                    state = uiState.cmGridState,
                    drawingScale = drawingScale,
                    onToggleEnabled = onToggleCmGrid,
                    onSelectCellSizeCm = onSelectCmGridCellSize,
                    onToggleDiagonals = onToggleCmGridDiagonals,
                    onClosePanel = onCloseToolPanel
                )
                ActiveToolPanel.COMPARE -> DrawingCompareToolPanel(
                    state = uiState.drawingCompareState,
                    hasCompareBitmap = uiState.compareBitmap != null,
                    onPickDrawingPhoto = onPickCompareDrawing,
                    onClearDrawingPhoto = onClearCompareDrawing,
                    onSelectViewMode = onSelectCompareViewMode,
                    onOpacityChange = onUpdateCompareOpacity,
                    onSplitFractionChange = onUpdateCompareSplit,
                    onScaleChange = onUpdateCompareScale,
                    onRotationChange = onUpdateCompareRotation,
                    onToggleMirror = onToggleCompareMirror,
                    onResetAlignment = onResetCompareAlignment,
                    onClosePanel = onCloseToolPanel
                )
                ActiveToolPanel.NONE -> Unit
            }

            if (uiState.activeToolPanel == ActiveToolPanel.NONE) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.photo_opacity_label)} ${(uiState.photoOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = uiState.photoOpacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("photo_opacity_slider")
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Value / Notan Shadow Map Tool
                item {
                    val active = uiState.valueMapState.isActive || uiState.activeToolPanel == ActiveToolPanel.VALUE_MAP
                    FilterChip(
                        selected = active,
                        onClick = { onToggleToolPanel(ActiveToolPanel.VALUE_MAP) },
                        leadingIcon = { Icon(Icons.Rounded.Contrast, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                if (uiState.valueMapState.isActive) "ظلال: ${uiState.valueMapState.mode.shortTitleAr}"
                                else "خريطة الظل"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("tool_chip_value_map")
                    )
                }

                // 2a. Interactive Plumb Line Tool
                item {
                    FilterChip(
                        selected = uiState.plumbLineState.enabled,
                        onClick = onTogglePlumbLine,
                        leadingIcon = { Icon(Icons.Rounded.VerticalAlignCenter, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("شاقول") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier.testTag("tool_chip_plumb_line")
                    )
                }

                // 2b. Interactive Free cm Caliper Ruler Tool
                item {
                    FilterChip(
                        selected = uiState.freeRulerState.enabled,
                        onClick = onToggleFreeRuler,
                        leadingIcon = { Icon(Icons.Rounded.LinearScale, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("مسطرة حرة") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("tool_chip_free_ruler")
                    )
                }

                // 3. Labeled Centimeter Transfer Grid (A1, B2...)
                item {
                    val active = uiState.cmGridState.enabled || uiState.activeToolPanel == ActiveToolPanel.CM_GRID
                    FilterChip(
                        selected = active,
                        onClick = { onToggleToolPanel(ActiveToolPanel.CM_GRID) },
                        leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                if (uiState.cmGridState.enabled) "شبكة ${uiState.cmGridState.cellSizeCm.roundToInt()} سم"
                                else "شبكة سم"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("tool_chip_cm_grid")
                    )
                }

                // 5. Paper Drawing Compare Overlay Tool
                item {
                    val active = (uiState.drawingCompareState.enabled && uiState.compareBitmap != null) ||
                        uiState.activeToolPanel == ActiveToolPanel.COMPARE
                    FilterChip(
                        selected = active,
                        onClick = { onToggleToolPanel(ActiveToolPanel.COMPARE) },
                        leadingIcon = { Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("مقارنة رسمتك") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("tool_chip_compare_drawing")
                    )
                }

                item {
                    FilterChip(
                        selected = uiState.isInteractiveLoomisGuide,
                        onClick = onToggleInteractiveLoomisGuide,
                        leadingIcon = {
                            Icon(Icons.Rounded.Architecture, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(if (uiState.isInteractiveLoomisGuide) "إنهاء دليل لوميس" else "دليل لوميس التفاعلي")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("interactive_loomis_guide_toggle")
                    )
                }

                item {
                    FilterChip(
                        selected = uiState.isPracticeSketchMode,
                        onClick = onTogglePracticeMode,
                        leadingIcon = {
                            Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(if (uiState.isPracticeSketchMode) "إيقاف الرسم" else "جرّب الرسم")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("practice_sketch_toggle")
                    )
                }

                if (uiState.isPracticeSketchMode) {
                    item {
                        FilterChip(
                            selected = uiState.useSanguinePencil,
                            onClick = onTogglePencilColor,
                            label = { Text(if (uiState.useSanguinePencil) "قلم أحمر دموي" else "قلم فحم") }
                        )
                    }
                    item {
                        FilledTonalButton(
                            onClick = onUndoStroke,
                            enabled = uiState.sketchStrokes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.undo_stroke))
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onClearSketch,
                            enabled = uiState.sketchStrokes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.clear_sketch))
                        }
                    }
                } else {
                    item {
                        FilterChip(
                            selected = uiState.showConstruction,
                            onClick = onToggleConstruction,
                            leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("خطوط البناء") },
                            modifier = Modifier.testTag("toggle_construction_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = uiState.showLandmarks,
                            onClick = onToggleLandmarks,
                            leadingIcon = { Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("نقاط الملامح") },
                            modifier = Modifier.testTag("toggle_landmarks_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = uiState.showCoordinateBadges,
                            onClick = onToggleCoordinateBadges,
                            label = { Text("قياسات سم") },
                            modifier = Modifier.testTag("toggle_coords_chip")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyzingOverlayState(bitmap: android.graphics.Bitmap?) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                contentDescription = stringResource(R.string.cd_portrait_preview),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .alpha(0.26f)
            )
        }
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .padding(28.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(R.string.analyzing_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.analyzing_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ErrorAnalysisState(
    message: String,
    canUseManualGuide: Boolean,
    onRetry: () -> Unit,
    onPickAnother: () -> Unit,
    onUseManualGuide: () -> Unit,
    onOpenEngineSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = "تعذر إتمام التحليل الهندسي",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickAnother,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.change_photo))
                    }
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("retry_analysis_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.error_retry))
                    }
                }
                OutlinedButton(
                    onClick = onOpenEngineSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("error_open_engine_settings_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تبديل محرك التحليل (ML Kit / مفتاح Gemini)")
                }
                if (canUseManualGuide) {
                    FilledTonalButton(
                        onClick = onUseManualGuide,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("error_use_manual_loomis_button")
                    ) {
                        Icon(Icons.Rounded.Architecture, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استخدم دليل لوميس التفاعلي يدوياً على الصورة")
                    }
                }
            }
        }
    }
}
