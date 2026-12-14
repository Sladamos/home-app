package com.sladamos.scanner.finance

import java.time.LocalDate

data class WrittenExpense(
    val id: String,
    val projectUrl: String,
    val text: String,
    val writtenOn: LocalDate,
    val sent: Boolean,
)
