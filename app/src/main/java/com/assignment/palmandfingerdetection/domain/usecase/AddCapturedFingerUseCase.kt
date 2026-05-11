package com.assignment.palmandfingerdetection.domain.usecase

import com.assignment.palmandfingerdetection.domain.model.CapturedFinger
import com.assignment.palmandfingerdetection.domain.model.CaptureQuality
import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.HandSide
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository

class AddCapturedFingerUseCase(
    private val sessionRepository: ScanSessionRepository
) {
    fun execute(
        handSide: HandSide,
        fingerType: FingerType,
        imagePath: String,
        quality: CaptureQuality,
        matchScore: Double
    ) {
        sessionRepository.addCapturedFinger(
            CapturedFinger(
                handSide = handSide,
                fingerType = fingerType,
                imagePath = imagePath,
                quality = quality,
                matchScore = matchScore
            )
        )
    }
}
