package com.sladamos.scanner.tocheck

import com.sladamos.scanner.connection.DatabaseReply
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class LongWaitingReaderTest {

    private val longWaitingReader = LongWaitingReader()

    @Test
    fun readsWhatWaitsLongInFinance() {
        val reply = DatabaseReply(200, """{"phoneExpenses": 2, "recurringMonths": 1}""")

        assertThat(longWaitingReader.financeOf(reply)).isEqualTo(FinanceLongWaiting(2, 1))
    }

    @Test
    fun readsHowManyBooksWaitLong() {
        assertThat(longWaitingReader.booksOf(DatabaseReply(200, """{"books": 3}"""))).isEqualTo(3)
    }

    @Test
    fun readsNothingWhenTheComputerDoesNotKnowTheQuestionOrDoesNotAnswer() {
        assertThat(longWaitingReader.financeOf(DatabaseReply(404, ""))).isNull()
        assertThat(longWaitingReader.booksOf(DatabaseReply(404, ""))).isNull()
        assertThat(longWaitingReader.financeOf(null)).isNull()
        assertThat(longWaitingReader.booksOf(null)).isNull()
    }

    @Test
    fun readsNothingFromAnAnswerThatMakesNoSense() {
        assertThat(longWaitingReader.financeOf(DatabaseReply(200, "[]"))).isNull()
        assertThat(longWaitingReader.financeOf(DatabaseReply(200, """{"phoneExpenses": "two"}"""))).isNull()
        assertThat(longWaitingReader.booksOf(DatabaseReply(200, "not json"))).isNull()
        assertThat(longWaitingReader.booksOf(DatabaseReply(200, """{"books": -1}"""))).isNull()
    }
}
