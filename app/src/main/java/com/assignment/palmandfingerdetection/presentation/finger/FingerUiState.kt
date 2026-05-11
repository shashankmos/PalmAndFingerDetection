package com.assignment.palmandfingerdetection.presentation.finger

import com.assignment.palmandfingerdetection.domain.model.FingerType
import com.assignment.palmandfingerdetection.domain.model.FrameAnalysis

data class FingerUiState(
    val countText: String = "1/5",
    val expectedFingerText: String = "Scan Thumb",
    val qualityText: String = "Brightness: -- | Blur: --",
    val errorText: String = "",
    val expectedFinger: FingerType = FingerType.THUMB,
    val analysis: FrameAnalysis? = null
)
