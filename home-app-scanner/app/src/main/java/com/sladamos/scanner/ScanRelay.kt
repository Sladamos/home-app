package com.sladamos.scanner

import com.sladamos.scanner.connection.DatabaseAddress
import com.sladamos.scanner.connection.DatabaseCall
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.connection.PhoneConnection
import java.util.Base64
import org.json.JSONObject

class ScanRelay(
    private val databaseFunctions: DatabaseFunctions,
    private val relayReplyReader: RelayReplyReader,
    private val sessionAnswerReader: SessionAnswerReader,
) {

    private val timeoutMillis = 10_000
    private val coverTimeoutMillis = 30_000

    fun openSession(phoneConnection: PhoneConnection): SessionAnswer {
        val databaseCall = DatabaseCall("open_scan_session", keyOf(phoneConnection), timeoutMillis)
        return sessionAnswerReader.answerOf(replyOf(phoneConnection, databaseCall))
    }

    fun send(scanSession: ScanSession, isbn: String): RelayAnswer {
        val arguments = keyOf(scanSession.phoneConnection)
            .put("session_id", scanSession.sessionId)
            .put("scanned_isbn", isbn)
        return answerOf(scanSession, DatabaseCall("add_phone_isbn", arguments, timeoutMillis))
    }

    fun sendCover(scanSession: ScanSession, coverShot: CoverShot): RelayAnswer {
        val arguments = keyOf(scanSession.phoneConnection)
            .put("session_id", scanSession.sessionId)
            .put("scanned_isbn", coverShot.isbn ?: JSONObject.NULL)
            .put("photo_base64", Base64.getEncoder().encodeToString(coverShot.jpeg))
        return answerOf(scanSession, DatabaseCall("add_phone_cover", arguments, coverTimeoutMillis))
    }

    private fun answerOf(scanSession: ScanSession, databaseCall: DatabaseCall): RelayAnswer {
        val databaseReply = replyOf(scanSession.phoneConnection, databaseCall)
        return relayReplyReader.answerOf(databaseReply?.body.orEmpty())
    }

    private fun keyOf(phoneConnection: PhoneConnection): JSONObject {
        return JSONObject().put("phone_id", phoneConnection.phoneId).put("phone_key", phoneConnection.phoneKey)
    }

    private fun replyOf(phoneConnection: PhoneConnection, databaseCall: DatabaseCall): DatabaseReply? {
        val databaseAddress = DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
        return databaseFunctions.replyOf(databaseAddress, databaseCall)
    }
}
