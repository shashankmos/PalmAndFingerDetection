package com.assignment.palmandfingerdetection.domain.repository

interface FeatureMatcher {
    fun similarity(reference: List<Double>, candidate: List<Double>): Double
}
