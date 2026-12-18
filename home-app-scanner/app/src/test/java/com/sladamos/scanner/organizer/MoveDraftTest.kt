package com.sladamos.scanner.organizer

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MoveDraftTest {

    private val lastOfJanuary = LocalDate.of(2027, 1, 31)
    private val moveDraft = MoveDraft(lastOfJanuary, lastOfJanuary, false)

    @Test
    fun shiftsTheShownDate() {
        assertThat(moveDraft.shift(-1, PeriodUnit.DAY).date).isEqualTo(LocalDate.of(2027, 1, 30))
        assertThat(moveDraft.shift(2, PeriodUnit.WEEK).date).isEqualTo(LocalDate.of(2027, 2, 14))
        assertThat(moveDraft.shift(1, PeriodUnit.MONTH).date).isEqualTo(LocalDate.of(2027, 2, 28))
    }

    @Test
    fun knowsWhetherThereIsSomethingToSave() {
        val moved = moveDraft.shift(1, PeriodUnit.DAY)

        assertThat(moveDraft.changed).isFalse()
        assertThat(moved.changed).isTrue()
        assertThat(moved.newDate).isEqualTo(LocalDate.of(2027, 2, 1))
        assertThat(moved.shift(-1, PeriodUnit.DAY).changed).isFalse()
        assertThat(moveDraft.copy(wholeSchedule = true).changed).isTrue()
        assertThat(moveDraft.copy(wholeSchedule = true).newDate).isNull()
    }

    @Test
    fun waitsForAChosenDayWhenTheTaskHasNoDate() {
        val undated = MoveDraft(null, null, false)

        assertThat(undated.shift(1, PeriodUnit.DAY)).isEqualTo(undated)
        assertThat(undated.copy(date = lastOfJanuary).newDate).isEqualTo(lastOfJanuary)
    }
}
