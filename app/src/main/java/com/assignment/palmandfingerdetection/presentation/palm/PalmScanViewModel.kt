package com.assignment.palmandfingerdetection.presentation.palm

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis
import com.assignment.palmandfingerdetection.domain.model.LightingType
import com.assignment.palmandfingerdetection.domain.repository.DeviceMetadataRepository
import com.assignment.palmandfingerdetection.domain.repository.ImageStorageRepository
import com.assignment.palmandfingerdetection.domain.usecase.SavePalmSessionUseCase
import java.io.File

class PalmScanViewModel(
    private val imageStorageRepository: ImageStorageRepository,
    private val deviceMetadataRepository: DeviceMetadataRepository,
    private val savePalmSessionUseCase: SavePalmSessionUseCase
) : ViewModel() {

    private val _uiState = MutableLiveData(PalmUiState())
    val uiState: LiveData<PalmUiState> = _uiState

    private var lastAnalysis: FrameAnalysis? = null

    fun onFrameAnalysis(analysis: FrameAnalysis) {
        lastAnalysis = analysis
        val handText = analysis.detectedHandSide?.displayName ?: "Detecting hand"
        val quality = analysis.quality
        val error = palmPreviewMessage(analysis)
        _uiState.postValue(
            PalmUiState(
                statusText = "$handText | ${analysis.thumbPosition.displayName} | Fingers detected: ${analysis.fingerCount}/5",
                qualityText = "Surface: ${analysis.surfaceSide.displayName} (${(analysis.dorsalConfidence * 100).toInt()}%) | Hand confidence: ${(analysis.handOrientationConfidence * 100).toInt()}% | Brightness: ${quality.brightnessScore.toInt()}",
                errorText = error,
                canAttemptCapture = analysis.canCapture,
                analysis = analysis
            )
        )
    }

    fun preparePalmFile(): File? {
        val handSide = lastAnalysis?.detectedHandSide ?: return null
        return imageStorageRepository.createPalmImageFile(handSide)
    }

    fun validatePalmBeforeCapture(): String? {
        val analysis = lastAnalysis ?: return "Camera is preparing, please wait."
        return palmBlockingError(analysis).ifBlank { null }
    }

    fun onPalmImageSaved(path: String) {
        val analysis = lastAnalysis ?: return
        val handSide = analysis.detectedHandSide ?: return
        val cameraInfo = deviceMetadataRepository.rearCameraInfo()
        savePalmSessionUseCase.execute(
            handSide = handSide,
            palmImagePath = path,
            analysis = analysis,
            cameraInfo = cameraInfo
        )
    }

    private fun palmPreviewMessage(analysis: FrameAnalysis): String {
        return when {
            !analysis.hasHandCandidate -> "Place the palm inside the guide."
            analysis.dorsalSideDetected -> {
                Log.d(TAG, "Palm dorsal error shown. captureBlocked=true confidence=${analysis.dorsalConfidence} reason=${analysis.dorsalReason}")
                "Palm dorsal side detected, minutiae points won’t be extracted."
            }
            analysis.quality.lightingType == LightingType.LOW_LIGHT ->
                "Low light detected. Move to a brighter place."
            analysis.quality.lightingType == LightingType.BRIGHT_LIGHT ->
                "Bright light detected. Reduce direct light on the palm."
            analysis.detectedHandSide == null ->
                "Unable to detect correct hand orientation. Please reposition your hand."
            analysis.fingerCount < 5 -> "Show full palm with all five fingers."
            analysis.quality.blurScore <= FrameAnalysis.MIN_ACCEPTABLE_BLUR ->
                "Image is a little soft. Hold steady before capture."
            else -> ""
        }
    }

    private fun palmBlockingError(analysis: FrameAnalysis): String {
        return when {
            !analysis.hasHandCandidate -> "Place the palm inside the guide."
            analysis.dorsalSideDetected -> {
                Log.d(TAG, "Palm capture stopped because dorsal side is detected. confidence=${analysis.dorsalConfidence}")
                "Palm dorsal side detected, minutiae points won’t be extracted."
            }
            analysis.detectedHandSide == null ->
                "Unable to detect correct hand orientation. Please reposition your hand."
            analysis.fingerCount < 5 -> "Show full palm with all five fingers."
            else -> ""
        }
    }

    companion object {
        private const val TAG = "PalmDetection"
    }
}

class PalmScanViewModelFactory(
    private val imageStorageRepository: ImageStorageRepository,
    private val deviceMetadataRepository: DeviceMetadataRepository,
    private val savePalmSessionUseCase: SavePalmSessionUseCase
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PalmScanViewModel(
            imageStorageRepository,
            deviceMetadataRepository,
            savePalmSessionUseCase
        ) as T
    }
}
