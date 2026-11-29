package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.firebase.configureAppCheck
import com.example.model.DrawingMethod
import com.example.ui.AtelierViewModel
import com.example.ui.components.AnalysisSettingsDialog
import com.example.ui.components.MethodsAcademyPanel
import com.example.ui.screens.HomeUploadScreen
import com.example.ui.screens.LoomisTutorialScreen
import com.example.ui.screens.StudioWorkspaceScreen
import com.example.ui.theme.LoomisAtelierTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            LoomisAtelierTheme {
                val context = LocalContext.current
                val atelierViewModel: AtelierViewModel = viewModel()
                val uiState by atelierViewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    atelierViewModel.initializeSettings(context)
                }

                // Zero-permission Android Photo Picker (Google Play compliant)
                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        atelierViewModel.analyzeFromUri(context, uri)
                    }
                }

                val launchPhotoPicker = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }

                // Zero-permission Photo Picker for overlaying the user's paper drawing
                val compareDrawingPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        atelierViewModel.loadCompareDrawingFromUri(context, uri)
                    }
                }

                val launchCompareDrawingPicker = {
                    compareDrawingPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }

                when {
                    uiState.isInTutorialMode -> {
                        LoomisTutorialScreen(
                            onBack = atelierViewModel::closeTutorialMode
                        )
                    }
                    uiState.isInAcademyPreview -> {
                        MethodsAcademyPreviewScreen(
                            activeMethod = uiState.selectedMethod,
                            onBack = atelierViewModel::closeMethodGuide,
                            onApplyMethod = { method ->
                                atelierViewModel.selectMethod(method)
                                launchPhotoPicker()
                            },
                            onOpenTutorialMode = atelierViewModel::openTutorialMode
                        )
                    }
                    !uiState.isInWorkspace -> {
                        HomeUploadScreen(
                            samples = uiState.studioSamples,
                            engineMode = uiState.engineConfig.mode,
                            hasPersonalApiKey = uiState.engineConfig.personalApiKey.isNotBlank(),
                            onPickImageClick = launchPhotoPicker,
                            onSampleSelected = { sample ->
                                atelierViewModel.analyzeSample(context, sample)
                            },
                            onOpenTutorialMode = atelierViewModel::openTutorialMode,
                            onMethodSelected = atelierViewModel::openMethodGuide,
                            onOpenEngineSettings = atelierViewModel::openEngineSettings
                        )
                    }
                    else -> {
                        StudioWorkspaceScreen(
                            uiState = uiState,
                            onBackHome = atelierViewModel::returnToHome,
                            onPickNewPhoto = launchPhotoPicker,
                            onRetryAnalysis = { atelierViewModel.retryAnalysis(context) },
                            onSelectMethod = atelierViewModel::selectMethod,
                            onSelectTab = atelierViewModel::selectTab,
                            onOpacityChange = atelierViewModel::updatePhotoOpacity,
                            onToggleConstruction = atelierViewModel::toggleConstruction,
                            onToggleLandmarks = atelierViewModel::toggleLandmarks,
                            onToggleCoordinateBadges = atelierViewModel::toggleCoordinateBadges,
                            onSelectLandmark = atelierViewModel::selectLandmark,
                            onNextStep = atelierViewModel::nextStep,
                            onPrevStep = atelierViewModel::previousStep,
                            onJumpStep = atelierViewModel::jumpToStep,
                            onTogglePracticeMode = atelierViewModel::togglePracticeSketchMode,
                            onTogglePencilColor = atelierViewModel::togglePencilColor,
                            onStrokeFinished = atelierViewModel::addSketchStroke,
                            onUndoStroke = atelierViewModel::undoLastStroke,
                            onClearSketch = atelierViewModel::clearSketchStrokes,
                            onToggleInteractiveLoomisGuide = atelierViewModel::toggleInteractiveLoomisGuide,
                            onUpdateLoomisGuide = atelierViewModel::updateLoomisGuideState,
                            onResetLoomisGuide = atelierViewModel::resetLoomisGuideToAnalysis,
                            onOpenTutorialMode = atelierViewModel::openTutorialMode,
                            onOpenEngineSettings = atelierViewModel::openEngineSettings,
                            onSelectPaperScalePreset = atelierViewModel::selectPaperScalePreset,
                            onCustomHeadHeightChange = atelierViewModel::updateCustomHeadHeightCm,
                            onInspectLandmarkOnCanvas = atelierViewModel::inspectLandmarkOnCanvas,
                            onClearLandmarkFocus = atelierViewModel::clearLandmarkFocus,
                            onInspectMeasurementOnCanvas = atelierViewModel::inspectMeasurementOnCanvas,
                            onClearHighlightedMeasurement = atelierViewModel::clearHighlightedMeasurement,
                            onToggleToolPanel = atelierViewModel::toggleToolPanel,
                            onCloseToolPanel = atelierViewModel::closeToolPanel,
                            onSelectValueMapMode = atelierViewModel::selectValueMapMode,
                            onUpdateValueMapBias = atelierViewModel::updateValueMapBias,
                            onTogglePlumbLine = atelierViewModel::togglePlumbLine,
                            onUpdatePlumbLine = atelierViewModel::updatePlumbLinePoint,
                            onToggleFreeRuler = atelierViewModel::toggleFreeRuler,
                            onUpdateFreeRuler = atelierViewModel::updateFreeRuler,
                            onToggleCmGrid = atelierViewModel::toggleCmGrid,
                            onSelectCmGridCellSize = atelierViewModel::selectCmGridCellSize,
                            onToggleCmGridDiagonals = atelierViewModel::toggleCmGridDiagonals,
                            onPickCompareDrawing = launchCompareDrawingPicker,
                            onClearCompareDrawing = atelierViewModel::clearCompareDrawing,
                            onSelectCompareViewMode = atelierViewModel::selectCompareViewMode,
                            onUpdateCompareOpacity = atelierViewModel::updateCompareOpacity,
                            onUpdateCompareSplit = atelierViewModel::updateCompareSplit,
                            onUpdateCompareOffset = atelierViewModel::updateCompareOffsetDelta,
                            onUpdateCompareScale = atelierViewModel::updateCompareScale,
                            onUpdateCompareRotation = atelierViewModel::updateCompareRotation,
                            onToggleCompareMirror = atelierViewModel::toggleCompareMirror,
                            onResetCompareAlignment = atelierViewModel::resetCompareAlignment
                        )
                    }
                }

                if (uiState.showEngineSettingsDialog) {
                    AnalysisSettingsDialog(
                        currentConfig = uiState.engineConfig,
                        isFirebaseReady = uiState.isFirebaseReady,
                        onDismiss = atelierViewModel::closeEngineSettings,
                        onSave = { mode, apiKey, modelName ->
                            atelierViewModel.saveEngineSettings(context, mode, apiKey, modelName)
                        },
                        onTestModel = { apiKey, modelName ->
                            atelierViewModel.testGeminiModelConnection(apiKey, modelName)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MethodsAcademyPreviewScreen(
    activeMethod: DrawingMethod,
    onBack: () -> Unit,
    onApplyMethod: (DrawingMethod) -> Unit,
    onOpenTutorialMode: () -> Unit
) {
    BackHandler(onBack = onBack)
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
                        onClick = onBack,
                        modifier = Modifier.testTag("academy_preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = activeMethod.titleAr,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        MethodsAcademyPanel(
            activeMethod = activeMethod,
            onApplyMethod = onApplyMethod,
            onOpenTutorialMode = onOpenTutorialMode,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}
