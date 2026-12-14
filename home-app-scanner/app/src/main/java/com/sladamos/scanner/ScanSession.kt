package com.sladamos.scanner

import com.sladamos.scanner.connection.PhoneConnection

data class ScanSession(val phoneConnection: PhoneConnection, val sessionId: String, val coverFor: String? = null)
