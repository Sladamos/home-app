package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDateTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class OrganizerDeliveryTest {

    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")
    private val organizerStore = InMemoryOrganizerStore()
    private val organizerRelay = PlayedOrganizerRelay()
    private val organizerDelivery = OrganizerDelivery(organizerStore, organizerRelay)
    private val undo = QueuedOperation(phoneConnection.projectUrl, TaskOperation("undo", mapOf("id" to "c1")))

    private fun sentence(text: String): WrittenSentence {
        return WrittenSentence(text, phoneConnection.projectUrl, text, "", LocalDateTime.of(2026, 12, 18, 9, 30))
    }

    @Test
    fun deliversOperationsAndThenSentencesOnce() {
        organizerStore.operations = listOf(undo)
        organizerStore.sentences = listOf(sentence("paczka"), sentence("kran"))

        assertThat(organizerDelivery.deliverWaiting(phoneConnection)).isEqualTo(OrganizerAnswer.ADDED)
        organizerDelivery.deliverWaiting(phoneConnection)

        assertThat(organizerRelay.calls).containsExactly("undo", "paczka", "kran")
    }

    @Test
    fun keepsEverythingWithoutInternet() {
        organizerStore.operations = listOf(undo)
        organizerStore.sentences = listOf(sentence("paczka"))
        organizerRelay.operationAnswer = OrganizerAnswer.NOT_DELIVERED

        assertThat(organizerDelivery.deliverWaiting(phoneConnection)).isEqualTo(OrganizerAnswer.NOT_DELIVERED)

        assertThat(organizerStore.operations).containsExactly(undo)
        assertThat(organizerStore.sentences).hasSize(1)
    }

    @Test
    fun dropsAnOperationOnATaskThatHasChanged() {
        organizerStore.operations = listOf(undo)
        organizerRelay.operationAnswer = OrganizerAnswer.CHANGED

        organizerDelivery.deliverWaiting(phoneConnection)

        assertThat(organizerStore.operations).isEmpty()
    }

    @Test
    fun sendsTheOtherSentencesWhenOneIsRefused() {
        organizerStore.sentences = listOf(sentence("?"), sentence("kran"))

        organizerDelivery.deliverWaiting(phoneConnection)

        assertThat(organizerStore.sentences.map { sentence -> sentence.text }).containsExactly("?")
    }

    @Test
    fun neverSendsWhatWasMeantForAnotherHomeApp() {
        organizerStore.operations = listOf(undo.copy(projectUrl = "https://other.supabase.co"))
        organizerStore.sentences = listOf(sentence("paczka").copy(projectUrl = "https://other.supabase.co"))

        organizerDelivery.deliverWaiting(phoneConnection)

        assertThat(organizerRelay.calls).isEmpty()
    }
}
