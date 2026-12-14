package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.DatabaseReply
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ExpenseReplyReaderTest {

    private val expenseReplyReader = ExpenseReplyReader()

    @Test
    fun readsEveryAnswerOfTheComputer() {
        assertThat(answerOf(200, "\"added\"")).isEqualTo(ExpenseAnswer.ADDED)
        assertThat(answerOf(200, "\"too_many\"")).isEqualTo(ExpenseAnswer.TOO_MANY)
        assertThat(answerOf(200, "\"wrong_expense\"")).isEqualTo(ExpenseAnswer.WRONG_EXPENSE)
        assertThat(answerOf(200, "\"disconnected\"")).isEqualTo(ExpenseAnswer.DISCONNECTED)
    }

    @Test
    fun tellsMissingFinanceAndMissingInternetApart() {
        assertThat(answerOf(404, "")).isEqualTo(ExpenseAnswer.OLD_FINANCE)
        assertThat(answerOf(500, "")).isEqualTo(ExpenseAnswer.NOT_DELIVERED)
        assertThat(answerOf(200, "")).isEqualTo(ExpenseAnswer.NOT_DELIVERED)
        assertThat(expenseReplyReader.answerOf(null)).isEqualTo(ExpenseAnswer.NOT_DELIVERED)
    }

    private fun answerOf(status: Int, body: String): ExpenseAnswer {
        return expenseReplyReader.answerOf(DatabaseReply(status, body))
    }
}
