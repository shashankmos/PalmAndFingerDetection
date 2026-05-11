package com.assignment.palmandfingerdetection.domain.model

data class CameraInfoSnapshot(
    val deviceId: String,
    val lensFacing: String,
    val cameraId: String,
    val focalLength: Float?,
    val aperture: Float?,
    val focusDistance: Float?
)
