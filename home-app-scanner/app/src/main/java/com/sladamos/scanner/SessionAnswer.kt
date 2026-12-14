package com.sladamos.scanner

data class SessionAnswer(val status: SessionStatus, val sessionId: String? = null, val coverFor: String? = null)
