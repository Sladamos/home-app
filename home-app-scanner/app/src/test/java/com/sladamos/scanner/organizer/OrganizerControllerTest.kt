package com.sladamos.scanner.organizer

import com.sladamos.scanner.R
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.ConnectionNotice
import com.sladamos.scanner.connection.ConnectionTools
import com.sladamos.scanner.connection.InMemoryConnectionStore
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.connection.PhoneKeys
import com.sladamos.scanner.connection.PhonePairingCodeReader
import com.sladamos.scanner.connection.PlayedConnectionRelay
import com.sladamos.scanner.connection.SavedConnection
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class OrganizerControllerTest {

    private val agendaSamples = AgendaSamples()
    private val today = agendaSamples.today
    private val now = LocalDateTime.of(2026, 12, 18, 9, 30)
    private val parcel = agendaSamples.task("parcel", 0)
    private val rent = agendaSamples.monthly("rent", 0)
    private val organizerStore = InMemoryOrganizerStore()
    private val organizerRelay = PlayedOrganizerRelay()
    private val agendaListener = RememberedAgendaListener()
    private val organizerSendingSchedule = CountedOrganizerSendingSchedule()
    private val coroutineScope = CoroutineScope(Dispatchers.Unconfined)
    private val connectionController = ConnectionController(
        ConnectionTools(
            PhonePairingCodeReader(),
            PlayedConnectionRelay(),
            InMemoryConnectionStore(
                SavedConnection(PhoneConnection("https://abc.supabase.co", "k", "phone", "key"), null),
            ),
            PhoneKeys(),
            Dispatchers.Unconfined,
        ),
        coroutineScope,
    )
    private val organizerController = controller()
    private val organizerState = organizerController.organizerState

    private fun controller(): OrganizerController {
        val organizerTools = OrganizerTools(
            organizerStore,
            organizerRelay,
            organizerSendingSchedule,
            agendaListener,
            { now },
            Dispatchers.Unconfined,
        )
        return OrganizerController(organizerTools, connectionController, coroutineScope)
    }

    private fun receive(vararg tasks: AgendaTask) {
        organizerRelay.agendaAnswer = AgendaAnswer(AgendaStatus.RECEIVED, agendaSamples.agenda(*tasks))
        runBlocking { organizerController.refresh() }
    }

    @Test
    fun showsTheAgendaAndPassesItToReminders() {
        assertThat(organizerState.agendaView).isEqualTo(AgendaView.LOADING)

        receive(parcel)

        assertThat(organizerState.agendaView).isEqualTo(AgendaView.READY)
        assertThat(organizerState.agenda?.tasks).containsExactly(parcel)
        assertThat(agendaListener.agendas).containsExactly(organizerState.agenda)
    }

    @Test
    fun hidesTheOldListWithoutInternet() {
        receive(parcel)
        organizerRelay.agendaAnswer = AgendaAnswer(AgendaStatus.NOT_RECEIVED, null)

        runBlocking { organizerController.refresh() }

        assertThat(organizerState.agendaView).isEqualTo(AgendaView.OFFLINE)
        assertThat(organizerState.agenda).isNull()
    }

    @Test
    fun tellsWhenTheOrganizerOnTheComputerIsTooOld() {
        organizerRelay.agendaAnswer = AgendaAnswer(AgendaStatus.OLD_ORGANIZER, null)

        runBlocking { organizerController.refresh() }

        assertThat(organizerState.notice).isEqualTo(OrganizerNotice.OLD_ORGANIZER)
    }

    @Test
    fun goesBackToConnectingWhenTheComputerDisconnectedThePhone() {
        organizerRelay.agendaAnswer = AgendaAnswer(AgendaStatus.DISCONNECTED, null)

        runBlocking { organizerController.refresh() }

        assertThat(connectionController.connectionState.savedConnection).isNull()
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.DISCONNECTED)
    }

    @Test
    fun sendsAWrittenSentenceWithItsMoment() {
        organizerController.write("  jutro 18 paczka ")
        organizerController.save()

        assertThat(organizerRelay.calls).containsExactly("jutro 18 paczka", "agenda 2026-12-18")
        assertThat(organizerState.sentences).isEmpty()
        assertThat(organizerState.text).isEmpty()
        assertThat(organizerStore.draft).isEmpty()
        assertThat(organizerState.toast?.text).isEqualTo(R.string.organizer_sent)
    }

    @Test
    fun keepsASentenceWrittenWithoutInternet() {
        organizerRelay.sentenceAnswer = OrganizerAnswer.NOT_DELIVERED
        organizerController.write("paczka")
        organizerController.save()

        assertThat(organizerState.sentences.single().writtenAt).isEqualTo(now)
        assertThat(organizerSendingSchedule.schedules).isEqualTo(1)
        assertThat(organizerState.toast?.text).isEqualTo(R.string.organizer_sent_later)
    }

    @Test
    fun savesNothingFromAnEmptyFieldAndKeepsUnfinishedText() {
        organizerController.write("  ")
        organizerController.save()
        assertThat(organizerRelay.calls).isEmpty()

        organizerController.dictated(" jutro ")
        assertThat(controller().organizerState.text).isEqualTo("jutro")
    }

    @Test
    fun finishesATaskAndUndoesIt() {
        receive(parcel)
        organizerController.finish(parcel)
        val finished = organizerRelay.operations.single()
        assertThat(finished.arguments).containsEntry("task_id", "parcel").containsEntry("seen_date", "2026-12-18")
        assertThat(organizerState.toast?.text).isEqualTo(R.string.organizer_done)

        organizerRelay.operationAnswer = OrganizerAnswer.UNDONE
        organizerController.undo()

        assertThat(organizerRelay.operations.last().arguments)
            .containsEntry("completion_id", finished.arguments["completion_id"])
        assertThat(organizerState.toast).isEqualTo(OrganizerToast(R.string.organizer_undone, null, null))
    }

    @Test
    fun keepsTheScheduleWhenTheCalculatedDateIsAccepted() {
        receive(rent)
        organizerController.finishUntil(rent, today.plusMonths(1))
        organizerController.finishUntil(rent, today.plusDays(3))

        val choices = organizerRelay.operations.map { operation -> operation.arguments["next_choice"] }
        assertThat(choices).containsExactly("SCHEDULE", "CHOSEN")
    }

    @Test
    fun movesATaskAndOffersUndo() {
        organizerRelay.operationAnswer = OrganizerAnswer.MOVED
        receive(rent)

        organizerController.move(rent, TaskDue(today.plusDays(1), null), true)

        assertThat(organizerState.toast?.due).isEqualTo(TaskDue(today.plusDays(1), null))
        assertThat(organizerState.toast?.undo?.function).isEqualTo("undo_phone_move")
        assertThat(organizerRelay.calls.last()).isEqualTo("agenda 2026-12-18")
    }

    @Test
    fun sendsTheDescriptionWithTheSentence() {
        organizerRelay.sentenceAnswer = OrganizerAnswer.NOT_DELIVERED
        organizerController.write("paczka")
        organizerController.writeDescription(" Kod 1234 ")
        assertThat(controller().organizerState.description).isEqualTo(" Kod 1234 ")

        organizerController.save()

        assertThat(organizerState.sentences.single().description).isEqualTo("Kod 1234")
        assertThat(organizerState.description).isEmpty()
        assertThat(organizerStore.descriptionDraft).isEmpty()
    }

    @Test
    fun savesAChangedDescription() {
        organizerRelay.operationAnswer = OrganizerAnswer.SAVED
        receive(parcel)
        organizerController.openDescription(parcel)
        organizerController.changeDescription("Kod 1234 ")

        organizerController.saveDescription()

        assertThat(organizerRelay.operations.single().arguments)
            .containsEntry("seen_description", "")
            .containsEntry("new_description", "Kod 1234")
        assertThat(organizerState.describing).isNull()
        assertThat(organizerState.toast?.text).isEqualTo(R.string.organizer_saved)
    }

    @Test
    fun closesAnUntouchedDescriptionWithoutSending() {
        receive(parcel)
        organizerController.openDescription(parcel)

        organizerController.saveDescription()

        assertThat(organizerRelay.operations).isEmpty()
        assertThat(organizerState.describing).isNull()
    }

    @Test
    fun keepsTheWrittenDescriptionUntilItIsSaved() {
        receive(parcel)
        organizerController.openDescription(parcel)
        organizerController.changeDescription("Kod 1234")
        organizerRelay.operationAnswer = OrganizerAnswer.NOT_DELIVERED
        organizerController.saveDescription()
        assertThat(organizerState.describing?.text).isEqualTo("Kod 1234")
        assertThat(organizerState.describing?.problem).isEqualTo(R.string.organizer_not_saved)

        receive(parcel.copy(description = "Z komputera"))
        organizerRelay.operationAnswer = OrganizerAnswer.CHANGED
        organizerController.saveDescription()

        assertThat(organizerState.describing?.problem).isEqualTo(R.string.organizer_changed)
        assertThat(organizerState.describing?.opened).isEqualTo("Z komputera")
        assertThat(organizerState.describing?.text).isEqualTo("Kod 1234")
    }

    @Test
    fun tellsToUpdateTheComputerThatCannotChangeTheHour() {
        organizerRelay.operationAnswer = OrganizerAnswer.OLD_ORGANIZER
        receive(parcel)

        organizerController.move(parcel, TaskDue(today, LocalTime.of(18, 0)), false)

        assertThat(organizerState.toast?.text).isEqualTo(R.string.organizer_old)
    }

    @Test
    fun tellsWhenTheTaskChangedOrCouldNotBeSaved() {
        receive(parcel)
        organizerRelay.operationAnswer = OrganizerAnswer.CHANGED
        organizerController.finish(parcel)
        assertThat(organizerState.toast).isEqualTo(OrganizerToast(R.string.organizer_changed, null, null))

        organizerRelay.operationAnswer = OrganizerAnswer.NOT_DELIVERED
        organizerController.finish(parcel)
        assertThat(organizerState.toast).isEqualTo(OrganizerToast(R.string.organizer_not_saved, null, null))
        assertThat(organizerState.changing).isFalse()
    }
}
