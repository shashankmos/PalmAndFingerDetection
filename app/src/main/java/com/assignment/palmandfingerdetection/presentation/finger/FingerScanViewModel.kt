package com.assignment.palmandfingerdetection.presentation.finger

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.assignment.palmandfingerdetection.domain.model.CaptureQuality
import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.FingerValidationResult
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis
import com.assignment.palmandfingerdetection.domain.model.LightingType
import com.assignment.palmandfingerdetection.domain.repository.ImageStorageRepository
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository
import com.assignment.palmandfingerdetection.domain.usecase.AddCapturedFingerUseCase
import com.assignment.palmandfingerdetection.domain.usecase.ValidateFingerUseCase
import java.io.File

class FingerScanViewModel(
    private val imageStorageRepository: ImageStorageRepository,
    private val sessionRepository: ScanSessionRepository,
    private val validateFingerUseCase: ValidateFingerUseCase,
    private val addCapturedFingerUseCase: AddCapturedFingerUseCase
) : ViewModel() {

    private val _uiState = MutableLiveData(FingerUiState())
    val uiState: LiveData<FingerUiState> = _uiState

    private var currentIndex = 0
    private var lastAnalysis: FrameAnalysis? = null
    private var pendingAcceptedScore: Double = 0.0

    val currentExpectedFinger: FingerType
        get() = FingerType.scanOrder[currentIndex]

    fun onFrameAnalysis(analysis: FrameAnalysis) {
        lastAnalysis = analysis
        publishState(errorText = previewError(analysis))
    }

    fun validateBeforeCapture(): FingerValidationResult {
        val analysis = lastAnalysis ?: return FingerValidationResult.NoHandDetected
        val result = validateFingerUseCase.execute(currentExpectedFinger, analysis)
        if (result is FingerValidationResult.Accepted) {
            pendingAcceptedScore = result.score
        } else {
            publishState(errorText = messageFor(result))
        }
        return result
    }

    fun prepareFingerFile(): File? {
        val handSide = sessionRepository.getPalmSession()?.handSide ?: return null
        return imageStorageRepository.createFingerImageFile(handSide, currentExpectedFinger)
    }

    fun onFingerImageSaved(path: String): Boolean {
        val session = sessionRepository.getPalmSession() ?: return false
        val analysis = lastAnalysis ?: return false
        addCapturedFingerUseCase.execute(
            handSide = session.handSide,
            fingerType = currentExpectedFinger,
            imagePath = path,
            quality = analysis.quality.withFocusDistance(session.cameraInfo.focusDistance),
            matchScore = pendingAcceptedScore
        )

        currentIndex++
        val finished = currentIndex >= FingerType.scanOrder.size
        if (!finished) {
            publishState(errorText = "")
        }
        return finished
    }

    fun messageFor(result: FingerValidationResult): String {
        return when (result) {
            is FingerValidationResult.Accepted -> ""
            FingerValidationResult.NoPalmSession -> "Palm session missing. Scan palm again."
            FingerValidationResult.NoHandDetected -> "Place the finger inside the oval."
            FingerValidationResult.DorsalFingerDetected ->
                "Finger dorsal side detected, please show palm side finger which contains finger record or minutiae points"
            FingerValidationResult.BlurryImage -> "Finger image is blurred. Please recapture."
            FingerValidationResult.BadLighting -> "Adjust lighting before capturing the finger."
            FingerValidationResult.IncorrectFinger -> "Incorrect Finger"
            FingerValidationResult.FingerDoesNotMatch -> "Finger does not match"
        }
    }

    private fun previewError(analysis: FrameAnalysis): String {
        return when {
            !analysis.hasHandCandidate -> "Place the finger inside the oval."
            analysis.dorsalSideDetected -> {
                Log.d(TAG, "Finger dorsal error shown. captureBlocked=true confidence=${analysis.dorsalConfidence} reason=${analysis.dorsalReason}")
                "Finger dorsal side detected, please show palm side finger which contains finger record or minutiae points"
            }
            analysis.quality.lightingType == LightingType.LOW_LIGHT -> "Low light detected."
            analysis.quality.lightingType == LightingType.BRIGHT_LIGHT -> "Bright light detected."
            analysis.quality.blurScore <= FrameAnalysis.MIN_ACCEPTABLE_BLUR -> "Finger image is blurred."
            else -> ""
        }
    }

    private fun publishState(errorText: String) {
        val analysis = lastAnalysis
        val qualityText = analysis?.quality?.let { quality ->
            "Surface: ${analysis.surfaceSide.displayName} (${(analysis.dorsalConfidence * 100).toInt()}%) | Brightness: ${quality.brightnessScore.toInt()} | Blur: ${"%.1f".format(quality.blurScore)}"
        } ?: "Brightness: -- | Blur: --"
        val detectedFinger = analysis?.detectedFingerType?.displayName ?: "Detecting"
        _uiState.postValue(
            FingerUiState(
                countText = "${currentIndex + 1}/${FingerType.scanOrder.size}",
                expectedFingerText = "Scan ${currentExpectedFinger.displayName} | Detected: $detectedFinger",
                qualityText = qualityText,
                errorText = errorText,
                expectedFinger = currentExpectedFinger,
                analysis = analysis
            )
        )
    }

    companion object {
        private const val TAG = "PalmDetection"
    }
}

private fun CaptureQuality.withFocusDistance(focusDistance: Float?): CaptureQuality {
    return copy(focusDistance = focusDistance ?: this.focusDistance)
}

class FingerScanViewModelFactory(
    private val imageStorageRepository: ImageStorageRepository,
    private val sessionRepository: ScanSessionRepository,
    private val validateFingerUseCase: ValidateFingerUseCase,
    private val addCapturedFingerUseCase: AddCapturedFingerUseCase
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return FingerScanViewModel(
            imageStorageRepository,
            sessionRepository,
            validateFingerUseCase,
            addCapturedFingerUseCase
        ) as T
    }
}
