package com.assignment.palmandfingerdetection.data

import com.assignment.palmandfingerdetection.data.camera.DemoFeatureMatcher
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoFeatureMatcherTest {

    private val matcher = DemoFeatureMatcher()

    @Test
    fun identicalVectorsHaveHigherSimilarityThanDifferentVectors() {
        val reference = listOf(0.1, 0.2, 0.3, 0.4)
        val same = matcher.similarity(reference, reference)
        val different = matcher.similarity(reference, listOf(0.9, 0.8, 0.7, 0.6))

        assertTrue(same > different)
    }
}
