package com.assignment.palmandfingerdetection.domain.usecase

import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository

class ResetScanUseCase(
    private val sessionRepository: ScanSessionRepository
) {
    fun execute() = sessionRepository.clear()
}
