package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class RelayReplyReaderTest {

    private val relayReplyReader = RelayReplyReader()

    @Test
    fun readsTheReplyOfTheDatabaseFunction() {
        assertThat(relayReplyReader.answerOf("\"added\"")).isEqualTo(RelayAnswer.ADDED)
        assertThat(relayReplyReader.answerOf("\"already_scanned\"")).isEqualTo(RelayAnswer.ALREADY_SCANNED)
        assertThat(relayReplyReader.answerOf("\"in_library\"")).isEqualTo(RelayAnswer.IN_LIBRARY)
        assertThat(relayReplyReader.answerOf("\"session_ended\"")).isEqualTo(RelayAnswer.SESSION_ENDED)
        assertThat(relayReplyReader.answerOf("\"session_full\"")).isEqualTo(RelayAnswer.SESSION_FULL)
        assertThat(relayReplyReader.answerOf("\"disconnected\"")).isEqualTo(RelayAnswer.DISCONNECTED)
    }

    @Test
    fun treatsAnythingElseAsNotDelivered() {
        assertThat(relayReplyReader.answerOf("{\"message\":\"oops\"}")).isEqualTo(RelayAnswer.NOT_DELIVERED)
        assertThat(relayReplyReader.answerOf("")).isEqualTo(RelayAnswer.NOT_DELIVERED)
    }
}
