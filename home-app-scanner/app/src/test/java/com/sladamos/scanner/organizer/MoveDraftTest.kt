package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MoveDraftTest {

    private val lastOfJanuary = LocalDate.of(2027, 1, 31)
    private val six = LocalTime.of(18, 0)
    private val moveDraft = MoveDraft(TaskDue(lastOfJanuary, six), lastOfJanuary, six, false)

    @Test
    fun shiftsTheShownDate() {
        assertThat(moveDraft.shift(-1, PeriodUnit.DAY).date).isEqualTo(LocalDate.of(2027, 1, 30))
        assertThat(moveDraft.shift(2, PeriodUnit.WEEK).date).isEqualTo(LocalDate.of(2027, 2, 14))
        assertThat(moveDraft.shift(1, PeriodUnit.MONTH).date).isEqualTo(LocalDate.of(2027, 2, 28))
    }

    @Test
    fun knowsWhetherThereIsSomethingToSave() {
        val moved = moveDraft.shift(1, PeriodUnit.DAY)

        assertThat(moveDraft.newDue).isNull()
        assertThat(moved.newDue).isEqualTo(TaskDue(LocalDate.of(2027, 2, 1), six))
        assertThat(moved.dateChanged).isTrue()
        assertThat(moved.shift(-1, PeriodUnit.DAY).newDue).isNull()
    }

    @Test
    fun savesAnHourThatWasChangedOrTakenAway() {
        val earlier = moveDraft.copy(time = LocalTime.of(7, 30))

        assertThat(earlier.newDue).isEqualTo(TaskDue(lastOfJanuary, LocalTime.of(7, 30)))
        assertThat(earlier.dateChanged).isFalse()
        assertThat(moveDraft.copy(time = null).newDue).isEqualTo(TaskDue(lastOfJanuary, null))
    }

    @Test
    fun waitsForAChosenDayWhenTheTaskHasNoDate() {
        val undated = MoveDraft(null, null, null, false)

        assertThat(undated.shift(1, PeriodUnit.DAY)).isEqualTo(undated)
        assertThat(undated.copy(time = six).newDue).isNull()
        assertThat(undated.copy(date = lastOfJanuary).newDue).isEqualTo(TaskDue(lastOfJanuary, null))
    }
}
