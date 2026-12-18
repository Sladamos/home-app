package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.YearMonth
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MonthDaysTest {

    @Test
    fun startsWeeksOnMonday() {
        val weeks = MonthDays(YearMonth.of(2026, 12)).weeks()

        assertThat(weeks).hasSize(5)
        assertThat(weeks.first()).startsWith(null, LocalDate.of(2026, 12, 1))
        assertThat(weeks.last()).containsExactly(
            LocalDate.of(2026, 12, 28),
            LocalDate.of(2026, 12, 29),
            LocalDate.of(2026, 12, 30),
            LocalDate.of(2026, 12, 31),
            null,
            null,
            null,
        )
    }

    @Test
    fun hasNoEmptyCellsInAMonthOfFullWeeks() {
        assertThat(MonthDays(YearMonth.of(2027, 2)).weeks().flatten()).hasSize(28).doesNotContainNull()
    }
}
