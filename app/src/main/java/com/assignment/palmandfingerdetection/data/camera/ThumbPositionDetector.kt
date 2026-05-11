package com.assignment.palmandfingerdetection.data.camera

import com.assignment.palmandfingerdetection.domain.model.ThumbPosition
import kotlin.math.abs

data class ThumbSideFeatures(
    val lowerSideSkinRatio: Double,
    val upperSideSkinRatio: Double,
    val separationGapRatio: Double,
    val edgeScore: Double,
    val textureScore: Double
)

data class ThumbPositionDetection(
    val position: ThumbPosition,
    val confidence: Double,
    val leftScore: Double,
    val rightScore: Double,
    val reason: String
)

class ThumbPositionDetector {

    fun detect(
        leftFeatures: ThumbSideFeatures,
        rightFeatures: ThumbSideFeatures
    ): ThumbPositionDetection {
        val leftScore = scoreSide(leftFeatures)
        val rightScore = scoreSide(rightFeatures)
        val maxScore = maxOf(leftScore, rightScore)
        val confidence = if (maxScore <= 0.0) 0.0 else (abs(leftScore - rightScore) / maxScore).coerceIn(0.0, 1.0)
        val position = when {
            confidence < MIN_CONFIDENCE -> ThumbPosition.UNKNOWN
            leftScore > rightScore -> ThumbPosition.LEFT_SIDE
            else -> ThumbPosition.RIGHT_SIDE
        }

        return ThumbPositionDetection(
            position = position,
            confidence = confidence,
            leftScore = leftScore,
            rightScore = rightScore,
            reason = "Thumb protrusion scores left=${"%.2f".format(leftScore)}, right=${"%.2f".format(rightScore)}."
        )
    }

    private fun scoreSide(features: ThumbSideFeatures): Double {
        val lowerProtrusion = features.lowerSideSkinRatio
        val upperPenalty = features.upperSideSkinRatio * 0.35
        val lowerDominance = (features.lowerSideSkinRatio - features.upperSideSkinRatio).coerceAtLeast(0.0)
        val separation = features.separationGapRatio
        val detail = features.edgeScore / 28.0 + features.textureScore / 32.0

        return (
            lowerProtrusion * 1.35 +
                lowerDominance * 1.10 +
                separation * 0.90 +
                detail -
                upperPenalty
            ).coerceAtLeast(0.0)
    }

    companion object {
        private const val MIN_CONFIDENCE = 0.10
    }
}
