package com.sladamos.scanner.finance

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class WrittenExpensesTextTest {

    private val writtenExpensesText = WrittenExpensesText()
    private val day = LocalDate.of(2026, 12, 14)
    private val waiting = WrittenExpense("1", "https://abc.supabase.co", "kebab \"duży\" 32 zł", day, false)
    private val sent = WrittenExpense("2", "https://abc.supabase.co", "lidl 80", day.minusDays(1), true)

    @Test
    fun readsBackWhatItWrote() {
        val text = writtenExpensesText.textOf(listOf(waiting, sent))

        assertThat(writtenExpensesText.read(text)).containsExactly(waiting, sent)
    }

    @Test
    fun startsEmptyWithoutReadableContent() {
        assertThat(writtenExpensesText.read("")).isEmpty()
        assertThat(writtenExpensesText.read("{}")).isEmpty()
    }

    @Test
    fun leavesOutOnlyTheUnreadableExpense() {
        val text = writtenExpensesText.textOf(listOf(waiting, sent)).replace("2026-12-13", "yesterday")

        assertThat(writtenExpensesText.read(text)).containsExactly(waiting)
    }
}
