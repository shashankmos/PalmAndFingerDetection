package com.assignment.palmandfingerdetection.data.device

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.Settings
import com.assignment.palmandfingerdetection.domain.model.CameraInfoSnapshot
import com.assignment.palmandfingerdetection.domain.repository.DeviceMetadataRepository

class AndroidDeviceMetadataRepository(
    private val context: Context
) : DeviceMetadataRepository {

    override fun rearCameraInfo(): CameraInfoSnapshot {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val fallback = CameraInfoSnapshot(
            deviceId = deviceId,
            lensFacing = "Rear",
            cameraId = "unknown",
            focalLength = null,
            aperture = null,
            focusDistance = null
        )

        return cameraManager.cameraIdList
            .asSequence()
            .mapNotNull { cameraId ->
                runCatching {
                    val characteristics = cameraManager.getCameraCharacteristics(cameraId)
                    val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                    if (facing != CameraCharacteristics.LENS_FACING_BACK) return@runCatching null
                    val focalLength = characteristics
                        .get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                        ?.firstOrNull()
                    val aperture = characteristics
                        .get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                        ?.firstOrNull()
                    val focusDistance = characteristics
                        .get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
                    CameraInfoSnapshot(
                        deviceId = deviceId,
                        lensFacing = "Rear",
                        cameraId = cameraId,
                        focalLength = focalLength,
                        aperture = aperture,
                        focusDistance = focusDistance
                    )
                }.getOrNull()
            }
            .firstOrNull()
            ?: fallback
    }
}
