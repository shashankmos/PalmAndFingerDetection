package com.assignment.palmandfingerdetection.domain.model

data class PalmSession(
    val handSide: HandSide,
    val palmImagePath: String,
    val fingerRecords: Map<FingerType, FingerFeatureRecord>,
    val palmQuality: CaptureQuality,
    val cameraInfo: CameraInfoSnapshot
)
