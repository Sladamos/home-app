package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.PhoneConnection

class PlayedExpenseRelay : ExpenseRelay {

    var answer = ExpenseAnswer.ADDED
    val answersByText = mutableMapOf<String, ExpenseAnswer>()
    val sent = mutableListOf<String>()
    var onComputer: List<WaitingExpense>? = emptyList()
    private val received = mutableListOf<WaitingExpense>()

    override fun send(phoneConnection: PhoneConnection, writtenExpense: WrittenExpense): ExpenseAnswer {
        sent += writtenExpense.text
        val expenseAnswer = answersByText[writtenExpense.text] ?: answer
        if (expenseAnswer == ExpenseAnswer.ADDED) {
            received += WaitingExpense(writtenExpense.id, writtenExpense.text, writtenExpense.writtenOn)
        }
        return expenseAnswer
    }

    override fun waiting(phoneConnection: PhoneConnection): List<WaitingExpense>? {
        return onComputer?.let { otherExpenses -> received + otherExpenses }
    }
}
