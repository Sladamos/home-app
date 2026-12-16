package com.sladamos.scanner.tocheck

import com.sladamos.scanner.connection.DatabaseAddress
import com.sladamos.scanner.connection.DatabaseCall
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.PhoneConnection
import org.json.JSONObject

class DatabaseLongWaitingRelay(
    private val databaseFunctions: DatabaseFunctions,
    private val longWaitingReader: LongWaitingReader,
) : LongWaitingRelay {

    private val timeoutMillis = 10_000

    override fun finance(phoneConnection: PhoneConnection): FinanceLongWaiting? {
        val databaseReply = databaseFunctions.replyOf(addressOf(phoneConnection), callOf("finance_long_waiting", phoneConnection))
        return longWaitingReader.financeOf(databaseReply)
    }

    override fun books(phoneConnection: PhoneConnection): Int? {
        val databaseReply = databaseFunctions.replyOf(addressOf(phoneConnection), callOf("books_long_waiting", phoneConnection))
        return longWaitingReader.booksOf(databaseReply)
    }

    private fun addressOf(phoneConnection: PhoneConnection): DatabaseAddress {
        return DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
    }

    private fun callOf(function: String, phoneConnection: PhoneConnection): DatabaseCall {
        val arguments = JSONObject()
            .put("phone_id", phoneConnection.phoneId)
            .put("phone_key", phoneConnection.phoneKey)
        return DatabaseCall(function, arguments, timeoutMillis)
    }
}
