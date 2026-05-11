package com.assignment.palmandfingerdetection.data.storage

import android.content.Context
import android.os.Environment
import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.HandSide
import com.assignment.palmandfingerdetection.domain.repository.ImageStorageRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppImageStorageRepository(
    private val context: Context
) : ImageStorageRepository {

    override fun createPalmImageFile(handSide: HandSide): File {
        return File(fingerDataFolder(), "${handSide.filePrefix}_${timestamp()}.jpg")
    }

    override fun createFingerImageFile(handSide: HandSide, fingerType: FingerType): File {
        return File(fingerDataFolder(), "${handSide.filePrefix}_${fingerType.filePart}_${timestamp()}.jpg")
    }

    override fun fingerDataFolderPath(): String = fingerDataFolder().absolutePath

    private fun fingerDataFolder(): File {
        val pictures = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
        return File(pictures, "Finger Data").apply { mkdirs() }
    }

    private fun timestamp(): String {
        return SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
    }
}
