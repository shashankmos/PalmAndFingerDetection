package com.assignment.palmandfingerdetection.domain.repository

import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.HandSide
import java.io.File

interface ImageStorageRepository {
    fun createPalmImageFile(handSide: HandSide): File
    fun createFingerImageFile(handSide: HandSide, fingerType: FingerType): File
    fun fingerDataFolderPath(): String
}
