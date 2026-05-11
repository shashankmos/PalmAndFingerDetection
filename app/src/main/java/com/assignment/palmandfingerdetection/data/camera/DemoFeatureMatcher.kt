package com.assignment.palmandfingerdetection.data.camera

import com.assignment.palmandfingerdetection.domain.repository.FeatureMatcher
import kotlin.math.sqrt

class DemoFeatureMatcher : FeatureMatcher {
    override fun similarity(reference: List<Double>, candidate: List<Double>): Double {
        if (reference.isEmpty() || candidate.isEmpty()) return 0.0
        val size = minOf(reference.size, candidate.size)
        var distance = 0.0
        for (index in 0 until size) {
            val delta = reference[index] - candidate[index]
            distance += delta * delta
        }
        return 1.0 / (1.0 + sqrt(distance / size))
    }
}
