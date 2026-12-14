package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.PhoneConnection

class ExpenseDelivery(private val expenseStore: ExpenseStore, private val expenseRelay: ExpenseRelay) {

    private val keptSentExpenses = 20

    fun deliverWaiting(phoneConnection: PhoneConnection): ExpenseAnswer {
        val waiting = expenseStore.read()
            .filter { writtenExpense -> !writtenExpense.sent && writtenExpense.projectUrl == phoneConnection.projectUrl }
        for (writtenExpense in waiting) {
            val expenseAnswer = expenseRelay.send(phoneConnection, writtenExpense)
            if (expenseAnswer == ExpenseAnswer.ADDED) {
                expenseStore.change { writtenExpenses -> withSent(writtenExpenses, writtenExpense.id) }
            } else if (expenseAnswer != ExpenseAnswer.WRONG_EXPENSE) {
                return expenseAnswer
            }
        }
        return ExpenseAnswer.ADDED
    }

    private fun withSent(writtenExpenses: List<WrittenExpense>, id: String): List<WrittenExpense> {
        val marked = writtenExpenses.map { writtenExpense ->
            if (writtenExpense.id == id) writtenExpense.copy(sent = true) else writtenExpense
        }
        val kept = marked.filter { writtenExpense -> writtenExpense.sent }.takeLast(keptSentExpenses).toSet()
        return marked.filter { writtenExpense -> !writtenExpense.sent || writtenExpense in kept }
    }
}
