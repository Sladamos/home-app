package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChecklistDeliveryTest {

    private val samples = ChecklistSamples()
    private val phoneConnection = PhoneConnection(samples.url, "k", "phone", "key")
    private val checklistStore = InMemoryChecklistStore()
    private val checklistRelay = PlayedChecklistRelay()
    private val checklistDelivery = ChecklistDelivery(checklistStore, checklistRelay)
    private val ticked = samples.ticked("pool", "goggles")
    private val added = samples.added("pool", ChecklistItem("cap", "Czepek", false))
    private val addedTicked = samples.ticked("pool", "cap")
    private val archived = samples.moved("shopping", ChecklistChangeKind.ARCHIVED)

    private fun deliver(vararg checklistChanges: ChecklistChange): OrganizerAnswer {
        checklistStore.known = KnownChecklists(samples.url, listOf(samples.pool, samples.shopping))
        checklistStore.changes = checklistChanges.toList()
        return checklistDelivery.deliverWaiting(phoneConnection)
    }

    @Test
    fun sendsChangesInTheirOrderOnce() {
        assertThat(deliver(ticked, added, archived)).isEqualTo(OrganizerAnswer.SAVED)

        checklistDelivery.deliverWaiting(phoneConnection)

        assertThat(checklistRelay.sent).containsExactly(ticked, added, archived)
        assertThat(checklistStore.changes).isEmpty()
    }

    @Test
    fun remembersWhatTheComputerTook() {
        deliver(ticked, archived)

        val known = checklistStore.known?.checklists.orEmpty()
        assertThat(known.single().items.count { checklistItem -> checklistItem.checked }).isEqualTo(2)
    }

    @Test
    fun keepsEverythingFromTheFirstChangeThatDidNotArrive() {
        checklistRelay.answerTo = { checklistChange ->
            if (checklistChange == ticked) OrganizerAnswer.SAVED else OrganizerAnswer.NOT_DELIVERED
        }

        assertThat(deliver(ticked, added, archived)).isEqualTo(OrganizerAnswer.NOT_DELIVERED)

        assertThat(checklistStore.changes).containsExactly(added, archived)
        assertThat(checklistRelay.sent).containsExactly(ticked, added)
    }

    @Test
    fun keepsARefusedItemWithItsTicksAndSendsTheOthers() {
        checklistRelay.answerTo = { checklistChange ->
            if (checklistChange == added) OrganizerAnswer.TOO_MANY else OrganizerAnswer.SAVED
        }

        assertThat(deliver(added, addedTicked, ticked)).isEqualTo(OrganizerAnswer.TOO_MANY)

        assertThat(checklistStore.changes).containsExactly(added, addedTicked)
        assertThat(checklistRelay.sent).containsExactly(added, ticked)
    }

    @Test
    fun dropsChangesOfAListThatIsGone() {
        checklistRelay.answerTo = { OrganizerAnswer.MISSING }

        assertThat(deliver(ticked)).isEqualTo(OrganizerAnswer.SAVED)
        assertThat(checklistStore.changes).isEmpty()
    }

    @Test
    fun neverSendsWhatWasMeantForAnotherHomeApp() {
        deliver(ticked.copy(projectUrl = "https://other.supabase.co"))

        assertThat(checklistRelay.sent).isEmpty()
        assertThat(checklistStore.changes).hasSize(1)
    }
}
