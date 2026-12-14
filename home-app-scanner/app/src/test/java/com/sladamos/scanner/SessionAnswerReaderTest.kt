package com.sladamos.scanner

import com.sladamos.scanner.connection.DatabaseReply
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SessionAnswerReaderTest {

    private val sessionAnswerReader = SessionAnswerReader()

    @Test
    fun readsTheSessionOpenedOnTheComputer() {
        val scanning = DatabaseReply(200, "{\"status\":\"open\",\"session\":\"s-1\",\"coverFor\":null}")
        val cover = DatabaseReply(200, "{\"status\":\"open\",\"session\":\"s-2\",\"coverFor\":\"Diuna\"}")

        assertThat(sessionAnswerReader.answerOf(scanning)).isEqualTo(SessionAnswer(SessionStatus.OPEN, "s-1"))
        assertThat(sessionAnswerReader.answerOf(cover)).isEqualTo(SessionAnswer(SessionStatus.OPEN, "s-2", "Diuna"))
    }

    @Test
    fun knowsWhyNothingCanBeScanned() {
        assertThat(sessionAnswerReader.answerOf(DatabaseReply(200, "{\"status\":\"closed\"}")).status)
            .isEqualTo(SessionStatus.CLOSED)
        assertThat(sessionAnswerReader.answerOf(DatabaseReply(200, "{\"status\":\"disconnected\"}")).status)
            .isEqualTo(SessionStatus.DISCONNECTED)
        assertThat(sessionAnswerReader.answerOf(DatabaseReply(404, "")).status).isEqualTo(SessionStatus.OLD_HOME_APP)
        assertThat(sessionAnswerReader.answerOf(null).status).isEqualTo(SessionStatus.NO_CONNECTION)
    }

    @Test
    fun treatsAnUnreadableReplyAsNoConnection() {
        assertThat(sessionAnswerReader.answerOf(DatabaseReply(500, "")).status).isEqualTo(SessionStatus.NO_CONNECTION)
        assertThat(sessionAnswerReader.answerOf(DatabaseReply(200, "{\"status\":\"open\"}")).status)
            .isEqualTo(SessionStatus.NO_CONNECTION)
    }
}
