package com.assignment.palmandfingerdetection.domain.model

data class FingerFeatureRecord(
    val handSide: HandSide,
    val fingerType: FingerType,
    val featureVector: List<Double>,
    val textureScore: Double
)
