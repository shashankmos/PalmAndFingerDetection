package com.assignment.palmandfingerdetection.domain.model

data class FrameAnalysis(
    val stage: CaptureStage,
    val quality: CaptureQuality,
    val hasHandCandidate: Boolean,
    val detectedHandSide: HandSide?,
    val detectedFingerType: FingerType?,
    val fingerCount: Int,
    val dorsalSideDetected: Boolean,
    val featureVector: List<Double>,
    val surfaceSide: SurfaceSide = if (dorsalSideDetected) SurfaceSide.DORSAL_SIDE else SurfaceSide.PALM_SIDE,
    val dorsalConfidence: Double = if (dorsalSideDetected) 1.0 else 0.0,
    val dorsalReason: String = "",
    val thumbPosition: ThumbPosition = ThumbPosition.UNKNOWN,
    val handDetectionReason: String = "",
    val handOrientationConfidence: Double = 0.0
) {
    val canCapture: Boolean
        get() = hasHandCandidate &&
            !dorsalSideDetected &&
            detectedHandSide != null &&
            handOrientationConfidence >= MIN_HAND_ORIENTATION_CONFIDENCE

    companion object {
        const val MIN_ACCEPTABLE_BLUR = 5.0
        const val MIN_HAND_ORIENTATION_CONFIDENCE = 0.12
    }
}
