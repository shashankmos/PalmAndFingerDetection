package com.assignment.palmandfingerdetection.domain.model

sealed class FingerValidationResult {
    data class Accepted(val score: Double) : FingerValidationResult()
    data object NoPalmSession : FingerValidationResult()
    data object NoHandDetected : FingerValidationResult()
    data object DorsalFingerDetected : FingerValidationResult()
    data object BlurryImage : FingerValidationResult()
    data object BadLighting : FingerValidationResult()
    data object IncorrectFinger : FingerValidationResult()
    data object FingerDoesNotMatch : FingerValidationResult()
}
