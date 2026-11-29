package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AnalysisEngineConfig
import com.example.data.AnalysisEngineMode
import com.example.data.AnalysisEnginePreferences
import com.example.data.BitmapUtils
import com.example.data.PortraitAnalysisRepository
import com.example.data.PortraitValueMapProcessor
import com.example.model.ActiveToolPanel
import com.example.model.CmTransferGridState
import com.example.model.CompareViewMode
import com.example.model.DrawingCompareState
import com.example.model.DrawingMethod
import com.example.model.FreeRulerState
import com.example.model.HighlightedMeasurement
import com.example.model.NormalizedPoint
import com.example.model.PaperScalePreset
import com.example.model.PlumbLineState
import com.example.model.PortraitAnalysisResult
import com.example.model.SketchStroke
import com.example.model.StudioSamplePortrait
import com.example.model.ValueMapMode
import com.example.model.ValueMapState
import com.example.ui.components.LoomisGuideState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AtelierViewModel"

enum class StudioTab {
    CANVAS,
    STEPS,
    MEASUREMENTS,
    ACADEMY
}

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Analyzing : AnalysisUiState
    data class Success(val result: PortraitAnalysisResult) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

data class AtelierUiState(
    val activeBitmap: Bitmap? = null,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val selectedMethod: DrawingMethod = DrawingMethod.LOOMIS,
    val activeTab: StudioTab = StudioTab.CANVAS,
    val photoOpacity: Float = 0.72f,
    val showConstruction: Boolean = true,
    val showLandmarks: Boolean = true,
    val showCoordinateBadges: Boolean = false,
    val selectedLandmarkId: String? = null,
    val currentStepIndex: Int = 0,
    val isPracticeSketchMode: Boolean = false,
    val useSanguinePencil: Boolean = true,
    val sketchStrokes: List<SketchStroke> = emptyList(),
    val isInteractiveLoomisGuide: Boolean = false,
    val loomisGuideState: LoomisGuideState = LoomisGuideState(),
    val isInTutorialMode: Boolean = false,
    val isInAcademyPreview: Boolean = false,
    val isInWorkspace: Boolean = false,
    val engineConfig: AnalysisEngineConfig = AnalysisEngineConfig(),
    val isFirebaseReady: Boolean = false,
    val activeEngineBadgeAr: String? = null,
    val fallbackNoticeAr: String? = null,
    val showEngineSettingsDialog: Boolean = false,
    val paperScalePreset: PaperScalePreset = PaperScalePreset.A4,
    val customHeadHeightCm: Float? = null,
    val highlightedMeasurement: HighlightedMeasurement? = null,
    val isLandmarkFocusActive: Boolean = false,
    val valueMapState: ValueMapState = ValueMapState(),
    val valueMapBitmap: Bitmap? = null,
    val plumbLineState: PlumbLineState = PlumbLineState(),
    val freeRulerState: FreeRulerState = FreeRulerState(),
    val cmGridState: CmTransferGridState = CmTransferGridState(),
    val compareBitmap: Bitmap? = null,
    val drawingCompareState: DrawingCompareState = DrawingCompareState(),
    val activeToolPanel: ActiveToolPanel = ActiveToolPanel.NONE
) {
    val studioSamples: List<StudioSamplePortrait>
        get() = listOf(
            StudioSamplePortrait(
                id = "three_quarter",
                titleAr = "بورتريه ثلاثة أرباع",
                subtitleAr = "مثالي لتعلم قص المستوى الجانبي بطريقة لوميس وبناء الفك",
                poseTagAr = "زاوية 3/4",
                drawableRes = R.drawable.img_sample_portrait_three_quarter_1795843660335
            ),
            StudioSamplePortrait(
                id = "front_classic",
                titleAr = "بورتريه أمامي متوازن",
                subtitleAr = "مثالي لقياس قاعدة الأثلاث ووحدة العين ومستويات أسارو",
                poseTagAr = "وضعية أمامية",
                drawableRes = R.drawable.img_sample_portrait_front_1795843659103
            )
        )
}

class AtelierViewModel(
    private val repository: PortraitAnalysisRepository = PortraitAnalysisRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AtelierUiState())
    val uiState: StateFlow<AtelierUiState> = _uiState.asStateFlow()

    private var settingsInitialized = false
    private var valueMapJob: Job? = null

    fun initializeSettings(context: Context) {
        if (settingsInitialized) return
        settingsInitialized = true
        val appContext = context.applicationContext
        val prefs = AnalysisEnginePreferences(appContext)
        val config = prefs.load()
        val firebaseReady = repository.isFirebaseReady(appContext)
        _uiState.update {
            it.copy(
                engineConfig = config,
                isFirebaseReady = firebaseReady
            )
        }
    }

    fun openEngineSettings() {
        _uiState.update { it.copy(showEngineSettingsDialog = true) }
    }

    fun closeEngineSettings() {
        _uiState.update { it.copy(showEngineSettingsDialog = false) }
    }

    fun saveEngineSettings(
        context: Context,
        mode: AnalysisEngineMode,
        personalApiKey: String,
        geminiModelName: String
    ) {
        val appContext = context.applicationContext
        val prefs = AnalysisEnginePreferences(appContext)
        prefs.saveMode(mode)
        if (personalApiKey.isBlank()) {
            prefs.clearPersonalApiKey()
        } else {
            prefs.savePersonalApiKey(personalApiKey)
        }
        prefs.saveGeminiModelName(geminiModelName)
        val updatedConfig = prefs.load()
        _uiState.update {
            it.copy(
                engineConfig = updatedConfig,
                isFirebaseReady = repository.isFirebaseReady(appContext),
                showEngineSettingsDialog = false
            )
        }
    }

    suspend fun testGeminiModelConnection(
        apiKey: String,
        modelName: String
    ): Result<String> = repository.testPersonalGeminiModel(apiKey, modelName)

    fun dismissFallbackNotice() {
        _uiState.update { it.copy(fallbackNoticeAr = null) }
    }

    fun analyzeFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        initializeSettings(appContext)
        valueMapJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInWorkspace = true,
                    isInAcademyPreview = false,
                    isInTutorialMode = false,
                    isInteractiveLoomisGuide = false,
                    analysisState = AnalysisUiState.Analyzing,
                    activeEngineBadgeAr = null,
                    fallbackNoticeAr = null,
                    selectedLandmarkId = null,
                    highlightedMeasurement = null,
                    isLandmarkFocusActive = false,
                    valueMapState = ValueMapState(),
                    valueMapBitmap = null,
                    plumbLineState = PlumbLineState(),
                    freeRulerState = FreeRulerState(),
                    compareBitmap = null,
                    drawingCompareState = DrawingCompareState(),
                    activeToolPanel = ActiveToolPanel.NONE,
                    currentStepIndex = 0,
                    sketchStrokes = emptyList(),
                    isPracticeSketchMode = false
                )
            }
            try {
                val bitmap = BitmapUtils.loadBitmapFromUri(appContext, uri)
                _uiState.update { it.copy(activeBitmap = bitmap) }
                runAnalysis(appContext, bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load selected image URI", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            e.localizedMessage ?: "تعذر قراءة الصورة من المعرض. يرجى اختيار صورة أخرى."
                        )
                    )
                }
            }
        }
    }

    fun analyzeSample(context: Context, sample: StudioSamplePortrait) {
        val appContext = context.applicationContext
        initializeSettings(appContext)
        valueMapJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInWorkspace = true,
                    isInAcademyPreview = false,
                    isInTutorialMode = false,
                    isInteractiveLoomisGuide = false,
                    analysisState = AnalysisUiState.Analyzing,
                    activeEngineBadgeAr = null,
                    fallbackNoticeAr = null,
                    selectedLandmarkId = null,
                    highlightedMeasurement = null,
                    isLandmarkFocusActive = false,
                    valueMapState = ValueMapState(),
                    valueMapBitmap = null,
                    plumbLineState = PlumbLineState(),
                    freeRulerState = FreeRulerState(),
                    compareBitmap = null,
                    drawingCompareState = DrawingCompareState(),
                    activeToolPanel = ActiveToolPanel.NONE,
                    currentStepIndex = 0,
                    sketchStrokes = emptyList(),
                    isPracticeSketchMode = false
                )
            }
            try {
                val bitmap = BitmapUtils.loadBitmapFromDrawable(appContext, sample.drawableRes)
                _uiState.update { it.copy(activeBitmap = bitmap) }
                runAnalysis(appContext, bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load sample portrait", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            e.localizedMessage ?: "تعذر تحميل الصورة المرجعية."
                        )
                    )
                }
            }
        }
    }

    fun retryAnalysis(context: Context) {
        val appContext = context.applicationContext
        val bitmap = _uiState.value.activeBitmap ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Analyzing,
                    isInteractiveLoomisGuide = false,
                    fallbackNoticeAr = null
                )
            }
            runAnalysis(appContext, bitmap)
        }
    }

    private suspend fun runAnalysis(context: Context, bitmap: Bitmap) {
        try {
            val config = _uiState.value.engineConfig
            val outcome = withTimeout(60_000L) {
                repository.analyzePortrait(
                    context = context,
                    bitmap = bitmap,
                    config = config
                )
            }
            val result = outcome.result
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Success(result),
                    activeEngineBadgeAr = outcome.engineBadgeAr,
                    fallbackNoticeAr = outcome.fallbackNoticeAr,
                    currentStepIndex = 0,
                    selectedLandmarkId = result.landmarks.firstOrNull { lm -> lm.id == "glabella" }?.id,
                    loomisGuideState = LoomisGuideState.fromAnalysis(result),
                    isInteractiveLoomisGuide = false
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Portrait analysis timed out", e)
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Error(
                        "استغرق تحليل الصورة وقتاً أطول من المعتاد (60 ثانية). تحقق من الاتصال أو اختر التحليل المحلي (ML Kit) من الإعدادات."
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Portrait analysis failed", e)
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Error(
                        e.localizedMessage ?: "حدث خطأ أثناء تحليل الصورة. يرجى المحاولة مرة أخرى."
                    )
                )
            }
        }
    }

    fun selectMethod(method: DrawingMethod) {
        _uiState.update {
            it.copy(
                selectedMethod = method,
                isInteractiveLoomisGuide = if (method != DrawingMethod.LOOMIS) false else it.isInteractiveLoomisGuide
            )
        }
    }

    fun toggleInteractiveLoomisGuide() {
        _uiState.update { state ->
            val entering = !state.isInteractiveLoomisGuide
            val initializedGuide = if (entering && state.analysisState is AnalysisUiState.Success) {
                LoomisGuideState.fromAnalysis(state.analysisState.result)
            } else {
                state.loomisGuideState
            }
            state.copy(
                isInteractiveLoomisGuide = entering,
                selectedMethod = if (entering) DrawingMethod.LOOMIS else state.selectedMethod,
                isPracticeSketchMode = if (entering) false else state.isPracticeSketchMode,
                highlightedMeasurement = if (entering) null else state.highlightedMeasurement,
                isLandmarkFocusActive = if (entering) false else state.isLandmarkFocusActive,
                plumbLineState = if (entering) state.plumbLineState.copy(enabled = false) else state.plumbLineState,
                freeRulerState = if (entering) state.freeRulerState.copy(enabled = false) else state.freeRulerState,
                drawingCompareState = if (entering) state.drawingCompareState.copy(enabled = false) else state.drawingCompareState,
                activeToolPanel = if (entering) ActiveToolPanel.NONE else state.activeToolPanel,
                loomisGuideState = initializedGuide
            )
        }
    }

    fun updateLoomisGuideState(newState: LoomisGuideState) {
        _uiState.update { it.copy(loomisGuideState = newState) }
    }

    fun resetLoomisGuideToAnalysis() {
        val result = (_uiState.value.analysisState as? AnalysisUiState.Success)?.result
        _uiState.update {
            it.copy(
                loomisGuideState = if (result != null) LoomisGuideState.fromAnalysis(result) else LoomisGuideState()
            )
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { state ->
            val adjustedOpacity = if (tab == StudioTab.STEPS && state.photoOpacity > 0.65f) {
                0.42f
            } else {
                state.photoOpacity
            }
            state.copy(
                activeTab = tab,
                photoOpacity = adjustedOpacity,
                isPracticeSketchMode = if (tab == StudioTab.MEASUREMENTS || tab == StudioTab.ACADEMY) false else state.isPracticeSketchMode
            )
        }
    }

    fun updatePhotoOpacity(opacity: Float) {
        _uiState.update { it.copy(photoOpacity = opacity.coerceIn(0f, 1f)) }
    }

    fun toggleConstruction() {
        _uiState.update { it.copy(showConstruction = !it.showConstruction) }
    }

    fun toggleLandmarks() {
        _uiState.update { it.copy(showLandmarks = !it.showLandmarks) }
    }

    fun toggleCoordinateBadges() {
        _uiState.update { it.copy(showCoordinateBadges = !it.showCoordinateBadges) }
    }

    fun selectLandmark(landmarkId: String?) {
        _uiState.update {
            it.copy(
                selectedLandmarkId = landmarkId,
                isLandmarkFocusActive = false,
                highlightedMeasurement = if (landmarkId != null) null else it.highlightedMeasurement
            )
        }
    }

    fun inspectLandmarkOnCanvas(landmarkId: String) {
        _uiState.update {
            it.copy(
                selectedLandmarkId = landmarkId,
                isLandmarkFocusActive = true,
                highlightedMeasurement = null,
                isInteractiveLoomisGuide = false,
                isPracticeSketchMode = false,
                showLandmarks = true,
                activeTab = StudioTab.CANVAS
            )
        }
    }

    fun clearLandmarkFocus() {
        _uiState.update { it.copy(isLandmarkFocusActive = false) }
    }

    fun inspectMeasurementOnCanvas(measurement: HighlightedMeasurement) {
        _uiState.update {
            it.copy(
                highlightedMeasurement = measurement,
                selectedLandmarkId = null,
                isLandmarkFocusActive = false,
                isInteractiveLoomisGuide = false,
                isPracticeSketchMode = false,
                activeTab = StudioTab.CANVAS
            )
        }
    }

    fun clearHighlightedMeasurement() {
        _uiState.update { it.copy(highlightedMeasurement = null) }
    }

    fun nextStep() {
        val stepsCount = (_uiState.value.analysisState as? AnalysisUiState.Success)?.result?.steps?.size ?: return
        _uiState.update { state ->
            state.copy(currentStepIndex = (state.currentStepIndex + 1).coerceAtMost(stepsCount - 1))
        }
    }

    fun previousStep() {
        _uiState.update { state ->
            state.copy(currentStepIndex = (state.currentStepIndex - 1).coerceAtLeast(0))
        }
    }

    fun jumpToStep(index: Int) {
        val stepsCount = (_uiState.value.analysisState as? AnalysisUiState.Success)?.result?.steps?.size ?: return
        _uiState.update { state ->
            state.copy(currentStepIndex = index.coerceIn(0, stepsCount - 1))
        }
    }

    fun togglePracticeSketchMode() {
        _uiState.update { state ->
            val entering = !state.isPracticeSketchMode
            state.copy(
                isPracticeSketchMode = entering,
                isInteractiveLoomisGuide = if (entering) false else state.isInteractiveLoomisGuide,
                highlightedMeasurement = if (entering) null else state.highlightedMeasurement,
                isLandmarkFocusActive = if (entering) false else state.isLandmarkFocusActive,
                plumbLineState = if (entering) state.plumbLineState.copy(enabled = false) else state.plumbLineState,
                freeRulerState = if (entering) state.freeRulerState.copy(enabled = false) else state.freeRulerState,
                drawingCompareState = if (entering) state.drawingCompareState.copy(enabled = false) else state.drawingCompareState,
                activeToolPanel = if (entering) ActiveToolPanel.NONE else state.activeToolPanel,
                photoOpacity = if (entering && state.photoOpacity > 0.5f) 0.28f else state.photoOpacity
            )
        }
    }

    fun togglePencilColor() {
        _uiState.update { it.copy(useSanguinePencil = !it.useSanguinePencil) }
    }

    fun addSketchStroke(points: List<NormalizedPoint>) {
        if (points.size < 2) return
        _uiState.update { state ->
            state.copy(
                sketchStrokes = state.sketchStrokes + SketchStroke(
                    points = points,
                    isSanguine = state.useSanguinePencil
                )
            )
        }
    }

    fun undoLastStroke() {
        _uiState.update { state ->
            if (state.sketchStrokes.isEmpty()) state
            else state.copy(sketchStrokes = state.sketchStrokes.dropLast(1))
        }
    }

    fun clearSketchStrokes() {
        _uiState.update { it.copy(sketchStrokes = emptyList()) }
    }

    fun openTutorialMode() {
        _uiState.update { it.copy(isInTutorialMode = true, isInAcademyPreview = false) }
    }

    fun closeTutorialMode() {
        _uiState.update { it.copy(isInTutorialMode = false) }
    }

    fun openMethodGuide(method: DrawingMethod) {
        _uiState.update {
            it.copy(
                selectedMethod = method,
                isInAcademyPreview = true
            )
        }
    }

    fun closeMethodGuide() {
        _uiState.update { it.copy(isInAcademyPreview = false) }
    }

    fun selectPaperScalePreset(preset: PaperScalePreset) {
        _uiState.update {
            it.copy(
                paperScalePreset = preset,
                customHeadHeightCm = null
            )
        }
    }

    fun updateCustomHeadHeightCm(heightCm: Float) {
        _uiState.update {
            it.copy(customHeadHeightCm = heightCm.coerceIn(10f, 35f))
        }
    }

    // --- Studio Tools (Value/Notan Map, Plumb Line, Free Ruler, cm Transfer Grid, Paper Drawing Compare) ---

    fun toggleToolPanel(panel: ActiveToolPanel) {
        _uiState.update { state ->
            val next = if (state.activeToolPanel == panel) ActiveToolPanel.NONE else panel
            state.copy(
                activeToolPanel = next,
                isPracticeSketchMode = if (next != ActiveToolPanel.NONE) false else state.isPracticeSketchMode,
                isInteractiveLoomisGuide = if (next != ActiveToolPanel.NONE) false else state.isInteractiveLoomisGuide,
                cmGridState = if (next == ActiveToolPanel.CM_GRID && !state.cmGridState.enabled) {
                    state.cmGridState.copy(enabled = true)
                } else state.cmGridState,
                drawingCompareState = if (next == ActiveToolPanel.COMPARE && state.compareBitmap != null) {
                    state.drawingCompareState.copy(enabled = true)
                } else state.drawingCompareState
            )
        }
    }

    fun closeToolPanel() {
        _uiState.update { it.copy(activeToolPanel = ActiveToolPanel.NONE) }
    }

    fun selectValueMapMode(mode: ValueMapMode) {
        val currentBias = _uiState.value.valueMapState.thresholdBias
        _uiState.update {
            it.copy(
                valueMapState = it.valueMapState.copy(mode = mode),
                valueMapBitmap = if (mode == ValueMapMode.OFF) null else it.valueMapBitmap
            )
        }
        if (mode != ValueMapMode.OFF) {
            recomputeValueMap(mode, currentBias)
        } else {
            valueMapJob?.cancel()
        }
    }

    fun updateValueMapBias(bias: Float) {
        val clamped = bias.coerceIn(-0.25f, 0.25f)
        val mode = _uiState.value.valueMapState.mode
        _uiState.update {
            it.copy(valueMapState = it.valueMapState.copy(thresholdBias = clamped))
        }
        if (mode != ValueMapMode.OFF) {
            recomputeValueMap(mode, clamped)
        }
    }

    private fun recomputeValueMap(mode: ValueMapMode, bias: Float) {
        val source = _uiState.value.activeBitmap ?: return
        valueMapJob?.cancel()
        valueMapJob = viewModelScope.launch {
            val processed = PortraitValueMapProcessor.generateValueMap(source, mode, bias)
            _uiState.update { state ->
                if (state.valueMapState.mode == mode) {
                    state.copy(valueMapBitmap = processed)
                } else {
                    state
                }
            }
        }
    }

    fun togglePlumbLine() {
        _uiState.update { state ->
            val nextEnabled = !state.plumbLineState.enabled
            val defaultPt = if (nextEnabled && state.analysisState is AnalysisUiState.Success) {
                state.analysisState.result.landmarkMap["glabella"] ?: state.plumbLineState.point
            } else {
                state.plumbLineState.point
            }
            state.copy(
                plumbLineState = state.plumbLineState.copy(enabled = nextEnabled, point = defaultPt),
                isPracticeSketchMode = if (nextEnabled) false else state.isPracticeSketchMode,
                isInteractiveLoomisGuide = if (nextEnabled) false else state.isInteractiveLoomisGuide
            )
        }
    }

    fun updatePlumbLinePoint(point: NormalizedPoint) {
        _uiState.update { it.copy(plumbLineState = it.plumbLineState.copy(point = point.clamped())) }
    }

    fun toggleFreeRuler() {
        _uiState.update { state ->
            val nextEnabled = !state.freeRulerState.enabled
            val (pA, pB) = if (nextEnabled && state.analysisState is AnalysisUiState.Success) {
                val pts = state.analysisState.result.landmarkMap
                val left = pts["leftEyeOuter"] ?: NormalizedPoint(0.32f, 0.46f)
                val right = pts["rightEyeOuter"] ?: NormalizedPoint(0.68f, 0.46f)
                left to right
            } else {
                state.freeRulerState.pointA to state.freeRulerState.pointB
            }
            state.copy(
                freeRulerState = state.freeRulerState.copy(enabled = nextEnabled, pointA = pA, pointB = pB),
                isPracticeSketchMode = if (nextEnabled) false else state.isPracticeSketchMode,
                isInteractiveLoomisGuide = if (nextEnabled) false else state.isInteractiveLoomisGuide
            )
        }
    }

    fun updateFreeRuler(pointA: NormalizedPoint, pointB: NormalizedPoint) {
        _uiState.update {
            it.copy(
                freeRulerState = it.freeRulerState.copy(
                    pointA = pointA.clamped(),
                    pointB = pointB.clamped()
                )
            )
        }
    }

    fun toggleCmGrid() {
        _uiState.update {
            it.copy(cmGridState = it.cmGridState.copy(enabled = !it.cmGridState.enabled))
        }
    }

    fun selectCmGridCellSize(sizeCm: Float) {
        _uiState.update {
            it.copy(cmGridState = it.cmGridState.copy(enabled = true, cellSizeCm = sizeCm.coerceIn(1f, 6f)))
        }
    }

    fun toggleCmGridDiagonals() {
        _uiState.update {
            it.copy(cmGridState = it.cmGridState.copy(showDiagonals = !it.cmGridState.showDiagonals))
        }
    }

    fun loadCompareDrawingFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val drawingBmp = BitmapUtils.loadBitmapFromUri(appContext, uri)
                _uiState.update {
                    it.copy(
                        compareBitmap = drawingBmp,
                        drawingCompareState = DrawingCompareState(enabled = true),
                        activeToolPanel = ActiveToolPanel.COMPARE,
                        isPracticeSketchMode = false,
                        isInteractiveLoomisGuide = false,
                        plumbLineState = it.plumbLineState.copy(enabled = false),
                        freeRulerState = it.freeRulerState.copy(enabled = false)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load paper drawing for comparison", e)
            }
        }
    }

    fun clearCompareDrawing() {
        _uiState.update {
            it.copy(
                compareBitmap = null,
                drawingCompareState = DrawingCompareState(enabled = false),
                activeToolPanel = if (it.activeToolPanel == ActiveToolPanel.COMPARE) ActiveToolPanel.NONE else it.activeToolPanel
            )
        }
    }

    fun selectCompareViewMode(mode: CompareViewMode) {
        _uiState.update {
            it.copy(drawingCompareState = it.drawingCompareState.copy(enabled = true, viewMode = mode))
        }
    }

    fun updateCompareOpacity(opacity: Float) {
        _uiState.update {
            it.copy(drawingCompareState = it.drawingCompareState.copy(opacity = opacity.coerceIn(0.05f, 1f)))
        }
    }

    fun updateCompareSplit(fraction: Float) {
        _uiState.update {
            it.copy(drawingCompareState = it.drawingCompareState.copy(splitFraction = fraction.coerceIn(0.05f, 0.95f)))
        }
    }

    fun updateCompareOffsetDelta(dx: Float, dy: Float) {
        _uiState.update { state ->
            val cur = state.drawingCompareState
            state.copy(
                drawingCompareState = cur.copy(
                    offsetX = (cur.offsetX + dx).coerceIn(-0.6f, 0.6f),
                    offsetY = (cur.offsetY + dy).coerceIn(-0.6f, 0.6f)
                )
            )
        }
    }

    fun updateCompareScale(scale: Float) {
        _uiState.update {
            it.copy(drawingCompareState = it.drawingCompareState.copy(scale = scale.coerceIn(0.5f, 1.8f)))
        }
    }

    fun updateCompareRotation(degrees: Float) {
        _uiState.update {
            it.copy(drawingCompareState = it.drawingCompareState.copy(rotationDegrees = degrees.coerceIn(-25f, 25f)))
        }
    }

    fun toggleCompareMirror() {
        _uiState.update {
            it.copy(drawingCompareState = it.drawingCompareState.copy(mirrorHorizontal = !it.drawingCompareState.mirrorHorizontal))
        }
    }

    fun resetCompareAlignment() {
        _uiState.update { state ->
            state.copy(
                drawingCompareState = state.drawingCompareState.copy(
                    offsetX = 0f,
                    offsetY = 0f,
                    scale = 1f,
                    rotationDegrees = 0f,
                    mirrorHorizontal = false,
                    splitFraction = 0.5f
                )
            )
        }
    }

    fun returnToHome() {
        _uiState.update {
            it.copy(
                isInWorkspace = false,
                isInTutorialMode = false,
                isInAcademyPreview = false,
                activeTab = StudioTab.CANVAS,
                isPracticeSketchMode = false
            )
        }
    }
}
