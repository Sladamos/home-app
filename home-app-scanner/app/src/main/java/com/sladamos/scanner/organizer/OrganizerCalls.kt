package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.connection.PhoneConnection

/** Calls the organizer functions of the connected database. */
interface OrganizerCalls {

    fun replyOf(phoneConnection: PhoneConnection, taskOperation: TaskOperation): DatabaseReply?
}
