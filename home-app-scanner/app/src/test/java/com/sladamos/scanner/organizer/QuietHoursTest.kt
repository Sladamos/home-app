package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class QuietHoursTest {

    private val night = QuietHours(LocalTime.of(22, 0), LocalTime.of(8, 0))
    private val nap = QuietHours(LocalTime.of(13, 0), LocalTime.of(15, 0))

    @Test
    fun lastsFromTheFirstHourUntilTheOther() {
        assertThat(nap.cover(LocalTime.of(12, 59))).isFalse()
        assertThat(nap.cover(LocalTime.of(13, 0))).isTrue()
        assertThat(nap.cover(LocalTime.of(15, 0))).isFalse()
    }

    @Test
    fun goesOverMidnight() {
        assertThat(night.cover(LocalTime.of(21, 59))).isFalse()
        assertThat(night.cover(LocalTime.of(22, 0))).isTrue()
        assertThat(night.cover(LocalTime.MIDNIGHT)).isTrue()
        assertThat(night.cover(LocalTime.of(8, 0))).isFalse()
    }

    @Test
    fun coversNothingBetweenTheSameHours() {
        assertThat(nap.copy(to = nap.from).cover(nap.from)).isFalse()
    }
}
