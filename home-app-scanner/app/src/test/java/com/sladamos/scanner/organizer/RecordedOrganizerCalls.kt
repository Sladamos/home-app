package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.connection.PhoneConnection

class RecordedOrganizerCalls : OrganizerCalls {

    val called = mutableListOf<String>()
    val replies = mutableMapOf<String, DatabaseReply>()

    override fun replyOf(phoneConnection: PhoneConnection, taskOperation: TaskOperation): DatabaseReply? {
        called += taskOperation.function
        return replies[taskOperation.function]
    }
}
