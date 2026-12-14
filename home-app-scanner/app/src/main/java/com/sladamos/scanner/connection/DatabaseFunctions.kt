package com.sladamos.scanner.connection

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class DatabaseFunctions {

    private val firstErrorStatus = 300

    fun replyOf(databaseAddress: DatabaseAddress, databaseCall: DatabaseCall): DatabaseReply? {
        return try {
            val address = URL(databaseAddress.projectUrl + "/rest/v1/rpc/" + databaseCall.function)
            val connection = address.openConnection() as HttpURLConnection
            connection.setRequestProperty("apikey", databaseAddress.publishableKey)
            replyOf(connection, databaseCall)
        } catch (unreachable: IOException) {
            null
        }
    }

    private fun replyOf(connection: HttpURLConnection, databaseCall: DatabaseCall): DatabaseReply {
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = databaseCall.timeoutMillis
            connection.readTimeout = databaseCall.timeoutMillis
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            val body = databaseCall.arguments.toString().toByteArray(Charsets.UTF_8)
            connection.outputStream.use { output -> output.write(body) }
            val status = connection.responseCode
            if (status >= firstErrorStatus) {
                return DatabaseReply(status, "")
            }
            return DatabaseReply(status, connection.inputStream.use { input -> input.readBytes().toString(Charsets.UTF_8) })
        } finally {
            connection.disconnect()
        }
    }
}
