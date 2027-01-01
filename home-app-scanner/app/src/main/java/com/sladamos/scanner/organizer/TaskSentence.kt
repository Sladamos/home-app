package com.sladamos.scanner.organizer

import java.time.LocalDate

/** When a sentence was written: the day and the hour as HH:mm. */
data class SentenceMoment(val day: LocalDate, val time: String)

enum class SentenceUnit {
    MINUTE,
    HOUR,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun countsClock(): Boolean = this == MINUTE || this == HOUR
}

data class SentenceSpan(val count: Int, val unit: SentenceUnit)

/** The day of a task and its hour as HH:mm, empty without an hour. */
data class SentenceDue(val date: LocalDate, val time: String)

data class SentenceRecurrence(val kind: RecurrenceKind, val every: SentenceSpan, val quietAtNight: Boolean)

data class SentenceReminder(val before: SentenceSpan, val every: SentenceSpan?)

/** What a typed sentence says about a task, read the same way as on the computer. */
data class TaskSentence(
    val title: String,
    val due: SentenceDue?,
    val recurrence: SentenceRecurrence?,
    val reminder: SentenceReminder?,
)
