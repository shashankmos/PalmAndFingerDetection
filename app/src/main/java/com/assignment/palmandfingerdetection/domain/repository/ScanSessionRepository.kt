package com.assignment.palmandfingerdetection.domain.repository

import com.assignment.palmandfingerdetection.domain.model.CapturedFinger
import com.assignment.palmandfingerdetection.domain.model.PalmSession
import com.assignment.palmandfingerdetection.domain.model.ScanResult

interface ScanSessionRepository {
    fun savePalmSession(session: PalmSession)
    fun getPalmSession(): PalmSession?
    fun addCapturedFinger(finger: CapturedFinger)
    fun getCapturedFingers(): List<CapturedFinger>
    fun getScanResult(): ScanResult?
    fun clear()
}
