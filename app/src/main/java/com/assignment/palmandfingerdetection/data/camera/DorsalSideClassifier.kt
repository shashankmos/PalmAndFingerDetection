package com.assignment.palmandfingerdetection.data.camera

import com.assignment.palmandfingerdetection.domain.model.CaptureStage
import com.assignment.palmandfingerdetection.domain.model.SurfaceSide

data class DorsalMetrics(
    val palmCenterTexture: Double,
    val palmCenterEdge: Double,
    val fingerPadTexture: Double,
    val fingerPadEdge: Double,
    val knuckleEdge: Double,
    val knuckleVerticalEdge: Double,
    val shaftTexture: Double,
    val fullTexture: Double,
    val nailScore: Double = 0.0,
    val lowSaturationFingerPadScore: Double = 0.0,
    val palmLandmarkVisibilityScore: Double = 0.0,
    val fingerJointStructureScore: Double = 0.0,
    val surfaceOrientationScore: Double = 0.0
)

data class DorsalClassification(
    val surfaceSide: SurfaceSide,
    val confidence: Double,
    val reason: String
)

class DorsalSideClassifier {

    fun classify(stage: CaptureStage, metrics: DorsalMetrics): DorsalClassification {
        return when (stage) {
            CaptureStage.PALM -> classifyPalm(metrics)
            CaptureStage.FINGER -> classifyFinger(metrics)
        }
    }

    private fun classifyPalm(metrics: DorsalMetrics): DorsalClassification {
        val palmCreaseStrength = metrics.palmCenterEdge + metrics.palmCenterTexture * 0.6
        val knuckleStrength = metrics.knuckleEdge + metrics.knuckleVerticalEdge * 0.8
        val knuckleDominance = knuckleStrength / (palmCreaseStrength + 0.1)
        val weakPalmTexture = metrics.palmCenterTexture < maxOf(3.0, metrics.fullTexture * 0.72)
        val weakFingerPadTexture = metrics.fingerPadTexture < maxOf(2.5, metrics.fullTexture * 0.68)
        val lowPalmVisibility = 1.0 - metrics.palmLandmarkVisibilityScore
        val dorsalConfidence = (
            metrics.nailScore * 0.32 +
                metrics.lowSaturationFingerPadScore * 0.16 +
                metrics.fingerJointStructureScore * 0.24 +
                metrics.surfaceOrientationScore * 0.22 +
                lowPalmVisibility * 0.18 +
                if (weakPalmTexture) 0.10 else -0.08 +
                if (weakFingerPadTexture) 0.08 else -0.06
            ).coerceIn(0.0, 1.0)
        val nailEvidence = metrics.nailScore >= 0.16 || metrics.lowSaturationFingerPadScore >= 0.34
        val jointEvidence = metrics.fingerJointStructureScore >= 0.42 || knuckleDominance >= 1.10
        val strongJointEvidence = metrics.fingerJointStructureScore >= 0.62 || knuckleDominance >= 1.45
        val orientationEvidence = metrics.surfaceOrientationScore >= 0.40
        val lowPalmEvidence = metrics.palmLandmarkVisibilityScore <= 0.42

        return if (
            dorsalConfidence >= PALM_DORSAL_CONFIDENCE ||
            strongJointEvidence ||
            (nailEvidence && (jointEvidence || lowPalmEvidence)) ||
            (jointEvidence && orientationEvidence && lowPalmEvidence)
        ) {
            DorsalClassification(
                surfaceSide = SurfaceSide.DORSAL_SIDE,
                confidence = maxOf(dorsalConfidence, 0.62),
                reason = "Dorsal cues found: nail/low-saturation tips, knuckle joint structure, and weak palm landmark visibility."
            )
        } else {
            DorsalClassification(
                surfaceSide = SurfaceSide.PALM_SIDE,
                confidence = (1.0 - dorsalConfidence).coerceIn(0.0, 1.0),
                reason = "Palm side cues found: palm crease and finger-pad texture are visible."
            )
        }
    }

    private fun classifyFinger(metrics: DorsalMetrics): DorsalClassification {
        val fingerPadStrength = metrics.fingerPadEdge + metrics.fingerPadTexture * 0.7
        val knuckleStrength = metrics.knuckleEdge + metrics.knuckleVerticalEdge
        val knuckleDominance = knuckleStrength / (fingerPadStrength + 0.1)
        val smoothFingerPad = metrics.fingerPadTexture < maxOf(2.2, metrics.shaftTexture * 0.78)
        val dorsalConfidence = (
            metrics.nailScore * 0.36 +
                metrics.lowSaturationFingerPadScore * 0.18 +
                metrics.fingerJointStructureScore * 0.30 +
                metrics.surfaceOrientationScore * 0.18 +
                if (smoothFingerPad) 0.14 else -0.08
            ).coerceIn(0.0, 1.0)
        val nailEvidence = metrics.nailScore >= 0.14 || metrics.lowSaturationFingerPadScore >= 0.32
        val jointEvidence = metrics.fingerJointStructureScore >= 0.38 || knuckleDominance >= 1.04
        val strongJointEvidence = metrics.fingerJointStructureScore >= 0.58 || knuckleDominance >= 1.38

        return if (
            dorsalConfidence >= FINGER_DORSAL_CONFIDENCE ||
            strongJointEvidence ||
            (nailEvidence && jointEvidence)
        ) {
            DorsalClassification(
                surfaceSide = SurfaceSide.DORSAL_SIDE,
                confidence = maxOf(dorsalConfidence, 0.62),
                reason = "Dorsal finger cues found: nail/low-saturation tip and knuckle joint structure."
            )
        } else {
            DorsalClassification(
                surfaceSide = SurfaceSide.PALM_SIDE,
                confidence = (1.0 - dorsalConfidence).coerceIn(0.0, 1.0),
                reason = "Fingertip pad texture is visible."
            )
        }
    }

    companion object {
        private const val PALM_DORSAL_CONFIDENCE = 0.36
        private const val FINGER_DORSAL_CONFIDENCE = 0.34
    }
}
