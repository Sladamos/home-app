package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDateTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DatabaseOrganizerRelayTest {

    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "sb_publishable", "p1", "key")
    private val organizerCalls = RecordedOrganizerCalls()
    private val organizerRelay = DatabaseOrganizerRelay(organizerCalls, AgendaReader(), OrganizerReplyReader())
    private val sentence = WrittenSentence("t1", phoneConnection.projectUrl, "jutro 9 tabletki", "", LocalDateTime.now())

    @Test
    fun plansTheTaskAtOnce() {
        organizerCalls.replies["plan_phone_task"] = DatabaseReply(200, "\"added\"")

        assertThat(organizerRelay.send(phoneConnection, sentence)).isEqualTo(OrganizerAnswer.ADDED)
        assertThat(organizerCalls.called).containsExactly("plan_phone_task")
    }

    @Test
    fun leavesTheSentenceToBeCheckedByAnOlderOrganizer() {
        organizerCalls.replies["plan_phone_task"] = DatabaseReply(404, "")
        organizerCalls.replies["put_phone_task"] = DatabaseReply(200, "\"added\"")

        assertThat(organizerRelay.send(phoneConnection, sentence)).isEqualTo(OrganizerAnswer.ADDED)
        assertThat(organizerCalls.called).containsExactly("plan_phone_task", "put_phone_task")
    }

    @Test
    fun triesAgainLaterWithoutInternet() {
        assertThat(organizerRelay.send(phoneConnection, sentence)).isEqualTo(OrganizerAnswer.NOT_DELIVERED)
        assertThat(organizerCalls.called).containsExactly("plan_phone_task")
    }
}
