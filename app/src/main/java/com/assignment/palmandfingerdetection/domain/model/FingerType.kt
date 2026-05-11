package com.assignment.palmandfingerdetection.domain.model

enum class FingerType(val filePart: String, val displayName: String) {
    THUMB("Thumb_Finger", "Thumb"),
    INDEX("Index_Finger", "Index"),
    MIDDLE("Middle_Finger", "Middle"),
    RING("Ring_Finger", "Ring"),
    LITTLE("Little_Finger", "Little");

    companion object {
        val scanOrder = listOf(THUMB, INDEX, MIDDLE, RING, LITTLE)
    }
}
