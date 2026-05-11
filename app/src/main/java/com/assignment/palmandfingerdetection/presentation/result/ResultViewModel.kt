package com.assignment.palmandfingerdetection.presentation.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.assignment.palmandfingerdetection.domain.model.ScanResult
import com.assignment.palmandfingerdetection.domain.repository.ImageStorageRepository
import com.assignment.palmandfingerdetection.domain.usecase.GetScanResultUseCase

class ResultViewModel(
    private val getScanResultUseCase: GetScanResultUseCase,
    private val imageStorageRepository: ImageStorageRepository
) : ViewModel() {

    fun summary(): String {
        val result = getScanResultUseCase.execute()
            ?: return "No scan result available."
        return "${result.session.handSide.displayName} captured with ${result.fingers.size}/5 fingers."
    }

    fun details(): String {
        val result: ScanResult = getScanResultUseCase.execute()
            ?: return "Please restart and scan the palm again."
        val session = result.session
        val camera = session.cameraInfo
        val latestFinger = result.fingers.lastOrNull()
        val latestQuality = latestFinger?.quality ?: session.palmQuality
        val fingerLines = result.fingers.joinToString(separator = "\n") { finger ->
            "${finger.fingerType.displayName}: saved | match ${"%.2f".format(finger.matchScore)} | blur ${"%.1f".format(finger.quality.blurScore)}"
        }

        return buildString {
            appendLine("Folder: ${imageStorageRepository.fingerDataFolderPath()}")
            appendLine("Palm image: ${session.palmImagePath}")
            appendLine("Device ID: ${camera.deviceId.ifBlank { "unknown" }}")
            appendLine("Camera: ${camera.lensFacing} camera ${camera.cameraId}")
            appendLine("Focal length: ${camera.focalLength?.toString() ?: "--"}")
            appendLine("Aperture: ${camera.aperture?.toString() ?: "--"}")
            appendLine("Focus distance: ${latestQuality.focusDistance?.toString() ?: "--"}")
            appendLine("Brightness score: ${latestQuality.brightnessScore.toInt()}")
            appendLine("Lighting: ${latestQuality.lightingType.displayName}")
            appendLine("Blur score: ${"%.1f".format(latestQuality.blurScore)}")
            appendLine()
            appendLine("Finger records:")
            append(fingerLines.ifBlank { "No fingers captured." })
        }
    }
}

class ResultViewModelFactory(
    private val getScanResultUseCase: GetScanResultUseCase,
    private val imageStorageRepository: ImageStorageRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ResultViewModel(getScanResultUseCase, imageStorageRepository) as T
    }
}
