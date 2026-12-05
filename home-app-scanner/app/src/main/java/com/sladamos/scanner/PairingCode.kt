package com.sladamos.scanner

data class PairingCode(
    val projectUrl: String,
    val publishableKey: String,
    val sessionId: String,
    val sessionSecret: String,
    val coverFor: String? = null,
)
