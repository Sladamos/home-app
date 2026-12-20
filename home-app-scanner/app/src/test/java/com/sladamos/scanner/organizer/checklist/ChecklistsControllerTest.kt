package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.R
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.ConnectionTools
import com.sladamos.scanner.connection.InMemoryConnectionStore
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.connection.PhoneKeys
import com.sladamos.scanner.connection.PhonePairingCodeReader
import com.sladamos.scanner.connection.PlayedConnectionRelay
import com.sladamos.scanner.connection.SavedConnection
import com.sladamos.scanner.organizer.AgendaStatus
import com.sladamos.scanner.organizer.AgendaView
import com.sladamos.scanner.organizer.CountedOrganizerSendingSchedule
import com.sladamos.scanner.organizer.OrganizerAnswer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChecklistsControllerTest {

    private val samples = ChecklistSamples()
    private val phoneConnection = PhoneConnection(samples.url, "k", "phone", "key")
    private val pool = samples.pool
    private val shopping = samples.shopping
    private val checklistStore = InMemoryChecklistStore()
    private val checklistRelay = PlayedChecklistRelay()
    private val organizerSendingSchedule = CountedOrganizerSendingSchedule()
    private val coroutineScope = CoroutineScope(Dispatchers.Unconfined)
    private val connectionController = ConnectionController(
        ConnectionTools(
            PhonePairingCodeReader(),
            PlayedConnectionRelay(),
            InMemoryConnectionStore(SavedConnection(phoneConnection, null)),
            PhoneKeys(),
            Dispatchers.Unconfined,
        ),
        coroutineScope,
    )
    private val checklistsController = controller()
    private val checklistsState = checklistsController.checklistsState

    private fun controller(): ChecklistsController {
        val checklistTools = ChecklistTools(
            checklistStore,
            checklistRelay,
            organizerSendingSchedule,
            { samples.today },
            Dispatchers.Unconfined,
        )
        return ChecklistsController(checklistTools, connectionController, coroutineScope)
    }

    private fun receive(vararg checklists: Checklist) {
        checklistRelay.checklists = checklists.toList()
        runBlocking { checklistsController.refresh() }
    }

    private fun goOffline() {
        checklistRelay.goOffline()
        runBlocking { checklistsController.refresh() }
    }

    private fun checkedIn(checklistId: String): List<String> {
        val checklist = checklistsState.checklists.first { shown -> shown.id == checklistId }
        return checklist.checkedItems().map { checklistItem -> checklistItem.id }
    }

    @Test
    fun showsListsAndKeepsThemForTimesWithoutInternet() {
        assertThat(checklistsState.agendaView).isEqualTo(AgendaView.LOADING)
        receive(pool, shopping)
        assertThat(checklistsState.agendaView).isEqualTo(AgendaView.READY)

        goOffline()

        assertThat(checklistsState.agendaView).isEqualTo(AgendaView.OFFLINE)
        assertThat(checklistsState.checklists).containsExactly(pool, shopping)
        assertThat(controller().checklistsState.checklists).hasSize(2)
    }

    @Test
    fun ticksAnItemAndTakesTheTickBack() {
        receive(pool)

        checklistsController.tick(pool, samples.goggles)
        checklistsController.tick(pool, samples.towel)

        assertThat(checklistRelay.sent.flatMap { checklistChange -> checklistChange.items }).containsExactly(
            ChecklistItemChange("goggles", null, true),
            ChecklistItemChange("towel", null, false),
        )
    }

    @Test
    fun keepsTicksMadeWithoutInternetAndSendsThemLater() {
        receive(pool)
        goOffline()

        checklistsController.tick(pool, samples.goggles)

        assertThat(checkedIn("pool")).containsExactly("towel", "goggles")
        assertThat(checklistsState.waitingItems).containsExactly("goggles")
        assertThat(organizerSendingSchedule.schedules).isEqualTo(1)

        checklistRelay.answerTo = { OrganizerAnswer.SAVED }
        runBlocking { checklistsController.refresh() }
        assertThat(checkedIn("pool")).containsExactly("towel", "goggles")
        assertThat(checklistsState.waitingItems).isEmpty()
    }

    @Test
    fun addsAnItemWithTidyText() {
        receive(pool)
        goOffline()

        checklistsController.add(pool, "  Czepek \n  na głowę ")
        checklistsController.add(pool, " \n")

        val sent = checklistsState.checklists.single().items
        assertThat(sent.map { checklistItem -> checklistItem.text })
            .containsExactly("Ręcznik", "Okulary", "Klapki", "Czepek na głowę")
        assertThat(sent.last().checked).isFalse()
        assertThat(checklistStore.changes).hasSize(1)
    }

    @Test
    fun startsAListAgainAndBringsItsTicksBack() {
        receive(pool)
        goOffline()

        checklistsController.restart(pool)

        assertThat(checkedIn("pool")).isEmpty()
        assertThat(checklistStore.changes.single().items)
            .containsExactly(ChecklistItemChange("towel", null, false))
        assertThat(checklistsState.toast?.text).isEqualTo(R.string.checklist_restarted)

        checklistsController.undo()
        assertThat(checkedIn("pool")).containsExactly("towel")
        assertThat(checklistsState.toast).isEqualTo(ChecklistToast(R.string.organizer_undone, null, null))

        checklistsController.undo()
        assertThat(checklistStore.changes).hasSize(2)
    }

    @Test
    fun archivesAListAndBringsItBack() {
        receive(pool, shopping)
        goOffline()

        checklistsController.archive(shopping)

        assertThat(checklistsState.checklists).containsExactly(pool)
        assertThat(checklistsState.toast?.text).isEqualTo(R.string.checklist_archived)
        assertThat(checklistsState.toast?.name).isEqualTo("Zakupy")

        checklistsController.undo()
        assertThat(checklistsState.checklists).containsExactly(pool, shopping)
        assertThat(checklistStore.changes.map { checklistChange -> checklistChange.kind })
            .containsExactly(ChecklistChangeKind.ARCHIVED, ChecklistChangeKind.RESTORED)
    }

    @Test
    fun tellsWhenTheComputerCannotTakeItems() {
        checklistRelay.status = AgendaStatus.OLD_ORGANIZER
        runBlocking { checklistsController.refresh() }
        assertThat(checklistsState.notice).isEqualTo(R.string.organizer_old)

        checklistRelay.status = AgendaStatus.RECEIVED
        receive(pool)
        checklistRelay.answerTo = { OrganizerAnswer.TOO_MANY }
        checklistsController.add(pool, "Czepek")

        assertThat(checklistsState.notice).isEqualTo(R.string.checklist_too_many)
        assertThat(checklistsState.checklists.single().items).hasSize(4)
    }

    @Test
    fun forgetsListsWhenTheComputerDisconnectedThePhone() {
        receive(pool)
        checklistRelay.status = AgendaStatus.DISCONNECTED

        runBlocking { checklistsController.refresh() }

        assertThat(checklistStore.known).isNull()
        assertThat(connectionController.connectionState.savedConnection).isNull()
    }

    @Test
    fun knowsWhenAListIsFinished() {
        val finished = shopping.copy(items = shopping.items.map { item -> item.copy(checked = true) })

        assertThat(finished.finished()).isTrue()
        assertThat(pool.finished()).isFalse()
        assertThat(pool.copy(items = emptyList()).finished()).isFalse()
        assertThat(pool.waitingItems()).containsExactly(samples.goggles, samples.flipFlops)
    }
}
