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
import com.example.model.DrawingMethod
import com.example.model.HighlightedMeasurement
import com.example.model.NormalizedPoint
import com.example.model.PaperScalePreset
import com.example.model.PortraitAnalysisResult
import com.example.model.SketchStroke
import com.example.model.StudioSamplePortrait
import com.example.ui.components.LoomisGuideState
import kotlinx.coroutines.CancellationException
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
    val isLandmarkFocusActive: Boolean = false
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
