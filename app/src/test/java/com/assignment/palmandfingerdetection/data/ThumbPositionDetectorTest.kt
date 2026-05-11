package com.assignment.palmandfingerdetection.data

import com.assignment.palmandfingerdetection.data.camera.ThumbPositionDetector
import com.assignment.palmandfingerdetection.data.camera.ThumbSideFeatures
import com.assignment.palmandfingerdetection.domain.model.ThumbPosition
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbPositionDetectorTest {

    private val detector = ThumbPositionDetector()

    @Test
    fun detectsLeftThumbWhenLeftSideHasSeparatedLowerProtrusion() {
        val result = detector.detect(
            leftFeatures = ThumbSideFeatures(
                lowerSideSkinRatio = 0.76,
                upperSideSkinRatio = 0.18,
                separationGapRatio = 0.72,
                edgeScore = 8.0,
                textureScore = 7.0
            ),
            rightFeatures = ThumbSideFeatures(
                lowerSideSkinRatio = 0.30,
                upperSideSkinRatio = 0.24,
                separationGapRatio = 0.28,
                edgeScore = 4.0,
                textureScore = 4.0
            )
        )

        assertEquals(ThumbPosition.LEFT_SIDE, result.position)
    }

    @Test
    fun detectsRightThumbWhenRightSideHasSeparatedLowerProtrusion() {
        val result = detector.detect(
            leftFeatures = ThumbSideFeatures(
                lowerSideSkinRatio = 0.28,
                upperSideSkinRatio = 0.22,
                separationGapRatio = 0.24,
                edgeScore = 4.0,
                textureScore = 4.0
            ),
            rightFeatures = ThumbSideFeatures(
                lowerSideSkinRatio = 0.78,
                upperSideSkinRatio = 0.20,
                separationGapRatio = 0.74,
                edgeScore = 8.5,
                textureScore = 7.5
            )
        )

        assertEquals(ThumbPosition.RIGHT_SIDE, result.position)
    }

    @Test
    fun returnsUnknownWhenBothSidesLookSimilar() {
        val result = detector.detect(
            leftFeatures = ThumbSideFeatures(
                lowerSideSkinRatio = 0.50,
                upperSideSkinRatio = 0.30,
                separationGapRatio = 0.45,
                edgeScore = 5.0,
                textureScore = 5.0
            ),
            rightFeatures = ThumbSideFeatures(
                lowerSideSkinRatio = 0.52,
                upperSideSkinRatio = 0.31,
                separationGapRatio = 0.44,
                edgeScore = 5.1,
                textureScore = 5.0
            )
        )

        assertEquals(ThumbPosition.UNKNOWN, result.position)
    }
}
