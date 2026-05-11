package com.assignment.palmandfingerdetection.presentation.palm

import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis

data class PalmUiState(
    val statusText: String = "Place palm side inside the guide",
    val qualityText: String = "Brightness: -- | Blur: --",
    val errorText: String = "",
    val canAttemptCapture: Boolean = false,
    val analysis: FrameAnalysis? = null
)
