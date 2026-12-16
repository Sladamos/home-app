package com.sladamos.scanner.tocheck

import com.sladamos.scanner.connection.PhoneConnection

interface LongWaitingRelay {

    fun finance(phoneConnection: PhoneConnection): FinanceLongWaiting?

    fun books(phoneConnection: PhoneConnection): Int?
}
