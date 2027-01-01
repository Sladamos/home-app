package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseAddress
import com.sladamos.scanner.connection.DatabaseCall
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.connection.PhoneConnection
import org.json.JSONObject

class PhoneFunctions(private val databaseFunctions: DatabaseFunctions) : OrganizerCalls {

    private val timeoutMillis = 10_000

    override fun replyOf(phoneConnection: PhoneConnection, taskOperation: TaskOperation): DatabaseReply? {
        val arguments = JSONObject()
            .put("phone_id", phoneConnection.phoneId)
            .put("phone_key", phoneConnection.phoneKey)
        taskOperation.arguments.forEach { (name, value) -> arguments.put(name, value ?: JSONObject.NULL) }
        val databaseAddress = DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
        val databaseCall = DatabaseCall(taskOperation.function, arguments, timeoutMillis)
        return databaseFunctions.replyOf(databaseAddress, databaseCall)
    }
}
