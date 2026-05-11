package com.assignment.palmandfingerdetection.domain.usecase

import com.assignment.palmandfingerdetection.domain.model.CameraInfoSnapshot
import com.assignment.palmandfingerdetection.domain.model.CaptureQuality
import com.assignment.palmandfingerdetection.domain.model.FingerFeatureRecord
import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis
import com.assignment.palmandfingerdetection.domain.model.HandSide
import com.assignment.palmandfingerdetection.domain.model.PalmSession
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository

class SavePalmSessionUseCase(
    private val sessionRepository: ScanSessionRepository
) {
    fun execute(
        handSide: HandSide,
        palmImagePath: String,
        analysis: FrameAnalysis,
        cameraInfo: CameraInfoSnapshot
    ): PalmSession {
        val records = FingerType.scanOrder.associateWith { fingerType ->
            FingerFeatureRecord(
                handSide = handSide,
                fingerType = fingerType,
                featureVector = featureForFinger(analysis.featureVector, fingerType),
                textureScore = analysis.quality.blurScore
            )
        }
        val session = PalmSession(
            handSide = handSide,
            palmImagePath = palmImagePath,
            fingerRecords = records,
            palmQuality = analysis.quality.withFocusDistance(cameraInfo.focusDistance),
            cameraInfo = cameraInfo
        )
        sessionRepository.savePalmSession(session)
        return session
    }

    private fun featureForFinger(featureVector: List<Double>, fingerType: FingerType): List<Double> {
        val offset = FingerType.scanOrder.indexOf(fingerType) * 0.01
        return featureVector.mapIndexed { index, value ->
            if (index % 3 == 0) (value + offset).coerceAtMost(1.0) else value
        }
    }
}

private fun CaptureQuality.withFocusDistance(focusDistance: Float?): CaptureQuality {
    return copy(focusDistance = focusDistance ?: this.focusDistance)
}
