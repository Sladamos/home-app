package com.sladamos.scanner.connection

enum class PhoneStatus(val reply: String) {
    CONNECTED("connected"),
    WAITING("waiting"),
    DISCONNECTED("disconnected"),
    UNKNOWN(""),
}
