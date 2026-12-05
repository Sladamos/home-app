package com.sladamos.scanner

enum class RelayAnswer(val reply: String, val status: ScanStatus) {
    ADDED("added", ScanStatus.SENT),
    ALREADY_SCANNED("already_scanned", ScanStatus.SENT),
    SESSION_ENDED("session_ended", ScanStatus.FAILED),
    SESSION_FULL("session_full", ScanStatus.FAILED),
    NOT_DELIVERED("", ScanStatus.FAILED),
}
