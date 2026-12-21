package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class TypedHourReaderTest {

    private val typedHourReader = TypedHourReader()

    @ParameterizedTest
    @CsvSource(
        "1800, 18:00", "18:00, 18:00", "18.07, 18:07", "18 30, 18:30", "18, 18:00", "930, 09:30", "9, 09:00",
        "' 7:05 ', 07:05", "0000, 00:00", "2359, 23:59",
    )
    fun readsAnHourTypedInManyWays(text: String, hour: LocalTime) {
        assertThat(typedHourReader.read(text)).isEqualTo(hour)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "24", "2400", "1860", "18:", "18:5", "18000", "rano"])
    fun readsNothingFromAnHourThatDoesNotExist(text: String) {
        assertThat(typedHourReader.read(text)).isNull()
    }
}
