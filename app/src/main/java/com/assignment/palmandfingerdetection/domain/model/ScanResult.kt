package com.assignment.palmandfingerdetection.domain.model

data class ScanResult(
    val session: PalmSession,
    val fingers: List<CapturedFinger>
)
