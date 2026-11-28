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
import com.example.firebase.configureAppCheck
import com.example.ui.AtelierViewModel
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

                when {
                    uiState.isInTutorialMode -> {
                        LoomisTutorialScreen(
                            onBack = atelierViewModel::closeTutorialMode
                        )
                    }
                    !uiState.isInWorkspace -> {
                        HomeUploadScreen(
                            samples = uiState.studioSamples,
                            onPickImageClick = launchPhotoPicker,
                            onSampleSelected = { sample ->
                                atelierViewModel.analyzeSample(context, sample)
                            },
                            onOpenTutorialMode = atelierViewModel::openTutorialMode
                        )
                    }
                    else -> {
                        StudioWorkspaceScreen(
                            uiState = uiState,
                            onBackHome = atelierViewModel::returnToHome,
                            onPickNewPhoto = launchPhotoPicker,
                            onRetryAnalysis = atelierViewModel::retryAnalysis,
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
                            onOpenTutorialMode = atelierViewModel::openTutorialMode
                        )
                    }
                }
            }
        }
    }
}
