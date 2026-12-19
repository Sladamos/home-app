package com.sladamos.scanner.organizer

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ClockSpanTest {

    @Test
    fun countsInHoursOnlyWhenTheyAreWhole() {
        assertThat(ClockSpan(180).wholeHours).isEqualTo(3)
        assertThat(ClockSpan(60).wholeHours).isEqualTo(1)
        assertThat(ClockSpan(90).wholeHours).isNull()
        assertThat(ClockSpan(45).wholeHours).isNull()
    }
}
