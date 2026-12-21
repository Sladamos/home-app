package com.sladamos.scanner.organizer

import java.time.LocalTime

data class ClockTyping(private val typedText: TypedText<LocalTime>, val clock: LocalTime) {

    fun on(shown: LocalTime): TypedText<LocalTime> = if (shown == clock) typedText else typedText.type("")

    fun type(text: String): ClockTyping {
        val typed = typedText.type(text)
        return ClockTyping(typed, typed.value ?: clock)
    }

    fun refuse() = copy(typedText = typedText.refuse())
}
