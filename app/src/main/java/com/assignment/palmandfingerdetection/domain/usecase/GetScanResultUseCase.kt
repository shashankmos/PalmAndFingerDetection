package com.assignment.palmandfingerdetection.domain.usecase

import com.assignment.palmandfingerdetection.domain.model.ScanResult
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository

class GetScanResultUseCase(
    private val sessionRepository: ScanSessionRepository
) {
    fun execute(): ScanResult? = sessionRepository.getScanResult()
}
