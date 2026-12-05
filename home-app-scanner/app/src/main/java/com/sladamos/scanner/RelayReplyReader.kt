package com.sladamos.scanner

class RelayReplyReader {

    fun answerOf(body: String): RelayAnswer {
        val reply = body.trim().trim('"')
        return RelayAnswer.entries.firstOrNull { answer -> answer.reply.isNotEmpty() && answer.reply == reply }
            ?: RelayAnswer.NOT_DELIVERED
    }
}
