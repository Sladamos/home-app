package com.sladamos.scanner

enum class RelayAnswer(val reply: String, val status: ScanStatus) {
    ADDED("added", ScanStatus.SENT),
    ALREADY_SCANNED("already_scanned", ScanStatus.SENT),
    IN_LIBRARY("in_library", ScanStatus.IN_LIBRARY),
    SESSION_ENDED("session_ended", ScanStatus.FAILED),
    SESSION_FULL("session_full", ScanStatus.FAILED),
    DISCONNECTED("disconnected", ScanStatus.FAILED),
    NOT_DELIVERED("", ScanStatus.FAILED),
}
