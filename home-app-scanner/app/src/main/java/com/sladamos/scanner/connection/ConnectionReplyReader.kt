package com.sladamos.scanner.connection

class ConnectionReplyReader {

    private val number = Regex("[0-9]{4}")
    private val codeEnded = "pairing_ended"

    fun claimOf(databaseReply: DatabaseReply?): ClaimAnswer {
        val reply = textOf(databaseReply)
        if (number.matches(reply)) {
            return ClaimAnswer(ClaimStatus.WAITING, reply)
        }
        return ClaimAnswer(if (reply == codeEnded) ClaimStatus.CODE_ENDED else ClaimStatus.NO_CONNECTION, null)
    }

    fun statusOf(databaseReply: DatabaseReply?): PhoneStatus {
        val reply = textOf(databaseReply)
        return PhoneStatus.entries.firstOrNull { status -> status.reply == reply } ?: PhoneStatus.UNKNOWN
    }

    private fun textOf(databaseReply: DatabaseReply?): String = databaseReply?.body.orEmpty().trim().trim('"')
}
