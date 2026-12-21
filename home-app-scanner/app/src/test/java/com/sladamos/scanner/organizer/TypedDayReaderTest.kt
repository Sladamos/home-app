package com.sladamos.scanner.organizer

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class TypedDayReaderTest {

    private val typedDayReader = TypedDayReader(LocalDate.of(2026, 12, 21))

    @ParameterizedTest
    @ValueSource(
        strings = ["25082026", "25.08.2026", "25-8-2026", "25/08/26", "25 8 2026", "250826", "2026-08-25", "20260825"],
    )
    fun readsADayTypedInManyWays(text: String) {
        assertThat(typedDayReader.read(text)).isEqualTo(LocalDate.of(2026, 8, 25))
    }

    @ParameterizedTest
    @CsvSource("2412, 2026-12-24", "0501, 2027-01-05", "5.1, 2027-01-05", "2011, 2026-11-20", "2902, 2028-02-29")
    fun takesTheNearestYearWhenNoneIsTyped(text: String, day: LocalDate) {
        assertThat(typedDayReader.read(text)).isEqualTo(day)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "  ", "2", "250", "31022026", "00122026", "29022027", "25.08.202", "jutro", "25.08.2026.1"])
    fun readsNothingFromADayThatDoesNotExist(text: String) {
        assertThat(typedDayReader.read(text)).isNull()
    }

    @Test
    fun readsOnlyDaysNearEnoughToPlan() {
        assertThat(typedDayReader.read("31122046")).isEqualTo(LocalDate.of(2046, 12, 31))
        assertThat(typedDayReader.read("01012047")).isNull()
        assertThat(typedDayReader.read("01011900")).isEqualTo(LocalDate.of(1900, 1, 1))
        assertThat(typedDayReader.read("31121899")).isNull()
    }
}
