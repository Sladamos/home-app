package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SentenceHourTest {

    private val sentenceHour = SentenceHour()

    @Test
    fun addsChangesAndTakesAwayTheHour() {
        val atSix = sentenceHour.with("jutro odebrać paczkę ", LocalTime.of(18, 0))

        assertThat(atSix).isEqualTo("jutro odebrać paczkę o 18:00")
        assertThat(sentenceHour.hourIn(atSix)).isEqualTo(LocalTime.of(18, 0))
        assertThat(sentenceHour.with(atSix, LocalTime.of(7, 5))).isEqualTo("jutro odebrać paczkę o 7:05")
        assertThat(sentenceHour.with(atSix, null)).isEqualTo("jutro odebrać paczkę")
    }

    @Test
    fun seesNoHourWhereThereIsNone() {
        val sentences = listOf("", "paczka", "kino o 25:00", "wynik 3:20", "o 18:00 paczka")

        assertThat(sentences.mapNotNull { sentence -> sentenceHour.hourIn(sentence) }).isEmpty()
    }
}
