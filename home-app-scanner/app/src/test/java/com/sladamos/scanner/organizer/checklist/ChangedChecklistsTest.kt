package com.sladamos.scanner.organizer.checklist

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChangedChecklistsTest {

    private val samples = ChecklistSamples()
    private val pool = samples.pool
    private val shopping = samples.shopping
    private val cap = ChecklistItem("cap", "Czepek", false)
    private val changedChecklists = ChangedChecklists()

    private fun after(vararg checklistChanges: ChecklistChange): List<Checklist> {
        return changedChecklists.after(listOf(pool, shopping), checklistChanges.toList())
    }

    @Test
    fun ticksAnItemWhereItIs() {
        val ticked = pool.copy(items = listOf(samples.towel, samples.goggles.copy(checked = true), samples.flipFlops))

        assertThat(after(samples.ticked("pool", "goggles"))).containsExactly(ticked, shopping)
    }

    @Test
    fun addsAnItemAtTheEndOnlyOnce() {
        val added = samples.added("pool", cap)

        assertThat(after(added, added, samples.ticked("pool", "cap")).first().items)
            .isEqualTo(pool.items + cap.copy(checked = true))
    }

    @Test
    fun forgetsTicksOfWhatTheComputerRemoved() {
        assertThat(after(samples.ticked("pool", "gone"), samples.ticked("gone", "goggles")))
            .containsExactly(pool, shopping)
    }

    @Test
    fun hidesAnArchivedListAndBringsItBackToItsPlace() {
        val archived = samples.moved("pool", ChecklistChangeKind.ARCHIVED)
        val restored = samples.moved("pool", ChecklistChangeKind.RESTORED)

        assertThat(after(archived)).containsExactly(shopping)
        assertThat(after(archived, restored)).containsExactly(pool, shopping)
        assertThat(after(archived, restored, archived)).containsExactly(shopping)
    }
}
