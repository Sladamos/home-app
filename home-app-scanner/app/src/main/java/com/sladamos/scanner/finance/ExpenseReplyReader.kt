package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.DatabaseReply

class ExpenseReplyReader {

    private val missingFunction = 404

    fun answerOf(databaseReply: DatabaseReply?): ExpenseAnswer {
        if (databaseReply?.status == missingFunction) {
            return ExpenseAnswer.OLD_FINANCE
        }
        val reply = databaseReply?.body.orEmpty().trim().trim('"')
        return ExpenseAnswer.entries.firstOrNull { answer -> answer.reply.isNotEmpty() && answer.reply == reply }
            ?: ExpenseAnswer.NOT_DELIVERED
    }
}
