package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseReply

class OrganizerReplyReader {

    private val missingFunction = 404

    fun answerOf(databaseReply: DatabaseReply?): OrganizerAnswer {
        if (databaseReply?.status == missingFunction) {
            return OrganizerAnswer.OLD_ORGANIZER
        }
        val reply = databaseReply?.body.orEmpty().trim().trim('"')
        return OrganizerAnswer.entries.firstOrNull { answer -> answer.reply.isNotEmpty() && answer.reply == reply }
            ?: OrganizerAnswer.NOT_DELIVERED
    }
}
