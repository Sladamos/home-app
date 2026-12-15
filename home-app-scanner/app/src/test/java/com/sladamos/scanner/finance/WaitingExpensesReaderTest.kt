package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.DatabaseReply
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class WaitingExpensesReaderTest {

    private val waitingExpensesReader = WaitingExpensesReader()

    @Test
    fun readsWhatWaitsOnTheComputer() {
        val body = """[{"id":"a1","text":"kebab 32","writtenOn":"2026-12-13"},""" +
            """{"id":"b2","text":"lidl 80","writtenOn":"2026-12-14"}]"""

        val waiting = waitingExpensesReader.expensesOf(DatabaseReply(200, body))

        assertThat(waiting).containsExactly(
            WaitingExpense("a1", "kebab 32", LocalDate.of(2026, 12, 13)),
            WaitingExpense("b2", "lidl 80", LocalDate.of(2026, 12, 14)),
        )
    }

    @Test
    fun readsAnEmptyList() {
        assertThat(waitingExpensesReader.expensesOf(DatabaseReply(200, "[]"))).isEmpty()
    }

    @Test
    fun knowsNothingWithoutAnAnswerFromTheComputer() {
        assertThat(waitingExpensesReader.expensesOf(null)).isNull()
        assertThat(waitingExpensesReader.expensesOf(DatabaseReply(404, "{}"))).isNull()
        assertThat(waitingExpensesReader.expensesOf(DatabaseReply(500, ""))).isNull()
        assertThat(waitingExpensesReader.expensesOf(DatabaseReply(200, "not json"))).isNull()
        assertThat(waitingExpensesReader.expensesOf(DatabaseReply(200, """[{"id":"a1"}]"""))).isNull()
    }
}
