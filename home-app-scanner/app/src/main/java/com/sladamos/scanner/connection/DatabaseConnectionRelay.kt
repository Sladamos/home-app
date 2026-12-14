package com.sladamos.scanner.connection

import org.json.JSONObject

class DatabaseConnectionRelay(
    private val databaseFunctions: DatabaseFunctions,
    private val connectionReplyReader: ConnectionReplyReader,
    private val phoneKeys: PhoneKeys,
    private val phoneName: PhoneName,
) : ConnectionRelay {

    private val timeoutMillis = 10_000

    override fun claim(phonePairingCode: PhonePairingCode, phoneConnection: PhoneConnection): ClaimAnswer {
        val arguments = JSONObject()
            .put("pairing_id", phonePairingCode.pairingId)
            .put("pairing_secret", phonePairingCode.pairingSecret)
            .put("phone_id", phoneConnection.phoneId)
            .put("phone_name", phoneName.text())
            .put("phone_key_hash", phoneKeys.hashOf(phoneConnection.phoneKey))
        val reply = replyOf(phoneConnection, DatabaseCall("claim_phone_pairing", arguments, timeoutMillis))
        return connectionReplyReader.claimOf(reply)
    }

    override fun statusOf(phoneConnection: PhoneConnection): PhoneStatus {
        val reply = replyOf(phoneConnection, DatabaseCall("phone_status", keyOf(phoneConnection), timeoutMillis))
        return connectionReplyReader.statusOf(reply)
    }

    override fun disconnect(phoneConnection: PhoneConnection) {
        replyOf(phoneConnection, DatabaseCall("disconnect_phone", keyOf(phoneConnection), timeoutMillis))
    }

    private fun keyOf(phoneConnection: PhoneConnection): JSONObject {
        return JSONObject().put("phone_id", phoneConnection.phoneId).put("phone_key", phoneConnection.phoneKey)
    }

    private fun replyOf(phoneConnection: PhoneConnection, databaseCall: DatabaseCall): DatabaseReply? {
        val databaseAddress = DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
        return databaseFunctions.replyOf(databaseAddress, databaseCall)
    }
}
