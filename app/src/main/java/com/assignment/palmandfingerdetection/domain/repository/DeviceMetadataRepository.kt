package com.assignment.palmandfingerdetection.domain.repository

import com.assignment.palmandfingerdetection.domain.model.CameraInfoSnapshot

interface DeviceMetadataRepository {
    fun rearCameraInfo(): CameraInfoSnapshot
}
