package com.assignment.palmandfingerdetection.domain.model

data class CapturedFinger(
    val handSide: HandSide,
    val fingerType: FingerType,
    val imagePath: String,
    val quality: CaptureQuality,
    val matchScore: Double
)
