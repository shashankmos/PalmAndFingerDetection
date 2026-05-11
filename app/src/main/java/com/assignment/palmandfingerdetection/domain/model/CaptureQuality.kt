package com.assignment.palmandfingerdetection.domain.model

data class CaptureQuality(
    val brightnessScore: Double,
    val lightingType: LightingType,
    val blurScore: Double,
    val focusDistance: Float?
)
