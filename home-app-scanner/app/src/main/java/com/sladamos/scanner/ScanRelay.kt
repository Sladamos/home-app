package com.sladamos.scanner

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

class ScanRelay(private val relayReplyReader: RelayReplyReader) {

    private val timeoutMillis = 10_000
    private val coverTimeoutMillis = 30_000
    private val firstErrorStatus = 300

    fun send(pairingCode: PairingCode, isbn: String): RelayAnswer {
        val body = JSONObject()
            .put("session_id", pairingCode.sessionId)
            .put("session_secret", pairingCode.sessionSecret)
            .put("scanned_isbn", isbn)
            .toString()
        return answerOf(RelayCall(pairingCode, "add_scanned_isbn", timeoutMillis), body)
    }

    fun sendCover(pairingCode: PairingCode, coverShot: CoverShot): RelayAnswer {
        val body = JSONObject()
            .put("session_id", pairingCode.sessionId)
            .put("session_secret", pairingCode.sessionSecret)
            .put("scanned_isbn", coverShot.isbn ?: JSONObject.NULL)
            .put("photo_base64", Base64.getEncoder().encodeToString(coverShot.jpeg))
            .toString()
        return answerOf(RelayCall(pairingCode, "add_scanned_cover", coverTimeoutMillis), body)
    }

    private fun answerOf(relayCall: RelayCall, body: String): RelayAnswer {
        return try {
            val address = URL(relayCall.pairingCode.projectUrl + "/rest/v1/rpc/" + relayCall.function)
            answerOf(address.openConnection() as HttpURLConnection, relayCall, body)
        } catch (exception: IOException) {
            RelayAnswer.NOT_DELIVERED
        }
    }

    private fun answerOf(connection: HttpURLConnection, relayCall: RelayCall, body: String): RelayAnswer {
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = relayCall.timeoutMillis
            connection.readTimeout = relayCall.timeoutMillis
            connection.doOutput = true
            connection.setRequestProperty("apikey", relayCall.pairingCode.publishableKey)
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.outputStream.use { output -> output.write(body.toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode >= firstErrorStatus) {
                return RelayAnswer.NOT_DELIVERED
            }
            val reply = connection.inputStream.use { input -> input.readBytes().toString(Charsets.UTF_8) }
            return relayReplyReader.answerOf(reply)
        } finally {
            connection.disconnect()
        }
    }
}
