package com.assignment.palmandfingerdetection.domain.usecase

import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.FingerValidationResult
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis
import com.assignment.palmandfingerdetection.domain.model.LightingType
import com.assignment.palmandfingerdetection.domain.repository.FeatureMatcher
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository

class ValidateFingerUseCase(
    private val sessionRepository: ScanSessionRepository,
    private val featureMatcher: FeatureMatcher
) {
    fun execute(expectedFinger: FingerType, analysis: FrameAnalysis): FingerValidationResult {
        val session = sessionRepository.getPalmSession() ?: return FingerValidationResult.NoPalmSession
        if (!analysis.hasHandCandidate) return FingerValidationResult.NoHandDetected
        if (analysis.dorsalSideDetected) return FingerValidationResult.DorsalFingerDetected
        if (analysis.quality.blurScore <= FrameAnalysis.MIN_ACCEPTABLE_BLUR) {
            return FingerValidationResult.BlurryImage
        }
        if (analysis.quality.lightingType != LightingType.NORMAL) {
            return FingerValidationResult.BadLighting
        }
        if (analysis.detectedHandSide != null && analysis.detectedHandSide != session.handSide) {
            return FingerValidationResult.IncorrectFinger
        }
        if (analysis.detectedFingerType != null && analysis.detectedFingerType != expectedFinger) {
            return FingerValidationResult.IncorrectFinger
        }

        val record = session.fingerRecords[expectedFinger] ?: return FingerValidationResult.IncorrectFinger
        val score = featureMatcher.similarity(record.featureVector, analysis.featureVector)
        return if (score >= MATCH_THRESHOLD) {
            FingerValidationResult.Accepted(score)
        } else {
            FingerValidationResult.FingerDoesNotMatch
        }
    }

    companion object {
        const val MATCH_THRESHOLD = 0.35
    }
}
