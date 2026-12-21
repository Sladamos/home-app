package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ClockTypingTest {

    private val noon = LocalTime.of(12, 0)
    private val evening = LocalTime.of(18, 0)
    private val nothingTyped = ClockTyping(TypedText(TypedHourReader()), noon)

    @Test
    fun movesTheClockToTheTypedHour() {
        assertThat(nothingTyped.type("18").clock).isEqualTo(evening)
    }

    @Test
    fun keepsTheTextWhileItMakesNoSenseYet() {
        val clockTyping = nothingTyped.type("18").type("180")

        assertThat(clockTyping.clock).isEqualTo(evening)
        assertThat(clockTyping.on(evening).text).isEqualTo("180")
        assertThat(clockTyping.type("1807").clock).isEqualTo(LocalTime.of(18, 7))
    }

    @Test
    fun forgetsTheTextWhenTheClockIsMovedByHand() {
        assertThat(nothingTyped.type("1807").on(noon).empty).isTrue()
    }

    @Test
    fun marksAnUnfinishedHourWhenItIsConfirmed() {
        assertThat(nothingTyped.type("186").refuse().on(evening).wrong).isFalse()
        assertThat(nothingTyped.type("186").refuse().on(noon).wrong).isTrue()
    }
}
