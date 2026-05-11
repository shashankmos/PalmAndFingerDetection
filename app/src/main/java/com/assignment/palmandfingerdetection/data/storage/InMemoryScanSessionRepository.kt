package com.assignment.palmandfingerdetection.data.storage

import com.assignment.palmandfingerdetection.domain.model.CapturedFinger
import com.assignment.palmandfingerdetection.domain.model.PalmSession
import com.assignment.palmandfingerdetection.domain.model.ScanResult
import com.assignment.palmandfingerdetection.domain.repository.ScanSessionRepository

class InMemoryScanSessionRepository : ScanSessionRepository {
    private var palmSession: PalmSession? = null
    private val fingers = mutableListOf<CapturedFinger>()

    override fun savePalmSession(session: PalmSession) {
        palmSession = session
        fingers.clear()
    }

    override fun getPalmSession(): PalmSession? = palmSession

    override fun addCapturedFinger(finger: CapturedFinger) {
        fingers.removeAll { it.fingerType == finger.fingerType && it.handSide == finger.handSide }
        fingers.add(finger)
    }

    override fun getCapturedFingers(): List<CapturedFinger> = fingers.toList()

    override fun getScanResult(): ScanResult? {
        val session = palmSession ?: return null
        return ScanResult(session = session, fingers = fingers.toList())
    }

    override fun clear() {
        palmSession = null
        fingers.clear()
    }
}
