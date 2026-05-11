package com.assignment.palmandfingerdetection.data

import com.assignment.palmandfingerdetection.data.camera.DorsalMetrics
import com.assignment.palmandfingerdetection.data.camera.DorsalSideClassifier
import com.assignment.palmandfingerdetection.domain.model.CaptureStage
import com.assignment.palmandfingerdetection.domain.model.SurfaceSide
import org.junit.Assert.assertEquals
import org.junit.Test

class DorsalSideClassifierTest {

    private val classifier = DorsalSideClassifier()

    @Test
    fun detectsDorsalPalmWhenKnuckleBandDominatesAndPalmCreasesAreWeak() {
        val result = classifier.classify(
            CaptureStage.PALM,
            DorsalMetrics(
                palmCenterTexture = 2.0,
                palmCenterEdge = 2.5,
                fingerPadTexture = 1.8,
                fingerPadEdge = 2.2,
                knuckleEdge = 9.0,
                knuckleVerticalEdge = 10.0,
                shaftTexture = 3.0,
                fullTexture = 5.0
            )
        )

        assertEquals(SurfaceSide.DORSAL_SIDE, result.surfaceSide)
    }

    @Test
    fun detectsPalmSideWhenCreaseAndFingerPadTextureAreVisible() {
        val result = classifier.classify(
            CaptureStage.PALM,
            DorsalMetrics(
                palmCenterTexture = 8.0,
                palmCenterEdge = 7.0,
                fingerPadTexture = 7.0,
                fingerPadEdge = 6.5,
                knuckleEdge = 5.0,
                knuckleVerticalEdge = 4.0,
                shaftTexture = 6.0,
                fullTexture = 7.0
            )
        )

        assertEquals(SurfaceSide.PALM_SIDE, result.surfaceSide)
    }

    @Test
    fun detectsDorsalFingerWhenKnuckleTextureDominatesFingerPad() {
        val result = classifier.classify(
            CaptureStage.FINGER,
            DorsalMetrics(
                palmCenterTexture = 2.0,
                palmCenterEdge = 2.0,
                fingerPadTexture = 1.8,
                fingerPadEdge = 2.0,
                knuckleEdge = 8.5,
                knuckleVerticalEdge = 9.0,
                shaftTexture = 4.0,
                fullTexture = 5.0
            )
        )

        assertEquals(SurfaceSide.DORSAL_SIDE, result.surfaceSide)
    }

    @Test
    fun detectsDorsalPalmWhenFingernailEvidenceIsVisible() {
        val result = classifier.classify(
            CaptureStage.PALM,
            DorsalMetrics(
                palmCenterTexture = 4.0,
                palmCenterEdge = 4.0,
                fingerPadTexture = 3.0,
                fingerPadEdge = 3.0,
                knuckleEdge = 5.2,
                knuckleVerticalEdge = 5.5,
                shaftTexture = 4.0,
                fullTexture = 5.0,
                nailScore = 0.35,
                lowSaturationFingerPadScore = 0.45
            )
        )

        assertEquals(SurfaceSide.DORSAL_SIDE, result.surfaceSide)
    }

    @Test
    fun detectsDorsalFingerWhenNailAndKnuckleEvidenceAreVisible() {
        val result = classifier.classify(
            CaptureStage.FINGER,
            DorsalMetrics(
                palmCenterTexture = 3.0,
                palmCenterEdge = 3.0,
                fingerPadTexture = 3.2,
                fingerPadEdge = 3.0,
                knuckleEdge = 4.4,
                knuckleVerticalEdge = 4.2,
                shaftTexture = 3.8,
                fullTexture = 4.5,
                nailScore = 0.30,
                lowSaturationFingerPadScore = 0.42
            )
        )

        assertEquals(SurfaceSide.DORSAL_SIDE, result.surfaceSide)
    }
}
