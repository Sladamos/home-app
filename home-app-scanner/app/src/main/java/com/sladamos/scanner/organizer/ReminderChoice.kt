package com.sladamos.scanner.organizer

data class ReminderChoice(
    val on: Boolean,
    val checkInterval: CheckInterval,
    val importantSound: ImportantSound? = null,
)
