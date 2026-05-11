package com.assignment.palmandfingerdetection.di

import android.content.Context
import com.assignment.palmandfingerdetection.data.camera.DemoFeatureMatcher
import com.assignment.palmandfingerdetection.data.device.AndroidDeviceMetadataRepository
import com.assignment.palmandfingerdetection.data.storage.AppImageStorageRepository
import com.assignment.palmandfingerdetection.data.storage.InMemoryScanSessionRepository
import com.assignment.palmandfingerdetection.domain.repository.DeviceMetadataRepository
import com.assignment.palmandfingerdetection.domain.repository.FeatureMatcher
import com.assignment.palmandfingerdetection.domain.repository.ImageStorageRepository
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository
import com.assignment.palmandfingerdetection.domain.usecase.AddCapturedFingerUseCase
import com.assignment.palmandfingerdetection.domain.usecase.GetScanResultUseCase
import com.assignment.palmandfingerdetection.domain.usecase.ResetScanUseCase
import com.assignment.palmandfingerdetection.domain.usecase.SavePalmSessionUseCase
import com.assignment.palmandfingerdetection.domain.usecase.ValidateFingerUseCase

class AppContainer(context: Context) {
    val imageStorageRepository: ImageStorageRepository =
        AppImageStorageRepository(context.applicationContext)
    val sessionRepository: ScanSessionRepository = InMemoryScanSessionRepository()
    val deviceMetadataRepository: DeviceMetadataRepository =
        AndroidDeviceMetadataRepository(context.applicationContext)
    val featureMatcher: FeatureMatcher = DemoFeatureMatcher()

    val savePalmSessionUseCase = SavePalmSessionUseCase(sessionRepository)
    val validateFingerUseCase = ValidateFingerUseCase(sessionRepository, featureMatcher)
    val addCapturedFingerUseCase = AddCapturedFingerUseCase(sessionRepository)
    val getScanResultUseCase = GetScanResultUseCase(sessionRepository)
    val resetScanUseCase = ResetScanUseCase(sessionRepository)
}
