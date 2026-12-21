package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TypedTextTest {

    private val nothingTyped = TypedText(TypedHourReader())

    @Test
    fun knowsTheValueWhileTyping() {
        val typedText = nothingTyped.type("18")

        assertThat(typedText.value).isEqualTo(LocalTime.of(18, 0))
        assertThat(typedText.wrong).isFalse()
    }

    @Test
    fun complainsOnlyWhenTheWholeTextMakesNoSense() {
        assertThat(nothingTyped.wrong).isFalse()
        assertThat(nothingTyped.type("186").wrong).isFalse()
        assertThat(nothingTyped.type("1860").wrong).isTrue()
    }

    @Test
    fun complainsAboutAnUnfinishedTextWhenItIsConfirmed() {
        val refused = nothingTyped.type("186").refuse()

        assertThat(refused.text).isEqualTo("186")
        assertThat(refused.wrong).isTrue()
        assertThat(refused.type("18").wrong).isFalse()
    }

    @Test
    fun anEmptyTextIsNeverWrong() {
        assertThat(nothingTyped.refuse().wrong).isFalse()
        assertThat(nothingTyped.empty).isTrue()
        assertThat(nothingTyped.type(" ").empty).isTrue()
    }
}
