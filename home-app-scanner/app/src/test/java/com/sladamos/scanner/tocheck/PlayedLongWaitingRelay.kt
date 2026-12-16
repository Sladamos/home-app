package com.sladamos.scanner.tocheck

import com.sladamos.scanner.connection.PhoneConnection

class PlayedLongWaitingRelay : LongWaitingRelay {

    var finance: FinanceLongWaiting? = FinanceLongWaiting(0, 0)
    var books: Int? = 0
    val asked = mutableListOf<String>()

    override fun finance(phoneConnection: PhoneConnection): FinanceLongWaiting? {
        asked += "finance"
        return finance
    }

    override fun books(phoneConnection: PhoneConnection): Int? {
        asked += "books"
        return books
    }
}
