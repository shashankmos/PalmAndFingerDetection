package com.assignment.palmandfingerdetection.domain

import com.assignment.palmandfingerdetection.data.camera.DemoFeatureMatcher
import com.assignment.palmandfingerdetection.data.storage.InMemoryScanSessionRepository
import com.assignment.palmandfingerdetection.domain.model.CameraInfoSnapshot
import com.assignment.palmandfingerdetection.domain.model.CaptureQuality
import com.assignment.palmandfingerdetection.domain.model.CaptureStage
import com.assignment.palmandfingerdetection.domain.model.FingerFeatureRecord
import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.FingerValidationResult
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis
import com.assignment.palmandfingerdetection.domain.model.HandSide
import com.assignment.palmandfingerdetection.domain.model.LightingType
import com.assignment.palmandfingerdetection.domain.model.PalmSession
import com.assignment.palmandfingerdetection.domain.usecase.ValidateFingerUseCase
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateFingerUseCaseTest {

    private val repository = InMemoryScanSessionRepository()
    private val useCase = ValidateFingerUseCase(repository, DemoFeatureMatcher())

    @Test
    fun acceptsFingerWhenQualityAndFeaturesMatch() {
        repository.savePalmSession(session())

        val result = useCase.execute(FingerType.THUMB, analysis())

        assertTrue(result is FingerValidationResult.Accepted)
    }

    @Test
    fun rejectsOppositeHandAsIncorrectFinger() {
        repository.savePalmSession(session(handSide = HandSide.LEFT))

        val result = useCase.execute(
            FingerType.THUMB,
            analysis(handSide = HandSide.RIGHT)
        )

        assertTrue(result is FingerValidationResult.IncorrectFinger)
    }

    @Test
    fun rejectsDorsalFinger() {
        repository.savePalmSession(session())

        val result = useCase.execute(
            FingerType.THUMB,
            analysis(dorsal = true)
        )

        assertTrue(result is FingerValidationResult.DorsalFingerDetected)
    }

    @Test
    fun rejectsBlurredFinger() {
        repository.savePalmSession(session())

        val result = useCase.execute(
            FingerType.THUMB,
            analysis(blurScore = 5.0)
        )

        assertTrue(result is FingerValidationResult.BlurryImage)
    }

    private fun session(handSide: HandSide = HandSide.LEFT): PalmSession {
        val feature = featureVector()
        return PalmSession(
            handSide = handSide,
            palmImagePath = "/tmp/palm.jpg",
            fingerRecords = FingerType.scanOrder.associateWith { finger ->
                FingerFeatureRecord(handSide, finger, feature, textureScore = 24.0)
            },
            palmQuality = CaptureQuality(120.0, LightingType.NORMAL, 24.0, 2f),
            cameraInfo = CameraInfoSnapshot("device", "Rear", "0", 4.2f, 1.8f, 2f)
        )
    }

    private fun analysis(
        handSide: HandSide = HandSide.LEFT,
        dorsal: Boolean = false,
        blurScore: Double = 24.0
    ): FrameAnalysis {
        return FrameAnalysis(
            stage = CaptureStage.FINGER,
            quality = CaptureQuality(125.0, LightingType.NORMAL, blurScore, 2f),
            hasHandCandidate = true,
            detectedHandSide = handSide,
            detectedFingerType = FingerType.THUMB,
            fingerCount = 1,
            dorsalSideDetected = dorsal,
            featureVector = featureVector()
        )
    }

    private fun featureVector(): List<Double> = listOf(
        0.10, 0.11, 0.14, 0.12, 0.09, 0.08, 0.07, 0.05,
        0.48, 0.42, 0.34, 0.45, 0.51, 0.40, 0.46, 0.49
    )
}
