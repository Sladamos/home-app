package com.sladamos.scanner

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ScanRelay(private val relayReplyReader: RelayReplyReader) {

    private val timeoutMillis = 10_000
    private val firstErrorStatus = 300

    fun send(pairingCode: PairingCode, isbn: String): RelayAnswer {
        val address = URL(pairingCode.projectUrl + "/rest/v1/rpc/add_scanned_isbn")
        val body = JSONObject()
            .put("session_id", pairingCode.sessionId)
            .put("session_secret", pairingCode.sessionSecret)
            .put("scanned_isbn", isbn)
            .toString()
        return try {
            answerOf(address.openConnection() as HttpURLConnection, pairingCode, body)
        } catch (exception: IOException) {
            RelayAnswer.NOT_DELIVERED
        }
    }

    private fun answerOf(connection: HttpURLConnection, pairingCode: PairingCode, body: String): RelayAnswer {
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.doOutput = true
            connection.setRequestProperty("apikey", pairingCode.publishableKey)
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
