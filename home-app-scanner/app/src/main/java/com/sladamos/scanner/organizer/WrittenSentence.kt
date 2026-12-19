package com.sladamos.scanner.organizer

import java.time.LocalDateTime

data class WrittenSentence(
    val id: String,
    val projectUrl: String,
    val text: String,
    val description: String,
    val writtenAt: LocalDateTime,
)
