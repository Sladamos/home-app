package com.sladamos.scanner.connection

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ConnectionReplyReaderTest {

    private val connectionReplyReader = ConnectionReplyReader()

    @Test
    fun readsTheNumberToCompareWithTheComputer() {
        assertThat(connectionReplyReader.claimOf(DatabaseReply(200, "\"4821\"")))
            .isEqualTo(ClaimAnswer(ClaimStatus.WAITING, "4821"))
    }

    @Test
    fun tellsAnEndedCodeFromAMissingConnection() {
        assertThat(connectionReplyReader.claimOf(DatabaseReply(200, "\"pairing_ended\"")).status)
            .isEqualTo(ClaimStatus.CODE_ENDED)
        assertThat(connectionReplyReader.claimOf(DatabaseReply(503, "")).status).isEqualTo(ClaimStatus.NO_CONNECTION)
        assertThat(connectionReplyReader.claimOf(null).status).isEqualTo(ClaimStatus.NO_CONNECTION)
    }

    @Test
    fun neverTakesAFailedCallForADisconnection() {
        assertThat(connectionReplyReader.statusOf(DatabaseReply(200, "\"connected\""))).isEqualTo(PhoneStatus.CONNECTED)
        assertThat(connectionReplyReader.statusOf(DatabaseReply(200, "\"waiting\""))).isEqualTo(PhoneStatus.WAITING)
        assertThat(connectionReplyReader.statusOf(DatabaseReply(200, "\"disconnected\"")))
            .isEqualTo(PhoneStatus.DISCONNECTED)
        assertThat(connectionReplyReader.statusOf(DatabaseReply(500, ""))).isEqualTo(PhoneStatus.UNKNOWN)
        assertThat(connectionReplyReader.statusOf(null)).isEqualTo(PhoneStatus.UNKNOWN)
    }
}
